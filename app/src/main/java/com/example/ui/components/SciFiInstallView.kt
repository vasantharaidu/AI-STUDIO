package com.example.ui.components

import android.content.Context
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.model.GitHubRelease
import com.example.data.model.UpdaterStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class SciFiVisualMode {
    WARP_SPEED,
    ORBITAL_CORE,
    CYBER_MATRIX,
    QUANTUM_RADAR,
    NEBULA_HORIZON,
    CHRONO_LATTICE,
}

data class SciFiInstallPreset(
    val id: String,
    val label: String,
    val codeTag: String,
    val mode: SciFiVisualMode,
    val primary: Color,
    val secondary: Color,
    val backdropTop: Color,
    val backdropBottom: Color,
)

object SciFiInstallPresets {
    private const val PREFS = "studio_scifi_install"
    private const val KEY_LAST_INDEX = "last_scifi_preset_idx"

    val all: List<SciFiInstallPreset> = listOf(
        SciFiInstallPreset(
            id = "aurora_warp",
            label = "Aurora Warp",
            codeTag = "SYS // WARP-01",
            mode = SciFiVisualMode.WARP_SPEED,
            primary = Color(0xFF00E5FF),
            secondary = Color(0xFF8B5CF6),
            backdropTop = Color(0xFF07111F),
            backdropBottom = Color(0xFF0D0820),
        ),
        SciFiInstallPreset(
            id = "orbital_core",
            label = "Orbital Core",
            codeTag = "SYS // CORE-02",
            mode = SciFiVisualMode.ORBITAL_CORE,
            primary = Color(0xFF00F5A0),
            secondary = Color(0xFF00D9F5),
            backdropTop = Color(0xFF041412),
            backdropBottom = Color(0xFF06101B),
        ),
        SciFiInstallPreset(
            id = "cyber_matrix",
            label = "Cyber Matrix",
            codeTag = "SYS // GRID-03",
            mode = SciFiVisualMode.CYBER_MATRIX,
            primary = Color(0xFF22FFB8),
            secondary = Color(0xFF0EA5E9),
            backdropTop = Color(0xFF030D0E),
            backdropBottom = Color(0xFF06161B),
        ),
        SciFiInstallPreset(
            id = "quantum_radar",
            label = "Quantum Radar",
            codeTag = "SYS // RADR-04",
            mode = SciFiVisualMode.QUANTUM_RADAR,
            primary = Color(0xFFF43F9E),
            secondary = Color(0xFF6366F1),
            backdropTop = Color(0xFF13061A),
            backdropBottom = Color(0xFF090A1D),
        ),
        SciFiInstallPreset(
            id = "nebula_horizon",
            label = "Nebula Pulse",
            codeTag = "SYS // NEBL-05",
            mode = SciFiVisualMode.NEBULA_HORIZON,
            primary = Color(0xFFFFB020),
            secondary = Color(0xFFFF4D8D),
            backdropTop = Color(0xFF170B08),
            backdropBottom = Color(0xFF170815),
        ),
        SciFiInstallPreset(
            id = "chrono_lattice",
            label = "Chrono Lattice",
            codeTag = "SYS // CHRN-06",
            mode = SciFiVisualMode.CHRONO_LATTICE,
            primary = Color(0xFF38BDF8),
            secondary = Color(0xFFF5C451),
            backdropTop = Color(0xFF060E18),
            backdropBottom = Color(0xFF12100A),
        ),
    )

    fun pickNextPreset(context: Context): SciFiInstallPreset {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lastIdx = prefs.getInt(KEY_LAST_INDEX, -1)
        val candidates = all.indices.filter { it != lastIdx }
        val nextIdx = candidates[Random.nextInt(candidates.size)]
        prefs.edit().putInt(KEY_LAST_INDEX, nextIdx).apply()
        return all[nextIdx]
    }

    fun nextAfter(current: SciFiInstallPreset, context: Context): SciFiInstallPreset {
        val idx = all.indexOfFirst { it.id == current.id }.takeIf { it >= 0 } ?: 0
        val nextIdx = (idx + 1) % all.size
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_LAST_INDEX, nextIdx).apply()
        return all[nextIdx]
    }
}

@Composable
fun SciFiInstallDeck(
    preset: SciFiInstallPreset,
    status: UpdaterStatus,
    lastCheckedMs: Long,
    onShuffleLook: () -> Unit,
    onCheckNow: () -> Unit,
    onDownload: (GitHubRelease) -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "scifi_install_${preset.id}")
    val sweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "scifi_sweep",
    )
    val fastSweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "scifi_fast_sweep",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scifi_pulse",
    )
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "scifi_phase",
    )

    val statusColor = when (status) {
        is UpdaterStatus.Error -> Color(0xFFFF5C7A)
        is UpdaterStatus.UpToDate, is UpdaterStatus.ReadyToInstall -> preset.primary
        is UpdaterStatus.Downloading -> preset.secondary
        else -> preset.primary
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
        color = preset.backdropTop,
        border = BorderStroke(1.2.dp, statusColor.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("scifi_install_deck"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(preset.backdropTop, preset.backdropBottom),
                    )
                ),
        ) {
            // Full-bleed live Sci-Fi animated backdrop canvas
            Canvas(modifier = Modifier.matchParentSize()) {
                drawSciFiBackdrop(
                    mode = preset.mode,
                    primary = preset.primary,
                    secondary = preset.secondary,
                    phase = phase,
                    pulse = pulse,
                    sweep = sweep,
                )
                drawHudCornerBrackets(
                    color = preset.primary.copy(alpha = 0.72f),
                    strokePx = 2.dp.toPx(),
                    lenPx = 18.dp.toPx(),
                    insetPx = 12.dp.toPx(),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            ) {
                // Top HUD Strip: Preset codename + Live status + Shuffle Look button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = preset.primary.copy(alpha = 0.14f),
                        border = BorderStroke(0.8.dp, preset.primary.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = preset.codeTag,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp,
                                fontSize = 10.sp,
                            ),
                            color = preset.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusColor.copy(alpha = 0.16f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(statusColor.copy(alpha = 0.55f + 0.45f * pulse)),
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
                    IconButton(
                        onClick = onShuffleLook,
                        modifier = Modifier.testTag("scifi_shuffle_look_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shuffle,
                            contentDescription = "Change sci-fi look & animation",
                            tint = preset.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Central Futuristic Reactor / Core Orb
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(144.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawSciFiCoreOrb(
                            mode = preset.mode,
                            primary = preset.primary,
                            secondary = preset.secondary,
                            sweep = sweep,
                            fastSweep = fastSweep,
                            pulse = pulse,
                            status = status,
                        )
                    }

                    AnimatedContent(
                        targetState = status::class,
                        transitionSpec = {
                            (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn())
                                .togetherWith(scaleOut() + fadeOut())
                        },
                        label = "scifi_core_icon",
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
                                .size(68.dp)
                                .graphicsLayer {
                                    val s = if (status is UpdaterStatus.UpdateAvailable || status is UpdaterStatus.ReadyToInstall) {
                                        0.95f + 0.1f * pulse
                                    } else {
                                        1f
                                    }
                                    scaleX = s
                                    scaleY = s
                                }
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            statusColor.copy(alpha = 0.34f),
                                            preset.secondary.copy(alpha = 0.12f),
                                        )
                                    )
                                ),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = preset.label.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp,
                    ),
                    color = preset.primary.copy(alpha = 0.85f),
                )

                Spacer(Modifier.height(8.dp))

                // Predictable Status Copy & Action Deck
                AnimatedContent(
                    targetState = status,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
                    label = "scifi_status_body",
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
                                    text = "Installed v${BuildConfig.VERSION_NAME} (Build #${BuildConfig.VERSION_CODE}). Auto-builds run only when new commits hit your repo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.72f),
                                    textAlign = TextAlign.Center,
                                )
                                SciFiActionButton(
                                    label = "Scan for Updates",
                                    icon = Icons.Outlined.Refresh,
                                    primary = preset.primary,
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
                                    color = preset.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = if (st.latestTag != null) {
                                        "Installed v${BuildConfig.VERSION_NAME} · Latest ${st.latestTag}"
                                    } else {
                                        "Installed v${BuildConfig.VERSION_NAME} · No published release APK yet"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = Color.White.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center,
                                )
                                OutlinedButton(
                                    onClick = onCheckNow,
                                    border = BorderStroke(1.dp, preset.primary.copy(alpha = 0.55f)),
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
                                    color = preset.primary,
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
                                    primary = preset.primary,
                                    enabled = st.apkAsset != null,
                                    onClick = { onDownload(st.release) },
                                    testTag = "download_update_button",
                                )
                            }
                            is UpdaterStatus.Downloading -> {
                                val animatedProgress by animateFloatAsState(
                                    targetValue = st.progress,
                                    animationSpec = spring(stiffness = Spring.StiffnessLow),
                                    label = "scifi_dl_progress",
                                )
                                Text(
                                    text = "Downloading ${st.release.tagName}…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                SegmentedEnergyBar(
                                    progress = animatedProgress,
                                    primary = preset.primary,
                                    secondary = preset.secondary,
                                )
                                Text(
                                    text = "${formatBytesSciFi(st.bytesDownloaded)} / ${formatBytesSciFi(st.totalBytes)} · ${formatBytesSciFi(st.speedBytesPerSec)}/s · ${(st.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = Color.White.copy(alpha = 0.82f),
                                )
                                TextButton(onClick = onCancelDownload) {
                                    Text("Abort Download", color = Color.White.copy(alpha = 0.85f))
                                }
                            }
                            is UpdaterStatus.ReadyToInstall -> {
                                Text(
                                    text = "Ready to Install ${st.release.tagName}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = preset.primary,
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
                                    primary = preset.primary,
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

                if (lastCheckedMs > 0L) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = preset.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "LAST SCAN // ${formatTimestampSciFi(lastCheckedMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                            ),
                            color = Color.White.copy(alpha = 0.6f),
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
) {
    val segments = 20
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp),
    ) {
        for (i in 0 until segments) {
            val threshold = (i + 1).toFloat() / segments.toFloat()
            val active = progress >= threshold - 0.02f
            val tint = if (i % 2 == 0) primary else secondary
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (active) tint else Color.White.copy(alpha = 0.12f)),
            )
        }
    }
}

private fun DrawScope.drawHudCornerBrackets(
    color: Color,
    strokePx: Float,
    lenPx: Float,
    insetPx: Float,
) {
    val w = size.width
    val h = size.height
    // Top-left
    drawLine(color, Offset(insetPx, insetPx), Offset(insetPx + lenPx, insetPx), strokePx)
    drawLine(color, Offset(insetPx, insetPx), Offset(insetPx, insetPx + lenPx), strokePx)
    // Top-right
    drawLine(color, Offset(w - insetPx, insetPx), Offset(w - insetPx - lenPx, insetPx), strokePx)
    drawLine(color, Offset(w - insetPx, insetPx), Offset(w - insetPx, insetPx + lenPx), strokePx)
    // Bottom-left
    drawLine(color, Offset(insetPx, h - insetPx), Offset(insetPx + lenPx, h - insetPx), strokePx)
    drawLine(color, Offset(insetPx, h - insetPx), Offset(insetPx, h - insetPx - lenPx), strokePx)
    // Bottom-right
    drawLine(color, Offset(w - insetPx, h - insetPx), Offset(w - insetPx - lenPx, h - insetPx), strokePx)
    drawLine(color, Offset(w - insetPx, h - insetPx), Offset(w - insetPx, h - insetPx - lenPx), strokePx)
}

private fun DrawScope.drawSciFiBackdrop(
    mode: SciFiVisualMode,
    primary: Color,
    secondary: Color,
    phase: Float,
    pulse: Float,
    sweep: Float,
) {
    val center = Offset(size.width / 2f, size.height * 0.42f)
    when (mode) {
        SciFiVisualMode.WARP_SPEED -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.18f), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.72f,
                ),
                center = center,
                radius = size.minDimension * 0.72f,
            )
            for (i in 0 until 18) {
                val angle = (i * 20.0 + sweep * 0.15) * PI / 180.0
                val p = (phase + i * 0.08f) % 1f
                val r1 = 44f + p * (size.maxDimension * 0.42f)
                val r2 = r1 + 26f + p * 42f
                val s = Offset(center.x + cos(angle).toFloat() * r1, center.y + sin(angle).toFloat() * r1)
                val e = Offset(center.x + cos(angle).toFloat() * r2, center.y + sin(angle).toFloat() * r2)
                drawLine(
                    color = (if (i % 2 == 0) primary else secondary).copy(alpha = (1f - p) * 0.35f),
                    start = s,
                    end = e,
                    strokeWidth = 2f,
                    cap = StrokeCap.Round,
                )
            }
        }
        SciFiVisualMode.CYBER_MATRIX -> {
            val step = 34.dp.toPx()
            val gridColor = primary.copy(alpha = 0.08f)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
                y += step
            }
            val scanY = phase * size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, primary.copy(alpha = 0.2f), Color.Transparent),
                    startY = scanY - 36f,
                    endY = scanY + 36f,
                ),
                topLeft = Offset(0f, scanY - 36f),
                size = Size(size.width, 72f),
            )
        }
        SciFiVisualMode.QUANTUM_RADAR -> {
            for (r in listOf(0.28f, 0.46f, 0.64f)) {
                drawCircle(
                    color = secondary.copy(alpha = 0.14f),
                    radius = size.minDimension * r,
                    center = center,
                    style = Stroke(width = 1.2f),
                )
            }
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(Color.Transparent, primary.copy(alpha = 0.24f), Color.Transparent),
                    center = center,
                ),
                startAngle = sweep,
                sweepAngle = 70f,
                useCenter = true,
                topLeft = Offset(center.x - size.minDimension * 0.6f, center.y - size.minDimension * 0.6f),
                size = Size(size.minDimension * 1.2f, size.minDimension * 1.2f),
            )
        }
        SciFiVisualMode.NEBULA_HORIZON -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = 0.22f), primary.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.96f),
                    radius = size.width * 0.72f,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.96f),
                radius = size.width * 0.72f,
            )
            for (i in 0 until 12) {
                val px = ((i * 73f + phase * 55f) % size.width)
                val py = ((i * 97f + (1f - pulse) * 28f) % size.height)
                drawCircle(
                    color = (if (i % 2 == 0) primary else secondary).copy(alpha = 0.22f),
                    radius = (2f + (i % 3) * 1.4f),
                    center = Offset(px, py),
                )
            }
        }
        SciFiVisualMode.ORBITAL_CORE, SciFiVisualMode.CHRONO_LATTICE -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.16f), secondary.copy(alpha = 0.06f), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.68f,
                ),
                center = center,
                radius = size.minDimension * 0.68f,
            )
            val tickCount = 24
            val outerR = size.minDimension * 0.54f
            for (i in 0 until tickCount) {
                val ang = (i * (360f / tickCount) + sweep * 0.08f) * PI / 180.0
                val innerR = outerR - if (i % 3 == 0) 10f else 5f
                drawLine(
                    color = (if (i % 3 == 0) primary else secondary).copy(alpha = 0.2f),
                    start = Offset(center.x + cos(ang).toFloat() * innerR, center.y + sin(ang).toFloat() * innerR),
                    end = Offset(center.x + cos(ang).toFloat() * outerR, center.y + sin(ang).toFloat() * outerR),
                    strokeWidth = if (i % 3 == 0) 2f else 1f,
                )
            }
        }
    }
}

private fun DrawScope.drawSciFiCoreOrb(
    mode: SciFiVisualMode,
    primary: Color,
    secondary: Color,
    sweep: Float,
    fastSweep: Float,
    pulse: Float,
    status: UpdaterStatus,
) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val baseR = size.minDimension / 2f
    val pad1 = 8.dp.toPx()
    val pad2 = 20.dp.toPx()
    val s1 = Size(size.width - pad1 * 2, size.height - pad1 * 2)
    val s2 = Size(size.width - pad2 * 2, size.height - pad2 * 2)

    // Soft outer plasma halo
    drawCircle(
        color = primary.copy(alpha = 0.1f + 0.08f * pulse),
        radius = baseR * (0.88f + 0.08f * pulse),
        center = c,
    )

    // Outer dashed / segmented arc
    for (i in 0 until 3) {
        drawArc(
            color = primary.copy(alpha = 0.85f),
            startAngle = sweep + i * 120f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(pad1, pad1),
            size = s1,
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
        )
    }

    // Counter-rotating inner orbital ring
    if (status is UpdaterStatus.Downloading) {
        drawArc(
            color = secondary.copy(alpha = 0.25f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(pad2, pad2),
            size = s2,
            style = Stroke(width = 4.dp.toPx()),
        )
        drawArc(
            color = secondary,
            startAngle = -90f,
            sweepAngle = status.progress * 360f,
            useCenter = false,
            topLeft = Offset(pad2, pad2),
            size = s2,
            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round),
        )
    } else {
        drawArc(
            color = secondary.copy(alpha = 0.72f),
            startAngle = -fastSweep,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = Offset(pad2, pad2),
            size = s2,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
            color = secondary.copy(alpha = 0.45f),
            startAngle = -fastSweep + 180f,
            sweepAngle = 85f,
            useCenter = false,
            topLeft = Offset(pad2, pad2),
            size = s2,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
        )
    }

    // Mode-specific geometric emblem
    when (mode) {
        SciFiVisualMode.CYBER_MATRIX, SciFiVisualMode.ORBITAL_CORE -> {
            val hexPath = Path()
            val hexR = baseR * 0.64f
            for (i in 0 until 6) {
                val ang = ((i * 60f) + sweep * 0.25f) * PI / 180.0
                val pt = Offset(c.x + cos(ang).toFloat() * hexR, c.y + sin(ang).toFloat() * hexR)
                if (i == 0) hexPath.moveTo(pt.x, pt.y) else hexPath.lineTo(pt.x, pt.y)
            }
            hexPath.close()
            drawPath(hexPath, color = primary.copy(alpha = 0.35f), style = Stroke(width = 1.5.dp.toPx()))
        }
        else -> {
            // Orbiting satellite beacon pips
            val rSat = baseR - pad1
            val a1 = (sweep * PI / 180.0)
            val a2 = ((-fastSweep + 90f) * PI / 180.0)
            drawCircle(Color.White, radius = 3.5.dp.toPx(), center = Offset(c.x + cos(a1).toFloat() * rSat, c.y + sin(a1).toFloat() * rSat))
            drawCircle(secondary, radius = 3.dp.toPx(), center = Offset(c.x + cos(a2).toFloat() * (baseR - pad2), c.y + sin(a2).toFloat() * (baseR - pad2)))
        }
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
