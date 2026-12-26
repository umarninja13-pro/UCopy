package com.umkt.ucopy.ui.markdown

import android.text.Spanned

internal object PreviewCache {
    private class Entry(
        val markdown: String,
        val linkColor: Int,
        val tasks: Boolean,
        val spanned: Spanned
    )

    @Volatile
    private var entry: Entry? = null

    fun get(markdown: String, linkColor: Int, tasks: Boolean): Spanned? {
        val e = entry ?: return null
        return if (e.linkColor == linkColor && e.tasks == tasks && e.markdown == markdown) e.spanned else null
    }

    fun put(markdown: String, linkColor: Int, tasks: Boolean, spanned: Spanned) {
        entry = Entry(markdown, linkColor, tasks, spanned)
    }

    fun clear() {
        entry = null
    }
}
