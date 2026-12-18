package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.CategoryWithChannels
import com.example.data.local.GeneratedHistoryEntity
import com.example.data.local.SettingsDataStore
import com.example.data.remote.MissingApiKeyException
import com.example.data.repository.TitleSparkRepository
import com.example.model.AiProvider
import com.example.model.AppSettings
import com.example.model.ChatMessage
import com.example.model.SelectedChannelContext
import com.example.model.TitleLanguage
import com.example.model.TitleStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "TitleSparkViewModel"

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val categories: List<CategoryWithChannels> = emptyList(),
    val messages: List<ChatMessage> = emptyList(),
    val historyLog: List<GeneratedHistoryEntity> = emptyList(),
    val isGenerating: Boolean = false,
    val showSettingsModal: Boolean = false,
    val showMissingKeyDialog: Boolean = false,
    val snackbarMessage: String? = null
) {
    val selectedChannelContexts: List<SelectedChannelContext>
        get() = categories.flatMap { cat ->
            cat.channels
                .filter { it.isSelected }
                .map { ch ->
                    SelectedChannelContext(
                        categoryName = cat.category.name,
                        displayName = ch.displayName,
                        url = ch.url,
                        topicNote = ch.topicNote
                    )
                }
        }

    val totalChannelsCount: Int
        get() = categories.sumOf { it.channels.size }

    val selectedChannelsCount: Int
        get() = selectedChannelContexts.size
}

private data class EphemeralUiFlags(
    val isGenerating: Boolean = false,
    val showSettingsModal: Boolean = false,
    val showMissingKeyDialog: Boolean = false,
    val snackbarMessage: String? = null
)

class TitleSparkViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TitleSparkRepository(
        database = AppDatabase.getInstance(application),
        settingsStore = SettingsDataStore(application)
    )

    private val flags = MutableStateFlow(EphemeralUiFlags())

    val uiState: StateFlow<MainUiState> = combine(
        repository.settingsFlow,
        repository.categoriesWithChannelsFlow,
        repository.messagesFlow,
        repository.historyFlow,
        flags
    ) { settings, categories, messages, history, uiFlags ->
        MainUiState(
            settings = settings,
            categories = categories,
            messages = messages,
            historyLog = history,
            isGenerating = uiFlags.isGenerating,
            showSettingsModal = uiFlags.showSettingsModal,
            showMissingKeyDialog = uiFlags.showMissingKeyDialog,
            snackbarMessage = uiFlags.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    fun openSettings() {
        flags.update { it.copy(showSettingsModal = true, showMissingKeyDialog = false) }
    }

    fun closeSettings() {
        flags.update { it.copy(showSettingsModal = false) }
    }

    fun dismissMissingKeyDialog() {
        flags.update { it.copy(showMissingKeyDialog = false) }
    }

    fun clearSnackbar() {
        flags.update { it.copy(snackbarMessage = null) }
    }

    fun showSnackbar(message: String) {
        flags.update { it.copy(snackbarMessage = message) }
    }

    fun toggleDarkTheme() {
        val next = !uiState.value.settings.isDarkTheme
        viewModelScope.launch {
            repository.setDarkTheme(next)
        }
    }

    fun selectLanguage(language: TitleLanguage) {
        viewModelScope.launch {
            repository.setLanguage(language)
        }
    }

    fun selectStyle(style: TitleStyle) {
        viewModelScope.launch {
            repository.setStyle(style)
        }
    }

    fun saveProviderSettings(
        activeProvider: AiProvider,
        geminiApiKey: String,
        geminiModel: String,
        openAiApiKey: String,
        openAiModel: String
    ) {
        viewModelScope.launch {
            repository.saveProviderSettings(
                activeProvider = activeProvider,
                geminiApiKey = geminiApiKey,
                geminiModel = geminiModel,
                openAiApiKey = openAiApiKey,
                openAiModel = openAiModel
            )
            flags.update {
                it.copy(
                    showSettingsModal = false,
                    snackbarMessage = "${activeProvider.displayName} settings saved locally."
                )
            }
        }
    }

    fun addCategory(name: String) {
        val cleaned = name.trim()
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            repository.addCategory(cleaned)
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
        }
    }

    fun addChannelLink(categoryId: Long, rawUrl: String, topicNote: String) {
        if (rawUrl.isBlank()) return
        viewModelScope.launch {
            repository.addChannelLink(categoryId, rawUrl, topicNote)
        }
    }

    fun toggleChannelSelected(channelId: Long, isSelected: Boolean) {
        viewModelScope.launch {
            repository.toggleChannelSelected(channelId, isSelected)
        }
    }

    fun setAllChannelsSelected(isSelected: Boolean) {
        viewModelScope.launch {
            repository.setAllChannelsSelected(isSelected)
        }
    }

    fun updateChannelTopicNote(channelId: Long, note: String) {
        viewModelScope.launch {
            repository.updateChannelTopicNote(channelId, note)
        }
    }

    fun deleteChannel(channelId: Long) {
        viewModelScope.launch {
            repository.deleteChannel(channelId)
        }
    }

    fun generateQuickTitle() {
        sendMessage(
            userPrompt = "Generate 1 fresh, viral video title for my selected channel niche.",
            count = 1
        )
    }

    fun generateFiveMoreTitles() {
        sendMessage(
            userPrompt = "Generate 5 more fresh, high-CTR video titles with completely different angles.",
            count = 5
        )
    }

    fun sendMessage(userPrompt: String, count: Int = 1) {
        val state = uiState.value
        if (state.isGenerating) return

        val trimmed = userPrompt.trim()
        if (trimmed.isBlank()) return

        if (!state.settings.hasActiveKey) {
            flags.update { it.copy(showMissingKeyDialog = true) }
            return
        }

        val selectedChannels = state.selectedChannelContexts
        val nicheSummary = if (selectedChannels.isEmpty()) {
            "Custom Topic"
        } else {
            selectedChannels.map { it.categoryName }.distinct().joinToString(", ")
        }

        viewModelScope.launch {
            flags.update { it.copy(isGenerating = true) }
            try {
                repository.addUserChatMessage(trimmed)
                val batch = repository.generateTitles(
                    settings = state.settings,
                    userRequest = trimmed,
                    selectedChannels = selectedChannels,
                    count = count
                )
                repository.addAssistantResultMessage(
                    batch = batch,
                    language = state.settings.selectedLanguage,
                    style = state.settings.selectedStyle,
                    nicheSummary = nicheSummary
                )
            } catch (e: MissingApiKeyException) {
                flags.update { it.copy(showMissingKeyDialog = true) }
                repository.addAssistantErrorMessage(
                    message = "No API key configured for ${e.provider.displayName}. Open Settings to add your key.",
                    isMissingKey = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Title generation failed", e)
                repository.addAssistantErrorMessage(
                    message = e.localizedMessage ?: "Failed to generate titles. Check your network and API key in Settings.",
                    isMissingKey = false
                )
            } finally {
                flags.update { it.copy(isGenerating = false) }
            }
        }
    }

    fun resetChat() {
        viewModelScope.launch {
            repository.clearChatOnly()
            flags.update {
                it.copy(snackbarMessage = "Chat cleared. Saved channels & title history are safe.")
            }
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistoryItem(id)
        }
    }

    fun clearHistoryLog() {
        viewModelScope.launch {
            repository.clearHistoryLog()
            flags.update { it.copy(snackbarMessage = "Generated history log cleared.") }
        }
    }
}
