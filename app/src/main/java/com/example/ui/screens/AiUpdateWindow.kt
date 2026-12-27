package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.example.ui.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import com.example.ui.icons.outlined.CloudUpload
import com.example.ui.icons.outlined.ErrorOutline
import com.example.ui.icons.outlined.InstallMobile
import com.example.ui.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import com.example.ui.icons.outlined.RocketLaunch
import com.example.ui.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.core.InstallTheme
import com.example.data.model.AiUpdateExperience
import com.example.data.model.AiUpdateGenState
import com.example.data.model.GitHubRepo
import com.example.data.model.UpdateVisualStyle
import com.example.data.model.UpdaterStatus
import com.example.data.model.UpdaterUiState
import com.example.ui.components.CinematicFullScreenBackdrop
import com.example.ui.components.CinematicHeroStage
import com.example.ui.components.OrbitPulseBadge
import com.example.ui.components.paletteForTheme
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.EmeraldSync
import com.example.ui.theme.IndigoPrism
import com.example.ui.theme.RoseError
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun AiUpdateExperienceDialog(
    state: UpdaterUiState,
    matchingRepo: GitHubRepo?,
    onRegenerate: () -> Unit,
    onPushAutoUpdate: (GitHubRepo, AiUpdateExperience?) -> Unit,
    onInstall: (String) -> Unit,
    onDismiss: () -> Unit,
    initialTheme: InstallTheme? = null,
) {
    val experience = (state.aiUpdateState as? AiUpdateGenState.Ready)?.experience
    var activeTheme by remember(initialTheme) {
        mutableStateOf(
            initialTheme ?: InstallTheme.entries[((experience?.seedId?.hashCode() ?: 0) and 0x7FFFFFFF) % InstallTheme.entries.size]
        )
    }
    val palette = paletteForTheme(activeTheme)
    val primaryAccent = palette.primary
    val secondaryAccent = palette.secondary

    fun spinNextSceneAndRegenerate() {
        activeTheme = InstallTheme.entries[(activeTheme.ordinal + 1) % InstallTheme.entries.size]
        onRegenerate()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.topColor),
        ) {
            // Full-screen animated cinematic scene spanning edge-to-edge behind the modal
            CinematicFullScreenBackdrop(
                theme = activeTheme,
                modifier = Modifier.fillMaxSize(),
            )

            // Softened contrast scrim so full-screen motion art shines vibrantly
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF040914).copy(alpha = if (palette.isLightSky) 0.34f else 0.18f),
                                Color(0xFF040914).copy(alpha = if (palette.isLightSky) 0.44f else 0.34f),
                                Color(0xFF040914).copy(alpha = 0.72f),
                            )
                        )
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                // Top window bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OrbitPulseBadge(
                        label = when {
                            state.isAutoUpdateDispatching -> "PUSHING AUTO-UPDATE"
                            state.status is UpdaterStatus.Downloading -> "UPDATING LIVE"
                            state.status is UpdaterStatus.ReadyToInstall -> "READY TO INSTALL"
                            else -> palette.shortLabel.uppercase() + " SCENE"
                        },
                        accent = primaryAccent,
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = { spinNextSceneAndRegenerate() },
                        enabled = state.aiUpdateState !is AiUpdateGenState.Generating,
                        modifier = Modifier.testTag("regenerate_ai_update_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Switch to next cinematic scene",
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_ai_update_window_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close update window",
                            tint = Color.White,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    // Unique animated centerpiece hero for the active cinematic scene
                    CinematicHeroStage(
                        theme = activeTheme,
                        progress = (state.status as? UpdaterStatus.Downloading)?.progress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp),
                    )

                    // Live download / CI status card
                    LiveUpdateProgressPanel(
                        status = state.status,
                        isDispatching = state.isAutoUpdateDispatching,
                        accent = primaryAccent,
                        onInstall = onInstall,
                    )

                    // Unique AI-generated release presentation
                    AnimatedContent(
                        targetState = state.aiUpdateState,
                        transitionSpec = { fadeIn(tween(280)) togetherWith fadeOut(tween(180)) },
                        label = "ai_update_gen_content",
                    ) { genState ->
                        when (genState) {
                            AiUpdateGenState.Idle,
                            AiUpdateGenState.Generating -> {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(28.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            color = primaryAccent,
                                            strokeWidth = 3.dp,
                                            modifier = Modifier.size(38.dp),
                                        )
                                        Text(
                                            text = "Crafting a unique update screen…",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text(
                                            text = "Gemini is inventing a one-of-a-kind codename, color mood, geometry, and release story for this update.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }

                            is AiUpdateGenState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, RoseError.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(18.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = RoseError)
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "AI Update Screen Unavailable",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                            )
                                        }
                                        Text(
                                            text = genState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                        OutlinedButton(onClick = onRegenerate) {
                                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Retry AI Generation")
                                        }
                                    }
                                }
                            }

                            is AiUpdateGenState.Ready -> {
                                val exp = genState.experience
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    // Hero AI Codename Banner
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = primaryAccent.copy(alpha = 0.18f),
                                                border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.5f)),
                                            ) {
                                                Text(
                                                    text = "${exp.targetVersion} · ${exp.moodTheme.name}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = primaryAccent,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = secondaryAccent.copy(alpha = 0.18f),
                                            ) {
                                                Text(
                                                    text = "SEED ${exp.seedId}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = secondaryAccent,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                        }

                                        Text(
                                            text = exp.codename,
                                            style = MaterialTheme.typography.displaySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = exp.headline,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = primaryAccent,
                                        )
                                        Text(
                                            text = exp.storySummary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.84f),
                                        )
                                    }

                                    // Highlights card
                                    if (exp.highlights.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f),
                                            border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.padding(16.dp),
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Verified,
                                                        contentDescription = null,
                                                        tint = primaryAccent,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = "What's New in This Drop",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                                exp.highlights.forEach { bullet ->
                                                    Row(
                                                        verticalAlignment = Alignment.Top,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .padding(top = 6.dp)
                                                                .size(7.dp)
                                                                .clip(CircleShape)
                                                                .background(secondaryAccent),
                                                        )
                                                        Text(
                                                            text = bullet,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Pro tip card
                                    if (exp.proTip.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = secondaryAccent.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, secondaryAccent.copy(alpha = 0.38f)),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.padding(14.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Lightbulb,
                                                    contentDescription = null,
                                                    tint = secondaryAccent,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = "Pro Tip",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = secondaryAccent,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                    Text(
                                                        text = exp.proTip,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Generated uniquely by ${exp.modelUsed} · Style: ${exp.visualStyle.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Bottom action row
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.status is UpdaterStatus.ReadyToInstall) {
                        Button(
                            onClick = { onInstall(state.status.apkFilePath) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSync),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("ai_window_install_button"),
                        ) {
                            Icon(Icons.Outlined.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Install ${state.status.release.tagName}", style = MaterialTheme.typography.titleMedium)
                        }
                    } else if (matchingRepo != null) {
                        Button(
                            onClick = { onPushAutoUpdate(matchingRepo, experience) },
                            enabled = !state.isAutoUpdateDispatching,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("ai_window_push_auto_update_button"),
                        ) {
                            if (state.isAutoUpdateDispatching) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text("Dispatching Auto-Update…")
                            } else {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (experience != null) "Push Auto-Update (${experience.codename})" else "Push Auto-Update to GitHub",
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(
                            onClick = { spinNextSceneAndRegenerate() },
                            enabled = state.aiUpdateState !is AiUpdateGenState.Generating,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.65f)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Spin New Look", color = Color.White)
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Done", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveUpdateProgressPanel(
    status: UpdaterStatus,
    isDispatching: Boolean,
    accent: Color,
    onInstall: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            when {
                isDispatching -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = accent, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        Text("Sending auto-update build to GitHub Actions…", style = MaterialTheme.typography.titleSmall)
                    }
                    LinearProgressIndicator(
                        color = accent,
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                    )
                }
                status is UpdaterStatus.Downloading -> {
                    val prog by animateFloatAsState(
                        targetValue = status.progress,
                        animationSpec = spring(stiffness = Spring.StiffnessLow),
                        label = "ai_win_dl",
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.RocketLaunch, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Downloading ${status.release.tagName} · ${(status.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { prog },
                        color = accent,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    )
                }
                status is UpdaterStatus.ReadyToInstall -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.InstallMobile, contentDescription = null, tint = EmeraldSync, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${status.release.tagName} downloaded and ready to install",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldSync,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onInstall(status.apkFilePath) }) {
                            Text("Install")
                        }
                    }
                }
                status is UpdaterStatus.UpdateAvailable -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.RocketLaunch, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "New version ready: ${status.release.tagName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Live AI Update Preview — unique on every launch",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProceduralUpdateCanvas(
    style: UpdateVisualStyle,
    primary: Color,
    secondary: Color,
    seed: Int,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "ai_update_canvas")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "canvas_phase",
    )
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "canvas_drift",
    )

    val starPoints = remember(seed) {
        val rng = Random(seed)
        List(22) { Offset(rng.nextFloat(), rng.nextFloat()) }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val angleRad = phase * 2f * PI.toFloat()

        // Base ambient glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(w * (0.3f + 0.4f * drift), h * 0.24f),
                radius = size.minDimension * 0.72f,
            ),
            radius = size.minDimension * 0.72f,
            center = Offset(w * (0.3f + 0.4f * drift), h * 0.24f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(w * (0.7f - 0.35f * drift), h * 0.62f),
                radius = size.minDimension * 0.68f,
            ),
            radius = size.minDimension * 0.68f,
            center = Offset(w * (0.7f - 0.35f * drift), h * 0.62f),
        )

        when (style) {
            UpdateVisualStyle.ORBITAL -> {
                val center = Offset(w * 0.5f, h * 0.36f)
                for (i in 1..4) {
                    val r = size.minDimension * (0.14f + i * 0.095f)
                    drawCircle(
                        color = (if (i % 2 == 0) secondary else primary).copy(alpha = 0.20f),
                        radius = r,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    val speed = if (i % 2 == 0) -1f else 1f
                    drawArc(
                        color = (if (i % 2 == 0) secondary else primary).copy(alpha = 0.65f),
                        startAngle = (phase * 360f * speed) + i * 55f,
                        sweepAngle = 60f + i * 12f,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            UpdateVisualStyle.WAVEFORM -> {
                for (band in 0..3) {
                    val path = Path()
                    val baseY = h * (0.20f + band * 0.14f)
                    val amp = 26.dp.toPx() + band * 7.dp.toPx()
                    val step = 18f
                    var x = 0f
                    while (x <= w + step) {
                        val y = baseY + sin((x / w) * 2.5f * PI + angleRad + band * 1.1f).toFloat() * amp
                        if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                        x += step
                    }
                    drawPath(
                        path = path,
                        color = (if (band % 2 == 0) primary else secondary).copy(alpha = 0.35f + band * 0.05f),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            UpdateVisualStyle.CONSTELLATION -> {
                val mapped = starPoints.mapIndexed { idx, pt ->
                    val dx = sin(angleRad + idx * 0.7f) * 14f
                    val dy = cos(angleRad + idx * 0.9f) * 14f
                    Offset(pt.x * w + dx, pt.y * h * 0.75f + dy)
                }
                for (i in mapped.indices) {
                    for (j in i + 1 until mapped.size) {
                        val a = mapped[i]
                        val b = mapped[j]
                        val distSq = (a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y)
                        val maxDist = size.minDimension * 0.34f
                        if (distSq < maxDist * maxDist) {
                            drawLine(
                                color = primary.copy(alpha = 0.18f),
                                start = a,
                                end = b,
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                    }
                    drawCircle(
                        color = (if (i % 2 == 0) primary else secondary).copy(alpha = 0.75f),
                        radius = (if (i % 3 == 0) 4.dp else 2.5.dp).toPx(),
                        center = mapped[i],
                    )
                }
            }

            UpdateVisualStyle.PRISM_SHARDS -> {
                val center = Offset(w * 0.5f, h * 0.34f)
                for (i in 0 until 7) {
                    val a = angleRad + i * (2f * PI.toFloat() / 7f)
                    val len = size.minDimension * (0.25f + (i % 3) * 0.11f)
                    val p1 = Offset(center.x + cos(a) * len, center.y + sin(a) * len)
                    val p2 = Offset(center.x + cos(a + 0.38f) * (len * 0.65f), center.y + sin(a + 0.38f) * (len * 0.65f))
                    val path = Path().apply {
                        moveTo(center.x, center.y)
                        lineTo(p1.x, p1.y)
                        lineTo(p2.x, p2.y)
                        close()
                    }
                    drawPath(
                        path = path,
                        color = (if (i % 2 == 0) primary else secondary).copy(alpha = 0.15f + 0.08f * drift),
                    )
                    drawPath(
                        path = path,
                        color = (if (i % 2 == 0) primary else secondary).copy(alpha = 0.45f),
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                }
            }
        }
    }
}

private fun parseSafeColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(android.graphics.Color.parseColor(hex.trim()))
    } catch (_: IllegalArgumentException) {
        fallback
    }
}
