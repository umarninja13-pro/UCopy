package com.umkt.ucopy.ui.markdown

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ReplacementSpan
import android.widget.TextView
import java.lang.ref.WeakReference

internal class TableSpan(
    private val head: List<CharSequence>,
    private val body: List<List<CharSequence>>,
    private val aligns: List<Layout.Alignment>,
    private val density: Float,
    private val fallbackWidth: Int
) : ReplacementSpan() {

    var host: WeakReference<TextView>? = null
    var fit = false
    var layered = false

    class Hit(val r: Int, val c: Int, val offset: Int)

    var selFrom = -1
        private set
    var selTo = -1
        private set
    private var selColor = 0x553F51B5
    private val selPath = Path()
    private val selPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var rowTops = IntArray(0)
    private var colW = IntArray(0)
    var scrollX = 0

    private var builtWidth = -1
    private var builtSize = -1f
    private var layouts: List<List<StaticLayout>> = emptyList()
    private var colX = IntArray(0)
    private var rowH = IntArray(0)
    private var totalH = 0
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val clip = Path()

    private fun dp(v: Float): Int = (v * density + 0.5f).toInt()

    fun available(): Int {
        val view = host?.get()
        val w = if (view != null) view.width - view.paddingLeft - view.paddingRight else 0
        return if (w > 0) w else fallbackWidth
    }

    fun stale(): Boolean = builtWidth != tableWidth(available())

    private fun tableWidth(viewport: Int): Int =
        if (fit) viewport else maxOf(viewport, dp(152f) * head.size)

    fun height(): Int = totalH

    fun maxScroll(): Int = maxOf(0, tableWidth(available()) - available())

    private fun cellText(r: Int, c: Int): CharSequence = if (r == 0) head[c] else body[r - 1][c]

    fun plain(): String =
        (listOf(head) + body).joinToString("\n") { row -> row.joinToString("\t") { it.toString() } }

    fun hit(px: Float, py: Float): Hit? {
        if (layouts.isEmpty()) return null
        val ty = py - dp(8f)
        val r = rowTops.indices.firstOrNull { ty >= rowTops[it] && ty < rowTops[it] + rowH[it] } ?: return null
        val c = colX.indices.firstOrNull { px >= colX[it] && px < colX[it] + colW[it] } ?: return null
        val layout = layouts[r][c]
        val ly = (ty - rowTops[r] - dp(6f)).toInt().coerceIn(0, maxOf(0, layout.height - 1))
        val lx = (px - colX[c] - dp(8f)).coerceIn(0f, layout.width.toFloat())
        val offset = layout.getOffsetForHorizontal(layout.getLineForVertical(ly), lx)
        return Hit(r, c, offset)
    }

    private fun cellStart(r: Int, c: Int): Int {
        var pos = 0
        val rows = listOf(head) + body
        for (i in 0..r) {
            val row = rows[i]
            val last = if (i == r) c else row.size
            for (j in 0 until last) pos += row[j].length + 1
        }
        return pos
    }

    private fun cellOf(g: Int): IntArray {
        val rows = listOf(head) + body
        var pos = 0
        for (r in rows.indices) for (c in rows[r].indices) {
            val len = rows[r][c].length
            if (g <= pos + len) return intArrayOf(r, c, pos)
            pos += len + 1
        }
        val r = rows.size - 1
        val c = rows[r].size - 1
        return intArrayOf(r, c, pos - rows[r][c].length - 1)
    }

    fun pick(r: Int, c: Int, offset: Int, color: Int) {
        val bounds = ReaderTextActions.wordBounds(cellText(r, c), offset)
        val base = cellStart(r, c)
        selFrom = base + bounds.first
        selTo = base + bounds.second
        selColor = color
    }

    fun pickCell() {
        if (selFrom < 0) return
        val cell = cellOf(selFrom)
        selFrom = cell[2]
        selTo = cell[2] + cellText(cell[0], cell[1]).length
    }

    fun pickAll() {
        selFrom = 0
        selTo = plain().length
    }

    fun setRange(from: Int, to: Int) {
        selFrom = from
        selTo = to
    }

    fun clearSel() {
        selFrom = -1
        selTo = -1
    }

    fun selectedText(): CharSequence {
        if (selFrom < 0) return ""
        val all = plain()
        return all.substring(selFrom.coerceIn(0, all.length), selTo.coerceIn(0, all.length))
    }

    fun globalAt(px: Float, py: Float): Int {
        if (layouts.isEmpty()) return 0
        val ty = py - dp(8f)
        var r = rowTops.indices.lastOrNull { ty >= rowTops[it] } ?: 0
        r = r.coerceIn(0, rowTops.size - 1)
        val c = (colX.indices.lastOrNull { px >= colX[it] } ?: 0).coerceIn(0, colX.size - 1)
        val layout = layouts[r][c]
        val ly = (ty - rowTops[r] - dp(6f)).toInt().coerceIn(0, maxOf(0, layout.height - 1))
        val lx = (px - colX[c] - dp(8f)).coerceIn(0f, layout.width.toFloat())
        val offset = layout.getOffsetForHorizontal(layout.getLineForVertical(ly), lx)
        return cellStart(r, c) + offset
    }

    fun pointOf(g: Int): FloatArray {
        val cell = cellOf(g)
        val layout = layouts[cell[0]][cell[1]]
        val off = (g - cell[2]).coerceIn(0, layout.text.length)
        val line = layout.getLineForOffset(off)
        val x = colX[cell[1]] + dp(8f) + layout.getPrimaryHorizontal(off) - scrollX
        val y = dp(8f) + rowTops[cell[0]] + dp(6f) + layout.getLineBottom(line)
        return floatArrayOf(x, y.toFloat())
    }

    fun selRect(): Rect {
        val viewport = available()
        val margin = dp(8f)
        if (selFrom < 0) return Rect(0, margin, viewport, maxOf(margin + 1, totalH - margin))
        val first = cellOf(selFrom)
        val last = cellOf(maxOf(selFrom, selTo - 1))
        if (first[0] != last[0] || first[1] != last[1]) return Rect(0, margin, viewport, maxOf(margin + 1, totalH - margin))
        val c = first[1]
        val r = first[0]
        val left = (colX[c] - scrollX).coerceIn(0, viewport)
        val right = (colX[c] + colW[c] - scrollX).coerceIn(left + 1, maxOf(left + 1, viewport))
        return Rect(left, margin + rowTops[r], right, margin + rowTops[r] + rowH[r])
    }

    private fun build(width: Int, paint: Paint) {
        if (width == builtWidth && paint.textSize == builtSize) return
        builtWidth = width
        builtSize = paint.textSize
        val tp = TextPaint(paint).apply { textSize = paint.textSize * 0.875f }
        val rows = listOf(head) + body
        val n = head.size
        val w = IntArray(n) { width / n }
        w[n - 1] += width - w.sum()
        val pad = dp(8f)
        val vpad = dp(6f)
        colW = w
        colX = IntArray(w.size)
        for (c in 1 until w.size) colX[c] = colX[c - 1] + w[c - 1]
        layouts = rows.map { row ->
            row.mapIndexed { c, cell ->
                StaticLayout.Builder.obtain(cell, 0, cell.length, TextPaint(tp), maxOf(1, w[c] - pad * 2))
                    .setAlignment(aligns[c])
                    .setIncludePad(false)
                    .build()
            }
        }
        rowH = IntArray(rows.size) { r -> (layouts[r].maxOf { it.height }) + vpad * 2 }
        rowTops = IntArray(rows.size)
        var acc = 0
        for (r in rows.indices) {
            rowTops[r] = acc
            acc += rowH[r] + if (r < rows.size - 1) (if (r == 0) dp(2f) else 1) else 0
        }
        totalH = rowH.sum() + dp(16f) + dp(2f) + (rows.size - 1)
    }

    override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
        val viewport = available()
        build(tableWidth(viewport), paint)
        if (fm != null) {
            val squeezed = (totalH / 1.5f).toInt() + 2
            fm.ascent = -squeezed
            fm.top = -squeezed
            fm.descent = 0
            fm.bottom = 0
        }
        return viewport
    }

    override fun draw(
        canvas: Canvas, text: CharSequence?, start: Int, end: Int,
        x: Float, top: Int, y: Int, bottom: Int, paint: Paint
    ) {
        if (!layered) render(canvas, x, top, paint)
    }

    fun render(canvas: Canvas, x: Float, top: Int, paint: Paint) {
        val viewport = available()
        val width = tableWidth(viewport)
        build(width, paint)
        scrollX = scrollX.coerceIn(0, maxScroll())
        val color = paint.color
        val alpha = { a: Int -> (color and 0x00FFFFFF) or (a shl 24) }
        val radius = dp(6f).toFloat()
        val margin = dp(8f)
        val tableTop = top + margin
        val tableBottom = tableTop + totalH - margin * 2
        val left = x - scrollX
        rect.set(left, tableTop.toFloat(), left + width, tableBottom.toFloat())
        val pad = dp(8f)
        val vpad = dp(6f)

        canvas.save()
        canvas.clipRect(x, top.toFloat(), x + viewport, (top + totalH).toFloat())
        canvas.save()
        clip.reset()
        clip.addRoundRect(rect, radius, radius, Path.Direction.CW)
        canvas.clipPath(clip)
        fill.color = alpha(30)
        canvas.drawRect(left, tableTop.toFloat(), left + width, tableTop + rowH[0] + dp(2f).toFloat(), fill)
        var rowTop = tableTop
        for (r in rowH.indices) {
            if (r > 0 && r % 2 == 0) {
                fill.color = alpha(14)
                canvas.drawRect(left, rowTop.toFloat(), left + width, (rowTop + rowH[r]).toFloat(), fill)
            }
            for (c in layouts[r].indices) {
                val layout = layouts[r][c]
                layout.paint.color = color
                canvas.save()
                canvas.translate(left + colX[c] + pad, (rowTop + vpad).toFloat())
                if (selFrom >= 0) {
                    val base = cellStart(r, c)
                    val len = layout.text.length
                    val from = (selFrom - base).coerceAtLeast(0)
                    val to = (selTo - base).coerceAtMost(len)
                    if (to > from) {
                        layout.getSelectionPath(from, to, selPath)
                        selPaint.color = selColor
                        canvas.drawPath(selPath, selPaint)
                    }
                }
                layout.draw(canvas)
                canvas.restore()
            }
            rowTop += rowH[r]
            if (r < rowH.size - 1) {
                stroke.color = alpha(if (r == 0) 90 else 45)
                stroke.strokeWidth = if (r == 0) dp(2f).toFloat() else 1f
                canvas.drawLine(left, rowTop.toFloat(), left + width, rowTop.toFloat(), stroke)
                rowTop += if (r == 0) dp(2f) else 1
            }
        }
        stroke.color = alpha(55)
        stroke.strokeWidth = 1f
        for (c in 1 until colX.size) {
            val lineX = left + colX[c]
            canvas.drawLine(lineX, tableTop.toFloat(), lineX, tableBottom.toFloat(), stroke)
        }
        canvas.restore()
        stroke.color = alpha(90)
        stroke.strokeWidth = dp(1f).toFloat()
        rect.inset(stroke.strokeWidth / 2f, stroke.strokeWidth / 2f)
        canvas.drawRoundRect(rect, radius, radius, stroke)
        canvas.restore()
    }
}
