package com.umkt.ucopy.ui.markdown

import android.content.Context
import android.graphics.Typeface
import android.text.Layout
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewConfiguration
import android.widget.OverScroller
import android.widget.TextView
import io.noties.markwon.Markwon
import java.lang.ref.WeakReference
import java.util.WeakHashMap

internal object TableSplit {
    class Raw(val head: List<String>, val aligns: List<Layout.Alignment>, val rows: List<List<String>>)

    private val separator = Regex("^\\s*\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)*\\|?\\s*$")
    private val bound = WeakHashMap<TextView, Boolean>()

    private fun token(i: Int) = "UCTABLEMARK${i}X"

    private fun cells(line: String): List<String> {
        var s = line.trim()
        if (s.startsWith("|")) s = s.substring(1)
        if (s.endsWith("|") && !s.endsWith("\\|")) s = s.dropLast(1)
        val out = ArrayList<String>()
        val cur = StringBuilder()
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length && s[i + 1] == '|') {
                cur.append('|')
                i += 2
                continue
            }
            if (ch == '|') {
                out.add(cur.toString().trim())
                cur.setLength(0)
            } else {
                cur.append(ch)
            }
            i++
        }
        out.add(cur.toString().trim())
        return out
    }

    private fun alignOf(cell: String): Layout.Alignment = when {
        cell.startsWith(":") && cell.endsWith(":") -> Layout.Alignment.ALIGN_CENTER
        cell.endsWith(":") -> Layout.Alignment.ALIGN_OPPOSITE
        else -> Layout.Alignment.ALIGN_NORMAL
    }

    fun extract(markdown: String, out: MutableList<Raw>): String {
        if (!markdown.contains('|')) return markdown
        val lines = markdown.split("\n")
        val result = ArrayList<String>(lines.size)
        var fence = false
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trimStart()
            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) fence = !fence
            val isStart = !fence && line.contains('|') && i + 1 < lines.size &&
                lines[i + 1].contains('|') && lines[i + 1].contains('-') && separator.matches(lines[i + 1])
            if (!isStart) {
                result.add(line)
                i++
                continue
            }
            val head = cells(line)
            val sep = cells(lines[i + 1])
            if (head.size != sep.size) {
                result.add(line)
                i++
                continue
            }
            val rows = ArrayList<List<String>>()
            var j = i + 2
            while (j < lines.size && lines[j].isNotBlank() && lines[j].contains('|')) {
                val row = cells(lines[j])
                rows.add(List(head.size) { c -> row.getOrElse(c) { "" } })
                j++
            }
            result.add("")
            result.add(token(out.size))
            result.add("")
            out.add(Raw(head, sep.map { alignOf(it) }, rows))
            i = j
        }
        return result.joinToString("\n")
    }

    private fun cell(markdown: String, markwon: Markwon, bold: Boolean): CharSequence {
        val parsed: CharSequence = try {
            markwon.toMarkdown(markdown)
        } catch (e: Exception) {
            markdown
        }
        val sb = SpannableStringBuilder(parsed)
        MarkSpans.render(sb)
        while (sb.isNotEmpty() && sb[sb.length - 1].isWhitespace()) sb.delete(sb.length - 1, sb.length)
        if (bold && sb.isNotEmpty()) sb.setSpan(StyleSpan(Typeface.BOLD), 0, sb.length, Spannable.SPAN_INCLUSIVE_INCLUSIVE)
        return sb
    }

    fun inject(builder: SpannableStringBuilder, tables: List<Raw>, markwon: Markwon, context: Context) {
        if (tables.isEmpty()) return
        val density = context.resources.displayMetrics.density
        val fallback = context.resources.displayMetrics.widthPixels - (32 * density).toInt()
        tables.forEachIndexed { index, raw ->
            val key = token(index)
            val start = builder.toString().indexOf(key)
            if (start < 0) return@forEachIndexed
            builder.replace(start, start + key.length, "\uFFFC")
            val span = TableSpan(
                head = raw.head.map { cell(it, markwon, true) },
                body = raw.rows.map { row -> row.map { cell(it, markwon, false) } },
                aligns = raw.aligns,
                density = density,
                fallbackWidth = fallback
            )
            builder.setSpan(span, start, start + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private var target: TableSpan? = null
    private var startX = 0f
    private var startY = 0f
    private var startScroll = 0
    private var dragging = false
    private var tracker: VelocityTracker? = null
    private var scroller: OverScroller? = null
    private var fling: Runnable? = null
    private val layers = WeakHashMap<TextView, TableLayer>()

    private fun hit(view: TextView, e: MotionEvent): TableSpan? {
        val layout = view.layout ?: return null
        val text = view.text as? Spanned ?: return null
        val y = (e.y - view.totalPaddingTop).toInt()
        if (y < 0 || y > layout.height) return null
        val line = layout.getLineForVertical(y)
        val spans = text.getSpans(layout.getLineStart(line), layout.getLineEnd(line), TableSpan::class.java)
        return spans.firstOrNull()
    }

    private fun redraw(view: TextView) {
        val layer = layers[view]
        if (layer != null) layer.invalidate() else view.invalidate()
    }

    private fun stopFling(view: TextView) {
        fling?.let { view.removeCallbacks(it) }
        fling = null
        scroller?.abortAnimation()
    }

    private fun startFling(view: TextView, span: TableSpan, velocity: Float) {
        val s = scroller ?: OverScroller(view.context).also { scroller = it }
        s.fling(span.scrollX, 0, (-velocity).toInt(), 0, 0, span.maxScroll(), 0, 0)
        val step = object : Runnable {
            override fun run() {
                if (!s.computeScrollOffset()) {
                    fling = null
                    return
                }
                span.scrollX = s.currX.coerceIn(0, span.maxScroll())
                redraw(view)
                view.postOnAnimation(this)
            }
        }
        fling = step
        view.postOnAnimation(step)
    }

    class Cell(val span: TableSpan, val r: Int, val c: Int, val offset: Int, val start: Int)

    fun cellAt(view: TextView, e: MotionEvent): Cell? {
        val layout = view.layout ?: return null
        val text = view.text as? Spanned ?: return null
        val y = (e.y - view.totalPaddingTop).toInt()
        if (y < 0 || y > layout.height) return null
        val line = layout.getLineForVertical(y)
        val span = text.getSpans(layout.getLineStart(line), layout.getLineEnd(line), TableSpan::class.java).firstOrNull() ?: return null
        val px = e.x - view.totalPaddingLeft + span.scrollX
        val py = e.y - view.totalPaddingTop - layout.getLineTop(line)
        val hit = span.hit(px, py) ?: return null
        return Cell(span, hit.r, hit.c, hit.offset, text.getSpanStart(span))
    }

    fun plain(text: Spanned, start: Int, end: Int): String {
        val out = StringBuilder()
        var i = start
        while (i < end) {
            val table = if (text[i] == '\uFFFC') text.getSpans(i, i + 1, TableSpan::class.java).firstOrNull() else null
            if (table != null) out.append(table.plain()) else out.append(text[i])
            i++
        }
        return out.toString()
    }

    fun touching(): Boolean = target != null

    fun drag(view: TextView, e: MotionEvent, onStart: () -> Unit = {}) {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                stopFling(view)
                target = hit(view, e)
                startX = e.x
                startY = e.y
                startScroll = target?.scrollX ?: 0
                dragging = false
                tracker?.recycle()
                tracker = if (target != null) VelocityTracker.obtain().also { it.addMovement(e) } else null
            }
            MotionEvent.ACTION_MOVE -> {
                val span = target ?: return
                tracker?.addMovement(e)
                val dx = e.x - startX
                val dy = e.y - startY
                if (!dragging) {
                    val slop = ViewConfiguration.get(view.context).scaledTouchSlop
                    if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy)) {
                        dragging = true
                        onStart()
                        view.parent?.requestDisallowInterceptTouchEvent(true)
                    } else {
                        if (Math.abs(dy) > slop) target = null
                        return
                    }
                }
                span.scrollX = (startScroll - dx.toInt()).coerceIn(0, span.maxScroll())
                redraw(view)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val span = target
                val t = tracker
                if (dragging && span != null && t != null && e.actionMasked == MotionEvent.ACTION_UP) {
                    t.addMovement(e)
                    t.computeCurrentVelocity(1000, ViewConfiguration.get(view.context).scaledMaximumFlingVelocity.toFloat())
                    if (Math.abs(t.xVelocity) > ViewConfiguration.get(view.context).scaledMinimumFlingVelocity) {
                        startFling(view, span, t.xVelocity)
                    }
                }
                t?.recycle()
                tracker = null
                target = null
                dragging = false
            }
        }
    }

    fun bind(view: TextView, fit: Boolean, layer: TableLayer? = null) {
        val text = view.text as? Spanned ?: return
        val spans = text.getSpans(0, text.length, TableSpan::class.java)
        if (spans.isEmpty()) return
        spans.forEach {
            it.host = WeakReference(view)
            it.fit = fit
            it.layered = layer != null
        }
        if (layer != null) {
            layers[view] = layer
            layer.refresh()
        }
        if (bound.put(view, true) == null) {
            view.addOnLayoutChangeListener { v, left, _, right, _, oldLeft, _, oldRight, _ ->
                if (right - left != oldRight - oldLeft) refresh(v as TextView)
                layers[v as TextView]?.invalidate()
            }
        }
        view.post { refresh(view) }
    }

    private fun refresh(view: TextView) {
        val text = view.text as? Spanned ?: return
        val spans = text.getSpans(0, text.length, TableSpan::class.java)
        if (spans.any { it.stale() }) view.setText(text, TextView.BufferType.SPANNABLE)
    }
}
