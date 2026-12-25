package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.icons.outlined.Stop
import com.example.ui.theme.AmberThink
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.EmeraldSync
import com.example.ui.theme.RoseError
import kotlin.math.abs
import kotlin.random.Random

data class BuildGameStatus(
    val isRunning: Boolean,
    val title: String,
    val detail: String,
    val progress: Float? = null,
    val isError: Boolean = false,
)

private data class GameItem(
    val id: Long,
    var xNorm: Float, // 0..1
    var yNorm: Float, // 0..1
    val speed: Float,
    val isSpark: Boolean, // true = catch for points, false = dodge bug
)

private const val GAME_PREFS = "studio_mini_game"
private const val KEY_BEST_SCORE = "orb_dodge_best"

/**
 * Ultra-lightweight 60fps Canvas mini-game ("Orb Dodge") designed for users to play
 * while AI generation or CI APK builds run. Shows the live build notification banner
 * and automatically PLAYS when the build runs and PAUSES when the build stops.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildWaitMiniGameSheet(
    buildStatus: BuildGameStatus,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(GAME_PREFS, Context.MODE_PRIVATE)
    }

    var bestScore by remember { mutableIntStateOf(prefs.getInt(KEY_BEST_SCORE, 0)) }
    var score by remember { mutableIntStateOf(0) }
    var shields by remember { mutableIntStateOf(3) }
    var playerX by remember { mutableFloatStateOf(0.5f) }
    var isGameOver by remember { mutableStateOf(false) }
    var userPaused by remember { mutableStateOf(false) }
    var wasRunning by remember { mutableStateOf(buildStatus.isRunning) }
    var autoPauseReason by remember { mutableStateOf<String?>(null) }
    var frameTick by remember { mutableLongStateOf(0L) }

    val items = remember { mutableStateListOf<GameItem>() }
    var nextId by remember { mutableLongStateOf(1L) }

    // Sync game PLAY / PAUSE strictly with live build start/stop transitions
    LaunchedEffect(buildStatus.isRunning) {
        if (wasRunning && !buildStatus.isRunning) {
            userPaused = true
            autoPauseReason = if (buildStatus.isError) {
                "Paused — build stopped with an issue"
            } else {
                "Paused — build finished!"
            }
        } else if (!wasRunning && buildStatus.isRunning) {
            userPaused = false
            autoPauseReason = null
        }
        wasRunning = buildStatus.isRunning
    }

    val isPlaying = !isGameOver && !userPaused

    fun restartGame() {
        items.clear()
        score = 0
        shields = 3
        playerX = 0.5f
        isGameOver = false
        userPaused = false
        autoPauseReason = null
    }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        var spawnAccum = 0f
        while (true) {
            withFrameNanos { nowNs ->
                if (lastNs == 0L) {
                    lastNs = nowNs
                    return@withFrameNanos
                }
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = nowNs

                val diff = 1f + (score / 120f).coerceAtMost(1.8f)
                spawnAccum += dt * diff
                if (spawnAccum >= 0.58f) {
                    spawnAccum = 0f
                    val isSpark = Random.nextFloat() < 0.44f
                    items.add(
                        GameItem(
                            id = nextId++,
                            xNorm = 0.08f + Random.nextFloat() * 0.84f,
                            yNorm = -0.05f,
                            speed = (if (isSpark) 0.40f else 0.48f) * diff,
                            isSpark = isSpark,
                        )
                    )
                }

                val iter = items.iterator()
                while (iter.hasNext()) {
                    val item = iter.next()
                    item.yNorm += item.speed * dt
                    val hitPlayer = item.yNorm in 0.80f..0.93f && abs(item.xNorm - playerX) < 0.11f
                    if (hitPlayer) {
                        iter.remove()
                        if (item.isSpark) {
                            score += 10
                            if (score > bestScore) {
                                bestScore = score
                                prefs.edit().putInt(KEY_BEST_SCORE, bestScore).apply()
                            }
                        } else {
                            shields -= 1
                            if (shields <= 0) {
                                isGameOver = true
                            }
                        }
                    } else if (item.yNorm > 1.08f) {
                        iter.remove()
                    }
                }
                frameTick++
            }
        }
    }

    val statusTint = when {
        buildStatus.isError -> RoseError
        buildStatus.isRunning -> CyanSpark
        else -> EmeraldSync
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
        ) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Orb Dodge", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Catch cyan Sparks · Dodge red Bugs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        userPaused = !userPaused
                        autoPauseReason = null
                    },
                    enabled = !isGameOver,
                    modifier = Modifier.testTag("game_play_pause_button"),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                        contentDescription = if (isPlaying) "Pause game" else "Resume game",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("game_close_button"),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close mini-game")
                }
            }

            // Live Build Notification Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = statusTint.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, statusTint.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("game_build_notification_banner"),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusTint),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = buildStatus.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (buildStatus.isRunning) "RUNNING" else if (buildStatus.isError) "STOPPED" else "DONE",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = statusTint,
                        )
                    }
                    Text(
                        text = buildStatus.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (buildStatus.isRunning) {
                        val prog = buildStatus.progress
                        if (prog != null && prog > 0f) {
                            LinearProgressIndicator(
                                progress = { prog.coerceIn(0f, 1f) },
                                color = statusTint,
                                trackColor = statusTint.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        } else {
                            LinearProgressIndicator(
                                color = statusTint,
                                trackColor = statusTint.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        }
                    }
                }
            }

            // HUD: Score, Best, Shields
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Score: $score",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                    color = CyanSpark,
                )
                Text(
                    text = "Best: $bestScore",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = AmberThink,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) { i ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (i < shields) EmeraldSync else MaterialTheme.colorScheme.outlineVariant),
                        )
                    }
                }
            }

            // 60fps Game Arena
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0A0F1E), Color(0xFF111A30))
                        )
                    )
                    .pointerInput(isPlaying) {
                        detectTapGestures { offset ->
                            if (size.width > 0) {
                                playerX = (offset.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                            }
                        }
                    }
                    .pointerInput(isPlaying) {
                        detectHorizontalDragGestures { change, _ ->
                            if (size.width > 0) {
                                playerX = (change.position.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                            }
                        }
                    }
                    .testTag("build_game_canvas"),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Read frameTick so Canvas redraws smoothly every frame without recomposing outer UI
                    @Suppress("UNUSED_EXPRESSION")
                    frameTick

                    // Subtle grid lines
                    val cols = 5
                    for (c in 1 until cols) {
                        val gx = size.width * (c / cols.toFloat())
                        drawLine(
                            color = Color.White.copy(alpha = 0.04f),
                            start = Offset(gx, 0f),
                            end = Offset(gx, size.height),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    // Falling items
                    for (item in items) {
                        val cx = item.xNorm * size.width
                        val cy = item.yNorm * size.height
                        if (item.isSpark) {
                            drawCircle(
                                color = CyanSpark.copy(alpha = 0.25f),
                                radius = 15.dp.toPx(),
                                center = Offset(cx, cy),
                            )
                            drawCircle(
                                color = CyanSpark,
                                radius = 8.dp.toPx(),
                                center = Offset(cx, cy),
                            )
                        } else {
                            val half = 11.dp.toPx()
                            drawRoundRect(
                                color = RoseError,
                                topLeft = Offset(cx - half, cy - half),
                                size = Size(half * 2, half * 2),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                            )
                        }
                    }

                    // Player orb
                    val px = playerX * size.width
                    val py = size.height * 0.87f
                    drawCircle(
                        color = EmeraldSync.copy(alpha = 0.28f),
                        radius = 22.dp.toPx(),
                        center = Offset(px, py),
                    )
                    drawCircle(
                        color = EmeraldSync,
                        radius = 12.dp.toPx(),
                        center = Offset(px, py),
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 4.dp.toPx(),
                        center = Offset(px, py),
                    )
                }

                // Pause / Game Over overlay
                if (userPaused || isGameOver) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xB3070B14)),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(20.dp),
                        ) {
                            Text(
                                text = when {
                                    isGameOver -> "Game Over"
                                    autoPauseReason != null -> autoPauseReason.orEmpty()
                                    else -> "Game Paused"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                            Text(
                                text = "Score $score · Best $bestScore",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = CyanSpark,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (!isGameOver) {
                                    Button(
                                        onClick = {
                                            userPaused = false
                                            autoPauseReason = null
                                        },
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Resume")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { restartGame() },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isGameOver) "Play Again" else "Restart")
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Tap or slide horizontally to move. Auto-pauses when the build finishes or stops.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
