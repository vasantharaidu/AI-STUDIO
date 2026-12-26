package com.example.ui.components.arcade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import kotlin.random.Random

private data class BossBullet(var x: Float, var y: Float, val vx: Float, val vy: Float, val isPlayer: Boolean)
private data class BossEnemy(var x: Float, var y: Float, var vx: Float, var vy: Float, var hp: Int, val maxHp: Int, val isBoss: Boolean)
private data class PowerOrb(var x: Float, var y: Float)

@Composable
fun NeonBossRushGame(
    isPlaying: Boolean,
    resetSignal: Int,
    onHudChange: (ArcadeHudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var shipX by remember(resetSignal) { mutableFloatStateOf(0.5f) }
    var shipY by remember(resetSignal) { mutableFloatStateOf(0.84f) }
    var spreadLevel by remember(resetSignal) { mutableIntStateOf(1) }
    var score by remember(resetSignal) { mutableIntStateOf(0) }
    var wave by remember(resetSignal) { mutableIntStateOf(1) }
    var shields by remember(resetSignal) { mutableIntStateOf(4) }
    var isGameOver by remember(resetSignal) { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }

    val bullets = remember(resetSignal) { mutableStateListOf<BossBullet>() }
    val enemies = remember(resetSignal) { mutableStateListOf<BossEnemy>() }
    val orbs = remember(resetSignal) { mutableStateListOf<PowerOrb>() }

    LaunchedEffect(resetSignal) {
        onHudChange(ArcadeHudState(0, 1, 4, 4, "Spread x1"))
    }

    LaunchedEffect(isPlaying, isGameOver, resetSignal) {
        if (!isPlaying || isGameOver) return@LaunchedEffect
        var lastNs = 0L
        var fireT = 0f
        var spawnT = 0f
        var killsThisWave = 0
        var bossActive = false
        while (true) {
            withFrameNanos { now ->
                if (lastNs == 0L) { lastNs = now; return@withFrameNanos }
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = now

                fireT += dt
                if (fireT >= 0.16f) {
                    fireT = 0f
                    bullets.add(BossBullet(shipX, shipY - 0.04f, 0f, -1.25f, true))
                    if (spreadLevel >= 2) {
                        bullets.add(BossBullet(shipX - 0.02f, shipY - 0.03f, -0.22f, -1.2f, true))
                        bullets.add(BossBullet(shipX + 0.02f, shipY - 0.03f, 0.22f, -1.2f, true))
                    }
                    if (spreadLevel >= 3) {
                        bullets.add(BossBullet(shipX - 0.03f, shipY - 0.02f, -0.42f, -1.12f, true))
                        bullets.add(BossBullet(shipX + 0.03f, shipY - 0.02f, 0.42f, -1.12f, true))
                    }
                }

                spawnT += dt
                if (!bossActive && spawnT >= (0.85f - wave * 0.05f).coerceAtLeast(0.35f) && enemies.size < 9) {
                    spawnT = 0f
                    if (killsThisWave >= 7 + wave * 2) {
                        bossActive = true
                        val bhp = 16 + wave * 8
                        enemies.add(BossEnemy(0.5f, 0.14f, 0.24f, 0f, bhp, bhp, true))
                    } else {
                        val hp = 1 + wave / 3
                        enemies.add(BossEnemy(0.12f + Random.nextFloat() * 0.76f, -0.05f, (Random.nextFloat() - 0.5f) * 0.2f, 0.26f + wave * 0.03f, hp, hp, false))
                    }
                }

                val bIt = bullets.iterator()
                while (bIt.hasNext()) {
                    val b = bIt.next()
                    b.x += b.vx * dt
                    b.y += b.vy * dt
                    if (b.y < -0.06f || b.y > 1.06f || b.x < -0.05f || b.x > 1.05f) {
                        bIt.remove()
                        continue
                    }
                    if (b.isPlayer) {
                        val hit = enemies.indexOfFirst { hypot(it.x - b.x, it.y - b.y) < (if (it.isBoss) 0.10f else 0.055f) }
                        if (hit >= 0) {
                            bIt.remove()
                            val e = enemies[hit]
                            e.hp -= 1
                            if (e.hp <= 0) {
                                enemies.removeAt(hit)
                                if (e.isBoss) {
                                    bossActive = false
                                    killsThisWave = 0
                                    wave += 1
                                    score += 250
                                    orbs.add(PowerOrb(e.x, e.y))
                                } else {
                                    killsThisWave++
                                    score += 30
                                    if (Random.nextFloat() < 0.16f) orbs.add(PowerOrb(e.x, e.y))
                                }
                                onHudChange(ArcadeHudState(score, wave, shields, 4, "Spread x$spreadLevel", isGameOver))
                            }
                        }
                    } else if (hypot(b.x - shipX, b.y - shipY) < 0.045f) {
                        bIt.remove()
                        shields -= 1
                        if (shields <= 0) isGameOver = true
                        onHudChange(ArcadeHudState(score, wave, shields, 4, "Spread x$spreadLevel", isGameOver))
                    }
                }

                val eIt = enemies.iterator()
                while (eIt.hasNext()) {
                    val e = eIt.next()
                    e.x += e.vx * dt
                    e.y += e.vy * dt
                    if (e.x < 0.08f || e.x > 0.92f) e.vx = -e.vx
                    if (e.isBoss && Random.nextFloat() < dt * (1.8f + wave * 0.25f)) {
                        bullets.add(BossBullet(e.x, e.y + 0.05f, (Random.nextFloat() - 0.5f) * 0.35f, 0.48f, false))
                    }
                    if (hypot(e.x - shipX, e.y - shipY) < (if (e.isBoss) 0.10f else 0.06f)) {
                        if (!e.isBoss) eIt.remove()
                        shields -= 1
                        if (shields <= 0) isGameOver = true
                        onHudChange(ArcadeHudState(score, wave, shields, 4, "Spread x$spreadLevel", isGameOver))
                    } else if (e.y > 1.08f) {
                        eIt.remove()
                    }
                }

                val oIt = orbs.iterator()
                while (oIt.hasNext()) {
                    val o = oIt.next()
                    o.y += 0.28f * dt
                    if (hypot(o.x - shipX, o.y - shipY) < 0.065f) {
                        oIt.remove()
                        spreadLevel = (spreadLevel + 1).coerceAtMost(3)
                        score += 50
                        onHudChange(ArcadeHudState(score, wave, shields, 4, "Spread x$spreadLevel", isGameOver))
                    } else if (o.y > 1.06f) oIt.remove()
                }
                tick++
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isPlaying, isGameOver) {
                detectDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0 && size.height > 0) {
                        shipX = (change.position.x / size.width).coerceIn(0.08f, 0.92f)
                        shipY = (change.position.y / size.height).coerceIn(0.25f, 0.92f)
                    }
                }
            },
    ) {
        @Suppress("UNUSED_EXPRESSION")
        tick
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF050814), Color(0xFF0F162B))))
        for (o in orbs) {
            drawCircle(EmeraldSync.copy(alpha = 0.3f), 14.dp.toPx(), Offset(o.x * w, o.y * h))
            drawCircle(EmeraldSync, 7.dp.toPx(), Offset(o.x * w, o.y * h))
        }
        for (b in bullets) {
            val c = if (b.isPlayer) CyanSpark else RoseError
            drawCircle(c, (if (b.isPlayer) 4f else 5f).dp.toPx(), Offset(b.x * w, b.y * h))
        }
        for (e in enemies) {
            val cx = e.x * w
            val cy = e.y * h
            if (e.isBoss) {
                drawRoundRect(RoseError, Offset(cx - 40.dp.toPx(), cy - 18.dp.toPx()), Size(80.dp.toPx(), 36.dp.toPx()), CornerRadius(10.dp.toPx()))
                val pct = (e.hp.toFloat() / e.maxHp).coerceIn(0f, 1f)
                drawRect(Color.White.copy(alpha = 0.25f), Offset(cx - 34.dp.toPx(), cy - 26.dp.toPx()), Size(68.dp.toPx(), 5.dp.toPx()))
                drawRect(AmberThink, Offset(cx - 34.dp.toPx(), cy - 26.dp.toPx()), Size(68.dp.toPx() * pct, 5.dp.toPx()))
            } else {
                drawCircle(RoseError, 14.dp.toPx(), Offset(cx, cy))
                drawCircle(AmberThink, 5.dp.toPx(), Offset(cx, cy))
            }
        }
        val px = shipX * w
        val py = shipY * h
        val ship = Path().apply {
            moveTo(px, py - 18.dp.toPx())
            lineTo(px - 15.dp.toPx(), py + 13.dp.toPx())
            lineTo(px + 15.dp.toPx(), py + 13.dp.toPx())
            close()
        }
        drawPath(ship, CyanSpark)
    }
}

private data class TwinEnemy(var x: Float, var y: Float, val hp: Int = 1)
private data class TwinShot(var x: Float, var y: Float, val vx: Float, val vy: Float)

@Composable
fun TwinStickArenaGame(
    isPlaying: Boolean,
    resetSignal: Int,
    onHudChange: (ArcadeHudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var px by remember(resetSignal) { mutableFloatStateOf(0.5f) }
    var py by remember(resetSignal) { mutableFloatStateOf(0.5f) }
    var moveX by remember(resetSignal) { mutableFloatStateOf(0f) }
    var moveY by remember(resetSignal) { mutableFloatStateOf(0f) }
    var aimAngle by remember(resetSignal) { mutableFloatStateOf(0f) }
    var isFiring by remember(resetSignal) { mutableStateOf(false) }
    var empCharge by remember(resetSignal) { mutableFloatStateOf(1f) }
    var empPulse by remember(resetSignal) { mutableFloatStateOf(0f) }
    var score by remember(resetSignal) { mutableIntStateOf(0) }
    var wave by remember(resetSignal) { mutableIntStateOf(1) }
    var shields by remember(resetSignal) { mutableIntStateOf(4) }
    var isGameOver by remember(resetSignal) { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }
    val enemies = remember(resetSignal) { mutableStateListOf<TwinEnemy>() }
    val shots = remember(resetSignal) { mutableStateListOf<TwinShot>() }

    LaunchedEffect(resetSignal) {
        onHudChange(ArcadeHudState(0, 1, 4, 4, "EMP 100%"))
    }

    fun triggerEmp() {
        if (!isPlaying || isGameOver || empCharge < 1f) return
        empCharge = 0f
        empPulse = 1f
        score += enemies.size * 25
        enemies.clear()
        wave = 1 + score / 300
        onHudChange(ArcadeHudState(score, wave, shields, 4, "EMP 0%", isGameOver))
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

                px = (px + moveX * 0.42f * dt).coerceIn(0.06f, 0.94f)
                py = (py + moveY * 0.42f * dt).coerceIn(0.06f, 0.94f)
                if (empPulse > 0f) empPulse = (empPulse - dt * 2.5f).coerceAtLeast(0f)
                empCharge = (empCharge + dt * 0.10f).coerceAtMost(1f)

                fireT += dt
                if ((isFiring || enemies.isNotEmpty()) && fireT >= 0.18f) {
                    fireT = 0f
                    shots.add(TwinShot(px, py, cos(aimAngle) * 1.1f, sin(aimAngle) * 1.1f))
                }
                spawnT += dt * (1f + wave * 0.14f)
                if (spawnT >= 0.72f && enemies.size < 16) {
                    spawnT = 0f
                    val edge = Random.nextInt(4)
                    val ex = when (edge) { 0 -> 0f; 1 -> 1f; else -> Random.nextFloat() }
                    val ey = when (edge) { 2 -> 0f; 3 -> 1f; else -> Random.nextFloat() }
                    enemies.add(TwinEnemy(ex, ey))
                }

                val sIt = shots.iterator()
                while (sIt.hasNext()) {
                    val s = sIt.next()
                    s.x += s.vx * dt
                    s.y += s.vy * dt
                    if (s.x < -0.05f || s.x > 1.05f || s.y < -0.05f || s.y > 1.05f) {
                        sIt.remove()
                        continue
                    }
                    val idx = enemies.indexOfFirst { hypot(it.x - s.x, it.y - s.y) < 0.048f }
                    if (idx >= 0) {
                        sIt.remove()
                        enemies.removeAt(idx)
                        score += 25
                        wave = 1 + score / 300
                        onHudChange(ArcadeHudState(score, wave, shields, 4, "EMP ${(empCharge * 100).toInt()}%", isGameOver))
                    }
                }

                val eIt = enemies.iterator()
                while (eIt.hasNext()) {
                    val e = eIt.next()
                    val dx = px - e.x
                    val dy = py - e.y
                    val d = hypot(dx, dy).coerceAtLeast(0.01f)
                    val sp = (0.16f + wave * 0.02f).coerceAtMost(0.36f)
                    e.x += (dx / d) * sp * dt
                    e.y += (dy / d) * sp * dt
                    if (d < 0.055f) {
                        eIt.remove()
                        shields -= 1
                        if (shields <= 0) isGameOver = true
                        onHudChange(ArcadeHudState(score, wave, shields, 4, "EMP ${(empCharge * 100).toInt()}%", isGameOver))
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
                        onDragEnd = { moveX = 0f; moveY = 0f; isFiring = false },
                        onDragCancel = { moveX = 0f; moveY = 0f; isFiring = false },
                    ) { change, drag ->
                        change.consume()
                        if (change.position.x < size.width * 0.5f) {
                            moveX = (moveX + drag.x / 50f).coerceIn(-1f, 1f)
                            moveY = (moveY + drag.y / 50f).coerceIn(-1f, 1f)
                        } else {
                            isFiring = true
                            val dx = (change.position.x / size.width.coerceAtLeast(1)) - px
                            val dy = (change.position.y / size.height.coerceAtLeast(1)) - py
                            aimAngle = atan2(dy, dx)
                        }
                    }
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            val w = size.width
            val h = size.height
            drawRect(Color(0xFF090C18))
            if (empPulse > 0f) {
                drawCircle(CyanSpark.copy(alpha = empPulse * 0.5f), (1f - empPulse) * w * 0.6f, Offset(px * w, py * h), style = Stroke(4.dp.toPx()))
            }
            for (e in enemies) {
                drawCircle(RoseError, 11.dp.toPx(), Offset(e.x * w, e.y * h))
            }
            for (s in shots) {
                drawCircle(AmberThink, 4.dp.toPx(), Offset(s.x * w, s.y * h))
            }
            val pOff = Offset(px * w, py * h)
            drawCircle(EmeraldSync, 14.dp.toPx(), pOff)
            drawLine(Color.White, pOff, Offset(pOff.x + cos(aimAngle) * 22.dp.toPx(), pOff.y + sin(aimAngle) * 22.dp.toPx()), 4.dp.toPx())
        }

        Button(
            onClick = { triggerEmp() },
            enabled = empCharge >= 1f,
            colors = ButtonDefaults.buttonColors(containerColor = CyanSpark, contentColor = Color.Black),
            shape = RoundedCornerShape(50),
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).height(50.dp),
        ) {
            Text(if (empCharge >= 1f) "EMP READY" else "EMP ${(empCharge * 100).toInt()}%", fontWeight = FontWeight.Bold)
        }
    }
}

private data class BunkerMech(var x: Float, var y: Float, val speed: Float)
private data class TurretBolt(var x: Float, var y: Float, val vx: Float, val vy: Float)

@Composable
fun BunkerDefenseGame(
    isPlaying: Boolean,
    resetSignal: Int,
    onHudChange: (ArcadeHudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var turretAngle by remember(resetSignal) { mutableFloatStateOf(-PI.toFloat() / 2f) }
    var empCharge by remember(resetSignal) { mutableFloatStateOf(0.5f) }
    var score by remember(resetSignal) { mutableIntStateOf(0) }
    var wave by remember(resetSignal) { mutableIntStateOf(1) }
    var shields by remember(resetSignal) { mutableIntStateOf(5) }
    var isGameOver by remember(resetSignal) { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }
    val mechs = remember(resetSignal) { mutableStateListOf<BunkerMech>() }
    val bolts = remember(resetSignal) { mutableStateListOf<TurretBolt>() }

    LaunchedEffect(resetSignal) {
        onHudChange(ArcadeHudState(0, 1, 5, 5, "Wall Intact"))
    }

    fun fireTurret(angle: Float) {
        if (!isPlaying || isGameOver) return
        bolts.add(TurretBolt(0.5f, 0.86f, cos(angle) * 1.25f, sin(angle) * 1.25f))
    }

    LaunchedEffect(isPlaying, isGameOver, resetSignal) {
        if (!isPlaying || isGameOver) return@LaunchedEffect
        var lastNs = 0L
        var spawnT = 0f
        var autoFireT = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNs == 0L) { lastNs = now; return@withFrameNanos }
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = now
                empCharge = (empCharge + dt * 0.09f).coerceAtMost(1f)

                autoFireT += dt
                if (autoFireT >= 0.24f) {
                    autoFireT = 0f
                    fireTurret(turretAngle)
                }
                spawnT += dt * (1f + wave * 0.16f)
                if (spawnT >= 0.7f && mechs.size < 14) {
                    spawnT = 0f
                    mechs.add(BunkerMech(0.08f + Random.nextFloat() * 0.84f, -0.04f, 0.16f + wave * 0.025f))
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
                    val hit = mechs.indexOfFirst { hypot(it.x - b.x, it.y - b.y) < 0.05f }
                    if (hit >= 0) {
                        bIt.remove()
                        mechs.removeAt(hit)
                        score += 20
                        wave = 1 + score / 250
                        onHudChange(ArcadeHudState(score, wave, shields, 5, "EMP ${(empCharge * 100).toInt()}%", isGameOver))
                    }
                }

                val mIt = mechs.iterator()
                while (mIt.hasNext()) {
                    val m = mIt.next()
                    m.y += m.speed * dt
                    if (m.y >= 0.84f) {
                        mIt.remove()
                        shields -= 1
                        if (shields <= 0) isGameOver = true
                        onHudChange(ArcadeHudState(score, wave, shields, 5, "EMP ${(empCharge * 100).toInt()}%", isGameOver))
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
                            val dx = (change.position.x / size.width) - 0.5f
                            val dy = ((change.position.y / size.height) - 0.86f).coerceAtMost(-0.08f)
                            turretAngle = atan2(dy, dx)
                        }
                    }
                }
                .pointerInput(isPlaying, isGameOver) {
                    detectTapGestures { pos ->
                        if (size.width > 0 && size.height > 0) {
                            val dx = (pos.x / size.width) - 0.5f
                            val dy = ((pos.y / size.height) - 0.86f).coerceAtMost(-0.08f)
                            turretAngle = atan2(dy, dx)
                            fireTurret(turretAngle)
                        }
                    }
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            val w = size.width
            val h = size.height
            drawRect(Color(0xFF070C17))
            for (m in mechs) {
                drawRoundRect(RoseError, Offset(m.x * w - 12.dp.toPx(), m.y * h - 12.dp.toPx()), Size(24.dp.toPx(), 24.dp.toPx()), CornerRadius(6.dp.toPx()))
            }
            for (b in bolts) {
                drawCircle(EmeraldSync, 4.5.dp.toPx(), Offset(b.x * w, b.y * h))
            }
            // Bunker wall + turret
            drawRect(IndigoPrism.copy(alpha = 0.6f), Offset(0f, h * 0.86f), Size(w, h * 0.14f))
            val tBase = Offset(w * 0.5f, h * 0.86f)
            drawLine(CyanSpark, tBase, Offset(tBase.x + cos(turretAngle) * 38.dp.toPx(), tBase.y + sin(turretAngle) * 38.dp.toPx()), 6.dp.toPx())
            drawCircle(EmeraldSync, 18.dp.toPx(), tBase)
        }

        Button(
            onClick = {
                if (empCharge >= 1f && isPlaying && !isGameOver) {
                    empCharge = 0f
                    score += mechs.size * 20
                    mechs.clear()
                    onHudChange(ArcadeHudState(score, wave, shields, 5, "EMP 0%", isGameOver))
                }
            },
            enabled = empCharge >= 1f,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSync, contentColor = Color.Black),
            shape = RoundedCornerShape(50),
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).height(50.dp),
        ) {
            Text(if (empCharge >= 1f) "BLAST EMP" else "EMP ${(empCharge * 100).toInt()}%", fontWeight = FontWeight.Bold)
        }
    }
}

private data class GunshipTarget(var x: Float, var y: Float, val isFlak: Boolean)
private data class GunshipShot(var x: Float, var y: Float, val isRocket: Boolean)

@Composable
fun GunshipStrikeGame(
    isPlaying: Boolean,
    resetSignal: Int,
    onHudChange: (ArcadeHudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var chopperY by remember(resetSignal) { mutableFloatStateOf(0.5f) }
    var rockets by remember(resetSignal) { mutableIntStateOf(3) }
    var score by remember(resetSignal) { mutableIntStateOf(0) }
    var wave by remember(resetSignal) { mutableIntStateOf(1) }
    var shields by remember(resetSignal) { mutableIntStateOf(4) }
    var isGameOver by remember(resetSignal) { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }
    val targets = remember(resetSignal) { mutableStateListOf<GunshipTarget>() }
    val shots = remember(resetSignal) { mutableStateListOf<GunshipShot>() }

    LaunchedEffect(resetSignal) {
        onHudChange(ArcadeHudState(0, 1, 4, 4, "Rockets 3"))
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

                fireT += dt
                if (fireT >= 0.18f) {
                    fireT = 0f
                    shots.add(GunshipShot(0.22f, chopperY, false))
                }
                spawnT += dt * (1f + wave * 0.15f)
                if (spawnT >= 0.65f && targets.size < 12) {
                    spawnT = 0f
                    targets.add(GunshipTarget(1.05f, 0.12f + Random.nextFloat() * 0.76f, Random.nextFloat() < 0.35f))
                }

                val sIt = shots.iterator()
                while (sIt.hasNext()) {
                    val s = sIt.next()
                    s.x += (if (s.isRocket) 1.3f else 1.0f) * dt
                    if (s.x > 1.06f) { sIt.remove(); continue }
                    val hit = targets.indexOfFirst { hypot(it.x - s.x, it.y - s.y) < (if (s.isRocket) 0.10f else 0.055f) }
                    if (hit >= 0) {
                        if (!s.isRocket) sIt.remove()
                        targets.removeAt(hit)
                        score += 30
                        if (score % 300 == 0) rockets = (rockets + 1).coerceAtMost(5)
                        wave = 1 + score / 280
                        onHudChange(ArcadeHudState(score, wave, shields, 4, "Rockets $rockets", isGameOver))
                    }
                }

                val tIt = targets.iterator()
                while (tIt.hasNext()) {
                    val t = tIt.next()
                    t.x -= (0.34f + wave * 0.03f) * dt
                    if (hypot(t.x - 0.18f, t.y - chopperY) < 0.06f) {
                        tIt.remove()
                        shields -= 1
                        if (shields <= 0) isGameOver = true
                        onHudChange(ArcadeHudState(score, wave, shields, 4, "Rockets $rockets", isGameOver))
                    } else if (t.x < -0.08f) tIt.remove()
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
                        if (size.height > 0) {
                            chopperY = (change.position.y / size.height).coerceIn(0.10f, 0.88f)
                        }
                    }
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            val w = size.width
            val h = size.height
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0A1020), Color(0xFF171E35))))
            drawRect(Color(0xFF0E1826), Offset(0f, h * 0.90f), Size(w, h * 0.10f))

            for (t in targets) {
                val c = if (t.isFlak) AmberThink else RoseError
                drawCircle(c, 13.dp.toPx(), Offset(t.x * w, t.y * h))
            }
            for (s in shots) {
                drawRoundRect(
                    color = if (s.isRocket) RoseError else CyanSpark,
                    topLeft = Offset(s.x * w, s.y * h - 3.dp.toPx()),
                    size = Size((if (s.isRocket) 18 else 11).dp.toPx(), 6.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
            }
            val cx = w * 0.18f
            val cy = chopperY * h
            drawRoundRect(EmeraldSync, Offset(cx - 22.dp.toPx(), cy - 10.dp.toPx()), Size(44.dp.toPx(), 20.dp.toPx()), CornerRadius(8.dp.toPx()))
            drawLine(Color.White, Offset(cx - 28.dp.toPx(), cy - 14.dp.toPx()), Offset(cx + 28.dp.toPx(), cy - 14.dp.toPx()), 2.dp.toPx())
        }

        Button(
            onClick = {
                if (rockets > 0 && isPlaying && !isGameOver) {
                    rockets--
                    shots.add(GunshipShot(0.24f, chopperY, true))
                    shots.add(GunshipShot(0.24f, (chopperY - 0.08f).coerceAtLeast(0.1f), true))
                    shots.add(GunshipShot(0.24f, (chopperY + 0.08f).coerceAtMost(0.88f), true))
                    onHudChange(ArcadeHudState(score, wave, shields, 4, "Rockets $rockets", isGameOver))
                }
            },
            enabled = rockets > 0,
            colors = ButtonDefaults.buttonColors(containerColor = AmberThink, contentColor = Color.Black),
            shape = RoundedCornerShape(50),
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).height(50.dp),
        ) {
            Text("SALVO ($rockets)", fontWeight = FontWeight.Bold)
        }
    }
}

private data class TankEnemy(var x: Float, var y: Float, var vx: Float, var vy: Float)
private data class RicochetShell(var x: Float, var y: Float, var vx: Float, var vy: Float, var bounces: Int)

@Composable
fun TankRicochetGame(
    isPlaying: Boolean,
    resetSignal: Int,
    onHudChange: (ArcadeHudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tx by remember(resetSignal) { mutableFloatStateOf(0.5f) }
    var ty by remember(resetSignal) { mutableFloatStateOf(0.8f) }
    var turretAngle by remember(resetSignal) { mutableFloatStateOf(-PI.toFloat() / 2f) }
    var driveX by remember(resetSignal) { mutableFloatStateOf(0f) }
    var driveY by remember(resetSignal) { mutableFloatStateOf(0f) }
    var score by remember(resetSignal) { mutableIntStateOf(0) }
    var wave by remember(resetSignal) { mutableIntStateOf(1) }
    var shields by remember(resetSignal) { mutableIntStateOf(4) }
    var isGameOver by remember(resetSignal) { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }
    val enemies = remember(resetSignal) { mutableStateListOf<TankEnemy>() }
    val shells = remember(resetSignal) { mutableStateListOf<RicochetShell>() }

    LaunchedEffect(resetSignal) {
        enemies.clear()
        repeat(3) {
            enemies.add(TankEnemy(0.2f + it * 0.3f, 0.2f, 0.14f, 0.10f))
        }
        onHudChange(ArcadeHudState(0, 1, 4, 4, "3x Bounce"))
    }

    LaunchedEffect(isPlaying, isGameOver, resetSignal) {
        if (!isPlaying || isGameOver) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNs == 0L) { lastNs = now; return@withFrameNanos }
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = now

                tx = (tx + driveX * 0.36f * dt).coerceIn(0.08f, 0.92f)
                ty = (ty + driveY * 0.36f * dt).coerceIn(0.08f, 0.92f)

                val sIt = shells.iterator()
                while (sIt.hasNext()) {
                    val s = sIt.next()
                    s.x += s.vx * dt
                    s.y += s.vy * dt
                    if (s.x < 0.03f || s.x > 0.97f) {
                        s.vx = -s.vx
                        s.x = s.x.coerceIn(0.03f, 0.97f)
                        s.bounces--
                    }
                    if (s.y < 0.03f || s.y > 0.97f) {
                        s.vy = -s.vy
                        s.y = s.y.coerceIn(0.03f, 0.97f)
                        s.bounces--
                    }
                    // Center obstacle block bounce (x: 0.4..0.6, y: 0.42..0.58)
                    if (s.x in 0.40f..0.60f && s.y in 0.42f..0.58f) {
                        if (abs(s.x - 0.5f) > abs(s.y - 0.5f)) s.vx = -s.vx else s.vy = -s.vy
                        s.bounces--
                    }
                    if (s.bounces < 0) {
                        sIt.remove()
                        continue
                    }
                    val hit = enemies.indexOfFirst { hypot(it.x - s.x, it.y - s.y) < 0.055f }
                    if (hit >= 0) {
                        sIt.remove()
                        enemies.removeAt(hit)
                        score += 60
                        if (enemies.isEmpty()) {
                            wave++
                            repeat((2 + wave).coerceAtMost(8)) {
                                enemies.add(TankEnemy(0.15f + Random.nextFloat() * 0.7f, 0.14f + Random.nextFloat() * 0.24f, (Random.nextFloat() - 0.5f) * 0.26f, 0.10f + wave * 0.02f))
                            }
                        }
                        onHudChange(ArcadeHudState(score, wave, shields, 4, "Tanks ${enemies.size}", isGameOver))
                    }
                }

                for (e in enemies) {
                    e.x += e.vx * dt
                    e.y += e.vy * dt
                    if (e.x < 0.07f || e.x > 0.93f) e.vx = -e.vx
                    if (e.y < 0.07f || e.y > 0.93f) e.vy = -e.vy
                    if (hypot(e.x - tx, e.y - ty) < 0.075f) {
                        e.y = (e.y - 0.18f).coerceAtLeast(0.1f)
                        shields -= 1
                        if (shields <= 0) isGameOver = true
                        onHudChange(ArcadeHudState(score, wave, shields, 4, "Tanks ${enemies.size}", isGameOver))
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
                    onDragEnd = { driveX = 0f; driveY = 0f },
                    onDragCancel = { driveX = 0f; driveY = 0f },
                ) { change, drag ->
                    change.consume()
                    if (change.position.x < size.width * 0.45f) {
                        driveX = (driveX + drag.x / 40f).coerceIn(-1f, 1f)
                        driveY = (driveY + drag.y / 40f).coerceIn(-1f, 1f)
                    }
                }
            }
            .pointerInput(isPlaying, isGameOver) {
                detectTapGestures { pos ->
                    if (!isPlaying || isGameOver) return@detectTapGestures
                    if (size.width > 0 && size.height > 0 && shells.size < 6) {
                        val dx = (pos.x / size.width) - tx
                        val dy = (pos.y / size.height) - ty
                        turretAngle = atan2(dy, dx)
                        shells.add(RicochetShell(tx, ty, cos(turretAngle) * 0.78f, sin(turretAngle) * 0.78f, 3))
                    }
                }
            },
    ) {
        @Suppress("UNUSED_EXPRESSION")
        tick
        val w = size.width
        val h = size.height
        drawRect(Color(0xFF0A0F1D))
        // Arena wall + center block
        drawRect(IndigoPrism, Offset(w * 0.40f, h * 0.42f), Size(w * 0.20f, h * 0.16f))
        drawRect(CyanSpark.copy(alpha = 0.5f), Offset(w * 0.40f, h * 0.42f), Size(w * 0.20f, h * 0.16f), style = Stroke(2.dp.toPx()))

        for (e in enemies) {
            drawRoundRect(RoseError, Offset(e.x * w - 14.dp.toPx(), e.y * h - 14.dp.toPx()), Size(28.dp.toPx(), 28.dp.toPx()), CornerRadius(6.dp.toPx()))
        }
        for (s in shells) {
            drawCircle(AmberThink, 5.dp.toPx(), Offset(s.x * w, s.y * h))
        }
        val pOff = Offset(tx * w, ty * h)
        drawRoundRect(EmeraldSync, Offset(pOff.x - 15.dp.toPx(), pOff.y - 15.dp.toPx()), Size(30.dp.toPx(), 30.dp.toPx()), CornerRadius(7.dp.toPx()))
        drawLine(Color.White, pOff, Offset(pOff.x + cos(turretAngle) * 26.dp.toPx(), pOff.y + sin(turretAngle) * 26.dp.toPx()), 4.dp.toPx())
    }
}
