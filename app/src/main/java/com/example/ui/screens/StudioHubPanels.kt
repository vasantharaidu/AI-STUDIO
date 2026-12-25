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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.DatabaseCatalog
import com.example.data.repository.DatabaseOption
import com.example.data.repository.DatabaseTier
import com.example.data.repository.ThemePackCatalog
import com.example.data.repository.ThemePackSpec
import com.example.ui.theme.AmberThink
import com.example.ui.theme.EmeraldSync

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DatabasesHubPanel(
    onGenerateInBuild: (title: String, prompt: String, systemInstruction: String) -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var search by remember { mutableStateOf("") }
    // 0 = Free First (All), 1 = Free Cloud, 2 = Free Local, 3 = Open Source, 4 = Paid / Scale
    var filterIdx by remember { mutableIntStateOf(0) }

    val allDbs = DatabaseCatalog.allDatabases
    val freeCount = remember {
        allDbs.count { it.tier == DatabaseTier.FREE_CLOUD || it.tier == DatabaseTier.FREE_LOCAL }
    }
    val freeCloudCount = remember { allDbs.count { it.tier == DatabaseTier.FREE_CLOUD } }
    val freeLocalCount = remember { allDbs.count { it.tier == DatabaseTier.FREE_LOCAL } }
    val ossCount = remember { allDbs.count { it.tier == DatabaseTier.OPEN_SOURCE } }
    val paidCount = remember { allDbs.count { it.tier == DatabaseTier.PAID_SCALE } }

    val filtered = remember(search, filterIdx) {
        allDbs.filter { db ->
            val tierOk = when (filterIdx) {
                1 -> db.tier == DatabaseTier.FREE_CLOUD
                2 -> db.tier == DatabaseTier.FREE_LOCAL
                3 -> db.tier == DatabaseTier.OPEN_SOURCE
                4 -> db.tier == DatabaseTier.PAID_SCALE
                else -> true
            }
            val qOk = search.isBlank() ||
                db.name.contains(search, ignoreCase = true) ||
                db.vendor.contains(search, ignoreCase = true) ||
                db.engineType.contains(search, ignoreCase = true) ||
                db.bestFor.contains(search, ignoreCase = true) ||
                db.freeQuotaSummary.contains(search, ignoreCase = true)
            tierOk && qOk
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search ${allDbs.size} free & paid databases…") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("databases_search_input"),
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = filterIdx == 0,
                    onClick = { filterIdx = 0 },
                    label = { Text("Free First (${allDbs.size})") },
                )
            }
            item {
                FilterChip(
                    selected = filterIdx == 1,
                    onClick = { filterIdx = 1 },
                    label = { Text("Free Cloud ($freeCloudCount)") },
                )
            }
            item {
                FilterChip(
                    selected = filterIdx == 2,
                    onClick = { filterIdx = 2 },
                    label = { Text("On-Device ($freeLocalCount)") },
                )
            }
            item {
                FilterChip(
                    selected = filterIdx == 3,
                    onClick = { filterIdx = 3 },
                    label = { Text("Open Source ($ossCount)") },
                )
            }
            item {
                FilterChip(
                    selected = filterIdx == 4,
                    onClick = { filterIdx = 4 },
                    label = { Text("Paid / Scale ($paidCount)") },
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSync.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, EmeraldSync.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storage,
                            contentDescription = null,
                            tint = EmeraldSync,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$freeCount free databases listed first",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Start building at $0 with generous free tiers (Firestore, Supabase, Neon, Turso, Room), and scale to Blaze or Cloud SQL anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { db ->
                DatabaseOptionCard(
                    option = db,
                    onCopySetup = {
                        clipboard.setText(AnnotatedString(db.setupHint))
                        onCopyFeedback("Copied setup hint for ${db.name}")
                    },
                    onGenerate = {
                        onGenerateInBuild(
                            "${db.name} Architecture",
                            db.promptTemplate,
                            "You are a senior database & Android/full-stack architect. Provide production-ready schemas, security rules, and concise Kotlin/Compose integration code. Keep setup cost-aware and beginner friendly.",
                        )
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DatabaseOptionCard(
    option: DatabaseOption,
    onCopySetup: () -> Unit,
    onGenerate: () -> Unit,
) {
    val isFree = option.tier == DatabaseTier.FREE_CLOUD || option.tier == DatabaseTier.FREE_LOCAL
    val badgeColor = when (option.tier) {
        DatabaseTier.FREE_CLOUD, DatabaseTier.FREE_LOCAL -> EmeraldSync
        DatabaseTier.OPEN_SOURCE -> MaterialTheme.colorScheme.primary
        DatabaseTier.PAID_SCALE -> AmberThink
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (isFree && option.beginnerFriendly) EmeraldSync.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = option.tier.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (option.beginnerFriendly) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "Beginner Friendly",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            Column {
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${option.vendor} · ${option.engineType}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = option.freeQuotaSummary,
                    style = MaterialTheme.typography.labelMedium,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                )
            }

            Text(
                text = option.bestFor,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = "Setup: ${option.setupHint}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onCopySetup,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy Setup", maxLines = 1)
                }
                Button(
                    onClick = onGenerate,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1.3f),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Schema & Rules", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun ThemePacksHubPanel(
    remotePacks: List<ThemePackSpec>,
    isCheckingUpdates: Boolean,
    isGitHubConnected: Boolean,
    linkedRepoName: String?,
    updateStatusMessage: String?,
    onCheckUpdates: () -> Unit,
    onPublishManifest: () -> Unit,
    onGenerateThemeInBuild: (title: String, prompt: String, systemInstruction: String) -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var search by remember { mutableStateOf("") }

    val mergedPacks = remember(remotePacks) {
        val byId = linkedMapOf<String, ThemePackSpec>()
        ThemePackCatalog.builtInPacks.forEach { byId[it.id] = it }
        remotePacks.forEach { byId[it.id] = it }
        byId.values.toList()
    }

    val filtered = remember(mergedPacks, search) {
        mergedPacks.filter { p ->
            search.isBlank() ||
                p.name.contains(search, ignoreCase = true) ||
                p.tagline.contains(search, ignoreCase = true) ||
                p.fontPairing.contains(search, ignoreCase = true)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search ${mergedPacks.size} theme packs, fonts, styles…") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("theme_packs_search_input"),
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Theme Packs · v${ThemePackCatalog.CATALOG_VERSION}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${mergedPacks.size} packs ready · checks ${ThemePackCatalog.MANIFEST_FILENAME} on GitHub",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (!updateStatusMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = updateStatusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = onCheckUpdates,
                                enabled = !isCheckingUpdates,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("check_theme_updates_button"),
                            ) {
                                if (isCheckingUpdates) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Checking…", maxLines = 1)
                                } else {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Check Updates", maxLines = 1)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    onGenerateThemeInBuild(
                                        "Custom AI Theme Pack",
                                        "Design a brand-new unique Material 3 Jetpack Compose theme pack for my app. Give it a memorable name, balanced light and dark ColorSchemes with WCAG AA contrast, primary/secondary/tertiary/background/surface hex codes, recommended Google Font pairing, Shapes.kt, and complete Theme.kt.",
                                        "You are a senior design systems engineer specializing in Material Design 3 Jetpack Compose theming.",
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("AI Theme", maxLines = 1)
                            }
                        }

                        if (isGitHubConnected && !linkedRepoName.isNullOrBlank()) {
                            TextButton(
                                onClick = onPublishManifest,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Publish ${ThemePackCatalog.MANIFEST_FILENAME} to $linkedRepoName",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { pack ->
                ThemePackCard(
                    pack = pack,
                    onCopyPalette = {
                        val summary = "${pack.name} (${pack.version})\nPrimary: ${pack.primaryHex}\nSecondary: ${pack.secondaryHex}\nBackground: ${pack.backgroundHex}\nSurface: ${pack.surfaceHex}\nFonts: ${pack.fontPairing}"
                        clipboard.setText(AnnotatedString(summary))
                        onCopyFeedback("Copied ${pack.name} palette")
                    },
                    onGenerateTheme = {
                        onGenerateThemeInBuild(
                            "${pack.name} Theme.kt",
                            pack.toThemePrompt(),
                            "You are a Material Design 3 Jetpack Compose designer. Produce crisp, ready-to-paste Color.kt, Type.kt, Shapes.kt, and Theme.kt files with strong contrast and zero deprecated APIs.",
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun ThemePackCard(
    pack: ThemePackSpec,
    onCopyPalette: () -> Unit,
    onGenerateTheme: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (pack.isRemoteUpdate) EmeraldSync.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            // Live 4-color swatch bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp)),
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(pack.backgroundColor()))
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(pack.surfaceColor()))
                Box(modifier = Modifier.weight(1.2f).fillMaxSize().background(pack.primaryColor()))
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(pack.secondaryColor()))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = pack.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = pack.version,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        if (pack.isRemoteUpdate) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = EmeraldSync.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = "UPDATED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSync,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = pack.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(pack.primaryColor()))
                Text(pack.primaryHex, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(pack.secondaryColor()))
                Text(pack.secondaryHex, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Text(
                    text = pack.fontPairing,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onCopyPalette,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy Palette", maxLines = 1)
                }
                Button(
                    onClick = onGenerateTheme,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1.2f),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Generate Theme.kt", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
