package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.icons.outlined.AutoAwesome
import com.example.ui.icons.outlined.ExpandLess
import com.example.ui.icons.outlined.ExpandMore
import com.example.ui.icons.outlined.History
import com.example.ui.icons.outlined.NewReleases
import com.example.ui.theme.AmberThink
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.EmeraldSync
import com.example.ui.theme.IndigoPrism

enum class ChangeType(val label: String) {
    NEW("New"),
    IMPROVED("Improved"),
    FIXED("Fixed"),
}

data class ChangelogChange(
    val type: ChangeType,
    val text: String,
)

data class ChangelogEntry(
    val version: String,
    val date: String,
    val title: String,
    val badge: String? = null,
    val changes: List<ChangelogChange>,
)

private enum class ChangelogFilter(val label: String, val type: ChangeType?) {
    ALL("All", null),
    NEW("New", ChangeType.NEW),
    IMPROVED("Improved", ChangeType.IMPROVED),
    FIXED("Fixed", ChangeType.FIXED),
}

val APP_CHANGELOG: List<ChangelogEntry> = listOf(
    ChangelogEntry(
        version = "v${BuildConfig.VERSION_NAME}",
        date = "Latest",
        title = "Cinematic Motion Engine & What's New",
        badge = "LATEST",
        changes = listOf(
            ChangelogChange(
                ChangeType.NEW,
                "365-Day Multi-Layer Motion Engine with independent 60fps progress-reactive hero scenes across all 7 themes.",
            ),
            ChangelogChange(
                ChangeType.NEW,
                "Animated cinematic app opening with rotating themes, spring orbital emblem, and live 0–100% boot progress.",
            ),
            ChangelogChange(
                ChangeType.NEW,
                "Built-in What's New & Changelog viewer with category filters, expandable versions, and unseen release badges.",
            ),
            ChangelogChange(
                ChangeType.IMPROVED,
                "3-layer 9:16 WebP artwork compressed to 180 KB total to keep the app sleek and safely under 35 MB.",
            ),
            ChangelogChange(
                ChangeType.IMPROVED,
                "Frosted glass cards, tabular percentage readouts, and glowing shimmer progress bars across update screens.",
            ),
            ChangelogChange(
                ChangeType.FIXED,
                "Respects system reduced-motion preferences across opening animations and cinematic update backdrops.",
            ),
        ),
    ),
    ChangelogEntry(
        version = "v0.9.5",
        date = "Previous",
        title = "Arcade Arena & 7-Theme Gallery",
        badge = "FEATURE",
        changes = listOf(
            ChangelogChange(
                ChangeType.NEW,
                "12-game Tactical & FPV Arcade including PUBG 2P 1v1 Arena with live build play/pause synchronization.",
            ),
            ChangelogChange(
                ChangeType.NEW,
                "7-theme gallery chip bar for Rocket, Space Fuel, Kite Kids, Moto Race, Car Factory, Battlefield, and Jarvis AI.",
            ),
            ChangelogChange(
                ChangeType.IMPROVED,
                "Deterministic daily theme rotation prioritizing festivals and historic milestones without repeating for 365 days.",
            ),
            ChangelogChange(
                ChangeType.IMPROVED,
                "Refined AI Update Window with an unobstructed viewing frame and high-contrast white HUD typography.",
            ),
            ChangelogChange(
                ChangeType.FIXED,
                "Preloaded next theme artwork smoothly and cleared stale legacy drawables from cached builds.",
            ),
        ),
    ),
    ChangelogEntry(
        version = "v0.9.0",
        date = "Foundation",
        title = "GitHub CI Updates & AI Update Studio",
        changes = listOf(
            ChangelogChange(
                ChangeType.NEW,
                "Connect GitHub repositories to detect new commits, run APK CI builds, and install updates in-app.",
            ),
            ChangelogChange(
                ChangeType.NEW,
                "AI Update Studio window that crafts fresh update visuals and release highlight cards on demand.",
            ),
            ChangelogChange(
                ChangeType.IMPROVED,
                "Added app diagnostics in Settings with one-tap copy for Firebase App ID, SHA-1, and App Check tokens.",
            ),
            ChangelogChange(
                ChangeType.FIXED,
                "Standardized 48dp minimum touch targets and edge-to-edge system inset handling across sheets.",
            ),
        ),
    ),
)

class ChangelogStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun latestMarker(): String {
        val latest = APP_CHANGELOG.firstOrNull()
        return "${BuildConfig.VERSION_NAME}:${latest?.title.orEmpty()}:${latest?.changes?.size ?: 0}"
    }

    fun hasUnseenLatest(): Boolean {
        val lastSeen = prefs.getString(KEY_LAST_SEEN, null)
        return lastSeen != latestMarker()
    }

    fun markLatestSeen() {
        prefs.edit().putString(KEY_LAST_SEEN, latestMarker()).apply()
    }

    companion object {
        private const val PREFS_NAME = "app_changelog_prefs"
        private const val KEY_LAST_SEEN = "last_seen_version"
    }
}

private fun colorForChangeType(type: ChangeType): Color = when (type) {
    ChangeType.NEW -> EmeraldSync
    ChangeType.IMPROVED -> AmberThink
    ChangeType.FIXED -> CyanSpark
}

@Composable
fun WhatsNewHighlightCard(
    accentColor: Color,
    isUnseen: Boolean,
    onOpenFullChangelog: () -> Unit,
    modifier: Modifier = Modifier,
    cardColor: Color = Color(0xFF0A1120).copy(alpha = 0.74f),
    borderColor: Color = accentColor.copy(alpha = 0.36f),
) {
    val latest = APP_CHANGELOG.firstOrNull() ?: return
    val topChanges = remember(latest) { latest.changes.take(3) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("whats_new_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.18f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NewReleases,
                            contentDescription = "What's new",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "What's New in ${latest.version}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = latest.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isUnseen) EmeraldSync.copy(alpha = 0.22f) else accentColor.copy(alpha = 0.18f),
                    border = BorderStroke(
                        1.dp,
                        if (isUnseen) EmeraldSync.copy(alpha = 0.75f) else accentColor.copy(alpha = 0.55f),
                    ),
                ) {
                    Text(
                        text = if (isUnseen) "NEW" else "LATEST",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUnseen) EmeraldSync else accentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                topChanges.forEach { item ->
                    val dotColor = colorForChangeType(item.type)
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenFullChangelog,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = accentColor.copy(alpha = 0.10f),
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("view_full_changelog_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "View Full Changelog",
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewChangelogSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dailySpec = remember { resolveTodayInstallTheme() }
    val palette = dailySpec.palette
    val store = remember(context) { ChangelogStore(context) }

    var selectedFilter by remember { mutableStateOf(ChangelogFilter.ALL) }
    var expandedVersions by remember {
        mutableStateOf(setOf(APP_CHANGELOG.firstOrNull()?.version.orEmpty()))
    }

    LaunchedEffect(store) {
        store.markLatestSeen()
    }

    val filteredEntries = remember(selectedFilter) {
        val typeFilter = selectedFilter.type
        if (typeFilter == null) {
            APP_CHANGELOG
        } else {
            APP_CHANGELOG.mapNotNull { entry ->
                val matches = entry.changes.filter { it.type == typeFilter }
                if (matches.isEmpty()) null else entry.copy(changes = matches)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0B1220),
        contentColor = Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.28f)),
            )
        },
        modifier = Modifier.testTag("whats_new_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Cinematic header banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                CinematicFullScreenBackdrop(
                    theme = dailySpec.archetype,
                    progress = 0.72f,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF040812).copy(alpha = 0.30f),
                                    Color(0xFF040812).copy(alpha = 0.86f),
                                ),
                            ),
                        ),
                )
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.primary.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.70f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "${dailySpec.badgeLabel} · ${palette.shortLabel.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "What's New & Changelog",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} · ${APP_CHANGELOG.size} releases · Everything shipped in this app",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f),
                        )
                    }
                }
            }

            // Filter chip row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                ChangelogFilter.entries.forEach { filter ->
                    val count = remember(filter) {
                        val t = filter.type
                        if (t == null) {
                            APP_CHANGELOG.sumOf { it.changes.size }
                        } else {
                            APP_CHANGELOG.sumOf { entry -> entry.changes.count { it.type == t } }
                        }
                    }
                    val selected = selectedFilter == filter
                    val chipAccent = filter.type?.let { colorForChangeType(it) } ?: palette.primary
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = "${filter.label} ($count)",
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.06f),
                            labelColor = Color.White.copy(alpha = 0.78f),
                            selectedContainerColor = chipAccent.copy(alpha = 0.22f),
                            selectedLabelColor = Color.White,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Color.White.copy(alpha = 0.16f),
                            selectedBorderColor = chipAccent.copy(alpha = 0.75f),
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("changelog_filter_${filter.name.lowercase()}"),
                    )
                }
            }

            // Scrollable version list
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
            ) {
                items(filteredEntries, key = { it.version }) { entry ->
                    val isExpanded = selectedFilter != ChangelogFilter.ALL || entry.version in expandedVersions
                    ChangelogVersionCard(
                        entry = entry,
                        accentColor = if (entry.badge == "LATEST") palette.primary else IndigoPrism,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expandedVersions = if (entry.version in expandedVersions) {
                                expandedVersions - entry.version
                            } else {
                                expandedVersions + entry.version
                            }
                        },
                    )
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = Color(0xFF040812),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("whats_new_done_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Got it",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ChangelogVersionCard(
    entry: ChangelogEntry,
    accentColor: Color,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF131D31),
        border = BorderStroke(
            1.dp,
            if (isExpanded) accentColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.12f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("changelog_version_${entry.version}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = entry.version,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        entry.badge?.let { badge ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accentColor.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "· ${entry.date}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.62f),
                        )
                    }
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse ${entry.version}" else "Expand ${entry.version}",
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(22.dp),
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                ) {
                    entry.changes.forEach { change ->
                        val badgeColor = colorForChangeType(change.type)
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = badgeColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .width(68.dp),
                            ) {
                                Text(
                                    text = change.type.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = change.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}
