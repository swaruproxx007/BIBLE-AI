package com.example.data

import java.util.Locale

data class BibleLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val regionGroup: String, // "Indian" or "Global"
    val bcp47Tag: String,
    val defaultTranslationCode: String,
    val hasBundledPublicDomain: Boolean = false
) {
    val displayLabel: String get() = "$nativeName ($englishName)"
}

object LanguageCatalog {
    val all: List<BibleLanguage> = listOf(
        // Major Indian Languages
        BibleLanguage("en", "English", "English", "Indian & Global", "en-US", "KJV", hasBundledPublicDomain = true),
        BibleLanguage("te", "Telugu", "తెలుగు", "Indian", "te-IN", "TEL_AI"),
        BibleLanguage("hi", "Hindi", "हिन्दी", "Indian", "hi-IN", "HIN_AI"),
        BibleLanguage("ta", "Tamil", "தமிழ்", "Indian", "ta-IN", "TAM_AI"),
        BibleLanguage("kn", "Kannada", "ಕನ್ನಡ", "Indian", "kn-IN", "KAN_AI"),
        BibleLanguage("ml", "Malayalam", "മലയാളം", "Indian", "ml-IN", "MAL_AI"),
        BibleLanguage("bn", "Bengali", "বাংলা", "Indian", "bn-IN", "BEN_AI"),
        BibleLanguage("mr", "Marathi", "मराठी", "Indian", "mr-IN", "MAR_AI"),
        BibleLanguage("gu", "Gujarati", "ગુજરાતી", "Indian", "gu-IN", "GUJ_AI"),
        BibleLanguage("pa", "Punjabi", "ਪੰਜਾਬੀ", "Indian", "pa-IN", "PAN_AI"),
        BibleLanguage("or", "Odia", "ଓଡ଼ିଆ", "Indian", "or-IN", "ORI_AI"),
        // Major Global Languages
        BibleLanguage("es", "Spanish", "Español", "Global", "es-ES", "SPA_AI"),
        BibleLanguage("pt", "Portuguese", "Português", "Global", "pt-BR", "POR_AI"),
        BibleLanguage("fr", "French", "Français", "Global", "fr-FR", "FRA_AI"),
        BibleLanguage("de", "German", "Deutsch", "Global", "de-DE", "DEU_AI"),
        BibleLanguage("ko", "Korean", "한국어", "Global", "ko-KR", "KOR_AI"),
        BibleLanguage("zh", "Chinese", "中文", "Global", "zh-CN", "ZHO_AI"),
        BibleLanguage("sw", "Swahili", "Kiswahili", "Global", "sw-KE", "SWA_AI"),
        BibleLanguage("ar", "Arabic", "العربية", "Global", "ar-SA", "ARA_AI"),
        BibleLanguage("ru", "Russian", "Русский", "Global", "ru-RU", "RUS_AI")
    )

    val supportedCodes: Set<String> = all.map { it.code }.toSet()

    fun byCode(code: String): BibleLanguage =
        all.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: all.first()

    fun byTranslationCode(translationCode: String): BibleLanguage? =
        when (translationCode.uppercase()) {
            "KJV", "WEB", "ASV" -> byCode("en")
            else -> all.firstOrNull { it.defaultTranslationCode.equals(translationCode, ignoreCase = true) }
        }

    fun localeFor(code: String): Locale {
        val lang = byCode(code)
        return Locale.forLanguageTag(lang.bcp47Tag)
    }

    fun displayForPrompt(code: String): String {
        val lang = byCode(code)
        return "${lang.englishName} (${lang.nativeName})"
    }

    val educationClasses: List<Pair<String, String>> = listOf(
        "nursery_10th" to "Nursery to 10th",
        "inter_diploma" to "Inter / Diploma",
        "degree_pg" to "Degree & PG",
        "higher_seniors" to "Higher Seniors (Post-PG / Elders)"
    )

    val quizLevels: List<Triple<String, String, String>> = listOf(
        Triple("Basic", "Basic", "Core stories, well-known people & key verses"),
        Triple("Medium", "Medium", "Parables, chapter flow & Gospel events"),
        Triple("Hard", "Hard", "Epistles, prophets, covenants & chronology"),
        Triple("Very Hard", "Very Hard", "Cross-testament typology, details & geography"),
        Triple("Extreme", "Extreme", "Rare names, prophetic timelines & doctrine"),
        Triple("God Father", "God Father", "Pastor / seminary exegesis, Greek/Hebrew & synthesis")
    )
}
