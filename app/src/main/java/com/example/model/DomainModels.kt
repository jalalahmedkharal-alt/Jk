package com.example.model

enum class AiProvider(val displayName: String, val defaultModel: String) {
    GEMINI("Google Gemini", "gemini-2.5-flash"),
    OPENAI("OpenAI ChatGPT", "gpt-4o-mini")
}

enum class TitleLanguage(val label: String, val nativeHint: String) {
    ENGLISH("English", "Global CTR"),
    ROMAN_URDU("Roman Urdu", "Desi / Hinglish"),
    URDU("Urdu", "اردو")
}

enum class TitleStyle(val label: String, val promptDescription: String) {
    VIRAL_CLICKBAIT(
        "Viral / Clickbait",
        "High-stakes, emotional trigger, bold contrast, urgent curiosity without lying"
    ),
    CURIOSITY(
        "Curiosity",
        "Open-loop mystery, unexpected twist, compelling unanswered question"
    ),
    DOCUMENTARY_STORY(
        "Documentary / Story",
        "Cinematic narrative tension, timeline/rise-and-fall framing, deep intrigue"
    ),
    SHORT_PUNCHY(
        "Short & Punchy",
        "Under 50 characters, razor-sharp hook, high mobile readability"
    )
}

data class AppSettings(
    val activeProvider: AiProvider = AiProvider.GEMINI,
    val geminiApiKey: String = "",
    val geminiModel: String = AiProvider.GEMINI.defaultModel,
    val openAiApiKey: String = "",
    val openAiModel: String = AiProvider.OPENAI.defaultModel,
    val isDarkTheme: Boolean = false,
    val selectedLanguage: TitleLanguage = TitleLanguage.ENGLISH,
    val selectedStyle: TitleStyle = TitleStyle.VIRAL_CLICKBAIT
) {
    val activeApiKey: String
        get() = when (activeProvider) {
            AiProvider.GEMINI -> geminiApiKey.trim()
            AiProvider.OPENAI -> openAiApiKey.trim()
        }

    val activeModel: String
        get() = when (activeProvider) {
            AiProvider.GEMINI -> geminiModel.trim().ifBlank { AiProvider.GEMINI.defaultModel }
            AiProvider.OPENAI -> openAiModel.trim().ifBlank { AiProvider.OPENAI.defaultModel }
        }

    val hasActiveKey: Boolean
        get() = activeApiKey.isNotBlank()
}

data class GeneratedTitleItem(
    val title: String,
    val hook: String
)

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val intro: String = "",
    val titles: List<GeneratedTitleItem> = emptyList(),
    val isError: Boolean = false,
    val isMissingKeyError: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class SelectedChannelContext(
    val categoryName: String,
    val displayName: String,
    val url: String,
    val topicNote: String
)

object TextScriptUtils {
    private val ARABIC_URDU_REGEX = Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\uFB50-\\uFDFF\\uFE70-\\uFEFF]")

    fun containsRtlScript(text: String): Boolean {
        return ARABIC_URDU_REGEX.containsMatchIn(text)
    }

    fun normalizeTitle(title: String): String {
        return title.lowercase()
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}

object ChannelUrlParser {
    fun extractDisplayName(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return "YouTube Channel"

        if (trimmed.startsWith("@")) {
            return trimmed.substringBefore("/").substringBefore("?")
        }

        val withoutQuery = trimmed.substringBefore("?").trimEnd('/')
        val handleMatch = Regex("youtube\\.com/(@[^/]+)", RegexOption.IGNORE_CASE).find(withoutQuery)
        if (handleMatch != null) {
            return handleMatch.groupValues[1]
        }

        val pathSegments = withoutQuery
            .replace(Regex("^https?://(www\\.|m\\.)?(youtube\\.com|youtu\\.be)/?", RegexOption.IGNORE_CASE), "")
            .split("/")
            .filter { it.isNotBlank() }

        return when {
            pathSegments.isEmpty() -> trimmed
            pathSegments.size >= 2 && pathSegments[0].lowercase() in listOf("c", "user", "channel") ->
                pathSegments[1]
            else -> pathSegments.last()
        }.take(48)
    }

    fun normalizeUrl(rawInput: String): String {
        val trimmed = rawInput.trim()
        return when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("@") -> "https://www.youtube.com/$trimmed"
            trimmed.contains("youtube.com", ignoreCase = true) -> "https://$trimmed"
            else -> "https://www.youtube.com/@${trimmed.removePrefix("@")}"
        }
    }
}
