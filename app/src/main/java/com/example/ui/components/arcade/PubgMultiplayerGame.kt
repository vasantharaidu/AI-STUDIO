package com.example.ui.components.arcade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.example.ui.theme.AmberThink
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.EmeraldSync
import com.example.ui.theme.IndigoPrism
import com.example.ui.theme.RoseError
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class PubgBullet(var x: Float, var y: Float, val vx: Float, val vy: Float, val isPlayer1: Boolean)
private data class PubgLoot(var x: Float, var y: Float, val type: String) // "medkit", "ammo", "armor"

@Composable
fun PubgMultiplayerGame(
    isPlaying: Boolean,
    resetSignal: Int,
    onHudChange: (ArcadeHudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentUser = Firebase.auth.currentUser
    val myUid = currentUser?.uid ?: "guest_${Random.nextInt(1000, 9999)}"
    val myName = currentUser?.displayName?.substringBefore(" ") ?: "Operator"

    val dbId = remember(context) {
        val idRes = context.resources.getIdentifier("firestore_database_id", "string", context.packageName)
        if (idRes != 0) context.getString(idRes) else ""
    }
    val firestore = remember(dbId) {
        if (dbId.isNotBlank()) FirebaseFirestore.getInstance(dbId) else null
    }

    var isHost by remember(resetSignal) { mutableStateOf(false) }
    var opponentName by remember(resetSignal) { mutableStateOf("AI Combat Bot") }
    var myX by remember(resetSignal) { mutableFloatStateOf(0.3f) }
    var myY by remember(resetSignal) { mutableFloatStateOf(0.7f) }
    var myHp by remember(resetSignal) { mutableIntStateOf(100) }
    var myKills by remember(resetSignal) { mutableIntStateOf(0) }
    var myMedkits by remember(resetSignal) { mutableIntStateOf(2) }

    var oppX by remember(resetSignal) { mutableFloatStateOf(0.7f) }
    var oppY by remember(resetSignal) { mutableFloatStateOf(0.3f) }
    var oppHp by remember(resetSignal) { mutableIntStateOf(100) }

    var moveStickX by remember(resetSignal) { mutableFloatStateOf(0f) }
    var moveStickY by remember(resetSignal) { mutableFloatStateOf(0f) }
    var aimAngle by remember(resetSignal) { mutableFloatStateOf(0f) }

    var isGameOver by remember(resetSignal) { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }

    val bullets = remember(resetSignal) { mutableListOf<PubgBullet>() }
    val lootItems = remember(resetSignal) { mutableListOf<PubgLoot>() }

    // Initialize Firestore 2P Match Room sync
    DisposableEffect(firestore, myUid) {
        val db = firestore
        val listener = if (db != null) {
            val docRef = db.collection("pubg_matches").document("battle_room_alpha")
            docRef.addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists()) {
                    // Create room if missing
                    docRef.set(
                        mapOf(
                            "player1Uid" to myUid,
                            "player1Name" to myName,
                            "player1X" to 0.3f,
                            "player1Y" to 0.7f,
                            "player1Hp" to 100,
                            "status" to "waiting",
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                        SetOptions.merge()
                    )
                    isHost = true
                    return@addSnapshotListener
                }

                val p1Uid = snapshot.getString("player1Uid")
                val p2Uid = snapshot.getString("player2Uid")

                if (p1Uid == myUid) {
                    isHost = true
                    if (!p2Uid.isNullOrBlank()) {
                        opponentName = snapshot.getString("player2Name") ?: "Player 2"
                        oppX = (snapshot.getDouble("player2X") ?: 0.7f).toFloat()
                        oppY = (snapshot.getDouble("player2Y") ?: 0.3f).toFloat()
                        oppHp = (snapshot.getLong("player2Hp") ?: 100).toInt()
                    }
                } else if (p2Uid == myUid || p2Uid.isNullOrBlank()) {
                    isHost = false
                    if (p2Uid.isNullOrBlank()) {
                        // Join as Player 2
                        docRef.update(
                            mapOf(
                                "player2Uid" to myUid,
                                "player2Name" to myName,
                                "player2X" to 0.7f,
                                "player2Y" to 0.3f,
                                "player2Hp" to 100,
                                "status" to "active",
                            )
                        )
                    }
                    opponentName = snapshot.getString("player1Name") ?: "Player 1"
                    oppX = (snapshot.getDouble("player1X") ?: 0.3f).toFloat()
                    oppY = (snapshot.getDouble("player1Y") ?: 0.7f).toFloat()
                    oppHp = (snapshot.getLong("player1Hp") ?: 100).toInt()
                }
            }
        } else {
            isHost = true
            null
        }
        onDispose {
            listener?.remove()
        }
    }

    LaunchedEffect(resetSignal) {
        lootItems.clear()
        lootItems.add(PubgLoot(0.5f, 0.5f, "medkit"))
        lootItems.add(PubgLoot(0.2f, 0.3f, "ammo"))
        lootItems.add(PubgLoot(0.8f, 0.7f, "armor"))
        onHudChange(ArcadeHudState(0, 1, 4, 4, "$opponentName · 100 HP"))
    }

    fun fireWeapon() {
        if (!isPlaying || isGameOver) return
        bullets.add(PubgBullet(myX, myY, cos(aimAngle) * 1.4f, sin(aimAngle) * 1.4f, isHost))
    }

    fun useMedkit() {
        if (!isPlaying || isGameOver || myMedkits <= 0 || myHp >= 100) return
        myMedkits--
        myHp = (myHp + 40).coerceAtMost(100)
        onHudChange(ArcadeHudState(myKills * 100, 1, 4, 4, "HP $myHp · Medkits $myMedkits"))
    }

    // Main 60fps Game Loop with Bot Fallback & Cloud Sync
    LaunchedEffect(isPlaying, isGameOver, resetSignal) {
        if (!isPlaying || isGameOver) return@LaunchedEffect
        var lastNs = 0L
        var botFireTimer = 0f
        var cloudSyncTimer = 0f

        while (true) {
            withFrameNanos { now ->
                if (lastNs == 0L) { lastNs = now; return@withFrameNanos }
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = now

                // Move Player
                myX = (myX + moveStickX * 0.45f * dt).coerceIn(0.06f, 0.94f)
                myY = (myY + moveStickY * 0.45f * dt).coerceIn(0.06f, 0.94f)

                // Bot AI behavior if offline or solo
                if (firestore == null || opponentName.contains("Bot")) {
                    botFireTimer += dt
                    val dx = myX - oppX
                    val dy = myY - oppY
                    val d = hypot(dx, dy).coerceAtLeast(0.01f)
                    oppX += (dx / d) * 0.18f * dt
                    oppY += (dy / d) * 0.18f * dt
                    if (botFireTimer >= 1.6f) {
                        botFireTimer = 0f
                        bullets.add(PubgBullet(oppX, oppY, cos(atan2(myY - oppY, myX - oppX)) * 1.1f, sin(atan2(myY - oppY, myX - oppX)) * 1.1f, false))
                    }
                }

                // Sync position to Firestore every ~150ms
                cloudSyncTimer += dt
                if (firestore != null && cloudSyncTimer >= 0.15f) {
                    cloudSyncTimer = 0f
                    val docRef = firestore.collection("pubg_matches").document("battle_room_alpha")
                    if (isHost) {
                        docRef.set(mapOf("player1X" to myX, "player1Y" to myY, "player1Hp" to myHp), SetOptions.merge())
                    } else {
                        docRef.set(mapOf("player2X" to myX, "player2Y" to myY, "player2Hp" to myHp), SetOptions.merge())
                    }
                }

                // Update Bullets
                val bIt = bullets.iterator()
                while (bIt.hasNext()) {
                    val b = bIt.next()
                    b.x += b.vx * dt
                    b.y += b.vy * dt
                    if (b.x < 0f || b.x > 1f || b.y < 0f || b.y > 1f) {
                        bIt.remove()
                        continue
                    }
                    if (b.isPlayer1 == isHost) {
                        // My bullet hitting opponent
                        if (hypot(b.x - oppX, b.y - oppY) < 0.065f) {
                            bIt.remove()
                            oppHp = (oppHp - 25).coerceAtLeast(0)
                            if (oppHp <= 0) {
                                myKills++
                                oppHp = 100
                                onHudChange(ArcadeHudState(myKills * 100, 1, 4, 4, "Eliminated $opponentName!"))
                            }
                        }
                    } else {
                        // Opponent bullet hitting me
                        if (hypot(b.x - myX, b.y - myY) < 0.065f) {
                            bIt.remove()
                            myHp = (myHp - 20).coerceAtLeast(0)
                            if (myHp <= 0) {
                                isGameOver = true
                            }
                            onHudChange(ArcadeHudState(myKills * 100, 1, 4, 4, "HP $myHp · Attacked!"))
                        }
                    }
                }

                // Loot pickups
                val lIt = lootItems.iterator()
                while (lIt.hasNext()) {
                    val loot = lIt.next()
                    if (hypot(loot.x - myX, loot.y - myY) < 0.07f) {
                        lIt.remove()
                        if (loot.type == "medkit") myMedkits++
                        else myHp = (myHp + 25).coerceAtMost(100)
                        onHudChange(ArcadeHudState(myKills * 100, 1, 4, 4, "Picked up ${loot.type}!"))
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
                    ) { change, drag ->
                        change.consume()
                        if (change.position.x < size.width * 0.5f) {
                            moveStickX = (moveStickX + drag.x / 50f).coerceIn(-1f, 1f)
                            moveStickY = (moveStickY + drag.y / 50f).coerceIn(-1f, 1f)
                        } else {
                            val dx = (change.position.x / size.width.coerceAtLeast(1)) - myX
                            val dy = (change.position.y / size.height.coerceAtLeast(1)) - myY
                            aimAngle = atan2(dy, dx)
                        }
                    }
                }
                .pointerInput(isPlaying, isGameOver) {
                    detectTapGestures { fireWeapon() }
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            val w = size.width
            val h = size.height

            // Grass turf background
            drawRect(Brush.verticalGradient(listOf(Color(0xFF132A13), Color(0xFF1B3A1B), Color(0xFF0F220F))))

            // Trees / Shelter Obstacles
            drawRoundRect(Color(0xFF2E1C0C), Offset(w * 0.40f, h * 0.35f), Size(w * 0.20f, h * 0.12f), CornerRadius(12.dp.toPx()))
            drawRoundRect(Color(0xFF1A331A), Offset(w * 0.20f, h * 0.60f), Size(w * 0.15f, h * 0.15f), CornerRadius(8.dp.toPx()))

            // Loot supply drops
            for (loot in lootItems) {
                drawCircle(AmberThink.copy(alpha = 0.35f), 18.dp.toPx(), Offset(loot.x * w, loot.y * h))
                drawCircle(AmberThink, 8.dp.toPx(), Offset(loot.x * w, loot.y * h))
            }

            // Bullets
            for (b in bullets) {
                drawCircle(if (b.isPlayer1 == isHost) CyanSpark else RoseError, 4.5.dp.toPx(), Offset(b.x * w, b.y * h))
            }

            // Opponent Player (P2 or Bot)
            val oOff = Offset(oppX * w, oppY * h)
            drawCircle(RoseError.copy(alpha = 0.3f), 24.dp.toPx(), oOff)
            drawCircle(RoseError, 13.dp.toPx(), oOff)
            drawRect(Color.White.copy(alpha = 0.3f), Offset(oOff.x - 18.dp.toPx(), oOff.y - 24.dp.toPx()), Size(36.dp.toPx(), 4.dp.toPx()))
            drawRect(RoseError, Offset(oOff.x - 18.dp.toPx(), oOff.y - 24.dp.toPx()), Size(36.dp.toPx() * (oppHp / 100f), 4.dp.toPx()))

            // My Player (P1)
            val pOff = Offset(myX * w, myY * h)
            drawCircle(EmeraldSync.copy(alpha = 0.3f), 24.dp.toPx(), pOff)
            drawCircle(EmeraldSync, 13.dp.toPx(), pOff)
            drawLine(Color.White, pOff, Offset(pOff.x + cos(aimAngle) * 28.dp.toPx(), pOff.y + sin(aimAngle) * 28.dp.toPx()), 4.dp.toPx())
            drawRect(Color.White.copy(alpha = 0.3f), Offset(pOff.x - 18.dp.toPx(), pOff.y - 24.dp.toPx()), Size(36.dp.toPx(), 4.dp.toPx()))
            drawRect(EmeraldSync, Offset(pOff.x - 18.dp.toPx(), pOff.y - 24.dp.toPx()), Size(36.dp.toPx() * (myHp / 100f), 4.dp.toPx()))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) {
            OutlinedButton(
                onClick = { useMedkit() },
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(50.dp),
            ) {
                Text("MEDKIT ($myMedkits)", color = EmeraldSync)
            }
            Button(
                onClick = { fireWeapon() },
                colors = ButtonDefaults.buttonColors(containerColor = AmberThink, contentColor = Color.Black),
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(50.dp),
            ) {
                Text("FIRE", fontWeight = FontWeight.Bold)
            }
        }
    }
}
