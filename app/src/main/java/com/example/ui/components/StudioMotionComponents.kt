package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DailyHdArtworkEngine
import com.example.ui.icons.outlined.AutoAwesome
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.EmeraldSync
import com.example.ui.theme.IndigoPrism
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DEFAULT_CONNECT_STEPS = listOf(
    "Establishing secure tunnel…",
    "Verifying Google identity…",
    "Attesting Firebase App Check…",
    "Syncing Studio workspace…",
)

@Composable
fun ConnectingExperienceOverlay(
    title: String = "Connecting Studio",
    subtitle: String = "Syncing your AI workspace, cloud projects & GitHub",
    steps: List<String> = DEFAULT_CONNECT_STEPS,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dailySpec = remember { resolveTodayInstallTheme() }
    val dailyPrompt = remember { DailyHdArtworkEngine.resolveDailyPrompt(dailySpec.dayOfYear) }
    val cachedHdFile = remember(context, dailyPrompt) {
        DailyHdArtworkEngine.getCachedFile(context, dailyPrompt)
            ?: DailyHdArtworkEngine.getLatestCachedFile(context)
    }
    val activeTheme = dailySpec.archetype
    val palette = dailySpec.palette
    val reducedMotion = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }

    // Staggered opening entrance choreography
    val emblemReveal = remember { Animatable(if (reducedMotion) 1f else 0.72f) }
    val emblemAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val copyAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val copyOffsetY = remember { Animatable(if (reducedMotion) 0f else 28f) }
    val bootProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            launch {
                emblemAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            }
            launch {
                emblemReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow,
                    ),
                )
            }
            launch {
                delay(120L)
                copyAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            }
            launch {
                delay(120L)
                copyOffsetY.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
            }
            launch {
                bootProgress.animateTo(1f, tween(920, easing = FastOutSlowInEasing))
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "connecting_orbit")
    val outerAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "outer_angle",
    )
    val midAngle by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "mid_angle",
    )
    val innerPulse by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "inner_pulse",
    )
    val shimmerX by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_x",
    )

    var stepIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(steps) {
        if (steps.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(950L)
            stepIndex = (stepIndex + 1) % steps.size
        }
    }

    val primary = palette.primary
    val secondary = palette.secondary
    val tertiary = palette.tertiary
    val percentInt = (bootProgress.value * 100f).toInt().coerceIn(0, 100)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.topColor),
    ) {
        // Layer 1 & 2: Full-bleed 365-day HD scene with 24s cinema gimbal motion + atmospheric video overlays
        CinematicFullScreenBackdrop(
            theme = activeTheme,
            progress = bootProgress.value,
            customImageFile = cachedHdFile,
            videoMood = dailyPrompt.atmosphere,
            accentOverride = primary,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle luminous center halo blended over the backdrop for opening depth
        if (!reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                val cx = size.width * 0.5f
                val cy = size.height * 0.44f
                val haloR = (size.minDimension * (0.42f + 0.05f * innerPulse)).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = haloR,
                    ),
                    radius = haloR,
                    center = Offset(cx, cy),
                    blendMode = BlendMode.Screen,
                )
            }
        }

        // Layer 3: Staggered kinetic opening HUD
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 28.dp, vertical = 28.dp),
        ) {
            // Top 365-day unique scene pill
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF060B17).copy(alpha = 0.62f),
                border = BorderStroke(1.dp, primary.copy(alpha = 0.56f)),
                modifier = Modifier.graphicsLayer {
                    alpha = copyAlpha.value
                },
            ) {
                Text(
                    text = "${dailyPrompt.badgeLabel} · ${dailyPrompt.title.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.2.sp,
                    ),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            // Center emblem + animated title & subtitle
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(176.dp)
                        .graphicsLayer {
                            alpha = emblemAlpha.value
                            scaleX = emblemReveal.value
                            scaleY = emblemReveal.value
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val outerR = size.minDimension * 0.46f
                        val midR = size.minDimension * 0.34f
                        val innerR = size.minDimension * 0.22f

                        drawCircle(
                            color = primary.copy(alpha = 0.20f),
                            radius = outerR,
                            center = center,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                        drawCircle(
                            color = secondary.copy(alpha = 0.22f),
                            radius = midR,
                            center = center,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                        drawArc(
                            color = primary,
                            startAngle = if (reducedMotion) 20f else outerAngle,
                            sweepAngle = 82f,
                            useCenter = false,
                            topLeft = Offset(center.x - outerR, center.y - outerR),
                            size = Size(outerR * 2f, outerR * 2f),
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = secondary,
                            startAngle = if (reducedMotion) 180f else midAngle,
                            sweepAngle = 112f,
                            useCenter = false,
                            topLeft = Offset(center.x - midR, center.y - midR),
                            size = Size(midR * 2f, midR * 2f),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawCircle(
                            color = tertiary.copy(alpha = 0.20f),
                            radius = innerR * (if (reducedMotion) 1f else innerPulse) * 1.18f,
                            center = center,
                        )

                        val aOuter = (if (reducedMotion) 20f else outerAngle) * (PI / 180.0)
                        val aMid = (if (reducedMotion) 180f else midAngle) * (PI / 180.0)
                        val aOpp = ((if (reducedMotion) 20f else outerAngle) + 180f) * (PI / 180.0)

                        drawCircle(
                            color = primary,
                            radius = 5.dp.toPx(),
                            center = Offset(
                                center.x + (outerR * cos(aOuter)).toFloat(),
                                center.y + (outerR * sin(aOuter)).toFloat(),
                            ),
                        )
                        drawCircle(
                            color = tertiary,
                            radius = 4.5.dp.toPx(),
                            center = Offset(
                                center.x + (midR * cos(aMid)).toFloat(),
                                center.y + (midR * sin(aMid)).toFloat(),
                            ),
                        )
                        drawCircle(
                            color = secondary,
                            radius = 3.5.dp.toPx(),
                            center = Offset(
                                center.x + (outerR * cos(aOpp)).toFloat(),
                                center.y + (outerR * sin(aOpp)).toFloat(),
                            ),
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(66.dp)
                            .graphicsLayer {
                                val s = if (reducedMotion) 1f else innerPulse
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        primary.copy(alpha = 0.36f),
                                        secondary.copy(alpha = 0.42f),
                                    )
                                )
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Studio opening emblem",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = copyAlpha.value
                        translationY = copyOffsetY.value
                    },
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.84f),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // Bottom frosted launch progress card with tabular numerals & glowing leading edge
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF060B17).copy(alpha = 0.62f),
                border = BorderStroke(1.dp, primary.copy(alpha = 0.38f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = copyAlpha.value
                        translationY = copyOffsetY.value * 0.6f
                    },
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .graphicsLayer {
                                    alpha = if (reducedMotion) 1f else 0.55f + (innerPulse - 0.9f) * 2.2f
                                }
                                .clip(CircleShape)
                                .background(primary),
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (steps.isNotEmpty()) {
                                AnimatedContent(
                                    targetState = steps[stepIndex % steps.size],
                                    transitionSpec = {
                                        (fadeIn(tween(240)) + slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { it / 2 })
                                            .togetherWith(fadeOut(tween(180)) + slideOutVertically { -it / 2 })
                                    },
                                    label = "connect_step_label",
                                ) { label ->
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "$percentInt%",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White,
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                    ) {
                        val w = size.width
                        val h = size.height
                        if (w <= 1f || h <= 1f) return@Canvas
                        val r = CornerRadius(h / 2f, h / 2f)
                        drawRoundRect(color = Color.White.copy(alpha = 0.16f), cornerRadius = r)
                        val fillW = (w * bootProgress.value).coerceAtLeast(if (bootProgress.value > 0f) h else 0f)
                        if (fillW > 1f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(primary, secondary, tertiary),
                                    startX = 0f,
                                    endX = fillW.coerceAtLeast(1f),
                                ),
                                size = Size(fillW, h),
                                cornerRadius = r,
                            )
                            if (!reducedMotion) {
                                val barW = (w * 0.24f).coerceAtLeast(24f)
                                val startX = (fillW * shimmerX) - (barW / 2f)
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                                        startX = startX,
                                        endX = startX + barW,
                                    ),
                                    size = Size(fillW, h),
                                    cornerRadius = r,
                                )
                                val glowR = (h * 1.9f).coerceAtLeast(1f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color.White.copy(alpha = 0.85f), primary.copy(alpha = 0.4f), Color.Transparent),
                                        center = Offset(fillW, h / 2f),
                                        radius = glowR,
                                    ),
                                    radius = glowR,
                                    center = Offset(fillW, h / 2f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrbitPulseBadge(
    label: String,
    accent: Color = CyanSpark,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "orbit_pulse_badge")
    val dotScale by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dot_scale",
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.48f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer {
                        scaleX = dotScale
                        scaleY = dotScale
                    }
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
