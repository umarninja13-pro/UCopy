package com.umkt.ucopy.ui.markdown

import android.text.Spanned
import android.view.View
import android.widget.ScrollView
import android.widget.TextView

internal class TableHandles(
    private val text: TextView,
    private val scroll: ScrollView,
    private val density: Float
) {
    private fun lineTop(table: TableSpan): Int {
        val layout = text.layout ?: return 0
        val start = (text.text as? Spanned)?.getSpanStart(table) ?: return 0
        return layout.getLineTop(layout.getLineForOffset(start))
    }

    fun drag(table: TableSpan, isStart: Boolean, fingerX: Float, localY: Float) {
        val edge = 28 * density
        val viewportX = fingerX - text.totalPaddingLeft
        if (viewportX < edge) table.scrollX = (table.scrollX - (10 * density).toInt()).coerceAtLeast(0)
        else if (viewportX > table.available() - edge) {
            table.scrollX = (table.scrollX + (10 * density).toInt()).coerceAtMost(table.maxScroll())
        }
        val px = viewportX + table.scrollX
        val py = localY - text.totalPaddingTop - lineTop(table)
        val g = table.globalAt(px, py)
        if (isStart) {
            if (g < table.selTo) table.setRange(g, table.selTo)
        } else {
            if (g > table.selFrom) table.setRange(table.selFrom, g)
        }
    }

    fun place(table: TableSpan, start: View, end: View, handleWidth: Int, viewHeight: Int, handleHeight: Int, dragging: Boolean) {
        val top = lineTop(table) + text.totalPaddingTop - scroll.scrollY
        for ((handle, g) in listOf(start to table.selFrom, end to table.selTo)) {
            val point = table.pointOf(g)
            val x = point[0]
            val y = top + point[1]
            handle.translationX = x + text.totalPaddingLeft - handleWidth / 2f
            handle.translationY = y
            val hidden = x < 0 || x > table.available() || y < 0 || y > viewHeight + handleHeight
            handle.visibility = if (hidden && !dragging) View.INVISIBLE else View.VISIBLE
        }
    }
}
