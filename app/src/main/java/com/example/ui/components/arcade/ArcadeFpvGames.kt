package com.example.ui.components.arcade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

private val FPS_MAP = arrayOf(
    "1111111111",
    "1000000001",
    "1011001101",
    "1010000101",
    "1000110001",
    "1000110001",
    "1010000101",
    "1011001101",
    "1000000001",
    "1111111111",
)

private data class FpsEnemy(var x: Float, var y: Float, var hp: Int, var hitFlash: Float = 0f, var attackTimer: Float = 2.4f)

@Composable
fun CyberCorridorFpsGame(
    isPlaying: Boolean,
    resetSignal: Int,
    onHudChange: (ArcadeHudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var px by remember(resetSignal) { mutableFloatStateOf(1.5f) }
    var py by remember(resetSignal) { mutableFloatStateOf(1.5f) }
    var angle by remember(resetSignal) { mutableFloatStateOf(0.4f) }
    var moveStickX by remember(resetSignal) { mutableFloatStateOf(0f) }
    var moveStickY by remember(resetSignal) { mutableFloatStateOf(0f) }
    var score by remember(resetSignal) { mutableIntStateOf(0) }
    var shields by remember(resetSignal) { mutableIntStateOf(5) }
    var wave by remember(resetSignal) { mutableIntStateOf(1) }
    var muzzleFlash by remember(resetSignal) { mutableFloatStateOf(0f) }
    var damageFlash by remember(resetSignal) { mutableFloatStateOf(0f) }
    var isGameOver by remember(resetSignal) { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }
    val enemies = remember(resetSignal) { mutableStateListOf<FpsEnemy>() }

    fun spawnWave(w: Int) {
        enemies.clear()
        val count = (3 + w * 2).coerceAtMost(14)
        var tries = 0
        while (enemies.size < count && tries < 100) {
            tries++
            val ex = 1.5f + Random.nextInt(8)
            val ey = 1.5f + Random.nextInt(8)
            val row = ey.toInt().coerceIn(0, 9)
            val col = ex.toInt().coerceIn(0, 9)
            if (FPS_MAP[row][col] == '0' && hypot(ex - px, ey - py) > 2.4f) {
                enemies.add(FpsEnemy(ex, ey, hp = 1 + (w / 3), attackTimer = 1.8f + Random.nextFloat() * 1.5f))
            }
        }
    }

    LaunchedEffect(resetSignal) {
        spawnWave(1)
        onHudChange(ArcadeHudState(score = 0, wave = 1, shields = 5, maxShields = 5, secondaryLabel = "Drones ${enemies.size}"))
    }

    fun fireShot() {
        if (!isPlaying || isGameOver) return
        muzzleFlash = 1f
        val dirX = cos(angle)
        val dirY = sin(angle)
        var bestIdx = -1
        var bestDist = 99f
        for (i in enemies.indices) {
            val e = enemies[i]
            val dx = e.x - px
            val dy = e.y - py
            val dist = hypot(dx, dy)
            val dot = (dx * dirX + dy * dirY) / dist.coerceAtLeast(0.01f)
            if (dot > 0.94f && dist < bestDist) {
                // Check line of sight against walls
                var blocked = false
                var step = 0.2f
                while (step < dist) {
                    val tx = (px + dirX * step).toInt().coerceIn(0, 9)
                    val ty = (py + dirY * step).toInt().coerceIn(0, 9)
                    if (FPS_MAP[ty][tx] == '1') {
                        blocked = true
                        break
                    }
                    step += 0.2f
                }
                if (!blocked) {
                    bestDist = dist
                    bestIdx = i
                }
            }
        }
        if (bestIdx >= 0) {
            val target = enemies[bestIdx]
            target.hp -= 1
            target.hitFlash = 1f
            if (target.hp <= 0) {
                enemies.removeAt(bestIdx)
                score += 50 * wave
                if (enemies.isEmpty()) {
                    wave += 1
                    shields = (shields + 1).coerceAtMost(5)
                    spawnWave(wave)
                }
            } else {
                score += 15
            }
            onHudChange(ArcadeHudState(score, wave, shields, 5, "Drones ${enemies.size}", isGameOver))
        }
    }

    LaunchedEffect(isPlaying, isGameOver, resetSignal) {
        if (!isPlaying || isGameOver) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNs == 0L) { lastNs = now; return@withFrameNanos }
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = now

                angle += moveStickX * 2.4f * dt
                val forward = -moveStickY * 2.9f * dt
                val nx = px + cos(angle) * forward
                val ny = py + sin(angle) * forward
                if (FPS_MAP[py.toInt().coerceIn(0, 9)][nx.toInt().coerceIn(0, 9)] == '0') px = nx
                if (FPS_MAP[ny.toInt().coerceIn(0, 9)][px.toInt().coerceIn(0, 9)] == '0') py = ny

                if (muzzleFlash > 0f) muzzleFlash = (muzzleFlash - dt * 6f).coerceAtLeast(0f)
                if (damageFlash > 0f) damageFlash = (damageFlash - dt * 3f).coerceAtLeast(0f)

                for (e in enemies) {
                    if (e.hitFlash > 0f) e.hitFlash = (e.hitFlash - dt * 5f).coerceAtLeast(0f)
                    val dx = px - e.x
                    val dy = py - e.y
                    val d = hypot(dx, dy).coerceAtLeast(0.1f)
                    if (d > 1.1f) {
                        val sp = (0.7f + wave * 0.08f).coerceAtMost(1.8f) * dt
                        val enx = e.x + (dx / d) * sp
                        val eny = e.y + (dy / d) * sp
                        if (FPS_MAP[e.y.toInt().coerceIn(0, 9)][enx.toInt().coerceIn(0, 9)] == '0') e.x = enx
                        if (FPS_MAP[eny.toInt().coerceIn(0, 9)][e.x.toInt().coerceIn(0, 9)] == '0') e.y = eny
                    } else {
                        e.attackTimer -= dt
                        if (e.attackTimer <= 0f) {
                            e.attackTimer = 1.6f
                            shields -= 1
                            damageFlash = 1f
                            if (shields <= 0) isGameOver = true
                            onHudChange(ArcadeHudState(score, wave, shields, 5, "Drones ${enemies.size}", isGameOver))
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
                    detectDragGestures(
                        onDragEnd = { moveStickX = 0f; moveStickY = 0f },
                        onDragCancel = { moveStickX = 0f; moveStickY = 0f },
                    ) { change, dragAmount ->
                        change.consume()
                        if (change.position.x < size.width * 0.55f) {
                            moveStickX = (moveStickX + dragAmount.x / 60f).coerceIn(-1f, 1f)
                            moveStickY = (moveStickY + dragAmount.y / 60f).coerceIn(-1f, 1f)
                        } else {
                            angle += dragAmount.x * 0.008f
                        }
                    }
                }
                .pointerInput(isPlaying, isGameOver) {
                    detectTapGestures { fireShot() }
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            val w = size.width
            val h = size.height
            val halfH = h * 0.5f
            // Ceiling & floor
            drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF040711), Color(0xFF0B152A))), size = Size(w, halfH))
            drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF0A1220), Color(0xFF16223D))), topLeft = Offset(0f, halfH), size = Size(w, halfH))

            val rays = 80
            val fov = 1.05f
            val colW = w / rays
            val zBuf = FloatArray(rays) { 99f }

            for (r in 0 until rays) {
                val rayAngle = (angle - fov / 2f) + (r.toFloat() / rays) * fov
                val rdx = cos(rayAngle)
                val rdy = sin(rayAngle)
                var dist = 0.05f
                var hit = false
                var hitBorder = false
                while (dist < 12f && !hit) {
                    dist += 0.06f
                    val tx = px + rdx * dist
                    val ty = py + rdy * dist
                    val mx = tx.toInt()
                    val my = ty.toInt()
                    if (mx < 0 || mx >= 10 || my < 0 || my >= 10 || FPS_MAP[my][mx] == '1') {
                        hit = true
                        val fx = tx - mx
                        val fy = ty - my
                        hitBorder = fx < 0.08f || fx > 0.92f || fy < 0.08f || fy > 0.92f
                    }
                }
                val perp = (dist * cos(rayAngle - angle)).coerceAtLeast(0.2f)
                zBuf[r] = perp
                val wallH = (h / perp).coerceAtMost(h * 1.3f)
                val shade = (1f - perp / 10f).coerceIn(0.15f, 1f)
                val wallColor = if (hitBorder) CyanSpark.copy(alpha = shade) else IndigoPrism.copy(alpha = shade * 0.85f)
                drawRect(
                    color = wallColor,
                    topLeft = Offset(r * colW, halfH - wallH / 2f),
                    size = Size(colW + 1f, wallH),
                )
            }

            // Sort enemies far -> near and draw sprites
            val sorted = enemies.sortedByDescending { hypot(it.x - px, it.y - py) }
            for (e in sorted) {
                val dx = e.x - px
                val dy = e.y - py
                val dist = hypot(dx, dy).coerceAtLeast(0.25f)
                var relAngle = atan2(dy, dx) - angle
                while (relAngle > PI) relAngle -= (2 * PI).toFloat()
                while (relAngle < -PI) relAngle += (2 * PI).toFloat()
                if (abs(relAngle) < fov * 0.7f) {
                    val screenX = (0.5f + relAngle / fov) * w
                    val colIdx = ((screenX / colW).toInt()).coerceIn(0, rays - 1)
                    if (dist < zBuf[colIdx] + 0.35f) {
                        val spriteSz = (h * 0.55f / dist).coerceIn(14f, h * 0.75f)
                        val bodyColor = if (e.hitFlash > 0f) Color.White else RoseError
                        drawCircle(bodyColor.copy(alpha = 0.28f), spriteSz * 0.65f, Offset(screenX, halfH))
                        drawCircle(bodyColor, spriteSz * 0.38f, Offset(screenX, halfH))
                        drawCircle(AmberThink, spriteSz * 0.14f, Offset(screenX, halfH))
                    }
                }
            }

            // Crosshair
            drawCircle(CyanSpark.copy(alpha = 0.85f), 14.dp.toPx(), Offset(w / 2f, halfH), style = Stroke(2.dp.toPx()))
            drawCircle(Color.White, 3.dp.toPx(), Offset(w / 2f, halfH))

            // Muzzle blaster + beam
            if (muzzleFlash > 0f) {
                drawLine(CyanSpark.copy(alpha = muzzleFlash), Offset(w * 0.75f, h), Offset(w / 2f, halfH), strokeWidth = 4.dp.toPx())
                drawCircle(CyanSpark.copy(alpha = muzzleFlash * 0.45f), 42.dp.toPx(), Offset(w / 2f, halfH))
            }
            // Weapon barrel
            drawRoundRect(
                color = Color(0xFF1F2A44),
                topLeft = Offset(w * 0.68f, h - 78.dp.toPx() + muzzleFlash * 10.dp.toPx()),
                size = Size(54.dp.toPx(), 90.dp.toPx()),
                cornerRadius = CornerRadius(12.dp.toPx()),
            )
            // Mini-map radar (top-left)
            val mapSz = 88.dp.toPx()
            val cell = mapSz / 10f
            drawRoundRect(Color(0xAA060B16), Offset(10.dp.toPx(), 10.dp.toPx()), Size(mapSz, mapSz), CornerRadius(8.dp.toPx()))
            for (r in 0 until 10) for (c in 0 until 10) {
                if (FPS_MAP[r][c] == '1') {
                    drawRect(CyanSpark.copy(alpha = 0.45f), Offset(10.dp.toPx() + c * cell, 10.dp.toPx() + r * cell), Size(cell - 1f, cell - 1f))
                }
            }
            for (e in enemies) {
                drawCircle(RoseError, 2.5.dp.toPx(), Offset(10.dp.toPx() + e.x * cell, 10.dp.toPx() + e.y * cell))
            }
            drawCircle(EmeraldSync, 3.2.dp.toPx(), Offset(10.dp.toPx() + px * cell, 10.dp.toPx() + py * cell))

            if (damageFlash > 0f) {
                drawRect(RoseError.copy(alpha = damageFlash * 0.35f), Offset.Zero, size)
            }
        }

        // Tactile Fire & Quick-Move Controls at bottom
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xAA0B1324),
            ) {
                Text(
                    text = "Drag Left: Move/Turn · Drag Right: Aim",
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Button(
                onClick = { fireShot() },
                colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .height(54.dp)
                    .width(108.dp),
            ) {
                Text("FIRE", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class TrenchEntity(var z: Float, var xNorm: Float, var yNorm: Float, val isGate: Boolean, val gapX: Float = 0.5f)

@Composable
fun FpvDroneTrenchGame(
    isPlaying: Boolean,
    resetSignal: Int,
    onHudChange: (ArcadeHudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var droneX by remember(resetSignal) { mutableFloatStateOf(0.5f) }
    var droneY by remember(resetSignal) { mutableFloatStateOf(0.55f) }
    var score by remember(resetSignal) { mutableIntStateOf(0) }
    var shields by remember(resetSignal) { mutableIntStateOf(4) }
    var wave by remember(resetSignal) { mutableIntStateOf(1) }
    var laserTimer by remember(resetSignal) { mutableFloatStateOf(0f) }
    var speedOffset by remember(resetSignal) { mutableFloatStateOf(0f) }
    var isGameOver by remember(resetSignal) { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }
    val entities = remember(resetSignal) { mutableStateListOf<TrenchEntity>() }

    LaunchedEffect(resetSignal) {
        onHudChange(ArcadeHudState(0, 1, 4, 4, "Mach 1.0"))
    }

    fun fireTwinLasers() {
        if (!isPlaying || isGameOver) return
        laserTimer = 0.22f
        val iter = entities.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            if (!e.isGate && abs(e.xNorm - droneX) < 0.14f && abs(e.yNorm - droneY) < 0.18f && e.z < 0.92f) {
                iter.remove()
                score += 40
                wave = 1 + score / 250
                onHudChange(ArcadeHudState(score, wave, shields, 4, "Mach ${"%.1f".format(1f + wave * 0.2f)}", isGameOver))
                break
            }
        }
    }

    LaunchedEffect(isPlaying, isGameOver, resetSignal) {
        if (!isPlaying || isGameOver) return@LaunchedEffect
        var lastNs = 0L
        var spawnT = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNs == 0L) { lastNs = now; return@withFrameNanos }
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = now
                val speed = (0.48f + wave * 0.07f).coerceAtMost(1.05f)
                speedOffset = (speedOffset + dt * speed * 2.5f) % 1f
                if (laserTimer > 0f) laserTimer = (laserTimer - dt).coerceAtLeast(0f)

                spawnT += dt * (1f + wave * 0.15f)
                if (spawnT >= 0.72f) {
                    spawnT = 0f
                    val isGate = Random.nextFloat() < 0.42f
                    entities.add(
                        TrenchEntity(
                            z = 0.04f,
                            xNorm = 0.2f + Random.nextFloat() * 0.6f,
                            yNorm = 0.25f + Random.nextFloat() * 0.55f,
                            isGate = isGate,
                            gapX = 0.22f + Random.nextFloat() * 0.56f,
                        )
                    )
                }

                val iter = entities.iterator()
                while (iter.hasNext()) {
                    val e = iter.next()
                    e.z += speed * dt
                    if (e.z >= 0.96f) {
                        iter.remove()
                        if (e.isGate) {
                            if (abs(droneX - e.gapX) > 0.22f) {
                                shields -= 1
                                if (shields <= 0) isGameOver = true
                            } else {
                                score += 25
                            }
                        } else if (abs(e.xNorm - droneX) < 0.15f && abs(e.yNorm - droneY) < 0.15f) {
                            shields -= 1
                            if (shields <= 0) isGameOver = true
                        }
                        wave = 1 + score / 250
                        onHudChange(ArcadeHudState(score, wave, shields, 4, "Mach ${"%.1f".format(1f + wave * 0.2f)}", isGameOver))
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
                    detectDragGestures { change, _ ->
                        change.consume()
                        if (size.width > 0 && size.height > 0) {
                            droneX = (change.position.x / size.width).coerceIn(0.12f, 0.88f)
                            droneY = (change.position.y / size.height).coerceIn(0.18f, 0.82f)
                        }
                    }
                }
                .pointerInput(isPlaying, isGameOver) {
                    detectTapGestures { fireTwinLasers() }
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            val w = size.width
            val h = size.height
            val vp = Offset(w * 0.5f + (0.5f - droneX) * w * 0.15f, h * 0.45f + (0.5f - droneY) * h * 0.1f)
            drawRect(Color(0xFF060918), Offset.Zero, size)

            // 3D tunnel perspective rings
            for (i in 0..8) {
                val p = ((i / 9f + speedOffset / 9f) % 1f)
                val scale = p * p
                val rw = w * scale
                val rh = h * scale
                drawRect(
                    color = IndigoPrism.copy(alpha = scale * 0.65f),
                    topLeft = Offset(vp.x - rw * 0.5f, vp.y - rh * 0.5f),
                    size = Size(rw, rh),
                    style = Stroke(1.5.dp.toPx()),
                )
            }
            // Corner trench lines
            drawLine(CyanSpark.copy(alpha = 0.28f), vp, Offset.Zero, 1.dp.toPx())
            drawLine(CyanSpark.copy(alpha = 0.28f), vp, Offset(w, 0f), 1.dp.toPx())
            drawLine(CyanSpark.copy(alpha = 0.28f), vp, Offset(0f, h), 1.dp.toPx())
            drawLine(CyanSpark.copy(alpha = 0.28f), vp, Offset(w, h), 1.dp.toPx())

            // Entities sorted back to front
            for (e in entities.sortedBy { it.z }) {
                val s = e.z * e.z
                if (e.isGate) {
                    val rw = w * s
                    val rh = h * s
                    val left = vp.x - rw * 0.5f
                    val top = vp.y - rh * 0.5f
                    val gapCenter = left + rw * e.gapX
                    val gapHalf = rw * 0.17f
                    drawRect(RoseError.copy(alpha = 0.38f), Offset(left, top), Size((gapCenter - gapHalf - left).coerceAtLeast(0f), rh))
                    drawRect(RoseError.copy(alpha = 0.38f), Offset(gapCenter + gapHalf, top), Size((left + rw - (gapCenter + gapHalf)).coerceAtLeast(0f), rh))
                    drawRect(EmeraldSync.copy(alpha = 0.85f), Offset(gapCenter - gapHalf, top), Size(gapHalf * 2f, rh), style = Stroke(2.dp.toPx()))
                } else {
                    val cx = vp.x + (e.xNorm - 0.5f) * w * s
                    val cy = vp.y + (e.yNorm - 0.5f) * h * s
                    val rad = (34.dp.toPx() * s).coerceAtLeast(4f)
                    drawCircle(AmberThink.copy(alpha = 0.3f), rad * 1.4f, Offset(cx, cy))
                    drawCircle(AmberThink, rad, Offset(cx, cy))
                    drawCircle(Color.White, rad * 0.35f, Offset(cx, cy))
                }
            }

            // Cockpit reticle + lasers
            val aim = Offset(droneX * w, droneY * h)
            if (laserTimer > 0f) {
                drawLine(CyanSpark, Offset(0f, h * 0.92f), aim, 4.dp.toPx())
                drawLine(CyanSpark, Offset(w, h * 0.92f), aim, 4.dp.toPx())
            }
            drawCircle(CyanSpark, 20.dp.toPx(), aim, style = Stroke(2.dp.toPx()))
            drawLine(CyanSpark, Offset(aim.x - 28.dp.toPx(), aim.y), Offset(aim.x + 28.dp.toPx(), aim.y), 1.5.dp.toPx())
            drawLine(CyanSpark, Offset(aim.x, aim.y - 28.dp.toPx()), Offset(aim.x, aim.y + 28.dp.toPx()), 1.5.dp.toPx())
        }

        Button(
            onClick = { fireTwinLasers() },
            colors = ButtonDefaults.buttonColors(containerColor = CyanSpark, contentColor = Color.Black),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .height(52.dp),
        ) {
            Text("BLAST CORE", fontWeight = FontWeight.Bold)
        }
    }
}

private data class SniperTarget(var x: Float, var y: Float, var vx: Float, val radius: Float, val isBonus: Boolean)

@Composable
fun SniperRooftopGame(
    isPlaying: Boolean,
    resetSignal: Int,
    onHudChange: (ArcadeHudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var aimX by remember(resetSignal) { mutableFloatStateOf(0.5f) }
    var aimY by remember(resetSignal) { mutableFloatStateOf(0.5f) }
    var zoomed by remember(resetSignal) { mutableStateOf(false) }
    var windX by remember(resetSignal) { mutableFloatStateOf(0.015f) }
    var score by remember(resetSignal) { mutableIntStateOf(0) }
    var shields by remember(resetSignal) { mutableIntStateOf(5) }
    var wave by remember(resetSignal) { mutableIntStateOf(1) }
    var flash by remember(resetSignal) { mutableFloatStateOf(0f) }
    var isGameOver by remember(resetSignal) { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }
    val targets = remember(resetSignal) { mutableStateListOf<SniperTarget>() }

    LaunchedEffect(resetSignal) {
        targets.clear()
        repeat(4) {
            targets.add(SniperTarget(0.2f + Random.nextFloat() * 0.6f, 0.2f + Random.nextFloat() * 0.55f, (Random.nextFloat() - 0.5f) * 0.35f, 0.055f, it == 0))
        }
        onHudChange(ArcadeHudState(0, 1, 5, 5, "Wind +${(windX * 1000).toInt()}"))
    }

    fun takeShot() {
        if (!isPlaying || isGameOver) return
        flash = 1f
        val shotX = aimX + windX * (if (zoomed) 0.4f else 1f)
        val hitTol = if (zoomed) 0.075f else 0.05f
        val hitIdx = targets.indexOfFirst { hypot(it.x - shotX, it.y - aimY) <= it.radius + hitTol }
        if (hitIdx >= 0) {
            val t = targets.removeAt(hitIdx)
            val distFromCenter = hypot(t.x - shotX, t.y - aimY)
            val headshot = distFromCenter < t.radius * 0.55f
            score += if (headshot) 100 else if (t.isBonus) 75 else 40
            wave = 1 + score / 300
            windX = (Random.nextFloat() - 0.5f) * 0.045f
            targets.add(
                SniperTarget(
                    x = if (Random.nextBoolean()) 0.08f else 0.92f,
                    y = 0.16f + Random.nextFloat() * 0.62f,
                    vx = (if (Random.nextBoolean()) 1f else -1f) * (0.14f + wave * 0.03f + Random.nextFloat() * 0.15f),
                    radius = (0.052f - wave * 0.002f).coerceAtLeast(0.028f),
                    isBonus = Random.nextFloat() < 0.25f,
                )
            )
        } else {
            shields -= 1
            if (shields <= 0) isGameOver = true
        }
        onHudChange(ArcadeHudState(score, wave, shields, 5, "Wind ${"%+.1f".format(windX * 100)}", isGameOver))
    }

    LaunchedEffect(isPlaying, isGameOver, resetSignal) {
        if (!isPlaying || isGameOver) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNs == 0L) { lastNs = now; return@withFrameNanos }
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = now
                if (flash > 0f) flash = (flash - dt * 5f).coerceAtLeast(0f)
                for (t in targets) {
                    t.x += t.vx * dt
                    if (t.x < 0.06f || t.x > 0.94f) t.vx = -t.vx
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
                    detectDragGestures { change, drag ->
                        change.consume()
                        val sens = if (zoomed) 0.45f else 1f
                        aimX = (aimX + (drag.x / size.width.coerceAtLeast(1)) * sens).coerceIn(0.05f, 0.95f)
                        aimY = (aimY + (drag.y / size.height.coerceAtLeast(1)) * sens).coerceIn(0.08f, 0.92f)
                    }
                }
                .pointerInput(isPlaying, isGameOver) {
                    detectTapGestures { takeShot() }
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            val w = size.width
            val h = size.height
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0A1424), Color(0xFF18253A), Color(0xFF0B101D))))

            // Rooftop skyline silhouettes
            for (i in 0 until 7) {
                val bx = i * (w / 7f)
                val bh = h * (0.28f + ((i * 37) % 5) * 0.07f)
                drawRect(Color(0xFF080D18), Offset(bx, h - bh), Size(w / 7f - 4f, bh))
            }

            // Targets
            val zoomFactor = if (zoomed) 1.65f else 1f
            for (t in targets) {
                val tx = w * 0.5f + (t.x - aimX) * w * zoomFactor
                val ty = h * 0.5f + (t.y - aimY) * h * zoomFactor
                val rad = t.radius * w * zoomFactor
                val c = if (t.isBonus) AmberThink else RoseError
                drawCircle(c.copy(alpha = 0.25f), rad * 1.4f, Offset(tx, ty))
                drawCircle(c, rad, Offset(tx, ty))
                drawCircle(Color.White, rad * 0.38f, Offset(tx, ty))
            }

            // Scope vignette & reticle
            val scopePos = Offset(w * 0.5f, h * 0.5f)
            val scopeR = minOf(w, h) * 0.36f
            drawCircle(Color(0xAA020409), scopeR * 1.75f, scopePos, style = Stroke(scopeR * 1.5f))
            drawCircle(EmeraldSync.copy(alpha = 0.9f), scopeR, scopePos, style = Stroke(2.dp.toPx()))
            drawLine(EmeraldSync.copy(alpha = 0.7f), Offset(scopePos.x - scopeR, scopePos.y), Offset(scopePos.x + scopeR, scopePos.y), 1.5.dp.toPx())
            drawLine(EmeraldSync.copy(alpha = 0.7f), Offset(scopePos.x, scopePos.y - scopeR), Offset(scopePos.x, scopePos.y + scopeR), 1.5.dp.toPx())
            // Wind dot
            drawCircle(CyanSpark, 4.dp.toPx(), Offset(scopePos.x - windX * w * zoomFactor, scopePos.y))
            if (flash > 0f) drawRect(Color.White.copy(alpha = flash * 0.3f))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            OutlinedButton(
                onClick = { zoomed = !zoomed },
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(50.dp),
            ) {
                Text(if (zoomed) "3x ZOOM" else "1x SCOPE", color = EmeraldSync)
            }
            Button(
                onClick = { takeShot() },
                colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(50.dp),
            ) {
                Text("FIRE", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class StarEnemy(var x: Float, var y: Float, var z: Float, val isRock: Boolean)

@Composable
fun StarfighterCockpitGame(
    isPlaying: Boolean,
    resetSignal: Int,
    onHudChange: (ArcadeHudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var crossX by remember(resetSignal) { mutableFloatStateOf(0.5f) }
    var crossY by remember(resetSignal) { mutableFloatStateOf(0.5f) }
    var score by remember(resetSignal) { mutableIntStateOf(0) }
    var shields by remember(resetSignal) { mutableIntStateOf(5) }
    var wave by remember(resetSignal) { mutableIntStateOf(1) }
    var laserFlash by remember(resetSignal) { mutableFloatStateOf(0f) }
    var isGameOver by remember(resetSignal) { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }
    val stars = remember { List(48) { Triple((Random.nextFloat() - 0.5f) * 2f, (Random.nextFloat() - 0.5f) * 2f, Random.nextFloat()) }.toMutableList() }
    val enemies = remember(resetSignal) { mutableStateListOf<StarEnemy>() }

    LaunchedEffect(resetSignal) {
        onHudChange(ArcadeHudState(0, 1, 5, 5, "Lock Ready"))
    }

    fun firePlasma() {
        if (!isPlaying || isGameOver) return
        laserFlash = 1f
        val iter = enemies.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            val sx = 0.5f + (e.x / (1.15f - e.z).coerceAtLeast(0.15f)) * 0.45f
            val sy = 0.5f + (e.y / (1.15f - e.z).coerceAtLeast(0.15f)) * 0.45f
            if (hypot(sx - crossX, sy - crossY) < 0.12f) {
                iter.remove()
                score += if (e.isRock) 30 else 65
                wave = 1 + score / 350
                onHudChange(ArcadeHudState(score, wave, shields, 5, "Wave $wave", isGameOver))
                break
            }
        }
    }

    LaunchedEffect(isPlaying, isGameOver, resetSignal) {
        if (!isPlaying || isGameOver) return@LaunchedEffect
        var lastNs = 0L
        var spawnAcc = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNs == 0L) { lastNs = now; return@withFrameNanos }
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = now
                if (laserFlash > 0f) laserFlash = (laserFlash - dt * 6f).coerceAtLeast(0f)

                for (i in stars.indices) {
                    val s = stars[i]
                    val nz = s.third + dt * 0.55f
                    stars[i] = if (nz > 1f) Triple((Random.nextFloat() - 0.5f) * 2f, (Random.nextFloat() - 0.5f) * 2f, 0.05f) else s.copy(third = nz)
                }
                spawnAcc += dt * (1f + wave * 0.15f)
                if (spawnAcc >= 0.78f && enemies.size < 10) {
                    spawnAcc = 0f
                    enemies.add(StarEnemy((Random.nextFloat() - 0.5f) * 0.7f, (Random.nextFloat() - 0.5f) * 0.6f, 0.05f, Random.nextFloat() < 0.35f))
                }
                val iter = enemies.iterator()
                while (iter.hasNext()) {
                    val e = iter.next()
                    e.z += dt * (0.28f + wave * 0.04f)
                    if (e.z >= 1f) {
                        iter.remove()
                        shields -= 1
                        if (shields <= 0) isGameOver = true
                        onHudChange(ArcadeHudState(score, wave, shields, 5, "Wave $wave", isGameOver))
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
                    detectDragGestures { change, _ ->
                        change.consume()
                        if (size.width > 0 && size.height > 0) {
                            crossX = (change.position.x / size.width).coerceIn(0.08f, 0.92f)
                            crossY = (change.position.y / size.height).coerceIn(0.10f, 0.88f)
                        }
                    }
                }
                .pointerInput(isPlaying, isGameOver) {
                    detectTapGestures { firePlasma() }
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            val w = size.width
            val h = size.height
            drawRect(Color(0xFF040712))

            // 3D Starfield
            for ((sx, sy, sz) in stars) {
                val px = (0.5f + sx * sz) * w
                val py = (0.5f + sy * sz) * h
                drawCircle(Color.White.copy(alpha = sz), (1.2f + sz * 2f).dp.toPx(), Offset(px, py))
            }

            // Approaching fighters / asteroids
            for (e in enemies.sortedBy { it.z }) {
                val denom = (1.15f - e.z).coerceAtLeast(0.15f)
                val sx = (0.5f + (e.x / denom) * 0.45f) * w
                val sy = (0.5f + (e.y / denom) * 0.45f) * h
                val rad = (10.dp.toPx() + e.z * 32.dp.toPx())
                val col = if (e.isRock) AmberThink else RoseError
                if (e.isRock) {
                    drawCircle(col.copy(alpha = 0.25f), rad * 1.3f, Offset(sx, sy))
                    drawCircle(col, rad, Offset(sx, sy))
                } else {
                    val ship = Path().apply {
                        moveTo(sx, sy - rad * 0.7f)
                        lineTo(sx - rad, sy + rad * 0.5f)
                        lineTo(sx + rad, sy + rad * 0.5f)
                        close()
                    }
                    drawPath(ship, col)
                    drawRect(CyanSpark.copy(alpha = 0.7f), Offset(sx - rad * 1.2f, sy - rad * 1.2f), Size(rad * 2.4f, rad * 2.4f), style = Stroke(1.2.dp.toPx()))
                }
            }

            // Cockpit struts + crosshair + twin laser beams
            val aim = Offset(crossX * w, crossY * h)
            if (laserFlash > 0f) {
                drawLine(EmeraldSync.copy(alpha = laserFlash), Offset(w * 0.1f, h), aim, 4.dp.toPx())
                drawLine(EmeraldSync.copy(alpha = laserFlash), Offset(w * 0.9f, h), aim, 4.dp.toPx())
            }
            drawLine(Color(0xFF1A2744), Offset(0f, h * 0.75f), Offset(w * 0.18f, 0f), 5.dp.toPx())
            drawLine(Color(0xFF1A2744), Offset(w, h * 0.75f), Offset(w * 0.82f, 0f), 5.dp.toPx())
            drawCircle(CyanSpark, 22.dp.toPx(), aim, style = Stroke(2.dp.toPx()))
            drawCircle(RoseError, 4.dp.toPx(), aim)
        }

        Button(
            onClick = { firePlasma() },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSync, contentColor = Color.Black),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .height(52.dp),
        ) {
            Text("FIRE CANNONS", fontWeight = FontWeight.Bold)
        }
    }
}
