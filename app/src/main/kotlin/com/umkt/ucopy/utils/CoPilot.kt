package com.umkt.ucopy.utils

data class CoPilotHints(
    val links: Int = 0,
    val phones: Int = 0,
    val emails: Int = 0,
    val dates: Int = 0,
    val checklist: Boolean = false
) {
    val any: Boolean get() = links + phones + emails + dates > 0
}

data class CoPilotResult(
    val title: String?,
    val labels: List<String>,
    val hints: CoPilotHints,
    val words: Int,
    val minutes: Int
)

object CoPilot {
    private val wordRegex = Regex("[\\p{L}\\p{N}_']+")
    private val urlRegex = Regex("(https?://|www\\.)[^\\s]+", RegexOption.IGNORE_CASE)
    private val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val phoneRegex = Regex("(?<![\\d])\\+?\\d[\\d\\s-]{8,13}\\d(?![\\d])")
    private val dateRegex = Regex(
        "\\b\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}\\b|" +
            "\\b(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\.?\\s+\\d{1,2}\\b",
        RegexOption.IGNORE_CASE
    )
    private val listLine = Regex("^\\s*([-*\u2022]|\\d+[.)])\\s+(?!\\[[ xX]\\])(.+)$")
    private val taskLine = Regex("^\\s*[-*]\\s+\\[[ xX]\\]\\s+.*$")
    private val marker = Regex("^\\s*([-*\u2022>]|#{1,6}|\\d+[.)])\\s*(\\[[ xX]\\]\\s*)?")
    private val sentenceSplit = Regex("(?<=[.!?\u06D4])\\s+|\\n+")

    private val stopWords = setOf(
        "the", "a", "an", "and", "or", "but", "to", "of", "in", "on", "at", "for", "with", "is", "are",
        "was", "were", "be", "it", "this", "that", "as", "by", "from", "i", "you", "we", "they", "he",
        "she", "my", "your", "our", "so", "if", "then", "not", "no", "yes", "do", "does", "did", "have",
        "has", "had", "will", "would", "can", "could", "me", "them", "his", "her", "its", "ka", "ki",
        "ke", "hai", "hain", "se", "ko", "mein", "aur", "ye", "wo", "\u06A9\u0627", "\u06A9\u06CC",
        "\u06A9\u06D2", "\u06C1\u06D2", "\u06C1\u06CC\u06BA", "\u0627\u0648\u0631", "\u0633\u06D2",
        "\u06A9\u0648", "\u0645\u06CC\u06BA"
    )

    private val categories: Map<String, Set<String>> = mapOf(
        "Work" to setOf(
            "meeting", "client", "project", "deadline", "budget", "strategy", "invoice", "report",
            "office", "schedule", "team", "boss", "manager", "kaam", "daftar",
            "\u0645\u06CC\u0679\u0646\u06AF", "\u067E\u0631\u0648\u062C\u06CC\u06A9\u0679",
            "\u062F\u0641\u062A\u0631", "\u06A9\u0627\u0645"
        ),
        "Story" to setOf(
            "story", "chapter", "character", "plot", "tale", "narrative", "novel", "kahani",
            "\u06A9\u06C1\u0627\u0646\u06CC", "\u06A9\u0631\u062F\u0627\u0631", "\u0628\u0627\u0628"
        ),
        "Code" to setOf(
            "function", "class", "val", "var", "fun", "import", "kotlin", "java", "android", "api",
            "bug", "compose", "return", "null", "error", "gradle", "json", "sql", "python", "html"
        ),
        "Personal" to setOf(
            "diary", "journal", "personal", "myself", "feelings", "dear", "memories",
            "\u0688\u0627\u0626\u0631\u06CC", "\u0630\u0627\u062A\u06CC"
        ),
        "Ideas" to setOf(
            "idea", "plan", "goal", "dream", "future", "brainstorm", "concept", "vision",
            "\u062E\u06CC\u0627\u0644", "\u0645\u0646\u0635\u0648\u0628\u06C1", "\u0627\u0631\u0627\u062F\u06C1"
        ),
        "Shopping" to setOf(
            "buy", "shopping", "grocery", "groceries", "store", "price", "order", "cart", "market",
            "khareedari", "\u062E\u0631\u06CC\u062F\u0627\u0631\u06CC", "\u0633\u0627\u0645\u0627\u0646",
            "\u062F\u06A9\u0627\u0646"
        ),
        "Study" to setOf(
            "study", "exam", "lesson", "homework", "assignment", "course", "university", "learn",
            "research", "syllabus", "padhai", "\u067E\u0691\u06BE\u0627\u0626\u06CC",
            "\u0627\u0645\u062A\u062D\u0627\u0646", "\u0633\u0628\u0642"
        ),
        "Health" to setOf(
            "doctor", "medicine", "health", "workout", "diet", "exercise", "gym", "sleep", "dawa",
            "\u0635\u062D\u062A", "\u062F\u0648\u0627", "\u0688\u0627\u06A9\u0679\u0631"
        ),
        "Finance" to setOf(
            "money", "payment", "bank", "salary", "loan", "rent", "bill", "expense", "tax", "paisay",
            "\u067E\u06CC\u0633\u06D2", "\u0628\u0644", "\u06A9\u0631\u0627\u06CC\u06C1",
            "\u062A\u0646\u062E\u0648\u0627\u06C1"
        ),
        "Travel" to setOf(
            "trip", "travel", "flight", "hotel", "ticket", "visa", "booking", "tour", "safar",
            "\u0633\u0641\u0631", "\u0679\u06A9\u0679"
        )
    )

    fun analyze(text: String, existingLabels: List<String>): CoPilotResult {
        val tokens = wordRegex.findAll(text.lowercase()).map { it.value }.toList()
        val words = tokens.size
        val hints = hints(text)
        return CoPilotResult(
            title = title(text),
            labels = labels(text, tokens.toSet(), hints, existingLabels),
            hints = hints,
            words = words,
            minutes = maxOf(1, (words + 199) / 200)
        )
    }

    fun hints(text: String): CoPilotHints {
        val lines = text.lines().filter { it.isNotBlank() }
        val items = lines.count { listLine.matches(it) }
        return CoPilotHints(
            links = urlRegex.findAll(text).count(),
            phones = phoneRegex.findAll(urlRegex.replace(text, " ")).count(),
            emails = emailRegex.findAll(text).count(),
            dates = dateRegex.findAll(text).count(),
            checklist = items >= 2 && items * 2 >= lines.size
        )
    }

    private fun labels(text: String, tokens: Set<String>, hints: CoPilotHints, existing: List<String>): List<String> {
        val lower = text.lowercase()
        val scores = LinkedHashMap<String, Int>()
        existing.filter { it.length >= 3 }.forEach { label ->
            val key = label.lowercase()
            val hit = if (key.contains(' ')) lower.contains(key) else tokens.contains(key)
            if (hit) scores[label] = (scores[label] ?: 0) + 10
        }
        categories.forEach { (name, keywords) ->
            val score = keywords.count { tokens.contains(it) }
            if (score > 0) {
                val match = existing.firstOrNull { it.equals(name, ignoreCase = true) } ?: name
                scores[match] = (scores[match] ?: 0) + score
            }
        }
        if (text.contains("```") || Regex("\\b(fun|val|var|class)\\s+\\w+").containsMatchIn(text)) {
            scores["Code"] = (scores["Code"] ?: 0) + 5
        }
        if (hints.links > 0) scores["Links"] = (scores["Links"] ?: 0) + 3
        return scores.filter { it.value >= 1 }.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(3)
    }

    fun title(text: String): String? {
        val line = text.lines().map { it.trim() }.firstOrNull { it.isNotBlank() && !it.startsWith("```") }
            ?: return null
        val url = urlRegex.find(line)
        if (url != null && url.value.length >= line.length - 2) {
            val host = url.value.removePrefix("https://").removePrefix("http://").removePrefix("www.")
                .substringBefore('/').substringBefore('?')
            return "Link: $host"
        }
        var cleaned = line.replace(marker, "").replace(Regex("[*_`]+"), "").trim()
        cleaned = cleaned.trimEnd('.', ',', ':', ';', ' ')
        if (cleaned.length < 3) return null
        if (cleaned.length > 60) {
            val cut = cleaned.take(60)
            cleaned = cut.substringBeforeLast(' ', cut).trim()
        }
        return cleaned.takeIf { it.length >= 3 }
    }

    fun summary(text: String): String {
        val sentences = sentenceSplit.split(text)
            .map { it.replace(marker, "").trim() }
            .filter { it.length >= 20 }
        if (sentences.isEmpty()) return ""
        if (sentences.size <= 2) return sentences.first()
        val freq = HashMap<String, Int>()
        sentences.forEach { sentence ->
            wordRegex.findAll(sentence.lowercase()).map { it.value }
                .filter { it.length > 2 && it !in stopWords }
                .forEach { freq[it] = (freq[it] ?: 0) + 1 }
        }
        val scored = sentences.mapIndexed { index, sentence ->
            val ws = wordRegex.findAll(sentence.lowercase()).map { it.value }
                .filter { it.length > 2 && it !in stopWords }.toList()
            val score = if (ws.isEmpty()) 0.0 else ws.sumOf { freq[it] ?: 0 }.toDouble() / ws.size
            Triple(index, sentence, score)
        }
        return scored.sortedByDescending { it.third }.take(2).sortedBy { it.first }
            .joinToString(" ") { it.second }
    }

    fun clean(text: String): String {
        val lines = text.lines().map { line ->
            val indent = line.takeWhile { it == ' ' || it == '\t' }
            indent + line.substring(indent.length).trimEnd().replace(Regex(" {2,}"), " ")
        }
        return lines.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    }

    fun bullets(text: String): String {
        if (text.contains("```")) return text
        return text.lines().joinToString("\n") { line ->
            when {
                line.isBlank() -> line
                listLine.matches(line) || taskLine.matches(line) -> line
                line.trimStart().startsWith("#") || line.trimStart().startsWith(">") -> line
                else -> "- " + line.trim()
            }
        }
    }

    fun checklist(text: String): String {
        if (text.contains("```")) return text
        return text.lines().joinToString("\n") { line ->
            when {
                line.isBlank() -> line
                taskLine.matches(line) -> line
                line.trimStart().startsWith("#") -> line
                else -> "- [ ] " + line.replace(marker, "").trim()
            }
        }
    }
}
