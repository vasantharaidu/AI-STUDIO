package com.example.ui.components.arcade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberThink
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.EmeraldSync
import com.example.ui.theme.IndigoPrism
import com.example.ui.theme.RoseError
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class BogeyJet(var x: Float, var y: Float, var vx: Float, var vy: Float)
private data class JetBolt(var x: Float, var y: Float, val vx: Float, val vy: Float)

@Composable
fun HorizonDogfightGame(
    isPlaying: Boolean,
    resetSignal: Int,
    onHudChange: (ArcadeHudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var jx by remember(resetSignal) { mutableFloatStateOf(0.5f) }
    var jy by remember(resetSignal) { mutableFloatStateOf(0.5f) }
    var heading by remember(resetSignal) { mutableFloatStateOf(-PI.toFloat() / 2f) }
    var steerInput by remember(resetSignal) { mutableFloatStateOf(0f) }
    var boosting by remember(resetSignal) { mutableStateOf(false) }
    var score by remember(resetSignal) { mutableIntStateOf(0) }
    var wave by remember(resetSignal) { mutableIntStateOf(1) }
    var shields by remember(resetSignal) { mutableIntStateOf(4) }
    var isGameOver by remember(resetSignal) { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }
    val bogeys = remember(resetSignal) { mutableStateListOf<BogeyJet>() }
    val bolts = remember(resetSignal) { mutableStateListOf<JetBolt>() }

    LaunchedEffect(resetSignal) {
        onHudChange(ArcadeHudState(0, 1, 4, 4, "350 kt"))
    }

    LaunchedEffect(isPlaying, isGameOver, resetSignal) {
        if (!isPlaying || isGameOver) return@LaunchedEffect
        var lastNs = 0L
        var fireT = 0f
        var spawnT = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNs == 0L) { lastNs = now; return@withFrameNanos }
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = now

                heading += steerInput * 3.1f * dt
                val speed = if (boosting) 0.42f else 0.25f
                jx = (jx + cos(heading) * speed * dt + 1f) % 1f
                jy = (jy + sin(heading) * speed * dt + 1f) % 1f

                fireT += dt
                if (fireT >= 0.20f) {
                    fireT = 0f
                    bolts.add(JetBolt(jx, jy, cos(heading) * 0.95f, sin(heading) * 0.95f))
                }
                spawnT += dt * (1f + wave * 0.14f)
                if (spawnT >= 0.9f && bogeys.size < 10) {
                    spawnT = 0f
                    val a = Random.nextFloat() * 2f * PI.toFloat()
                    bogeys.add(BogeyJet(Random.nextFloat(), if (Random.nextBoolean()) 0.05f else 0.95f, cos(a) * 0.18f, sin(a) * 0.18f))
                }

                val bIt = bolts.iterator()
                while (bIt.hasNext()) {
                    val b = bIt.next()
                    b.x += b.vx * dt
                    b.y += b.vy * dt
                    if (b.x < -0.05f || b.x > 1.05f || b.y < -0.05f || b.y > 1.05f) {
                        bIt.remove()
                        continue
                    }
                    val hit = bogeys.indexOfFirst { hypot(it.x - b.x, it.y - b.y) < 0.055f }
                    if (hit >= 0) {
                        bIt.remove()
                        bogeys.removeAt(hit)
                        score += 45
                        wave = 1 + score / 270
                        onHudChange(ArcadeHudState(score, wave, shields, 4, if (boosting) "AFTERBURNER" else "${320 + wave * 20} kt", isGameOver))
                    }
                }

                val eIt = bogeys.iterator()
                while (eIt.hasNext()) {
                    val e = eIt.next()
                    e.x = (e.x + e.vx * dt + 1f) % 1f
                    e.y = (e.y + e.vy * dt + 1f) % 1f
                    if (hypot(e.x - jx, e.y - jy) < 0.055f) {
                        eIt.remove()
                        shields -= 1
                        if (shields <= 0) isGameOver = true
                        onHudChange(ArcadeHudState(score, wave, shields, 4, "Hit!", isGameOver))
                    }
                }
                tick++
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isPlaying, isGameOver) {
                    detectDragGestures(
                        onDragEnd = { steerInput = 0f },
                        onDragCancel = { steerInput = 0f },
                    ) { change, drag ->
                        change.consume()
                        steerInput = (steerInput + drag.x / 55f).coerceIn(-1f, 1f)
                    }
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            val w = size.width
            val h = size.height
            drawRect(Brush.radialGradient(listOf(Color(0xFF0E1B34), Color(0xFF060913))))
            for (e in bogeys) {
                drawCircle(RoseError.copy(alpha = 0.25f), 16.dp.toPx(), Offset(e.x * w, e.y * h))
                drawCircle(RoseError, 9.dp.toPx(), Offset(e.x * w, e.y * h))
            }
            for (b in bolts) {
                drawCircle(AmberThink, 4.dp.toPx(), Offset(b.x * w, b.y * h))
            }
            val pos = Offset(jx * w, jy * h)
            val nose = Offset(pos.x + cos(heading) * 20.dp.toPx(), pos.y + sin(heading) * 20.dp.toPx())
            val lw = Offset(pos.x + cos(heading + 2.4f) * 16.dp.toPx(), pos.y + sin(heading + 2.4f) * 16.dp.toPx())
            val rw = Offset(pos.x + cos(heading - 2.4f) * 16.dp.toPx(), pos.y + sin(heading - 2.4f) * 16.dp.toPx())
            val jet = Path().apply {
                moveTo(nose.x, nose.y)
                lineTo(lw.x, lw.y)
                lineTo(rw.x, rw.y)
                close()
            }
            drawPath(jet, CyanSpark)
            if (boosting) {
                drawCircle(AmberThink, 7.dp.toPx(), Offset(pos.x - cos(heading) * 12.dp.toPx(), pos.y - sin(heading) * 12.dp.toPx()))
            }
        }

        Button(
            onClick = { boosting = !boosting },
            colors = ButtonDefaults.buttonColors(containerColor = if (boosting) AmberThink else IndigoPrism),
            shape = RoundedCornerShape(50),
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).height(50.dp),
        ) {
            Text(if (boosting) "BOOST ON" else "BOOST", fontWeight = FontWeight.Bold)
        }
    }
}

private data class RunnerObs(var lane: Int, var z: Float, val breakable: Boolean)

@Composable
fun CyberRunner3DGame(
    isPlaying: Boolean,
    resetSignal: Int,
    onHudChange: (ArcadeHudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var lane by remember(resetSignal) { mutableIntStateOf(1) } // 0, 1, 2
    var jumpOffset by remember(resetSignal) { mutableFloatStateOf(0f) }
    var jumpVel by remember(resetSignal) { mutableFloatStateOf(0f) }
    var shotFlash by remember(resetSignal) { mutableFloatStateOf(0f) }
    var score by remember(resetSignal) { mutableIntStateOf(0) }
    var wave by remember(resetSignal) { mutableIntStateOf(1) }
    var shields by remember(resetSignal) { mutableIntStateOf(4) }
    var isGameOver by remember(resetSignal) { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }
    val obstacles = remember(resetSignal) { mutableStateListOf<RunnerObs>() }

    LaunchedEffect(resetSignal) {
        onHudChange(ArcadeHudState(0, 1, 4, 4, "Lane Mid"))
    }

    fun jump() {
        if (isPlaying && !isGameOver && jumpOffset == 0f) {
            jumpVel = 2.6f
        }
    }

    fun fireBlaster() {
        if (!isPlaying || isGameOver) return
        shotFlash = 1f
        val idx = obstacles.indexOfFirst { it.breakable && it.lane == lane && it.z > 0.25f }
        if (idx >= 0) {
            obstacles.removeAt(idx)
            score += 45
            wave = 1 + score / 250
            onHudChange(ArcadeHudState(score, wave, shields, 4, "Barrier Cleared", isGameOver))
        }
    }

    LaunchedEffect(isPlaying, isGameOver, resetSignal) {
        if (!isPlaying || isGameOver) return@LaunchedEffect
        var lastNs = 0L
        var spawnT = 0f
        var distAccum = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNs == 0L) { lastNs = now; return@withFrameNanos }
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = now

                if (shotFlash > 0f) shotFlash = (shotFlash - dt * 5f).coerceAtLeast(0f)
                if (jumpOffset > 0f || jumpVel > 0f) {
                    jumpOffset += jumpVel * dt
                    jumpVel -= 7.2f * dt
                    if (jumpOffset <= 0f) { jumpOffset = 0f; jumpVel = 0f }
                }

                distAccum += dt * (10 + wave * 2)
                if (distAccum >= 1f) {
                    score += distAccum.toInt()
                    distAccum -= distAccum.toInt()
                    wave = 1 + score / 250
                    onHudChange(ArcadeHudState(score, wave, shields, 4, "Speed x${"%.1f".format(1f + wave * 0.2f)}", isGameOver))
                }

                spawnT += dt * (1f + wave * 0.14f)
                if (spawnT >= 0.72f) {
                    spawnT = 0f
                    obstacles.add(RunnerObs(Random.nextInt(3), 0.05f, Random.nextBoolean()))
                }

                val oIt = obstacles.iterator()
                while (oIt.hasNext()) {
                    val o = oIt.next()
                    o.z += dt * (0.55f + wave * 0.06f)
                    if (o.z >= 0.92f) {
                        oIt.remove()
                        if (o.lane == lane && (o.breakable || jumpOffset < 0.16f)) {
                            shields -= 1
                            if (shields <= 0) isGameOver = true
                            onHudChange(ArcadeHudState(score, wave, shields, 4, "Shield Hit!", isGameOver))
                        }
                    }
                }
                tick++
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isPlaying, isGameOver) {
                    detectTapGestures { pos ->
                        if (size.width > 0) {
                            val tapNorm = pos.x / size.width
                            lane = when {
                                tapNorm < 0.36f -> 0
                                tapNorm > 0.64f -> 2
                                else -> 1
                            }
                        }
                    }
                }
                .pointerInput(isPlaying, isGameOver) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        if (abs(drag.x) > 12f) {
                            lane = (lane + if (drag.x > 0) 1 else -1).coerceIn(0, 2)
                        } else if (drag.y < -15f) {
                            jump()
                        }
                    }
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            val w = size.width
            val h = size.height
            val vp = Offset(w * 0.5f, h * 0.18f)
            drawRect(Brush.verticalGradient(listOf(Color(0xFF040712), Color(0xFF0E1B31))))

            // 3-lane track perspective
            val bottoms = listOf(w * 0.08f, w * 0.36f, w * 0.64f, w * 0.92f)
            for (bx in bottoms) {
                drawLine(CyanSpark.copy(alpha = 0.4f), vp, Offset(bx, h), 2.dp.toPx())
            }

            // Obstacles sorted far -> near
            val laneXOffset = listOf(-0.34f, 0f, 0.34f)
            for (o in obstacles.sortedBy { it.z }) {
                val s = o.z * o.z
                val cy = vp.y + (h * 0.92f - vp.y) * s
                val cx = vp.x + laneXOffset[o.lane] * w * s
                val bw = 56.dp.toPx() * s.coerceAtLeast(0.18f)
                val bh = (if (o.breakable) 48 else 22).dp.toPx() * s.coerceAtLeast(0.18f)
                drawRoundRect(
                    color = if (o.breakable) AmberThink else RoseError,
                    topLeft = Offset(cx - bw / 2f, cy - bh),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
            }

            // Runner avatar
            val px = w * (0.22f + lane * 0.28f)
            val py = h * (0.86f - jumpOffset * 0.28f)
            if (shotFlash > 0f) {
                drawLine(EmeraldSync, Offset(px, py - 10.dp.toPx()), Offset(px + laneXOffset[lane] * w * 0.1f, vp.y), 4.dp.toPx())
            }
            drawCircle(EmeraldSync.copy(alpha = 0.28f), 22.dp.toPx(), Offset(px, py))
            drawCircle(EmeraldSync, 13.dp.toPx(), Offset(px, py))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) {
            OutlinedButton(
                onClick = { jump() },
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(50.dp),
            ) {
                Text("JUMP", color = CyanSpark)
            }
            Button(
                onClick = { fireBlaster() },
                colors = ButtonDefaults.buttonColors(containerColor = AmberThink, contentColor = Color.Black),
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(50.dp),
            ) {
                Text("BLAST", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class SlingshotShot(var x: Float, var y: Float, var vx: Float, var vy: Float)
private data class GravityWell(val x: Float, val y: Float, val mass: Float)

@Composable
fun GravitySlingshotGame(
    isPlaying: Boolean,
    resetSignal: Int,
    onHudChange: (ArcadeHudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var targetX by remember(resetSignal) { mutableFloatStateOf(0.8f) }
    var targetY by remember(resetSignal) { mutableFloatStateOf(0.24f) }
    var dragOrigin by remember(resetSignal) { mutableStateOf<Offset?>(null) }
    var dragTip by remember(resetSignal) { mutableStateOf<Offset?>(null) }
    var activeShot by remember(resetSignal) { mutableStateOf<SlingshotShot?>(null) }
    var score by remember(resetSignal) { mutableIntStateOf(0) }
    var wave by remember(resetSignal) { mutableIntStateOf(1) }
    var shotsLeft by remember(resetSignal) { mutableIntStateOf(5) }
    var isGameOver by remember(resetSignal) { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }

    val wells = remember(wave, resetSignal) {
        if (wave % 2 == 1) listOf(GravityWell(0.50f, 0.50f, 0.10f))
        else listOf(GravityWell(0.36f, 0.48f, 0.085f), GravityWell(0.66f, 0.54f, 0.085f))
    }

    LaunchedEffect(resetSignal) {
        onHudChange(ArcadeHudState(0, 1, 5, 5, "5 Shots"))
    }

    LaunchedEffect(isPlaying, isGameOver, resetSignal) {
        if (!isPlaying || isGameOver) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNs == 0L) { lastNs = now; return@withFrameNanos }
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = now

                val shot = activeShot
                if (shot != null) {
                    for (well in wells) {
                        val dx = well.x - shot.x
                        val dy = well.y - shot.y
                        val dSq = (dx * dx + dy * dy).coerceAtLeast(0.008f)
                        val d = hypot(dx, dy).coerceAtLeast(0.04f)
                        val f = well.mass / dSq
                        shot.vx += (dx / d) * f * dt
                        shot.vy += (dy / d) * f * dt
                    }
                    shot.x += shot.vx * dt
                    shot.y += shot.vy * dt

                    if (hypot(shot.x - targetX, shot.y - targetY) < 0.065f) {
                        activeShot = null
                        score += 100
                        wave += 1
                        shotsLeft = (shotsLeft + 1).coerceAtMost(5)
                        targetX = 0.25f + Random.nextFloat() * 0.58f
                        targetY = 0.14f + Random.nextFloat() * 0.24f
                        onHudChange(ArcadeHudState(score, wave, shotsLeft, 5, "$shotsLeft Shots", isGameOver))
                    } else if (shot.x !in -0.1f..1.1f || shot.y !in -0.1f..1.1f || wells.any { hypot(it.x - shot.x, it.y - shot.y) < 0.055f }) {
                        activeShot = null
                        shotsLeft -= 1
                        if (shotsLeft <= 0) isGameOver = true
                        onHudChange(ArcadeHudState(score, wave, shotsLeft, 5, "$shotsLeft Shots", isGameOver))
                    }
                }
                tick++
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isPlaying, isGameOver) {
                detectDragGestures(
                    onDragStart = { start ->
                        if (activeShot == null && isPlaying && !isGameOver) {
                            dragOrigin = start
                            dragTip = start
                        }
                    },
                    onDragEnd = {
                        val o = dragOrigin
                        val t = dragTip
                        if (o != null && t != null && size.width > 0 && size.height > 0 && activeShot == null) {
                            val vx = ((o.x - t.x) / size.width) * 2.2f
                            val vy = ((o.y - t.y) / size.height) * 2.2f
                            activeShot = SlingshotShot(0.22f, 0.84f, vx, vy)
                        }
                        dragOrigin = null
                        dragTip = null
                    },
                    onDragCancel = { dragOrigin = null; dragTip = null },
                ) { change, _ ->
                    change.consume()
                    dragTip = change.position
                }
            },
    ) {
        @Suppress("UNUSED_EXPRESSION")
        tick
        val w = size.width
        val h = size.height
        drawRect(Color(0xFF060916))

        // Gravity wells
        for (well in wells) {
            val c = Offset(well.x * w, well.y * h)
            drawCircle(IndigoPrism.copy(alpha = 0.22f), 58.dp.toPx(), c)
            drawCircle(IndigoPrism, 22.dp.toPx(), c)
            drawCircle(CyanSpark, 26.dp.toPx(), c, style = Stroke(1.5.dp.toPx()))
        }

        // Target core
        val tc = Offset(targetX * w, targetY * h)
        drawCircle(RoseError.copy(alpha = 0.28f), 26.dp.toPx(), tc)
        drawCircle(RoseError, 14.dp.toPx(), tc)
        drawCircle(AmberThink, 6.dp.toPx(), tc)

        // Launcher cannon & aim line
        val launch = Offset(w * 0.22f, h * 0.84f)
        drawCircle(EmeraldSync, 14.dp.toPx(), launch)
        val o = dragOrigin
        val t = dragTip
        if (o != null && t != null) {
            val end = Offset(launch.x + (o.x - t.x), launch.y + (o.y - t.y))
            drawLine(CyanSpark, launch, end, 2.5.dp.toPx())
        }

        activeShot?.let { s ->
            drawCircle(CyanSpark.copy(alpha = 0.35f), 14.dp.toPx(), Offset(s.x * w, s.y * h))
            drawCircle(Color.White, 7.dp.toPx(), Offset(s.x * w, s.y * h))
        }
    }
}
