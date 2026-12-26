package com.umkt.ucopy.ui.extras

import com.umkt.ucopy.model.Clip

object NoteSearch {
    private class Entry(val stamp: Int, val title: String, val body: String)

    private val cache = HashMap<String, Entry>()

    fun rank(items: List<Clip>, query: String, extra: Set<String> = emptySet()): List<Clip> {
        val tokens = query.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.distinct()
        if (tokens.isEmpty()) return items
        val phrase = tokens.joinToString(" ")
        val scored = ArrayList<Pair<Clip, Int>>()
        synchronized(cache) {
            if (cache.size > items.size * 2 + 16) cache.clear()
            for (clip in items) {
                val entry = entryFor(clip)
                var score = 0
                var all = true
                for (token in tokens) {
                    val inTitle = entry.title.indexOf(token)
                    val inBody = entry.body.indexOf(token)
                    if (inTitle < 0 && inBody < 0) {
                        all = false
                        break
                    }
                    if (inTitle >= 0) {
                        score += if (inTitle == 0 || entry.title[inTitle - 1] == ' ') 40 else 25
                    }
                    if (inBody >= 0) {
                        score += 5 + (if (inBody < 200) 5 else 0) + countUpTo(entry.body, token, 5) * 2
                    }
                }
                if (!all) {
                    if (clip.id in extra && !Vault.isSealed(clip.content)) score = 1 else continue
                }
                if (tokens.size > 1 && entry.title.contains(phrase)) score += 30
                scored.add(clip to score)
            }
        }
        return scored.sortedByDescending { it.second }.map { it.first }
    }

    private fun entryFor(clip: Clip): Entry {
        val stamp = clip.title.hashCode() * 31 + clip.content.hashCode() + (clip.category?.hashCode() ?: 0)
        val cached = cache[clip.id]
        if (cached != null && cached.stamp == stamp) return cached
        val body = if (Vault.isSealed(clip.content)) "" else clip.content.lowercase()
        val extra = clip.category?.lowercase().orEmpty()
        val entry = Entry(stamp, clip.title.lowercase() + " " + extra, body)
        cache[clip.id] = entry
        return entry
    }

    private fun countUpTo(text: String, token: String, limit: Int): Int {
        var count = 0
        var from = 0
        while (count < limit) {
            val at = text.indexOf(token, from)
            if (at < 0) break
            count++
            from = at + token.length
        }
        return count
    }
}
