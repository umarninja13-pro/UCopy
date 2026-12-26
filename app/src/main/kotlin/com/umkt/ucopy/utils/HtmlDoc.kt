package com.umkt.ucopy.utils

object HtmlDoc {
    private val fence = Regex("(?s)(```|~~~).*?(\\1|\\z)")
    private val inline = Regex("`[^`\\n]*`")

    fun isPage(content: String, body: Boolean = true): Boolean {
        if (!has(content, body)) return false
        if (!content.trimStart('\uFEFF', ' ', '\n', '\r', '\t').startsWith("<")) return false
        return has(inline.replace(fence.replace(content, ""), ""), body)
    }

    private fun has(text: String, body: Boolean): Boolean =
        text.contains("<html", ignoreCase = true) ||
            text.contains("<style", ignoreCase = true) ||
            (body && text.contains("<body", ignoreCase = true))
}
