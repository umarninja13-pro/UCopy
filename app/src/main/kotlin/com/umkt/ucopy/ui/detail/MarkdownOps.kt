package com.umkt.ucopy.ui.detail

internal data class TextEdit(
    val start: Int,
    val end: Int,
    val text: String,
    val selStart: Int,
    val selEnd: Int
)

internal enum class LineKind { Bullet, Number, Check, Quote }

internal object MarkdownOps {
    private val dotAll = setOf(RegexOption.DOT_MATCHES_ALL)
    private val CHECK = Regex("^(\\s*)[-*+]\\s+\\[[ xX]\\]\\s+(.*)$", dotAll)
    private val BULLET = Regex("^(\\s*)[-*+]\\s+(.*)$", dotAll)
    private val NUMBER = Regex("^(\\s*)\\d+[.)]\\s+(.*)$", dotAll)
    private val QUOTE = Regex("^(\\s*)>\\s?(.*)$", dotAll)
    private val HEADING = Regex("^#{1,6}[ \\t]+")

    private class Region(val start: Int, val end: Int, val lines: List<String>, val allBlank: Boolean)

    private fun region(text: String, s: Int, e: Int): Region {
        val ls = if (s <= 0) 0 else text.lastIndexOf('\n', s - 1) + 1
        val effEnd = if (e > s && e > 0 && text[e - 1] == '\n') e - 1 else e
        val found = text.indexOf('\n', effEnd)
        val le = if (found < 0) text.length else found
        val lines = text.substring(ls, le).split("\n")
        return Region(ls, le, lines, lines.all { it.isBlank() })
    }

    private fun lineEdit(r: Region, s: Int, e: Int, newLines: List<String>): TextEdit? {
        val joined = newLines.joinToString("\n")
        if (joined == r.lines.joinToString("\n")) return null
        if (s != e) return TextEdit(r.start, r.end, joined, r.start, r.start + joined.length)
        val col = s - r.start
        val shift = newLines[0].length - r.lines[0].length
        val c = r.start + (col + shift).coerceIn(0, newLines[0].length)
        return TextEdit(r.start, r.end, joined, c, c)
    }

    fun wrap(text: String, start: Int, end: Int, marker: String): TextEdit {
        var s = start
        var e = end
        val m = marker.length
        if (s < e) {
            while (s < e && text[s].isWhitespace()) s++
            while (e > s && text[e - 1].isWhitespace()) e--
            if (s == e) {
                s = start
                e = end
            }
        }
        if (s == e) {
            if (surrounded(text, s, e, marker)) return TextEdit(s - m, e + m, "", s - m, s - m)
            return TextEdit(s, e, marker + marker, s + m, s + m)
        }
        val selected = text.substring(s, e)
        if (isWrapped(selected, marker)) {
            val inner = selected.substring(m, selected.length - m)
            return TextEdit(s, e, inner, s, s + inner.length)
        }
        if (surrounded(text, s, e, marker)) return TextEdit(s - m, e + m, selected, s - m, e - m)
        return TextEdit(s, e, marker + selected + marker, s + m, e + m)
    }

    private fun isWrapped(selected: String, marker: String): Boolean {
        val m = marker.length
        if (selected.length < 2 * m || !selected.startsWith(marker) || !selected.endsWith(marker)) return false
        if (marker == "*" && (selected.startsWith("**") || selected.endsWith("**"))) return false
        return true
    }

    private fun surrounded(text: String, s: Int, e: Int, marker: String): Boolean {
        val m = marker.length
        if (s < m || e + m > text.length) return false
        if (text.substring(s - m, s) != marker || text.substring(e, e + m) != marker) return false
        if (marker == "*") {
            if (s >= 2 && text[s - 2] == '*') return false
            if (e + 1 < text.length && text[e + 1] == '*') return false
        }
        return true
    }

    fun heading(text: String, s: Int, e: Int, level: Int): TextEdit? {
        val r = region(text, s, e)
        val prefix = if (level > 0) "#".repeat(level) + " " else ""
        val out = r.lines.map { line ->
            val body = line.replace(HEADING, "")
            when {
                level <= 0 -> body
                body.isBlank() && !r.allBlank -> body
                else -> prefix + body
            }
        }
        return lineEdit(r, s, e, out)
    }

    private fun kindOf(line: String): LineKind? = when {
        CHECK.matches(line) -> LineKind.Check
        BULLET.matches(line) -> LineKind.Bullet
        NUMBER.matches(line) -> LineKind.Number
        QUOTE.matches(line) -> LineKind.Quote
        else -> null
    }

    private fun splitLine(line: String): Pair<String, String> {
        val m = CHECK.matchEntire(line) ?: BULLET.matchEntire(line) ?: NUMBER.matchEntire(line) ?: QUOTE.matchEntire(line)
        if (m != null) return m.groupValues[1] to m.groupValues[2]
        val indent = line.takeWhile { it == ' ' || it == '\t' }
        return indent to line.substring(indent.length)
    }

    fun toggleLines(text: String, s: Int, e: Int, kind: LineKind): TextEdit? {
        val r = region(text, s, e)
        val targets = if (r.allBlank) r.lines else r.lines.filter { it.isNotBlank() }
        val remove = !r.allBlank && targets.isNotEmpty() && targets.all { kindOf(it) == kind }
        var n = 0
        val out = r.lines.map { line ->
            if (!r.allBlank && line.isBlank()) {
                line
            } else {
                val (indent, body) = splitLine(line)
                if (remove) {
                    indent + body
                } else {
                    n++
                    indent + linePrefix(kind, n) + body
                }
            }
        }
        return lineEdit(r, s, e, out)
    }

    private fun linePrefix(kind: LineKind, n: Int): String = when (kind) {
        LineKind.Bullet -> "- "
        LineKind.Number -> "$n. "
        LineKind.Check -> "- [ ] "
        LineKind.Quote -> "> "
    }

    fun indent(text: String, s: Int, e: Int, outdent: Boolean): TextEdit? {
        val r = region(text, s, e)
        val out = r.lines.map { line ->
            val unit = if (NUMBER.matches(line)) "   " else "  "
            if (!outdent) {
                if (line.isBlank() && !r.allBlank) line else unit + line
            } else if (line.startsWith("\t")) {
                line.substring(1)
            } else {
                line.substring(line.takeWhile { it == ' ' }.length.coerceAtMost(unit.length))
            }
        }
        return lineEdit(r, s, e, out)
    }

    fun codeBlock(text: String, s: Int, e: Int): TextEdit {
        val selected = text.substring(s, e)
        val leading = if (s > 0 && text[s - 1] != '\n') "\n" else ""
        val trailing = if (e < text.length && text[e] != '\n') "\n" else ""
        val block = leading + "```\n" + selected + "\n```" + trailing
        val innerStart = s + leading.length + 4
        return TextEdit(s, e, block, innerStart, innerStart + selected.length)
    }

    fun link(text: String, s: Int, e: Int): TextEdit {
        val selected = text.substring(s, e)
        if (selected.isEmpty()) return TextEdit(s, e, "[]()", s + 1, s + 1)
        if (selected.startsWith("http://") || selected.startsWith("https://")) {
            return TextEdit(s, e, "[]($selected)", s + 1, s + 1)
        }
        val caret = s + selected.length + 3
        return TextEdit(s, e, "[$selected]()", caret, caret)
    }

    fun rule(text: String, s: Int): TextEdit {
        val ls = if (s <= 0) 0 else text.lastIndexOf('\n', s - 1) + 1
        val found = text.indexOf('\n', s)
        val le = if (found < 0) text.length else found
        val lineBlank = text.substring(ls, le).isBlank()
        val prevBlank = ls == 0 || run {
            val pe = ls - 1
            val ps = if (pe <= 0) 0 else text.lastIndexOf('\n', pe - 1) + 1
            text.substring(ps, pe).isBlank()
        }
        val prefix = when {
            !lineBlank -> "\n\n"
            !prevBlank -> "\n"
            else -> ""
        }
        val insert = "$prefix---\n\n"
        val caret = le + insert.length
        return TextEdit(le, le, insert, caret, caret)
    }
}
