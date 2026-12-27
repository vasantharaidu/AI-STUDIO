package com.example.ui.components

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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.example.ui.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import com.example.ui.icons.outlined.CloudDownload
import com.example.ui.icons.outlined.Download
import com.example.ui.icons.outlined.ErrorOutline
import com.example.ui.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Refresh
import com.example.ui.icons.outlined.RocketLaunch
import com.example.ui.icons.outlined.Schedule
import com.example.ui.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.InstallTheme
import com.example.core.SciFiCoreEmblem
import com.example.core.SciFiFieldLayer
import com.example.core.SciFiHudFrame
import com.example.core.SciFiVisualBlueprint
import com.example.data.model.GitHubRelease
import com.example.data.model.UpdaterStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SciFiInstallDeck(
    blueprint: SciFiVisualBlueprint,
    isGeneratingVisual: Boolean,
    visualError: String?,
    status: UpdaterStatus,
    lastCheckedMs: Long,
    onGenerateNewLook: () -> Unit,
    onCheckNow: () -> Unit,
    onDownload: (GitHubRelease) -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: (String) -> Unit,
    modifier: Modifier = Modifier,
    onNextTheme: (() -> Unit)? = null,
) {
    val palette = paletteForTheme(blueprint.theme)
    val primary = palette.primary
    val secondary = palette.secondary
    val tertiary = palette.tertiary
    val glassBg = Color(0xFF070C18).copy(alpha = if (palette.isLightSky) 0.50f else 0.42f)

    val basePeriod = (3600f / blueprint.speedMultiplier).toInt().coerceIn(1800, 6200)
    val infinite = rememberInfiniteTransition(label = "scifi_bp_${blueprint.seedId}")
    val pulseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (basePeriod * 0.62f).toInt().coerceAtLeast(1200), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bp_pulse",
    )

    val statusColor = when (status) {
        is UpdaterStatus.Error -> Color(0xFFFF5C7A)
        is UpdaterStatus.Downloading -> secondary
        else -> primary
    }
    val statusBadge = when (status) {
        UpdaterStatus.Idle -> "STANDBY"
        UpdaterStatus.Checking -> "SCANNING"
        is UpdaterStatus.UpToDate -> "OPTIMAL"
        is UpdaterStatus.UpdateAvailable -> "UPDATE READY"
        is UpdaterStatus.Downloading -> "SYNC ${(status.progress * 100).toInt()}%"
        is UpdaterStatus.ReadyToInstall -> "ARMED // INSTALL"
        is UpdaterStatus.Error -> "SIGNAL LOST"
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = glassBg,
        border = BorderStroke(1.3.dp, statusColor.copy(alpha = 0.68f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("scifi_install_deck"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.12f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.40f),
                        )
                    )
                ),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawHudFrameOverlay(
                    style = blueprint.hudFrame,
                    color = primary.copy(alpha = 0.72f),
                    secondary = secondary.copy(alpha = 0.45f),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                // Top HUD Strip: Scene Code + Status Pill + Preview Theme + AI Generate
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = primary.copy(alpha = 0.22f),
                        border = BorderStroke(0.8.dp, primary.copy(alpha = 0.58f)),
                    ) {
                        Text(
                            text = blueprint.codeTag,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.8.sp,
                                fontSize = 10.sp,
                            ),
                            color = primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusColor.copy(alpha = 0.24f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .graphicsLayer { alpha = 0.55f + 0.45f * pulseState.value }
                                    .clip(CircleShape)
                                    .background(statusColor),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = statusBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                ),
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (onNextTheme != null) {
                        TextButton(
                            onClick = onNextTheme,
                            modifier = Modifier.testTag("scifi_next_scene_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Preview Theme",
                                tint = secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Preview",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    IconButton(
                        onClick = onGenerateNewLook,
                        enabled = !isGeneratingVisual,
                        modifier = Modifier.testTag("scifi_generate_new_look_button"),
                    ) {
                        if (isGeneratingVisual) {
                            CircularProgressIndicator(
                                color = primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Generate fresh AI sci-fi visual",
                                tint = primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Framed unobstructed showcase of the animated 3-layer high-resolution artwork
                AnimatedContent(
                    targetState = blueprint.theme,
                    transitionSpec = {
                        (fadeIn(tween(320)) + scaleIn(initialScale = 0.96f))
                            .togetherWith(fadeOut(tween(180)) + scaleOut(targetScale = 1.02f))
                    },
                    label = "cine_hero_stage_anim",
                ) { activeTheme ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(18.dp)),
                    ) {
                        CinematicFullScreenBackdrop(
                            theme = activeTheme,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.52f),
                            border = BorderStroke(0.8.dp, palette.primary.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = "${palette.shortLabel.uppercase()} · 3-LAYER LIVE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.8.sp,
                                    fontSize = 10.sp,
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Codename + theme subtitle
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (isGeneratingVisual) "SYNTHESIZING NEW VISUAL…" else blueprint.codename,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.8.sp,
                    ),
                    color = primary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (blueprint.generatedByAi) {
                        "AI GENERATED · ${blueprint.tagline}"
                    } else {
                        "${palette.shortLabel.uppercase()} SCENE · ${blueprint.tagline}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.80f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (!visualError.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = onGenerateNewLook) {
                        Text(
                            text = "Retry fresh AI visual",
                            color = tertiary,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Predictable Status Copy & Download / Install Deck
                AnimatedContent(
                    targetState = status,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
                    label = "bp_status_body",
                ) { st ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        when (st) {
                            UpdaterStatus.Idle -> {
                                Text(
                                    text = "Ready to Scan Releases",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "Installed v${BuildConfig.VERSION_NAME} (Build #${BuildConfig.VERSION_CODE}). Every new update unlocks a freshly designed sci-fi visual.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.74f),
                                    textAlign = TextAlign.Center,
                                )
                                SciFiActionButton(
                                    label = "Scan for Updates",
                                    icon = Icons.Outlined.Refresh,
                                    primary = primary,
                                    onClick = onCheckNow,
                                    testTag = "scifi_check_button",
                                )
                            }
                            UpdaterStatus.Checking -> {
                                Text(
                                    text = "Scanning Release Matrix…",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Comparing published APK tags with v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.72f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                            is UpdaterStatus.UpToDate -> {
                                Text(
                                    text = "System Up to Date",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = if (st.latestTag != null) {
                                        "Installed v${BuildConfig.VERSION_NAME} · Latest ${st.latestTag}"
                                    } else {
                                        "Installed v${BuildConfig.VERSION_NAME} · No published APK yet"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = Color.White.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center,
                                )
                                OutlinedButton(
                                    onClick = onCheckNow,
                                    border = BorderStroke(1.dp, primary.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    modifier = Modifier.testTag("scifi_recheck_button"),
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Re-Scan")
                                }
                            }
                            is UpdaterStatus.UpdateAvailable -> {
                                Text(
                                    text = "Upgrade ${st.release.tagName}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}  →  ${st.release.tagName}" +
                                        (st.apkAsset?.let { " · ${formatBytesSciFi(it.size)}" } ?: " · No APK asset"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                                SciFiActionButton(
                                    label = "Download & Update",
                                    icon = Icons.Outlined.Download,
                                    primary = primary,
                                    enabled = st.apkAsset != null,
                                    onClick = { onDownload(st.release) },
                                    testTag = "download_update_button",
                                )
                            }
                            is UpdaterStatus.Downloading -> {
                                val animatedProgress by animateFloatAsState(
                                    targetValue = st.progress,
                                    animationSpec = spring(stiffness = Spring.StiffnessLow),
                                    label = "bp_dl_progress",
                                )
                                val pct = (st.progress * 100f).toInt().coerceIn(0, 100)
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = Color.White,
                                )
                                Text(
                                    text = "Downloading ${st.release.tagName}…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                SegmentedEnergyBar(
                                    progress = animatedProgress,
                                    primary = primary,
                                    secondary = secondary,
                                    tertiary = tertiary,
                                )
                                Text(
                                    text = "${formatBytesSciFi(st.bytesDownloaded)} / ${formatBytesSciFi(st.totalBytes)} · ${formatBytesSciFi(st.speedBytesPerSec)}/s",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                                TextButton(onClick = onCancelDownload) {
                                    Text("Abort Download", color = Color.White.copy(alpha = 0.85f))
                                }
                            }
                            is UpdaterStatus.ReadyToInstall -> {
                                Text(
                                    text = "Ready to Install ${st.release.tagName}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = primary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "Package verified in local cache. Tap below to launch Android installer.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center,
                                )
                                SciFiActionButton(
                                    label = "Install Update",
                                    icon = Icons.Outlined.InstallMobile,
                                    primary = primary,
                                    onClick = { onInstall(st.apkFilePath) },
                                    testTag = "install_update_button",
                                )
                            }
                            is UpdaterStatus.Error -> {
                                Text(
                                    text = "Signal Interrupted",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFFF6B8A),
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = st.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center,
                                )
                                OutlinedButton(
                                    onClick = onCheckNow,
                                    border = BorderStroke(1.dp, Color(0xFFFF6B8A).copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                ) {
                                    Text("Retry Scan")
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Creator Vision Signature Badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = secondary.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, primary.copy(alpha = 0.4f)),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = tertiary,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "IDEA & VISION BY ${blueprint.creatorName.uppercase(Locale.US)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.9.sp,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (lastCheckedMs > 0L) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = primary.copy(alpha = 0.65f),
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "LAST SCAN // ${formatTimestampSciFi(lastCheckedMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                            ),
                            color = Color.White.copy(alpha = 0.55f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SciFiActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    primary: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    testTag: String,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = primary,
            contentColor = Color(0xFF041016),
            disabledContainerColor = primary.copy(alpha = 0.28f),
            disabledContentColor = Color.White.copy(alpha = 0.5f),
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun SegmentedEnergyBar(
    progress: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val shimmerAnim = rememberInfiniteTransition(label = "bar_shimmer")
    val shimmer by shimmerAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "bar_shimmer_x",
    )
    val pulse by shimmerAnim.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar_edge_pulse",
    )
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(50)),
    ) {
        val w = size.width
        val h = size.height
        val radius = h / 2f
        // Track
        drawRoundRect(
            color = Color.White.copy(alpha = 0.14f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
        )
        val fillW = (w * clamped).coerceAtLeast(if (clamped > 0f) h else 0f)
        if (fillW > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(primary, secondary, tertiary),
                    startX = 0f,
                    endX = fillW.coerceAtLeast(1f),
                ),
                size = Size(fillW, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
            )
            // Shimmer streak moving inside filled portion
            val streakW = (w * 0.16f).coerceAtLeast(24f)
            val streakX = -streakW + (fillW + streakW) * shimmer
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
                    startX = streakX,
                    endX = streakX + streakW,
                ),
                size = Size(fillW, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
            )
            // Glowing pulse beacon on leading edge
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.9f * pulse), primary.copy(alpha = 0.45f * pulse), Color.Transparent),
                    center = Offset(fillW, h / 2f),
                    radius = h * 1.4f,
                ),
                radius = h * 1.4f,
                center = Offset(fillW, h / 2f),
            )
        }
    }
}

private fun DrawScope.drawHudFrameOverlay(
    style: SciFiHudFrame,
    color: Color,
    secondary: Color,
) {
    val w = size.width
    val h = size.height
    val inset = 12.dp.toPx()
    val stroke = 2.dp.toPx()
    val len = 20.dp.toPx()

    when (style) {
        SciFiHudFrame.CORNER_BRACKETS -> {
            drawLine(color, Offset(inset, inset), Offset(inset + len, inset), stroke)
            drawLine(color, Offset(inset, inset), Offset(inset, inset + len), stroke)
            drawLine(color, Offset(w - inset, inset), Offset(w - inset - len, inset), stroke)
            drawLine(color, Offset(w - inset, inset), Offset(w - inset, inset + len), stroke)
            drawLine(color, Offset(inset, h - inset), Offset(inset + len, h - inset), stroke)
            drawLine(color, Offset(inset, h - inset), Offset(inset, h - inset - len), stroke)
            drawLine(color, Offset(w - inset, h - inset), Offset(w - inset - len, h - inset), stroke)
            drawLine(color, Offset(w - inset, h - inset), Offset(w - inset, h - inset - len), stroke)
        }
        SciFiHudFrame.TECH_CHAMFER -> {
            val c = 18.dp.toPx()
            val p = Path().apply {
                moveTo(inset + c, inset); lineTo(w - inset - c, inset)
                lineTo(w - inset, inset + c); lineTo(w - inset, h - inset - c)
                lineTo(w - inset - c, h - inset); lineTo(inset + c, h - inset)
                lineTo(inset, h - inset - c); lineTo(inset, inset + c); close()
            }
            drawPath(p, color = color.copy(alpha = 0.35f), style = Stroke(width = 1.4.dp.toPx()))
            drawLine(secondary, Offset(inset + c, inset), Offset(inset + c + 36.dp.toPx(), inset), stroke)
            drawLine(secondary, Offset(w - inset - c - 36.dp.toPx(), h - inset), Offset(w - inset - c, h - inset), stroke)
        }
        SciFiHudFrame.DUAL_RAILS -> {
            drawLine(color, Offset(inset, inset + 12.dp.toPx()), Offset(inset, h - inset - 12.dp.toPx()), stroke)
            drawLine(color, Offset(w - inset, inset + 12.dp.toPx()), Offset(w - inset, h - inset - 12.dp.toPx()), stroke)
            drawLine(secondary, Offset(inset + 5.dp.toPx(), inset + 36.dp.toPx()), Offset(inset + 5.dp.toPx(), h - inset - 36.dp.toPx()), 1.2.dp.toPx())
            drawLine(secondary, Offset(w - inset - 5.dp.toPx(), inset + 36.dp.toPx()), Offset(w - inset - 5.dp.toPx(), h - inset - 36.dp.toPx()), 1.2.dp.toPx())
        }
        SciFiHudFrame.TARGET_RETICLE -> {
            val midY = h * 0.42f
            drawLine(color.copy(alpha = 0.5f), Offset(inset, midY), Offset(inset + 18.dp.toPx(), midY), stroke)
            drawLine(color.copy(alpha = 0.5f), Offset(w - inset - 18.dp.toPx(), midY), Offset(w - inset, midY), stroke)
            drawCircle(secondary, radius = 3.dp.toPx(), center = Offset(inset + 22.dp.toPx(), midY))
            drawCircle(secondary, radius = 3.dp.toPx(), center = Offset(w - inset - 22.dp.toPx(), midY))
            drawLine(color, Offset(inset, inset), Offset(inset + len, inset), stroke)
            drawLine(color, Offset(w - inset - len, h - inset), Offset(w - inset, h - inset), stroke)
        }
    }
}

private fun DrawScope.drawThematicBackground(
    theme: InstallTheme,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    phase: Float,
    pulse: Float,
    sweep: Float,
) {
    val w = size.width
    val h = size.height
    val center = Offset(w / 2f, h * 0.4f)

    when (theme) {
        InstallTheme.ROCKET_MISSION -> {
            for (i in 0..16) {
                val py = ((phase * h * 1.5f + i * 45f) % h)
                val px = center.x + ((i * 37f) % 120f) - 60f
                drawCircle(primary.copy(alpha = 0.25f), radius = (2f + (i % 3)), center = Offset(px, py))
            }
            val flamePath = Path().apply {
                moveTo(center.x, center.y + 40f)
                lineTo(center.x - 18f, center.y + 90f + pulse * 20f)
                lineTo(center.x + 18f, center.y + 90f + pulse * 20f)
                close()
            }
            drawPath(flamePath, Brush.verticalGradient(listOf(primary, Color.Transparent)))
        }
        InstallTheme.BATTLEFIELD -> {
            drawCircle(primary.copy(alpha = 0.15f), radius = w * 0.45f, center = center, style = Stroke(1.5.dp.toPx()))
            drawCircle(secondary.copy(alpha = 0.2f), radius = w * 0.25f, center = center, style = Stroke(1.dp.toPx()))
            drawLine(primary.copy(alpha = 0.3f), Offset(center.x - w * 0.45f, center.y), Offset(center.x + w * 0.45f, center.y), 1f)
            drawLine(primary.copy(alpha = 0.3f), Offset(center.x, center.y - w * 0.45f), Offset(center.x, center.y + w * 0.45f), 1f)
            drawArc(
                brush = Brush.sweepGradient(listOf(Color.Transparent, primary.copy(alpha = 0.35f), Color.Transparent), center = center),
                startAngle = sweep,
                sweepAngle = 75f,
                useCenter = true,
                topLeft = Offset(center.x - w * 0.45f, center.y - w * 0.45f),
                size = Size(w * 0.9f, w * 0.9f),
            )
        }
        InstallTheme.SPACE_PETROL -> {
            val nozzleStart = Offset(w * 0.15f, h * 0.2f)
            val tankCenter = Offset(w * 0.75f, h * 0.6f)
            drawLine(secondary, nozzleStart, tankCenter, 4.dp.toPx(), StrokeCap.Round)
            drawCircle(tertiary, radius = 8.dp.toPx(), center = tankCenter)
            for (i in 0..6) {
                val t = ((phase + i * 0.15f) % 1f)
                val cur = Offset(nozzleStart.x + (tankCenter.x - nozzleStart.x) * t, nozzleStart.y + (tankCenter.y - nozzleStart.y) * t)
                drawCircle(primary.copy(alpha = 0.8f), radius = 3.dp.toPx(), center = cur)
            }
        }
        InstallTheme.KITE_FLYING -> {
            val kiteCenter = Offset(center.x + cos(phase * 2 * PI).toFloat() * 40f, center.y + sin(phase * PI).toFloat() * 20f)
            val kitePath = Path().apply {
                moveTo(kiteCenter.x, kiteCenter.y - 28f)
                lineTo(kiteCenter.x + 22f, kiteCenter.y)
                lineTo(kiteCenter.x, kiteCenter.y + 36f)
                lineTo(kiteCenter.x - 22f, kiteCenter.y)
                close()
            }
            drawPath(kitePath, primary.copy(alpha = 0.85f))
            for (i in 0..5) {
                val wy = h * (0.15f + i * 0.14f)
                val wx = ((phase * w * 1.2f + i * 80f) % w)
                drawLine(secondary.copy(alpha = 0.3f), Offset(wx, wy), Offset(wx + 60f, wy), 1.5.dp.toPx(), StrokeCap.Round)
            }
        }
        InstallTheme.MOTO_RACING -> {
            val horizonY = h * 0.3f
            for (i in -4..4) {
                val startX = w * 0.5f + i * 14.dp.toPx()
                val endX = w * 0.5f + i * 75.dp.toPx()
                drawLine(
                    brush = Brush.verticalGradient(listOf(primary.copy(alpha = 0.1f), primary.copy(alpha = 0.6f))),
                    start = Offset(startX, horizonY),
                    end = Offset(endX, h),
                    strokeWidth = 2.dp.toPx(),
                )
            }
        }
        InstallTheme.CAR_MANUFACTURING -> {
            val armStart = Offset(w * 0.1f, h * 0.15f)
            val weldPt = Offset(center.x + sin(phase * 2 * PI).toFloat() * 50f, center.y + 20f)
            drawLine(secondary, armStart, weldPt, 5.dp.toPx(), StrokeCap.Round)
            drawCircle(tertiary, radius = 10.dp.toPx() * (0.8f + 0.4f * pulse), center = weldPt)
            for (i in 0..8) {
                val ang = i * (2 * PI / 8) + sweep
                val sparkEnd = Offset(weldPt.x + cos(ang).toFloat() * 25f * pulse, weldPt.y + sin(ang).toFloat() * 25f * pulse)
                drawLine(primary, weldPt, sparkEnd, 1.5.dp.toPx())
            }
        }
        InstallTheme.JARVIS_CORE -> {
            drawCircle(primary.copy(alpha = 0.25f), radius = w * 0.38f, center = center, style = Stroke(3.dp.toPx()))
            drawArc(
                color = tertiary,
                startAngle = sweep * 1.5f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(center.x - w * 0.38f, center.y - w * 0.38f),
                size = Size(w * 0.76f, w * 0.76f),
                style = Stroke(4.dp.toPx(), cap = StrokeCap.Round),
            )
            drawCircle(Color.White, radius = 8.dp.toPx(), center = center)
        }
    }
}

private fun DrawScope.drawProceduralField(
    layer: SciFiFieldLayer,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    particleCount: Int,
    phase: Float,
    pulse: Float,
    sweep: Float,
) {
    val center = Offset(size.width / 2f, size.height * 0.38f)
    when (layer) {
        SciFiFieldLayer.WARP_STREAKS -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(primary.copy(alpha = 0.2f), Color.Transparent), center, size.minDimension * 0.72f),
                center = center,
                radius = size.minDimension * 0.72f,
            )
            for (i in 0 until particleCount) {
                val angle = (i * (360.0 / particleCount) + sweep * 0.14) * PI / 180.0
                val p = (phase + i * (1f / particleCount)) % 1f
                val r1 = 36f + p * (size.maxDimension * 0.45f)
                val r2 = r1 + 22f + p * 44f
                val tint = when (i % 3) { 0 -> primary; 1 -> secondary; else -> tertiary }
                drawLine(
                    color = tint.copy(alpha = (1f - p) * 0.38f),
                    start = Offset(center.x + cos(angle).toFloat() * r1, center.y + sin(angle).toFloat() * r1),
                    end = Offset(center.x + cos(angle).toFloat() * r2, center.y + sin(angle).toFloat() * r2),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round,
                )
            }
        }
        SciFiFieldLayer.MATRIX_GRID -> {
            val step = 32.dp.toPx()
            val grid = primary.copy(alpha = 0.08f)
            var x = 0f
            while (x < size.width) { drawLine(grid, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
            var y = 0f
            while (y < size.height) { drawLine(grid, Offset(0f, y), Offset(size.width, y), 1f); y += step }
            val scanY = phase * size.height
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Transparent, tertiary.copy(alpha = 0.22f), Color.Transparent), startY = scanY - 38f, endY = scanY + 38f),
                topLeft = Offset(0f, scanY - 38f),
                size = Size(size.width, 76f),
            )
        }
        SciFiFieldLayer.SONAR_RINGS -> {
            for (r in 1..4) {
                val frac = ((r / 4f) + phase * 0.25f) % 1f
                drawCircle(
                    color = (if (r % 2 == 0) secondary else primary).copy(alpha = (1f - frac) * 0.28f),
                    radius = size.minDimension * (0.18f + frac * 0.6f),
                    center = center,
                    style = Stroke(width = 1.4.dp.toPx()),
                )
            }
            drawArc(
                brush = Brush.sweepGradient(listOf(Color.Transparent, primary.copy(alpha = 0.24f), Color.Transparent), center = center),
                startAngle = sweep,
                sweepAngle = 68f,
                useCenter = true,
                topLeft = Offset(center.x - size.minDimension * 0.62f, center.y - size.minDimension * 0.62f),
                size = Size(size.minDimension * 1.24f, size.minDimension * 1.24f),
            )
        }
        SciFiFieldLayer.NEBULA_DRIFT -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(secondary.copy(alpha = 0.26f), primary.copy(alpha = 0.08f), Color.Transparent), Offset(size.width * 0.5f, size.height * 0.92f), size.width * 0.78f),
                center = Offset(size.width * 0.5f, size.height * 0.92f),
                radius = size.width * 0.78f,
            )
            for (i in 0 until particleCount) {
                val px = ((i * 83f + phase * 70f) % size.width)
                val py = ((i * 61f + (1f - pulse) * 32f) % size.height)
                val tint = when (i % 3) { 0 -> primary; 1 -> secondary; else -> tertiary }
                drawCircle(color = tint.copy(alpha = 0.26f), radius = 1.8f + (i % 3) * 1.5f, center = Offset(px, py))
            }
        }
        SciFiFieldLayer.WAVE_SPECTRUM -> {
            val baseY = size.height * 0.86f
            val bars = particleCount.coerceIn(14, 30)
            val gap = size.width / bars
            for (i in 0 until bars) {
                val wave = (sin(phase * 2 * PI + i * 0.55) * 0.5 + 0.5).toFloat()
                val bh = 10.dp.toPx() + wave * 34.dp.toPx()
                val tint = if (i % 2 == 0) primary else tertiary
                drawLine(
                    color = tint.copy(alpha = 0.22f),
                    start = Offset(i * gap + gap / 2f, baseY),
                    end = Offset(i * gap + gap / 2f, baseY - bh),
                    strokeWidth = (gap * 0.35f).coerceAtLeast(2f),
                    cap = StrokeCap.Round,
                )
            }
        }
        SciFiFieldLayer.STAR_LATTICE -> {
            val pts = List(particleCount.coerceAtMost(18)) { i ->
                val ang = ((i * 137.5 + sweep * 0.08) * PI / 180.0)
                val rad = (size.minDimension * 0.22f) + ((i * 29) % 100) / 100f * (size.minDimension * 0.42f)
                Offset(center.x + cos(ang).toFloat() * rad, center.y + sin(ang).toFloat() * rad)
            }
            for (i in pts.indices) {
                val next = pts[(i + 1) % pts.size]
                drawLine(secondary.copy(alpha = 0.16f), pts[i], next, 1f)
                drawCircle((if (i % 2 == 0) primary else tertiary).copy(alpha = 0.45f), 2.5.dp.toPx(), pts[i])
            }
        }
        SciFiFieldLayer.DATA_RAIN -> {
            val cols = particleCount.coerceIn(12, 24)
            val gap = size.width / cols
            for (i in 0 until cols) {
                val x = i * gap + gap * 0.5f
                val headY = ((phase + i * 0.17f) % 1f) * size.height
                val tint = if (i % 2 == 0) primary else tertiary
                drawLine(
                    brush = Brush.verticalGradient(listOf(Color.Transparent, tint.copy(alpha = 0.28f)), startY = headY - 60f, endY = headY),
                    start = Offset(x, headY - 60f),
                    end = Offset(x, headY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

private fun DrawScope.drawProceduralCore(
    emblem: SciFiCoreEmblem,
    ringCount: Int,
    orbitCount: Int,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    sweep: Float,
    fastSweep: Float,
    pulse: Float,
    status: UpdaterStatus,
) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val baseR = size.minDimension / 2f

    // Plasma halo
    drawCircle(
        color = primary.copy(alpha = 0.1f + 0.08f * pulse),
        radius = baseR * (0.86f + 0.09f * pulse),
        center = c,
    )

    // Variable concentric counter-rotating rings
    for (r in 0 until ringCount) {
        val pad = (6 + r * 11).dp.toPx()
        if (size.width - pad * 2 <= 40f) break
        val rectSize = Size(size.width - pad * 2, size.height - pad * 2)
        val tint = when (r % 3) { 0 -> primary; 1 -> secondary; else -> tertiary }
        val dir = if (r % 2 == 0) 1f else -1f
        val start = (if (r % 2 == 0) sweep else fastSweep) * dir + r * 42f
        if (r == 1 && status is UpdaterStatus.Downloading) {
            drawArc(tint.copy(alpha = 0.22f), 0f, 360f, false, Offset(pad, pad), rectSize, style = Stroke(4.dp.toPx()))
            drawArc(tint, -90f, status.progress * 360f, false, Offset(pad, pad), rectSize, style = Stroke(4.5.dp.toPx(), cap = StrokeCap.Round))
        } else {
            val segs = if (r == 0) 3 else 2
            for (s in 0 until segs) {
                drawArc(
                    color = tint.copy(alpha = 0.78f - r * 0.1f),
                    startAngle = start + s * (360f / segs),
                    sweepAngle = (220f / segs),
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = rectSize,
                    style = Stroke(width = (3.4f - r * 0.4f).coerceAtLeast(1.4f).dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
    }

    // Core geometric emblem
    val sides = when (emblem) {
        SciFiCoreEmblem.HEX_REACTOR -> 6
        SciFiCoreEmblem.DIAMOND_PRISM -> 4
        SciFiCoreEmblem.OCTA_SHIELD -> 8
        SciFiCoreEmblem.IRIS_APERTURE -> 5
        else -> 0
    }
    if (sides > 0) {
        val path = Path()
        val rr = baseR * 0.62f
        for (i in 0 until sides) {
            val ang = ((i * (360f / sides)) + sweep * 0.25f) * PI / 180.0
            val pt = Offset(c.x + cos(ang).toFloat() * rr, c.y + sin(ang).toFloat() * rr)
            if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }
        path.close()
        drawPath(path, color = tertiary.copy(alpha = 0.42f), style = Stroke(width = 1.6.dp.toPx()))
    } else if (emblem == SciFiCoreEmblem.PULSAR_STAR || emblem == SciFiCoreEmblem.TURBINE_RING) {
        val blades = if (emblem == SciFiCoreEmblem.PULSAR_STAR) 8 else 6
        for (i in 0 until blades) {
            val ang = ((i * (360f / blades)) + fastSweep * 0.5f) * PI / 180.0
            val rIn = baseR * 0.52f
            val rOut = baseR * (0.68f + 0.08f * pulse)
            drawLine(
                color = tertiary.copy(alpha = 0.48f),
                start = Offset(c.x + cos(ang).toFloat() * rIn, c.y + sin(ang).toFloat() * rIn),
                end = Offset(c.x + cos(ang).toFloat() * rOut, c.y + sin(ang).toFloat() * rOut),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }

    // Dynamic orbiting satellite beacons
    for (o in 0 until orbitCount) {
        val orbR = baseR - (8 + (o % 2) * 14).dp.toPx()
        val ang = ((if (o % 2 == 0) sweep else -fastSweep) + o * (360f / orbitCount)) * PI / 180.0
        val tint = if (o == 0) Color.White else if (o % 2 == 0) primary else tertiary
        drawCircle(
            color = tint,
            radius = (3.4f - (o % 2) * 0.7f).dp.toPx(),
            center = Offset(c.x + cos(ang).toFloat() * orbR, c.y + sin(ang).toFloat() * orbR),
        )
    }
}

private fun formatBytesSciFi(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
        else -> "$bytes B"
    }
}

private fun formatTimestampSciFi(epochMs: Long): String =
    SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(epochMs))
