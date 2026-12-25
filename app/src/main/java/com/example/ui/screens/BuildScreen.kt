package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.ProjectIsolationConfig
import com.example.core.StudioCodeExporter
import com.example.core.ensureAppCheckDebugTokenGenerated
import com.example.core.getFirebaseProjectId
import com.example.core.getStoredAppCheckDebugToken
import com.example.data.model.ExtractedCodeBlock
import com.example.data.model.GeminiModelSpec
import com.example.data.model.OutputMode
import com.example.data.model.ProjectStack
import com.example.data.model.PromptSession
import com.example.data.model.StudioProject
import com.example.ui.theme.EmeraldSync
import com.example.data.repository.StarterCatalog
import com.example.ui.components.AvatarActionButton
import com.example.ui.components.RichMarkdownMessage
import com.example.ui.components.StudioModelPill
import com.example.ui.state.BuildUiState
import com.example.ui.state.ChatBubbleItem
import com.example.ui.theme.AmberThink
import com.example.ui.viewmodel.StudioViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuildScreen(
    state: BuildUiState,
    projects: List<StudioProject>,
    sessions: List<PromptSession>,
    isolationConfigs: Map<String, ProjectIsolationConfig> = emptyMap(),
    userPhotoUrl: String?,
    userDisplayName: String?,
    viewModel: StudioViewModel,
    onOpenSettings: () -> Unit,
    onOpenStudioHub: (subTab: Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var showModelSheet by remember { mutableStateOf(false) }
    var showRunSettingsSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showGetCodeSheet by remember { mutableStateOf(false) }
    var showCompareSheet by remember { mutableStateOf(false) }
    var editingBubble by remember { mutableStateOf<ChatBubbleItem?>(null) }
    var pendingCodeBlock by remember { mutableStateOf<ExtractedCodeBlock?>(null) }
    var pendingSaveAllBlocks by remember { mutableStateOf<List<ExtractedCodeBlock>?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadCachedWebCatalog(context)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachImageUri(context, uri)
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.attachFileUri(context, uri)
        }
    }

    val voiceInputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                val combined = if (state.promptDraft.isBlank()) spoken else "${state.promptDraft.trim()} $spoken"
                viewModel.updatePromptDraft(combined)
            }
        }
    }

    fun sharePlainText(subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }

    val estimatedTokens = remember(state.systemInstruction, state.messages, state.promptDraft, state.attachedFiles) {
        StudioCodeExporter.estimateSessionTokens(state)
    }

    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.text?.length) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Compact Mobile AI Studio Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    StudioModelPill(
                        model = state.selectedModel,
                        thinkingOption = state.thinkingOption,
                        onClick = { showModelSheet = true },
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = { showCompareSheet = true },
                        modifier = Modifier.testTag("compare_models_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CompareArrows,
                            contentDescription = "Compare two models",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { showGetCodeSheet = true },
                        modifier = Modifier.testTag("get_code_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = "Get code snippet",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { showRunSettingsSheet = true },
                        modifier = Modifier.testTag("run_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.build_run_settings),
                            tint = if (
                                state.outputMode == OutputMode.JSON ||
                                state.systemInstruction.isNotBlank() ||
                                state.enableGoogleSearch ||
                                state.enableUrlContext ||
                                state.enableCodeExecution
                            ) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    IconButton(
                        onClick = { showHistorySheet = true },
                        modifier = Modifier.testTag("sessions_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = "Saved sessions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AvatarActionButton(
                        photoUrl = userPhotoUrl,
                        displayName = userDisplayName,
                        onClick = onOpenSettings,
                    )
                }

                // Active session / mode strip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, bottom = 2.dp),
                ) {
                    if (state.outputMode == OutputMode.JSON) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DataObject,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "JSON · ${state.schemaFields.size} fields",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                    val linkedApp = projects.firstOrNull { it.id == state.activeProjectId }
                    if (linkedApp != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = EmeraldSync.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "Linked: ${linkedApp.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSync,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = state.sessionTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.messages.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val md = StudioCodeExporter.formatSessionAsMarkdown(
                                    title = state.sessionTitle,
                                    modelBadge = state.selectedModel.shortBadge,
                                    messages = state.messages,
                                )
                                sharePlainText(state.sessionTitle, md)
                            },
                            modifier = Modifier.testTag("export_session_md_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Export session as Markdown",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        TextButton(
                            onClick = { viewModel.saveCurrentSession() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.testTag("save_session_button"),
                        ) {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save", style = MaterialTheme.typography.labelLarge)
                        }
                        IconButton(
                            onClick = { viewModel.startNewSession() },
                            modifier = Modifier.testTag("new_session_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddComment,
                                contentDescription = stringResource(R.string.build_new_session),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }

        // Self-Check Approval Gate Banner (only shown when new web AI Studio models await user approval)
        if (state.catalogSync.pendingApprovalModels.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pending_approval_banner"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "${state.catalogSync.pendingApprovalModels.size} new web model(s) awaiting approval",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { showModelSheet = true }) {
                        Text("Review")
                    }
                    TextButton(onClick = { viewModel.approvePendingCatalogUpdates(context) }) {
                        Text("Approve")
                    }
                }
            }
        }

        // Transient failover notice
        if (state.fallbackBanner != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(AmberThink),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = state.fallbackBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // Conversation Feed or Empty Launchpad
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (state.messages.isEmpty()) {
                Column(
                    verticalArrangement = Arrangement.Top,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 580.dp)
                        .align(Alignment.Center)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.build_empty_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.build_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    // Integrated Builder Hub Shortcuts
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = { onOpenStudioHub(1) },
                            leadingIcon = { Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Free Databases") },
                            modifier = Modifier.testTag("build_open_databases_chip"),
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onOpenStudioHub(2) },
                            leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Theme Packs") },
                            modifier = Modifier.testTag("build_open_themes_chip"),
                        )
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.enhancePromptDraft() },
                            leadingIcon = {
                                if (state.isEnhancingPrompt) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                } else {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            },
                            label = { Text(if (state.isEnhancingPrompt) "Thinking…" else "Auto-Suggest App") },
                            modifier = Modifier.testTag("build_auto_suggest_chip"),
                        )
                    }
                    if (projects.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        val linkedProject = projects.firstOrNull { it.id == state.activeProjectId }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (linkedProject != null) EmeraldSync.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("linked_app_coach_card"),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (linkedProject != null) EmeraldSync else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (linkedProject != null) "AI Coach for ${linkedProject.name}" else "Link an App for Tailored Suggestions",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val isoBadge = linkedProject?.let { isolationConfigs[it.id]?.summaryBadge() }
                                        Text(
                                            text = if (linkedProject != null) {
                                                "${isoBadge ?: "ISOLATED DB"} · Learns from your build history"
                                            } else {
                                                "Tap a project below to get personalized next steps"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (linkedProject != null) {
                                        IconButton(
                                            onClick = { viewModel.refreshCoachSuggestions(linkedProject) },
                                            enabled = !state.isLoadingCoach,
                                            modifier = Modifier.testTag("refresh_coach_suggestions_button"),
                                        ) {
                                            if (state.isLoadingCoach) {
                                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                            } else {
                                                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Coach Suggestions", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    projects.take(6).forEach { proj ->
                                        FilterChip(
                                            selected = state.activeProjectId == proj.id,
                                            onClick = { viewModel.linkProjectToBuild(proj) },
                                            label = { Text(proj.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        )
                                    }
                                }

                                if (linkedProject != null) {
                                    when {
                                        state.isLoadingCoach -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(vertical = 4.dp),
                                            ) {
                                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                                Text(
                                                    text = "Analyzing ${linkedProject.name} & your recent goals…",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        state.coachError != null -> {
                                            Text(
                                                text = state.coachError,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                        state.coachSuggestions.isNotEmpty() -> {
                                            state.coachSuggestions.forEach { sug ->
                                                Surface(
                                                    onClick = { viewModel.applyCoachSuggestion(sug) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp)) {
                                                        Text(
                                                            text = sug.title,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = MaterialTheme.colorScheme.primary,
                                                        )
                                                        if (sug.reason.isNotBlank()) {
                                                            Text(
                                                                text = sug.reason,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    Spacer(Modifier.height(14.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StarterCatalog.quickPrompts.forEach { (title, prompt) ->
                            Surface(
                                onClick = { viewModel.sendPrompt(prompt) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(0.48f),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.messages, key = { it.id }) { bubble ->
                        ChatBubbleCard(
                            bubble = bubble,
                            onCopyAll = {
                                clipboard.setText(AnnotatedString(bubble.text))
                                viewModel.showMessage("Copied to clipboard")
                            },
                            onCopyCode = { code ->
                                clipboard.setText(AnnotatedString(code))
                                viewModel.showMessage("Code copied")
                            },
                            onSaveCode = { block -> pendingCodeBlock = block },
                            onSaveAllCode = { blocks -> pendingSaveAllBlocks = blocks },
                            onRetry = { viewModel.retryLastPrompt() },
                            onEditUserBubble = { editingBubble = bubble },
                            onDeleteBubble = { viewModel.deleteTurn(bubble.id) },
                            onOpenSettings = onOpenSettings,
                        )
                    }
                }
            }
        }

        // Docked Multimodal Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                if (state.attachedImages.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        items(state.attachedImages, key = { it.id }) { img ->
                            Box {
                                Image(
                                    bitmap = img.bitmap.asImageBitmap(),
                                    contentDescription = "Attached image preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Surface(
                                    onClick = { viewModel.removeAttachedImage(img.id) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(22.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove image",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(4.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.attachedFiles.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        items(state.attachedFiles, key = { it.id }) { file ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                ) {
                                    Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${file.displayName} · ${formatSizeShort(file.sizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 180.dp),
                                    )
                                    IconButton(onClick = { viewModel.removeAttachedFile(file.id) }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Remove file", modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Smart Suggestions & Auto-Prompt Strip
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                ) {
                    item {
                        FilterChip(
                            selected = state.isEnhancingPrompt,
                            onClick = { viewModel.enhancePromptDraft() },
                            enabled = !state.isGenerating && !state.isEnhancingPrompt,
                            leadingIcon = {
                                if (state.isEnhancingPrompt) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                } else {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                }
                            },
                            label = {
                                Text(
                                    text = when {
                                        state.isEnhancingPrompt -> "Enhancing…"
                                        state.promptDraft.isBlank() -> "Auto-Prompt"
                                        else -> "Enhance"
                                    },
                                )
                            },
                            modifier = Modifier.testTag("smart_auto_prompt_chip"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = state.enableGoogleSearch,
                            onClick = { viewModel.toggleGoogleSearch() },
                            enabled = state.outputMode == OutputMode.TEXT && !state.selectedModel.isImageModel,
                            leadingIcon = { Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Search") },
                            modifier = Modifier.testTag("composer_search_chip"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = state.enableUrlContext,
                            onClick = { viewModel.toggleUrlContext() },
                            enabled = state.outputMode == OutputMode.TEXT && !state.selectedModel.isImageModel,
                            leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("URL") },
                            modifier = Modifier.testTag("composer_url_chip"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = state.enableCodeExecution,
                            onClick = { viewModel.toggleCodeExecution() },
                            enabled = state.outputMode == OutputMode.TEXT && !state.selectedModel.isImageModel,
                            leadingIcon = { Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Code") },
                            modifier = Modifier.testTag("composer_code_chip"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { onOpenStudioHub(1) },
                            leadingIcon = { Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Free DBs") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { onOpenStudioHub(2) },
                            leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Themes") },
                        )
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .testTag("live_token_badge"),
                        ) {
                            Text(
                                text = if (state.lastTotalTokens != null && state.lastTotalTokens > 0) {
                                    "~$estimatedTokens est · ${state.lastTotalTokens} tok"
                                } else {
                                    "~$estimatedTokens tok"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !state.isGenerating,
                        modifier = Modifier.testTag("attach_image_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = stringResource(R.string.build_attach_image),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            filePickerLauncher.launch(arrayOf("*/*"))
                        },
                        enabled = !state.isGenerating,
                        modifier = Modifier.testTag("attach_file_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AttachFile,
                            contentDescription = "Attach file (up to 25 MB)",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    OutlinedTextField(
                        value = state.promptDraft,
                        onValueChange = viewModel::updatePromptDraft,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.build_prompt_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        maxLines = 5,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("prompt_input_field"),
                    )

                    Spacer(Modifier.width(4.dp))

                    if (state.promptDraft.isBlank() && !state.isGenerating) {
                        IconButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your prompt for Studio Mobile")
                                }
                                try {
                                    voiceInputLauncher.launch(intent)
                                } catch (_: ActivityNotFoundException) {
                                    viewModel.showMessage("Voice dictation is not available on this device.")
                                }
                            },
                            modifier = Modifier.testTag("voice_input_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = "Voice to prompt",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else if (state.promptDraft.isNotBlank() && !state.isGenerating) {
                        IconButton(
                            onClick = { viewModel.enhancePromptDraft() },
                            enabled = !state.isEnhancingPrompt,
                            modifier = Modifier.testTag("enhance_draft_icon_button"),
                        ) {
                            if (state.isEnhancingPrompt) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = "Auto-enhance prompt with AI",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(2.dp))

                    if (state.isGenerating) {
                        IconButton(
                            onClick = { viewModel.stopGeneration() },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                            modifier = Modifier.testTag("stop_generation_button"),
                        ) {
                            Icon(Icons.Outlined.Stop, contentDescription = stringResource(R.string.build_stop))
                        }
                    } else {
                        val canSend = state.promptDraft.isNotBlank() ||
                            state.attachedImages.isNotEmpty() ||
                            state.attachedFiles.isNotEmpty()
                        IconButton(
                            onClick = { viewModel.sendPrompt() },
                            enabled = canSend,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag("send_prompt_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = stringResource(R.string.build_send))
                        }
                    }
                }
            }
        }
    }

    if (showModelSheet) {
        ModelSelectorSheet(
            selectedModel = state.selectedModel,
            thinkingOption = state.thinkingOption,
            catalogSync = state.catalogSync,
            hasBlazePlan = state.hasBlazePlan,
            onToggleBlazePlan = viewModel::setHasBlazePlan,
            onSelectModel = viewModel::selectModel,
            onSelectThinking = viewModel::selectThinkingOption,
            onRunSelfCheck = { viewModel.runWebAiStudioSelfCheck(context) },
            onApprovePending = { viewModel.approvePendingCatalogUpdates(context) },
            onDismissPending = { viewModel.dismissPendingCatalogUpdates(context) },
            onDismiss = { showModelSheet = false },
        )
    }

    if (showRunSettingsSheet) {
        RunSettingsSheet(
            state = state,
            onApplyPreset = viewModel::applyRunPreset,
            onToggleGoogleSearch = viewModel::toggleGoogleSearch,
            onToggleUrlContext = viewModel::toggleUrlContext,
            onToggleCodeExecution = viewModel::toggleCodeExecution,
            onSelectImageAspect = viewModel::setImageAspectRatio,
            onSelectImageSize = viewModel::setImageSize,
            onSystemInstructionChange = viewModel::updateSystemInstruction,
            onTemperatureChange = viewModel::updateTemperature,
            onTopPChange = viewModel::updateTopP,
            onMaxTokensChange = viewModel::updateMaxOutputTokens,
            onOutputModeChange = viewModel::updateOutputMode,
            onAddSchemaField = viewModel::addSchemaField,
            onRemoveSchemaField = viewModel::removeSchemaField,
            onDismiss = { showRunSettingsSheet = false },
        )
    }

    if (showGetCodeSheet) {
        GetCodeSheet(
            state = state,
            onCopy = { code ->
                clipboard.setText(AnnotatedString(code))
                viewModel.showMessage("Code snippet copied")
            },
            onShare = { code -> sharePlainText("Gemini Code Snippet", code) },
            onDismiss = { showGetCodeSheet = false },
        )
    }

    if (showCompareSheet) {
        CompareModelsSheet(
            compareState = state.compareState,
            availableModels = viewModel.allAvailableModels(),
            initialPrompt = state.promptDraft.ifBlank { state.messages.lastOrNull { it.role == "user" }?.text.orEmpty() },
            onSelectLeftModel = viewModel::setCompareLeftModel,
            onSelectRightModel = viewModel::setCompareRightModel,
            onRunCompare = viewModel::runModelCompare,
            onAdoptWinner = viewModel::adoptCompareWinner,
            onDismiss = { showCompareSheet = false },
        )
    }

    editingBubble?.let { target ->
        var editText by remember(target.id) { mutableStateOf(target.text) }
        AlertDialog(
            onDismissRequest = { editingBubble = null },
            title = { Text("Edit & Re-run Prompt") },
            text = {
                OutlinedTextField(
                    value = editText,
                    onValueChange = { editText = it },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.editAndRerunUserTurn(target.id, editText)
                        editingBubble = null
                    },
                    enabled = editText.isNotBlank() && !state.isGenerating,
                ) {
                    Text("Re-run")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingBubble = null }) { Text("Cancel") }
            },
        )
    }

    if (showHistorySheet) {
        SessionsHistorySheet(
            sessions = sessions,
            onSelectSession = viewModel::openSession,
            onDeleteSession = viewModel::deleteSession,
            onDismiss = { showHistorySheet = false },
        )
    }

    pendingCodeBlock?.let { block ->
        SaveCodeToProjectDialog(
            block = block,
            projects = projects,
            onSave = { projId, path, lang, content ->
                viewModel.saveFile(projectId = projId, path = path, language = lang, content = content)
            },
            onCreateProjectAndSave = { projName, path, lang, content ->
                viewModel.createProject(projName, "Created from Build Lab", ProjectStack.PROMPT_LAB) { newId ->
                    viewModel.saveFile(projectId = newId, path = path, language = lang, content = content)
                }
            },
            onDismiss = { pendingCodeBlock = null },
        )
    }
    pendingSaveAllBlocks?.let { blocks ->
        SaveAllBlocksDialog(
            blocks = blocks,
            projects = projects,
            onSaveToExisting = { projId ->
                viewModel.saveAllCodeBlocks(projId, blocks)
                pendingSaveAllBlocks = null
            },
            onCreateAndSave = { projName ->
                viewModel.createProject(projName, "Generated in Studio Mobile", ProjectStack.ANDROID) { newId ->
                    viewModel.saveAllCodeBlocks(newId, blocks)
                }
                pendingSaveAllBlocks = null
            },
            onDismiss = { pendingSaveAllBlocks = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatBubbleCard(
    bubble: ChatBubbleItem,
    onCopyAll: () -> Unit,
    onCopyCode: (String) -> Unit,
    onSaveCode: (ExtractedCodeBlock) -> Unit,
    onSaveAllCode: (List<ExtractedCodeBlock>) -> Unit,
    onRetry: () -> Unit,
    onEditUserBubble: () -> Unit = {},
    onDeleteBubble: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val isUser = bubble.role == "user"
    Column(
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (!isUser) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = if (bubble.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = GeminiModelSpec.byId(bubble.modelId.orEmpty()).shortBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (bubble.latencyMs > 0L) {
                    Text(
                        text = String.format("%.1fs", bubble.latencyMs / 1000f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = if (isUser) 18.dp else 6.dp,
                topEnd = if (isUser) 6.dp else 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp,
            ),
            color = when {
                bubble.isError -> MaterialTheme.colorScheme.errorContainer
                isUser -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            },
            border = if (!isUser) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            modifier = Modifier.widthIn(max = if (isUser) 320.dp else 680.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (bubble.imageThumbnails.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        items(bubble.imageThumbnails.size) { idx ->
                            Image(
                                bitmap = bubble.imageThumbnails[idx].asImageBitmap(),
                                contentDescription = "Prompt image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        }
                    }
                }

                when {
                    bubble.isStreaming && bubble.text.isBlank() -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Thinking…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    isUser -> {
                        Text(
                            text = bubble.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        ) {
                            IconButton(onClick = onEditUserBubble) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit and re-run prompt",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(onClick = onDeleteBubble) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Delete message",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    bubble.isError -> {
                        val isAppCheckError = remember(bubble.text) {
                            val lower = bubble.text.lowercase()
                            "app check" in lower || "attestation" in lower
                        }
                        Text(
                            text = bubble.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        if (isAppCheckError && BuildConfig.DEBUG) {
                            val ctx = LocalContext.current
                            val clip = LocalClipboardManager.current
                            val uriHandler = LocalUriHandler.current
                            val projectId = remember(ctx) { getFirebaseProjectId(ctx) }
                            var debugToken by remember(ctx) { mutableStateOf(getStoredAppCheckDebugToken(ctx)) }
                            var tokenCopied by remember { mutableStateOf(false) }

                            LaunchedEffect(ctx) {
                                if (debugToken.isNullOrBlank()) {
                                    ensureAppCheckDebugTokenGenerated(ctx) { generated ->
                                        if (!generated.isNullOrBlank()) debugToken = generated
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    Text(
                                        text = "THIS DEVICE'S DEBUG TOKEN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = debugToken ?: "Generating token…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (BuildConfig.CI_APPCHECK_DEBUG_TOKEN.isBlank()) {
                                        Text(
                                            text = "No CI debug token bundled in this APK — register the UUID above once (or save it as GitHub secret FIREBASE_APPCHECK_DEBUG_TOKEN).",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Button(
                                            onClick = {
                                                debugToken?.let { tok ->
                                                    clip.setText(AnnotatedString(tok))
                                                    tokenCopied = true
                                                }
                                            },
                                            enabled = !debugToken.isNullOrBlank(),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("error_copy_appcheck_token_button"),
                                        ) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (tokenCopied) "Copied!" else "Copy Token", maxLines = 1)
                                        }
                                        if (!projectId.isNullOrBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    uriHandler.openUri("https://console.firebase.google.com/project/$projectId/appcheck/apps")
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("error_open_firebase_appcheck_button"),
                                            ) {
                                                Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Console", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = onRetry) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.build_retry))
                            }
                            if (isAppCheckError) {
                                TextButton(onClick = onOpenSettings) {
                                    Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Settings")
                                }
                            }
                        }
                    }
                    else -> {
                        bubble.generatedBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Generated image",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        }
                        RichMarkdownMessage(
                            text = bubble.text,
                            onCopyCode = onCopyCode,
                            onSaveCode = onSaveCode,
                        )
                        if (bubble.groundingSources.isNotEmpty()) {
                            val uriHandler = LocalUriHandler.current
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Sources (Google Search)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                bubble.groundingSources.take(6).forEach { src ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { runCatching { uriHandler.openUri(src.uri) } },
                                        leadingIcon = { Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                        label = {
                                            Text(
                                                text = src.title.ifBlank { src.domain }.take(28),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                        if (!bubble.isStreaming) {
                            val codeBlocks = remember(bubble.text) { StarterCatalog.extractCodeBlocks(bubble.text) }
                            Row(
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                            ) {
                                if (codeBlocks.size >= 2) {
                                    TextButton(onClick = { onSaveAllCode(codeBlocks) }) {
                                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Save All (${codeBlocks.size} files)")
                                    }
                                    Spacer(Modifier.weight(1f))
                                }
                                IconButton(onClick = onCopyAll) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = stringResource(R.string.build_copy),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SaveAllBlocksDialog(
    blocks: List<ExtractedCodeBlock>,
    projects: List<StudioProject>,
    onSaveToExisting: (String) -> Unit,
    onCreateAndSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedProjId by remember(projects) { mutableStateOf(projects.firstOrNull()?.id) }
    var newProjectName by remember { mutableStateOf("") }
    var createNew by remember(projects) { mutableStateOf(projects.isEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save ${blocks.size} Generated Files") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = blocks.joinToString(", ") { it.suggestedPath },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (projects.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !createNew,
                            onClick = { createNew = false },
                            label = { Text("Existing Project") },
                        )
                        FilterChip(
                            selected = createNew,
                            onClick = { createNew = true },
                            label = { Text("New Project") },
                        )
                    }
                }
                if (createNew) {
                    OutlinedTextField(
                        value = newProjectName,
                        onValueChange = { newProjectName = it },
                        label = { Text("New project name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        projects.forEach { p ->
                            FilterChip(
                                selected = selectedProjId == p.id,
                                onClick = { selectedProjId = p.id },
                                label = { Text(p.name, maxLines = 1) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (createNew) {
                        onCreateAndSave(newProjectName.trim().ifBlank { "AI App" })
                    } else {
                        selectedProjId?.let(onSaveToExisting)
                    }
                },
                enabled = if (createNew) newProjectName.isNotBlank() else selectedProjId != null,
            ) {
                Text("Save All")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun formatSizeShort(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}
