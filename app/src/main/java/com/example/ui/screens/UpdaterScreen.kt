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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.model.GitHubRelease
import com.example.data.model.GitHubRepo
import com.example.data.model.GitHubWorkflowRun
import com.example.data.model.UpdaterStatus
import com.example.data.model.UpdaterUiState
import com.example.ui.components.AvatarActionButton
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var repoDraft by remember(state.repoFullName) { mutableStateOf(state.repoFullName) }
    val matchingRepo = remember(connectedRepos, repoDraft) {
        connectedRepos.firstOrNull { it.fullName.equals(repoDraft.trim(), ignoreCase = true) }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Updates & CI",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "GitHub Actions auto-build · Live changelog",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = { viewModel.openAiUpdateWindow(forceRegenerate = true) },
                    modifier = Modifier.testTag("open_ai_update_window_button"),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI View")
                }
                AvatarActionButton(
                    photoUrl = userPhotoUrl,
                    displayName = userDisplayName,
                    onClick = onOpenSettings,
                )
            }
        }

        // Animated Hero Status Orb Card
        item {
            UpdaterHeroCard(
                status = state.status,
                lastCheckedMs = state.lastCheckedMs,
                onCheckNow = { viewModel.saveAndCheckRepo(repoDraft) },
                onDownload = { release -> viewModel.downloadAndPrepareUpdate(context, release) },
                onCancelDownload = viewModel::cancelDownload,
                onInstall = { path -> viewModel.installDownloadedApk(context, path) },
            )
        }

        // Transient notice banner
        if (state.actionBanner != null) {
            item {
                AnimatedVisibility(visible = true, enter = fadeIn() + expandVertically()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = state.actionBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = viewModel::clearBanner) {
                                Text("OK")
                            }
                        }
                    }
                }
            }
        }

        // Meaningful Build Telemetry Grid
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
                    label = "RELEASES",
                    value = state.releases.size.toString(),
                    sub = state.releases.firstOrNull()?.tagName ?: "None yet",
                    accent = IndigoPrism,
                    modifier = Modifier.weight(1f),
                )
                TelemetryTile(
                    label = "CI RUNS",
                    value = state.workflowRuns.size.toString(),
                    sub = state.workflowRuns.firstOrNull()?.conclusion?.uppercase()
                        ?: state.workflowRuns.firstOrNull()?.status?.uppercase()
                        ?: "Idle",
                    accent = EmeraldSync,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Update Source & Automation Controls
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
                        text = "GitHub Release Source",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    OutlinedTextField(
                        value = repoDraft,
                        onValueChange = {
                            repoDraft = it
                            viewModel.updateRepoInput(it)
                        },
                        label = { Text("Repository (owner/repo)") },
                        placeholder = { Text("username/studio-mobile") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("updater_repo_input"),
                    )

                    if (connectedRepos.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                        ) {
                            connectedRepos.take(12).forEach { repo ->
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
                            Text("Check Now")
                        }
                        if (isGitHubConnected && matchingRepo != null) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.pushAutoReleaseWorkflow(matchingRepo, matchingRepo.defaultBranch)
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
                                    Text("Add CI")
                                }
                            }
                        }
                    }

                    // Direct Push Auto-Update + Separate Unique AI Update Window trigger
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = {
                                val target = matchingRepo
                                if (target != null) {
                                    viewModel.pushAutoUpdate(target, target.defaultBranch)
                                } else {
                                    viewModel.openAiUpdateWindow(forceRegenerate = true)
                                }
                            },
                            enabled = !state.isAutoUpdateDispatching,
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
                                Text("Pushing…")
                            } else {
                                Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (matchingRepo != null) "Push Auto-Update" else "Preview AI Update")
                            }
                        }
                        OutlinedButton(
                            onClick = { viewModel.openAiUpdateWindow(forceRegenerate = true) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("ai_update_studio_button"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI Window")
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.AutoMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-check on launch", style = MaterialTheme.typography.titleSmall)
                            Text("Check GitHub Releases when app opens", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.autoCheckEnabled,
                            onCheckedChange = viewModel::toggleAutoCheck,
                            modifier = Modifier.testTag("auto_check_switch"),
                        )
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

        // GitHub Actions Recent Runs
        if (state.workflowRuns.isNotEmpty()) {
            item {
                Text(
                    text = "Recent GitHub Actions Builds",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            items(state.workflowRuns.take(4), key = { it.id }) { run ->
                WorkflowRunCard(run)
            }
        }

        // Release History & Changelog Timeline
        item {
            Text(
                text = if (state.releases.isEmpty()) "Release Changelog" else "Release History & Changelog (${state.releases.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        if (state.releases.isEmpty()) {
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
                            text = "How auto-updates work",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "1. Push this project to your GitHub repo (includes .github/workflows/android-release.yml).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "2. Every push to main automatically builds a new APK and publishes a GitHub Release with commit changelog.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "3. Open this Updates tab to view changes, download the APK with live progress, and install.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Run #${run.runNumber} · ${run.headBranch.orEmpty()} · ${run.headSha?.take(7).orEmpty()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (isLatest) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant,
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
                    tint = if (isLatest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                            color = MaterialTheme.colorScheme.onSurface,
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse changelog" else "Expand changelog",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
