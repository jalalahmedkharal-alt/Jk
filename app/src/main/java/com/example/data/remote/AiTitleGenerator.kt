package com.example.data.remote

import com.example.model.AiProvider
import com.example.model.AppSettings
import com.example.model.GeneratedTitleItem
import com.example.model.SelectedChannelContext
import com.example.model.TextScriptUtils
import com.example.model.TitleLanguage
import com.example.model.TitleStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class GeneratedTitleBatch(
    val intro: String,
    val titles: List<GeneratedTitleItem>
)

class MissingApiKeyException(val provider: AiProvider) :
    Exception("Missing API key for ${provider.displayName}")

class AiTitleGenerator {

    suspend fun generateTitles(
        settings: AppSettings,
        userRequest: String,
        selectedChannels: List<SelectedChannelContext>,
        previousTitles: List<String>,
        previousNormalizedTitles: Set<String>,
        count: Int
    ): GeneratedTitleBatch = withContext(Dispatchers.IO) {
        val apiKey = settings.activeApiKey
        if (apiKey.isBlank()) {
            throw MissingApiKeyException(settings.activeProvider)
        }

        val systemPrompt = buildSystemPrompt(
            language = settings.selectedLanguage,
            style = settings.selectedStyle,
            count = count
        )
        val userPrompt = buildUserPrompt(
            userRequest = userRequest,
            selectedChannels = selectedChannels,
            previousTitles = previousTitles,
            language = settings.selectedLanguage,
            style = settings.selectedStyle,
            count = count
        )

        val rawResponseText = invokeProvider(
            provider = settings.activeProvider,
            model = settings.activeModel,
            apiKey = apiKey,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt
        )

        var parsed = parseTitleBatch(rawResponseText, count)
        val deduped = filterOutDuplicates(parsed.titles, previousNormalizedTitles)

        if (deduped.isEmpty()) {
            val retryPrompt = "$userPrompt\n\nCRITICAL: Your previous suggestions overlapped with existing history. Generate $count completely different, never-seen-before titles with fresh angles and different opening words."
            val retryRaw = invokeProvider(
                provider = settings.activeProvider,
                model = settings.activeModel,
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                userPrompt = retryPrompt
            )
            parsed = parseTitleBatch(retryRaw, count)
            val retryDeduped = filterOutDuplicates(parsed.titles, previousNormalizedTitles)
            parsed.copy(titles = if (retryDeduped.isNotEmpty()) retryDeduped else parsed.titles)
        } else {
            parsed.copy(titles = deduped)
        }
    }

    private suspend fun invokeProvider(
        provider: AiProvider,
        model: String,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String
    ): String {
        return when (provider) {
            AiProvider.GEMINI -> {
                val body = AiNetworkClient.buildGeminiRequestBody(systemPrompt, userPrompt)
                val response = AiNetworkClient.geminiApi.generateContent(
                    model = model,
                    apiKey = apiKey,
                    body = body
                )
                if (!response.isSuccessful) {
                    val errorMsg = AiNetworkClient.extractApiErrorMessage(
                        response.errorBody()?.string(),
                        response.code(),
                        provider.displayName
                    )
                    throw IllegalStateException(errorMsg)
                }
                val raw = response.body()?.string().orEmpty()
                extractGeminiText(raw)
            }

            AiProvider.OPENAI -> {
                val body = AiNetworkClient.buildOpenAiRequestBody(model, systemPrompt, userPrompt)
                val response = AiNetworkClient.openAiApi.createChatCompletion(
                    authorization = "Bearer $apiKey",
                    body = body
                )
                if (!response.isSuccessful) {
                    val errorMsg = AiNetworkClient.extractApiErrorMessage(
                        response.errorBody()?.string(),
                        response.code(),
                        provider.displayName
                    )
                    throw IllegalStateException(errorMsg)
                }
                val raw = response.body()?.string().orEmpty()
                extractOpenAiText(raw)
            }
        }
    }

    private fun extractGeminiText(rawJson: String): String {
        val root = JSONObject(rawJson)
        val candidates = root.optJSONArray("candidates")
            ?: throw IllegalStateException("Gemini returned no candidates.")
        if (candidates.length() == 0) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        val content = candidates.getJSONObject(0).optJSONObject("content")
        val parts = content?.optJSONArray("parts")
        val textBuilder = StringBuilder()
        if (parts != null) {
            for (i in 0 until parts.length()) {
                textBuilder.append(parts.getJSONObject(i).optString("text"))
            }
        }
        val result = textBuilder.toString().trim()
        if (result.isBlank()) throw IllegalStateException("Gemini returned empty content.")
        return result
    }

    private fun extractOpenAiText(rawJson: String): String {
        val root = JSONObject(rawJson)
        val choices = root.optJSONArray("choices")
            ?: throw IllegalStateException("OpenAI returned no choices.")
        if (choices.length() == 0) {
            throw IllegalStateException("OpenAI returned an empty response.")
        }
        val content = choices.getJSONObject(0)
            .optJSONObject("message")
            ?.optString("content")
            .orEmpty()
            .trim()
        if (content.isBlank()) throw IllegalStateException("OpenAI returned empty content.")
        return content
    }

    private fun buildSystemPrompt(
        language: TitleLanguage,
        style: TitleStyle,
        count: Int
    ): String {
        val languageInstruction = when (language) {
            TitleLanguage.ENGLISH ->
                "Write ALL titles and hooks in crisp, natural, high-CTR English."
            TitleLanguage.ROMAN_URDU ->
                "Write ALL titles and hooks in natural, viral Pakistani/Indian Roman Urdu (e.g., 'Kya Aap Jante Hain...', 'Asal Kahani Jo Chupayi Gayi'). Do NOT use Arabic/Urdu script; use Latin script only."
            TitleLanguage.URDU ->
                "Write ALL titles and hooks in authentic, expressive Urdu script (اردو نستعلیق / عربی رسم الخط). Do NOT use Roman Urdu or English sentences unless a proper noun requires it."
        }

        return """
            You are TitleSpark, an elite YouTube packaging strategist and viral CTR copywriter.
            Your job is to infer the exact content style, audience psychology, and niche DNA from the creator's saved reference YouTube channel URLs, handles, niche categories, and 1-line topic notes—and generate completely fresh, non-repetitive, high-CTR video titles.

            LANGUAGE RULE:
            $languageInstruction

            STYLE RULE:
            Target style: ${style.label} — ${style.promptDescription}

            ANTI-REPETITION RULE:
            Never repeat, slightly reword, or reuse the exact hook pattern of any title listed in the creator's Generated History Log. Every title must introduce a fresh topic angle, fresh framing, and distinct opening words.

            OUTPUT FORMAT (STRICT JSON ONLY):
            Return valid JSON matching this exact schema:
            {
              "intro": "A brief 1-sentence note (in the same language as the titles) mentioning the niche inspiration.",
              "titles": [
                {
                  "title": "The catchy YouTube video title",
                  "hook": "A brief 1-line Video Hook / Idea explaining what the video is about and why viewers will click."
                }
              ]
            }
            Generate exactly $count item(s) inside "titles".
        """.trimIndent()
    }

    private fun buildUserPrompt(
        userRequest: String,
        selectedChannels: List<SelectedChannelContext>,
        previousTitles: List<String>,
        language: TitleLanguage,
        style: TitleStyle,
        count: Int
    ): String {
        val channelsBlock = if (selectedChannels.isEmpty()) {
            "No specific reference channels selected. Use the user's message below to infer the niche."
        } else {
            selectedChannels.joinToString("\n") { ch ->
                val notePart = if (ch.topicNote.isNotBlank()) " | Topic Note: ${ch.topicNote}" else ""
                "- Niche: ${ch.categoryName} | Channel: ${ch.displayName} (${ch.url})$notePart"
            }
        }

        val historyBlock = if (previousTitles.isEmpty()) {
            "None yet."
        } else {
            previousTitles.take(60).joinToString("\n") { "- $it" }
        }

        return """
            CREATOR REQUEST:
            ${userRequest.ifBlank { "Generate $count fresh, viral YouTube video title(s) matching my selected channels." }}

            SELECTED REFERENCE CHANNELS & NICHES:
            $channelsBlock

            PARAMETERS:
            - Quantity: $count title(s)
            - Title Language: ${language.label}
            - Title Style: ${style.label}

            GENERATED HISTORY LOG (DO NOT REPEAT OR CLOSELY PARAPHRASE ANY OF THESE):
            $historyBlock
        """.trimIndent()
    }

    private fun parseTitleBatch(rawText: String, expectedCount: Int): GeneratedTitleBatch {
        val cleaned = rawText.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val jsonStart = cleaned.indexOf('{')
        val jsonEnd = cleaned.lastIndexOf('}')
        if (jsonStart >= 0 && jsonEnd > jsonStart) {
            val slice = cleaned.substring(jsonStart, jsonEnd + 1)
            val parsed = runCatching {
                val obj = JSONObject(slice)
                val intro = obj.optString("intro").trim()
                val arr = obj.optJSONArray("titles") ?: JSONArray()
                val items = mutableListOf<GeneratedTitleItem>()
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val title = item.optString("title").trim()
                    val hook = item.optString("hook").trim()
                    if (title.isNotBlank()) {
                        items.add(
                            GeneratedTitleItem(
                                title = title,
                                hook = hook.ifBlank { "Strong curiosity-driven opening tailored to this niche." }
                            )
                        )
                    }
                }
                if (items.isNotEmpty()) GeneratedTitleBatch(intro, items) else null
            }.getOrNull()

            if (parsed != null) return parsed
        }

        // Fallback if model returned plain lines
        val lines = cleaned.lines()
            .map { it.replace(Regex("^\\d+[.)\\-]\\s*"), "").trim() }
            .filter { it.isNotBlank() }
            .take(expectedCount)
            .map { GeneratedTitleItem(title = it, hook = "Fresh creator angle inspired by your niche.") }

        if (lines.isEmpty()) {
            throw IllegalStateException("Could not parse titles from AI response.")
        }
        return GeneratedTitleBatch(intro = "", titles = lines)
    }

    private fun filterOutDuplicates(
        items: List<GeneratedTitleItem>,
        previousNormalizedTitles: Set<String>
    ): List<GeneratedTitleItem> {
        val seenInBatch = mutableSetOf<String>()
        return items.filter { item ->
            val norm = TextScriptUtils.normalizeTitle(item.title)
            norm.isNotBlank() && norm !in previousNormalizedTitles && seenInBatch.add(norm)
        }
    }
}
