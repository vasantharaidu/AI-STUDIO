package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.arcade.ArcadeCategory
import com.example.ui.components.arcade.ArcadeGame
import com.example.ui.components.arcade.ArcadeHudState
import com.example.ui.components.arcade.PubgMultiplayerGame
import com.example.ui.components.arcade.BunkerDefenseGame
import com.example.ui.components.arcade.CyberCorridorFpsGame
import com.example.ui.components.arcade.CyberRunner3DGame
import com.example.ui.components.arcade.FpvDroneTrenchGame
import com.example.ui.components.arcade.GravitySlingshotGame
import com.example.ui.components.arcade.GunshipStrikeGame
import com.example.ui.components.arcade.HorizonDogfightGame
import com.example.ui.components.arcade.NeonBossRushGame
import com.example.ui.components.arcade.SniperRooftopGame
import com.example.ui.components.arcade.StarfighterCockpitGame
import com.example.ui.components.arcade.TankRicochetGame
import com.example.ui.components.arcade.TwinStickArenaGame
import com.example.ui.icons.outlined.RocketLaunch
import com.example.ui.icons.outlined.Stop
import com.example.ui.icons.outlined.Widgets
import com.example.ui.theme.AmberThink
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.EmeraldSync
import com.example.ui.theme.IndigoPrism
import com.example.ui.theme.RoseError

data class BuildGameStatus(
    val isRunning: Boolean,
    val title: String,
    val detail: String,
    val progress: Float? = null,
    val isError: Boolean = false,
)

private const val GAME_PREFS = "studio_mini_game"
private const val KEY_LAST_GAME = "last_selected_arcade_game"

/**
 * Full-screen immersive 12-game Tactical Arcade with pinned Live App Build Notification,
 * auto-play/pause sync on build status changes, and per-game saved high scores.
 */
@Composable
fun BuildWaitMiniGameSheet(
    buildStatus: BuildGameStatus,
    onDismiss: () -> Unit,
    initialGame: ArcadeGame? = null,
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(GAME_PREFS, Context.MODE_PRIVATE)
    }

    var selectedGame by remember {
        val savedId = prefs.getString(KEY_LAST_GAME, ArcadeGame.CYBER_FPS.id)
        val start = initialGame ?: ArcadeGame.entries.firstOrNull { it.id == savedId } ?: ArcadeGame.CYBER_FPS
        mutableStateOf(start)
    }
    var showCatalog by remember { mutableStateOf(false) }
    var catalogFilter by remember { mutableStateOf<ArcadeCategory?>(null) }
    var resetSignal by remember { mutableIntStateOf(0) }
    var hud by remember { mutableStateOf(ArcadeHudState()) }

    val bestScores = remember {
        mutableStateMapOf<String, Int>().apply {
            ArcadeGame.entries.forEach { game ->
                put(game.id, prefs.getInt("best_${game.id}", 0))
            }
        }
    }

    var userPaused by remember { mutableStateOf(false) }
    var wasRunning by remember { mutableStateOf(buildStatus.isRunning) }
    var autoPauseReason by remember { mutableStateOf<String?>(null) }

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

    fun selectGame(game: ArcadeGame) {
        selectedGame = game
        prefs.edit().putString(KEY_LAST_GAME, game.id).apply()
        hud = ArcadeHudState()
        resetSignal++
        userPaused = false
        autoPauseReason = null
        showCatalog = false
    }

    fun handleHudUpdate(newHud: ArcadeHudState) {
        hud = newHud
        val currentBest = bestScores[selectedGame.id] ?: 0
        if (newHud.score > currentBest) {
            bestScores[selectedGame.id] = newHud.score
            prefs.edit().putInt("best_${selectedGame.id}", newHud.score).apply()
        }
    }

    val isPlaying = !hud.isGameOver && !userPaused && !showCatalog
    val statusTint = when {
        buildStatus.isError -> RoseError
        buildStatus.isRunning -> CyanSpark
        else -> EmeraldSync
    }

    val pulseTransition = rememberInfiniteTransition(label = "build_notif_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulse_alpha",
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF060A14))
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // 1. Live App Build Notification Banner + Top Controls (always visible!)
            Surface(
                color = Color(0xFF0B1120),
                border = BorderStroke(1.dp, statusTint.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("game_build_notification_banner"),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .alpha(if (buildStatus.isRunning) pulseAlpha else 1f)
                                .background(statusTint),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = buildStatus.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = statusTint.copy(alpha = 0.18f),
                                ) {
                                    Text(
                                        text = if (buildStatus.isRunning) "RUNNING" else if (buildStatus.isError) "STOPPED" else "DONE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = statusTint,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = buildStatus.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { showCatalog = !showCatalog },
                            modifier = Modifier.testTag("arcade_catalog_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Widgets,
                                contentDescription = "All 12 games",
                                tint = if (showCatalog) CyanSpark else Color.White,
                            )
                        }
                        IconButton(
                            onClick = {
                                userPaused = !userPaused
                                autoPauseReason = null
                            },
                            enabled = !hud.isGameOver && !showCatalog,
                            modifier = Modifier.testTag("game_play_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                contentDescription = if (isPlaying) "Pause game" else "Resume game",
                                tint = CyanSpark,
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("game_close_button"),
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close arcade", tint = Color.White)
                        }
                    }

                    if (buildStatus.isRunning) {
                        val prog = buildStatus.progress
                        if (prog != null && prog > 0f) {
                            LinearProgressIndicator(
                                progress = { prog.coerceIn(0f, 1f) },
                                color = statusTint,
                                trackColor = statusTint.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 8.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        } else {
                            LinearProgressIndicator(
                                color = statusTint,
                                trackColor = statusTint.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 8.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        }
                    }
                }
            }

            // 2. Quick 12-Game Horizontal Switcher Strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(ArcadeGame.entries, key = { it.id }) { game ->
                    val selected = game == selectedGame && !showCatalog
                    FilterChip(
                        selected = selected,
                        onClick = { selectGame(game) },
                        label = {
                            Text(
                                text = game.title,
                                maxLines = 1,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFF101829),
                            labelColor = Color(0xFFCBD5E1),
                            selectedContainerColor = game.accent.copy(alpha = 0.24f),
                            selectedLabelColor = Color.White,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Color(0xFF1E293B),
                            selectedBorderColor = game.accent,
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }

            // 3. Compact Telemetry HUD
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SCORE ${hud.score}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                        color = CyanSpark,
                    )
                    Text(
                        text = "BEST ${bestScores[selectedGame.id] ?: 0}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = AmberThink,
                    )
                    Text(
                        text = "W${hud.wave}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = IndigoPrism,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (hud.secondaryLabel.isNotBlank()) {
                        Text(
                            text = hud.secondaryLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = Color(0xFF94A3B8),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(hud.maxShields.coerceIn(1, 6)) { i ->
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (i < hud.shields) EmeraldSync else Color(0xFF334155)),
                            )
                        }
                    }
                }
            }

            // 4. Full-Size Game Display Area + Catalog Overlay
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF040710))
                    .testTag("build_game_canvas"),
            ) {
                when (selectedGame) {
                    ArcadeGame.CYBER_FPS -> CyberCorridorFpsGame(isPlaying, resetSignal, ::handleHudUpdate)
                    ArcadeGame.FPV_DRONE_TRENCH -> FpvDroneTrenchGame(isPlaying, resetSignal, ::handleHudUpdate)
                    ArcadeGame.SNIPER_RECON -> SniperRooftopGame(isPlaying, resetSignal, ::handleHudUpdate)
                    ArcadeGame.STARFIGHTER_3D -> StarfighterCockpitGame(isPlaying, resetSignal, ::handleHudUpdate)
                    ArcadeGame.NEON_BOSS_RUSH -> NeonBossRushGame(isPlaying, resetSignal, ::handleHudUpdate)
                    ArcadeGame.TWIN_STICK_ARENA -> TwinStickArenaGame(isPlaying, resetSignal, ::handleHudUpdate)
                    ArcadeGame.BUNKER_DEFENSE -> BunkerDefenseGame(isPlaying, resetSignal, ::handleHudUpdate)
                    ArcadeGame.GUNSHIP_STRIKE -> GunshipStrikeGame(isPlaying, resetSignal, ::handleHudUpdate)
                    ArcadeGame.TANK_RICOCHET -> TankRicochetGame(isPlaying, resetSignal, ::handleHudUpdate)
                    ArcadeGame.JET_DOGFIGHT -> HorizonDogfightGame(isPlaying, resetSignal, ::handleHudUpdate)
                    ArcadeGame.CYBER_RUNNER -> CyberRunner3DGame(isPlaying, resetSignal, ::handleHudUpdate)
                    ArcadeGame.ORBITAL_SLINGSHOT -> GravitySlingshotGame(isPlaying, resetSignal, ::handleHudUpdate)
                    ArcadeGame.PUBG_1V1_MULTIPLAYER -> PubgMultiplayerGame(isPlaying, resetSignal, ::handleHudUpdate)
                }

                // Pause / Auto-Paused / Game Over Overlay
                if ((userPaused || hud.isGameOver) && !showCatalog) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xCC050914)),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Text(
                                text = when {
                                    hud.isGameOver -> "Mission Failed"
                                    autoPauseReason != null -> autoPauseReason.orEmpty()
                                    else -> "Game Paused"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = "${selectedGame.title} · Score ${hud.score} · Best ${bestScores[selectedGame.id] ?: 0}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                color = CyanSpark,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (!hud.isGameOver) {
                                    Button(
                                        onClick = {
                                            userPaused = false
                                            autoPauseReason = null
                                        },
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Resume")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        hud = ArcadeHudState()
                                        resetSignal++
                                        userPaused = false
                                        autoPauseReason = null
                                    },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (hud.isGameOver) "Play Again" else "Restart")
                                }
                            }
                            OutlinedButton(
                                onClick = { showCatalog = true },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Outlined.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Switch Game (12)")
                            }
                        }
                    }
                }

                // Expandable "All 12 Games" Selector Catalog Overlay
                androidx.compose.animation.AnimatedVisibility(visible = showCatalog) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xF5070B16))
                            .padding(14.dp)
                            .testTag("arcade_catalog_overlay"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.RocketLaunch, contentDescription = null, tint = CyanSpark, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "All 12 Tactical & FPV Games",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = { showCatalog = false },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Back to Game", color = CyanSpark)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val categories = listOf<ArcadeCategory?>(null) + ArcadeCategory.entries
                            categories.forEach { cat ->
                                val isSel = catalogFilter == cat
                                FilterChip(
                                    selected = isSel,
                                    onClick = { catalogFilter = cat },
                                    label = { Text(cat?.label ?: "All (12)") },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                        }

                        val visibleGames = ArcadeGame.entries.filter { catalogFilter == null || it.category == catalogFilter }
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 155.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            items(visibleGames, key = { it.id }) { game ->
                                val isCurrent = game == selectedGame
                                val best = bestScores[game.id] ?: 0
                                Surface(
                                    onClick = { selectGame(game) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCurrent) game.accent.copy(alpha = 0.18f) else Color(0xFF101829),
                                    border = BorderStroke(1.dp, if (isCurrent) game.accent else Color(0xFF1E293B)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(12.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = game.accent.copy(alpha = 0.2f),
                                            ) {
                                                Text(
                                                    text = game.category.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = game.accent,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                            Text(
                                                text = "Best $best",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                                color = AmberThink,
                                            )
                                        }
                                        Text(
                                            text = game.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = game.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF94A3B8),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Compact Control Hint Footer
            Text(
                text = "${selectedGame.title} · ${selectedGame.controlHint}",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}
