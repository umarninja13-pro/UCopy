package com.umkt.ucopy.ui.extras

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

object OcrDb {
    private const val THRESH = 0.3f
    private const val BOX_THRESH = 0.5f
    private const val UNCLIP = 1.6f
    private const val MIN_SIDE = 3

    fun find(prob: FloatArray, w: Int, h: Int): List<IntArray> {
        val total = w * h
        val seen = BooleanArray(total)
        val stack = IntArray(total)
        val out = ArrayList<IntArray>()
        for (start in 0 until total) {
            if (seen[start] || prob[start] <= THRESH) continue
            var top = 0
            stack[top++] = start
            seen[start] = true
            var minX = w
            var maxX = -1
            var minY = h
            var maxY = -1
            var sum = 0.0
            var count = 0
            while (top > 0) {
                val p = stack[--top]
                val x = p % w
                val y = p / w
                sum += prob[p]
                count++
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        if (dx == 0 && dy == 0) continue
                        val nx = x + dx
                        val ny = y + dy
                        if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                        val q = ny * w + nx
                        if (!seen[q] && prob[q] > THRESH) {
                            seen[q] = true
                            stack[top++] = q
                        }
                    }
                }
            }
            val bw = maxX - minX + 1
            val bh = maxY - minY + 1
            if (min(bw, bh) < MIN_SIDE) continue
            if (sum / count < BOX_THRESH) continue
            val d = bw * bh * UNCLIP / (2f * (bw + bh))
            out.add(
                intArrayOf(
                    max(0, (minX - d).toInt()),
                    max(0, (minY - d).toInt()),
                    min(w, ceil(maxX + 1 + d).toInt()),
                    min(h, ceil(maxY + 1 + d).toInt())
                )
            )
        }
        return out
    }
}
