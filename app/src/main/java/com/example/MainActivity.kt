package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.TitleSparkViewModel
import com.example.ui.components.ChannelReferencePanel
import com.example.ui.components.ChatWorkspace
import com.example.ui.components.SettingsModal
import com.example.ui.theme.TitleSparkTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TitleSparkViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.settings.isDarkTheme) {
                val style = if (uiState.settings.isDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            TitleSparkTheme(darkTheme = uiState.settings.isDarkTheme) {
                TitleSparkApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun TitleSparkApp(viewModel: TitleSparkViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    val copyToClipboard: (String) -> Unit = { titleText ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("YouTube Title", titleText))
        viewModel.showSnackbar("Title copied to clipboard!")
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                ChannelReferencePanel(
                    categories = uiState.categories,
                    historyLog = uiState.historyLog,
                    selectedCount = uiState.selectedChannelsCount,
                    totalChannelsCount = uiState.totalChannelsCount,
                    onAddCategory = viewModel::addCategory,
                    onDeleteCategory = viewModel::deleteCategory,
                    onAddChannel = viewModel::addChannelLink,
                    onToggleChannel = viewModel::toggleChannelSelected,
                    onSelectAll = viewModel::setAllChannelsSelected,
                    onUpdateChannelNote = viewModel::updateChannelTopicNote,
                    onDeleteChannel = viewModel::deleteChannel,
                    onCopyTitle = copyToClipboard,
                    onDeleteHistoryItem = viewModel::deleteHistoryItem,
                    onClearHistory = viewModel::clearHistoryLog,
                    modifier = Modifier.width(340.dp)
                )
                VerticalDivider(modifier = Modifier.fillMaxHeight())
                ChatWorkspace(
                    uiState = uiState,
                    showDrawerButton = false,
                    snackbarHostState = snackbarHostState,
                    onOpenDrawer = {},
                    onOpenSettings = viewModel::openSettings,
                    onToggleTheme = viewModel::toggleDarkTheme,
                    onResetChat = viewModel::resetChat,
                    onSelectLanguage = viewModel::selectLanguage,
                    onSelectStyle = viewModel::selectStyle,
                    onGenerateNewTitle = viewModel::generateQuickTitle,
                    onGenerateFiveMore = viewModel::generateFiveMoreTitles,
                    onSendMessage = { viewModel.sendMessage(it, count = 1) },
                    onCopyTitle = copyToClipboard,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.width(320.dp)) {
                        ChannelReferencePanel(
                            categories = uiState.categories,
                            historyLog = uiState.historyLog,
                            selectedCount = uiState.selectedChannelsCount,
                            totalChannelsCount = uiState.totalChannelsCount,
                            onAddCategory = viewModel::addCategory,
                            onDeleteCategory = viewModel::deleteCategory,
                            onAddChannel = viewModel::addChannelLink,
                            onToggleChannel = viewModel::toggleChannelSelected,
                            onSelectAll = viewModel::setAllChannelsSelected,
                            onUpdateChannelNote = viewModel::updateChannelTopicNote,
                            onDeleteChannel = viewModel::deleteChannel,
                            onCopyTitle = copyToClipboard,
                            onDeleteHistoryItem = viewModel::deleteHistoryItem,
                            onClearHistory = viewModel::clearHistoryLog
                        )
                    }
                }
            ) {
                ChatWorkspace(
                    uiState = uiState,
                    showDrawerButton = true,
                    snackbarHostState = snackbarHostState,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onOpenSettings = viewModel::openSettings,
                    onToggleTheme = viewModel::toggleDarkTheme,
                    onResetChat = viewModel::resetChat,
                    onSelectLanguage = viewModel::selectLanguage,
                    onSelectStyle = viewModel::selectStyle,
                    onGenerateNewTitle = viewModel::generateQuickTitle,
                    onGenerateFiveMore = viewModel::generateFiveMoreTitles,
                    onSendMessage = { viewModel.sendMessage(it, count = 1) },
                    onCopyTitle = copyToClipboard
                )
            }
        }
    }

    if (uiState.showSettingsModal) {
        SettingsModal(
            settings = uiState.settings,
            onDismiss = viewModel::closeSettings,
            onSave = viewModel::saveProviderSettings
        )
    }

    if (uiState.showMissingKeyDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissMissingKeyDialog,
            title = { Text("API Key Required") },
            text = {
                Text(
                    "Please enter your ${uiState.settings.activeProvider.displayName} API key in Settings to start generating titles. Your key stays stored locally on your device only."
                )
            },
            confirmButton = {
                Button(onClick = viewModel::openSettings) {
                    Text("Go to Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissMissingKeyDialog) {
                    Text("Later")
                }
            }
        )
    }
}
