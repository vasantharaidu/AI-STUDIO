package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.example.ui.icons.outlined.AutoAwesome
import com.example.ui.icons.outlined.CloudUpload
import com.example.ui.icons.outlined.Code
import com.example.ui.icons.outlined.CompareArrows
import com.example.ui.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import com.example.ui.icons.outlined.Savings
import com.example.ui.icons.outlined.Storage
import com.example.ui.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.PlayArrow
import com.example.core.ProjectIsolationConfig
import com.example.data.model.StudioProject
import com.example.ui.components.IdleInputAnimation
import com.example.ui.state.BuildUiState
import com.example.ui.state.CoachSuggestion
import com.example.ui.theme.EmeraldSync

/**
 * Keeps the main Build chat screen clean and uncluttered by neatly organizing
 * Smart Token Saver, Compare, Get Code, Run Settings, Linked-App Coach,
 * Free Databases, and Theme Packs inside one organized slide-up drawer.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BuildToolsSheet(
    state: BuildUiState,
    projects: List<StudioProject>,
    isolationConfigs: Map<String, ProjectIsolationConfig>,
    idleAnimationMode: IdleInputAnimation = IdleInputAnimation.AUTO_CYCLE,
    onSelectIdleAnimation: (IdleInputAnimation) -> Unit = {},
    onOpenMiniGame: () -> Unit = {},
    onToggleTokenSaver: () -> Unit,
    connectedRepoName: String? = null,
    onToggleAutoCommitRepo: () -> Unit = {},
    onOpenRunSettings: () -> Unit,
    onOpenCompare: () -> Unit,
    onOpenGetCode: () -> Unit,
    onOpenStudioHub: (subTab: Int) -> Unit,
    onLinkProject: (StudioProject) -> Unit,
    onRefreshCoach: (StudioProject) -> Unit,
    onApplyCoachSuggestion: (CoachSuggestion) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val linkedProject = projects.firstOrNull { it.id == state.activeProjectId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Studio Tools",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // 1. Smart Token Saver
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (state.tokenSaverEnabled) EmeraldSync.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Savings,
                        contentDescription = null,
                        tint = if (state.tokenSaverEnabled) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.tokenSaverEnabled) "Smart Token Saver · ON" else "Smart Token Saver · OFF",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (state.lastTokensSaved > 0) {
                                "Saved ~${state.lastTokensSaved} tokens on last run · skips duplicate prompts & trims old context"
                            } else {
                                "Skips repeated prompts, keeps tight context, and requests crisp high-quality output"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.tokenSaverEnabled,
                        onCheckedChange = { onToggleTokenSaver() },
                        modifier = Modifier.testTag("tools_token_saver_switch"),
                    )
                }
            }

            if (!connectedRepoName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        if (state.autoCommitRepo) EmeraldSync.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            tint = if (state.autoCommitRepo) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.autoCommitRepo) "Auto-Commit Repo · ON" else "Auto-Commit Repo · OFF",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "When ON, Build App pushes edits straight to $connectedRepoName. Keep OFF to review first.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.autoCommitRepo,
                            onCheckedChange = { onToggleAutoCommitRepo() },
                            modifier = Modifier.testTag("tools_auto_commit_switch"),
                        )
                    }
                }
            }

            // 2. Quick Actions Grid
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ToolTile(
                    icon = Icons.Outlined.Tune,
                    label = "Run Settings",
                    onClick = { onDismiss(); onOpenRunSettings() },
                    modifier = Modifier.weight(1f),
                )
                ToolTile(
                    icon = Icons.Outlined.CompareArrows,
                    label = "Compare",
                    onClick = { onDismiss(); onOpenCompare() },
                    modifier = Modifier.weight(1f),
                )
                ToolTile(
                    icon = Icons.Outlined.Code,
                    label = "Get Code",
                    onClick = { onDismiss(); onOpenGetCode() },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ToolTile(
                    icon = Icons.Outlined.Storage,
                    label = "Free DBs",
                    onClick = { onDismiss(); onOpenStudioHub(1) },
                    modifier = Modifier.weight(1f),
                )
                ToolTile(
                    icon = Icons.Outlined.Palette,
                    label = "Themes",
                    onClick = { onDismiss(); onOpenStudioHub(2) },
                    modifier = Modifier.weight(1f),
                )
                ToolTile(
                    icon = Icons.Outlined.PlayArrow,
                    label = "Arcade (12)",
                    onClick = { onDismiss(); onOpenMiniGame() },
                    modifier = Modifier.weight(1f),
                )
            }

            // 3. Idle Chat Input Animations (10 effects + Auto Cycle)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Idle Input Animation",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IdleInputAnimation.entries.forEach { mode ->
                        FilterChip(
                            selected = idleAnimationMode == mode,
                            onClick = { onSelectIdleAnimation(mode) },
                            label = { Text(mode.label, maxLines = 1) },
                            modifier = Modifier.testTag("idle_anim_${mode.name.lowercase()}"),
                        )
                    }
                }
            }

            if (projects.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                            text = if (linkedProject != null) "AI Coach · ${linkedProject.name}" else "Link an App for AI Coach",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val isoBadge = linkedProject?.let { isolationConfigs[it.id]?.summaryBadge() }
                        Text(
                            text = isoBadge?.let { "$it · Tailored next steps" } ?: "Tap an app below to get smart suggestions",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (linkedProject != null) {
                        IconButton(
                            onClick = { onRefreshCoach(linkedProject) },
                            enabled = !state.isLoadingCoach,
                        ) {
                            if (state.isLoadingCoach) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh suggestions", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    projects.take(6).forEach { proj ->
                        FilterChip(
                            selected = state.activeProjectId == proj.id,
                            onClick = { onLinkProject(proj) },
                            label = { Text(proj.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
                if (linkedProject != null) {
                    when {
                        state.isLoadingCoach -> Text(
                            text = "Analyzing ${linkedProject.name}…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        state.coachError != null -> Text(
                            text = state.coachError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        state.coachSuggestions.isNotEmpty() -> {
                            state.coachSuggestions.forEach { sug ->
                                Surface(
                                    onClick = {
                                        onApplyCoachSuggestion(sug)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(sug.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                        if (sug.reason.isNotBlank()) {
                                            Text(sug.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
}

@Composable
private fun ToolTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.height(68.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}
