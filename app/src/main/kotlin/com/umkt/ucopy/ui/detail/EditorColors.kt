package com.umkt.ucopy.ui.detail

import androidx.compose.foundation.text.input.ExpandPolicy
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

private const val LIMIT = 40000

private class EditorPalette(
    val heading: SpanStyle,
    val bold: SpanStyle,
    val italic: SpanStyle,
    val strike: SpanStyle,
    val mark: SpanStyle,
    val code: SpanStyle,
    val link: SpanStyle,
    val marker: SpanStyle,
    val quote: SpanStyle,
    val html: SpanStyle,
    val fence: SpanStyle
)

private val headingLine = Regex("^#{1,6}\\s")
private val ruleLine = Regex("^\\s*([-*_])(\\s*\\1){2,}\\s*$")
private val listLine = Regex("^(\\s*)([-*+]|\\d+[.)])\\s+(\\[[ xX]]\\s+)?")
private val boldText = Regex("\\*\\*(?=\\S)(.+?)(?<=\\S)\\*\\*|__(?=\\S)(.+?)(?<=\\S)__")
private val italicText = Regex("(?<![*\\w])\\*(?=[^\\s*])(.+?)(?<=[^\\s*])\\*(?![*\\w])")
private val strikeText = Regex("~~(?=\\S).+?(?<=\\S)~~")
private val markText = Regex("==(?=\\S)[^=\\n]+?(?<=\\S)==")
private val linkText = Regex("\\[[^\\]\\n]*]\\([^)\\n]*\\)")
private val htmlTag = Regex("</?[A-Za-z][^>\\n]*>")
private val codeText = Regex("`[^`\\n]+`")

@Composable
fun rememberEditorColors(): OutputTransformation {
    val scheme = MaterialTheme.colorScheme
    val palette = remember(scheme) {
        EditorPalette(
            heading = SpanStyle(color = scheme.primary, fontWeight = FontWeight.Bold),
            bold = SpanStyle(fontWeight = FontWeight.Bold),
            italic = SpanStyle(fontStyle = FontStyle.Italic),
            strike = SpanStyle(color = scheme.onSurfaceVariant, textDecoration = TextDecoration.LineThrough),
            mark = SpanStyle(background = Color(0x66FFC107)),
            code = SpanStyle(color = scheme.tertiary, background = scheme.onSurface.copy(alpha = 0.08f)),
            link = SpanStyle(color = scheme.primary, textDecoration = TextDecoration.Underline),
            marker = SpanStyle(color = scheme.primary, fontWeight = FontWeight.Bold),
            quote = SpanStyle(color = scheme.onSurfaceVariant, fontStyle = FontStyle.Italic),
            html = SpanStyle(color = scheme.secondary),
            fence = SpanStyle(color = scheme.outline)
        )
    }
    return remember(palette) { OutputTransformation { paintMarkdown(this, palette) } }
}

private fun TextFieldBuffer.mark(style: SpanStyle, from: Int, to: Int) {
    if (to > from) addStyle(style, TextRange(from, to), ExpandPolicy.AtEnd)
}

private fun paintMarkdown(buffer: TextFieldBuffer, p: EditorPalette) {
    val text = buffer.asCharSequence().toString()
    if (text.isEmpty() || text.length > LIMIT) return
    var pos = 0
    var fenced = false
    while (pos < text.length) {
        var end = text.indexOf('\n', pos)
        if (end < 0) end = text.length
        val line = text.substring(pos, end)
        val trimmed = line.trimStart()
        when {
            trimmed.startsWith("```") || trimmed.startsWith("~~~") -> {
                fenced = !fenced
                buffer.mark(p.fence, pos, end)
            }
            fenced -> buffer.mark(p.code, pos, end)
            else -> paintLine(buffer, p, line, pos, trimmed)
        }
        pos = end + 1
    }
}

private fun paintLine(buffer: TextFieldBuffer, p: EditorPalette, line: String, at: Int, trimmed: String) {
    if (headingLine.containsMatchIn(line)) {
        buffer.mark(p.heading, at, at + line.length)
        return
    }
    if (trimmed.startsWith(">")) {
        buffer.mark(p.quote, at, at + line.length)
        return
    }
    if (ruleLine.matches(line)) {
        buffer.mark(p.marker, at, at + line.length)
        return
    }
    listLine.find(line)?.let { buffer.mark(p.marker, at + it.groupValues[1].length, at + it.value.length) }
    if (trimmed.startsWith("|")) {
        for (i in line.indices) if (line[i] == '|') buffer.mark(p.marker, at + i, at + i + 1)
    }
    if (line.contains('<')) for (m in htmlTag.findAll(line)) buffer.mark(p.html, at + m.range.first, at + m.range.last + 1)
    if (line.contains('*') || line.contains('_')) {
        for (m in boldText.findAll(line)) buffer.mark(p.bold, at + m.range.first, at + m.range.last + 1)
        for (m in italicText.findAll(line)) buffer.mark(p.italic, at + m.range.first, at + m.range.last + 1)
    }
    if (line.contains("~~")) for (m in strikeText.findAll(line)) buffer.mark(p.strike, at + m.range.first, at + m.range.last + 1)
    if (line.contains("==")) for (m in markText.findAll(line)) buffer.mark(p.mark, at + m.range.first, at + m.range.last + 1)
    if (line.contains("](")) for (m in linkText.findAll(line)) buffer.mark(p.link, at + m.range.first, at + m.range.last + 1)
    if (line.contains('`')) for (m in codeText.findAll(line)) buffer.mark(p.code, at + m.range.first, at + m.range.last + 1)
}
