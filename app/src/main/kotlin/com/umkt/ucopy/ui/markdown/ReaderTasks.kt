package com.umkt.ucopy.ui.markdown

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.LeadingMarginSpan
import io.noties.markwon.core.spans.BulletListItemSpan
import io.noties.markwon.core.spans.CodeBlockSpan

internal object ReaderTasks {
    private const val OPEN = '☐'
    private const val DONE = '☑'
    private val LINE_MARKER = Regex("(?m)^\\[([ xX])\\](?=[ \\t]|$)")

    private class Margin(val start: Int, val end: Int, val width: Int, val flags: Int)

    fun render(builder: SpannableStringBuilder, accent: Int) {
        val matches = LINE_MARKER.findAll(builder).toList()
        for (m in matches.asReversed()) {
            val start = m.range.first
            if (builder.getSpans(start, start + 1, CodeBlockSpan::class.java).isNotEmpty()) continue
            val done = m.groupValues[1] != " "
            val margins = ArrayList<Margin>()
            for (bullet in builder.getSpans(start, start + 1, BulletListItemSpan::class.java)) {
                margins.add(
                    Margin(
                        builder.getSpanStart(bullet),
                        builder.getSpanEnd(bullet),
                        bullet.getLeadingMargin(true),
                        builder.getSpanFlags(bullet)
                    )
                )
                builder.removeSpan(bullet)
            }
            builder.replace(start, start + 3, if (done) DONE.toString() else OPEN.toString())
            for (margin in margins) {
                builder.setSpan(
                    LeadingMarginSpan.Standard(margin.width),
                    margin.start,
                    (margin.end - 2).coerceAtLeast(margin.start + 1),
                    margin.flags
                )
            }
            if (done) builder.setSpan(ForegroundColorSpan(accent), start, start + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    fun indexAt(text: CharSequence, offset: Int): Pair<Int, Int>? {
        val n = text.length
        if (n == 0) return null
        val o = offset.coerceIn(0, n)
        var ls = o
        while (ls > 0 && text[ls - 1] != '\n') ls--
        if (ls >= n || !isMarker(text[ls]) || o > ls + 1) return null
        var index = 0
        var total = 0
        var p = 0
        while (p < n) {
            if (isMarker(text[p])) {
                if (p < ls) index++
                total++
            }
            var q = p
            while (q < n && text[q] != '\n') q++
            p = q + 1
        }
        return index to total
    }

    private fun isMarker(c: Char): Boolean = c == OPEN || c == DONE
}
