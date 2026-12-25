package com.example.ui.components

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.EmeraldSync
import com.example.ui.theme.IndigoPrism
import kotlinx.coroutines.delay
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
        initialValue = 0.88f,
        targetValue = 1.12f,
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
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_x",
    )

    var stepIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(steps) {
        if (steps.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(1100L)
            stepIndex = (stepIndex + 1) % steps.size
        }
    }

    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(bg),
    ) {
        // Atmospheric radial nebula
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.42f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CyanSpark.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.65f,
                ),
                radius = size.minDimension * 0.65f,
                center = Offset(cx, cy),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(IndigoPrism.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(cx + size.width * 0.22f, cy + size.height * 0.18f),
                    radius = size.minDimension * 0.5f,
                ),
                radius = size.minDimension * 0.5f,
                center = Offset(cx + size.width * 0.22f, cy + size.height * 0.18f),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .fillMaxWidth(),
        ) {
            // Multi-ring orbital animation
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(168.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension * 0.46f
                    val midR = size.minDimension * 0.34f
                    val innerR = size.minDimension * 0.22f

                    // Subtle base rings
                    drawCircle(
                        color = CyanSpark.copy(alpha = 0.12f),
                        radius = outerR,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    drawCircle(
                        color = IndigoPrism.copy(alpha = 0.16f),
                        radius = midR,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )

                    // Outer sweeping arc
                    drawArc(
                        color = CyanSpark,
                        startAngle = outerAngle,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = Offset(center.x - outerR, center.y - outerR),
                        size = Size(outerR * 2f, outerR * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                    // Mid counter-rotating arc
                    drawArc(
                        color = IndigoPrism,
                        startAngle = midAngle,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(center.x - midR, center.y - midR),
                        size = Size(midR * 2f, midR * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                    // Inner pulsing halo
                    drawCircle(
                        color = EmeraldSync.copy(alpha = 0.16f),
                        radius = innerR * innerPulse * 1.15f,
                        center = center,
                    )

                    // Orbiting satellite nodes
                    val outerRad = outerAngle * (PI / 180.0)
                    drawCircle(
                        color = CyanSpark,
                        radius = 5.dp.toPx(),
                        center = Offset(
                            center.x + (outerR * cos(outerRad)).toFloat(),
                            center.y + (outerR * sin(outerRad)).toFloat(),
                        ),
                    )
                    val midRad = midAngle * (PI / 180.0)
                    drawCircle(
                        color = EmeraldSync,
                        radius = 4.5.dp.toPx(),
                        center = Offset(
                            center.x + (midR * cos(midRad)).toFloat(),
                            center.y + (midR * sin(midRad)).toFloat(),
                        ),
                    )
                    val oppRad = (outerAngle + 180f) * (PI / 180.0)
                    drawCircle(
                        color = IndigoPrism,
                        radius = 3.5.dp.toPx(),
                        center = Offset(
                            center.x + (outerR * cos(oppRad)).toFloat(),
                            center.y + (outerR * sin(oppRad)).toFloat(),
                        ),
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(62.dp)
                        .graphicsLayer {
                            scaleX = innerPulse
                            scaleY = innerPulse
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(CyanSpark.copy(alpha = 0.25f), IndigoPrism.copy(alpha = 0.30f))
                            )
                        ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            // Shimmer progress rail
            Canvas(
                modifier = Modifier
                    .width(210.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50)),
            ) {
                drawRect(color = primary.copy(alpha = 0.16f))
                val barW = size.width * 0.42f
                val startX = (size.width * shimmerX) - (barW / 2f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, CyanSpark, IndigoPrism, EmeraldSync, Color.Transparent),
                        startX = startX,
                        endX = startX + barW,
                    ),
                )
            }

            // Animated status pill
            if (steps.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .graphicsLayer {
                                    alpha = 0.55f + (innerPulse - 0.88f) * 1.8f
                                }
                                .clip(CircleShape)
                                .background(EmeraldSync),
                        )
                        Spacer(Modifier.width(10.dp))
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
                                color = MaterialTheme.colorScheme.onSurface,
                            )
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
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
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
