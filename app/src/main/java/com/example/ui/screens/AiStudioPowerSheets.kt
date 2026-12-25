package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ExportCodeLanguage
import com.example.core.StudioCodeExporter
import com.example.data.model.GeminiModelSpec
import com.example.ui.state.BuildUiState
import com.example.ui.state.CompareSlotState
import com.example.ui.state.CompareUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GetCodeSheet(
    state: BuildUiState,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedLang by remember { mutableStateOf(ExportCodeLanguage.KOTLIN) }
    val snippet = remember(state, selectedLang) {
        StudioCodeExporter.generateSnippet(state, selectedLang)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Get Code",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (selectedLang == ExportCodeLanguage.KOTLIN) {
                    "Ready for Android with Firebase AI Logic — zero API keys required."
                } else {
                    "Uses YOUR_API_KEY placeholder so secrets stay out of source code."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ExportCodeLanguage.entries.forEachIndexed { idx, lang ->
                    SegmentedButton(
                        selected = selectedLang == lang,
                        onClick = { selectedLang = lang },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = idx,
                            count = ExportCodeLanguage.entries.size,
                        ),
                        modifier = Modifier.testTag("export_lang_${lang.name}"),
                    ) {
                        Text(lang.label, maxLines = 1)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(min = 180.dp, max = 320.dp),
            ) {
                Text(
                    text = snippet,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(14.dp),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = { onShare(snippet) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("get_code_share_button"),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
                Button(
                    onClick = { onCopy(snippet) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("get_code_copy_button"),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Code")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompareModelsSheet(
    compareState: CompareUiState,
    availableModels: List<GeminiModelSpec>,
    initialPrompt: String,
    onSelectLeftModel: (GeminiModelSpec) -> Unit,
    onSelectRightModel: (GeminiModelSpec) -> Unit,
    onRunCompare: (String) -> Unit,
    onAdoptWinner: (prompt: String, answer: String, modelId: String, latencyMs: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val textModels = remember(availableModels) { availableModels.filterNot { it.isImageModel } }
    var promptDraft by remember(initialPrompt) {
        mutableStateOf(compareState.prompt.ifBlank { initialPrompt })
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Compare Models",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = "Run the same prompt on two Gemini models at once and keep the stronger answer.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = promptDraft,
                onValueChange = { promptDraft = it },
                label = { Text("Prompt to compare") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("compare_prompt_input"),
            )

            Text("Model A", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                textModels.take(6).forEach { m ->
                    FilterChip(
                        selected = compareState.left.model.modelId == m.modelId,
                        onClick = { onSelectLeftModel(m) },
                        label = { Text(m.shortBadge, maxLines = 1) },
                    )
                }
            }

            Text("Model B", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                textModels.take(6).forEach { m ->
                    FilterChip(
                        selected = compareState.right.model.modelId == m.modelId,
                        onClick = { onSelectRightModel(m) },
                        label = { Text(m.shortBadge, maxLines = 1) },
                    )
                }
            }

            Button(
                onClick = { onRunCompare(promptDraft.trim()) },
                enabled = promptDraft.isNotBlank() && !compareState.isRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("run_compare_button"),
            ) {
                if (compareState.isRunning) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Running both models…")
                } else {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Run Side-by-Side")
                }
            }

            val hasOutput = compareState.left.text.isNotBlank() || compareState.right.text.isNotBlank() ||
                compareState.left.isLoading || compareState.right.isLoading ||
                compareState.left.error != null || compareState.right.error != null
            if (hasOutput) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val sideBySide = maxWidth >= 560.dp
                    if (sideBySide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            CompareResultCard(
                                slot = compareState.left,
                                tag = "A",
                                onUse = {
                                    onAdoptWinner(promptDraft.trim(), compareState.left.text, compareState.left.model.modelId, compareState.left.latencyMs)
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                            )
                            CompareResultCard(
                                slot = compareState.right,
                                tag = "B",
                                onUse = {
                                    onAdoptWinner(promptDraft.trim(), compareState.right.text, compareState.right.model.modelId, compareState.right.latencyMs)
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CompareResultCard(
                                slot = compareState.left,
                                tag = "A",
                                onUse = {
                                    onAdoptWinner(promptDraft.trim(), compareState.left.text, compareState.left.model.modelId, compareState.left.latencyMs)
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            CompareResultCard(
                                slot = compareState.right,
                                tag = "B",
                                onUse = {
                                    onAdoptWinner(promptDraft.trim(), compareState.right.text, compareState.right.model.modelId, compareState.right.latencyMs)
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareResultCard(
    slot: CompareSlotState,
    tag: String,
    onUse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "$tag · ${slot.model.shortBadge}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (slot.latencyMs > 0L) {
                    Text(
                        text = String.format("%.1fs", slot.latencyMs / 1000f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            when {
                slot.isLoading && slot.text.isBlank() -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Text("Generating…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                slot.error != null -> {
                    Text(slot.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                else -> {
                    Text(
                        text = slot.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 14,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!slot.isLoading && slot.text.isNotBlank()) {
                        OutlinedButton(
                            onClick = onUse,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("adopt_compare_winner_$tag"),
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Keep This Answer")
                        }
                    }
                }
            }
        }
    }
}
