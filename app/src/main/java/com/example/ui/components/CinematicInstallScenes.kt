package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.example.R
import com.example.core.InstallTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Distinct, curated palette metadata for each of the 7 full-screen cinematic themes
 * so every update screen looks and feels completely different—never the same shape recolored.
 */
data class CinematicThemePalette(
    val theme: InstallTheme,
    val shortLabel: String,
    val topColor: Color,
    val midColor: Color,
    val bottomColor: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val cardAlpha: Float = 0.72f,
    val isLightSky: Boolean = false,
)

fun paletteForTheme(theme: InstallTheme): CinematicThemePalette = when (theme) {
    InstallTheme.ROCKET_MISSION -> CinematicThemePalette(
        theme = theme,
        shortLabel = "Rocket",
        topColor = Color(0xFF030714),
        midColor = Color(0xFF0B1936),
        bottomColor = Color(0xFF1F1B33),
        primary = Color(0xFFFF7A18),
        secondary = Color(0xFF38BDF8),
        tertiary = Color(0xFFFFE58F),
    )
    InstallTheme.BATTLEFIELD -> CinematicThemePalette(
        theme = theme,
        shortLabel = "Battlefield",
        topColor = Color(0xFF0E140F),
        midColor = Color(0xFF1D2218),
        bottomColor = Color(0xFF281A10),
        primary = Color(0xFFF59E0B),
        secondary = Color(0xFF4ADE80),
        tertiary = Color(0xFFEF4444),
    )
    InstallTheme.SPACE_PETROL -> CinematicThemePalette(
        theme = theme,
        shortLabel = "Space Fuel",
        topColor = Color(0xFF04081A),
        midColor = Color(0xFF0A1D36),
        bottomColor = Color(0xFF062933),
        primary = Color(0xFF06B6D4),
        secondary = Color(0xFF34D399),
        tertiary = Color(0xFFE2E8F0),
    )
    InstallTheme.KITE_FLYING -> CinematicThemePalette(
        theme = theme,
        shortLabel = "Kite Kids",
        topColor = Color(0xFF0284C7),
        midColor = Color(0xFF38BDF8),
        bottomColor = Color(0xFFFDBA74),
        primary = Color(0xFFFB7185),
        secondary = Color(0xFFFACC15),
        tertiary = Color(0xFF22C55E),
        cardAlpha = 0.80f,
        isLightSky = true,
    )
    InstallTheme.MOTO_RACING -> CinematicThemePalette(
        theme = theme,
        shortLabel = "Moto Race",
        topColor = Color(0xFF0C051C),
        midColor = Color(0xFF250B38),
        bottomColor = Color(0xFF160824),
        primary = Color(0xFFEC4899),
        secondary = Color(0xFF22D3EE),
        tertiary = Color(0xFFFBBF24),
    )
    InstallTheme.CAR_MANUFACTURING -> CinematicThemePalette(
        theme = theme,
        shortLabel = "Car Factory",
        topColor = Color(0xFF0B1117),
        midColor = Color(0xFF162230),
        bottomColor = Color(0xFF1E1914),
        primary = Color(0xFFFACC15),
        secondary = Color(0xFF38BDF8),
        tertiary = Color(0xFFFB923C),
    )
    InstallTheme.JARVIS_CORE -> CinematicThemePalette(
        theme = theme,
        shortLabel = "Jarvis AI",
        topColor = Color(0xFF020812),
        midColor = Color(0xFF061A2E),
        bottomColor = Color(0xFF030E1C),
        primary = Color(0xFF00F0FF),
        secondary = Color(0xFF38BDF8),
        tertiary = Color(0xFFF59E0B),
    )
}

/**
 * Full-screen animated backdrop spanning edge-to-edge behind the entire Update & Installation page.
 * Each of the 7 themes draws a genuinely unique animated environment with distinct geometry.
 */
fun artworkResForTheme(theme: InstallTheme): Int = when (theme) {
    InstallTheme.ROCKET_MISSION -> R.drawable.img_theme_rocket
    InstallTheme.BATTLEFIELD -> R.drawable.img_theme_battlefield
    InstallTheme.SPACE_PETROL -> R.drawable.img_theme_space_fuel
    InstallTheme.KITE_FLYING -> R.drawable.img_theme_kite_kids
    InstallTheme.MOTO_RACING -> R.drawable.img_theme_moto_race
    InstallTheme.CAR_MANUFACTURING -> R.drawable.img_theme_car_factory
    InstallTheme.JARVIS_CORE -> R.drawable.img_theme_jarvis_core
}

@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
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
}

@Composable
fun CinematicFullScreenBackdrop(
    theme: InstallTheme,
    modifier: Modifier = Modifier,
) {
    val palette = paletteForTheme(theme)
    val transition = rememberInfiniteTransition(label = "cine_bg_${theme.name}")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "cine_t",
    )
    val fast by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "cine_fast",
    )
    val sway by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cine_sway",
    )
    val stars = remember(theme) {
        val rng = Random(theme.ordinal * 997 + 17)
        List(44) { Triple(rng.nextFloat(), rng.nextFloat(), 1.2f + rng.nextFloat() * 2.8f) }
    }

    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()
    val artworkRes = artworkResForTheme(theme)
    val previewPainter = if (LocalInspectionMode.current) painterResource(artworkRes) else null

    androidx.compose.runtime.LaunchedEffect(theme) {
        val nextTheme = InstallTheme.entries[(theme.ordinal + 1) % InstallTheme.entries.size]
        val req = ImageRequest.Builder(context)
            .data(artworkResForTheme(nextTheme))
            .build()
        context.imageLoader.enqueue(req)
    }

    val kenBurns by if (!reducedMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(18000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "cine_kb",
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }
    val glowParticles = remember(theme) {
        val rng = Random(theme.ordinal * 1301 + 73)
        List(32) { Triple(rng.nextFloat(), rng.nextFloat(), 0.4f + rng.nextFloat() * 0.9f) }
    }
    val motionT = if (reducedMotion) 0.25f else t
    val motionFast = if (reducedMotion) 0.25f else fast
    val motionSway = if (reducedMotion) 0.5f else sway

    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        // Layer 1a: Instant gradient fallback while WebP decodes (zero flash)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(listOf(palette.topColor, palette.midColor, palette.bottomColor)),
                size = size,
            )
        }

        // Layer 1b: High-resolution 9:16 artwork with continuous 18s Ken Burns zoom & parallax drift
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(artworkRes)
                .crossfade(true)
                .build(),
            contentDescription = "${palette.shortLabel} cinematic backdrop",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scale = if (kenBurns < 0.5f) {
                        1f + (kenBurns / 0.5f) * 0.07f
                    } else {
                        1.07f + ((kenBurns - 0.5f) / 0.5f) * 0.03f
                    }
                    val txFrac = if (kenBurns < 0.5f) {
                        -(kenBurns / 0.5f) * 0.012f
                    } else {
                        -0.012f + ((kenBurns - 0.5f) / 0.5f) * 0.022f
                    }
                    val tyFrac = if (kenBurns < 0.5f) {
                        -(kenBurns / 0.5f) * 0.015f
                    } else {
                        -0.015f + ((kenBurns - 0.5f) / 0.5f) * 0.010f
                    }
                    scaleX = scale
                    scaleY = scale
                    translationX = size.width * txFrac
                    translationY = size.height * tyFrac
                },
        )

        // Layer 2: Live 60fps BlendMode.Screen particles + theme motion accents + vignette scrim
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (i in glowParticles.indices) {
                val (px, py, sp) = glowParticles[i]
                val driftY = if (
                    theme == InstallTheme.ROCKET_MISSION ||
                    theme == InstallTheme.BATTLEFIELD ||
                    theme == InstallTheme.CAR_MANUFACTURING
                ) {
                    (py - motionT * sp * 0.95f + 2f) % 1f
                } else {
                    (py + motionT * sp * 0.28f) % 1f
                }
                val driftX = (px + sin((motionT * 2f + i * 0.43f) * PI).toFloat() * 0.03f + 1f) % 1f
                val pulseA = 0.18f + 0.24f * kotlin.math.abs(sin((motionFast * 2f + i * 0.7f) * PI).toFloat())
                val r = (4f + (i % 6) * 4.5f).dp.toPx() * (0.7f + 0.35f * motionSway)
                val color = when (i % 3) {
                    0 -> palette.primary
                    1 -> palette.secondary
                    else -> palette.tertiary
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = pulseA), Color.Transparent),
                        center = Offset(driftX * w, driftY * h),
                        radius = r,
                    ),
                    radius = r,
                    center = Offset(driftX * w, driftY * h),
                    blendMode = BlendMode.Screen,
                )
            }
            for ((sx, sy, sr) in stars.take(30)) {
                val y = ((sy - motionT * 0.38f * (sr / 3f)) % 1f + 1f) % 1f
                val a = 0.32f + 0.50f * kotlin.math.abs(sin((motionFast * 2f + sx * 9f) * PI).toFloat())
                drawCircle(
                    color = palette.tertiary.copy(alpha = a),
                    radius = (sr * 0.65f).dp.toPx(),
                    center = Offset(sx * w, y * h),
                    blendMode = BlendMode.Screen,
                )
            }
            when (theme) {
                InstallTheme.MOTO_RACING -> {
                    for (i in 0 until 8) {
                        val sx = ((motionFast * 1.4f + i * 0.22f) % 1f) * w
                        val sy = h * (0.56f + (i % 4) * 0.10f)
                        drawLine(
                            color = (if (i % 2 == 0) palette.primary else palette.secondary).copy(alpha = 0.38f),
                            start = Offset(sx, sy),
                            end = Offset(sx - 60.dp.toPx(), sy + 18.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            blendMode = BlendMode.Screen,
                        )
                    }
                }
                InstallTheme.JARVIS_CORE -> {
                    val scanY = motionFast * h
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, palette.primary.copy(alpha = 0.45f), Color.Transparent)
                        ),
                        start = Offset(0f, scanY),
                        end = Offset(w, scanY),
                        strokeWidth = 2.dp.toPx(),
                        blendMode = BlendMode.Screen,
                    )
                }
                InstallTheme.KITE_FLYING -> {
                    for (i in 0 until 3) {
                        val wy = h * (0.16f + i * 0.15f)
                        val off = (motionT * w * 1.2f + i * 110f) % (w + 180f) - 90f
                        val wind = Path().apply {
                            moveTo(off - 90f, wy)
                            quadraticBezierTo(off, wy - 20f * motionSway, off + 90f, wy)
                        }
                        drawPath(
                            wind,
                            Color.White.copy(alpha = 0.34f),
                            style = Stroke(2.dp.toPx(), cap = StrokeCap.Round),
                            blendMode = BlendMode.Screen,
                        )
                    }
                }
                InstallTheme.ROCKET_MISSION -> {
                    for (i in 0 until 10) {
                        val px = w * (0.42f + (i % 5) * 0.04f) + sin((motionFast * 3f + i) * PI).toFloat() * 14.dp.toPx()
                        val py = h * (0.92f - ((motionFast * 0.9f + i * 0.13f) % 0.48f))
                        drawCircle(
                            color = palette.primary.copy(alpha = 0.55f),
                            radius = (2f + (i % 3)).dp.toPx(),
                            center = Offset(px, py),
                            blendMode = BlendMode.Screen,
                        )
                    }
                }
                InstallTheme.BATTLEFIELD -> {
                    val sweepX = w * (0.15f + 0.70f * motionSway)
                    drawLine(
                        brush = Brush.verticalGradient(listOf(palette.primary.copy(alpha = 0.28f), Color.Transparent)),
                        start = Offset(sweepX, h * 0.65f),
                        end = Offset(sweepX + (motionSway - 0.5f) * 140.dp.toPx(), 0f),
                        strokeWidth = 34.dp.toPx(),
                        blendMode = BlendMode.Screen,
                    )
                }
                InstallTheme.CAR_MANUFACTURING -> {
                    val flash = if (motionFast > 0.86f || (motionFast > 0.42f && motionFast < 0.49f)) 0.55f else 0.12f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.tertiary.copy(alpha = flash), Color.Transparent),
                            center = Offset(w * 0.5f, h * 0.56f),
                            radius = w * 0.36f,
                        ),
                        radius = w * 0.36f,
                        center = Offset(w * 0.5f, h * 0.56f),
                        blendMode = BlendMode.Screen,
                    )
                }
                InstallTheme.SPACE_PETROL -> {
                    for (i in 0 until 8) {
                        val ox = w * (0.2f + (i * 0.09f))
                        val oy = h * (0.75f - ((motionT * 0.6f + i * 0.14f) % 0.5f))
                        drawCircle(
                            color = palette.primary.copy(alpha = 0.42f),
                            radius = (2.5f + (i % 3)).dp.toPx(),
                            center = Offset(ox, oy),
                            blendMode = BlendMode.Screen,
                        )
                    }
                }
            }

            // Vignette gradient scrim so tabular progress readout & status copy stay razor sharp
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = if (palette.isLightSky) 0.34f else 0.40f),
                        Color.Transparent,
                        Color.Black.copy(alpha = if (palette.isLightSky) 0.54f else 0.75f),
                    )
                ),
                size = size,
            )
        }
    }
}

private fun DrawScope.drawRocketBackdrop(
    w: Float, h: Float, t: Float, fast: Float, sway: Float,
    stars: List<Triple<Float, Float, Float>>, p: CinematicThemePalette,
) {
    // Twinkling & scrolling starfield streaming downward as the rocket ascends
    for ((sx, sy, sr) in stars) {
        val y = ((sy + t * (0.4f + sr * 0.25f)) % 1f) * h
        val alpha = (0.35f + 0.55f * ((sin((t * 8f + sx * 20f).toDouble()) + 1.0) / 2.0)).toFloat()
        drawCircle(Color.White.copy(alpha = alpha), sr, Offset(sx * w, y))
        if (sr > 2.6f) {
            drawLine(p.secondary.copy(alpha = 0.22f), Offset(sx * w, y - 26f), Offset(sx * w, y + 6f), 1.4f)
        }
    }
    // Glowing curved Earth horizon at bottom
    val earthR = w * 1.45f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(p.secondary.copy(alpha = 0.35f), p.secondary.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(w * 0.5f, h + earthR * 0.80f),
            radius = earthR * 1.08f,
        ),
        radius = earthR * 1.08f,
        center = Offset(w * 0.5f, h + earthR * 0.80f),
    )
    drawCircle(Color(0xFF0A244D), earthR, Offset(w * 0.5f, h + earthR * 0.85f))
    // Orbiting mini satellite near top
    val satX = (t * 1.3f % 1.2f - 0.1f) * w
    val satY = h * 0.12f + sin(t * 2f * PI).toFloat() * 14.dp.toPx()
    drawRect(p.secondary.copy(alpha = 0.7f), Offset(satX - 16.dp.toPx(), satY - 3.dp.toPx()), Size(32.dp.toPx(), 6.dp.toPx()))
    drawCircle(Color.White, 4.dp.toPx(), Offset(satX, satY))
    // Billowing rocket launch smoke plumes at bottom corners
    for (i in 0..9) {
        val cx = (i / 9f) * w + (sway - 0.5f) * 28.dp.toPx()
        val cy = h * 0.94f - ((i % 3) * 18.dp.toPx()) + sin((fast * 2f * PI + i).toDouble()).toFloat() * 10.dp.toPx()
        val r = (52 + (i % 4) * 18).dp.toPx()
        drawCircle(
            color = if (i in 3..6) p.primary.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.10f),
            radius = r,
            center = Offset(cx, cy),
        )
    }
    // Launch gantry tower silhouette on left edge
    val towerX = w * 0.08f
    drawLine(Color(0xFF334155).copy(alpha = 0.55f), Offset(towerX, h), Offset(towerX, h * 0.42f), 4.dp.toPx())
    drawLine(Color(0xFF334155).copy(alpha = 0.45f), Offset(towerX + 18.dp.toPx(), h), Offset(towerX + 18.dp.toPx(), h * 0.45f), 2.5.dp.toPx())
    for (k in 0..8) {
        val ry = h * (0.45f + k * 0.065f)
        drawLine(Color(0xFF475569).copy(alpha = 0.35f), Offset(towerX, ry), Offset(towerX + 18.dp.toPx(), ry + 14.dp.toPx()), 1.5.dp.toPx())
    }
}

private fun DrawScope.drawBattlefieldBackdrop(
    w: Float, h: Float, t: Float, fast: Float, sway: Float,
    stars: List<Triple<Float, Float, Float>>, p: CinematicThemePalette,
) {
    // Sweeping warzone searchlight beams across the full screen
    for (b in 0..2) {
        val baseX = w * (0.15f + b * 0.35f)
        val tipX = w * (0.2f + b * 0.28f) + sin((sway * PI + b * 1.6)).toFloat() * w * 0.32f
        val beam = Path().apply {
            moveTo(baseX - 10.dp.toPx(), h)
            lineTo(tipX - 58.dp.toPx(), 0f)
            lineTo(tipX + 58.dp.toPx(), 0f)
            lineTo(baseX + 10.dp.toPx(), h)
            close()
        }
        drawPath(
            beam,
            brush = Brush.verticalGradient(listOf(p.primary.copy(alpha = 0.02f), p.primary.copy(alpha = 0.14f))),
        )
    }
    // Tactical range grid + subtle radar rings
    val step = 44.dp.toPx()
    var gx = 0f
    while (gx < w) {
        drawLine(p.secondary.copy(alpha = 0.06f), Offset(gx, 0f), Offset(gx, h), 1f)
        gx += step
    }
    // Flying helicopter silhouette traversing screen
    val heliX = ((t * 1.25f) % 1.3f - 0.15f) * w
    val heliY = h * 0.16f + sin(t * 4f * PI).toFloat() * 8.dp.toPx()
    drawOval(Color(0xFF1F2937), Offset(heliX - 18.dp.toPx(), heliY - 7.dp.toPx()), Size(36.dp.toPx(), 14.dp.toPx()))
    drawLine(Color(0xFF374151), Offset(heliX - 38.dp.toPx(), heliY), Offset(heliX - 14.dp.toPx(), heliY), 3.dp.toPx())
    val rotorSpan = (24 + sin(fast * 24f * PI).toFloat() * 14).dp.toPx()
    drawLine(p.primary.copy(alpha = 0.8f), Offset(heliX - rotorSpan, heliY - 11.dp.toPx()), Offset(heliX + rotorSpan, heliY - 11.dp.toPx()), 2.dp.toPx())
    // Tracer bullet streaks across the battlefield
    for (i in 0..6) {
        val prog = (fast + i * 0.17f) % 1f
        val fromLeft = i % 2 == 0
        val sx = if (fromLeft) prog * w else (1f - prog) * w
        val sy = h * (0.28f + i * 0.09f) - prog * 40.dp.toPx()
        val dx = if (fromLeft) 38.dp.toPx() else -38.dp.toPx()
        drawLine(p.primary.copy(alpha = (1f - prog) * 0.65f), Offset(sx, sy), Offset(sx + dx, sy - 8.dp.toPx()), 2.4.dp.toPx(), StrokeCap.Round)
    }
    // Distant rising embers
    for ((sx, sy, sr) in stars.take(26)) {
        val ey = ((1f - ((sy + fast * 0.45f) % 1f)) * h)
        drawCircle(if (sr > 2.5f) p.tertiary.copy(alpha = 0.45f) else p.primary.copy(alpha = 0.45f), sr, Offset(sx * w, ey))
    }
    // Jagged mountain ridges at bottom
    val ridge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.82f)
        lineTo(w * 0.18f, h * 0.75f)
        lineTo(w * 0.36f, h * 0.84f)
        lineTo(w * 0.56f, h * 0.72f)
        lineTo(w * 0.78f, h * 0.80f)
        lineTo(w, h * 0.74f)
        lineTo(w, h)
        close()
    }
    drawPath(ridge, Color(0xFF0A0F0A).copy(alpha = 0.78f))
    // Distant warm flare glow behind ridge
    drawCircle(
        brush = Brush.radialGradient(listOf(p.primary.copy(alpha = 0.28f * (0.6f + 0.4f * sway)), Color.Transparent), Offset(w * 0.78f, h * 0.76f), 140.dp.toPx()),
        radius = 140.dp.toPx(),
        center = Offset(w * 0.78f, h * 0.76f),
    )
}

private fun DrawScope.drawSpaceFuelBackdrop(
    w: Float, h: Float, t: Float, fast: Float, sway: Float,
    stars: List<Triple<Float, Float, Float>>, p: CinematicThemePalette,
) {
    // Deep cosmic stars
    for ((sx, sy, sr) in stars) {
        val alpha = 0.35f + 0.5f * ((sin((t * 6f + sy * 15f).toDouble()) + 1.0) / 2.0).toFloat()
        drawCircle(Color.White.copy(alpha = alpha), sr, Offset(sx * w, sy * h))
    }
    // Giant ringed planet in upper-right corner
    val planetC = Offset(w * 0.88f, h * 0.18f)
    val planetR = 82.dp.toPx()
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF1D4ED8), Color(0xFF0F172A)), Offset(planetC.x - 24f, planetC.y - 24f), planetR * 1.4f),
        radius = planetR,
        center = planetC,
    )
    rotate(-18f, pivot = planetC) {
        drawOval(
            color = p.primary.copy(alpha = 0.42f),
            topLeft = Offset(planetC.x - planetR * 1.65f, planetC.y - 22.dp.toPx()),
            size = Size(planetR * 3.3f, 44.dp.toPx()),
            style = Stroke(width = 6.dp.toPx()),
        )
    }
    // Floating orbital fuel bubbles rising diagonally across screen
    for (i in 0..14) {
        val prog = (t + i * 0.08f) % 1f
        val bx = ((i * 73f + sin(prog * 2 * PI).toFloat() * 24f) % w)
        val by = h - prog * h
        val br = (5 + (i % 4) * 4).dp.toPx()
        drawCircle(p.primary.copy(alpha = 0.14f), br, Offset(bx, by))
        drawCircle(p.secondary.copy(alpha = 0.38f), br, Offset(bx, by), style = Stroke(1.4.dp.toPx()))
    }
    // Subtle orbital station solar panel wing along bottom-left
    val panelY = h * 0.83f + (sway - 0.5f) * 8.dp.toPx()
    drawRect(p.primary.copy(alpha = 0.25f), Offset(-10f, panelY), Size(w * 0.34f, 22.dp.toPx()))
    for (k in 0..5) {
        val px = k * (w * 0.06f)
        drawLine(p.tertiary.copy(alpha = 0.32f), Offset(px, panelY), Offset(px, panelY + 22.dp.toPx()), 1.5f)
    }
    // Curved glowing energy hose sweeping edge to edge at bottom
    val hose = Path().apply {
        moveTo(0f, h * 0.90f)
        cubicTo(w * 0.3f, h * 0.72f + sway * 24f, w * 0.7f, h * 0.96f - sway * 24f, w, h * 0.80f)
    }
    drawPath(hose, p.primary.copy(alpha = 0.28f), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
    drawPath(
        hose,
        p.secondary.copy(alpha = 0.65f),
        style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 24f), -fast * 160f)),
    )
}

private fun DrawScope.drawKiteFestivalBackdrop(
    w: Float, h: Float, t: Float, fast: Float, sway: Float, p: CinematicThemePalette,
) {
    // Warm golden glowing sun with soft sunbeams spreading across the full sky
    val sunC = Offset(w * 0.80f, h * 0.14f)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFFF7B2), Color(0xFFFDE047).copy(alpha = 0.45f), Color.Transparent), sunC, 165.dp.toPx()),
        radius = 165.dp.toPx(),
        center = sunC,
    )
    drawCircle(Color(0xFFFEF08A), 34.dp.toPx(), sunC)
    // Fluffy drifting white cumulus clouds across full width
    for (c in 0..4) {
        val cx = (((c * 0.28f + t * (0.14f + (c % 2) * 0.06f)) % 1.35f) - 0.18f) * w
        val cy = h * (0.14f + c * 0.12f)
        val sc = 0.75f + (c % 3) * 0.22f
        val cloudColor = Color.White.copy(alpha = 0.48f)
        drawCircle(cloudColor, 30.dp.toPx() * sc, Offset(cx, cy))
        drawCircle(cloudColor, 38.dp.toPx() * sc, Offset(cx + 28.dp.toPx() * sc, cy - 8.dp.toPx() * sc))
        drawCircle(cloudColor, 26.dp.toPx() * sc, Offset(cx + 58.dp.toPx() * sc, cy))
    }
    // Sweeping wind ribbons going all across the screen
    for (r in 0..4) {
        val ry = h * (0.20f + r * 0.14f)
        val offsetX = ((t * 1.4f + r * 0.22f) % 1.4f - 0.2f) * w
        val wind = Path().apply {
            moveTo(offsetX - 90.dp.toPx(), ry)
            cubicTo(
                offsetX - 30.dp.toPx(), ry - 18.dp.toPx() * (sway - 0.3f),
                offsetX + 30.dp.toPx(), ry + 18.dp.toPx() * (sway - 0.3f),
                offsetX + 95.dp.toPx(), ry,
            )
        }
        drawPath(wind, Color.White.copy(alpha = 0.35f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
    }
    // Multiple colorful floating kites high & low across the whole screen
    val kiteColors = listOf(Color(0xFFFB7185), Color(0xFFFACC15), Color(0xFFA855F7), Color(0xFF10B981))
    val anchors = listOf(Offset(w * 0.16f, h * 0.88f), Offset(w * 0.84f, h * 0.88f), Offset(w * 0.50f, h * 0.90f), Offset(w * 0.32f, h * 0.89f))
    val spots = listOf(Offset(w * 0.18f, h * 0.24f), Offset(w * 0.76f, h * 0.34f), Offset(w * 0.85f, h * 0.58f), Offset(w * 0.14f, h * 0.56f))
    for (i in kiteColors.indices) {
        val kc = Offset(
            spots[i].x + sin((sway * 2f * PI + i * 1.3)).toFloat() * 18.dp.toPx(),
            spots[i].y + cos((sway * PI + i * 0.9)).toFloat() * 12.dp.toPx(),
        )
        // Curved kite string
        val str = Path().apply {
            moveTo(anchors[i].x, anchors[i].y)
            quadraticBezierTo((anchors[i].x + kc.x) * 0.5f + 22f, (anchors[i].y + kc.y) * 0.5f, kc.x, kc.y + 18.dp.toPx())
        }
        drawPath(str, Color.White.copy(alpha = 0.45f), style = Stroke(1.3.dp.toPx()))
        // Diamond kite
        val kp = Path().apply {
            moveTo(kc.x, kc.y - 22.dp.toPx())
            lineTo(kc.x + 17.dp.toPx(), kc.y)
            lineTo(kc.x, kc.y + 22.dp.toPx())
            lineTo(kc.x - 17.dp.toPx(), kc.y)
            close()
        }
        drawPath(kp, kiteColors[i].copy(alpha = 0.86f))
        drawLine(Color.White.copy(alpha = 0.75f), Offset(kc.x, kc.y - 22.dp.toPx()), Offset(kc.x, kc.y + 22.dp.toPx()), 1.4.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.75f), Offset(kc.x - 17.dp.toPx(), kc.y), Offset(kc.x + 17.dp.toPx(), kc.y), 1.4.dp.toPx())
        // Fluttering tail
        val tail = Path().apply {
            moveTo(kc.x, kc.y + 22.dp.toPx())
            quadraticBezierTo(kc.x + sin(fast * 2f * PI + i).toFloat() * 14.dp.toPx(), kc.y + 40.dp.toPx(), kc.x - 6.dp.toPx(), kc.y + 56.dp.toPx())
        }
        drawPath(tail, kiteColors[i].copy(alpha = 0.72f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
    }
    // Birds gliding in sky
    for (b in 0..3) {
        val bx = ((t * 0.9f + b * 0.25f) % 1.2f - 0.1f) * w
        val by = h * (0.20f + (b % 2) * 0.08f)
        drawLine(Color(0xFF0C4A6E).copy(alpha = 0.45f), Offset(bx - 8.dp.toPx(), by - 3.dp.toPx()), Offset(bx, by), 2f)
        drawLine(Color(0xFF0C4A6E).copy(alpha = 0.45f), Offset(bx, by), Offset(bx + 8.dp.toPx(), by - 3.dp.toPx()), 2f)
    }
    // Rolling green meadow hills across bottom of screen
    val backHill = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.85f)
        quadraticBezierTo(w * 0.30f, h * 0.76f, w * 0.60f, h * 0.85f)
        quadraticBezierTo(w * 0.85f, h * 0.90f, w, h * 0.80f)
        lineTo(w, h)
        close()
    }
    drawPath(backHill, Color(0xFF16A34A).copy(alpha = 0.82f))
    val frontHill = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.90f)
        quadraticBezierTo(w * 0.50f, h * 0.83f, w, h * 0.92f)
        lineTo(w, h)
        close()
    }
    drawPath(frontHill, Color(0xFF15803D))
}

private fun DrawScope.drawMotoRacingBackdrop(
    w: Float, h: Float, t: Float, fast: Float, sway: Float, p: CinematicThemePalette,
) {
    val horizonY = h * 0.38f
    // Glowing synthwave sunset sphere behind vanishing point
    drawCircle(
        brush = Brush.verticalGradient(listOf(p.tertiary.copy(alpha = 0.55f), p.primary.copy(alpha = 0.42f), Color.Transparent)),
        radius = 105.dp.toPx(),
        center = Offset(w * 0.5f, horizonY - 12.dp.toPx()),
    )
    // Neon asphalt highway perspective trapezoid
    val road = Path().apply {
        moveTo(w * 0.44f, horizonY)
        lineTo(w * 0.56f, horizonY)
        lineTo(w * 1.18f, h)
        lineTo(-w * 0.18f, h)
        close()
    }
    drawPath(road, Color(0xFF0A0614).copy(alpha = 0.72f))
    // Perspective lane grid lines fanning outward
    for (i in -5..5) {
        val sx = w * 0.5f + i * 9.dp.toPx()
        val ex = w * 0.5f + i * 92.dp.toPx()
        val col = if (i == 0) p.tertiary else if (i % 2 == 0) p.primary else p.secondary
        drawLine(col.copy(alpha = 0.48f), Offset(sx, horizonY), Offset(ex, h), if (i == 0) 3.dp.toPx() else 1.8.dp.toPx())
    }
    // Scrolling horizontal road speed bars accelerating toward viewer
    for (k in 0..8) {
        val d = ((fast + k / 9f) % 1f)
        val y = horizonY + d * d * (h - horizonY)
        drawLine(p.secondary.copy(alpha = d * 0.45f), Offset(0f, y), Offset(w, y), (1f + d * 2.5f).dp.toPx())
    }
    // Blazing edge speed-streaks rushing past both sides
    for (s in 0..10) {
        val prog = (fast * 1.4f + s * 0.13f) % 1f
        val left = s % 2 == 0
        val y = h * (0.06f + (s / 11f) * 0.88f)
        val xStart = if (left) (1f - prog) * w * 0.25f else w - (1f - prog) * w * 0.25f
        val len = 36.dp.toPx() + prog * 48.dp.toPx()
        drawLine(
            color = (if (left) p.secondary else p.primary).copy(alpha = (1f - prog) * 0.55f),
            start = Offset(xStart, y),
            end = Offset(if (left) xStart - len else xStart + len, y),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawCarFactoryBackdrop(
    w: Float, h: Float, t: Float, fast: Float, sway: Float, p: CinematicThemePalette,
) {
    // Industrial blueprint grid
    val step = 34.dp.toPx()
    var x = 0f
    while (x < w) { drawLine(p.secondary.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, h), 1f); x += step }
    var y = 0f
    while (y < h) { drawLine(p.secondary.copy(alpha = 0.08f), Offset(0f, y), Offset(w, y), 1f); y += step }
    // Overhead factory gantry truss beams
    drawRect(Color(0xFF1E293B).copy(alpha = 0.72f), Offset(0f, h * 0.04f), Size(w, 16.dp.toPx()))
    for (k in 0..12) {
        val tx = k * (w / 12f)
        drawLine(p.primary.copy(alpha = 0.35f), Offset(tx, h * 0.04f), Offset(tx + w / 24f, h * 0.04f + 16.dp.toPx()), 1.6.dp.toPx())
    }
    // Sweeping spotlight cones from ceiling
    for (l in 0..1) {
        val cx = w * (0.28f + l * 0.44f)
        val cone = Path().apply {
            moveTo(cx - 12.dp.toPx(), h * 0.06f)
            lineTo(cx - 115.dp.toPx(), h * 0.90f)
            lineTo(cx + 115.dp.toPx(), h * 0.90f)
            lineTo(cx + 12.dp.toPx(), h * 0.06f)
            close()
        }
        drawPath(cone, Brush.verticalGradient(listOf(p.secondary.copy(alpha = 0.14f), Color.Transparent)))
    }
    // Conveyor track with scrolling caution stripes along bottom
    val trackY = h * 0.90f
    drawRect(Color(0xFF0F172A), Offset(0f, trackY), Size(w, h - trackY))
    val stripeShift = (fast * 80.dp.toPx()) % 40.dp.toPx()
    var sx = -40.dp.toPx() + stripeShift
    while (sx < w + 40.dp.toPx()) {
        val st = Path().apply {
            moveTo(sx, trackY)
            lineTo(sx + 18.dp.toPx(), trackY)
            lineTo(sx + 6.dp.toPx(), trackY + 14.dp.toPx())
            lineTo(sx - 12.dp.toPx(), trackY + 14.dp.toPx())
            close()
        }
        drawPath(st, p.primary.copy(alpha = 0.55f))
        sx += 40.dp.toPx()
    }
    // Cascading welding spark particles showering across screen
    val sparkCenter = Offset(w * (0.5f + (sway - 0.5f) * 0.42f), h * 0.36f)
    for (i in 0..14) {
        val prog = (fast + i * 0.11f) % 1f
        val ang = (i * 29.0 + sway * 40.0) * PI / 180.0
        val dist = prog * 180.dp.toPx()
        val px = sparkCenter.x + cos(ang).toFloat() * dist
        val py = sparkCenter.y + sin(ang).toFloat() * dist + prog * prog * 140.dp.toPx()
        drawCircle(
            color = (if (i % 2 == 0) p.primary else p.tertiary).copy(alpha = (1f - prog) * 0.78f),
            radius = (2.8f - prog * 1.6f).coerceAtLeast(1f).dp.toPx(),
            center = Offset(px, py),
        )
    }
}

private fun DrawScope.drawJarvisBackdrop(
    w: Float, h: Float, t: Float, fast: Float, sway: Float, p: CinematicThemePalette,
) {
    val c = Offset(w * 0.5f, h * 0.38f)
    // Subtle holographic globe rings spanning the entire viewport
    for (r in 1..5) {
        val rad = w * (0.18f + r * 0.16f)
        drawCircle(p.primary.copy(alpha = 0.10f), rad, c, style = Stroke(1.2.dp.toPx()))
    }
    // Sweeping vertical holographic scanline across full screen
    val scanY = t * h
    drawRect(
        brush = Brush.verticalGradient(listOf(Color.Transparent, p.primary.copy(alpha = 0.18f), Color.Transparent), startY = scanY - 40.dp.toPx(), endY = scanY + 40.dp.toPx()),
        topLeft = Offset(0f, scanY - 40.dp.toPx()),
        size = Size(w, 80.dp.toPx()),
    )
    // Side holographic telemetry bars (left & right edges)
    for (i in 0..11) {
        val by = h * (0.14f + i * 0.065f)
        val len = (18 + ((sin(fast * 2f * PI + i * 0.9).toFloat() + 1f) * 18)).dp.toPx()
        drawLine(p.primary.copy(alpha = 0.38f), Offset(0f, by), Offset(len, by), 3.dp.toPx(), StrokeCap.Round)
        drawLine(p.tertiary.copy(alpha = 0.34f), Offset(w, by), Offset(w - len * 0.9f, by), 3.dp.toPx(), StrokeCap.Round)
    }
    // Rotating large orbital compass ticks
    for (k in 0..23) {
        val ang = ((k * 15f) + t * 360f * 0.25f) * PI / 180.0
        val r1 = w * 0.44f
        val r2 = w * (if (k % 3 == 0) 0.50f else 0.47f)
        drawLine(
            color = (if (k % 3 == 0) p.tertiary else p.primary).copy(alpha = 0.32f),
            start = Offset(c.x + cos(ang).toFloat() * r1, c.y + sin(ang).toFloat() * r1),
            end = Offset(c.x + cos(ang).toFloat() * r2, c.y + sin(ang).toFloat() * r2),
            strokeWidth = 2.dp.toPx(),
        )
    }
}

/**
 * Distinct custom illustrated centerpiece hero for each theme—replaces the repetitive
 * circle+rings+MaterialIcon so Rocket, Battlefield, Space Fuel, Kite Kids, Moto Race,
 * Car Factory, and Jarvis each have an unmistakable animated focal artwork!
 */
@Composable
fun CinematicHeroStage(
    theme: InstallTheme,
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    val p = paletteForTheme(theme)
    val transition = rememberInfiniteTransition(label = "hero_stage_${theme.name}")
    val t by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "hero_t",
    )
    val pulse by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "hero_p",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val s = minOf(w, h)

        when (theme) {
            InstallTheme.ROCKET_MISSION -> {
                val bob = (pulse - 0.5f) * 10.dp.toPx()
                val ry = cy + bob
                // Thruster exhaust flame plume
                val flame = Path().apply {
                    moveTo(cx - 11.dp.toPx(), ry + 24.dp.toPx())
                    lineTo(cx, ry + (56 + pulse * 18).dp.toPx())
                    lineTo(cx + 11.dp.toPx(), ry + 24.dp.toPx())
                    close()
                }
                drawPath(flame, Brush.verticalGradient(listOf(p.tertiary, p.primary, Color.Transparent)))
                // Fins
                val lFin = Path().apply {
                    moveTo(cx - 16.dp.toPx(), ry + 10.dp.toPx())
                    lineTo(cx - 32.dp.toPx(), ry + 32.dp.toPx())
                    lineTo(cx - 14.dp.toPx(), ry + 24.dp.toPx())
                    close()
                }
                val rFin = Path().apply {
                    moveTo(cx + 16.dp.toPx(), ry + 10.dp.toPx())
                    lineTo(cx + 32.dp.toPx(), ry + 32.dp.toPx())
                    lineTo(cx + 14.dp.toPx(), ry + 24.dp.toPx())
                    close()
                }
                drawPath(lFin, p.primary)
                drawPath(rFin, p.primary)
                // Rocket body + nosecone
                val body = Path().apply {
                    moveTo(cx, ry - 48.dp.toPx())
                    quadraticBezierTo(cx + 22.dp.toPx(), ry - 18.dp.toPx(), cx + 17.dp.toPx(), ry + 24.dp.toPx())
                    lineTo(cx - 17.dp.toPx(), ry + 24.dp.toPx())
                    quadraticBezierTo(cx - 22.dp.toPx(), ry - 18.dp.toPx(), cx, ry - 48.dp.toPx())
                    close()
                }
                drawPath(body, Color(0xFFF8FAFC))
                drawCircle(p.secondary, 8.dp.toPx(), Offset(cx, ry - 10.dp.toPx()))
                drawCircle(Color.White, 3.dp.toPx(), Offset(cx - 2.dp.toPx(), ry - 12.dp.toPx()))
                drawLine(p.primary, Offset(cx - 15.dp.toPx(), ry + 12.dp.toPx()), Offset(cx + 15.dp.toPx(), ry + 12.dp.toPx()), 5.dp.toPx())
            }

            InstallTheme.BATTLEFIELD -> {
                // Tactical Tank silhouette + rotating radar sweep arc
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color.Transparent, p.secondary.copy(alpha = 0.42f), Color.Transparent), Offset(cx, cy)),
                    startAngle = t * 360f, sweepAngle = 70f, useCenter = true,
                    topLeft = Offset(cx - s * 0.45f, cy - s * 0.45f), size = Size(s * 0.9f, s * 0.9f),
                )
                drawCircle(p.secondary.copy(alpha = 0.4f), s * 0.44f, Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
                // Tank barrel + recoil
                val recoil = pulse * 4.dp.toPx()
                drawLine(Color(0xFF94A3B8), Offset(cx, cy - 6.dp.toPx()), Offset(cx + 48.dp.toPx() - recoil, cy - 16.dp.toPx()), 6.dp.toPx(), StrokeCap.Round)
                // Muzzle blast flash
                if (pulse > 0.78f) {
                    drawCircle(p.primary, (8 + (pulse - 0.78f) * 35).dp.toPx(), Offset(cx + 50.dp.toPx() - recoil, cy - 17.dp.toPx()))
                }
                // Turret dome & armored chassis
                drawRoundRect(Color(0xFF4B5538), Offset(cx - 26.dp.toPx(), cy - 16.dp.toPx()), Size(44.dp.toPx(), 20.dp.toPx()), CornerRadius(8.dp.toPx()))
                drawRoundRect(Color(0xFF364028), Offset(cx - 42.dp.toPx(), cy + 4.dp.toPx()), Size(84.dp.toPx(), 20.dp.toPx()), CornerRadius(6.dp.toPx()))
                // Treads / wheels
                drawRoundRect(Color(0xFF111827), Offset(cx - 44.dp.toPx(), cy + 20.dp.toPx()), Size(88.dp.toPx(), 16.dp.toPx()), CornerRadius(8.dp.toPx()))
                for (i in 0..4) {
                    drawCircle(p.primary.copy(alpha = 0.85f), 4.5.dp.toPx(), Offset(cx - 32.dp.toPx() + i * 16.dp.toPx(), cy + 28.dp.toPx()))
                }
            }

            InstallTheme.SPACE_PETROL -> {
                val floatY = (pulse - 0.5f) * 8.dp.toPx()
                // Astronaut (left) with helmet visor, suit body, jetpack
                val ax = cx - 34.dp.toPx()
                val ay = cy + floatY
                drawRoundRect(Color(0xFF94A3B8), Offset(ax - 22.dp.toPx(), ay - 6.dp.toPx()), Size(14.dp.toPx(), 26.dp.toPx()), CornerRadius(4.dp.toPx()))
                drawRoundRect(Color(0xFFF1F5F9), Offset(ax - 12.dp.toPx(), ay - 2.dp.toPx()), Size(24.dp.toPx(), 30.dp.toPx()), CornerRadius(10.dp.toPx()))
                drawCircle(Color.White, 14.dp.toPx(), Offset(ax, ay - 16.dp.toPx()))
                drawOval(Color(0xFF0EA5E9), Offset(ax - 5.dp.toPx(), ay - 23.dp.toPx()), Size(16.dp.toPx(), 12.dp.toPx()))
                // Curved fuel hose transferring glowing droplets
                val nozzle = Offset(ax + 24.dp.toPx(), ay + 4.dp.toPx())
                val tank = Offset(cx + 30.dp.toPx(), cy - 2.dp.toPx())
                val hose = Path().apply {
                    moveTo(ax + 10.dp.toPx(), ay + 10.dp.toPx())
                    quadraticBezierTo(cx - 2.dp.toPx(), cy + 32.dp.toPx(), tank.x - 16.dp.toPx(), tank.y + 4.dp.toPx())
                }
                drawPath(hose, p.secondary, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round))
                for (i in 0..3) {
                    val f = (t + i * 0.25f) % 1f
                    val dx = nozzle.x + (tank.x - 16.dp.toPx() - nozzle.x) * f
                    val dy = nozzle.y + (tank.y - nozzle.y) * f
                    drawCircle(p.primary, 4.dp.toPx(), Offset(dx, dy))
                }
                // Spacecraft Fuel Tank (right) with animated liquid level!
                val fillPct = progress ?: (0.25f + 0.7f * pulse)
                val tankLeft = cx + 16.dp.toPx()
                val tankTop = cy - 30.dp.toPx()
                val tankW = 34.dp.toPx()
                val tankH = 60.dp.toPx()
                drawRoundRect(Color(0xFF0F172A), Offset(tankLeft, tankTop), Size(tankW, tankH), CornerRadius(10.dp.toPx()))
                val fillH = (tankH - 8.dp.toPx()) * fillPct.coerceIn(0.05f, 1f)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(p.secondary, p.primary)),
                    topLeft = Offset(tankLeft + 4.dp.toPx(), tankTop + tankH - 4.dp.toPx() - fillH),
                    size = Size(tankW - 8.dp.toPx(), fillH),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
                drawRoundRect(p.tertiary, Offset(tankLeft, tankTop), Size(tankW, tankH), CornerRadius(10.dp.toPx()), style = Stroke(2.dp.toPx()))
            }

            InstallTheme.KITE_FLYING -> {
                // Two kids on a sunny meadow flying a giant bright hero kite!
                val hill = Path().apply {
                    moveTo(0f, h)
                    quadraticBezierTo(cx, cy + 32.dp.toPx(), w, h)
                    close()
                }
                drawPath(hill, Color(0xFF15803D))
                val kx = cx + 18.dp.toPx() + sin(t * 2f * PI).toFloat() * 14.dp.toPx()
                val ky = cy - 26.dp.toPx() + (pulse - 0.5f) * 10.dp.toPx()
                // Kid 1 silhouette
                val k1 = Offset(cx - 26.dp.toPx(), cy + 34.dp.toPx())
                drawCircle(Color(0xFF0F172A), 7.dp.toPx(), Offset(k1.x, k1.y - 16.dp.toPx()))
                drawLine(Color(0xFF0F172A), Offset(k1.x, k1.y - 9.dp.toPx()), Offset(k1.x, k1.y + 8.dp.toPx()), 5.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFF0F172A), Offset(k1.x, k1.y - 4.dp.toPx()), Offset(k1.x + 12.dp.toPx(), k1.y - 14.dp.toPx()), 3.5.dp.toPx(), StrokeCap.Round)
                // Kid 2 silhouette
                val k2 = Offset(cx - 4.dp.toPx(), cy + 38.dp.toPx())
                drawCircle(Color(0xFF1E293B), 6.dp.toPx(), Offset(k2.x, k2.y - 14.dp.toPx()))
                drawLine(Color(0xFF1E293B), Offset(k2.x, k2.y - 8.dp.toPx()), Offset(k2.x, k2.y + 6.dp.toPx()), 4.5.dp.toPx(), StrokeCap.Round)
                // Kite string
                drawLine(Color.White, Offset(k1.x + 12.dp.toPx(), k1.y - 14.dp.toPx()), Offset(kx, ky + 24.dp.toPx()), 1.8.dp.toPx())
                // Bright colorful hero kite
                val kp = Path().apply {
                    moveTo(kx, ky - 26.dp.toPx())
                    lineTo(kx + 22.dp.toPx(), ky)
                    lineTo(kx, ky + 26.dp.toPx())
                    lineTo(kx - 22.dp.toPx(), ky)
                    close()
                }
                drawPath(kp, Brush.linearGradient(listOf(p.primary, p.secondary)))
                drawLine(Color.White, Offset(kx, ky - 26.dp.toPx()), Offset(kx, ky + 26.dp.toPx()), 2.dp.toPx())
                drawLine(Color.White, Offset(kx - 22.dp.toPx(), ky), Offset(kx + 22.dp.toPx(), ky), 2.dp.toPx())
                val tail = Path().apply {
                    moveTo(kx, ky + 26.dp.toPx())
                    cubicTo(kx - 14.dp.toPx(), ky + 40.dp.toPx(), kx + 18.dp.toPx(), ky + 48.dp.toPx(), kx - 6.dp.toPx(), ky + 62.dp.toPx())
                }
                drawPath(tail, p.secondary, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            }

            InstallTheme.MOTO_RACING -> {
                // Curving tachometer RPM arc
                drawArc(Color.White.copy(alpha = 0.16f), 140f, 260f, false, Offset(cx - 56.dp.toPx(), cy - 56.dp.toPx()), Size(112.dp.toPx(), 112.dp.toPx()), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
                drawArc(Brush.sweepGradient(listOf(p.secondary, p.primary, p.tertiary)), 140f, 90f + 160f * pulse, false, Offset(cx - 56.dp.toPx(), cy - 56.dp.toPx()), Size(112.dp.toPx(), 112.dp.toPx()), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
                // Superbike wheels + leaning fairing
                val backW = Offset(cx - 32.dp.toPx(), cy + 16.dp.toPx())
                val frontW = Offset(cx + 30.dp.toPx(), cy + 16.dp.toPx())
                drawCircle(Color(0xFF0F172A), 16.dp.toPx(), backW)
                drawCircle(p.primary, 16.dp.toPx(), backW, style = Stroke(3.5.dp.toPx()))
                drawCircle(Color(0xFF0F172A), 16.dp.toPx(), frontW)
                drawCircle(p.secondary, 16.dp.toPx(), frontW, style = Stroke(3.5.dp.toPx()))
                val bike = Path().apply {
                    moveTo(backW.x - 4.dp.toPx(), backW.y - 6.dp.toPx())
                    lineTo(cx - 10.dp.toPx(), cy - 8.dp.toPx())
                    lineTo(cx + 16.dp.toPx(), cy - 18.dp.toPx())
                    lineTo(frontW.x + 6.dp.toPx(), frontW.y - 6.dp.toPx())
                    lineTo(cx + 4.dp.toPx(), cy + 10.dp.toPx())
                    close()
                }
                drawPath(bike, Brush.horizontalGradient(listOf(p.primary, p.secondary)))
                // Headlight beam & exhaust flame
                drawCircle(p.tertiary, (6 + pulse * 4).dp.toPx(), Offset(backW.x - 20.dp.toPx(), backW.y - 4.dp.toPx()))
                val beam = Path().apply {
                    moveTo(frontW.x + 4.dp.toPx(), cy - 4.dp.toPx())
                    lineTo(w, cy - 22.dp.toPx())
                    lineTo(w, cy + 18.dp.toPx())
                    close()
                }
                drawPath(beam, Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.Transparent)))
            }

            InstallTheme.CAR_MANUFACTURING -> {
                // Car chassis body outline on conveyor
                val carY = cy + 16.dp.toPx()
                val chassis = Path().apply {
                    moveTo(cx - 46.dp.toPx(), carY + 12.dp.toPx())
                    lineTo(cx - 42.dp.toPx(), carY - 4.dp.toPx())
                    lineTo(cx - 20.dp.toPx(), carY - 22.dp.toPx())
                    lineTo(cx + 16.dp.toPx(), carY - 22.dp.toPx())
                    lineTo(cx + 36.dp.toPx(), carY - 4.dp.toPx())
                    lineTo(cx + 48.dp.toPx(), carY + 12.dp.toPx())
                    close()
                }
                drawPath(chassis, Color(0xFF1E293B))
                drawPath(chassis, p.secondary, style = Stroke(2.6.dp.toPx()))
                drawCircle(Color(0xFF0F172A), 10.dp.toPx(), Offset(cx - 26.dp.toPx(), carY + 14.dp.toPx()))
                drawCircle(Color(0xFF0F172A), 10.dp.toPx(), Offset(cx + 26.dp.toPx(), carY + 14.dp.toPx()))
                // Left articulated robotic welding arm
                val weldPt = Offset(cx - 10.dp.toPx() + pulse * 26.dp.toPx(), carY - 22.dp.toPx())
                drawLine(p.tertiary, Offset(cx - 52.dp.toPx(), cy - 44.dp.toPx()), Offset(cx - 32.dp.toPx(), cy - 26.dp.toPx()), 7.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFFCBD5E1), Offset(cx - 32.dp.toPx(), cy - 26.dp.toPx()), weldPt, 5.dp.toPx(), StrokeCap.Round)
                drawCircle(p.primary, 5.dp.toPx(), Offset(cx - 32.dp.toPx(), cy - 26.dp.toPx()))
                // Right robotic arm
                drawLine(p.tertiary, Offset(cx + 52.dp.toPx(), cy - 44.dp.toPx()), Offset(cx + 34.dp.toPx(), cy - 24.dp.toPx()), 7.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFFCBD5E1), Offset(cx + 34.dp.toPx(), cy - 24.dp.toPx()), Offset(cx + 22.dp.toPx(), carY - 12.dp.toPx()), 5.dp.toPx(), StrokeCap.Round)
                // Bright arc weld flash + sparks
                drawCircle(Color.White, (5 + pulse * 6).dp.toPx(), weldPt)
                for (i in 0..7) {
                    val a = i * (2 * PI / 8) + t * 8f
                    val len = (10 + pulse * 14).dp.toPx()
                    drawLine(p.primary, weldPt, Offset(weldPt.x + cos(a).toFloat() * len, weldPt.y + sin(a).toFloat() * len), 2.dp.toPx())
                }
            }

            InstallTheme.JARVIS_CORE -> {
                // Iconic multi-segment Arc Reactor Iris with triangular core!
                val outerR = s * 0.45f
                drawCircle(p.primary.copy(alpha = 0.22f + 0.14f * pulse), outerR, Offset(cx, cy))
                // 10 radial copper/cyan induction coils
                for (i in 0 until 10) {
                    val ang = ((i * 36f) + t * 360f * 0.4f) * PI / 180.0
                    val r1 = outerR * 0.62f
                    val r2 = outerR * 0.96f
                    drawLine(
                        color = if (i % 2 == 0) p.primary else p.tertiary,
                        start = Offset(cx + cos(ang).toFloat() * r1, cy + sin(ang).toFloat() * r1),
                        end = Offset(cx + cos(ang).toFloat() * r2, cy + sin(ang).toFloat() * r2),
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                // Counter-rotating segmented inner ring
                drawArc(p.secondary, -t * 360f, 110f, false, Offset(cx - outerR * 0.56f, cy - outerR * 0.56f), Size(outerR * 1.12f, outerR * 1.12f), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                drawArc(p.primary, -t * 360f + 180f, 110f, false, Offset(cx - outerR * 0.56f, cy - outerR * 0.56f), Size(outerR * 1.12f, outerR * 1.12f), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                // Glowing Triangular Reactor Heart
                val triR = outerR * (0.34f + 0.04f * pulse)
                val tri = Path().apply {
                    moveTo(cx, cy - triR)
                    lineTo(cx + triR * 0.9f, cy + triR * 0.62f)
                    lineTo(cx - triR * 0.9f, cy + triR * 0.62f)
                    close()
                }
                drawPath(tri, Color.White)
                drawPath(tri, p.primary, style = Stroke(3.dp.toPx()))
            }
        }
    }
}
