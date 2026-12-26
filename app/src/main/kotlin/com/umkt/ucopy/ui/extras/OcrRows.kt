package com.umkt.ucopy.ui.extras

object OcrRows {
    class Item(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
        val text: String,
        val rtl: Boolean
    ) {
        val centerY: Float get() = (top + bottom) / 2f
        val height: Int get() = bottom - top
    }

    fun arrange(items: List<Item>): String {
        val sorted = items.sortedBy { it.centerY }
        val rows = ArrayList<MutableList<Item>>()
        for (item in sorted) {
            val row = rows.lastOrNull()
            if (row != null) {
                val rowY = row.map { it.centerY }.average()
                val rowH = row.map { it.height }.average()
                if (kotlin.math.abs(item.centerY - rowY) < rowH * 0.5) {
                    row.add(item)
                    continue
                }
            }
            rows.add(mutableListOf(item))
        }
        return rows.joinToString("\n") { row ->
            val rtl = row.count { it.rtl } * 2 > row.size
            val ordered = if (rtl) row.sortedByDescending { it.left } else row.sortedBy { it.left }
            ordered.joinToString(" ") { it.text }
        }
    }
}
