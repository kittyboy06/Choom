package com.choom.app.search

import java.text.Normalizer
import java.util.Locale

object SearchNormalizer {
    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val whitespaceRegex = Regex("\\s+")

    fun normalizeText(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return diacriticsRegex.replace(decomposed, "")
            .lowercase(Locale.ROOT)
            .replace(whitespaceRegex, " ")
            .trim()
    }

    fun matchesNormalized(haystack: String, normalizedQuery: String): Boolean {
        if (normalizedQuery.isEmpty()) return false
        return normalizeText(haystack).contains(normalizedQuery)
    }
}
