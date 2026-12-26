package com.umkt.ucopy.ui.detail

internal object FindOps {
    private const val MAX_MATCHES = 20000

    fun indexAll(text: String, query: String): IntArray {
        if (query.isEmpty()) return IntArray(0)
        var out = IntArray(16)
        var size = 0
        var from = text.indexOf(query, 0, ignoreCase = true)
        while (from >= 0 && size < MAX_MATCHES) {
            if (size == out.size) out = out.copyOf(size * 2)
            out[size++] = from
            from = text.indexOf(query, from + query.length, ignoreCase = true)
        }
        return out.copyOf(size)
    }
}
