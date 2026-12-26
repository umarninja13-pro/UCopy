package com.umkt.ucopy.ui.markdown

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Spanned
import android.view.MotionEvent
import android.view.View
import android.widget.TextView

internal class CodeLabel(val title: String)

internal class CodeLayer(context: Context, private val text: TextView) : View(context) {
    private var labels: Array<CodeLabel> = emptyArray()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val unit = context.resources.displayMetrics.density
    private var copied: CodeLabel? = null

    init {
        isClickable = false
        isFocusable = false
        setWillNotDraw(false)
        contentDescription = context.getString(com.umkt.ucopy.R.string.copy_code)
        text.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> invalidate() }
    }

    fun refresh() {
        val content = text.text as? Spanned
        labels = content?.getSpans(0, content.length, CodeLabel::class.java) ?: emptyArray()
        copied = null
        invalidate()
    }

    private fun dp(v: Float) = v * unit

    private fun lineEdge(content: Spanned, label: CodeLabel): FloatArray? {
        val layout = text.layout ?: return null
        val start = content.getSpanStart(label)
        val end = content.getSpanEnd(label)
        if (start < 0 || end <= start || start > text.length()) return null
        val first = layout.getLineForOffset(start)
        val last = layout.getLineForOffset(maxOf(start, end - 1))
        val pad = text.totalPaddingTop
        return floatArrayOf(
            (layout.getLineTop(first) + pad).toFloat(),
            (layout.getLineBottom(first) + pad).toFloat(),
            (layout.getLineBottom(last) + pad).toFloat()
        )
    }

    private fun iconCenterX(): Float = (text.width - text.totalPaddingRight).toFloat() - dp(24f)

    override fun onDraw(canvas: Canvas) {
        val content = text.text as? Spanned ?: return
        if (labels.isEmpty() || text.layout == null) return
        val clip = canvas.clipBounds
        val ink = text.currentTextColor and 0x00FFFFFF
        val left = text.totalPaddingLeft.toFloat()
        val right = (text.width - text.totalPaddingRight).toFloat()
        for (label in labels) {
            val edge = lineEdge(content, label) ?: continue
            if (edge[0] > clip.bottom || edge[2] < clip.top) continue
            paint.style = Paint.Style.FILL
            paint.color = ink or (0x22 shl 24)
            canvas.drawRect(left, edge[0], right, edge[1], paint)
            val cy = (edge[0] + edge[1]) / 2f
            paint.color = ink or (0xCC shl 24)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = dp(12f)
            val m = paint.fontMetrics
            canvas.drawText(label.title, left + dp(12f), cy - (m.ascent + m.descent) / 2f, paint)
            drawIcon(canvas, iconCenterX(), cy, copied === label, ink or (0xCC shl 24))
        }
    }

    private fun drawIcon(canvas: Canvas, cx: Float, cy: Float, done: Boolean, color: Int) {
        val u = dp(0.8f)
        paint.style = Paint.Style.STROKE
        paint.color = color
        paint.strokeWidth = dp(1.5f)
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeCap = Paint.Cap.ROUND
        path.reset()
        if (done) {
            path.moveTo(cx - 6f * u, cy)
            path.lineTo(cx - 2f * u, cy + 4f * u)
            path.lineTo(cx + 6f * u, cy - 5f * u)
            canvas.drawPath(path, paint)
            return
        }
        val r = RectF(cx - 8f * u, cy - 5f * u, cx + 3f * u, cy + 8f * u)
        canvas.drawRoundRect(r, 2f * u, 2f * u, paint)
        path.moveTo(cx - 3f * u, cy - 5f * u)
        path.lineTo(cx - 3f * u, cy - 8f * u)
        path.lineTo(cx + 8f * u, cy - 8f * u)
        path.lineTo(cx + 8f * u, cy + 5f * u)
        path.lineTo(cx + 3f * u, cy + 5f * u)
        canvas.drawPath(path, paint)
    }

    fun tap(e: MotionEvent): Boolean {
        val content = text.text as? Spanned ?: return false
        if (labels.isEmpty()) return false
        for (label in labels) {
            val edge = lineEdge(content, label) ?: continue
            val cy = (edge[0] + edge[1]) / 2f
            if (e.x < iconCenterX() - dp(24f) || e.x > iconCenterX() + dp(24f)) continue
            if (e.y < cy - dp(24f) || e.y > cy + dp(24f)) continue
            copy(content, label)
            return true
        }
        return false
    }

    private fun copy(content: Spanned, label: CodeLabel) {
        val start = content.getSpanStart(label)
        val end = content.getSpanEnd(label)
        if (start < 0 || end <= start) return
        val code = content.subSequence(start, end).toString().replace("\u00a0", "").trim('\n')
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("code", code))
        copied = label
        invalidate()
        postDelayed({
            if (copied === label) copied = null
            invalidate()
        }, 1400L)
    }
}
