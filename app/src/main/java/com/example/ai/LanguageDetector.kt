package com.example.ai

import java.util.Locale

data class DetectedLanguage(
    val code: String,
    val displayName: String,
    val scriptName: String,
    val ttsLocaleTag: String,
    val replyDirective: String
)

/**
 * Fast, zero-dependency automatic language & script detector for all AI features inside Create Edit.
 * Accurately identifies native scripts (Hindi/Devanagari, Bengali, Tamil, Telugu, Gujarati, Punjabi,
 * Kannada, Malayalam, Odia, Urdu/Arabic, Cyrillic, CJK, Thai) plus Romanized languages (Hinglish,
 * Banglish, Spanish, French, German, Portuguese, Indonesian, English).
 */
object LanguageDetector {

    private val HINGLISH_MARKERS = setOf(
        "kya", "hai", "hain", "nahin", "nahi", "kaise", "kaisa", "kaisi", "karo", "karna",
        "karne", "banao", "bana", "chahiye", "mera", "meri", "mere", "tum", "tera", "teri",
        "aap", "aaj", "kal", "bahut", "bohot", "accha", "achha", "sahi", "galat", "bhai",
        "yaar", "dost", "matlab", "mein", "aur", "par", "liye", "wala", "wali", "wale",
        "mujhe", "hum", "bhi", "toh", "woh", "yeh", "iska", "uska", "kitna", "kyun",
        "kyunki", "abhi", "jaldi", "batao", "samjhao", "likho", "daal", "hatao", "dikhao",
        "chal", "raha", "rahi", "ho", "gaya", "gayi", "kar", "de", "do", "sab", "kuch"
    )

    private val BANGLISH_MARKERS = setOf(
        "kemon", "acho", "achen", "tumi", "ami", "amra", "korbo", "koro", "korchi", "kore",
        "bhalo", "valo", "hobe", "hobey", "amar", "tomar", "eta", "ota", "ekta", "banabo",
        "banao", "ache", "achey", "nai", "naa", "kothay", "kotha", "kivabe", "ki", "keno",
        "dost", "bhai", "didi", "dada", "sundor", "khub", "ektu", "ekhon", "bolo", "bolbo",
        "dao", "niye", "diye", "korun", "parbo", "parina", "lagbe", "chole", "asche"
    )

    private val SPANISH_MARKERS = setOf(
        "hola", "como", "estas", "que", "para", "por", "gracias", "quiero", "hacer", "puede",
        "video", "pero", "muy", "bien", "necesito", "ayuda", "favor", "porque", "sobre"
    )

    private val FRENCH_MARKERS = setOf(
        "bonjour", "salut", "comment", "merci", "pour", "avec", "je", "suis", "faire", "veux",
        "besoin", "aide", "tres", "bien", "pouvez", "mais", "dans", "pourquoi"
    )

    private val PORTUGUESE_MARKERS = setOf(
        "ola", "como", "voce", "obrigado", "quero", "fazer", "preciso", "ajuda", "muito",
        "bom", "nao", "sim", "porque", "para", "com", "isso"
    )

    private val GERMAN_MARKERS = setOf(
        "hallo", "wie", "geht", "danke", "bitte", "ich", "möchte", "mochte", "machen",
        "hilfe", "nicht", "und", "aber", "warum", "sehr", "gut", "kann"
    )

    private val INDONESIAN_MARKERS = setOf(
        "halo", "apa", "kabar", "saya", "kamu", "terima", "kasih", "buat", "tolong",
        "bagaimana", "bisa", "tidak", "yang", "dan", "untuk", "dengan", "mau"
    )

    private val DEFAULT_ENGLISH = DetectedLanguage(
        code = "en",
        displayName = "English",
        scriptName = "Latin",
        ttsLocaleTag = "en-US",
        replyDirective = "Respond naturally in clear English matching the user's tone."
    )

    fun detect(text: String): DetectedLanguage {
        val sample = text.trim()
        if (sample.isEmpty()) return DEFAULT_ENGLISH

        var devanagari = 0
        var bengali = 0
        var tamil = 0
        var telugu = 0
        var gujarati = 0
        var gurmukhi = 0
        var kannada = 0
        var malayalam = 0
        var odia = 0
        var arabic = 0
        var cyrillic = 0
        var cjk = 0
        var hangul = 0
        var hiraganaKatakana = 0
        var thai = 0

        for (ch in sample) {
            when (ch.code) {
                in 0x0900..0x097F -> devanagari++
                in 0x0980..0x09FF -> bengali++
                in 0x0B80..0x0BFF -> tamil++
                in 0x0C00..0x0C7F -> telugu++
                in 0x0A80..0x0AFF -> gujarati++
                in 0x0A00..0x0A7F -> gurmukhi++
                in 0x0C80..0x0CFF -> kannada++
                in 0x0D00..0x0D7F -> malayalam++
                in 0x0B00..0x0B7F -> odia++
                in 0x0600..0x06FF -> arabic++
                in 0x0400..0x04FF -> cyrillic++
                in 0x3040..0x30FF -> hiraganaKatakana++
                in 0xAC00..0xD7AF -> hangul++
                in 0x4E00..0x9FFF -> cjk++
                in 0x0E00..0x0E7F -> thai++
            }
        }

        val scriptCounts = listOf(
            "bn" to bengali,
            "hi" to devanagari,
            "ta" to tamil,
            "te" to telugu,
            "gu" to gujarati,
            "pa" to gurmukhi,
            "kn" to kannada,
            "ml" to malayalam,
            "or" to odia,
            "ur_ar" to arabic,
            "ru" to cyrillic,
            "ja" to hiraganaKatakana,
            "ko" to hangul,
            "zh" to cjk,
            "th" to thai
        )
        val topScript = scriptCounts.maxByOrNull { it.second }
        if (topScript != null && topScript.second >= 2) {
            return when (topScript.first) {
                "bn" -> DetectedLanguage(
                    "bn", "Bengali (বাংলা)", "Bengali", "bn-IN",
                    "The user wrote in Bengali (বাংলা). You MUST reply strictly in natural, fluent Bengali script (বাংলা)."
                )
                "hi" -> DetectedLanguage(
                    "hi", "Hindi (हिन्दी)", "Devanagari", "hi-IN",
                    "The user wrote in Devanagari script (Hindi/Marathi/Nepali). You MUST reply strictly in the exact same language and Devanagari script."
                )
                "ta" -> DetectedLanguage(
                    "ta", "Tamil (தமிழ்)", "Tamil", "ta-IN",
                    "The user wrote in Tamil (தமிழ்). You MUST reply strictly in natural Tamil script."
                )
                "te" -> DetectedLanguage(
                    "te", "Telugu (తెలుగు)", "Telugu", "te-IN",
                    "The user wrote in Telugu (తెలుగు). You MUST reply strictly in natural Telugu script."
                )
                "gu" -> DetectedLanguage(
                    "gu", "Gujarati (ગુજરાતી)", "Gujarati", "gu-IN",
                    "The user wrote in Gujarati (ગુજરાતી). You MUST reply strictly in natural Gujarati script."
                )
                "pa" -> DetectedLanguage(
                    "pa", "Punjabi (ਪੰਜਾਬੀ)", "Gurmukhi", "pa-IN",
                    "The user wrote in Punjabi (ਪੰਜਾਬੀ). You MUST reply strictly in natural Gurmukhi script."
                )
                "kn" -> DetectedLanguage(
                    "kn", "Kannada (ಕನ್ನಡ)", "Kannada", "kn-IN",
                    "The user wrote in Kannada (ಕನ್ನಡ). You MUST reply strictly in natural Kannada script."
                )
                "ml" -> DetectedLanguage(
                    "ml", "Malayalam (മലയാളം)", "Malayalam", "ml-IN",
                    "The user wrote in Malayalam (മലയാളം). You MUST reply strictly in natural Malayalam script."
                )
                "or" -> DetectedLanguage(
                    "or", "Odia (ଓଡ଼ିଆ)", "Odia", "or-IN",
                    "The user wrote in Odia (ଓଡ଼ିଆ). You MUST reply strictly in natural Odia script."
                )
                "ur_ar" -> DetectedLanguage(
                    "ar", "Urdu / Arabic", "Arabic", "ur-PK",
                    "The user wrote in Urdu/Arabic script. Reply in the exact same language (Urdu if Urdu, Arabic if Arabic) using native script."
                )
                "ja" -> DetectedLanguage(
                    "ja", "Japanese (日本語)", "Japanese", "ja-JP",
                    "The user wrote in Japanese. You MUST reply strictly in natural Japanese."
                )
                "ko" -> DetectedLanguage(
                    "ko", "Korean (한국어)", "Hangul", "ko-KR",
                    "The user wrote in Korean. You MUST reply strictly in natural Korean."
                )
                "zh" -> DetectedLanguage(
                    "zh", "Chinese (中文)", "Han", "zh-CN",
                    "The user wrote in Chinese. You MUST reply strictly in natural Chinese."
                )
                "ru" -> DetectedLanguage(
                    "ru", "Russian (Русский)", "Cyrillic", "ru-RU",
                    "The user wrote in Cyrillic script (Russian/Ukrainian/etc.). Reply in the exact same language."
                )
                "th" -> DetectedLanguage(
                    "th", "Thai (ไทย)", "Thai", "th-TH",
                    "The user wrote in Thai. You MUST reply strictly in natural Thai."
                )
                else -> DEFAULT_ENGLISH
            }
        }

        // Romanized / Latin language detection
        val tokens = sample.lowercase(Locale.US)
            .split(Regex("[^a-zA-Z]+"))
            .filter { it.length >= 2 }

        val banglishHits = tokens.count { it in BANGLISH_MARKERS }
        val hinglishHits = tokens.count { it in HINGLISH_MARKERS }
        val esHits = tokens.count { it in SPANISH_MARKERS }
        val frHits = tokens.count { it in FRENCH_MARKERS }
        val ptHits = tokens.count { it in PORTUGUESE_MARKERS }
        val deHits = tokens.count { it in GERMAN_MARKERS }
        val idHits = tokens.count { it in INDONESIAN_MARKERS }

        val bestLatin = listOf(
            "banglish" to banglishHits,
            "hinglish" to hinglishHits,
            "es" to esHits,
            "fr" to frHits,
            "pt" to ptHits,
            "de" to deHits,
            "id" to idHits
        ).maxByOrNull { it.second }

        if (bestLatin != null && bestLatin.second >= 2) {
            return when (bestLatin.first) {
                "banglish" -> DetectedLanguage(
                    "bn-Latn", "Banglish", "Latin", "bn-IN",
                    "The user wrote in Banglish (Bengali typed in English letters). You MUST reply naturally in Banglish (Roman script Bengali, mixed lightly with English if natural). Do NOT switch to pure English."
                )
                "hinglish" -> DetectedLanguage(
                    "hi-Latn", "Hinglish", "Latin", "hi-IN",
                    "The user wrote in Hinglish (Hindi typed in English letters). You MUST reply naturally in Hinglish (Roman script Hindi, friendly tone). Do NOT use Devanagari or switch to pure English."
                )
                "es" -> DetectedLanguage(
                    "es", "Español", "Latin", "es-ES",
                    "The user wrote in Spanish. You MUST reply strictly in natural Spanish."
                )
                "fr" -> DetectedLanguage(
                    "fr", "Français", "Latin", "fr-FR",
                    "The user wrote in French. You MUST reply strictly in natural French."
                )
                "pt" -> DetectedLanguage(
                    "pt", "Português", "Latin", "pt-BR",
                    "The user wrote in Portuguese. You MUST reply strictly in natural Portuguese."
                )
                "de" -> DetectedLanguage(
                    "de", "Deutsch", "Latin", "de-DE",
                    "The user wrote in German. You MUST reply strictly in natural German."
                )
                "id" -> DetectedLanguage(
                    "id", "Bahasa Indonesia", "Latin", "id-ID",
                    "The user wrote in Indonesian. You MUST reply strictly in natural Bahasa Indonesia."
                )
                else -> DEFAULT_ENGLISH
            }
        }

        // Single strong Hinglish / Banglish cue for short queries like "kemon?" or "banao"
        if (banglishHits == 1 && tokens.size <= 4) {
            return DetectedLanguage(
                "bn-Latn", "Banglish", "Latin", "bn-IN",
                "The user likely wrote in Banglish (Romanized Bengali). Reply naturally in the exact same language (Banglish)."
            )
        }
        if (hinglishHits == 1 && tokens.size <= 4) {
            return DetectedLanguage(
                "hi-Latn", "Hinglish", "Latin", "hi-IN",
                "The user likely wrote in Hinglish (Romanized Hindi). Reply naturally in the exact same language (Hinglish)."
            )
        }

        return DEFAULT_ENGLISH
    }

    /**
     * Wraps any prompt with a strict automatic language mirroring directive matching the user's message.
     */
    fun buildAutoLanguageSystemRule(): String = """
        AUTOMATIC LANGUAGE DETECTION & MIRRORING (MANDATORY FOR EVERY MESSAGE):
        - Automatically detect the exact language AND script the user writes in — including Hindi (हिन्दी Devanagari), Bengali (বাংলা), Hinglish (Roman Hindi), Banglish (Roman Bengali), Tamil, Telugu, Marathi, Gujarati, Punjabi, Kannada, Malayalam, Odia, Assamese, Nepali, Urdu, Arabic, English, Spanish, French, German, Portuguese, Indonesian, Russian, Japanese, Korean, Chinese, Thai, or ANY other world language.
        - ALWAYS reply strictly in the EXACT same language and script the user used. Never switch to English unless the user writes in English.
        - If the user mixes two languages (e.g. Hinglish or Banglish), mirror that exact natural mixed style in Roman letters.
    """.trimIndent()
}
