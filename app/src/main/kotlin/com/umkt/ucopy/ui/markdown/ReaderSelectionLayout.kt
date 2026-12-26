package com.umkt.ucopy.ui.markdown

import android.content.Context
import android.graphics.Rect
import android.text.Spannable
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ClickableSpan
import android.util.TypedValue
import android.view.ActionMode
import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.doOnPreDraw
import androidx.core.view.WindowInsetsCompat

internal class ReaderSelectionLayout(context: Context) : FrameLayout(context), ReaderSelectionHost {

    private val density = context.resources.displayMetrics.density
    private val scrollView = ScrollView(context)
    private val textView = TextView(context)
    private val tableLayer = TableLayer(context, textView)
    private val codeLayer = CodeLayer(context, textView)
    private var tableSel: TableSpan? = null
    private val tableHandles = TableHandles(textView, scrollView, density)
    private val content = FrameLayout(context)
    private val startHandle = ReaderHandleView(context) { event -> onHandleTouch(true, event) }
    private val endHandle = ReaderHandleView(context) { event -> onHandleTouch(false, event) }
    private var highlightSpan: BackgroundColorSpan? = null
    private var selStart = -1
    private var selEnd = -1
    private var anchorStart = -1
    private var anchorEnd = -1
    private var actionMode: ActionMode? = null
    private var finishingMode = false
    private var dragMode = DRAG_NONE
    private var fingerX = 0f
    private var fingerY = 0f
    private var tickerRunning = false

    var onTap: () -> Unit = {}

    var onScrollFraction: (Float) -> Unit = {}
    var onTaskToggle: ((Int, Int) -> Unit)? = null
    var onSelectionActive: (Boolean) -> Unit = {}
    var onFindCount: (Int) -> Unit = {}
    var onRatio: (Float) -> Unit = {}
    var markwon: io.noties.markwon.Markwon? = null
    var findColor: Int = 0x55FFC107
    var findCurrentColor: Int = 0xAAFFC107.toInt()
    private var selectionReported = false
    private var initialScrollDone = false
    private val findSpans = ArrayList<BackgroundColorSpan>()
    private val findStarts = ArrayList<Int>()
    private var lastFindQuery = ""
    private var lastFindIndex = -1
    private var lastFindTag: Any? = null
    private var lastFindCount = -1

    var highlightColor: Int = 0x553F51B5
        set(value) {
            field = value
            if (hasSelection()) applyHighlight()
        }

    var handleColor: Int = 0xFF3F51B5.toInt()
        set(value) {
            field = value
            startHandle.setColor(value)
            endHandle.setColor(value)
        }

    val contentTag: Any?
        get() = textView.tag

    private fun dp(value: Int): Int = (value * density).toInt()

    private var lastTickNanos = 0L
    private var scrollRemainder = 0f

    private val tick = object : Runnable {
        override fun run() {
            if (dragMode == DRAG_NONE) {
                tickerRunning = false
                return
            }
            val now = System.nanoTime()
            val dt = ((now - lastTickNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastTickNanos = now
            scrollStep(dt)
            postOnAnimation(this)
        }
    }

    private val toolbarCallback = ReaderToolbarCallback(this, context)

    init {
        textView.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        textView.setLineSpacing(0f, 1.5f)
        textView.textDirection = View.TEXT_DIRECTION_FIRST_STRONG
        textView.setPadding(0, dp(8), 0, dp(120))
        textView.setTextIsSelectable(false)

        val gestures = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onSingleTapUp(e: MotionEvent): Boolean {
                handleTap(e)
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                handleLongPress(e)
            }
        })
        textView.setOnTouchListener { _, event ->
            TableSplit.drag(textView, event) { if (tableSel != null) clearSelection() }
            if (TableSplit.touching()) reportSelection(true)
            else if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                if (!hasSelection()) reportSelection(false)
            }
            gestures.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_MOVE -> if (dragMode == DRAG_LONGPRESS) {
                    fingerX = event.x
                    fingerY = event.y - scrollView.scrollY
                    applyDrag()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (dragMode == DRAG_LONGPRESS) endDrag()
            }
            true
        }

        scrollView.isVerticalScrollBarEnabled = true
        scrollView.overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        content.addView(textView)
        content.addView(tableLayer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        content.addView(codeLayer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        scrollView.addView(content)
        scrollView.setOnScrollChangeListener { _, _, _, _, _ -> onScrolled() }
        addView(scrollView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        startHandle.setColor(handleColor)
        endHandle.setColor(handleColor)
        for (handle in listOf(startHandle, endHandle)) {
            handle.visibility = View.GONE
            addView(handle, FrameLayout.LayoutParams(dp(HANDLE_WIDTH), dp(HANDLE_HEIGHT)))
        }
    }

    fun setContent(spanned: Spanned) {
        clearSelection()
        val renderer = markwon
        if (renderer != null) renderer.setParsedMarkdown(textView, spanned)
        else textView.setText(spanned, TextView.BufferType.SPANNABLE)
        TableSplit.bind(textView, false, tableLayer)
        codeLayer.refresh()
        textView.tag = spanned
        findSpans.clear()
        lastFindTag = null
    }

    fun setTextColor(color: Int) {
        if (textView.currentTextColor != color) textView.setTextColor(color)
    }

    fun setNativeBar(enabled: Boolean) {
        if (scrollView.isVerticalScrollBarEnabled != enabled) scrollView.isVerticalScrollBarEnabled = enabled
    }

    fun scrollToFraction(fraction: Float) {
        val range = textView.height - scrollView.height
        if (range > 0) scrollView.scrollTo(0, (range * fraction.coerceIn(0f, 1f)).toInt())
    }

    override fun hasSelection(): Boolean = selStart >= 0 && selEnd > selStart

    override fun selectedText(): CharSequence {
        val table = tableSel
        if (table != null) return table.selectedText()
        val spanned = textView.text as? Spanned ?: return textView.text.subSequence(selStart, selEnd)
        return TableSplit.plain(spanned, selStart, selEnd)
    }

    override fun selectAll() {
        val table = tableSel
        if (table != null) {
            table.pickAll()
            tableLayer.invalidate()
            actionMode?.invalidateContentRect()
            return
        }
        setSelection(0, textView.text.length)
    }

    override fun selectParagraph() {
        val table = tableSel
        if (table != null) {
            table.pickCell()
            tableLayer.invalidate()
            actionMode?.invalidateContentRect()
            return
        }
        val bounds = ReaderTextActions.paragraphBounds(textView.text, selStart, selEnd)
        setSelection(bounds.first, bounds.second)
    }

    override fun onToolbarDestroyed() {
        actionMode = null
        if (!finishingMode) clearSelection()
    }

    private fun handleTap(e: MotionEvent) {
        if (!hasSelection() && codeLayer.tap(e)) return
        if (hasSelection()) {
            clearSelection()
            return
        }
        val layout = textView.layout
        val spanned = textView.text as? Spanned
        if (layout != null && spanned != null) {
            val y = (e.y - textView.totalPaddingTop).toInt()
            val x = e.x - textView.totalPaddingLeft
            val line = layout.getLineForVertical(y)
            if (x >= layout.getLineLeft(line) && x <= layout.getLineRight(line)) {
                val offset = layout.getOffsetForHorizontal(line, x)
                val link = spanned.getSpans(offset, offset, ClickableSpan::class.java).firstOrNull()
                if (link != null) {
                    link.onClick(textView)
                    return
                }
                val toggle = onTaskToggle
                if (toggle != null) {
                    val marker = ReaderTasks.indexAt(spanned, offset)
                    if (marker != null) {
                        toggle(marker.first, marker.second)
                        return
                    }
                }
            }
        }
        onTap()
    }

    private fun handleLongPress(e: MotionEvent) {
        val length = textView.text.length
        if (length == 0) return
        val cell = TableSplit.cellAt(textView, e)
        if (cell != null) {
            cell.span.pick(cell.r, cell.c, cell.offset, highlightColor)
            tableSel = cell.span
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            setSelection(cell.start, cell.start + 1)
            tableLayer.invalidate()
            return
        }
        val offset = textView.getOffsetForPosition(e.x, e.y)
        val bounds = ReaderTextActions.wordBounds(textView.text, offset)
        anchorStart = bounds.first
        anchorEnd = bounds.second
        textView.parent?.requestDisallowInterceptTouchEvent(true)
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        dragMode = DRAG_LONGPRESS
        fingerX = e.x
        fingerY = e.y - scrollView.scrollY
        setSelection(anchorStart, anchorEnd)
        startTicker()
    }

    private fun onHandleTouch(isStart: Boolean, e: MotionEvent) {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                dragMode = if (isStart) DRAG_START else DRAG_END
                trackRaw(e)
                hideToolbar()
                startTicker()
            }
            MotionEvent.ACTION_MOVE -> {
                trackRaw(e)
                applyDrag()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> endDrag()
        }
    }

    private fun trackRaw(e: MotionEvent) {
        val location = IntArray(2)
        getLocationOnScreen(location)
        fingerX = e.rawX - location[0]
        fingerY = e.rawY - location[1]
    }

    private fun applyDrag() {
        if (!hasSelection()) return
        val tableNow = tableSel
        if (tableNow != null) {
            tableHandles.drag(tableNow, dragMode == DRAG_START, fingerX, fingerY + scrollView.scrollY - dp(HANDLE_TOUCH_OFFSET))
            tableLayer.invalidate()
            positionHandles()
            return
        }
        if (dragMode != DRAG_NONE) startTicker()
        val localY = fingerY + scrollView.scrollY
        when (dragMode) {
            DRAG_LONGPRESS -> {
                val offset = textView.getOffsetForPosition(fingerX, localY)
                when {
                    offset >= anchorEnd -> setSelection(anchorStart, maxOf(offset, anchorEnd))
                    offset <= anchorStart -> setSelection(minOf(offset, anchorStart), anchorEnd)
                    else -> setSelection(anchorStart, anchorEnd)
                }
            }
            DRAG_START -> {
                val offset = textView.getOffsetForPosition(fingerX, localY - dp(HANDLE_TOUCH_OFFSET))
                if (offset < selEnd) setSelection(offset, selEnd)
            }
            DRAG_END -> {
                val offset = textView.getOffsetForPosition(fingerX, localY - dp(HANDLE_TOUCH_OFFSET))
                if (offset > selStart) setSelection(selStart, offset)
            }
        }
    }

    private fun endDrag() {
        dragMode = DRAG_NONE
        showToolbar()
    }

    private fun setSelection(start: Int, end: Int) {
        selStart = start
        selEnd = end
        applyHighlight()
        positionHandles()
        if (actionMode == null) {
            actionMode = startActionMode(toolbarCallback, ActionMode.TYPE_FLOATING)
        }
        if (dragMode != DRAG_NONE) hideToolbar() else actionMode?.invalidateContentRect()
        reportSelection(true)
    }

    private fun applyHighlight() {
        if (tableSel != null) return
        val spannable = textView.text as? Spannable ?: return
        highlightSpan?.let { spannable.removeSpan(it) }
        val span = BackgroundColorSpan(highlightColor)
        spannable.setSpan(span, selStart, selEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        highlightSpan = span
    }

    override fun clearSelection() {
        tableSel?.let {
            it.clearSel()
            tableLayer.invalidate()
        }
        tableSel = null
        val spannable = textView.text as? Spannable
        highlightSpan?.let { spannable?.removeSpan(it) }
        highlightSpan = null
        selStart = -1
        selEnd = -1
        dragMode = DRAG_NONE
        startHandle.visibility = View.GONE
        endHandle.visibility = View.GONE
        finishToolbar()
        reportSelection(false)
    }

    private fun finishToolbar() {
        val mode = actionMode ?: return
        finishingMode = true
        actionMode = null
        mode.finish()
        finishingMode = false
    }

    private fun hideToolbar() {
        actionMode?.hide(ActionMode.DEFAULT_HIDE_DURATION.toLong())
    }

    private fun showToolbar() {
        actionMode?.hide(0L)
        actionMode?.invalidateContentRect()
    }

    private fun positionHandles() {
        if (!hasSelection()) return
        val table = tableSel
        if (table != null) {
            tableHandles.place(table, startHandle, endHandle, dp(HANDLE_WIDTH), height, dp(HANDLE_HEIGHT), dragMode != DRAG_NONE)
            return
        }
        placeHandle(startHandle, selStart)
        placeHandle(endHandle, selEnd)
    }

    private fun placeHandle(handle: View, offset: Int) {
        val layout = textView.layout ?: return
        val line = layout.getLineForOffset(offset)
        val x = layout.getPrimaryHorizontal(offset) + textView.totalPaddingLeft
        val y = layout.getLineBottom(line) + textView.totalPaddingTop - scrollView.scrollY
        handle.translationX = x - dp(HANDLE_WIDTH) / 2f
        handle.translationY = y.toFloat()
        val offscreen = y < 0 || y > height + dp(HANDLE_HEIGHT)
        handle.visibility = if (offscreen && dragMode == DRAG_NONE) View.INVISIBLE else View.VISIBLE
    }

    private fun onScrolled() {
        positionHandles()
        actionMode?.invalidateContentRect()
        val range = textView.height - scrollView.height
        if (range > 0) onScrollFraction((scrollView.scrollY.toFloat() / range).coerceIn(0f, 1f))
        if (textView.height > 0) onRatio(scrollView.height.toFloat() / textView.height)
    }

    private fun reportSelection(active: Boolean) {
        if (selectionReported == active) return
        selectionReported = active
        onSelectionActive(active)
    }

    fun applyInitialScroll(provider: () -> Float) {
        if (initialScrollDone) return
        initialScrollDone = true
        scrollView.doOnPreDraw {
            val fraction = provider().coerceIn(0f, 1f)
            val range = textView.height - scrollView.height
            if (fraction > 0f && range > 0) scrollView.scrollTo(0, (range * fraction).toInt())
        }
    }

    fun applyFind(query: String, index: Int) {
        val tag = textView.tag
        if (query == lastFindQuery && index == lastFindIndex && tag === lastFindTag) return
        val spannable = textView.text as? Spannable ?: return
        val rebuild = query != lastFindQuery || tag !== lastFindTag
        lastFindQuery = query
        lastFindIndex = index
        lastFindTag = tag
        for (span in findSpans) spannable.removeSpan(span)
        findSpans.clear()
        if (rebuild) {
            findStarts.clear()
            if (query.isNotEmpty()) {
                val text = spannable.toString()
                var from = text.indexOf(query, 0, ignoreCase = true)
                while (from >= 0) {
                    findStarts.add(from)
                    from = text.indexOf(query, from + query.length, ignoreCase = true)
                }
            }
            if (findStarts.size != lastFindCount) {
                lastFindCount = findStarts.size
                val count = findStarts.size
                post { onFindCount(count) }
            }
        }
        if (findStarts.isEmpty()) return
        val size = findStarts.size
        val current = ((index % size) + size) % size
        for (i in maxOf(0, current - FIND_SPAN_WINDOW)..minOf(size - 1, current + FIND_SPAN_WINDOW)) {
            val start = findStarts[i]
            val span = BackgroundColorSpan(if (i == current) findCurrentColor else findColor)
            spannable.setSpan(span, start, start + query.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            findSpans.add(span)
        }
        scrollToOffset(findStarts[current])
    }

    private fun scrollToOffset(offset: Int) {
        scrollView.doOnPreDraw {
            val layout = textView.layout ?: return@doOnPreDraw
            val line = layout.getLineForOffset(offset.coerceIn(0, textView.text.length))
            val y = layout.getLineTop(line) + textView.totalPaddingTop - scrollView.height / 3
            scrollView.smoothScrollTo(0, y.coerceAtLeast(0))
        }
    }

    override fun fillSelectionRect(outRect: Rect) {
        val layout = textView.layout
        val table = tableSel
        if (layout != null && table != null && hasSelection()) {
            val lineTop = layout.getLineTop(layout.getLineForOffset(selStart)) + textView.totalPaddingTop - scrollView.scrollY
            val box = table.selRect()
            val top = (lineTop + box.top).coerceIn(0, maxOf(0, height - 1))
            val bottom = (lineTop + box.bottom).coerceIn(top + 1, maxOf(top + 1, height))
            outRect.set(box.left + textView.totalPaddingLeft, top, box.right + textView.totalPaddingLeft, bottom)
            return
        }
        if (layout == null || !hasSelection()) {
            outRect.set(0, 0, 1, 1)
            return
        }
        val startLine = layout.getLineForOffset(selStart)
        val endLine = layout.getLineForOffset(selEnd)
        val startX = layout.getPrimaryHorizontal(selStart) + textView.totalPaddingLeft
        val endX = layout.getPrimaryHorizontal(selEnd) + textView.totalPaddingLeft
        val top = (layout.getLineTop(startLine) + textView.totalPaddingTop - scrollView.scrollY).coerceAtLeast(0)
        val bottom = (layout.getLineBottom(endLine) + textView.totalPaddingTop - scrollView.scrollY)
            .coerceAtMost(height).coerceAtLeast(top + 1)
        val left = if (startLine == endLine) minOf(startX, endX).toInt() else 0
        val right = if (startLine == endLine) maxOf(startX, endX).toInt() else width
        outRect.set(left, top, maxOf(right, left + 1), bottom)
    }

    private fun startTicker() {
        if (!tickerRunning) {
            tickerRunning = true
            lastTickNanos = System.nanoTime()
            scrollRemainder = 0f
            postOnAnimation(tick)
        }
    }

    private fun scrollStep(dt: Float) {
        val navInset = ViewCompat.getRootWindowInsets(this)
            ?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
        val zone = dp(AUTOSCROLL_ZONE).toFloat()
        val bottomLimit = height - navInset - zone
        val depth = when {
            fingerY > bottomLimit -> ((fingerY - bottomLimit) / zone).coerceIn(0f, 1f)
            fingerY < zone -> -((zone - fingerY) / zone).coerceIn(0f, 1f)
            else -> 0f
        }
        if (depth == 0f) {
            scrollRemainder = 0f
            return
        }
        val magnitude = kotlin.math.abs(depth)
        val dpPerSecond = AUTOSCROLL_MIN_SPEED + (AUTOSCROLL_MAX_SPEED - AUTOSCROLL_MIN_SPEED) * magnitude * magnitude
        scrollRemainder += (if (depth < 0f) -dpPerSecond else dpPerSecond) * density * dt
        val dy = scrollRemainder.toInt()
        if (dy == 0) return
        scrollRemainder -= dy
        val before = scrollView.scrollY
        scrollView.scrollBy(0, dy)
        if (scrollView.scrollY != before) applyDrag()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        tickerRunning = false
        finishToolbar()
        super.onDetachedFromWindow()
    }

    private companion object {
        const val DRAG_NONE = 0
        const val DRAG_LONGPRESS = 1
        const val DRAG_START = 2
        const val DRAG_END = 3
        const val HANDLE_WIDTH = 40
        const val HANDLE_HEIGHT = 48
        const val HANDLE_TOUCH_OFFSET = 28
        const val AUTOSCROLL_ZONE = 100
        const val FIND_SPAN_WINDOW = 250
        const val AUTOSCROLL_MIN_SPEED = 90f
        const val AUTOSCROLL_MAX_SPEED = 450f
    }
}
