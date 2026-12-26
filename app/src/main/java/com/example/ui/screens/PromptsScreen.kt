package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.example.ui.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import com.example.ui.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.ui.icons.outlined.ContentCopy
import com.example.ui.icons.outlined.Visibility
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.example.data.model.GeminiModelSpec
import com.example.data.model.OutputMode
import com.example.data.model.PromptTemplate
import com.example.data.model.TemplateCategory
import com.example.data.model.UiDataState
import com.example.data.repository.DatabaseCatalog
import com.example.data.repository.StarterCatalog
import com.example.data.repository.ThemePackCatalog
import com.example.data.repository.ThemePackSpec
import com.example.ui.components.AvatarActionButton

@Composable
fun PromptsScreen(
    templatesState: UiDataState<List<PromptTemplate>>,
    userPhotoUrl: String?,
    userDisplayName: String?,
    onOpenTemplateInBuild: (PromptTemplate) -> Unit,
    onOpenCustomPromptInBuild: (title: String, prompt: String, systemInstruction: String) -> Unit = { title, prompt, sys ->
        onOpenTemplateInBuild(
            PromptTemplate(
                id = "hub_${title.hashCode()}",
                title = title,
                promptText = prompt,
                systemInstruction = sys,
            )
        )
    },
    onSaveTemplate: (
        id: String?,
        title: String,
        category: TemplateCategory,
        promptText: String,
        systemInstruction: String,
        modelId: String,
        outputMode: OutputMode,
    ) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onCopyFeedback: (String) -> Unit = {},
    initialHubTab: Int = 0,
    remoteThemePacks: List<ThemePackSpec> = emptyList(),
    isCheckingThemeUpdates: Boolean = false,
    isGitHubConnected: Boolean = false,
    linkedRepoName: String? = null,
    themeUpdateStatusMessage: String? = null,
    onCheckThemeUpdates: () -> Unit = {},
    onPublishThemeManifest: () -> Unit = {},
    onOpenDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var hubTab by remember(initialHubTab) { mutableIntStateOf(initialHubTab) } // 0 = Blueprints, 1 = Databases, 2 = Themes
    var selectedCategory by remember { mutableStateOf<TemplateCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var editingTemplate by remember { mutableStateOf<PromptTemplate?>(null) }
    var detailTemplate by remember { mutableStateOf<PromptTemplate?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val customTemplates = (templatesState as? UiDataState.Success)?.data.orEmpty()
    val combinedTemplates = remember(customTemplates) {
        customTemplates + StarterCatalog.builtInTemplates
    }
    val categoryCounts = remember(combinedTemplates) {
        combinedTemplates.groupingBy { it.categoryEnum() }.eachCount()
    }
    val allTemplates = remember(combinedTemplates, selectedCategory, searchQuery) {
        combinedTemplates.filter { t ->
            val catOk = selectedCategory == null || t.categoryEnum() == selectedCategory
            val qOk = searchQuery.isBlank() ||
                t.title.contains(searchQuery, ignoreCase = true) ||
                t.promptText.contains(searchQuery, ignoreCase = true) ||
                t.systemInstruction.contains(searchQuery, ignoreCase = true) ||
                t.categoryEnum().label.contains(searchQuery, ignoreCase = true)
            catOk && qOk
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (onOpenDrawer != null) 6.dp else 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
            ) {
                if (onOpenDrawer != null) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("prompts_drawer_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Menu,
                            contentDescription = "Open navigation menu",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (hubTab) {
                            1 -> "Databases"
                            2 -> "Theme Packs"
                            else -> stringResource(R.string.prompts_title)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = when (hubTab) {
                            1 -> "${DatabaseCatalog.allDatabases.size} options · Free-first & paid scale"
                            2 -> "${ThemePackCatalog.builtInPacks.size + remoteThemePacks.count { r -> ThemePackCatalog.builtInPacks.none { it.id == r.id } }} packs · Live GitHub sync"
                            else -> "${customTemplates.size} saved · ${StarterCatalog.builtInTemplates.size} blueprints · ${TemplateCategory.entries.size} categories"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = {
                        StarterCatalog.builtInTemplates
                            .firstOrNull { it.id == "builtin_app_idea_gen" }
                            ?.let(onOpenTemplateInBuild)
                    },
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ideas")
                }
                AvatarActionButton(
                    photoUrl = userPhotoUrl,
                    displayName = userDisplayName,
                    onClick = onOpenSettings,
                )
            }

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                SegmentedButton(
                    selected = hubTab == 0,
                    onClick = { hubTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    modifier = Modifier.testTag("hub_tab_blueprints"),
                ) {
                    Text("Blueprints", maxLines = 1)
                }
                SegmentedButton(
                    selected = hubTab == 1,
                    onClick = { hubTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    modifier = Modifier.testTag("hub_tab_databases"),
                ) {
                    Text("Databases", maxLines = 1)
                }
                SegmentedButton(
                    selected = hubTab == 2,
                    onClick = { hubTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    modifier = Modifier.testTag("hub_tab_themes"),
                ) {
                    Text("Themes", maxLines = 1)
                }
            }

            if (hubTab == 1) {
                DatabasesHubPanel(
                    onGenerateInBuild = onOpenCustomPromptInBuild,
                    onCopyFeedback = onCopyFeedback,
                    modifier = Modifier.weight(1f),
                )
            } else if (hubTab == 2) {
                ThemePacksHubPanel(
                    remotePacks = remoteThemePacks,
                    isCheckingUpdates = isCheckingThemeUpdates,
                    isGitHubConnected = isGitHubConnected,
                    linkedRepoName = linkedRepoName,
                    updateStatusMessage = themeUpdateStatusMessage,
                    onCheckUpdates = onCheckThemeUpdates,
                    onPublishManifest = onPublishThemeManifest,
                    onGenerateThemeInBuild = onOpenCustomPromptInBuild,
                    onCopyFeedback = onCopyFeedback,
                    modifier = Modifier.weight(1f),
                )
            } else {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search ${combinedTemplates.size} prompts, apps, designs, Firebase…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${combinedTemplates.size})") },
                    )
                }
                items(TemplateCategory.entries) { cat ->
                    val count = categoryCounts[cat] ?: 0
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text("${cat.label} ($count)") },
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(allTemplates, key = { it.id }) { template ->
                    val isBuiltIn = template.id.startsWith("builtin_")
                    TemplateCard(
                        template = template,
                        isBuiltIn = isBuiltIn,
                        onInspect = { detailTemplate = template },
                        onUse = { onOpenTemplateInBuild(template) },
                        onEdit = {
                            editingTemplate = template
                            showEditor = true
                        },
                        onDelete = { onDeleteTemplate(template.id) },
                    )
                }
            }
            }
        }

        if (hubTab == 0) {
            FloatingActionButton(
                onClick = {
                    editingTemplate = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("create_template_fab"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.prompts_new))
            }
        }
    }

    detailTemplate?.let { tpl ->
        TemplateDetailDialog(
            template = tpl,
            onCopy = {
                clipboard.setText(AnnotatedString(tpl.promptText))
            },
            onCustomize = {
                detailTemplate = null
                editingTemplate = tpl
                showEditor = true
            },
            onOpenInBuild = {
                detailTemplate = null
                onOpenTemplateInBuild(tpl)
            },
            onDismiss = { detailTemplate = null },
        )
    }

    if (showEditor) {
        TemplateEditorDialog(
            initial = editingTemplate,
            onSave = { title, cat, prompt, sys, modelId, mode ->
                val editId = editingTemplate?.id?.takeUnless { it.startsWith("builtin_") }
                onSaveTemplate(editId, title, cat, prompt, sys, modelId, mode)
                showEditor = false
                editingTemplate = null
            },
            onDismiss = {
                showEditor = false
                editingTemplate = null
            },
        )
    }
}

@Composable
private fun TemplateCard(
    template: PromptTemplate,
    isBuiltIn: Boolean,
    onInspect: () -> Unit,
    onUse: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isBuiltIn) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                ) {
                    Text(
                        text = if (isBuiltIn) "BLUEPRINT · ${template.categoryEnum().label.uppercase()}"
                        else "SAVED · ${template.categoryEnum().label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isBuiltIn) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (isBuiltIn) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Customize blueprint", modifier = Modifier.size(18.dp))
                    }
                } else {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit template", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete template", modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = template.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = template.promptText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${GeminiModelSpec.byId(template.recommendedModel).shortBadge} · ${template.outputModeEnum().label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TextButton(onClick = onInspect) {
                    Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Details")
                }
                TextButton(onClick = onUse) {
                    Text(stringResource(R.string.prompts_open_in_build))
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun TemplateDetailDialog(
    template: PromptTemplate,
    onCopy: () -> Unit,
    onCustomize: () -> Unit,
    onOpenInBuild: () -> Unit,
    onDismiss: () -> Unit,
) {
    var copied by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = template.categoryEnum().label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(text = template.title, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Model: ${GeminiModelSpec.byId(template.recommendedModel).displayName} · Mode: ${template.outputModeEnum().label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("PROMPT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(template.promptText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                if (template.systemInstruction.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("SYSTEM INSTRUCTION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            Text(template.systemInstruction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            onCopy()
                            copied = true
                        },
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (copied) "Copied!" else "Copy Prompt")
                    }
                    TextButton(onClick = onCustomize) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Customize")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onOpenInBuild) {
                Text("Open in Build Lab")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TemplateEditorDialog(
    initial: PromptTemplate?,
    onSave: (String, TemplateCategory, String, String, String, OutputMode) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(initial?.categoryEnum() ?: TemplateCategory.CODING) }
    var promptText by remember { mutableStateOf(initial?.promptText.orEmpty()) }
    var sysInstruction by remember { mutableStateOf(initial?.systemInstruction.orEmpty()) }
    var modelId by remember { mutableStateOf(initial?.recommendedModel ?: GeminiModelSpec.DEFAULT.modelId) }
    var outputMode by remember { mutableStateOf(initial?.outputModeEnum() ?: OutputMode.TEXT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Prompt Template" else "Edit Template") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TemplateCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text("Prompt text") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = sysInstruction,
                    onValueChange = { sysInstruction = it },
                    label = { Text("System instruction (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GeminiModelSpec.AVAILABLE_MODELS.forEach { spec ->
                        FilterChip(
                            selected = modelId == spec.modelId,
                            onClick = { modelId = spec.modelId },
                            label = { Text(spec.shortBadge) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, category, promptText, sysInstruction, modelId, outputMode) },
                enabled = title.isNotBlank() && promptText.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
