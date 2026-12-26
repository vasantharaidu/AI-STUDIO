package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OutputMode
import com.example.ui.icons.outlined.AttachFile
import com.example.ui.icons.outlined.AutoAwesome
import com.example.ui.icons.outlined.Code
import com.example.ui.icons.outlined.Image
import com.example.ui.icons.outlined.Link
import com.example.ui.icons.outlined.Mic
import com.example.ui.icons.outlined.Public
import com.example.ui.icons.outlined.Savings
import com.example.ui.icons.outlined.Widgets
import com.example.ui.state.BuildUiState
import com.example.ui.state.StudioComposerMode

/**
 * Clean ChatGPT / Claude-style "+" sheet holding attachments, mode switch, and AI tools
 * so the main conversation composer stays minimal and uncluttered.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ComposerQuickSheet(
    state: BuildUiState,
    connectedRepoName: String?,
    connectedRepoBranch: String,
    onPickImage: () -> Unit,
    onPickFile: () -> Unit,
    onVoiceInput: () -> Unit,
    onSelectMode: (StudioComposerMode) -> Unit,
    onToggleSearch: () -> Unit,
    onToggleUrl: () -> Unit,
    onToggleCodeExec: () -> Unit,
    onToggleTokenSaver: () -> Unit,
    onToggleRepoMode: () -> Unit,
    onEnhancePrompt: () -> Unit,
    onOpenAllTools: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            // Attachment Trio (Photo / File / Voice)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                QuickAttachTile(
                    icon = Icons.Outlined.Image,
                    label = "Photo",
                    onClick = { onDismiss(); onPickImage() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("plus_attach_photo_tile"),
                )
                QuickAttachTile(
                    icon = Icons.Outlined.AttachFile,
                    label = "File",
                    onClick = { onDismiss(); onPickFile() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("plus_attach_file_tile"),
                )
                QuickAttachTile(
                    icon = Icons.Outlined.Mic,
                    label = "Voice",
                    onClick = { onDismiss(); onVoiceInput() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("plus_voice_tile"),
                )
            }

            // Mode Selector: Auto | Build | Chat
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Assistant Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val modes = StudioComposerMode.entries
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = state.composerMode == mode,
                            onClick = { onSelectMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                            modifier = Modifier.testTag("plus_mode_${mode.name.lowercase()}"),
                        ) {
                            Text(mode.label, maxLines = 1)
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Live Capabilities
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.enableGoogleSearch,
                    onClick = onToggleSearch,
                    enabled = state.outputMode == OutputMode.TEXT && !state.selectedModel.isImageModel,
                    leadingIcon = { Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Web Search") },
                    modifier = Modifier.testTag("plus_search_chip"),
                )
                FilterChip(
                    selected = state.enableUrlContext,
                    onClick = onToggleUrl,
                    enabled = state.outputMode == OutputMode.TEXT && !state.selectedModel.isImageModel,
                    leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Read URLs") },
                    modifier = Modifier.testTag("plus_url_chip"),
                )
                FilterChip(
                    selected = state.enableCodeExecution,
                    onClick = onToggleCodeExec,
                    enabled = state.outputMode == OutputMode.TEXT && !state.selectedModel.isImageModel,
                    leadingIcon = { Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Run Code") },
                    modifier = Modifier.testTag("plus_code_chip"),
                )
                FilterChip(
                    selected = state.tokenSaverEnabled,
                    onClick = onToggleTokenSaver,
                    leadingIcon = { Icon(Icons.Outlined.Savings, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Token Saver") },
                    modifier = Modifier.testTag("plus_token_saver_chip"),
                )
                if (!connectedRepoName.isNullOrBlank()) {
                    FilterChip(
                        selected = state.repoModeEnabled,
                        onClick = onToggleRepoMode,
                        leadingIcon = { Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("${connectedRepoName.substringAfterLast('/')} · $connectedRepoBranch", maxLines = 1) },
                        modifier = Modifier.testTag("plus_repo_chip"),
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = { onDismiss(); onEnhancePrompt() },
                    leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (state.promptDraft.isBlank()) "Auto-Prompt" else "Enhance Draft") },
                    modifier = Modifier.testTag("plus_enhance_chip"),
                )
                FilterChip(
                    selected = false,
                    onClick = { onDismiss(); onOpenAllTools() },
                    leadingIcon = { Icon(Icons.Outlined.Widgets, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("More Tools & Game") },
                    modifier = Modifier.testTag("plus_more_tools_chip"),
                )
            }
        }
    }
}

@Composable
private fun QuickAttachTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.height(68.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(8.dp),
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
