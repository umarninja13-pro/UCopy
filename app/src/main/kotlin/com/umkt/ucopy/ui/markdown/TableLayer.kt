package com.umkt.ucopy.ui.markdown

import android.content.Context
import android.graphics.Canvas
import android.text.Spanned
import android.text.TextPaint
import android.view.View
import android.widget.TextView

internal class TableLayer(context: Context, private val text: TextView) : View(context) {
    private var spans: Array<TableSpan> = emptyArray()
    private val paint = TextPaint()

    init {
        isClickable = false
        isFocusable = false
        setWillNotDraw(false)
    }

    fun refresh() {
        val content = text.text as? Spanned
        spans = content?.getSpans(0, content.length, TableSpan::class.java) ?: emptyArray()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val layout = text.layout ?: return
        val content = text.text as? Spanned ?: return
        if (spans.isEmpty()) return
        paint.set(text.paint)
        paint.color = text.currentTextColor
        val clip = canvas.clipBounds
        for (span in spans) {
            val start = content.getSpanStart(span)
            if (start < 0) continue
            val top = layout.getLineTop(layout.getLineForOffset(start)) + text.totalPaddingTop
            if (top > clip.bottom || top + span.height() < clip.top) continue
            span.render(canvas, text.totalPaddingLeft.toFloat(), top, paint)
        }
    }
}
