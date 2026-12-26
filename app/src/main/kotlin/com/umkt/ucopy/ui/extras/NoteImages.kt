package com.umkt.ucopy.ui.extras

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ImageSpan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private class FlushImageSpan(private val drawable: android.graphics.drawable.Drawable) :
    android.text.style.ReplacementSpan() {
    private val lineScale = 1.5f

    override fun getSize(
        paint: android.graphics.Paint,
        text: CharSequence?,
        start: Int,
        end: Int,
        fm: android.graphics.Paint.FontMetricsInt?
    ): Int {
        val bounds = drawable.bounds
        if (fm != null) {
            val rise = (bounds.height() / lineScale).toInt().coerceAtLeast(1)
            fm.ascent = -rise
            fm.top = -rise
            fm.descent = 0
            fm.bottom = 0
        }
        return bounds.width()
    }

    override fun draw(
        canvas: android.graphics.Canvas,
        text: CharSequence?,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: android.graphics.Paint
    ) {
        val rise = (drawable.bounds.height() / lineScale).toInt().coerceAtLeast(1)
        canvas.save()
        canvas.translate(x, (y - rise).toFloat())
        drawable.draw(canvas)
        canvas.restore()
    }
}

object NoteImages {
    private const val MAX_SIDE = 1600
    private const val OPEN = '⟦'
    private const val CLOSE = '⟧'
    private const val PICTURE = "Image"
    private val SOURCE = Regex("!\\[([^\\]]*)\\]\\(ucopy-img://([A-Za-z0-9_.-]+)\\)")
    private val MARKER = Regex("⟦img:([A-Za-z0-9_.-]+)⟧")

    private fun dir(context: Context): File = File(context.filesDir, "attachments").apply { mkdirs() }

    suspend fun import(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= MAX_SIDE || bounds.outHeight / (sample * 2) >= MAX_SIDE) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            var bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: return@withContext null
            val longest = maxOf(bitmap.width, bitmap.height)
            if (longest > MAX_SIDE) {
                val ratio = MAX_SIDE.toFloat() / longest
                bitmap = Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * ratio).toInt().coerceAtLeast(1),
                    (bitmap.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            }
            val degrees = rotation(context, uri)
            if (degrees != 0) {
                val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
                bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            }
            val png = resolver.getType(uri)?.contains("png", ignoreCase = true) == true
            val name = UUID.randomUUID().toString().replace("-", "").take(12) + if (png) ".png" else ".jpg"
            File(dir(context), name).outputStream().use {
                bitmap.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 88, it)
            }
            "![img](ucopy-img://$name)"
        } catch (e: Exception) {
            null
        }
    }

    private fun rotation(context: Context, uri: Uri): Int {
        if (Build.VERSION.SDK_INT < 24) return 0
        return try {
            context.contentResolver.openInputStream(uri)?.use {
                when (android.media.ExifInterface(it).getAttributeInt(
                    android.media.ExifInterface.TAG_ORIENTATION,
                    android.media.ExifInterface.ORIENTATION_NORMAL
                )) {
                    android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (e: Exception) {
            0
        }
    }

    fun mark(markdown: String, render: Boolean): String {
        if (!markdown.contains("ucopy-img://")) return markdown
        return SOURCE.replace(markdown) { m ->
            if (render) {
                "\n\n" + OPEN + "img:" + m.groupValues[2] + CLOSE + "\n\n"
            } else {
                m.groupValues[1].let { PICTURE }
            }
        }
    }

    fun render(builder: SpannableStringBuilder, context: Context) {
        val matches = MARKER.findAll(builder).toList()
        if (matches.isEmpty()) return
        val maxWidth = (context.resources.displayMetrics.widthPixels - 32 * context.resources.displayMetrics.density).toInt()
            .coerceAtLeast(200)
        for (m in matches.asReversed()) {
            val file = File(dir(context), m.groupValues[1])
            val bitmap = decode(file, maxWidth)
            if (bitmap == null) {
                builder.replace(m.range.first, m.range.last + 1, PICTURE)
                continue
            }
            val width = maxWidth
            val height = (bitmap.height * (width.toFloat() / bitmap.width)).toInt().coerceAtLeast(1)
            val drawable = BitmapDrawable(context.resources, bitmap).apply { setBounds(0, 0, width, height) }
            val start = m.range.first
            builder.replace(start, m.range.last + 1, "￼")
            builder.setSpan(FlushImageSpan(drawable), start, start + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun decode(file: File, maxWidth: Int): Bitmap? {
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxWidth) sample *= 2
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }
}
