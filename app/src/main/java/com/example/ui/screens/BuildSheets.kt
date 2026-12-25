package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.WebCatalogSyncState
import com.example.data.model.ExtractedCodeBlock
import com.example.data.model.GeminiModelSpec
import com.example.data.model.ImageAspectOption
import com.example.data.model.ImageSizeOption
import com.example.data.model.OutputMode
import com.example.data.model.ProjectStack
import com.example.data.model.PromptSession
import com.example.data.model.RunPresetSpec
import com.example.data.model.SchemaFieldType
import com.example.data.model.StudioProject
import com.example.data.model.ThinkingOption
import com.example.data.repository.StarterCatalog
import com.example.ui.state.BuildUiState
import com.example.ui.theme.EmeraldSync
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ModelSelectorSheet(
    selectedModel: GeminiModelSpec,
    thinkingOption: ThinkingOption,
    catalogSync: WebCatalogSyncState,
    hasBlazePlan: Boolean,
    onToggleBlazePlan: (Boolean) -> Unit,
    onSelectModel: (GeminiModelSpec) -> Unit,
    onSelectThinking: (ThinkingOption) -> Unit,
    onRunSelfCheck: () -> Unit,
    onApprovePending: () -> Unit,
    onDismissPending: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            Text(
                text = "Select Gemini Model",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (hasBlazePlan) {
                    "Blaze Plan mode — showing all free models plus Nano Banana image studio."
                } else {
                    "Free (Spark) mode — showing only 100% free models and tools. Turn on Blaze below if your project uses pay-as-you-go."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Free (Spark) vs Blaze Plan Gate
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (hasBlazePlan) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    1.dp,
                    if (hasBlazePlan) MaterialTheme.colorScheme.primary else EmeraldSync.copy(alpha = 0.55f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("firebase_plan_card"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasBlazePlan) "Blaze Plan Enabled" else "Free (Spark) Plan",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (hasBlazePlan) MaterialTheme.colorScheme.primary else EmeraldSync,
                        )
                        Text(
                            text = if (hasBlazePlan) {
                                "Paid Nano Banana image models unlocked"
                            } else {
                                "All free text, Search, URL, Code & JSON active"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = hasBlazePlan,
                        onCheckedChange = onToggleBlazePlan,
                        modifier = Modifier.testTag("blaze_plan_switch"),
                    )
                }
            }

            // Self-Check & Approval Card for Web AI Studio Updates
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (catalogSync.pendingApprovalModels.isNotEmpty()) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    1.dp,
                    if (catalogSync.pendingApprovalModels.isNotEmpty()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("web_catalog_self_check_card"),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (catalogSync.pendingApprovalModels.isNotEmpty()) Icons.Outlined.Verified else Icons.Outlined.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Web AI Studio Sync & Self-Check",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = catalogSync.lastCheckNote
                                    ?: "Checks Firebase AI Logic feed; waits for your approval before activating.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = onRunSelfCheck,
                            enabled = !catalogSync.isSyncing,
                            modifier = Modifier.testTag("self_check_models_button"),
                        ) {
                            if (catalogSync.isSyncing) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                            } else {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Check")
                            }
                        }
                    }

                    if (catalogSync.pendingApprovalModels.isNotEmpty()) {
                        Text(
                            text = "Ready for your approval: " + catalogSync.pendingApprovalModels.joinToString(", ") { it.modelId },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = onApprovePending,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("approve_pending_models_button"),
                            ) {
                                Text("Approve & Add (${catalogSync.pendingApprovalModels.size})")
                            }
                            OutlinedButton(
                                onClick = onDismissPending,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dismiss_pending_models_button"),
                            ) {
                                Text("Skip")
                            }
                        }
                    }
                }
            }

            Text(
                text = "Text, Code & Reasoning",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            GeminiModelSpec.GENERAL_MODELS.forEach { spec ->
                ModelSpecCard(
                    spec = spec,
                    isSelected = spec.modelId == selectedModel.modelId,
                    onClick = { onSelectModel(spec) },
                )
            }

            if (hasBlazePlan) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Image Studio (Nano Banana · Blaze)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                GeminiModelSpec.IMAGE_MODELS.forEach { spec ->
                    ModelSpecCard(
                        spec = spec,
                        isSelected = spec.modelId == selectedModel.modelId,
                        onClick = { onSelectModel(spec) },
                    )
                }
            }

            val visibleSynced = remember(catalogSync.syncedModels, hasBlazePlan) {
                catalogSync.syncedModels.filter { hasBlazePlan || !it.requiresBlaze }
            }
            if (visibleSynced.isNotEmpty()) {
                Text(
                    text = "Approved from Web AI Studio (${visibleSynced.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldSync,
                )
                visibleSynced.forEach { spec ->
                    ModelSpecCard(
                        spec = spec,
                        isSelected = spec.modelId == selectedModel.modelId,
                        onClick = { onSelectModel(spec) },
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Speed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Thinking Depth (${selectedModel.shortBadge})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                selectedModel.supportedThinkingLevels.forEach { level ->
                    FilterChip(
                        selected = level == thinkingOption,
                        onClick = { onSelectThinking(level) },
                        label = { Text(level.label) },
                        modifier = Modifier.testTag("thinking_chip_${level.wireName}"),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Done")
            }
        }
    }
}

@Composable
private fun ModelSpecCard(
    spec: GeminiModelSpec,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("model_option_${spec.modelId}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = spec.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
                        Text(
                            text = spec.latencyTier,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (spec.isSyncedFromWeb) EmeraldSync else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = spec.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = spec.modelId,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
            if (isSelected) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RunSettingsSheet(
    state: BuildUiState,
    onApplyPreset: (RunPresetSpec) -> Unit,
    onToggleGoogleSearch: () -> Unit,
    onToggleUrlContext: () -> Unit,
    onToggleCodeExecution: () -> Unit,
    onSelectImageAspect: (ImageAspectOption) -> Unit,
    onSelectImageSize: (ImageSizeOption) -> Unit,
    onSystemInstructionChange: (String) -> Unit,
    onTemperatureChange: (Float) -> Unit,
    onTopPChange: (Float) -> Unit,
    onMaxTokensChange: (Int) -> Unit,
    onOutputModeChange: (OutputMode) -> Unit,
    onAddSchemaField: (String, SchemaFieldType, String, Boolean) -> Unit,
    onRemoveSchemaField: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newFieldName by remember { mutableStateOf("") }
    var newFieldDesc by remember { mutableStateOf("") }
    var newFieldType by remember { mutableStateOf(SchemaFieldType.STRING) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Run Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // 1-Tap AI Studio Presets
            Text(
                text = "Quick Presets",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GeminiModelSpec.RUN_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = state.systemInstruction == preset.systemInstruction &&
                            state.outputMode == preset.outputMode,
                        onClick = { onApplyPreset(preset) },
                        label = { Text(preset.label) },
                        modifier = Modifier.testTag("run_preset_${preset.id}"),
                    )
                }
            }

            // AI Studio Tools & Grounding
            Text(
                text = "Tools & Grounding",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = state.enableGoogleSearch,
                    onClick = onToggleGoogleSearch,
                    enabled = state.outputMode == OutputMode.TEXT && !state.selectedModel.isImageModel,
                    leadingIcon = { Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Google Search") },
                    modifier = Modifier.testTag("tool_google_search_chip"),
                )
                FilterChip(
                    selected = state.enableUrlContext,
                    onClick = onToggleUrlContext,
                    enabled = state.outputMode == OutputMode.TEXT && !state.selectedModel.isImageModel,
                    leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("URL Context") },
                    modifier = Modifier.testTag("tool_url_context_chip"),
                )
                FilterChip(
                    selected = state.enableCodeExecution,
                    onClick = onToggleCodeExecution,
                    enabled = state.outputMode == OutputMode.TEXT && !state.selectedModel.isImageModel,
                    leadingIcon = { Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Code Execution") },
                    modifier = Modifier.testTag("tool_code_exec_chip"),
                )
            }
            if (state.outputMode == OutputMode.JSON) {
                Text(
                    text = "Tools are paused while Structured JSON mode is active.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Image Studio (Nano Banana) settings
            if (state.selectedModel.isImageModel) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text("Image Studio Output", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text("Aspect Ratio", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ImageAspectOption.entries.forEach { opt ->
                                FilterChip(
                                    selected = state.imageAspectRatio == opt,
                                    onClick = { onSelectImageAspect(opt) },
                                    label = { Text(opt.label) },
                                )
                            }
                        }
                        Text("Resolution", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ImageSizeOption.entries.forEach { sz ->
                                FilterChip(
                                    selected = state.imageSize == sz,
                                    onClick = { onSelectImageSize(sz) },
                                    label = { Text(sz.label) },
                                )
                            }
                        }
                    }
                }
            }

            // Output mode toggle
            Text(
                text = "Output Format",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutputMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.outputMode == mode,
                        onClick = { onOutputModeChange(mode) },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("output_mode_${mode.name}"),
                    )
                }
            }

            // Structured JSON schema builder
            if (state.outputMode == OutputMode.JSON) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(
                            text = "JSON Schema Fields",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        state.schemaFields.forEach { field ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "${field.name}: ${field.type.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { onRemoveSchemaField(field.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove schema field",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = newFieldName,
                            onValueChange = { newFieldName = it },
                            label = { Text("Field name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = newFieldDesc,
                            onValueChange = { newFieldDesc = it },
                            label = { Text("Description (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SchemaFieldType.entries.forEach { type ->
                                FilterChip(
                                    selected = newFieldType == type,
                                    onClick = { newFieldType = type },
                                    label = { Text(type.label) },
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                if (newFieldName.isNotBlank()) {
                                    onAddSchemaField(newFieldName, newFieldType, newFieldDesc, true)
                                    newFieldName = ""
                                    newFieldDesc = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Field")
                        }
                    }
                }
            }

            // System Instructions
            Text(
                text = "System Instructions",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StarterCatalog.systemPresets.forEach { preset ->
                    FilterChip(
                        selected = state.systemInstruction == preset.instruction,
                        onClick = { onSystemInstructionChange(preset.instruction) },
                        label = { Text(preset.label) },
                    )
                }
            }
            OutlinedTextField(
                value = state.systemInstruction,
                onValueChange = onSystemInstructionChange,
                placeholder = { Text("Set model persona, constraints, or coding style…") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("system_instruction_input"),
            )

            // Sliders
            SliderRow(
                label = "Temperature",
                valueText = String.format("%.2f", state.temperature),
                value = state.temperature,
                range = 0f..2f,
                onValueChange = onTemperatureChange,
            )
            SliderRow(
                label = "Top-P",
                valueText = String.format("%.2f", state.topP),
                value = state.topP,
                range = 0.1f..1f,
                onValueChange = onTopPChange,
            )
            SliderRow(
                label = "Max Output Tokens",
                valueText = state.maxOutputTokens.toString(),
                value = state.maxOutputTokens.toFloat(),
                range = 512f..8192f,
                onValueChange = { onMaxTokensChange((it / 256f).roundToInt() * 256) },
            )

            // Live Web AI Studio Parity Checklist (filtered to plan tier)
            val visibleFeatures = remember(state.catalogSync.webFeatures, state.hasBlazePlan) {
                state.catalogSync.webFeatures.filter { state.hasBlazePlan || it.id != "nano_banana" }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Text(
                        text = if (state.hasBlazePlan) {
                            "AI Studio Parity (${visibleFeatures.size} features · Blaze)"
                        } else {
                            "Included Free on Spark (${visibleFeatures.size} features)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldSync,
                    )
                    visibleFeatures.forEach { feat ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = feat.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (feat.status == "NEW") MaterialTheme.colorScheme.primary else EmeraldSync,
                            )
                            Text(
                                text = feat.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Apply Settings")
            }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionsHistorySheet(
    sessions: List<PromptSession>,
    onSelectSession: (PromptSession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = "Saved Sessions",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(12.dp))
            if (sessions.isEmpty()) {
                Text(
                    text = "No cloud sessions yet. Tap the Save icon in the top bar after sending a prompt.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sessions, key = { it.id }) { session ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSession(session); onDismiss() },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Forum,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${GeminiModelSpec.byId(session.modelName).shortBadge} · ${session.messageCount} msgs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onDeleteSession(session.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Delete session",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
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
fun SaveCodeToProjectDialog(
    block: ExtractedCodeBlock,
    projects: List<StudioProject>,
    onSave: (projectId: String, path: String, language: String, content: String) -> Unit,
    onCreateProjectAndSave: (projectName: String, path: String, language: String, content: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedProjectId by remember { mutableStateOf(projects.firstOrNull()?.id) }
    var filePath by remember { mutableStateOf(block.suggestedPath) }
    var newProjectName by remember { mutableStateOf("") }
    var createNew by remember { mutableStateOf(projects.isEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Code to Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = filePath,
                    onValueChange = { filePath = it },
                    label = { Text("File path (e.g. src/App.kt)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (projects.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !createNew,
                            onClick = { createNew = false },
                            label = { Text("Existing") },
                        )
                        FilterChip(
                            selected = createNew,
                            onClick = { createNew = true },
                            label = { Text("New project") },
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        projects.forEach { proj ->
                            FilterChip(
                                selected = selectedProjectId == proj.id,
                                onClick = { selectedProjectId = proj.id },
                                label = { Text(proj.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanPath = filePath.trim().ifBlank { block.suggestedPath }
                    if (createNew) {
                        val name = newProjectName.trim().ifBlank { "AI Studio Project" }
                        onCreateProjectAndSave(name, cleanPath, block.language, block.code)
                    } else {
                        selectedProjectId?.takeIf { it.isNotBlank() }?.let { projId ->
                            onSave(projId, cleanPath, block.language, block.code)
                        }
                    }
                    onDismiss()
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
