package com.umkt.ucopy.ui.markdown

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.TypefaceSpan

internal object MarkSpans {
    private const val MARK_BG = 0x66FFC107
    private const val KBD_BG = 0x33808080

    fun render(sb: SpannableStringBuilder) {
        if (!has(sb)) return
        pair(sb, MarkTags.MARK_ON, MarkTags.MARK_OFF) { from, to ->
            sb.setSpan(BackgroundColorSpan(MARK_BG), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        pair(sb, MarkTags.KBD_ON, MarkTags.KBD_OFF) { from, to ->
            sb.setSpan(TypefaceSpan("monospace"), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(BackgroundColorSpan(KBD_BG), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(RelativeSizeSpan(0.9f), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun has(sb: CharSequence): Boolean {
        for (i in sb.indices) if (sb[i] in MarkTags.MARK_ON..MarkTags.KBD_OFF) return true
        return false
    }

    private fun pair(sb: SpannableStringBuilder, on: Char, off: Char, mark: (Int, Int) -> Unit) {
        while (true) {
            val a = sb.indexOf(on)
            if (a < 0) break
            val b = sb.indexOf(off, a + 1)
            if (b < 0) {
                sb.delete(a, a + 1)
                continue
            }
            sb.delete(b, b + 1)
            sb.delete(a, a + 1)
            if (b - 1 > a) mark(a, b - 1)
        }
        var stray = sb.indexOf(off)
        while (stray >= 0) {
            sb.delete(stray, stray + 1)
            stray = sb.indexOf(off)
        }
    }
}
