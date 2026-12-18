package com.klashworld.coach

import kotlin.math.max

data class NameMatchResult(
    val canonicalName: String,
    val confidence: Float,
    val confirmed: Boolean
)

class PlayerNameMatcher(private val knownRoster: List<String>) {

    fun normalize(raw: String): String =
        raw.lowercase()
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun match(rawOcrName: String): NameMatchResult {
        val target = normalize(rawOcrName)
        if (target.isEmpty()) return NameMatchResult(rawOcrName.trim(), 0f, false)

        var bestName = rawOcrName.trim()
        var bestScore = 0f

        for (candidate in knownRoster) {
            val normCand = normalize(candidate)
            val score = when {
                normCand == target -> 1.0f
                normCand.contains(target) || target.contains(normCand) -> 0.85f
                else -> tokenOverlapScore(target, normCand)
            }
            if (score > bestScore) {
                bestScore = score
                bestName = candidate
            }
        }

        return NameMatchResult(
            canonicalName = bestName,
            confidence = bestScore,
            confirmed = bestScore >= 0.80f
        )
    }

    private fun tokenOverlapScore(a: String, b: String): Float {
        val ta = a.split(" ").filter { it.isNotBlank() }.toSet()
        val tb = b.split(" ").filter { it.isNotBlank() }.toSet()
        if (ta.isEmpty() || tb.isEmpty()) return 0f
        val inter = ta.intersect(tb).size.toFloat()
        return inter / max(ta.size, tb.size).toFloat()
    }
}
