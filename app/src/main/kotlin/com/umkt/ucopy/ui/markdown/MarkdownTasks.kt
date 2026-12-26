package com.umkt.ucopy.ui.markdown

internal object MarkdownTasks {
    private val MARKER = Regex(
        "^[ \\t]*(?:>[ \\t]*)*(?:#{1,6}[ \\t]+)?(?:(?:[-*+]|\\d{1,9}[.)])[ \\t]+)?\\[([ xX])\\](?=[ \\t]|$)"
    )
    private val FENCE = Regex("^ {0,3}(```|~~~)")

    fun toggle(markdown: String, index: Int, expectedTotal: Int): String? {
        val found = ArrayList<Int>()
        var offset = 0
        var fence: String? = null
        for (line in markdown.split("\n")) {
            val f = FENCE.find(line)
            if (f != null) {
                val mark = f.groupValues[1]
                if (fence == null) fence = mark else if (fence == mark) fence = null
            } else if (fence == null) {
                val m = MARKER.find(line)
                if (m != null) found.add(offset + m.groups[1]!!.range.first)
            }
            offset += line.length + 1
        }
        if (found.size != expectedTotal || index !in found.indices) return null
        val at = found[index]
        val flipped = if (markdown[at] == ' ') 'x' else ' '
        return markdown.substring(0, at) + flipped + markdown.substring(at + 1)
    }
}
