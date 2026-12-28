package com.example.domain.quran

/**
 * Display-only helper for Mushaf rendering.
 * Never mutates stored Quran text in Room or alters letters/diacritics.
 */
object QuranDisplayHelper {
    const val BISMILLAH_DISPLAY = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"

    private val bismillahNormalizedTokens = listOf("بسم", "الله", "الرحمن", "الرحيم")
    private val whitespaceRegex = Regex("\\s+")

    /**
     * Returns true when a standalone centered Bismillah header should appear above Ayah 1.
     * - Surah 1 (Al-Fatihah): Bismillah IS Ayah 1 (do not duplicate above it).
     * - Surah 9 (At-Tawbah): No Bismillah.
     */
    fun shouldShowBismillahHeader(surahNumber: Int): Boolean =
        surahNumber != 1 && surahNumber != 9

    /**
     * If `quran-uthmani` prepends the Bismillah to Ayah 1 of surahs 2..114 (excluding 9),
     * slice off only those exact 4 leading tokens for display so it is not duplicated.
     * All remaining characters, vowels, and Uthmani marks are returned untouched.
     */
    fun stripLeadingBismillahForDisplay(
        surahNumber: Int,
        numberInSurah: Int,
        textUthmani: String
    ): String {
        if (!shouldShowBismillahHeader(surahNumber) || numberInSurah != 1) {
            return textUthmani
        }

        // Skip optional UTF-8 BOM and leading whitespace while tracking original character index
        var idx = 0
        while (idx < textUthmani.length && (textUthmani[idx] == '\uFEFF' || textUthmani[idx].isWhitespace())) {
            idx++
        }

        val tokenRanges = mutableListOf<IntRange>()
        var cursor = idx
        while (cursor < textUthmani.length && tokenRanges.size < 4) {
            while (cursor < textUthmani.length && textUthmani[cursor].isWhitespace()) cursor++
            val start = cursor
            while (cursor < textUthmani.length && !textUthmani[cursor].isWhitespace()) cursor++
            if (cursor > start) {
                tokenRanges.add(start until cursor)
            }
        }

        if (tokenRanges.size < 4) return textUthmani

        val normalizedFirstFour = tokenRanges.map { range ->
            ArabicTextNormalizer.normalizeForSearch(textUthmani.substring(range))
                .replace(whitespaceRegex, "")
        }

        if (normalizedFirstFour != bismillahNormalizedTokens) {
            return textUthmani
        }

        var remainderStart = tokenRanges.last().last + 1
        while (remainderStart < textUthmani.length && textUthmani[remainderStart].isWhitespace()) {
            remainderStart++
        }
        val remainder = textUthmani.substring(remainderStart)
        return if (remainder.isNotBlank()) remainder else textUthmani
    }
}
