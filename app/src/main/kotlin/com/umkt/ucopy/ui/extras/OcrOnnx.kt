package com.umkt.ucopy.ui.extras

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.FloatBuffer
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

object OcrOnnx {
    private const val TAG = "OcrOnnx"
    private const val DIR = "ocr"
    private const val DET_MIN = 736
    private const val DET_MAX = 1600
    private const val REC_HEIGHT = 48
    private const val KEEP = 0.4f
    private const val KEEP_SHORT = 0.7f
    private val DET_MEAN = floatArrayOf(0.485f, 0.456f, 0.406f)
    private val DET_STD = floatArrayOf(0.229f, 0.224f, 0.225f)
    private val lock = Any()

    private class Rec(
        val key: String,
        val session: OrtSession,
        val dict: List<String>,
        val rtl: Boolean,
        val script: String,
        val fixedWidth: Int
    )

    private fun keys(context: Context): List<String> {
        val files = context.assets.list(DIR).orEmpty().toSet()
        if ("det.onnx" !in files) return emptyList()
        return files.filter { it.startsWith("rec_") && it.endsWith(".onnx") }
            .map { it.removePrefix("rec_").removeSuffix(".onnx") }
            .filter { "dict_$it.txt" in files }
            .sorted()
    }

    fun available(context: Context): Boolean = keys(context).isNotEmpty()

    suspend fun read(context: Context, uri: Uri): OcrResult = withContext(Dispatchers.Default) {
        val app = context.applicationContext
        val keys = keys(app)
        if (keys.isEmpty()) return@withContext OcrResult.Missing
        try {
            val bitmap = OcrImage.decode(app, uri) ?: return@withContext OcrResult.Failed
            synchronized(lock) {
                val env = OrtEnvironment.getEnvironment()
                val options = OrtSession.SessionOptions().apply { setIntraOpNumThreads(4) }
                val detector = env.createSession(app.assets.open("$DIR/det.onnx").use { it.readBytes() }, options)
                val recs = ArrayList<Rec>()
                try {
                    for (key in keys) recs.add(load(app, env, options, key))
                    val text = recognize(env, detector, recs, bitmap)
                    if (text.isBlank()) OcrResult.Empty else OcrResult.Found(text)
                } finally {
                    recs.forEach { it.session.close() }
                    detector.close()
                    options.close()
                    bitmap.recycle()
                }
            }
        } catch (e: Throwable) {
            Log.e(TAG, "onnx ocr failed", e)
            OcrResult.Failed
        }
    }

    private fun load(context: Context, env: OrtEnvironment, options: OrtSession.SessionOptions, key: String): Rec {
        val session = env.createSession(context.assets.open("$DIR/rec_$key.onnx").use { it.readBytes() }, options)
        val dict = context.assets.open("$DIR/dict_$key.txt").bufferedReader().use { r ->
            r.readLines().map { it.trimEnd('\r', '\n') }
        }
        val shape = (session.inputInfo.values.first().info as TensorInfo).shape
        val rtl = key.contains("arabic") || key.contains("urd") || key.contains("ara")
        val script = when {
            rtl -> "arabic"
            key.contains("hindi") || key.contains("hin") || key.contains("deva") -> "deva"
            else -> "latin"
        }
        return Rec(key, session, dict, rtl, script, if (shape.size == 4 && shape[3] > 0) shape[3].toInt() else 0)
    }

    private fun recognize(env: OrtEnvironment, detector: OrtSession, recs: List<Rec>, bitmap: Bitmap): String {
        val longest = max(bitmap.width, bitmap.height)
        val shortest = min(bitmap.width, bitmap.height)
        var scale = if (shortest < DET_MIN) DET_MIN.toFloat() / shortest else 1f
        if (longest * scale > DET_MAX) scale = DET_MAX.toFloat() / longest
        val dw = max(32, (Math.round(bitmap.width * scale / 32f)) * 32)
        val dh = max(32, (Math.round(bitmap.height * scale / 32f)) * 32)
        val small = Bitmap.createScaledBitmap(bitmap, dw, dh, true)
        val prob = detect(env, detector, small, dw, dh).first
        val source = if (scale > 1f) small else bitmap
        if (source !== small) small.recycle()
        require(prob.size == dw * dh)
        val boxes = OcrDb.find(prob, dw, dh)
        Log.i(TAG, "boxes=" + boxes.size)
        val sx = source.width.toFloat() / dw
        val sy = source.height.toFloat() / dh
        val items = ArrayList<OcrRows.Item>()
        for (b in boxes) {
            val l = max(0, (b[0] * sx).toInt())
            val t = max(0, (b[1] * sy).toInt())
            val r = min(source.width, ceil(b[2] * sx).toInt())
            val bt = min(source.height, ceil(b[3] * sy).toInt())
            if (r - l < 4 || bt - t < 4) continue
            val crop = Bitmap.createBitmap(source, l, t, r - l, bt - t)
            var best: OcrCtc.Line? = null
            var bestRec: Rec? = null
            var bestScore = 0.0
            for (rec in recs) {
                val line = readLine(env, rec, crop)
                val score = OcrCtc.score(line, rec.script)
                Log.i(TAG, "box=" + b.toList() + " rec=" + rec.key + " conf=" + line.conf + " score=" + score + " text=" + line.text)
                if (score > bestScore) {
                    bestScore = score
                    best = line
                    bestRec = rec
                }
            }
            if (crop !== source) crop.recycle()
            val shortText = best != null && best.text.trim().length <= 2
            val need = if (shortText) KEEP_SHORT else KEEP
            if (best != null && bestRec != null && best.conf >= need && best.text.isNotBlank()) {
                items.add(OcrRows.Item(l, t, r, bt, best.text.trim(), bestRec.rtl))
            }
        }
        if (source !== bitmap) source.recycle()
        return UrduFix.apply(OcrRows.arrange(items))
    }

    private fun readLine(env: OrtEnvironment, rec: Rec, crop: Bitmap): OcrCtc.Line {
        val ratio = crop.width.toFloat() / crop.height
        var width = max(8, ceil(REC_HEIGHT * ratio).toInt())
        var padded = width
        if (rec.fixedWidth > 0) {
            width = min(width, rec.fixedWidth)
            padded = rec.fixedWidth
        }
        val scaled = Bitmap.createScaledBitmap(crop, width, REC_HEIGHT, true)
        val data = FloatArray(3 * REC_HEIGHT * padded)
        val pixels = IntArray(width * REC_HEIGHT)
        scaled.getPixels(pixels, 0, width, 0, 0, width, REC_HEIGHT)
        if (scaled !== crop) scaled.recycle()
        val plane = REC_HEIGHT * padded
        for (y in 0 until REC_HEIGHT) {
            for (x in 0 until width) {
                val p = pixels[y * width + x]
                val i = y * padded + x
                data[i] = ((p and 0xFF) / 255f - 0.5f) / 0.5f
                data[plane + i] = (((p shr 8) and 0xFF) / 255f - 0.5f) / 0.5f
                data[2 * plane + i] = (((p shr 16) and 0xFF) / 255f - 0.5f) / 0.5f
            }
        }
        val (out, shape) = runRaw(env, rec.session, data, padded, REC_HEIGHT)
        val steps = shape[shape.size - 2].toInt()
        val classes = shape[shape.size - 1].toInt()
        return OcrCtc.decode(out, steps, classes, rec.dict, rec.rtl)
    }

    private fun detect(
        env: OrtEnvironment,
        session: OrtSession,
        bitmap: Bitmap,
        w: Int,
        h: Int
    ): Pair<FloatArray, LongArray> {
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val plane = w * h
        val data = FloatArray(3 * plane)
        for (i in 0 until plane) {
            val p = pixels[i]
            data[i] = ((p and 0xFF) / 255f - DET_MEAN[0]) / DET_STD[0]
            data[plane + i] = (((p shr 8) and 0xFF) / 255f - DET_MEAN[1]) / DET_STD[1]
            data[2 * plane + i] = (((p shr 16) and 0xFF) / 255f - DET_MEAN[2]) / DET_STD[2]
        }
        return runRaw(env, session, data, w, h)
    }

    private fun runRaw(env: OrtEnvironment, session: OrtSession, data: FloatArray, w: Int, h: Int): Pair<FloatArray, LongArray> {
        val name = session.inputNames.first()
        val shape = longArrayOf(1, 3, h.toLong(), w.toLong())
        return OnnxTensor.createTensor(env, FloatBuffer.wrap(data), shape).use { input ->
            session.run(mapOf(name to input)).use { result ->
                val tensor = result[0] as OnnxTensor
                val buffer = tensor.floatBuffer
                val out = FloatArray(buffer.remaining())
                buffer.get(out)
                Pair(out, tensor.info.shape)
            }
        }
    }
}
