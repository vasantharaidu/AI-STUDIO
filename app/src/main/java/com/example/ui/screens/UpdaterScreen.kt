package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material.icons.Icons
import com.example.ui.icons.outlined.AutoAwesome
import com.example.ui.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.CheckCircle
import com.example.ui.icons.outlined.CloudDownload
import com.example.ui.icons.outlined.CloudUpload
import com.example.ui.icons.outlined.Download
import com.example.ui.icons.outlined.ErrorOutline
import com.example.ui.icons.outlined.ExpandLess
import com.example.ui.icons.outlined.ExpandMore
import com.example.ui.icons.outlined.InstallMobile
import com.example.ui.icons.outlined.NewReleases
import com.example.ui.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import com.example.ui.icons.outlined.RocketLaunch
import com.example.ui.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import com.example.ui.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.BuildTargetPlatform
import com.example.data.model.GitHubRelease
import com.example.data.model.GitHubRepo
import com.example.data.model.GitHubWorkflowRun
import com.example.data.model.UpdaterStatus
import com.example.data.model.UpdaterUiState
import com.example.core.DailyArtworkUiState
import com.example.core.DailyHdArtworkEngine
import com.example.core.InstallTheme
import com.example.core.SciFiVisualGenerator
import com.example.core.SciFiVisualStore
import androidx.compose.material.icons.outlined.PlayArrow
import com.example.ui.components.AvatarActionButton
import com.example.ui.components.BeginnerFeedbackBanner
import com.example.ui.components.BuildGameStatus
import com.example.ui.components.BuildWaitMiniGameSheet
import com.example.ui.components.CinematicFullScreenBackdrop
import com.example.ui.components.ChangelogStore
import com.example.ui.components.GitHubFeedbackAction
import com.example.ui.components.SciFiInstallDeck
import com.example.ui.components.ShareAppSheet
import com.example.ui.components.WhatsNewChangelogSheet
import com.example.ui.components.WhatsNewHighlightCard
import com.example.ui.components.paletteForTheme
import com.example.ui.components.resolveDailyTheme
import java.io.File
import com.example.ui.theme.AmberThink
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.EmeraldSync
import com.example.ui.theme.IndigoPrism
import com.example.ui.theme.RoseError
import com.example.ui.viewmodel.UpdaterViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UpdaterScreen(
    state: UpdaterUiState,
    connectedRepos: List<GitHubRepo>,
    isGitHubConnected: Boolean,
    userPhotoUrl: String?,
    userDisplayName: String?,
    viewModel: UpdaterViewModel,
    onOpenSettings: () -> Unit,
    initialSubTab: Int = 0,
    onOpenGitHubTokens: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val visualStore = remember(context) { SciFiVisualStore(context) }
    val creatorCredit = remember(userDisplayName) {
        userDisplayName?.trim()?.substringBefore("@")?.takeIf { it.isNotBlank() } ?: "vasantharaidu"
    }
    val updateKey = remember(state.releases, state.latestRepoCommitSha) {
        state.releases.firstOrNull()?.tagName?.takeIf { it.isNotBlank() }
            ?: state.latestRepoCommitSha?.take(7)?.takeIf { it.isNotBlank() }
            ?: "v${BuildConfig.VERSION_NAME}"
    }
    val releaseSummary = remember(state.releases, state.latestRepoCommitMessage) {
        state.releases.firstOrNull()?.body?.take(220)
            ?: state.latestRepoCommitMessage.orEmpty()
    }

    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) } // 0 = App Updates, 1 = GitHub Updates
    var activeDailyDay by remember { mutableIntStateOf(DailyHdArtworkEngine.todayDayOfYear()) }
    val activeDailySpec = remember(activeDailyDay) { resolveDailyTheme(activeDailyDay) }
    val activeDailyPrompt = remember(activeDailyDay) { DailyHdArtworkEngine.resolveDailyPrompt(activeDailyDay) }
    var activeTheme by remember { mutableStateOf(activeDailySpec.archetype) }
    val activePalette = activeDailySpec.palette
    var dailyArtworkState by remember(context, activeDailyPrompt) {
        val cached = DailyHdArtworkEngine.getCachedFile(context, activeDailyPrompt)
        mutableStateOf<DailyArtworkUiState>(
            if (cached != null) DailyArtworkUiState.Ready(cached, activeDailyPrompt)
            else DailyArtworkUiState.Idle
        )
    }
    var useCustomDailyBackdrop by remember(activeDailyDay) { mutableStateOf(true) }
    val activeCustomHdFile: File? = remember(dailyArtworkState, useCustomDailyBackdrop, context, activeDailyPrompt) {
        if (!useCustomDailyBackdrop) {
            null
        } else when (val ds = dailyArtworkState) {
            is DailyArtworkUiState.Ready -> ds.file
            else -> DailyHdArtworkEngine.getCachedFile(context, activeDailyPrompt)
                ?: DailyHdArtworkEngine.getLatestCachedFile(context)
        }
    }
    val liveDownloadProgress = (state.status as? UpdaterStatus.Downloading)?.progress
    var scifiBlueprint by remember(updateKey, creatorCredit, activeTheme) {
        mutableStateOf(
            SciFiVisualGenerator.blueprintForTheme(activeTheme, updateKey, creatorCredit)
        )
    }
    var isGeneratingVisual by remember { mutableStateOf(false) }
    var visualError by remember { mutableStateOf<String?>(null) }
    var showMiniGame by remember { mutableStateOf(false) }
    val changelogStore = remember(context) { ChangelogStore(context) }
    var hasUnseenChangelog by remember { mutableStateOf(changelogStore.hasUnseenLatest()) }
    var showWhatsNew by remember { mutableStateOf(false) }
    var showShareApp by remember { mutableStateOf(false) }
    val activeCiRun = remember(state.workflowRuns) {
        state.workflowRuns.firstOrNull { it.status == "in_progress" || it.status == "queued" }
    }
    val gameBuildStatus = remember(state.status, activeCiRun, state.isAutoUpdateDispatching) {
        when (val st = state.status) {
            is UpdaterStatus.Downloading -> BuildGameStatus(
                isRunning = true,
                title = "Downloading ${st.release.tagName}",
                detail = "${(st.progress * 100).toInt()}% complete · auto-pauses when ready to install",
                progress = st.progress,
            )
            UpdaterStatus.Checking -> BuildGameStatus(
                isRunning = true,
                title = "Checking for updates…",
                detail = "Scanning GitHub Releases & CI runs",
            )
            is UpdaterStatus.ReadyToInstall -> BuildGameStatus(
                isRunning = false,
                title = "Ready to install ${st.release.tagName}",
                detail = "Download complete! Close game to tap Install Update.",
            )
            is UpdaterStatus.Error -> BuildGameStatus(
                isRunning = false,
                title = "Update paused",
                detail = st.message,
                isError = true,
            )
            else -> if (activeCiRun != null || state.isAutoUpdateDispatching) {
                BuildGameStatus(
                    isRunning = true,
                    title = "CI Build #${activeCiRun?.runNumber ?: ""} Running",
                    detail = activeCiRun?.headBranch?.let { "Branch: $it · auto-pauses when built" }
                        ?: "Building APK on GitHub Actions…",
                )
            } else {
                BuildGameStatus(
                    isRunning = false,
                    title = "No active build",
                    detail = "Start a download or CI build for live play/pause sync.",
                )
            }
        }
    }

    fun synthesizeFreshVisual(forceNew: Boolean) {
        if (isGeneratingVisual) return
        if (!forceNew && visualStore.getBlueprintForUpdate(updateKey)?.generatedByAi == true) return
        scope.launch {
            isGeneratingVisual = true
            visualError = null
            SciFiVisualGenerator.generateWithAi(
                updateKey = updateKey,
                releaseSummary = releaseSummary,
                avoidCodenames = visualStore.getSeenCodenames(),
                creatorName = creatorCredit,
                generationIndex = visualStore.getGenerationCount(),
            ).onSuccess { fresh ->
                visualStore.saveBlueprint(fresh)
                activeTheme = fresh.theme
                visualStore.saveSelectedTheme(fresh.theme)
                scifiBlueprint = fresh
                isGeneratingVisual = false
            }.onFailure { err ->
                visualError = err.localizedMessage ?: "Couldn't generate AI visual right now."
                isGeneratingVisual = false
            }
        }
    }

    // Keep blueprint synced with the active rotating cinematic theme on every open/switch
    LaunchedEffect(activeTheme, updateKey) {
        scifiBlueprint = SciFiVisualGenerator.blueprintForTheme(activeTheme, updateKey, creatorCredit)
    }

    var repoDraft by remember { mutableStateOf(state.repoFullName) }
    var repoSearchQuery by remember { mutableStateOf("") }
    LaunchedEffect(state.repoFullName) {
        if (repoDraft.isBlank() && state.repoFullName.isNotBlank()) {
            repoDraft = state.repoFullName
        }
    }
    val matchingRepo = remember(connectedRepos, repoDraft) {
        connectedRepos.firstOrNull { it.fullName.equals(repoDraft.trim(), ignoreCase = true) }
    }

    val frostedCardColor = Color(0xFF0A1120).copy(alpha = activePalette.cardAlpha)
    val frostedBorder = activePalette.primary.copy(alpha = 0.34f)
    val headerTextColor = Color.White
    val headerSubColor = Color.White.copy(alpha = 0.80f)

    Box(modifier = modifier.fillMaxSize()) {
        // Full-screen video-like HD cinematic backdrop driven by today's unique 365-day theme & live update progress
        CinematicFullScreenBackdrop(
            theme = activeTheme,
            progress = liveDownloadProgress,
            customImageFile = activeCustomHdFile,
            videoMood = activeDailyPrompt.atmosphere,
            accentOverride = activePalette.primary,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle vertical scrim so typography stays crisp over both bright and dark HD photography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF040914).copy(alpha = 0.24f),
                            Color(0xFF040914).copy(alpha = 0.14f),
                            Color(0xFF040914).copy(alpha = 0.36f),
                        )
                    )
                ),
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent),
        ) {
            // Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (subTab == 0) "App Updates" else "GitHub Updates",
                            style = MaterialTheme.typography.headlineMedium,
                            color = headerTextColor,
                            fontWeight = FontWeight.Bold,
                        )
                    Text(
                        text = if (subTab == 0) {
                            "Installed APK version, downloads & release notes"
                        } else {
                            "Repo sync, CI workflows, auto-push & build runs"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = headerSubColor,
                    )
                }
                if (gameBuildStatus.isRunning) {
                    TextButton(
                        onClick = { showMiniGame = true },
                        modifier = Modifier.testTag("updater_play_game_button"),
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = activePalette.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Play", color = Color.White)
                    }
                }
                TextButton(
                    onClick = { viewModel.openAiUpdateWindow(forceRegenerate = true) },
                    modifier = Modifier.testTag("open_ai_update_window_button"),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = activePalette.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI View", color = Color.White)
                }
                AvatarActionButton(
                    photoUrl = userPhotoUrl,
                    displayName = userDisplayName,
                    onClick = onOpenSettings,
                )
            }
        }

        // Dedicated segmented switcher: App Updates vs GitHub Updates
        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth(),
            ) {
                SegmentedButton(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("updates_tab_app"),
                ) {
                    Text("App Updates", maxLines = 1)
                }
                SegmentedButton(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("updates_tab_github"),
                ) {
                    Text("GitHub Updates", maxLines = 1)
                }
            }
        }

        // 365-Day Unique HD Cinema Backdrop Control Bar (true unlimited daily themes via Firebase AI Logic)
        item {
            val isGeneratingHd = dailyArtworkState is DailyArtworkUiState.Generating
            val hasTodayHd = DailyHdArtworkEngine.getCachedFile(context, activeDailyPrompt) != null
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF060B17).copy(alpha = 0.64f),
                border = BorderStroke(1.dp, activePalette.primary.copy(alpha = 0.44f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_hd_theme_card"),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = activePalette.primary.copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, activePalette.primary.copy(alpha = 0.60f)),
                        ) {
                            Text(
                                text = activeDailyPrompt.badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = activePalette.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeDailyPrompt.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when (val ds = dailyArtworkState) {
                                    is DailyArtworkUiState.Generating -> "Creating 9:16 HD cinema scene…"
                                    is DailyArtworkUiState.Ready -> "HD cached · Live motion active"
                                    is DailyArtworkUiState.Error -> ds.message
                                    DailyArtworkUiState.Idle -> if (hasTodayHd) "HD cached · Live motion active" else "365 unique daily themes · Tap Create HD"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dailyArtworkState is DailyArtworkUiState.Error) RoseError else Color.White.copy(alpha = 0.76f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = {
                                if (isGeneratingHd) return@Button
                                val promptSnapshot = activeDailyPrompt
                                scope.launch {
                                    dailyArtworkState = DailyArtworkUiState.Generating(promptSnapshot)
                                    val result = DailyHdArtworkEngine.generateAndCache(
                                        context = context,
                                        prompt = promptSnapshot,
                                        forceRegenerate = hasTodayHd,
                                    )
                                    result.onSuccess { file ->
                                        useCustomDailyBackdrop = true
                                        dailyArtworkState = DailyArtworkUiState.Ready(file, promptSnapshot)
                                    }.onFailure { err ->
                                        dailyArtworkState = DailyArtworkUiState.Error(
                                            message = err.localizedMessage ?: "Couldn't create HD scene right now.",
                                            prompt = promptSnapshot,
                                        )
                                    }
                                }
                            },
                            enabled = !isGeneratingHd,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("generate_daily_hd_button"),
                        ) {
                            if (isGeneratingHd) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Creating HD…")
                            } else {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (hasTodayHd) "New HD Look" else "Create HD Scene")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val nextDay = (activeDailyDay % 366) + 1
                                activeDailyDay = nextDay
                                activeTheme = resolveDailyTheme(nextDay).archetype
                                useCustomDailyBackdrop = true
                            },
                            enabled = !isGeneratingHd,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, activePalette.primary.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("next_daily_theme_button"),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Day +1", color = Color.White)
                        }
                    }
                }
            }
        }

        // Quick Style Preset Chips (secondary fallback/preview presets alongside all 365 daily HD scenes)
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cinematic_theme_bar"),
            ) {
                items(InstallTheme.entries, key = { it.name }) { themeItem ->
                    val tp = paletteForTheme(themeItem)
                    val selected = !useCustomDailyBackdrop && themeItem == activeTheme
                    Surface(
                        onClick = {
                            activeTheme = themeItem
                            useCustomDailyBackdrop = false
                            visualStore.saveSelectedTheme(themeItem)
                        },
                        shape = RoundedCornerShape(50),
                        color = if (selected) tp.primary.copy(alpha = 0.28f) else Color(0xFF090F1D).copy(alpha = 0.56f),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 0.9.dp,
                            color = if (selected) tp.primary else Color.White.copy(alpha = 0.24f),
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("theme_chip_${themeItem.name.lowercase()}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) tp.primary else tp.secondary),
                            )
                            Text(
                                text = tp.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Beginner-friendly transient banner
        if (state.actionBanner != null) {
            item {
                val lower = state.actionBanner.lowercase()
                val isErr = "error" in lower || "fail" in lower || "denied" in lower || "403" in lower || "401" in lower || "couldn't" in lower
                AnimatedVisibility(visible = true, enter = fadeIn() + expandVertically()) {
                    BeginnerFeedbackBanner(
                        isError = isErr,
                        rawMessage = state.actionBanner,
                        onAction = { action ->
                            when (action) {
                                GitHubFeedbackAction.FIX_TOKEN -> onOpenGitHubTokens()
                                GitHubFeedbackAction.RETRY -> viewModel.saveAndCheckRepo(repoDraft)
                                GitHubFeedbackAction.PICK_REPO -> subTab = 1
                                GitHubFeedbackAction.OPEN_GITHUB_UPDATES -> subTab = 1
                            }
                        },
                        onDismiss = viewModel::clearBanner,
                    )
                }
            }
        }

        if (subTab == 0) {
            // --- AI-GENERATED PROCEDURAL SCI-FI APP UPDATES & INSTALL VIEW ---
            item {
                SciFiInstallDeck(
                    blueprint = scifiBlueprint,
                    isGeneratingVisual = isGeneratingVisual,
                    visualError = visualError,
                    status = state.status,
                    lastCheckedMs = state.lastCheckedMs,
                    onGenerateNewLook = { synthesizeFreshVisual(forceNew = true) },
                    onNextTheme = {
                        val next = InstallTheme.entries[(activeTheme.ordinal + 1) % InstallTheme.entries.size]
                        activeTheme = next
                        visualStore.saveSelectedTheme(next)
                    },
                    onCheckNow = { viewModel.saveAndCheckRepo(repoDraft) },
                    onDownload = { release -> viewModel.downloadAndPrepareUpdate(context, release) },
                    onCancelDownload = viewModel::cancelDownload,
                    onInstall = { path -> viewModel.installDownloadedApk(context, path) },
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TelemetryTile(
                        label = "INSTALLED",
                        value = "v${BuildConfig.VERSION_NAME}",
                        sub = "Build #${BuildConfig.VERSION_CODE}",
                        accent = CyanSpark,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryTile(
                        label = "LATEST APK",
                        value = state.releases.firstOrNull()?.tagName ?: "None",
                        sub = "${state.releases.size} release(s)",
                        accent = IndigoPrism,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = frostedCardColor,
                    border = BorderStroke(1.dp, frostedBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.AutoMode, contentDescription = null, tint = activePalette.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-check on launch", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("Look for new app versions when Studio opens", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f))
                            }
                            Switch(
                                checked = state.autoCheckEnabled,
                                onCheckedChange = viewModel::toggleAutoCheck,
                                modifier = Modifier.testTag("auto_check_switch"),
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = { viewModel.saveAndCheckRepo(repoDraft) },
                                enabled = repoDraft.isNotBlank() && state.status !is UpdaterStatus.Checking,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("updater_check_button"),
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Check App")
                            }
                            OutlinedButton(
                                onClick = { viewModel.openAiUpdateWindow(forceRegenerate = true) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, activePalette.primary.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("ai_update_studio_button"),
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = activePalette.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI Window", color = Color.White)
                            }
                        }
                        OutlinedButton(
                            onClick = { showShareApp = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, activePalette.secondary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("updater_share_app_button"),
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, tint = activePalette.secondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share App (APK or Link)", color = Color.White)
                        }
                        if (repoDraft.isBlank()) {
                            TextButton(onClick = { subTab = 1 }) {
                                Text("No release repo selected yet → Open GitHub Updates", color = activePalette.secondary)
                            }
                        }
                    }
                }
            }

            item {
                WhatsNewHighlightCard(
                    accentColor = activePalette.primary,
                    cardColor = frostedCardColor,
                    borderColor = frostedBorder,
                    isUnseen = hasUnseenChangelog,
                    onOpenFullChangelog = { showWhatsNew = true },
                )
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (state.releases.isEmpty()) "Release Changelog" else "App Release History (${state.releases.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                    TextButton(
                        onClick = { showWhatsNew = true },
                        modifier = Modifier.testTag("updater_whats_new_header_button"),
                    ) {
                        Text(
                            text = if (hasUnseenChangelog) "What's New •" else "What's New",
                            color = activePalette.secondary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (state.releases.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = frostedCardColor,
                        border = BorderStroke(1.dp, frostedBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Text(
                                text = "How App Updates work",
                                style = MaterialTheme.typography.titleSmall,
                                color = activePalette.primary,
                            )
                            Text(
                                text = "1. Open the GitHub Updates tab above and choose the repository that builds your APK.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f),
                            )
                            Text(
                                text = "2. Whenever a new APK release is published, it shows up right here with release notes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f),
                            )
                            Text(
                                text = "3. Tap Download & Update to install directly on your phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f),
                            )
                        }
                    }
                }
            } else {
                items(state.releases, key = { it.id }) { release ->
                    ReleaseChangelogCard(
                        release = release,
                        isLatest = release.id == state.releases.firstOrNull()?.id,
                        onDownload = { viewModel.downloadAndPrepareUpdate(context, release) },
                    )
                }
            }
        } else {
            // --- GITHUB UPDATES & CI VIEW ---
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TelemetryTile(
                        label = "CONNECTED",
                        value = if (isGitHubConnected) "Active" else "Off",
                        sub = "${connectedRepos.size} repo(s)",
                        accent = if (isGitHubConnected) EmeraldSync else AmberThink,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryTile(
                        label = "CI BUILDS",
                        value = state.workflowRuns.size.toString(),
                        sub = state.workflowRuns.firstOrNull()?.conclusion?.uppercase()
                            ?: state.workflowRuns.firstOrNull()?.status?.uppercase()
                            ?: "Idle",
                        accent = IndigoPrism,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Text(
                            text = "GitHub Source & CI Pipeline",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Pick your repository below to push code updates, add the Android APK auto-build workflow, and monitor GitHub Actions builds.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = repoDraft,
                            onValueChange = { repoDraft = it },
                            label = { Text("Repository (owner/repo)") },
                            placeholder = { Text("username/other-app-repo") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("updater_repo_input"),
                        )

                        Button(
                            onClick = { viewModel.saveAndCheckRepo(repoDraft) },
                            enabled = repoDraft.trim().contains("/") && state.status !is UpdaterStatus.Checking,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("updater_switch_repo_button"),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (repoDraft.trim().equals(state.repoFullName.trim(), ignoreCase = true) && state.repoFullName.isNotBlank()) {
                                    "Check Current Repo"
                                } else {
                                    "Switch to This Repo"
                                }
                            )
                        }

                        if (connectedRepos.isNotEmpty()) {
                            OutlinedTextField(
                                value = repoSearchQuery,
                                onValueChange = { repoSearchQuery = it },
                                placeholder = { Text("Filter all ${connectedRepos.size} connected repos…") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("updater_repo_search_input"),
                            )
                            val filteredRepos = remember(connectedRepos, repoSearchQuery) {
                                val q = repoSearchQuery.trim()
                                if (q.isEmpty()) connectedRepos
                                else connectedRepos.filter {
                                    it.fullName.contains(q, ignoreCase = true) ||
                                        it.name.contains(q, ignoreCase = true)
                                }
                            }
                            if (filteredRepos.isEmpty()) {
                                Text(
                                    text = "No repos match \"$repoSearchQuery\". Type owner/repo above to switch manually.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                ) {
                                    filteredRepos.forEach { repo ->
                                        FilterChip(
                                            selected = repoDraft.equals(repo.fullName, ignoreCase = true),
                                            onClick = {
                                                repoDraft = repo.fullName
                                                viewModel.saveAndCheckRepo(repo.fullName)
                                            },
                                            label = { Text(repo.name, maxLines = 1) },
                                        )
                                    }
                                }
                            }
                        }

                        if (state.latestRepoCommitSha != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (state.hasNewRepoChanges) {
                                    EmeraldSync.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (state.hasNewRepoChanges) EmeraldSync.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    Text(
                                        text = if (state.hasNewRepoChanges) {
                                            "NEW REPO CHANGES DETECTED"
                                        } else {
                                            "REPO MATCHES LAST BUILD"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (state.hasNewRepoChanges) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = buildString {
                                            append("Latest: ${state.latestRepoCommitSha.take(7)}")
                                            if (!state.latestRepoCommitMessage.isNullOrBlank()) {
                                                append(" · ${state.latestRepoCommitMessage}")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (state.lastBuiltCommitSha != null) {
                                        Text(
                                            text = "Last built: ${state.lastBuiltCommitSha.take(7)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Target Platform",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                BuildTargetPlatform.entries.forEachIndexed { index, platform ->
                                    val selected = state.selectedBuildPlatform == platform
                                    SegmentedButton(
                                        selected = selected,
                                        onClick = { viewModel.selectBuildPlatform(platform) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = BuildTargetPlatform.entries.size,
                                        ),
                                        label = {
                                            Text(
                                                text = platform.shortLabel,
                                                maxLines = 1,
                                            )
                                        },
                                        modifier = Modifier.testTag("build_platform_${platform.name.lowercase()}"),
                                    )
                                }
                            }
                            Text(
                                text = when (state.selectedBuildPlatform) {
                                    BuildTargetPlatform.ANDROID ->
                                        "GitHub Actions (ubuntu-latest) · Builds .apk · Uses android-release.yml"
                                    BuildTargetPlatform.IOS ->
                                        "GitHub Actions (macos-latest) · Builds unsigned .ipa · Requires Xcode, Flutter, or Capacitor ios/ folder"
                                    BuildTargetPlatform.BOTH ->
                                        "GitHub Actions (ubuntu + macos) · Builds .apk & unsigned .ipa in parallel · Uses mobile-release.yml"
                                },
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
                                    val target = matchingRepo
                                    if (target != null) {
                                        viewModel.pushAutoUpdate(
                                            repo = target,
                                            branch = target.defaultBranch,
                                            force = false,
                                            platform = state.selectedBuildPlatform,
                                        )
                                    } else {
                                        viewModel.saveAndCheckRepo(repoDraft)
                                    }
                                },
                                enabled = !state.isAutoUpdateDispatching && (matchingRepo != null || repoDraft.isNotBlank()),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("push_auto_update_button"),
                            ) {
                                if (state.isAutoUpdateDispatching) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Starting…")
                                } else {
                                    Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        when {
                                            matchingRepo == null -> "Sync Repo"
                                            state.hasNewRepoChanges -> "${state.selectedBuildPlatform.buildActionLabel} (New)"
                                            else -> state.selectedBuildPlatform.buildActionLabel
                                        }
                                    )
                                }
                            }
                            if (isGitHubConnected && matchingRepo != null) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.pushAutoReleaseWorkflow(
                                            repo = matchingRepo,
                                            branch = matchingRepo.defaultBranch,
                                            platform = state.selectedBuildPlatform,
                                        )
                                    },
                                    enabled = !state.isWorkflowPushing,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("push_workflow_button"),
                                ) {
                                    if (state.isWorkflowPushing) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                    } else {
                                        Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add ${state.selectedBuildPlatform.shortLabel} CI")
                                    }
                                }
                            }
                        }

                        if (matchingRepo != null && state.latestRepoCommitSha != null && !state.hasNewRepoChanges) {
                            TextButton(
                                onClick = {
                                    viewModel.pushAutoUpdate(
                                        repo = matchingRepo,
                                        branch = matchingRepo.defaultBranch,
                                        force = true,
                                        platform = state.selectedBuildPlatform,
                                    )
                                },
                                enabled = !state.isAutoUpdateDispatching,
                            ) {
                                Text("No new commits detected — Force ${state.selectedBuildPlatform.buildActionLabel} anyway")
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = EmeraldSync, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-push file changes", style = MaterialTheme.typography.titleSmall)
                                Text("Commit & trigger CI build on save for linked projects", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = state.autoPushEnabled,
                                onCheckedChange = viewModel::toggleAutoPush,
                                modifier = Modifier.testTag("auto_push_switch"),
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Recent GitHub Actions Builds",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { viewModel.saveAndCheckRepo(repoDraft) }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Refresh")
                    }
                }
            }

            if (state.workflowRuns.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Text(
                                text = "No GitHub CI builds yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Choose Android, iOS, or Both above and tap 'Add CI' to set up automatic APK/IPA builds on GitHub Actions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!isGitHubConnected) {
                                TextButton(onClick = onOpenGitHubTokens) {
                                    Text("Connect GitHub Token →")
                                }
                            }
                        }
                    }
                }
            } else {
                items(state.workflowRuns.take(8), key = { it.id }) { run ->
                    WorkflowRunCard(run)
                }
            }
        }
    }
    }

    if (state.showAiUpdateWindow) {
        AiUpdateExperienceDialog(
            state = state,
            matchingRepo = matchingRepo,
            onRegenerate = { viewModel.regenerateAiUpdateExperience() },
            onPushAutoUpdate = { repo, exp ->
                viewModel.pushAutoUpdate(repo, repo.defaultBranch, exp)
            },
            onInstall = { path -> viewModel.installDownloadedApk(context, path) },
            onDismiss = viewModel::closeAiUpdateWindow,
            initialTheme = activeTheme,
        )
    }

    if (showMiniGame) {
        BuildWaitMiniGameSheet(
            buildStatus = gameBuildStatus,
            onDismiss = { showMiniGame = false },
        )
    }

    if (showWhatsNew) {
        WhatsNewChangelogSheet(
            onDismiss = {
                showWhatsNew = false
                hasUnseenChangelog = false
            },
        )
    }

    if (showShareApp) {
        ShareAppSheet(
            repoFullName = state.repoFullName,
            onDismiss = { showShareApp = false },
        )
    }
}

@Composable
private fun UpdaterHeroCard(
    status: UpdaterStatus,
    lastCheckedMs: Long,
    onCheckNow: () -> Unit,
    onDownload: (GitHubRelease) -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: (String) -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "updater_orb")
    val sweepAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sweep",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    val accentColor = when (status) {
        is UpdaterStatus.Checking -> CyanSpark
        is UpdaterStatus.UpToDate -> EmeraldSync
        is UpdaterStatus.UpdateAvailable -> CyanSpark
        is UpdaterStatus.Downloading -> IndigoPrism
        is UpdaterStatus.ReadyToInstall -> EmeraldSync
        is UpdaterStatus.Error -> RoseError
        UpdaterStatus.Idle -> IndigoPrism
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(300f, 80f),
                        radius = 520f,
                    )
                )
                .padding(20.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Animated Radar / Status Orb
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(116.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 5.dp.toPx()
                        val pad = 8.dp.toPx()
                        val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                        drawCircle(
                            color = accentColor.copy(alpha = 0.15f),
                            radius = (size.minDimension / 2f) * (if (status is UpdaterStatus.Checking) pulse else 1f),
                        )
                        drawArc(
                            color = accentColor.copy(alpha = 0.25f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                        when (status) {
                            is UpdaterStatus.Checking -> {
                                drawArc(
                                    color = accentColor,
                                    startAngle = sweepAngle,
                                    sweepAngle = 95f,
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                )
                            }
                            is UpdaterStatus.Downloading -> {
                                drawArc(
                                    color = accentColor,
                                    startAngle = -90f,
                                    sweepAngle = status.progress * 360f,
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = arcSize,
                                    style = Stroke(width = strokeW + 1.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }
                            else -> Unit
                        }
                    }

                    AnimatedContent(
                        targetState = status::class,
                        transitionSpec = {
                            (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn())
                                .togetherWith(scaleOut() + fadeOut())
                        },
                        label = "orb_icon",
                    ) { _ ->
                        val icon = when (status) {
                            is UpdaterStatus.UpToDate -> Icons.Outlined.CheckCircle
                            is UpdaterStatus.UpdateAvailable -> Icons.Outlined.RocketLaunch
                            is UpdaterStatus.Downloading -> Icons.Outlined.CloudDownload
                            is UpdaterStatus.ReadyToInstall -> Icons.Outlined.InstallMobile
                            is UpdaterStatus.Error -> Icons.Outlined.ErrorOutline
                            else -> Icons.Outlined.SystemUpdate
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(66.dp)
                                .graphicsLayer {
                                    val s = if (status is UpdaterStatus.UpdateAvailable) pulse else 1f
                                    scaleX = s
                                    scaleY = s
                                }
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.18f)),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                AnimatedContent(
                    targetState = status,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                    label = "status_copy",
                ) { st ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        when (st) {
                            UpdaterStatus.Idle -> {
                                Text("Ready to check", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "Connect your GitHub repository below to track auto-built APKs.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            UpdaterStatus.Checking -> {
                                Text("Scanning GitHub Releases…", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "Checking latest tag, APK asset & Actions CI status",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            is UpdaterStatus.UpToDate -> {
                                Text("You're up to date", style = MaterialTheme.typography.titleLarge, color = EmeraldSync)
                                Text(
                                    text = if (st.latestTag != null) "Installed v${BuildConfig.VERSION_NAME} · Latest ${st.latestTag}"
                                    else "Installed v${BuildConfig.VERSION_NAME} · No releases published yet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            is UpdaterStatus.UpdateAvailable -> {
                                Text("Update available: ${st.release.tagName}", style = MaterialTheme.typography.titleLarge, color = CyanSpark)
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME} → ${st.release.tagName}" +
                                        (st.apkAsset?.let { " · ${formatBytes(it.size)}" } ?: " · No APK asset"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = { onDownload(st.release) },
                                    enabled = st.apkAsset != null,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("download_update_button"),
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Download & Update")
                                }
                            }
                            is UpdaterStatus.Downloading -> {
                                val animatedProgress by animateFloatAsState(
                                    targetValue = st.progress,
                                    animationSpec = spring(stiffness = Spring.StiffnessLow),
                                    label = "dl_progress",
                                )
                                Text("Downloading ${st.release.tagName}…", style = MaterialTheme.typography.titleMedium)
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    color = IndigoPrism,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                )
                                Text(
                                    text = "${formatBytes(st.bytesDownloaded)} / ${formatBytes(st.totalBytes)} · ${formatBytes(st.speedBytesPerSec)}/s · ${(st.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(onClick = onCancelDownload) { Text("Cancel") }
                            }
                            is UpdaterStatus.ReadyToInstall -> {
                                Text("Ready to install ${st.release.tagName}", style = MaterialTheme.typography.titleLarge, color = EmeraldSync)
                                Text(
                                    text = "Verified APK downloaded to cache. Android will ask to confirm installation.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = { onInstall(st.apkFilePath) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("install_update_button"),
                                ) {
                                    Icon(Icons.Outlined.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Install Update")
                                }
                            }
                            is UpdaterStatus.Error -> {
                                Text("Couldn't check updates", style = MaterialTheme.typography.titleMedium, color = RoseError)
                                Text(
                                    text = st.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                TextButton(onClick = onCheckNow) { Text("Retry") }
                            }
                        }
                    }
                }

                if (lastCheckedMs > 0L) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Last checked ${formatTimestamp(lastCheckedMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A1120).copy(alpha = 0.68f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.36f)),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WorkflowRunCard(run: GitHubWorkflowRun) {
    val (tint, label) = when {
        run.status == "in_progress" || run.status == "queued" -> AmberThink to run.status.replace('_', ' ').uppercase()
        run.conclusion == "success" -> EmeraldSync to "PASSED"
        run.conclusion == "failure" -> RoseError to "FAILED"
        else -> MaterialTheme.colorScheme.onSurfaceVariant to (run.conclusion ?: run.status).uppercase()
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A1120).copy(alpha = 0.68f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.32f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            Icon(Icons.Outlined.PlayCircle, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = run.headCommit?.message?.lineSequence()?.firstOrNull() ?: (run.name ?: "Workflow #${run.runNumber}"),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Run #${run.runNumber} · ${run.headBranch.orEmpty()} · ${run.headSha?.take(7).orEmpty()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
            Surface(shape = RoundedCornerShape(6.dp), color = tint.copy(alpha = 0.16f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = tint,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun ReleaseChangelogCard(
    release: GitHubRelease,
    isLatest: Boolean,
    onDownload: () -> Unit,
) {
    var expanded by remember { mutableStateOf(isLatest) }
    val apk = release.apkAsset()
    val ipa = release.iosAsset()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0A1120).copy(alpha = 0.70f),
        border = BorderStroke(
            1.dp,
            if (isLatest) MaterialTheme.colorScheme.primary.copy(alpha = 0.60f)
            else Color.White.copy(alpha = 0.22f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.NewReleases,
                    contentDescription = null,
                    tint = if (isLatest) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = release.tagName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        if (isLatest) {
                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(
                                    text = "LATEST",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            release.publishedAt?.take(10)?.let { append(it) }
                            apk?.let {
                                if (isNotEmpty()) append(" · ")
                                append("${formatBytes(it.size)} · ${it.downloadCount} downloads")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse changelog" else "Expand changelog",
                    tint = Color.White.copy(alpha = 0.75f),
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy)) + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    val notes = release.body?.trim().orEmpty()
                    if (notes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(10.dp),
                            ) {
                                notes.lines().forEach { line ->
                                    val clean = line.trim()
                                    if (clean.isNotEmpty()) {
                                        Text(
                                            text = clean.removePrefix("## ").removePrefix("### "),
                                            style = if (clean.startsWith("#")) MaterialTheme.typography.titleSmall
                                            else MaterialTheme.typography.bodySmall,
                                            color = if (clean.startsWith("#")) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "No changelog notes included in this release.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (apk != null) {
                        OutlinedButton(
                            onClick = onDownload,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download ${apk.name}")
                        }
                    }
                    if (ipa != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "iOS IPA available on GitHub Release: ${ipa.name} (${formatBytes(ipa.size)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
        else -> "$bytes B"
    }
}

private fun formatTimestamp(epochMs: Long): String {
    return SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(epochMs))
}
