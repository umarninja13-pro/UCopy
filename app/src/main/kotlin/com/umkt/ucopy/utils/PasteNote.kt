package com.umkt.ucopy.utils

import android.content.ClipboardManager
import android.content.Context
import com.umkt.ucopy.model.Clip

object PasteNote {

    private const val MAX_TITLE = 60
    private const val MIN_CUT = 20

    private val leadMarks = Regex("^(?:#{1,6}\\s+|>+\\s*|[-*+•]\\s+|\\d{1,3}[.)]\\s+)+")
    private val spaces = Regex("\\s+")
    private val wrapMarks = charArrayOf('*', '_', '`', '"', '\'', ' ')

    fun read(context: Context): String? {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = try { manager.primaryClip } catch (_: SecurityException) { null } ?: return null
        if (clip.itemCount == 0) return null
        val raw = try { clip.getItemAt(0).coerceToText(context)?.toString() } catch (_: Exception) { null }
        return raw
            ?.replace("\r\n", "\n")
            ?.replace('\r', '\n')
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    fun findSame(items: List<Clip>, text: String): Clip? {
        val maxLength = text.length * 2 + 64
        return items.firstOrNull { clip ->
            !clip.isTodo &&
                clip.content.length >= text.length &&
                clip.content.length <= maxLength &&
                normalize(clip.content) == text
        }
    }

    private fun normalize(raw: String): String =
        raw.replace("\r\n", "\n").replace('\r', '\n').trim()

    fun title(text: String): String {
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val first = lines.firstOrNull { line -> line.any { it.isLetterOrDigit() } } ?: lines.firstOrNull() ?: return ""
        val cleaned = first
            .replace(leadMarks, "")
            .replace("**", "")
            .replace("~~", "")
            .replace("`", "")
            .trim(*wrapMarks)
            .replace(spaces, " ")
            .ifEmpty { first.replace(spaces, " ") }
        if (cleaned.length <= MAX_TITLE) return cleaned
        val head = cleaned.take(MAX_TITLE)
        val cut = head.lastIndexOf(' ')
        return (if (cut >= MIN_CUT) head.substring(0, cut) else head).trimEnd() + "…"
    }
}
