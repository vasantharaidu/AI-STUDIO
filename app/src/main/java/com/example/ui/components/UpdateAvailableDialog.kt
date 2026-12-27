package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.example.BuildConfig
import com.example.core.InstallTheme
import com.example.data.model.GitHubRelease
import com.example.data.model.GitHubReleaseAsset
import com.example.ui.icons.outlined.Download
import com.example.ui.icons.outlined.RocketLaunch
import com.example.ui.theme.EmeraldSync
import kotlin.math.abs

/**
 * Extracts crisp human-readable change highlights from GitHub Release markdown notes.
 */
fun extractReleaseHighlights(releaseBody: String?, maxItems: Int = 8): List<String> {
    if (releaseBody.isNullOrBlank()) {
        return listOf("Performance improvements, stability fixes, and updated features.")
    }
    val cleaned = buildList {
        for (rawLine in releaseBody.lineSequence()) {
            val line = rawLine.trim()
            if (line.isBlank()) continue
            if (line.startsWith("#")) continue
            if (line.startsWith("```") || line.startsWith("<!--") || line.startsWith("---")) continue
            if (line.startsWith("- Commit:") || line.startsWith("- Branch:") || line.startsWith("- SHA-256:")) continue
            val stripped = line
                .removePrefix("- ")
                .removePrefix("* ")
                .removePrefix("• ")
                .replace(Regex("`([^`]*)`"), "$1")
                .replace(Regex("\\*\\*([^*]*)\\*\\*"), "$1")
                .replace(Regex("\\([^)]*\\)$"), "")
                .trim()
            if (stripped.length >= 6) add(stripped)
            if (size >= maxItems) break
        }
    }
    return cleaned.ifEmpty {
        listOf("New release ready with stability, speed, and feature improvements.")
    }
}

@Composable
fun UpdateAvailablePopupDialog(
    release: GitHubRelease,
    apkAsset: GitHubReleaseAsset?,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit,
    theme: InstallTheme = InstallTheme.entries[abs(release.id.toInt()) % InstallTheme.entries.size],
) {
    val palette = paletteForTheme(theme)
    val highlights = remember(release.body) { extractReleaseHighlights(release.body) }
    val sizeLabel = remember(apkAsset?.size) {
        val bytes = apkAsset?.size ?: 0L
        if (bytes > 0L) String.format("%.1f MB", bytes / (1024.0 * 1024.0)) else null
    }

    AlertDialog(
        onDismissRequest = onLater,
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(18.dp)),
                ) {
                    Box {
                        CinematicFullScreenBackdrop(
                            theme = theme,
                            modifier = Modifier.matchParentSize(),
                        )
                        CinematicHeroStage(
                            theme = theme,
                            progress = null,
                            modifier = Modifier
                                .matchParentSize()
                                .padding(vertical = 4.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF060B17).copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                        ) {
                            Text(
                                text = palette.shortLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Update Available",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.primary.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, palette.primary.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = buildString {
                            append("v${BuildConfig.VERSION_NAME} → ${release.tagName}")
                            if (sizeLabel != null) append(" · $sizeLabel")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "What's new in this update",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        highlights.forEachIndexed { idx, item ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldSync,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(16.dp),
                                )
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateNow,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("update_popup_install_button"),
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Update Now")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onLater,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("update_popup_later_button"),
            ) {
                Text("Later")
            }
        },
    )
}
