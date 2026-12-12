package app.psiboard.search

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString

/** One entry of psiboard_search.json (keys kept short to keep the asset small). */
@Serializable
data class Entry(
    val a: List<String> = emptyList(),   // plain-English aliases ("belongs to", "not in", ...)
    val l: List<String> = emptyList(),   // LaTeX commands (\in, \notin, ...)
    val neg: Boolean = false,            // symbol is a negated form (∉ ∤ ≠ ...)
    val c: String = ""                   // category
)

class SymbolSearch(val index: Map<String, Entry>) {

    private val negWords = setOf(
        "not", "no", "doesnt", "dont", "isnt", "arent", "non",
        "without", "cannot", "cant", "neither", "nor"
    )

    // Pre-computed once: token union per symbol for cross-alias matching.
    private val tokenUnion: Map<String, Set<String>> =
        index.mapValues { (_, v) -> v.a.flatMap { it.split(' ') }.toSet() }

    private fun tokens(s: String) =
        Regex("[a-z0-9\\\\]+").findAll(s.lowercase().replace("'", "")).map { it.value }.toList()

    private fun editDistanceAtMostOne(a: String, b: String): Boolean {
        if (kotlin.math.abs(a.length - b.length) > 1) return false
        var i = 0; var j = 0; var d = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) { i++; j++; continue }
            if (++d > 1) return false
            when {
                a.length > b.length -> i++
                a.length < b.length -> j++
                else -> { i++; j++ }
            }
        }
        return d + (a.length - i) + (b.length - j) <= 1
    }

    fun search(query: String, limit: Int = 8): List<String> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()

        // 1. The user pasted the symbol itself.
        if (q in index) return listOf(q)

        // 2. Code point: u+221e
        Regex("(?i)u\\+([0-9a-f]+)").matchEntire(q)?.let {
            return listOf(String(Character.toChars(it.groupValues[1].toInt(16))))
        }

        val ql = q.lowercase()

        // 3. LaTeX prefix search: \nmi -> \nmid
        if (ql.startsWith("\\")) {
            return index.flatMap { (ch, v) ->
                v.l.filter { it.startsWith(ql) }.map { Triple(if (it == ql) 0 else 1, it.length, ch) }
            }.sortedWith(compareBy({ it.first }, { it.second })).map { it.third }.distinct().take(limit)
        }

        // 4. Natural language, with negation awareness.
        val t = tokens(ql)
        val negated = t.any { it in negWords }
        val core = t.filter { it !in negWords }.ifEmpty { t }
        val phrase = core.joinToString(" ")
        val full = t.joinToString(" ")

        val scored = ArrayList<Triple<Int, Int, String>>()
        for ((ch, v) in index) {
            var best = 0
            for (a in v.a) {
                best = maxOf(best, when {
                    a == full -> 100
                    a == phrase -> 90
                    a.startsWith(phrase) -> 70
                    else -> {
                        val at = a.split(' ')
                        when {
                            core.all { w -> at.any { it == w || it.startsWith(w) } } -> 55
                            core.all { w -> at.any { it.startsWith(w) || (w.length > 3 && editDistanceAtMostOne(it, w)) } } -> 30
                            else -> 0
                        }
                    }
                })
            }
            if (best < 45) {
                val union = tokenUnion[ch].orEmpty()
                if (core.all { w -> union.any { it.startsWith(w) } })
                    best = maxOf(best, 45 + 5 * core.count { it in union })
            }
            if (v.l.any { it.lowercase() == "\\$phrase" }) best = maxOf(best, 85)
            if (best == 0) continue

            // Negation: "not in" should rank the negated symbol first, and vice versa.
            best += if (negated) (if (v.neg) 40 else -60) else (if (v.neg) -25 else 0)
            if (best > 0) scored += Triple(-best, v.a.firstOrNull()?.length ?: 0, ch)
        }
        return scored.sortedWith(compareBy({ it.first }, { it.second })).map { it.third }.take(limit)
    }

    companion object {
        fun fromJson(json: String) =
            SymbolSearch(Json { ignoreUnknownKeys = true }.decodeFromString<Map<String, Entry>>(json))
    }
}
