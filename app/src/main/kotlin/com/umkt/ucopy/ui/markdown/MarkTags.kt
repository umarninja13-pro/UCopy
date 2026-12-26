package com.umkt.ucopy.ui.markdown

internal object MarkTags {
    const val MARK_ON = '\uE010'
    const val MARK_OFF = '\uE011'
    const val KBD_ON = '\uE012'
    const val KBD_OFF = '\uE013'
    const val LABEL_ON = '\uE020'
    const val LABEL_OFF = '\uE021'

    private val opts = setOf(RegexOption.IGNORE_CASE)
    private val markOpen = Regex("<mark(\\s[^>]*)?>", opts)
    private val markClose = Regex("</mark\\s*>", opts)
    private val kbdOpen = Regex("<kbd(\\s[^>]*)?>", opts)
    private val kbdClose = Regex("</kbd\\s*>", opts)
    private val eqPair = Regex("(?<![\\w=])==(?=\\S)([^=\\n]+?)(?<=\\S)==(?![\\w=])")
    private val mathBlock = Regex("(?m)^[ \\t]*\\$\\$[ \\t]*\\n([\\s\\S]*?)\\n[ \\t]*\\$\\$[ \\t]*$")
    private val inline = Regex("`[^`\\n]*`")
    private val fenceOpen = Regex("^(\\s*)(```|~~~)\\s*([A-Za-z0-9_+#.-]*)[^\\n]*$")

    fun prepare(markdown: String, math: Boolean = true): String {
        val tagged = markdown.contains('<') || markdown.contains("==")
        val formula = math && markdown.contains("$$")
        val fenced = markdown.contains("```") || markdown.contains("~~~")
        if (!tagged && !formula && !fenced) return markdown
        var out = markdown
        if (formula) out = outsideFences(out) { mathBlock.replace(it) { m -> "```latex\n" + m.groupValues[1] + "\n```" } }
        if (tagged) out = outsideFences(out) { chunk -> outsideInline(HtmlTables.convert(chunk)) { tags(it) } }
        if (fenced) out = label(out)
        return out
    }

    private fun label(markdown: String): String {
        val lines = markdown.split("\n")
        val out = ArrayList<String>(lines.size + 8)
        var fenced = false
        for (line in lines) {
            val t = line.trimStart()
            val edge = t.startsWith("```") || t.startsWith("~~~")
            out.add(line)
            if (edge && !fenced) {
                fenced = true
                val m = fenceOpen.matchEntire(line.trimEnd('\r'))
                out.add((m?.groupValues?.get(1) ?: "") + LABEL_ON + (m?.groupValues?.get(3) ?: "") + LABEL_OFF)
            } else if (edge) {
                fenced = false
            }
        }
        return out.joinToString("\n")
    }

    private fun tags(text: String): String {
        var s = text
        if (s.contains('<')) {
            s = markOpen.replace(s, MARK_ON.toString())
            s = markClose.replace(s, MARK_OFF.toString())
            s = kbdOpen.replace(s, KBD_ON.toString())
            s = kbdClose.replace(s, KBD_OFF.toString())
        }
        if (s.contains("==")) s = eqPair.replace(s) { MARK_ON + it.groupValues[1] + MARK_OFF }
        return s
    }

    private fun outsideInline(text: String, f: (String) -> String): String {
        if (!text.contains('`')) return f(text)
        val sb = StringBuilder()
        var last = 0
        for (m in inline.findAll(text)) {
            sb.append(f(text.substring(last, m.range.first)))
            sb.append(m.value)
            last = m.range.last + 1
        }
        sb.append(f(text.substring(last)))
        return sb.toString()
    }

    private fun outsideFences(markdown: String, f: (String) -> String): String {
        if (!markdown.contains("```") && !markdown.contains("~~~")) return f(markdown)
        val out = ArrayList<String>()
        val buffer = ArrayList<String>()
        var fenced = false
        fun flush() {
            if (buffer.isEmpty()) return
            out.add(f(buffer.joinToString("\n")))
            buffer.clear()
        }
        for (line in markdown.split("\n")) {
            val t = line.trimStart()
            val edge = t.startsWith("```") || t.startsWith("~~~")
            when {
                edge && !fenced -> { flush(); fenced = true; out.add(line) }
                edge -> { fenced = false; out.add(line) }
                fenced -> out.add(line)
                else -> buffer.add(line)
            }
        }
        flush()
        return out.joinToString("\n")
    }
}
