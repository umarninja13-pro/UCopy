package com.umkt.ucopy.ui.extras

import kotlin.math.ln

object OcrCtc {
    class Line(val text: String, val conf: Float)

    private fun plain(c: Char): Boolean =
        c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in " :*./%+-"

    fun reverse(text: String): String {
        val parts = ArrayList<String>()
        val run = StringBuilder()
        for (c in text) {
            if (!plain(c)) {
                if (run.isNotEmpty()) {
                    parts.add(run.toString())
                    run.setLength(0)
                }
                parts.add(c.toString())
            } else {
                run.append(c)
            }
        }
        if (run.isNotEmpty()) parts.add(run.toString())
        return parts.asReversed().joinToString("")
    }

    fun decode(probs: FloatArray, steps: Int, classes: Int, dict: List<String>, rtl: Boolean): Line {
        val table = ArrayList<String>(classes)
        table.add("")
        table.addAll(dict)
        if (classes == dict.size + 2) table.add(" ")
        val sb = StringBuilder()
        var previous = 0
        var total = 0f
        var kept = 0
        for (t in 0 until steps) {
            val base = t * classes
            var best = 0
            var bestP = probs[base]
            for (c in 1 until classes) {
                val p = probs[base + c]
                if (p > bestP) {
                    bestP = p
                    best = c
                }
            }
            if (best != 0 && best != previous && best < table.size) {
                sb.append(table[best])
                total += bestP
                kept++
            }
            previous = best
        }
        val text = sb.toString()
        return Line(if (rtl) reverse(text) else text, if (kept == 0) 0f else total / kept)
    }

    fun score(line: Line, script: String): Double {
        var letters = 0
        var fit = 0
        for (c in line.text) {
            if (!c.isLetter()) continue
            letters++
            val code = c.code
            val ok = when (script) {
                "arabic" -> code in 0x0600..0x077F || code in 0xFB50..0xFDFF || code in 0xFE70..0xFEFF
                "deva" -> code in 0x0900..0x097F
                else -> code < 0x250
            }
            if (ok) fit++
        }
        if (letters == 0) return line.conf * 0.5
        return line.conf * (fit.toDouble() / letters) * ln(1.0 + letters)
    }
}
