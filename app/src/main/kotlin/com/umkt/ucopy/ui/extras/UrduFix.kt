package com.umkt.ucopy.ui.extras

object UrduFix {
    private val urduOnly = Regex("[\\u0679\\u0688\\u0691\\u06BA\\u06D2\\u06AF\\u067E\\u0686\\u0698\\u06A9\\u06CC\\u06C1\\u06BE]")
    private val word = Regex("[\\u0621-\\u064A\\u064B-\\u065F\\u066E-\\u06D3\\u06FA-\\u06FF]+")
    private val whole = mapOf(
        "\u0643" to "\u06A9\u06D2",
        "\u0644\u064A" to "\u0644\u06CC\u06D2",
        "\u0645\u064A\u0646" to "\u0645\u06CC\u06BA",
        "\u0647\u064A\u0646" to "\u06C1\u06CC\u06BA",
        "\u0646\u0647\u064A\u0646" to "\u0646\u06C1\u06CC\u06BA",
        "\u0628\u0647\u0649" to "\u0628\u06BE\u06CC",
        "\u0628\u0647\u064A" to "\u0628\u06BE\u06CC"
    )

    fun apply(text: String): String {
        if (!urduOnly.containsMatchIn(text)) return text
        return word.replace(text) { m -> whole[m.value] ?: letters(m.value) }
    }

    private fun letters(w: String): String {
        val sb = StringBuilder(w.length)
        for (c in w) {
            sb.append(
                when (c) {
                    '\u064A', '\u0649' -> '\u06CC'
                    '\u0643' -> '\u06A9'
                    '\u0647' -> '\u06C1'
                    else -> c
                }
            )
        }
        return sb.toString()
    }
}
