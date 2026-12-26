package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class IdleInputAnimation(val label: String, val isAuto: Boolean = false) {
    AUTO_CYCLE("Auto Cycle (All 11)", isAuto = true),
    WINTER_FROST("Winter Frost"),
    AURORA_WAVE("Aurora Wave"),
    NEON_PULSE("Neon Pulse"),
    STARLIGHT_SHIMMER("Starlight Shimmer"),
    CYBER_SCANLINE("Cyber Scanline"),
    ORBIT_SPARK("Orbit Spark"),
    EQUALIZER_BREATH("Equalizer Breath"),
    RADAR_PING("Radar Ping"),
    EMBER_DRIFT("Ember Drift"),
    TYPEWRITER_HINT("Typewriter Hint"),
    MATRIX_GLINT("Matrix Glint");

    companion object {
        val EFFECTS: List<IdleInputAnimation> = entries.filterNot { it.isAuto }
    }
}

private const val UI_PREFS = "studio_idle_input_prefs"
private const val KEY_ANIM_MODE = "idle_input_animation"

fun loadIdleInputAnimation(context: Context): IdleInputAnimation {
    val saved = runCatching {
        context.applicationContext
            .getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ANIM_MODE, IdleInputAnimation.AUTO_CYCLE.name)
    }.getOrNull()
    return IdleInputAnimation.entries.firstOrNull { it.name == saved } ?: IdleInputAnimation.AUTO_CYCLE
}

fun saveIdleInputAnimation(context: Context, mode: IdleInputAnimation) {
    runCatching {
        context.applicationContext
            .getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ANIM_MODE, mode.name)
            .apply()
    }
}

private val IDLE_TYPEWRITER_HINTS = listOf(
    "Ask anything to build faster…",
    "Design a Compose screen with M3…",
    "Debug Kotlin or Firebase rules…",
    "Generate clean JSON schema…",
    "Summarize a doc or code file…",
    "Create an API blueprint…",
)

@Composable
fun rememberActiveIdleAnimation(
    selectedMode: IdleInputAnimation,
    isIdle: Boolean,
): IdleInputAnimation {
    var cycleIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(selectedMode, isIdle) {
        if (!isIdle || !selectedMode.isAuto) return@LaunchedEffect
        while (true) {
            delay(5200L)
            cycleIdx = (cycleIdx + 1) % IdleInputAnimation.EFFECTS.size
        }
    }
    return if (selectedMode.isAuto) {
        IdleInputAnimation.EFFECTS[cycleIdx]
    } else {
        selectedMode
    }
}

@Composable
fun rememberIdleHintText(
    activeAnimation: IdleInputAnimation,
    isIdle: Boolean,
    defaultHint: String,
): String {
    if (!isIdle) return defaultHint
    var hintIdx by remember { mutableIntStateOf(0) }
    var visibleText by remember { mutableStateOf(defaultHint) }

    LaunchedEffect(activeAnimation, isIdle) {
        if (!isIdle) {
            visibleText = defaultHint
            return@LaunchedEffect
        }
        if (activeAnimation == IdleInputAnimation.TYPEWRITER_HINT) {
            while (true) {
                val target = IDLE_TYPEWRITER_HINTS[hintIdx % IDLE_TYPEWRITER_HINTS.size]
                for (len in 1..target.length) {
                    visibleText = target.substring(0, len)
                    delay(38L)
                }
                delay(1600L)
                for (len in target.length downTo 1) {
                    visibleText = target.substring(0, len)
                    delay(18L)
                }
                hintIdx++
                delay(220L)
            }
        } else {
            visibleText = IDLE_TYPEWRITER_HINTS[hintIdx % IDLE_TYPEWRITER_HINTS.size]
            while (true) {
                delay(5200L)
                hintIdx = (hintIdx + 1) % IDLE_TYPEWRITER_HINTS.size
                visibleText = IDLE_TYPEWRITER_HINTS[hintIdx]
            }
        }
    }
    return visibleText
}

/**
 * Draws sleek, zero-recomposition animated effects around/across the chat input
 * strictly while the user is not typing. Instantly turns off when typing begins.
 */
fun Modifier.idlePromptAnimation(
    enabled: Boolean,
    animation: IdleInputAnimation,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    cornerRadius: Dp = 22.dp,
): Modifier = composed {
    if (!enabled) return@composed this

    val transition = rememberInfiniteTransition(label = "idle_prompt_anim")
    val phaseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "idle_phase",
    )
    val pulseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "idle_pulse",
    )

    this.drawWithContent {
        drawContent()
        val p = phaseState.value
        val b = pulseState.value
        val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
        val strokePx = 1.6.dp.toPx()

        when (animation) {
            IdleInputAnimation.WINTER_FROST -> {
                val iceBlue = Color(0xFF93C5FD)
                val glacier = Color(0xFFDBEAFE)
                // Soft frosty inner rim vignette
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            iceBlue.copy(alpha = 0.22f + 0.08f * b),
                            Color.Transparent,
                            glacier.copy(alpha = 0.18f + 0.08f * b),
                        ),
                    ),
                    cornerRadius = cr,
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            glacier.copy(alpha = 0.85f),
                            iceBlue.copy(alpha = 0.55f + 0.25f * b),
                            Color(0xFF60A5FA).copy(alpha = 0.8f),
                            glacier.copy(alpha = 0.85f),
                        ),
                    ),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx * 1.25f),
                )
                // Corner frost fern/crystal branches (left & right corners)
                val branchLen = 11.dp.toPx()
                val corners = listOf(
                    Triple(Offset(14.dp.toPx(), 10.dp.toPx()), 0f, 1f),
                    Triple(Offset(size.width - 14.dp.toPx(), 10.dp.toPx()), PI.toFloat(), 1f),
                    Triple(Offset(14.dp.toPx(), size.height - 10.dp.toPx()), 0f, -1f),
                    Triple(Offset(size.width - 14.dp.toPx(), size.height - 10.dp.toPx()), PI.toFloat(), -1f),
                )
                for ((origin, baseAngle, yFlip) in corners) {
                    val alpha = 0.42f + 0.28f * b
                    for (arm in 0..2) {
                        val ang = baseAngle + (arm * 0.55f - 0.35f) * yFlip
                        val tip = Offset(
                            origin.x + cos(ang) * branchLen,
                            origin.y + sin(ang) * branchLen,
                        )
                        drawLine(
                            color = glacier.copy(alpha = alpha),
                            start = origin,
                            end = tip,
                            strokeWidth = 1.2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        val mid = Offset((origin.x + tip.x) * 0.55f, (origin.y + tip.y) * 0.55f)
                        val twigLen = branchLen * 0.42f
                        drawLine(
                            color = iceBlue.copy(alpha = alpha),
                            start = mid,
                            end = Offset(mid.x + cos(ang + 0.7f) * twigLen, mid.y + sin(ang + 0.7f) * twigLen),
                            strokeWidth = 0.9.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = iceBlue.copy(alpha = alpha),
                            start = mid,
                            end = Offset(mid.x + cos(ang - 0.7f) * twigLen, mid.y + sin(ang - 0.7f) * twigLen),
                            strokeWidth = 0.9.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
                // Drifting micro snow crystals
                for (i in 0 until 7) {
                    val seed = i * 0.143f
                    val sx = ((seed + sin((p + seed) * 2 * PI).toFloat() * 0.03f) * size.width)
                        .coerceIn(10f, size.width - 10f)
                    val sy = (((p + seed * 1.7f) % 1f) * size.height)
                    val flakeAlpha = (0.35f + 0.4f * sin((p * 2 + seed) * PI).toFloat().coerceAtLeast(0f))
                    drawCircle(
                        color = Color.White.copy(alpha = flakeAlpha),
                        radius = (1.1f + (i % 3) * 0.45f).dp.toPx(),
                        center = Offset(sx, sy),
                    )
                }
            }

            IdleInputAnimation.AURORA_WAVE -> {
                val shift = p * size.width * 2f
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(primary.copy(0.25f), secondary.copy(0.85f), tertiary.copy(0.75f), primary.copy(0.25f)),
                        start = Offset(shift - size.width, 0f),
                        end = Offset(shift, size.height),
                    ),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx * 1.15f),
                )
            }

            IdleInputAnimation.NEON_PULSE -> {
                val alpha = 0.25f + 0.6f * b
                drawRoundRect(
                    color = secondary.copy(alpha = alpha * 0.3f),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx * 2.8f),
                )
                drawRoundRect(
                    color = secondary.copy(alpha = alpha),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx),
                )
            }

            IdleInputAnimation.STARLIGHT_SHIMMER -> {
                val x = -size.width * 0.4f + p * (size.width * 1.8f)
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.14f),
                            primary.copy(alpha = 0.22f),
                            Color.Transparent,
                        ),
                        start = Offset(x, 0f),
                        end = Offset(x + size.width * 0.38f, size.height),
                    ),
                    cornerRadius = cr,
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, primary.copy(alpha = 0.7f), Color.Transparent),
                        startX = x,
                        endX = x + size.width * 0.35f,
                    ),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx),
                )
            }

            IdleInputAnimation.CYBER_SCANLINE -> {
                val scanX = p * size.width
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, secondary.copy(alpha = 0.75f), Color.Transparent),
                    ),
                    start = Offset(scanX, 6.dp.toPx()),
                    end = Offset(scanX, size.height - 6.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawRoundRect(
                    color = primary.copy(alpha = 0.28f + 0.25f * b),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx * 0.85f),
                )
            }

            IdleInputAnimation.ORBIT_SPARK -> {
                val perim = 2f * (size.width + size.height)
                val dist = p * perim
                val inset = strokePx * 0.6f
                val bx: Float
                val by: Float
                when {
                    dist < size.width -> {
                        bx = dist; by = inset
                    }
                    dist < size.width + size.height -> {
                        bx = size.width - inset; by = dist - size.width
                    }
                    dist < 2f * size.width + size.height -> {
                        bx = size.width - (dist - size.width - size.height); by = size.height - inset
                    }
                    else -> {
                        bx = inset; by = size.height - (dist - 2f * size.width - size.height)
                    }
                }
                drawRoundRect(
                    color = primary.copy(alpha = 0.28f),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx * 0.8f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(0.95f), secondary.copy(0.8f), Color.Transparent),
                        center = Offset(bx, by),
                        radius = 16.dp.toPx(),
                    ),
                    radius = 16.dp.toPx(),
                    center = Offset(bx, by),
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.dp.toPx(),
                    center = Offset(bx, by),
                )
            }

            IdleInputAnimation.EQUALIZER_BREATH -> {
                val barCount = 4
                val baseX = size.width - 28.dp.toPx()
                val centerY = size.height / 2f
                for (i in 0 until barCount) {
                    val h = (4f + 8f * ((sin(p * 2 * PI + i * 1.1) * 0.5 + 0.5).toFloat())).dp.toPx()
                    val x = baseX + i * 5.dp.toPx()
                    drawLine(
                        color = primary.copy(alpha = 0.65f),
                        start = Offset(x, centerY - h / 2f),
                        end = Offset(x, centerY + h / 2f),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                drawRoundRect(
                    color = primary.copy(alpha = 0.35f + 0.25f * b),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx * 0.9f),
                )
            }

            IdleInputAnimation.RADAR_PING -> {
                val cx = 22.dp.toPx()
                val cy = size.height / 2f
                val r1 = 6.dp.toPx() + p * 34.dp.toPx()
                val r2 = 6.dp.toPx() + ((p + 0.5f) % 1f) * 34.dp.toPx()
                drawCircle(
                    color = secondary.copy(alpha = (1f - p) * 0.55f),
                    radius = r1,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
                val p2 = (p + 0.5f) % 1f
                drawCircle(
                    color = primary.copy(alpha = (1f - p2) * 0.45f),
                    radius = r2,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.2.dp.toPx()),
                )
                drawRoundRect(
                    color = secondary.copy(alpha = 0.35f),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx * 0.85f),
                )
            }

            IdleInputAnimation.EMBER_DRIFT -> {
                val angle = p * 2.0 * PI
                val sx = (cos(angle) * 0.5 + 0.5).toFloat() * size.width
                val ex = (sin(angle) * 0.5 + 0.5).toFloat() * size.width
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(tertiary.copy(0.85f), Color(0xFFFF7043).copy(0.6f), primary.copy(0.75f)),
                        start = Offset(sx, 0f),
                        end = Offset(ex, size.height),
                    ),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx * 1.1f),
                )
            }

            IdleInputAnimation.TYPEWRITER_HINT -> {
                val cursorAlpha = if (b > 0.45f) 0.85f else 0.15f
                drawRoundRect(
                    color = primary.copy(alpha = 0.38f + 0.25f * b),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx * 0.9f),
                )
                drawLine(
                    color = secondary.copy(alpha = cursorAlpha),
                    start = Offset(size.width - 14.dp.toPx(), size.height * 0.32f),
                    end = Offset(size.width - 14.dp.toPx(), size.height * 0.68f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            IdleInputAnimation.MATRIX_GLINT -> {
                val halfW = size.width / 2f
                val span = p * halfW
                drawLine(
                    color = secondary.copy(alpha = 0.85f * (1f - p * 0.4f)),
                    start = Offset(12.dp.toPx() + span * 0.25f, 1.dp.toPx()),
                    end = Offset(12.dp.toPx() + span, 1.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = primary.copy(alpha = 0.85f * (1f - p * 0.4f)),
                    start = Offset(size.width - 12.dp.toPx() - span, size.height - 1.dp.toPx()),
                    end = Offset(size.width - 12.dp.toPx() - span * 0.25f, size.height - 1.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawRoundRect(
                    color = primary.copy(alpha = 0.22f),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx * 0.7f),
                )
            }

            IdleInputAnimation.AUTO_CYCLE -> Unit
        }
    }
}
