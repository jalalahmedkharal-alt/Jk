package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryWithChannels
import com.example.data.local.ChannelLinkEntity
import com.example.data.local.GeneratedHistoryEntity
import com.example.model.TextScriptUtils

@Composable
fun ChannelReferencePanel(
    categories: List<CategoryWithChannels>,
    historyLog: List<GeneratedHistoryEntity>,
    selectedCount: Int,
    totalChannelsCount: Int,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onAddChannel: (categoryId: Long, url: String, note: String) -> Unit,
    onToggleChannel: (channelId: Long, selected: Boolean) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onUpdateChannelNote: (channelId: Long, note: String) -> Unit,
    onDeleteChannel: (Long) -> Unit,
    onCopyTitle: (String) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Surface(
        modifier = modifier.fillMaxHeight(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayCircleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Creator Studio",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$selectedCount active",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Channels ($totalChannelsCount)") },
                    icon = {
                        Icon(
                            Icons.Outlined.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("History (${historyLog.size})") },
                    icon = {
                        Icon(
                            Icons.Outlined.History,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }

            if (selectedTab == 0) {
                ChannelsTabContent(
                    categories = categories,
                    selectedCount = selectedCount,
                    totalChannelsCount = totalChannelsCount,
                    onAddCategory = onAddCategory,
                    onDeleteCategory = onDeleteCategory,
                    onAddChannel = onAddChannel,
                    onToggleChannel = onToggleChannel,
                    onSelectAll = onSelectAll,
                    onUpdateChannelNote = onUpdateChannelNote,
                    onDeleteChannel = onDeleteChannel
                )
            } else {
                HistoryTabContent(
                    historyLog = historyLog,
                    onCopyTitle = onCopyTitle,
                    onDeleteHistoryItem = onDeleteHistoryItem,
                    onClearHistory = onClearHistory
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChannelsTabContent(
    categories: List<CategoryWithChannels>,
    selectedCount: Int,
    totalChannelsCount: Int,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onAddChannel: (categoryId: Long, url: String, note: String) -> Unit,
    onToggleChannel: (channelId: Long, selected: Boolean) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onUpdateChannelNote: (channelId: Long, note: String) -> Unit,
    onDeleteChannel: (Long) -> Unit
) {
    var newCategoryName by remember { mutableStateOf("") }
    val expandedState = remember { mutableStateMapOf<Long, Boolean>() }
    var addChannelForCategoryId by remember { mutableStateOf<Long?>(null) }
    var editingNoteChannel by remember { mutableStateOf<ChannelLinkEntity?>(null) }

    val isUrduCategoryInput = TextScriptUtils.containsRtlScript(newCategoryName)

    Column(modifier = Modifier.fillMaxSize()) {
        // Add Category Box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isUrduCategoryInput) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        placeholder = { Text("New niche (e.g. History, Gaming)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_category_input")
                    )
                }
                FilledTonalButton(
                    onClick = {
                        if (newCategoryName.isNotBlank()) {
                            onAddCategory(newCategoryName)
                            newCategoryName = ""
                        }
                    },
                    enabled = newCategoryName.isNotBlank(),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("add_category_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add category")
                }
            }

            if (totalChannelsCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$selectedCount of $totalChannelsCount selected for AI",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row {
                        TextButton(onClick = { onSelectAll(true) }) {
                            Text("All")
                        }
                        TextButton(onClick = { onSelectAll(false) }) {
                            Text("None")
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        if (categories.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Organize Reference Channels",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Create a niche category above (or tap a quick starter) and paste YouTube channel URLs so the AI matches their style.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("History Channel", "Gaming", "Kids Animation", "Tech Reviews").forEach { preset ->
                        SuggestionChip(
                            onClick = { onAddCategory(preset) },
                            label = { Text("+ $preset") }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(categories, key = { it.category.id }) { item ->
                    val isExpanded = expandedState[item.category.id] ?: true
                    CategoryCard(
                        categoryWithChannels = item,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expandedState[item.category.id] = !isExpanded
                        },
                        onDeleteCategory = { onDeleteCategory(item.category.id) },
                        onOpenAddChannel = { addChannelForCategoryId = item.category.id },
                        onToggleChannel = onToggleChannel,
                        onEditNote = { editingNoteChannel = it },
                        onDeleteChannel = onDeleteChannel
                    )
                }
            }
        }
    }

    // Add Channel Dialog
    addChannelForCategoryId?.let { targetCategoryId ->
        AddChannelDialog(
            onDismiss = { addChannelForCategoryId = null },
            onAdd = { url, note ->
                onAddChannel(targetCategoryId, url, note)
                addChannelForCategoryId = null
            }
        )
    }

    // Edit Topic Note Dialog
    editingNoteChannel?.let { channel ->
        EditNoteDialog(
            channelName = channel.displayName,
            initialNote = channel.topicNote,
            onDismiss = { editingNoteChannel = null },
            onSave = { updatedNote ->
                onUpdateChannelNote(channel.id, updatedNote)
                editingNoteChannel = null
            }
        )
    }
}

@Composable
private fun CategoryCard(
    categoryWithChannels: CategoryWithChannels,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onDeleteCategory: () -> Unit,
    onOpenAddChannel: () -> Unit,
    onToggleChannel: (Long, Boolean) -> Unit,
    onEditNote: (ChannelLinkEntity) -> Unit,
    onDeleteChannel: (Long) -> Unit
) {
    val cat = categoryWithChannels.category
    val channels = categoryWithChannels.channels
    val isRtlTitle = TextScriptUtils.containsRtlScript(cat.name)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isRtlTitle) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Text(
                        text = cat.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "${channels.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(onClick = onOpenAddChannel) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add channel to ${cat.name}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDeleteCategory) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete category ${cat.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleExpand) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand"
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (channels.isEmpty()) {
                        TextButton(
                            onClick = onOpenAddChannel,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Paste YouTube Channel URL")
                        }
                    } else {
                        channels.forEach { ch ->
                            ChannelRow(
                                channel = ch,
                                onToggle = { checked -> onToggleChannel(ch.id, checked) },
                                onEditNote = { onEditNote(ch) },
                                onDelete = { onDeleteChannel(ch.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelRow(
    channel: ChannelLinkEntity,
    onToggle: (Boolean) -> Unit,
    onEditNote: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (channel.isSelected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outline
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle(!channel.isSelected) }
                .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = channel.isSelected,
                onCheckedChange = onToggle
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = channel.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = channel.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (channel.topicNote.isNotBlank()) {
                    val isRtlNote = TextScriptUtils.containsRtlScript(channel.topicNote)
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtlNote) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Text(
                            text = "Note: ${channel.topicNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
            IconButton(onClick = onEditNote) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit topic note for ${channel.displayName}",
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete ${channel.displayName}",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AddChannelDialog(
    onDismiss: () -> Unit,
    onAdd: (url: String, note: String) -> Unit
) {
    var url by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Reference Channel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("YouTube Channel URL or @handle") },
                    placeholder = { Text("https://youtube.com/@ChannelName") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("channel_url_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("1-Line Topic Note (Optional)") },
                    placeholder = { Text("e.g. Dark history mysteries & empires") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("channel_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(url, note) },
                enabled = url.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_channel_button")
            ) {
                Text("Add Channel")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun EditNoteDialog(
    channelName: String,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var note by remember { mutableStateOf(initialNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Topic Note for $channelName") },
        text = {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("1-Line Topic Note") },
                placeholder = { Text("Describe the channel's niche or style") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onSave(note) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun HistoryTabContent(
    historyLog: List<GeneratedHistoryEntity>,
    onCopyTitle: (String) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onClearHistory: () -> Unit
) {
    var copiedId by remember { mutableStateOf<Long?>(null) }

    if (historyLog.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "No Generated Titles Yet",
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Every title you generate is logged here automatically so TitleSpark never repeats an idea.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Never repeated in future prompts",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onClearHistory) {
                    Text("Clear Log", color = MaterialTheme.colorScheme.error)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(historyLog, key = { it.id }) { item ->
                    val isRtl = TextScriptUtils.containsRtlScript(item.title)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (item.hook.isNotBlank()) {
                                    Text(
                                        text = item.hook,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.language} • ${item.style}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            copiedId = item.id
                                            onCopyTitle(item.title)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (copiedId == item.id) {
                                                Icons.Outlined.Check
                                            } else {
                                                Icons.Outlined.ContentCopy
                                            },
                                            contentDescription = "Copy title",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteHistoryItem(item.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove from history",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
