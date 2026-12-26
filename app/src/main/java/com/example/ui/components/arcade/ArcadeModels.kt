package com.example.ui.components.arcade

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberThink
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.EmeraldSync
import com.example.ui.theme.IndigoPrism
import com.example.ui.theme.RoseError

enum class ArcadeCategory(val label: String) {
    FPV("FPV 3D"),
    SHOOTER("Shooters"),
    ACTION("Action"),
}

enum class ArcadeGame(
    val id: String,
    val title: String,
    val category: ArcadeCategory,
    val subtitle: String,
    val controlHint: String,
    val accent: Color,
) {
    CYBER_FPS(
        id = "cyber_fps",
        title = "Cyber Corridor FPS",
        category = ArcadeCategory.FPV,
        subtitle = "3D raycasted neon maze with enemy drones & radar",
        controlHint = "Left pad: Move/Turn · Right button: Fire",
        accent = CyanSpark,
    ),
    FPV_DRONE_TRENCH(
        id = "fpv_trench",
        title = "FPV Drone Trench",
        category = ArcadeCategory.FPV,
        subtitle = "High-speed cockpit tunnel — dodge gates & blast cores",
        controlHint = "Drag to steer drone · Tap/Right side to fire",
        accent = IndigoPrism,
    ),
    SNIPER_RECON(
        id = "sniper_recon",
        title = "Sniper Rooftop",
        category = ArcadeCategory.FPV,
        subtitle = "Scoped zoom recon with wind drift & headshot combos",
        controlHint = "Drag to aim scope · Tap FIRE · Toggle 3x Zoom",
        accent = EmeraldSync,
    ),
    STARFIGHTER_3D(
        id = "starfighter_3d",
        title = "Starfighter Cockpit",
        category = ArcadeCategory.FPV,
        subtitle = "3D starfield HUD with lock-on reticles & fighters",
        controlHint = "Drag crosshair · Auto/Tap fire plasma cannons",
        accent = CyanSpark,
    ),
    NEON_BOSS_RUSH(
        id = "neon_boss_rush",
        title = "Neon Boss Rush",
        category = ArcadeCategory.SHOOTER,
        subtitle = "Spread-cannon galaxy shooter with dreadnought bosses",
        controlHint = "Drag ship anywhere · Auto-fire & collect upgrades",
        accent = RoseError,
    ),
    TWIN_STICK_ARENA(
        id = "twin_stick_arena",
        title = "Twin-Stick Arena",
        category = ArcadeCategory.SHOOTER,
        subtitle = "360° survival arena with dual sticks & EMP shockwave",
        controlHint = "Left side: Move · Right side: Aim & Shoot",
        accent = AmberThink,
    ),
    BUNKER_DEFENSE(
        id = "bunker_defense",
        title = "Bunker Defense",
        category = ArcadeCategory.SHOOTER,
        subtitle = "Aim fortified turret against swarming mech waves",
        controlHint = "Drag/Tap arena to aim & fire · Tap EMP when full",
        accent = EmeraldSync,
    ),
    GUNSHIP_STRIKE(
        id = "gunship_strike",
        title = "Gunship Strike",
        category = ArcadeCategory.SHOOTER,
        subtitle = "Side-scrolling chopper combat with rockets & flak",
        controlHint = "Drag vertically to fly · Tap Rocket for salvo",
        accent = AmberThink,
    ),
    TANK_RICOCHET(
        id = "tank_ricochet",
        title = "Tank Ricochet",
        category = ArcadeCategory.SHOOTER,
        subtitle = "Bounce neon shells off walls to hit patrolling tanks",
        controlHint = "Left pad: Drive · Tap anywhere in arena to shoot",
        accent = IndigoPrism,
    ),
    JET_DOGFIGHT(
        id = "jet_dogfight",
        title = "Horizon Dogfight",
        category = ArcadeCategory.ACTION,
        subtitle = "360° vector jet combat with boost & homing bolts",
        controlHint = "Drag left/right to steer · Tap Boost/Fire",
        accent = CyanSpark,
    ),
    CYBER_RUNNER(
        id = "cyber_runner",
        title = "Cyber Runner 3D",
        category = ArcadeCategory.ACTION,
        subtitle = "3-lane 3D sprint — dodge hazards & blast barriers",
        controlHint = "Tap/Swipe lane · Jump & Fire buttons at bottom",
        accent = EmeraldSync,
    ),
    ORBITAL_SLINGSHOT(
        id = "orbital_slingshot",
        title = "Gravity Slingshot",
        category = ArcadeCategory.ACTION,
        subtitle = "Curve plasma shots around planet gravity wells",
        controlHint = "Drag anywhere to aim arc & release to fire",
        accent = RoseError,
    ),
    PUBG_1V1_MULTIPLAYER(
        id = "pubg_1v1_multiplayer",
        title = "PUBG 2P 1v1 Battle Arena",
        category = ArcadeCategory.SHOOTER,
        subtitle = "Real-time 2-player multiplayer battle arena with loot drops & gunfights",
        controlHint = "Left drag: Move · Right drag: Aim & Fire · Tap Medkit",
        accent = AmberThink,
    ),
}

data class ArcadeHudState(
    val score: Int = 0,
    val wave: Int = 1,
    val shields: Int = 3,
    val maxShields: Int = 3,
    val secondaryLabel: String = "",
    val isGameOver: Boolean = false,
)
