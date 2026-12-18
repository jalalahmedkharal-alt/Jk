package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryWithChannels
import com.example.data.local.ChannelLinkEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.GeneratedHistoryEntity
import com.example.data.local.SettingsDataStore
import com.example.data.remote.AiTitleGenerator
import com.example.data.remote.GeneratedTitleBatch
import com.example.model.AiProvider
import com.example.model.AppSettings
import com.example.model.ChannelUrlParser
import com.example.model.ChatMessage
import com.example.model.GeneratedTitleItem
import com.example.model.SelectedChannelContext
import com.example.model.TextScriptUtils
import com.example.model.TitleLanguage
import com.example.model.TitleStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class TitleSparkRepository(
    private val database: AppDatabase,
    private val settingsStore: SettingsDataStore,
    private val titleGenerator: AiTitleGenerator = AiTitleGenerator()
) {
    private val categoryDao = database.categoryDao()
    private val channelDao = database.channelLinkDao()
    private val historyDao = database.generatedHistoryDao()
    private val chatDao = database.chatMessageDao()

    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow
    val categoriesWithChannelsFlow: Flow<List<CategoryWithChannels>> =
        categoryDao.observeCategoriesWithChannels()
    val historyFlow: Flow<List<GeneratedHistoryEntity>> = historyDao.observeHistory()

    val messagesFlow: Flow<List<ChatMessage>> = chatDao.observeMessages().map { entities ->
        entities.map { entity ->
            ChatMessage(
                id = entity.id,
                isUser = entity.isUser,
                text = entity.text,
                intro = entity.intro,
                titles = decodeTitles(entity.titlesJson),
                isError = entity.isError,
                isMissingKeyError = entity.isMissingKeyError,
                timestamp = entity.createdAt
            )
        }
    }

    suspend fun addCategory(name: String): Long {
        val cleaned = name.trim()
        require(cleaned.isNotBlank()) { "Category name cannot be empty." }
        return categoryDao.insertCategory(CategoryEntity(name = cleaned))
    }

    suspend fun deleteCategory(categoryId: Long) {
        categoryDao.deleteCategoryById(categoryId)
    }

    suspend fun addChannelLink(categoryId: Long, rawUrl: String, topicNote: String) {
        val normalizedUrl = ChannelUrlParser.normalizeUrl(rawUrl)
        val displayName = ChannelUrlParser.extractDisplayName(rawUrl)
        channelDao.insertChannel(
            ChannelLinkEntity(
                categoryId = categoryId,
                url = normalizedUrl,
                displayName = displayName,
                topicNote = topicNote.trim(),
                isSelected = true
            )
        )
    }

    suspend fun toggleChannelSelected(channelId: Long, isSelected: Boolean) {
        channelDao.updateSelection(channelId, isSelected)
    }

    suspend fun setAllChannelsSelected(isSelected: Boolean) {
        channelDao.updateAllSelection(isSelected)
    }

    suspend fun updateChannelTopicNote(channelId: Long, topicNote: String) {
        channelDao.updateTopicNote(channelId, topicNote.trim())
    }

    suspend fun deleteChannel(channelId: Long) {
        channelDao.deleteChannelById(channelId)
    }

    suspend fun saveProviderSettings(
        activeProvider: AiProvider,
        geminiApiKey: String,
        geminiModel: String,
        openAiApiKey: String,
        openAiModel: String
    ) {
        settingsStore.saveProviderSettings(
            activeProvider = activeProvider,
            geminiApiKey = geminiApiKey,
            geminiModel = geminiModel,
            openAiApiKey = openAiApiKey,
            openAiModel = openAiModel
        )
    }

    suspend fun setDarkTheme(isDark: Boolean) = settingsStore.setDarkTheme(isDark)
    suspend fun setLanguage(language: TitleLanguage) = settingsStore.setLanguage(language)
    suspend fun setStyle(style: TitleStyle) = settingsStore.setStyle(style)

    suspend fun addUserChatMessage(text: String) {
        chatDao.insertMessage(
            ChatMessageEntity(
                isUser = true,
                text = text.trim()
            )
        )
    }

    suspend fun addAssistantResultMessage(
        batch: GeneratedTitleBatch,
        language: TitleLanguage,
        style: TitleStyle,
        nicheSummary: String
    ) {
        val historyEntries = batch.titles.map { item ->
            GeneratedHistoryEntity(
                title = item.title,
                normalizedTitle = TextScriptUtils.normalizeTitle(item.title),
                hook = item.hook,
                language = language.label,
                style = style.label,
                nicheSummary = nicheSummary
            )
        }
        historyDao.insertAll(historyEntries)

        chatDao.insertMessage(
            ChatMessageEntity(
                isUser = false,
                text = "",
                intro = batch.intro,
                titlesJson = encodeTitles(batch.titles)
            )
        )
    }

    suspend fun addAssistantErrorMessage(message: String, isMissingKey: Boolean = false) {
        chatDao.insertMessage(
            ChatMessageEntity(
                isUser = false,
                text = message,
                isError = true,
                isMissingKeyError = isMissingKey
            )
        )
    }

    suspend fun clearChatOnly() {
        chatDao.clearAll()
    }

    suspend fun deleteHistoryItem(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearHistoryLog() {
        historyDao.clearAll()
    }

    suspend fun generateTitles(
        settings: AppSettings,
        userRequest: String,
        selectedChannels: List<SelectedChannelContext>,
        count: Int
    ): GeneratedTitleBatch {
        val recentTitles = historyDao.getRecentTitles()
        val normalizedSet = historyDao.getAllNormalizedTitles().toSet()
        return titleGenerator.generateTitles(
            settings = settings,
            userRequest = userRequest,
            selectedChannels = selectedChannels,
            previousTitles = recentTitles,
            previousNormalizedTitles = normalizedSet,
            count = count
        )
    }

    private fun encodeTitles(titles: List<GeneratedTitleItem>): String {
        val arr = JSONArray()
        titles.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("title", item.title)
                    put("hook", item.hook)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeTitles(json: String): List<GeneratedTitleItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { index ->
                val obj = arr.optJSONObject(index) ?: return@mapNotNull null
                val title = obj.optString("title").trim()
                val hook = obj.optString("hook").trim()
                if (title.isNotBlank()) GeneratedTitleItem(title, hook) else null
            }
        }.getOrDefault(emptyList())
    }
}
