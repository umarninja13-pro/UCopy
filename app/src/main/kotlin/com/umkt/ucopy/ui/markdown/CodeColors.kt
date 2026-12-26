package com.umkt.ucopy.ui.markdown

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan

internal object CodeColors {
    private const val KEYWORD = 0xFFC8409A.toInt()
    private const val STRING = 0xFF2E9E5B.toInt()
    private const val NUMBER = 0xFFC76A12.toInt()
    private const val COMMENT = 0xFF8A8F98.toInt()
    private const val TYPE = 0xFF3B8EDB.toInt()
    private const val MAX = 20000

    private val base = "(/\\*[\\s\\S]*?\\*/|//[^\\n]*|(?<![\\w#&\"'])#(?![\\w{#])[^\\n]*|<!--[\\s\\S]*?-->)" +
        "|(\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*'|`(?:\\\\.|[^`\\\\])*`)" +
        "|(\\b0[xX][0-9A-Fa-f]+\\b|\\b\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?\\b)" +
        "|([A-Za-z_][A-Za-z0-9_]*)"
    private val code = Regex(base)
    private val markup = Regex("$base|(</?[A-Za-z][\\w:-]*)")
    private val sqlHint = Regex("(?i)\\b(select\\s.+\\sfrom|insert\\s+into|create\\s+table|delete\\s+from|update\\s+\\w+\\s+set)\\b")

    private val words = setOf(
        "abstract", "as", "async", "await", "break", "case", "catch", "class", "companion", "const", "continue",
        "data", "def", "default", "del", "do", "elif", "else", "enum", "except", "export", "extends", "false",
        "final", "finally", "for", "from", "fun", "function", "if", "implements", "import", "in", "inline",
        "interface", "internal", "is", "lambda", "lateinit", "let", "match", "new", "null", "object", "open",
        "operator", "override", "package", "pass", "private", "protected", "public", "raise", "return",
        "sealed", "self", "static", "struct", "super", "suspend", "switch", "this", "throw", "throws", "true",
        "try", "typealias", "typeof", "undefined", "val", "var", "void", "when", "while", "with", "yield",
        "echo", "fi", "then", "done", "esac", "local", "readonly", "True", "False", "None", "nil", "and", "or", "not"
    )
    private val sqlWords = setOf(
        "select", "from", "where", "join", "left", "right", "inner", "outer", "on", "group", "by", "order",
        "having", "limit", "insert", "into", "values", "update", "set", "delete", "create", "table", "alter",
        "drop", "index", "primary", "key", "foreign", "references", "and", "or", "not", "null", "as", "distinct",
        "count", "sum", "avg", "min", "max", "like", "in", "is", "between", "desc", "asc", "union", "case",
        "when", "then", "else", "end", "true", "false"
    )

    fun render(sb: SpannableStringBuilder) {
        val spans = sb.getSpans(0, sb.length, Any::class.java)
        for (span in spans) {
            if (span.javaClass.simpleName != "CodeBlockSpan") continue
            val title = takeLabel(sb, span)
            val from = sb.getSpanStart(span)
            val to = sb.getSpanEnd(span)
            if (from < 0 || to <= from) continue
            sb.setSpan(CodeLabel(title), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (to - from in 2..MAX) paint(sb, from, to)
        }
        strip(sb)
    }

    private fun takeLabel(sb: SpannableStringBuilder, span: Any): String {
        val from = sb.getSpanStart(span)
        if (from < 0) return ""
        var a = -1
        for (i in from until minOf(sb.length, from + 8)) {
            if (sb[i] == MarkTags.LABEL_ON) {
                a = i
                break
            }
        }
        if (a < 0) return ""
        var b = a + 1
        while (b < sb.length && sb[b] != MarkTags.LABEL_OFF) b++
        if (b >= sb.length) return ""
        val lang = sb.subSequence(a + 1, b).toString()
        var end = b + 1
        if (end < sb.length && sb[end] == '\n') end++
        sb.delete(a, end)
        return title(lang)
    }

    private fun strip(sb: SpannableStringBuilder) {
        var a = sb.indexOf(MarkTags.LABEL_ON)
        while (a >= 0) {
            var b = a + 1
            while (b < sb.length && sb[b] != MarkTags.LABEL_OFF) b++
            var end = if (b < sb.length) b + 1 else sb.length
            if (end < sb.length && sb[end] == '\n') end++
            sb.delete(a, end)
            a = sb.indexOf(MarkTags.LABEL_ON)
        }
    }

    private fun title(lang: String): String = when (lang.lowercase()) {
        "" -> ""
        "kt", "kotlin" -> "Kotlin"
        "js", "javascript" -> "JavaScript"
        "ts", "typescript" -> "TypeScript"
        "py", "python" -> "Python"
        "sh", "bash", "shell", "zsh" -> "Bash"
        "json" -> "JSON"
        "sql" -> "SQL"
        "html" -> "HTML"
        "css" -> "CSS"
        "xml" -> "XML"
        "yaml", "yml" -> "YAML"
        "cpp", "c++" -> "C++"
        "cs", "csharp" -> "C#"
        "md", "markdown" -> "Markdown"
        "latex" -> "LaTeX"
        else -> lang.replaceFirstChar { it.uppercase() }
    }

    private fun paint(sb: SpannableStringBuilder, from: Int, to: Int) {
        val text = sb.subSequence(from, to).toString()
        val sql = sqlHint.containsMatchIn(text)
        val json = text.trimStart('\u00a0', ' ', '\n', '\t').let { it.startsWith("{") || it.startsWith("[") }
        val regex = if (text.trimStart('\u00a0', ' ', '\n', '\t').startsWith("<")) markup else code
        for (m in regex.findAll(text)) {
            val color = when {
                m.groups[1] != null -> COMMENT
                m.groups[2] != null -> if (json && isKey(text, m.range.last + 1)) TYPE else STRING
                m.groups[3] != null -> NUMBER
                m.groups[4] != null -> word(m.value, sql)
                else -> KEYWORD
            }
            if (color == 0) continue
            sb.setSpan(
                ForegroundColorSpan(color),
                from + m.range.first,
                from + m.range.last + 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    private fun isKey(text: String, after: Int): Boolean {
        var i = after
        while (i < text.length && (text[i] == ' ' || text[i] == '\t')) i++
        return i < text.length && text[i] == ':'
    }

    private fun word(w: String, sql: Boolean): Int = when {
        sql && w.lowercase() in sqlWords -> KEYWORD
        w in words -> KEYWORD
        w.length > 1 && w[0].isUpperCase() && w.any { it.isLowerCase() } -> TYPE
        else -> 0
    }
}
