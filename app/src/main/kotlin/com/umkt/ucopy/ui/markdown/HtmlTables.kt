package com.umkt.ucopy.ui.markdown

import org.jsoup.Jsoup
import org.jsoup.nodes.TextNode

internal object HtmlTables {
    private val opts = setOf(RegexOption.IGNORE_CASE)
    private val tableTag = Regex("</?table\\b[^>]*>", opts)
    private val item = Regex("<li\\b[^>]*>([\\s\\S]*?)</li\\s*>", opts)
    private val block = Regex("</?(ul|ol|p|div|thead|tbody|tfoot)\\b[^>]*>", opts)
    private val lineBreak = Regex("\\s*\\n\\s*")
    private val tailBreak = Regex("(<br\\s*/?>\\s*)+$", opts)
    private val summary = Regex("<summary\\b[^>]*>([\\s\\S]*?)</summary\\s*>", opts)
    private val strong = Regex("</?(strong|b)\\s*>", opts)
    private val details = Regex("</?details\\b[^>]*>", opts)

    fun convert(text: String): String {
        val hasTable = text.contains("<table", ignoreCase = true)
        val hasDetails = text.contains("<details", ignoreCase = true)
        if (!hasTable && !hasDetails) return text
        var out = text
        if (hasTable) out = tables(out)
        if (hasDetails) {
            out = summary.replace(out) { "\n\n**" + strong.replace(it.groupValues[1].trim(), "") + "**\n\n" }
            out = details.replace(out, "\n\n")
        }
        return out
    }

    private fun tables(text: String): String {
        val out = StringBuilder()
        var last = 0
        var depth = 0
        var start = -1
        for (m in tableTag.findAll(text)) {
            if (!m.value.startsWith("</")) {
                if (depth == 0) start = m.range.first
                depth++
            } else if (depth > 0) {
                depth--
                if (depth == 0) {
                    out.append(text, last, start)
                    out.append("\n\n").append(pipes(text.substring(start, m.range.last + 1))).append("\n\n")
                    last = m.range.last + 1
                }
            }
        }
        out.append(text, last, text.length)
        return out.toString()
    }

    private fun clean(html: String): String {
        var s = item.replace(html) { "• " + it.groupValues[1].trim() + "<br>" }
        s = block.replace(s, "")
        s = lineBreak.replace(s, " ").trim()
        s = tailBreak.replace(s, "")
        return s.replace("|", "\\|")
    }

    private fun span(value: String): Int = (value.trim().toIntOrNull() ?: 1).coerceIn(1, 20)

    private fun pipes(html: String): String {
        val doc = try {
            Jsoup.parseBodyFragment(html)
        } catch (e: Exception) {
            return ""
        }
        doc.outputSettings().prettyPrint(false)
        val table = doc.selectFirst("table") ?: return ""
        val rows = ArrayList<List<String>>()
        val pending = HashMap<Int, Int>()
        for (tr in table.select("tr")) {
            if (tr.parents().firstOrNull { it.tagName() == "table" } !== table) continue
            val cells = ArrayList<String>()
            fun fill() {
                while ((pending[cells.size] ?: 0) > 0) {
                    pending[cells.size] = (pending[cells.size] ?: 1) - 1
                    cells.add("")
                }
            }
            for (cell in tr.children()) {
                if (cell.tagName() != "td" && cell.tagName() != "th") continue
                fill()
                for (nested in cell.select("table")) nested.replaceWith(TextNode(nested.text()))
                val across = span(cell.attr("colspan"))
                val down = span(cell.attr("rowspan"))
                if (down > 1) for (k in 0 until across) pending[cells.size + k] = down - 1
                cells.add(clean(cell.html()))
                repeat(across - 1) { cells.add("") }
            }
            fill()
            if (cells.isNotEmpty()) rows.add(cells)
        }
        if (rows.isEmpty()) return ""
        val width = rows.maxOf { it.size }
        fun line(c: List<String>) = "| " + List(width) { c.getOrElse(it) { "" } }.joinToString(" | ") + " |"
        val sb = StringBuilder(line(rows[0])).append('\n')
        sb.append('|').append(" --- |".repeat(width)).append('\n')
        for (i in 1 until rows.size) sb.append(line(rows[i])).append('\n')
        return sb.toString().trimEnd()
    }
}
