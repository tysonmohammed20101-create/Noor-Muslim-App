package com.example.domain.model

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

data class SupportedLanguage(
    val code: String,
    val nativeName: String,
    val isRtl: Boolean = false
)

object AppLanguage {
    const val DEFAULT_TAG = "ar"

    val all: List<SupportedLanguage> = listOf(
        SupportedLanguage("ar", "العربية", isRtl = true),
        SupportedLanguage("en", "English", isRtl = false),
        SupportedLanguage("fr", "Français", isRtl = false),
        SupportedLanguage("es", "Español", isRtl = false),
        SupportedLanguage("pt", "Português", isRtl = false),
        SupportedLanguage("it", "Italiano", isRtl = false),
        SupportedLanguage("de", "Deutsch", isRtl = false),
        SupportedLanguage("tr", "Türkçe", isRtl = false),
        SupportedLanguage("ur", "اردو", isRtl = true),
        SupportedLanguage("fa", "فارسی", isRtl = true),
        SupportedLanguage("id", "Bahasa Indonesia", isRtl = false),
        SupportedLanguage("ms", "Bahasa Melayu", isRtl = false),
        SupportedLanguage("bn", "বাংলা", isRtl = false),
        SupportedLanguage("hi", "हिन्दी", isRtl = false),
        SupportedLanguage("ru", "Русский", isRtl = false),
        SupportedLanguage("zh", "中文", isRtl = false),
        SupportedLanguage("ja", "日本語", isRtl = false),
        SupportedLanguage("ko", "한국어", isRtl = false),
        SupportedLanguage("sw", "Kiswahili", isRtl = false),
        SupportedLanguage("ha", "Hausa", isRtl = false)
    )

    private val rtlCodes = setOf("ar", "ur", "fa")

    private fun normalizeCode(raw: String): String {
        val base = raw.substringBefore('-').substringBefore('_').lowercase(Locale.ROOT)
        return when (base) {
            "in" -> "id" // Legacy Java/Android Indonesian code
            else -> base
        }
    }

    /**
     * Resolves the effective language tag:
     * - Arabic ("ar") is always the primary and default language regardless of device locale.
     * - Another supported language is used ONLY when explicitly selected in Settings.
     */
    fun resolveEffectiveTag(preferenceTag: String): String {
        if (preferenceTag.isNotBlank() && preferenceTag != "system") {
            val normalized = normalizeCode(preferenceTag)
            if (all.any { it.code == normalized }) return normalized
        }
        return DEFAULT_TAG
    }

    fun isRtl(languageTag: String): Boolean =
        normalizeCode(languageTag) in rtlCodes

    fun displayNameFor(preferenceTag: String): String {
        val effective = resolveEffectiveTag(preferenceTag)
        return all.firstOrNull { it.code == effective }?.nativeName ?: "العربية"
    }

    fun localeForTag(tag: String): Locale {
        val effective = resolveEffectiveTag(tag)
        return Locale.forLanguageTag(effective)
    }

    /**
     * Returns a Context configured with the app's active locale and layout direction,
     * ensuring notifications and widgets always match the in-app language (Arabic by default)
     * rather than drifting to the device's system language.
     */
    fun localizedContext(base: Context, preferenceTag: String): Context {
        val effective = resolveEffectiveTag(preferenceTag)
        val locale = Locale.forLanguageTag(effective)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
