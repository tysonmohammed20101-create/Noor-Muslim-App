package com.example.domain.quran

object ArabicTextNormalizer {
    private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")

    /**
     * Returns a search-only normalized Arabic string with diacritics and tatweel removed.
     * NEVER use this to alter displayed Quran text.
     */
    fun normalizeForSearch(input: String): String {
        return input
            .replace(diacriticsRegex, "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .trim()
            .lowercase()
    }
}
