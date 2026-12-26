package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.icons.outlined.OpenInNew
import com.example.ui.icons.outlined.Stop
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class FrostHazard(
    val x: Float, // 0..1
    val y: Float, // 0..1
    val vx: Float,
    val vy: Float,
    val isStar: Boolean,
)

/**
 * Interactive winter-frost ice-rink mini-game rendered directly inside the floating
 * chat composer pill while the AI is generating (with 1-tap X dismiss and live Stop).
 */
@Composable
fun InlineFrostGameComposer(
    isRunning: Boolean,
    elapsedSeconds: Int,
    onDismiss: () -> Unit,
    onStopGeneration: () -> Unit,
    onExpandFullGame: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var playerX by remember { mutableFloatStateOf(0.5f) }
    var score by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(0) }
    val entities = remember { mutableStateListOf<FrostHazard>() }

    val transition = rememberInfiniteTransition(label = "frost_composer_shimmer")
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "frost_shimmer",
    )

    LaunchedEffect(isRunning) {
        if (!isRunning) return@LaunchedEffect
        var tick = 0
        while (true) {
            delay(32L)
            tick++
            if (tick % 18 == 0 && entities.size < 7) {
                val isStar = Random.nextFloat() < 0.42f
                entities.add(
                    FrostHazard(
                        x = 0.08f + Random.nextFloat() * 0.84f,
                        y = -0.05f,
                        vx = (Random.nextFloat() - 0.5f) * 0.008f,
                        vy = if (isStar) 0.017f else 0.022f + Random.nextFloat() * 0.012f,
                        isStar = isStar,
                    )
                )
            }
            val playerY = 0.72f
            for (i in entities.indices.reversed()) {
                val e = entities[i]
                val nx = (e.x + e.vx).coerceIn(0.05f, 0.95f)
                val ny = e.y + e.vy
                if (ny > 1.15f) {
                    entities.removeAt(i)
                    continue
                }
                val hit = abs(nx - playerX) < 0.085f && abs(ny - playerY) < 0.2f
                if (hit) {
                    if (e.isStar) {
                        score += 10
                        if (score > bestScore) bestScore = score
                    } else {
                        score = (score - 5).coerceAtLeast(0)
                    }
                    entities.removeAt(i)
                } else {
                    entities[i] = e.copy(x = nx, y = ny)
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFFDBEAFE),
        border = BorderStroke(1.5.dp, Color(0xFF60A5FA).copy(alpha = 0.75f + 0.2f * shimmer)),
        modifier = modifier
            .fillMaxWidth()
            .height(106.dp)
            .testTag("inline_frost_game_composer"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        playerX = (playerX + dragAmount / w).coerceIn(0.09f, 0.91f)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        playerX = (offset.x / w).coerceIn(0.09f, 0.91f)
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Icy winter rink gradient
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF93C5FD),
                            Color(0xFFDBEAFE),
                            Color(0xFFEFF6FF),
                            Color(0xFFBFDBFE),
                        )
                    ),
                    cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx()),
                )

                // Subtle ice rink center circle & skate arc lines
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f),
                    radius = h * 0.36f,
                    center = Offset(w * 0.5f, h * 0.52f),
                    style = Stroke(width = 1.6.dp.toPx()),
                )
                drawLine(
                    color = Color(0xFF60A5FA).copy(alpha = 0.28f),
                    start = Offset(w * 0.5f, 6.dp.toPx()),
                    end = Offset(w * 0.5f, h - 6.dp.toPx()),
                    strokeWidth = 1.4.dp.toPx(),
                )

                // Corner crystalline frost branches
                val corners = listOf(
                    Offset(12.dp.toPx(), 12.dp.toPx()) to 0f,
                    Offset(w - 12.dp.toPx(), 12.dp.toPx()) to PI.toFloat(),
                    Offset(12.dp.toPx(), h - 12.dp.toPx()) to 0f,
                    Offset(w - 12.dp.toPx(), h - 12.dp.toPx()) to PI.toFloat(),
                )
                for ((origin, baseAng) in corners) {
                    val yFlip = if (origin.y > h / 2f) -1f else 1f
                    for (arm in 0..2) {
                        val ang = baseAng + (arm * 0.55f - 0.35f) * yFlip
                        val len = 16.dp.toPx()
                        val tip = Offset(origin.x + cos(ang) * len, origin.y + sin(ang) * len)
                        drawLine(
                            color = Color.White.copy(alpha = 0.72f),
                            start = origin,
                            end = tip,
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }

                // Moving pucks (dodge) & gold snowflakes (collect)
                for (e in entities) {
                    val cx = e.x * w
                    val cy = e.y * h
                    if (e.isStar) {
                        drawCircle(
                            color = Color(0xFFF59E0B).copy(alpha = 0.25f),
                            radius = 10.dp.toPx(),
                            center = Offset(cx, cy),
                        )
                        drawCircle(
                            color = Color(0xFFF59E0B),
                            radius = 5.5.dp.toPx(),
                            center = Offset(cx, cy),
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 2.dp.toPx(),
                            center = Offset(cx - 1.5f, cy - 1.5f),
                        )
                    } else {
                        // Mini rival skater puck
                        drawOval(
                            color = Color(0xFF1E3A8A).copy(alpha = 0.22f),
                            topLeft = Offset(cx - 9.dp.toPx(), cy + 3.dp.toPx()),
                            size = Size(18.dp.toPx(), 6.dp.toPx()),
                        )
                        drawCircle(
                            color = Color(0xFFEF4444),
                            radius = 7.dp.toPx(),
                            center = Offset(cx, cy),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.85f),
                            radius = 3.dp.toPx(),
                            center = Offset(cx, cy - 1.dp.toPx()),
                        )
                    }
                }

                // Player skater gliding along bottom rink
                val px = playerX * w
                val py = h * 0.72f
                // Shadow
                drawOval(
                    color = Color(0xFF1E3A8A).copy(alpha = 0.28f),
                    topLeft = Offset(px - 13.dp.toPx(), py + 7.dp.toPx()),
                    size = Size(26.dp.toPx(), 7.dp.toPx()),
                )
                // Body
                drawCircle(
                    color = Color(0xFF2563EB),
                    radius = 10.dp.toPx(),
                    center = Offset(px, py),
                )
                // Knit hat highlight
                drawCircle(
                    color = Color(0xFFDBEAFE),
                    radius = 5.5.dp.toPx(),
                    center = Offset(px, py - 5.dp.toPx()),
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.2.dp.toPx(),
                    center = Offset(px, py - 9.dp.toPx()),
                )

                // Shimmering snow specks
                for (i in 0 until 8) {
                    val sx = ((i * 0.125f) + 0.04f) * w
                    val sy = (((shimmer + i * 0.19f) % 1f)) * h
                    drawCircle(
                        color = Color.White.copy(alpha = 0.65f),
                        radius = (1.3f + (i % 2) * 0.6f).dp.toPx(),
                        center = Offset(sx, sy),
                    )
                }
            }

            // Score + status pill (top-left)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 12.dp, top = 8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF0F172A).copy(alpha = 0.72f),
                ) {
                    Text(
                        text = if (isRunning) "❄ $score · ${elapsedSeconds}s" else "❄ Score $score · Best $bestScore",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }

            // Top-right Expand to Full-Screen Arcade & Dismiss buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 4.dp, top = 2.dp),
            ) {
                if (onExpandFullGame != null) {
                    IconButton(
                        onClick = onExpandFullGame,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color(0xFF0F172A).copy(alpha = 0.85f),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.testTag("expand_inline_game_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.OpenInNew,
                            contentDescription = "Open full-size arcade",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.88f),
                        contentColor = Color(0xFF0F172A),
                    ),
                    modifier = Modifier.testTag("dismiss_inline_frost_game_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Hide frost game",
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // Live circular Stop generation button (bottom-right, just like the screenshot!)
            if (isRunning) {
                IconButton(
                    onClick = onStopGeneration,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color(0xFF0F172A),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 2.dp)
                        .testTag("inline_game_stop_generation_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Stop,
                        contentDescription = "Stop generation",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
