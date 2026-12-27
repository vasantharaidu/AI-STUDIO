package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import com.example.core.DailyHdArtworkEngine
import com.example.core.InstallTheme
import com.example.core.VideoAtmosphereMood
import java.io.File
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Curated visual palette for each flagship install theme and procedural daily variant.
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

enum class SceneEffectStyle {
    STAR_STREAKS,
    ENERGY_DOTS,
    WIND_RIBBONS,
    SPEED_LINES,
    WELD_FLASH,
    RADAR_SWEEP,
    ARC_WAVES,
    FESTIVAL_LANTERNS,
    CONFETTI_BURST,
}

enum class SceneTypographyStyle {
    ORBITAL_MONO,
    CINEMATIC_SERIF,
    TACTICAL_CONDENSED,
    FESTIVAL_BOLD,
}

/**
 * Complete deterministic specification returned by [resolveDailyTheme] for any day of year (1..366).
 */
data class InstallThemeSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val dayOfYear: Int,
    val archetype: InstallTheme,
    val palette: CinematicThemePalette,
    val effectStyle: SceneEffectStyle,
    val typographyStyle: SceneTypographyStyle,
    val isFestival: Boolean = false,
    val isHistoric: Boolean = false,
    val badgeLabel: String = "DAILY",
    val artworkRes: Int? = artworkResForTheme(archetype),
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
        topColor = Color(0xFF0B160D),
        midColor = Color(0xFF142416),
        bottomColor = Color(0xFF1E1B12),
        primary = Color(0xFF4ADE80),
        secondary = Color(0xFFF59E0B),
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
        cardAlpha = 0.78f,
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

fun artworkResForTheme(theme: InstallTheme): Int = when (theme) {
    InstallTheme.ROCKET_MISSION -> R.drawable.img_theme_rocket
    InstallTheme.BATTLEFIELD -> R.drawable.img_theme_battlefield
    InstallTheme.SPACE_PETROL -> R.drawable.img_theme_space_fuel
    InstallTheme.KITE_FLYING -> R.drawable.img_theme_kite_kids
    InstallTheme.MOTO_RACING -> R.drawable.img_theme_moto_race
    InstallTheme.CAR_MANUFACTURING -> R.drawable.img_theme_car_factory
    InstallTheme.JARVIS_CORE -> R.drawable.img_theme_jarvis_core
}

private data class PaletteAccentShift(
    val suffix: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val topTint: Color,
    val midTint: Color,
    val bottomTint: Color,
)

private val PROCEDURAL_SHIFTS = listOf(
    PaletteAccentShift("nova", Color(0xFFFF7A18), Color(0xFF38BDF8), Color(0xFFFFE58F), Color(0xFF050A18), Color(0xFF0E1D3A), Color(0xFF1E1930)),
    PaletteAccentShift("aurora", Color(0xFF34D399), Color(0xFF22D3EE), Color(0xFFA7F3D0), Color(0xFF041413), Color(0xFF0A2A27), Color(0xFF061C26)),
    PaletteAccentShift("crimson", Color(0xFFFB7185), Color(0xFFFBBF24), Color(0xFFFFE4E6), Color(0xFF180710), Color(0xFF2D1020), Color(0xFF1D0D1A)),
    PaletteAccentShift("cobalt", Color(0xFF60A5FA), Color(0xFFA78BFA), Color(0xFFE0F2FE), Color(0xFF060E21), Color(0xFF132248), Color(0xFF191538)),
    PaletteAccentShift("solar", Color(0xFFFACC15), Color(0xFFFB923C), Color(0xFFFEF08A), Color(0xFF171005), Color(0xFF2C1E0B), Color(0xFF1E130D)),
    PaletteAccentShift("neon", Color(0xFFE879F9), Color(0xFF22D3EE), Color(0xFFF0ABFC), Color(0xFF0F061C), Color(0xFF211038), Color(0xFF0E162B)),
    PaletteAccentShift("emerald", Color(0xFF10B981), Color(0xFF84CC16), Color(0xFFD9F99D), Color(0xFF05140D), Color(0xFF0D2818), Color(0xFF162411)),
    PaletteAccentShift("arctic", Color(0xFF38BDF8), Color(0xFF94A3B8), Color(0xFFF1F5F9), Color(0xFF061322), Color(0xFF122740), Color(0xFF162033)),
)

private fun fixedCalendarSpec(day: Int): InstallThemeSpec? = when (day) {
    14, 15 -> InstallThemeSpec(
        id = "festival_pongal_$day",
        title = "Pongal & Sankranti Skies",
        subtitle = "Festive golden wind ribbons and soaring harvest kites",
        dayOfYear = day,
        archetype = InstallTheme.KITE_FLYING,
        palette = paletteForTheme(InstallTheme.KITE_FLYING).copy(shortLabel = "Sankranti"),
        effectStyle = SceneEffectStyle.WIND_RIBBONS,
        typographyStyle = SceneTypographyStyle.FESTIVAL_BOLD,
        isFestival = true,
        badgeLabel = "FESTIVAL",
    )
    26 -> InstallThemeSpec(
        id = "historic_republic_day",
        title = "Republic Day Ascent",
        subtitle = "Tricolor launch plumes rising into dawn orbit",
        dayOfYear = day,
        archetype = InstallTheme.ROCKET_MISSION,
        palette = paletteForTheme(InstallTheme.ROCKET_MISSION).copy(
            shortLabel = "Republic Day",
            primary = Color(0xFFFF9933),
            secondary = Color(0xFFFFFFFF),
            tertiary = Color(0xFF138808),
        ),
        effectStyle = SceneEffectStyle.CONFETTI_BURST,
        typographyStyle = SceneTypographyStyle.CINEMATIC_SERIF,
        isHistoric = true,
        badgeLabel = "HISTORIC",
    )
    73 -> InstallThemeSpec(
        id = "festival_holi",
        title = "Holi Color Drift",
        subtitle = "Vibrant festival gusts carrying glowing kites skyward",
        dayOfYear = day,
        archetype = InstallTheme.KITE_FLYING,
        palette = paletteForTheme(InstallTheme.KITE_FLYING).copy(
            shortLabel = "Holi",
            primary = Color(0xFFEC4899),
            secondary = Color(0xFFA855F7),
            tertiary = Color(0xFF22D3EE),
        ),
        effectStyle = SceneEffectStyle.CONFETTI_BURST,
        typographyStyle = SceneTypographyStyle.FESTIVAL_BOLD,
        isFestival = true,
        badgeLabel = "FESTIVAL",
    )
    89 -> InstallThemeSpec(
        id = "festival_ugadi",
        title = "Ugadi Fresh Horizon",
        subtitle = "Golden springtime sky currents for a brand-new cycle",
        dayOfYear = day,
        archetype = InstallTheme.KITE_FLYING,
        palette = paletteForTheme(InstallTheme.KITE_FLYING).copy(
            shortLabel = "Ugadi",
            primary = Color(0xFFF59E0B),
            secondary = Color(0xFF22C55E),
            tertiary = Color(0xFFFB7185),
        ),
        effectStyle = SceneEffectStyle.FESTIVAL_LANTERNS,
        typographyStyle = SceneTypographyStyle.FESTIVAL_BOLD,
        isFestival = true,
        badgeLabel = "FESTIVAL",
    )
    102 -> InstallThemeSpec(
        id = "historic_gagarin",
        title = "Vostok Orbit Tribute",
        subtitle = "Celebrating Yuri Gagarin's first human spaceflight",
        dayOfYear = day,
        archetype = InstallTheme.SPACE_PETROL,
        palette = paletteForTheme(InstallTheme.SPACE_PETROL).copy(shortLabel = "Cosmonautics"),
        effectStyle = SceneEffectStyle.ENERGY_DOTS,
        typographyStyle = SceneTypographyStyle.ORBITAL_MONO,
        isHistoric = true,
        badgeLabel = "HISTORIC",
    )
    104 -> InstallThemeSpec(
        id = "festival_tamil_new_year",
        title = "Puthandu Dawn",
        subtitle = "Radiant Tamil New Year festival kites and breeze",
        dayOfYear = day,
        archetype = InstallTheme.KITE_FLYING,
        palette = paletteForTheme(InstallTheme.KITE_FLYING).copy(
            shortLabel = "Tamil NY",
            primary = Color(0xFFFACC15),
            secondary = Color(0xFFFB7185),
            tertiary = Color(0xFF34D399),
        ),
        effectStyle = SceneEffectStyle.FESTIVAL_LANTERNS,
        typographyStyle = SceneTypographyStyle.FESTIVAL_BOLD,
        isFestival = true,
        badgeLabel = "FESTIVAL",
    )
    112 -> InstallThemeSpec(
        id = "historic_earth_day",
        title = "Blue Marble Orbit",
        subtitle = "Clean orbital telemetry circling a thriving planet",
        dayOfYear = day,
        archetype = InstallTheme.JARVIS_CORE,
        palette = paletteForTheme(InstallTheme.JARVIS_CORE).copy(
            shortLabel = "Earth Day",
            primary = Color(0xFF34D399),
            secondary = Color(0xFF38BDF8),
            tertiary = Color(0xFF86EFAC),
        ),
        effectStyle = SceneEffectStyle.ARC_WAVES,
        typographyStyle = SceneTypographyStyle.CINEMATIC_SERIF,
        isHistoric = true,
        badgeLabel = "HISTORIC",
    )
    201 -> InstallThemeSpec(
        id = "historic_apollo_11",
        title = "Tranquility Descent",
        subtitle = "Apollo 11 lunar mission powered descent telemetry",
        dayOfYear = day,
        archetype = InstallTheme.ROCKET_MISSION,
        palette = paletteForTheme(InstallTheme.ROCKET_MISSION).copy(
            shortLabel = "Apollo 11",
            primary = Color(0xFFE2E8F0),
            secondary = Color(0xFFF59E0B),
            tertiary = Color(0xFF38BDF8),
        ),
        effectStyle = SceneEffectStyle.STAR_STREAKS,
        typographyStyle = SceneTypographyStyle.ORBITAL_MONO,
        isHistoric = true,
        badgeLabel = "HISTORIC",
    )
    227 -> InstallThemeSpec(
        id = "historic_independence_day",
        title = "Independence Sky Salute",
        subtitle = "Ascending tricolor rocket trail over twilight skies",
        dayOfYear = day,
        archetype = InstallTheme.ROCKET_MISSION,
        palette = paletteForTheme(InstallTheme.ROCKET_MISSION).copy(
            shortLabel = "Aug 15",
            primary = Color(0xFFFF9933),
            secondary = Color(0xFFFFFFFF),
            tertiary = Color(0xFF138808),
        ),
        effectStyle = SceneEffectStyle.CONFETTI_BURST,
        typographyStyle = SceneTypographyStyle.FESTIVAL_BOLD,
        isFestival = true,
        isHistoric = true,
        badgeLabel = "NATIONAL",
    )
    235 -> InstallThemeSpec(
        id = "historic_chandrayaan_3",
        title = "Chandrayaan-3 South Pole",
        subtitle = "Lunar orbital refueling and precision landing honor",
        dayOfYear = day,
        archetype = InstallTheme.SPACE_PETROL,
        palette = paletteForTheme(InstallTheme.SPACE_PETROL).copy(
            shortLabel = "Chandrayaan-3",
            primary = Color(0xFFFF9933),
            secondary = Color(0xFF38BDF8),
            tertiary = Color(0xFFE2E8F0),
        ),
        effectStyle = SceneEffectStyle.ENERGY_DOTS,
        typographyStyle = SceneTypographyStyle.ORBITAL_MONO,
        isHistoric = true,
        badgeLabel = "HISTORIC",
    )
    248 -> InstallThemeSpec(
        id = "festival_onam",
        title = "Onam Breeze",
        subtitle = "Sunlit festive clouds and golden soaring kites",
        dayOfYear = day,
        archetype = InstallTheme.KITE_FLYING,
        palette = paletteForTheme(InstallTheme.KITE_FLYING).copy(
            shortLabel = "Onam",
            primary = Color(0xFFFACC15),
            secondary = Color(0xFFF97316),
            tertiary = Color(0xFF22C55E),
        ),
        effectStyle = SceneEffectStyle.WIND_RIBBONS,
        typographyStyle = SceneTypographyStyle.FESTIVAL_BOLD,
        isFestival = true,
        badgeLabel = "FESTIVAL",
    )
    275 -> InstallThemeSpec(
        id = "festival_dussehra",
        title = "Dussehra Sparks",
        subtitle = "Golden celebratory sparks across the midnight sky",
        dayOfYear = day,
        archetype = InstallTheme.CAR_MANUFACTURING,
        palette = paletteForTheme(InstallTheme.CAR_MANUFACTURING).copy(
            shortLabel = "Dussehra",
            primary = Color(0xFFF59E0B),
            secondary = Color(0xFFEF4444),
            tertiary = Color(0xFFFDE047),
        ),
        effectStyle = SceneEffectStyle.WELD_FLASH,
        typographyStyle = SceneTypographyStyle.FESTIVAL_BOLD,
        isFestival = true,
        badgeLabel = "FESTIVAL",
    )
    293 -> InstallThemeSpec(
        id = "festival_diwali",
        title = "Diwali Festival of Lights",
        subtitle = "Luminous embers and golden lantern glow all screen",
        dayOfYear = day,
        archetype = InstallTheme.JARVIS_CORE,
        palette = paletteForTheme(InstallTheme.JARVIS_CORE).copy(
            shortLabel = "Diwali",
            topColor = Color(0xFF140805),
            midColor = Color(0xFF2A120A),
            bottomColor = Color(0xFF190A07),
            primary = Color(0xFFFFB703),
            secondary = Color(0xFFFB8500),
            tertiary = Color(0xFFFFE5A3),
        ),
        effectStyle = SceneEffectStyle.FESTIVAL_LANTERNS,
        typographyStyle = SceneTypographyStyle.FESTIVAL_BOLD,
        isFestival = true,
        badgeLabel = "DIWALI",
    )
    351 -> InstallThemeSpec(
        id = "historic_first_flight",
        title = "Kitty Hawk Speedline",
        subtitle = "From first wing to neon high-velocity machines",
        dayOfYear = day,
        archetype = InstallTheme.MOTO_RACING,
        palette = paletteForTheme(InstallTheme.MOTO_RACING).copy(shortLabel = "First Flight"),
        effectStyle = SceneEffectStyle.SPEED_LINES,
        typographyStyle = SceneTypographyStyle.TACTICAL_CONDENSED,
        isHistoric = true,
        badgeLabel = "HISTORIC",
    )
    359 -> InstallThemeSpec(
        id = "festival_christmas",
        title = "Winter Starlight Drop",
        subtitle = "Midnight starlight parachute supply drop & crisp glow",
        dayOfYear = day,
        archetype = InstallTheme.BATTLEFIELD,
        palette = paletteForTheme(InstallTheme.BATTLEFIELD).copy(
            shortLabel = "Christmas",
            topColor = Color(0xFF07161B),
            midColor = Color(0xFF0F2B28),
            bottomColor = Color(0xFF1E1014),
            primary = Color(0xFF34D399),
            secondary = Color(0xFFEF4444),
            tertiary = Color(0xFFFDE68A),
        ),
        effectStyle = SceneEffectStyle.FESTIVAL_LANTERNS,
        typographyStyle = SceneTypographyStyle.CINEMATIC_SERIF,
        isFestival = true,
        badgeLabel = "FESTIVAL",
    )
    else -> null
}

/**
 * Deterministic 365-day non-repeating theme resolver.
 * Priority 1: Festival & Historic dates.
 * Priority 2: Seeded combination over Archetype x PaletteShift x Effect x Typography
 * guaranteeing distinct theme IDs for every day in 1..366.
 */
fun resolveDailyTheme(dayOfYear: Int): InstallThemeSpec {
    val safeDay = ((dayOfYear - 1) % 366 + 366) % 366 + 1
    fixedCalendarSpec(safeDay)?.let { return it }

    // Knuth-style multiplicative hash gives strong day-to-day dispersion without repeats
    val h = (safeDay * 2654435761L) xor ((safeDay * 7919L) shl 7)
    val posHash = abs(h)
    val archetypes = InstallTheme.entries
    val archetype = archetypes[(safeDay + (posHash % archetypes.size).toInt()) % archetypes.size]
    val shift = PROCEDURAL_SHIFTS[(safeDay / 7 + (posHash / 13L).toInt()) % PROCEDURAL_SHIFTS.size]
    val effects = SceneEffectStyle.entries
    val effect = effects[(safeDay * 3 + (posHash / 29L).toInt()).let { abs(it) } % effects.size]
    val typoStyles = SceneTypographyStyle.entries
    val typo = typoStyles[(safeDay + (posHash / 53L).toInt()).let { abs(it) } % typoStyles.size]
    val basePalette = paletteForTheme(archetype)

    val blendedPalette = basePalette.copy(
        shortLabel = "${basePalette.shortLabel} D$safeDay",
        topColor = if (basePalette.isLightSky) basePalette.topColor else shift.topTint,
        midColor = if (basePalette.isLightSky) basePalette.midColor else shift.midTint,
        bottomColor = if (basePalette.isLightSky) basePalette.bottomColor else shift.bottomTint,
        primary = shift.primary,
        secondary = shift.secondary,
        tertiary = shift.tertiary,
    )
    return InstallThemeSpec(
        id = "d${safeDay}_${archetype.name.lowercase()}_${shift.suffix}_${effect.name.lowercase()}",
        title = "${archetype.title} · Day $safeDay",
        subtitle = "${effect.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }} edition (${shift.suffix.uppercase()})",
        dayOfYear = safeDay,
        archetype = archetype,
        palette = blendedPalette,
        effectStyle = effect,
        typographyStyle = typo,
        badgeLabel = "DAY $safeDay/365",
        artworkRes = artworkResForTheme(archetype),
    )
}

fun resolveTodayInstallTheme(): InstallThemeSpec {
    val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    return resolveDailyTheme(day)
}

/**
 * Persists previously shown daily theme IDs in SharedPreferences so repeat tracking survives app restarts.
 */
class DailyThemeHistoryStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "cinematic_daily_themes_v1",
        Context.MODE_PRIVATE,
    )

    fun getSeenThemeIds(): Set<String> =
        prefs.getStringSet(KEY_SEEN_IDS, emptySet())?.toSet() ?: emptySet()

    fun getLastDayOfYear(): Int = prefs.getInt(KEY_LAST_DAY, -1)

    fun recordShownTheme(spec: InstallThemeSpec) {
        val updated = getSeenThemeIds().toMutableSet().apply {
            if (size >= 366) clear()
            add(spec.id)
        }
        prefs.edit()
            .putStringSet(KEY_SEEN_IDS, updated)
            .putInt(KEY_LAST_DAY, spec.dayOfYear)
            .putString(KEY_LAST_ID, spec.id)
            .apply()
    }

    fun nextUnseenDailySpec(baseDayOfYear: Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)): InstallThemeSpec {
        val seen = getSeenThemeIds()
        for (offset in 0 until 366) {
            val candidate = resolveDailyTheme(baseDayOfYear + offset)
            if (candidate.id !in seen) {
                recordShownTheme(candidate)
                return candidate
            }
        }
        val fresh = resolveDailyTheme(baseDayOfYear)
        prefs.edit().remove(KEY_SEEN_IDS).apply()
        recordShownTheme(fresh)
        return fresh
    }

    private companion object {
        const val KEY_SEEN_IDS = "seen_theme_ids"
        const val KEY_LAST_DAY = "last_day_of_year"
        const val KEY_LAST_ID = "last_theme_id"
    }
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

/**
 * Full-screen Video-Like HD Cinema Backdrop:
 * - Layer 1 (z-0): Rich multi-stop gradient base + full-bleed HD 9:16 artwork (AI-generated daily HD photo when cached,
 *   otherwise bundled artwork) driven by a smooth 24-second multi-keyframe gimbal camera (push-in, pan, crane, micro-roll)
 *   plus live progress-driven zoom when loading or updating.
 * - Layer 2 (z-10): Pure atmospheric cinema overlays via `BlendMode.Screen` (volumetric light sweep, parallax bokeh,
 *   rain/snow/embers/starlight/golden motes/aurora curtains, mist drift) — NO cartoon vector symbols over the photo.
 * - Layer 3 (top scrim): Clean edge vignette keeping the center HD photograph vivid and HUD numerals razor sharp.
 */
@Composable
fun CinematicFullScreenBackdrop(
    theme: InstallTheme,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    customImageFile: File? = null,
    videoMood: VideoAtmosphereMood? = null,
    accentOverride: Color? = null,
) {
    val context = LocalContext.current
    val palette = paletteForTheme(theme)
    val reducedMotion = rememberReducedMotion()
    val artworkRes = artworkResForTheme(theme)
    val previewPainter = if (LocalInspectionMode.current) painterResource(artworkRes) else null

    val todayPrompt = remember { DailyHdArtworkEngine.resolveDailyPrompt(DailyHdArtworkEngine.todayDayOfYear()) }
    val resolvedFile = remember(customImageFile, context) {
        customImageFile?.takeIf { it.exists() && it.length() > 8_000L }
            ?: DailyHdArtworkEngine.getCachedFileForToday(context)
    }
    val effectiveMood = videoMood ?: when {
        resolvedFile != null -> todayPrompt.atmosphere
        theme == InstallTheme.ROCKET_MISSION -> VideoAtmosphereMood.EMBERS
        theme == InstallTheme.SPACE_PETROL -> VideoAtmosphereMood.STARLIGHT
        theme == InstallTheme.KITE_FLYING -> VideoAtmosphereMood.GOLDEN_MOTES
        theme == InstallTheme.MOTO_RACING -> VideoAtmosphereMood.RAIN_STREAKS
        theme == InstallTheme.CAR_MANUFACTURING -> VideoAtmosphereMood.EMBERS
        theme == InstallTheme.BATTLEFIELD -> VideoAtmosphereMood.AURORA_RAYS
        else -> VideoAtmosphereMood.AURORA_RAYS
    }
    val fxColor = accentOverride ?: palette.primary
    val fxSecondary = palette.secondary

    LaunchedEffect(theme) {
        val nextTheme = InstallTheme.entries[(theme.ordinal + 1) % InstallTheme.entries.size]
        val req = ImageRequest.Builder(context)
            .data(artworkResForTheme(nextTheme))
            .build()
        context.imageLoader.enqueue(req)
    }

    val transition = rememberInfiniteTransition(label = "cine_video_${theme.name}")
    // Smooth 24-second cinema gimbal loop
    val camPhase by if (!reducedMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Restart),
            label = "cam_phase",
        )
    } else {
        remember { mutableFloatStateOf(0.2f) }
    }
    // Faster atmospheric particle loop
    val fxPhase by if (!reducedMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7_200, easing = LinearEasing), RepeatMode.Restart),
            label = "fx_phase",
        )
    } else {
        remember { mutableFloatStateOf(0.25f) }
    }
    // Slow breathing light sweep / volumetric ray drift
    val rayPhase by if (!reducedMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(11_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "ray_phase",
        )
    } else {
        remember { mutableFloatStateOf(0.4f) }
    }

    val p = (progress ?: 0f).coerceIn(0f, 1f)
    val imageModelData: Any = resolvedFile ?: artworkRes

    val particles = remember(effectiveMood, theme) {
        val rng = Random(effectiveMood.ordinal * 1301 + theme.ordinal * 97 + 29)
        List(46) {
            AtmosphericParticle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                size = 0.6f + rng.nextFloat() * 1.9f,
                speed = 0.45f + rng.nextFloat() * 1.25f,
                depth = rng.nextFloat(),
                phaseOffset = rng.nextFloat(),
            )
        }
    }

    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        // Layer 1a: Instant deep gradient foundation (zero flash while decoding HD image)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.topColor, palette.midColor, palette.bottomColor)
                ),
                size = size,
            )
        }

        // Layer 1b: Full-bleed crisp HD 9:16 artwork with 24s multi-keyframe cinema gimbal camera motion
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageModelData)
                .crossfade(700)
                .build(),
            contentDescription = "${palette.shortLabel} HD cinematic scene",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alpha = 0.94f,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (!reducedMotion) {
                        val theta = camPhase * 2.0 * PI
                        val theta2 = camPhase * 4.0 * PI
                        // Smooth cinema push-in / pull-back + live progress zoom
                        val breatheZoom = 0.065f * ((sin(theta) + 1.0) * 0.5).toFloat()
                        val progressZoom = p * 0.075f
                        val scale = 1.06f + breatheZoom + progressZoom
                        scaleX = scale
                        scaleY = scale
                        // Gentle drone pan + vertical crane drift
                        translationX = size.width * (sin(theta) * 0.028).toFloat()
                        translationY = size.height * ((cos(theta) * 0.020) - (p * 0.024)).toFloat()
                        // Subtle handheld/gimbal horizon roll
                        rotationZ = (sin(theta2 * 0.5) * 0.85).toFloat()
                    } else {
                        val scale = 1.02f + p * 0.03f
                        scaleX = scale
                        scaleY = scale
                    }
                },
        )

        // Layer 2: Pure atmospheric video overlays (volumetric rays, parallax bokeh, rain/snow/embers/aurora)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            if (!reducedMotion) {
                drawCinemaAtmosphere(
                    w = w,
                    h = h,
                    fxPhase = fxPhase,
                    rayPhase = rayPhase,
                    mood = effectiveMood,
                    particles = particles,
                    primary = fxColor,
                    secondary = fxSecondary,
                    tertiary = palette.tertiary,
                    progress = progress,
                )
            }

            // Layer 3: Subtle top/bottom edge vignette keeping the center HD visual crystal clear
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Black.copy(alpha = if (palette.isLightSky) 0.28f else 0.42f),
                        0.28f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = if (palette.isLightSky) 0.48f else 0.68f),
                    )
                ),
                size = size,
            )
        }
    }
}

private data class AtmosphericParticle(
    val x: Float,
    val y: Float,
    val size: Float,
    val speed: Float,
    val depth: Float,
    val phaseOffset: Float,
)

private fun DrawScope.drawCinemaAtmosphere(
    w: Float,
    h: Float,
    fxPhase: Float,
    rayPhase: Float,
    mood: VideoAtmosphereMood,
    particles: List<AtmosphericParticle>,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    progress: Float?,
) {
    if (w <= 1f || h <= 1f) return
    // Soft diagonal volumetric sun/lens ray sweep
    val rayCenterX = w * (0.15f + 0.72f * rayPhase)
    val rayCenterY = h * (0.22f + 0.14f * sin(rayPhase * PI).toFloat())
    val rayRadius = (maxOf(w, h) * 0.56f).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                primary.copy(alpha = 0.20f),
                secondary.copy(alpha = 0.08f),
                Color.Transparent,
            ),
            center = Offset(rayCenterX, rayCenterY),
            radius = rayRadius,
        ),
        radius = rayRadius,
        center = Offset(rayCenterX, rayCenterY),
        blendMode = BlendMode.Screen,
    )

    // Secondary lower atmospheric mist wave breathing gently across the horizon
    val mistY = h * (0.76f + 0.04f * sin(fxPhase * 2f * PI).toFloat())
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                secondary.copy(alpha = 0.11f),
                Color.Transparent,
            ),
            startY = mistY - h * 0.16f,
            endY = mistY + h * 0.16f,
        ),
        topLeft = Offset(0f, mistY - h * 0.16f),
        size = Size(w, h * 0.32f),
        blendMode = BlendMode.Screen,
    )

    // Mood-matched 2.5D parallax film particles
    particles.forEach { pt ->
        val t = (fxPhase * pt.speed + pt.phaseOffset) % 1f
        val twinkle = (0.35f + 0.65f * ((sin((t + pt.phaseOffset) * 2f * PI) + 1.0) * 0.5).toFloat())
        val baseColor = when {
            pt.depth > 0.72f -> Color.White
            pt.depth > 0.40f -> primary
            else -> secondary
        }
        when (mood) {
            VideoAtmosphereMood.RAIN_STREAKS -> {
                val px = ((pt.x + t * 0.14f) % 1f) * w
                val py = ((pt.y + t * 1.4f) % 1.15f - 0.08f) * h
                val len = (18f + pt.depth * 36f) * density
                drawLine(
                    color = baseColor.copy(alpha = (0.14f + 0.24f * pt.depth) * twinkle),
                    start = Offset(px, py),
                    end = Offset(px - len * 0.14f, py + len),
                    strokeWidth = (1.0f + pt.depth * 1.1f).dp.toPx(),
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Screen,
                )
            }
            VideoAtmosphereMood.EMBERS -> {
                val px = (pt.x + sin(t * 2f * PI + pt.phaseOffset * 6f).toFloat() * 0.035f) * w
                val py = (1.08f - t * 1.18f) * h
                val r = (1.8f + pt.size * 2.1f) * density
                val emberCol = if (pt.depth > 0.55f) tertiary else primary
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(emberCol.copy(alpha = 0.72f * twinkle), emberCol.copy(alpha = 0f)),
                        center = Offset(px, py),
                        radius = r * 2.1f,
                    ),
                    radius = r * 2.1f,
                    center = Offset(px, py),
                    blendMode = BlendMode.Screen,
                )
            }
            VideoAtmosphereMood.SNOWFALL -> {
                val px = (pt.x + sin(t * 2f * PI + pt.phaseOffset * 5f).toFloat() * 0.04f) * w
                val py = ((pt.y + t * 0.9f) % 1.1f - 0.05f) * h
                val r = (1.4f + pt.size * 2.0f) * density
                drawCircle(
                    color = Color.White.copy(alpha = (0.25f + 0.42f * pt.depth) * twinkle),
                    radius = r,
                    center = Offset(px, py),
                    blendMode = BlendMode.Screen,
                )
            }
            VideoAtmosphereMood.STARLIGHT -> {
                val px = pt.x * w
                val py = ((pt.y + t * 0.08f) % 1f) * h
                val r = (1.1f + pt.size * 1.6f) * density
                drawCircle(
                    color = baseColor.copy(alpha = (0.28f + 0.52f * pt.depth) * twinkle),
                    radius = r,
                    center = Offset(px, py),
                    blendMode = BlendMode.Screen,
                )
                if (pt.depth > 0.85f) {
                    val glowR = r * 4.5f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.28f * twinkle), Color.Transparent),
                            center = Offset(px, py),
                            radius = glowR,
                        ),
                        radius = glowR,
                        center = Offset(px, py),
                        blendMode = BlendMode.Screen,
                    )
                }
            }
            VideoAtmosphereMood.GOLDEN_MOTES -> {
                val px = (pt.x + cos(t * 2f * PI + pt.phaseOffset * 4f).toFloat() * 0.045f) * w
                val py = (pt.y + sin(t * 2f * PI + pt.phaseOffset * 5f).toFloat() * 0.03f) * h
                val r = (2.6f + pt.size * 3.8f) * density
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tertiary.copy(alpha = 0.36f * twinkle), primary.copy(alpha = 0f)),
                        center = Offset(px, py),
                        radius = r * 2.2f,
                    ),
                    radius = r * 2.2f,
                    center = Offset(px, py),
                    blendMode = BlendMode.Screen,
                )
            }
            VideoAtmosphereMood.AURORA_RAYS -> {
                val ribbonY = h * (0.22f + pt.y * 0.42f + 0.03f * sin(t * 2f * PI).toFloat())
                if (pt.depth > 0.78f) {
                    val ribbonW = w * (0.45f + 0.45f * pt.x)
                    val startX = w * ((pt.phaseOffset + rayPhase * 0.35f) % 1.2f - 0.3f)
                    drawOval(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, secondary.copy(alpha = 0.10f * twinkle), primary.copy(alpha = 0.09f * twinkle), Color.Transparent),
                            startX = startX,
                            endX = startX + ribbonW,
                        ),
                        topLeft = Offset(startX, ribbonY),
                        size = Size(ribbonW, h * 0.10f),
                        blendMode = BlendMode.Screen,
                    )
                } else {
                    val px = pt.x * w
                    val py = ((pt.y - t * 0.15f + 1f) % 1f) * h
                    drawCircle(
                        color = baseColor.copy(alpha = 0.25f * twinkle),
                        radius = (1.5f + pt.size * 1.4f) * density,
                        center = Offset(px, py),
                        blendMode = BlendMode.Screen,
                    )
                }
            }
        }
    }

    // Live kinetic energy horizon sweep while loading or updating (0f..1f)
    if (progress != null) {
        val clamped = progress.coerceIn(0f, 1f)
        val scanY = h * (1f - clamped)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, primary.copy(alpha = 0.26f), Color.Transparent),
                startY = scanY - 40f * density,
                endY = scanY + 40f * density,
            ),
            topLeft = Offset(0f, scanY - 40f * density),
            size = Size(w, 80f * density),
            blendMode = BlendMode.Screen,
        )
    }
}

/**
 * Compact stage renderer showing the exact same independently animated hero subject
 * for dialogs, preview cards, or banners.
 */
@Composable
fun CinematicHeroStage(
    theme: InstallTheme,
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    val palette = paletteForTheme(theme)
    val reducedMotion = rememberReducedMotion()
    val transition = rememberInfiniteTransition(label = "hero_stage_${theme.name}")
    val t by if (!reducedMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Restart),
            label = "hs_t",
        )
    } else {
        remember { mutableFloatStateOf(0.25f) }
    }
    val fast by if (!reducedMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
            label = "hs_fast",
        )
    } else {
        remember { mutableFloatStateOf(0.25f) }
    }
    val sway by if (!reducedMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "hs_sway",
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }
    val stars = remember(theme) {
        val rng = Random(theme.ordinal * 401 + 13)
        List(24) { Triple(rng.nextFloat(), rng.nextFloat(), 1.0f + rng.nextFloat() * 2.0f) }
    }
    val effectiveProgress = progress?.coerceIn(0f, 1f) ?: (0.25f + 0.55f * sway)

    Canvas(modifier = modifier.clipToBounds()) {
        val w = size.width
        val h = size.height
        when (theme) {
            InstallTheme.ROCKET_MISSION -> drawRocketMissionScene(w, h, t, fast, sway, effectiveProgress, stars, palette, fullScreen = false)
            InstallTheme.SPACE_PETROL -> drawSpaceRefuelScene(w, h, t, fast, sway, effectiveProgress, stars, palette, fullScreen = false)
            InstallTheme.KITE_FLYING -> drawKiteFlyingScene(w, h, t, fast, sway, effectiveProgress, palette, fullScreen = false)
            InstallTheme.MOTO_RACING -> drawMotoRacingScene(w, h, t, fast, sway, effectiveProgress, palette, fullScreen = false)
            InstallTheme.CAR_MANUFACTURING -> drawCarManufacturingScene(w, h, t, fast, sway, effectiveProgress, palette, fullScreen = false)
            InstallTheme.BATTLEFIELD -> drawBattlefieldDropScene(w, h, t, fast, sway, effectiveProgress, stars, palette, fullScreen = false)
            InstallTheme.JARVIS_CORE -> drawJarvisCoreScene(w, h, t, fast, sway, effectiveProgress, stars, palette, fullScreen = false)
        }
    }
}

// =================================================================================================
// 1. ROCKET MISSION: Vibrating climbing rocket, flickering booster flame, smoke plumes & star streaks
// =================================================================================================
private fun DrawScope.drawRocketMissionScene(
    w: Float, h: Float, t: Float, fast: Float, sway: Float, progress: Float,
    stars: List<Triple<Float, Float, Float>>, p: CinematicThemePalette, fullScreen: Boolean,
) {
    // Parallax starfield streaming downward as rocket accelerates upward
    for ((sx, sy, sr) in stars) {
        val speed = 0.55f + (sr / 2.6f) * (0.9f + progress * 0.9f)
        val y = ((sy + t * speed) % 1f) * h
        val streak = (sr * (4f + progress * 10f)).dp.toPx()
        drawLine(
            color = Color.White.copy(alpha = 0.25f + (sr / 4f) * 0.45f),
            start = Offset(sx * w, y - streak),
            end = Offset(sx * w, y),
            strokeWidth = (sr * 0.5f).dp.toPx(),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Screen,
        )
    }

    // Subtle Earth horizon arc at bottom during full-screen climb
    if (fullScreen) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(p.secondary.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(w * 0.5f, h * 1.15f),
                radius = w * 0.95f,
            ),
            radius = w * 0.95f,
            center = Offset(w * 0.5f, h * 1.15f),
            blendMode = BlendMode.Screen,
        )
    }

    val s = minOf(w, h) * (if (fullScreen) 0.28f else 0.42f)
    val vibX = sin(fast * 16f * PI).toFloat() * 2.4.dp.toPx() * (0.4f + progress * 0.8f)
    val vibY = cos(fast * 19f * PI).toFloat() * 1.6.dp.toPx()
    val rx = w * 0.5f + vibX
    val startY = h * (if (fullScreen) 0.72f else 0.76f)
    val endY = h * (if (fullScreen) 0.16f else 0.24f)
    val ry = startY + (endY - startY) * progress + vibY

    // Billowing smoke puffs expanding upward across lower half
    val puffCount = if (fullScreen) 18 else 10
    for (i in 0 until puffCount) {
        val phase = (fast + i.toFloat() / puffCount) % 1f
        val px = w * 0.5f + sin((i * 1.9f + t * 3f)) * (w * (0.06f + phase * 0.28f))
        val py = (ry + s * 0.9f) + phase * (h - ry) * 0.95f
        val pr = (18f + phase * 58f).dp.toPx() * (if (fullScreen) 1f else 0.55f)
        val alpha = (1f - phase) * (0.28f + progress * 0.18f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE2E8F0).copy(alpha = alpha), p.primary.copy(alpha = alpha * 0.45f), Color.Transparent),
                center = Offset(px, py),
                radius = pr,
            ),
            radius = pr,
            center = Offset(px, py),
            blendMode = BlendMode.Screen,
        )
    }

    // Dynamic flickering booster exhaust flames
    val flameScale = 0.85f + 0.45f * sin(fast * 14f * PI).toFloat().let { abs(it) } + progress * 0.45f
    val flameH = s * 0.95f * flameScale
    val outerFlame = Path().apply {
        moveTo(rx - s * 0.22f, ry + s * 0.55f)
        quadraticBezierTo(rx, ry + s * 0.55f + flameH * 1.15f, rx + s * 0.22f, ry + s * 0.55f)
        close()
    }
    drawPath(
        outerFlame,
        brush = Brush.verticalGradient(listOf(p.tertiary, p.primary, Color.Transparent), startY = ry + s * 0.5f, endY = ry + s * 0.55f + flameH * 1.1f),
        blendMode = BlendMode.Screen,
    )
    val coreFlame = Path().apply {
        moveTo(rx - s * 0.11f, ry + s * 0.55f)
        quadraticBezierTo(rx, ry + s * 0.55f + flameH * 0.65f, rx + s * 0.11f, ry + s * 0.55f)
        close()
    }
    drawPath(coreFlame, Color.White.copy(alpha = 0.92f), blendMode = BlendMode.Screen)

    // Rocket fins
    val leftFin = Path().apply {
        moveTo(rx - s * 0.24f, ry + s * 0.12f)
        lineTo(rx - s * 0.52f, ry + s * 0.60f)
        lineTo(rx - s * 0.22f, ry + s * 0.48f)
        close()
    }
    val rightFin = Path().apply {
        moveTo(rx + s * 0.24f, ry + s * 0.12f)
        lineTo(rx + s * 0.52f, ry + s * 0.60f)
        lineTo(rx + s * 0.22f, ry + s * 0.48f)
        close()
    }
    drawPath(leftFin, p.primary)
    drawPath(rightFin, p.primary)

    // Rocket fuselage & nosecone
    val body = Path().apply {
        moveTo(rx, ry - s * 0.85f)
        quadraticBezierTo(rx + s * 0.30f, ry - s * 0.25f, rx + s * 0.24f, ry + s * 0.54f)
        lineTo(rx - s * 0.24f, ry + s * 0.54f)
        quadraticBezierTo(rx - s * 0.30f, ry - s * 0.25f, rx, ry - s * 0.85f)
        close()
    }
    drawPath(
        body,
        brush = Brush.horizontalGradient(listOf(Color(0xFFCBD5E1), Color.White, Color(0xFF94A3B8)), startX = rx - s * 0.28f, endX = rx + s * 0.28f),
    )
    // Nosecone stripe
    drawLine(p.primary, Offset(rx - s * 0.17f, ry - s * 0.34f), Offset(rx + s * 0.17f, ry - s * 0.34f), strokeWidth = (s * 0.08f).coerceAtLeast(3f))
    // Glowing porthole
    drawCircle(p.secondary, radius = s * 0.12f, center = Offset(rx, ry - s * 0.04f))
    drawCircle(Color.White.copy(alpha = 0.85f), radius = s * 0.05f, center = Offset(rx - s * 0.04f, ry - s * 0.08f))
    drawCircle(Color(0xFF0F172A), radius = s * 0.12f, center = Offset(rx, ry - s * 0.04f), style = Stroke(2.dp.toPx()))

    // Nozzle base
    drawRoundRect(
        color = Color(0xFF334155),
        topLeft = Offset(rx - s * 0.17f, ry + s * 0.50f),
        size = Size(s * 0.34f, s * 0.12f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
    )
}

// =================================================================================================
// 2. SPACE REFUEL: Bobbing zero-G astronaut, pulsing hose energy dots & sloshing 0-100% fuel tank
// =================================================================================================
private fun DrawScope.drawSpaceRefuelScene(
    w: Float, h: Float, t: Float, fast: Float, sway: Float, progress: Float,
    stars: List<Triple<Float, Float, Float>>, p: CinematicThemePalette, fullScreen: Boolean,
) {
    // Twinkling deep space stars
    for ((sx, sy, sr) in stars) {
        val a = 0.25f + 0.55f * abs(sin((fast * 1.5f + sx * 12f) * PI).toFloat())
        drawCircle(Color.White.copy(alpha = a), radius = (sr * 0.6f).dp.toPx(), center = Offset(sx * w, sy * h))
    }

    // Ringed planet silhouette in upper-right corner
    if (fullScreen) {
        val pc = Offset(w * 0.80f, h * 0.22f)
        val pr = minOf(w, h) * 0.11f
        drawCircle(
            brush = Brush.radialGradient(listOf(p.primary.copy(alpha = 0.45f), p.secondary.copy(alpha = 0.12f), Color.Transparent), pc, pr * 1.6f),
            radius = pr * 1.6f,
            center = pc,
            blendMode = BlendMode.Screen,
        )
        drawCircle(color = Color(0xFF0F2942), radius = pr, center = pc)
        rotate(degrees = -22f, pivot = pc) {
            drawOval(
                color = p.primary.copy(alpha = 0.55f),
                topLeft = Offset(pc.x - pr * 1.75f, pc.y - pr * 0.34f),
                size = Size(pr * 3.5f, pr * 0.68f),
                style = Stroke(width = 3.dp.toPx()),
            )
        }
    }

    val cy = h * (if (fullScreen) 0.48f else 0.52f)
    val unit = minOf(w, h) * (if (fullScreen) 0.22f else 0.36f)
    val astroBobY = (sway - 0.5f) * unit * 0.28f
    val ax = w * 0.27f
    val ay = cy + astroBobY

    // Curved fuel hose from astronaut nozzle to fuel tank
    val tx = w * 0.72f
    val tankW = unit * 0.92f
    val tankH = unit * 1.38f
    val tankTop = cy - tankH * 0.5f
    val hoseStart = Offset(ax + unit * 0.34f, ay + unit * 0.12f)
    val hoseEnd = Offset(tx - tankW * 0.5f, cy - tankH * 0.18f)
    val ctrl1 = Offset(w * 0.42f, cy + unit * (0.65f - 0.25f * sway))
    val ctrl2 = Offset(w * 0.56f, cy - unit * (0.45f + 0.22f * sway))

    val hosePath = Path().apply {
        moveTo(hoseStart.x, hoseStart.y)
        cubicTo(ctrl1.x, ctrl1.y, ctrl2.x, ctrl2.y, hoseEnd.x, hoseEnd.y)
    }
    drawPath(hosePath, Color(0xFF1E293B), style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round))
    drawPath(hosePath, p.primary.copy(alpha = 0.70f), style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round), blendMode = BlendMode.Screen)

    // Moving glowing cyan energy droplets traveling along the cubic bezier hose
    val dotCount = 7
    for (i in 0 until dotCount) {
        val u = (fast + i.toFloat() / dotCount) % 1f
        val inv = 1f - u
        val dx = inv * inv * inv * hoseStart.x + 3 * inv * inv * u * ctrl1.x + 3 * inv * u * u * ctrl2.x + u * u * u * hoseEnd.x
        val dy = inv * inv * inv * hoseStart.y + 3 * inv * inv * u * ctrl1.y + 3 * inv * u * u * ctrl2.y + u * u * u * hoseEnd.y
        drawCircle(
            brush = Brush.radialGradient(listOf(Color.White, p.primary, Color.Transparent), Offset(dx, dy), 9.dp.toPx()),
            radius = 9.dp.toPx(),
            center = Offset(dx, dy),
            blendMode = BlendMode.Screen,
        )
    }

    // Transparent orbital fuel tank filling from 0% to 100% with sloshing liquid wave
    val tankLeft = tx - tankW * 0.5f
    val tankCorner = CornerRadius(unit * 0.22f, unit * 0.22f)
    val tankClip = Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(tankLeft, tankTop, tankLeft + tankW, tankTop + tankH, tankCorner))
    }
    drawRoundRect(
        color = Color(0xFF0A1B2E).copy(alpha = 0.78f),
        topLeft = Offset(tankLeft, tankTop),
        size = Size(tankW, tankH),
        cornerRadius = tankCorner,
    )
    clipPath(tankClip) {
        val fillTopY = tankTop + tankH * (1f - progress)
        val waveAmp = (5f + 5f * sin(t * 2f * PI).toFloat().let { abs(it) }).dp.toPx()
        val liquid = Path().apply {
            moveTo(tankLeft, tankTop + tankH + 10f)
            lineTo(tankLeft, fillTopY)
            val steps = 16
            for (sIdx in 0..steps) {
                val frac = sIdx.toFloat() / steps
                val lx = tankLeft + tankW * frac
                val ly = fillTopY + sin((frac * 2.5f + fast * 2f) * PI).toFloat() * waveAmp
                lineTo(lx, ly)
            }
            lineTo(tankLeft + tankW, tankTop + tankH + 10f)
            close()
        }
        drawPath(
            liquid,
            brush = Brush.verticalGradient(listOf(p.primary.copy(alpha = 0.95f), p.secondary.copy(alpha = 0.85f)), startY = fillTopY, endY = tankTop + tankH),
        )
        // Bright foam meniscus line
        drawLine(
            color = Color.White.copy(alpha = 0.78f),
            start = Offset(tankLeft, fillTopY),
            end = Offset(tankLeft + tankW, fillTopY + sin(fast * 2f * PI).toFloat() * waveAmp * 0.5f),
            strokeWidth = 2.dp.toPx(),
            blendMode = BlendMode.Screen,
        )
        // Rising bubbles inside tank
        for (b in 0 until 6) {
            val bFrac = (fast * (0.7f + b * 0.08f) + b * 0.19f) % 1f
            val bx = tankLeft + tankW * (0.18f + (b * 0.14f) % 0.65f)
            val by = tankTop + tankH - (tankH * progress * bFrac)
            if (by > fillTopY + 4f) {
                drawCircle(Color.White.copy(alpha = 0.55f), radius = (2.5f + (b % 3)).dp.toPx(), center = Offset(bx, by))
            }
        }
    }
    drawRoundRect(
        color = p.primary.copy(alpha = 0.85f),
        topLeft = Offset(tankLeft, tankTop),
        size = Size(tankW, tankH),
        cornerRadius = tankCorner,
        style = Stroke(width = 2.5.dp.toPx()),
    )

    // Floating zero-G astronaut
    rotate(degrees = (sway - 0.5f) * 14f, pivot = Offset(ax, ay)) {
        // Backpack
        drawRoundRect(Color(0xFF94A3B8), Offset(ax - unit * 0.42f, ay - unit * 0.20f), Size(unit * 0.22f, unit * 0.48f), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
        // Torso
        drawRoundRect(Color.White, Offset(ax - unit * 0.24f, ay - unit * 0.14f), Size(unit * 0.48f, unit * 0.52f), CornerRadius(12.dp.toPx(), 12.dp.toPx()))
        // Chest cyan indicator
        drawRoundRect(p.primary, Offset(ax - unit * 0.10f, ay), Size(unit * 0.20f, unit * 0.11f), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        // Legs drifting in zero-G
        drawLine(Color.White, Offset(ax - unit * 0.10f, ay + unit * 0.36f), Offset(ax - unit * 0.24f, ay + unit * 0.68f), strokeWidth = unit * 0.16f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(ax + unit * 0.10f, ay + unit * 0.36f), Offset(ax + unit * 0.22f, ay + unit * 0.64f), strokeWidth = unit * 0.16f, cap = StrokeCap.Round)
        // Arm holding fuel nozzle
        drawLine(Color.White, Offset(ax + unit * 0.20f, ay - unit * 0.02f), Offset(ax + unit * 0.38f, ay + unit * 0.12f), strokeWidth = unit * 0.14f, cap = StrokeCap.Round)
        // Helmet & visor
        drawCircle(Color.White, radius = unit * 0.26f, center = Offset(ax, ay - unit * 0.32f))
        drawOval(
            brush = Brush.linearGradient(listOf(p.primary, Color(0xFF0C4A6E))),
            topLeft = Offset(ax - unit * 0.16f, ay - unit * 0.44f),
            size = Size(unit * 0.36f, unit * 0.24f),
        )
        drawCircle(Color.White.copy(alpha = 0.72f), radius = unit * 0.05f, center = Offset(ax + unit * 0.08f, ay - unit * 0.38f))
    }
}

// =================================================================================================
// 3. KIDS PLAYING KITE: Multiple diamond kites climbing with sinusoidal wind physics & ribbons
// =================================================================================================
private fun DrawScope.drawKiteFlyingScene(
    w: Float, h: Float, t: Float, fast: Float, sway: Float, progress: Float,
    p: CinematicThemePalette, fullScreen: Boolean,
) {
    // Glowing golden sun halo
    val sunCenter = Offset(w * 0.78f, h * 0.20f)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFFF7AE).copy(alpha = 0.85f), Color(0xFFFACC15).copy(alpha = 0.35f), Color.Transparent), sunCenter, minOf(w, h) * 0.36f),
        radius = minOf(w, h) * 0.36f,
        center = sunCenter,
        blendMode = BlendMode.Screen,
    )

    // Sweeping horizontal wind ribbons edge-to-edge
    val ribbonCount = if (fullScreen) 5 else 3
    for (r in 0 until ribbonCount) {
        val ry = h * (0.14f + r * 0.14f)
        val driftX = ((t * w * (1.0f + r * 0.18f) + r * 140f) % (w + 260f)) - 130f
        val ribbon = Path().apply {
            moveTo(driftX - 120f, ry)
            cubicTo(driftX - 40f, ry - 24.dp.toPx() * (sway - 0.5f), driftX + 40f, ry + 24.dp.toPx() * (sway - 0.5f), driftX + 120f, ry)
        }
        drawPath(ribbon, Color.White.copy(alpha = 0.38f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round), blendMode = BlendMode.Screen)
    }

    // Rolling meadow hills at bottom
    val hillY = h * 0.86f
    val hill = Path().apply {
        moveTo(0f, h)
        lineTo(0f, hillY)
        quadraticBezierTo(w * 0.32f, hillY - h * 0.08f, w * 0.64f, hillY)
        quadraticBezierTo(w * 0.84f, hillY + h * 0.03f, w, hillY - h * 0.05f)
        lineTo(w, h)
        close()
    }
    drawPath(hill, Brush.verticalGradient(listOf(Color(0xFF22C55E), Color(0xFF15803D)), startY = hillY - 30f, endY = h))

    // Anchor hands of two kids silhouettes
    val anchor1 = Offset(w * 0.24f, hillY - 12.dp.toPx())
    val anchor2 = Offset(w * 0.66f, hillY - 8.dp.toPx())
    drawCircle(Color(0xFF1E293B), 7.dp.toPx(), Offset(anchor1.x, anchor1.y - 16.dp.toPx()))
    drawLine(Color(0xFF1E293B), Offset(anchor1.x, anchor1.y - 8.dp.toPx()), Offset(anchor1.x, anchor1.y + 18.dp.toPx()), strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(Color(0xFF1E293B), 7.dp.toPx(), Offset(anchor2.x, anchor2.y - 16.dp.toPx()))
    drawLine(Color(0xFF1E293B), Offset(anchor2.x, anchor2.y - 8.dp.toPx()), Offset(anchor2.x, anchor2.y + 18.dp.toPx()), strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)

    // Multiple climbing colorful diamond kites with fluttering sinusoidal tails
    val kites = listOf(
        Triple(0.30f, 0.56f - progress * 0.32f, p.primary),
        Triple(0.60f, 0.48f - progress * 0.28f, p.secondary),
        Triple(0.76f, 0.62f - progress * 0.30f, Color(0xFF38BDF8)),
    )
    kites.forEachIndexed { idx, (fx, fy, col) ->
        val kSize = minOf(w, h) * (if (idx == 0) 0.11f else 0.085f) * (if (fullScreen) 1f else 1.35f)
        val kx = w * fx + sin((t * 2f + idx * 1.1f) * PI).toFloat() * 18.dp.toPx()
        val ky = h * fy + cos((fast + idx * 0.7f) * PI).toFloat() * 10.dp.toPx()
        val tilt = sin((t * 2f + idx * 1.3f) * PI).toFloat() * 16f
        val anchor = if (idx == 0) anchor1 else anchor2

        // Curved kite string
        val stringPath = Path().apply {
            moveTo(anchor.x, anchor.y)
            quadraticBezierTo((anchor.x + kx) * 0.5f + 18f * (sway - 0.5f), (anchor.y + ky) * 0.55f, kx, ky + kSize * 0.6f)
        }
        drawPath(stringPath, Color.White.copy(alpha = 0.65f), style = Stroke(1.3.dp.toPx()))

        // Fluttering tail wave
        val tail = Path().apply {
            moveTo(kx, ky + kSize * 0.9f)
            for (sIdx in 1..6) {
                val ty = ky + kSize * 0.9f + sIdx * 10.dp.toPx()
                val tx = kx + sin((fast * 3f + sIdx * 0.9f + idx) * PI).toFloat() * 12.dp.toPx()
                lineTo(tx, ty)
            }
        }
        drawPath(tail, Color.White.copy(alpha = 0.90f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        rotate(degrees = tilt, pivot = Offset(kx, ky)) {
            val diamond = Path().apply {
                moveTo(kx, ky - kSize)
                lineTo(kx + kSize * 0.76f, ky)
                lineTo(kx, ky + kSize)
                lineTo(kx - kSize * 0.76f, ky)
                close()
            }
            drawPath(diamond, col)
            val half = Path().apply {
                moveTo(kx, ky - kSize)
                lineTo(kx + kSize * 0.76f, ky)
                lineTo(kx, ky)
                close()
            }
            drawPath(half, Color.White.copy(alpha = 0.30f))
            drawLine(Color.White.copy(alpha = 0.85f), Offset(kx, ky - kSize), Offset(kx, ky + kSize), 1.5.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.85f), Offset(kx - kSize * 0.76f, ky), Offset(kx + kSize * 0.76f, ky), 1.5.dp.toPx())
        }
    }
}

// =================================================================================================
// 4. MOTO RACING: Leaning superbike, spinning wheels, backward neon speed lines & asphalt sparks
// =================================================================================================
private fun DrawScope.drawMotoRacingScene(
    w: Float, h: Float, t: Float, fast: Float, sway: Float, progress: Float,
    p: CinematicThemePalette, fullScreen: Boolean,
) {
    val roadY = h * (if (fullScreen) 0.66f else 0.72f)

    // Synthwave horizon dome
    val sunC = Offset(w * 0.5f, roadY - h * 0.14f)
    val sunR = minOf(w, h) * 0.22f
    drawCircle(
        brush = Brush.verticalGradient(listOf(p.tertiary, p.primary, Color.Transparent), sunC.y - sunR, sunC.y + sunR),
        radius = sunR,
        center = sunC,
        blendMode = BlendMode.Screen,
    )

    // Glowing neon road surface
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF1A092B), Color(0xFF0A0414)), roadY, h),
        topLeft = Offset(0f, roadY),
        size = Size(w, h - roadY),
    )
    drawLine(p.secondary, Offset(0f, roadY), Offset(w, roadY), strokeWidth = 2.5.dp.toPx(), blendMode = BlendMode.Screen)

    // Backward scrolling dashed lane markers
    val dashCount = 7
    val spacing = w / dashCount
    for (i in 0..dashCount) {
        val dx = w - (((fast * 3f * spacing) + i * spacing) % (w + spacing))
        drawLine(
            color = p.tertiary.copy(alpha = 0.75f),
            start = Offset(dx, roadY + (h - roadY) * 0.42f),
            end = Offset(dx + spacing * 0.42f, roadY + (h - roadY) * 0.42f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    // Horizontal neon speed streaks shooting backward toward left edge
    val streakCount = if (fullScreen) 18 else 10
    for (i in 0 until streakCount) {
        val sy = h * (0.28f + ((i * 0.041f) % 0.62f))
        val sx = w - (((fast * (1.8f + (i % 3) * 0.5f) + i * 0.17f) % 1f) * (w + 180f)) + 90f
        val len = (36f + (i % 4) * 26f).dp.toPx()
        drawLine(
            color = (if (i % 2 == 0) p.secondary else p.primary).copy(alpha = 0.52f),
            start = Offset(sx, sy),
            end = Offset(sx + len, sy),
            strokeWidth = (1.5f + (i % 2)).dp.toPx(),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Screen,
        )
    }

    // Superbike position advances along track with progress + subtle engine vibration
    val unit = minOf(w, h) * (if (fullScreen) 0.18f else 0.30f)
    val bikeX = w * (0.20f + 0.56f * progress)
    val bikeY = roadY - unit * 0.12f + sin(fast * 18f * PI).toFloat() * 1.8.dp.toPx()
    val rearWheel = Offset(bikeX - unit * 0.62f, bikeY)
    val frontWheel = Offset(bikeX + unit * 0.66f, bikeY)
    val wheelR = unit * 0.34f

    // Orange asphalt sparks shooting backward from rear wheel
    for (sp in 0 until 10) {
        val spPhase = (fast * 2.4f + sp * 0.14f) % 1f
        val spX = rearWheel.x - spPhase * unit * 1.9f
        val spY = rearWheel.y + wheelR * 0.6f - sin(spPhase * PI).toFloat() * unit * 0.32f + (sp % 3) * 3.dp.toPx()
        drawLine(
            color = Color(0xFFFB923C).copy(alpha = (1f - spPhase) * 0.9f),
            start = Offset(spX, spY),
            end = Offset(spX + 12.dp.toPx(), spY + 2.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Screen,
        )
    }

    // Headlight beam cone ahead
    val beam = Path().apply {
        moveTo(bikeX + unit * 0.68f, bikeY - unit * 0.48f)
        lineTo(bikeX + unit * 2.5f, bikeY - unit * 0.95f)
        lineTo(bikeX + unit * 2.5f, bikeY + unit * 0.35f)
        close()
    }
    drawPath(beam, Brush.horizontalGradient(listOf(p.secondary.copy(alpha = 0.45f), Color.Transparent), bikeX + unit * 0.68f, bikeX + unit * 2.5f), blendMode = BlendMode.Screen)

    // Leaning motorcycle body & spinning wheels
    val wheelSpin = fast * 720f
    for (wc in listOf(rearWheel, frontWheel)) {
        drawCircle(Color(0xFF0F172A), wheelR, wc)
        drawCircle(p.secondary, wheelR * 0.86f, wc, style = Stroke(3.dp.toPx()))
        rotate(degrees = wheelSpin, pivot = wc) {
            for (k in 0 until 4) {
                val ang = k * 45f * (PI / 180.0)
                drawLine(
                    p.primary.copy(alpha = 0.8f),
                    Offset(wc.x + (wheelR * 0.72f * cos(ang)).toFloat(), wc.y + (wheelR * 0.72f * sin(ang)).toFloat()),
                    Offset(wc.x - (wheelR * 0.72f * cos(ang)).toFloat(), wc.y - (wheelR * 0.72f * sin(ang)).toFloat()),
                    strokeWidth = 2.dp.toPx(),
                )
            }
        }
    }
    rotate(degrees = -7f + (sway - 0.5f) * 3f, pivot = Offset(bikeX, bikeY)) {
        val chassis = Path().apply {
            moveTo(rearWheel.x, rearWheel.y - wheelR * 0.35f)
            lineTo(bikeX - unit * 0.25f, bikeY - unit * 0.68f)
            lineTo(bikeX + unit * 0.48f, bikeY - unit * 0.62f)
            lineTo(frontWheel.x + unit * 0.14f, frontWheel.y - wheelR * 0.42f)
            lineTo(bikeX + unit * 0.22f, bikeY - unit * 0.12f)
            lineTo(rearWheel.x + unit * 0.15f, rearWheel.y - unit * 0.10f)
            close()
        }
        drawPath(chassis, Brush.linearGradient(listOf(p.primary, Color(0xFF3B0764)), Offset(rearWheel.x, bikeY - unit), Offset(frontWheel.x, bikeY)))
        // Rider silhouette leaning forward
        drawLine(Color.White, Offset(bikeX - unit * 0.16f, bikeY - unit * 0.66f), Offset(bikeX + unit * 0.18f, bikeY - unit * 0.96f), strokeWidth = unit * 0.20f, cap = StrokeCap.Round)
        drawCircle(p.tertiary, unit * 0.17f, Offset(bikeX + unit * 0.28f, bikeY - unit * 1.02f))
    }
}

// =================================================================================================
// 5. CAR MANUFACTURING: Rolling chassis on conveyor, pivoting welding arm, arc flashes & sparks
// =================================================================================================
private fun DrawScope.drawCarManufacturingScene(
    w: Float, h: Float, t: Float, fast: Float, sway: Float, progress: Float,
    p: CinematicThemePalette, fullScreen: Boolean,
) {
    val beltY = h * (if (fullScreen) 0.72f else 0.78f)
    val unit = minOf(w, h) * (if (fullScreen) 0.20f else 0.32f)

    // Industrial overhead truss gantry
    drawLine(Color(0xFF334155), Offset(0f, h * 0.22f), Offset(w, h * 0.22f), strokeWidth = 6.dp.toPx())
    drawLine(Color(0xFF475569), Offset(0f, h * 0.26f), Offset(w, h * 0.26f), strokeWidth = 3.dp.toPx())

    // Moving caution-stripe conveyor belt
    drawRect(Color(0xFF1E293B), Offset(0f, beltY), Size(w, 18.dp.toPx()))
    val stripeSpacing = 36.dp.toPx()
    val shift = (fast * stripeSpacing * 2f) % stripeSpacing
    var sx = -stripeSpacing + shift
    while (sx < w + stripeSpacing) {
        drawLine(
            color = p.primary.copy(alpha = 0.75f),
            start = Offset(sx, beltY + 16.dp.toPx()),
            end = Offset(sx + 14.dp.toPx(), beltY + 2.dp.toPx()),
            strokeWidth = 6.dp.toPx(),
        )
        sx += stripeSpacing
    }

    // Car chassis rolling station-to-station driven by live progress
    val carX = w * (0.20f + 0.54f * progress)
    val carY = beltY - 6.dp.toPx()
    val carPath = Path().apply {
        moveTo(carX - unit * 0.96f, carY - unit * 0.16f)
        lineTo(carX - unit * 0.72f, carY - unit * 0.52f)
        lineTo(carX - unit * 0.22f, carY - unit * 0.84f)
        lineTo(carX + unit * 0.32f, carY - unit * 0.82f)
        lineTo(carX + unit * 0.64f, carY - unit * 0.46f)
        lineTo(carX + unit * 0.98f, carY - unit * 0.32f)
        lineTo(carX + unit * 0.98f, carY - unit * 0.14f)
        close()
    }
    drawPath(carPath, Brush.verticalGradient(listOf(p.secondary, Color(0xFF1E3A5F)), carY - unit * 0.85f, carY))
    drawPath(carPath, Color.White.copy(alpha = 0.55f), style = Stroke(2.dp.toPx()))
    // Wheels
    drawCircle(Color(0xFF0F172A), unit * 0.20f, Offset(carX - unit * 0.54f, carY - unit * 0.08f))
    drawCircle(p.primary, unit * 0.11f, Offset(carX - unit * 0.54f, carY - unit * 0.08f))
    drawCircle(Color(0xFF0F172A), unit * 0.20f, Offset(carX + unit * 0.56f, carY - unit * 0.08f))
    drawCircle(p.primary, unit * 0.11f, Offset(carX + unit * 0.56f, carY - unit * 0.08f))

    // Articulated robotic welding arm pivoting down to weld the car roof
    val armBase = Offset(carX + unit * 0.18f, h * 0.26f)
    val weldTarget = Offset(carX + unit * 0.04f, carY - unit * 0.82f)
    val weldCycle = sin(fast * 4f * PI).toFloat()
    val elbow = Offset(armBase.x + unit * 0.52f + weldCycle * 10.dp.toPx(), (armBase.y + weldTarget.y) * 0.48f)
    val nozzle = Offset(weldTarget.x + (1f - sway) * 8.dp.toPx(), weldTarget.y - abs(weldCycle) * 14.dp.toPx())

    drawLine(p.primary, armBase, elbow, strokeWidth = 10.dp.toPx(), cap = StrokeCap.Round)
    drawLine(Color(0xFFE2E8F0), elbow, nozzle, strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(Color(0xFF0F172A), 7.dp.toPx(), armBase)
    drawCircle(p.tertiary, 6.dp.toPx(), elbow)

    // Bright pulsing arc-flash burst + bouncing gravity sparks
    val arcActive = abs(weldCycle) < 0.45f
    val flashAlpha = if (arcActive) 0.92f else 0.18f
    val flashR = (if (arcActive) 44f else 18f).dp.toPx()
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = flashAlpha), p.tertiary.copy(alpha = flashAlpha * 0.7f), Color.Transparent), weldTarget, flashR),
        radius = flashR,
        center = weldTarget,
        blendMode = BlendMode.Screen,
    )
    for (sp in 0 until 14) {
        val u = (fast * 2.1f + sp * 0.13f) % 1f
        val vx = ((sp - 6.5f) * 14f).dp.toPx()
        val vy = (-65f + (sp % 4) * 14f).dp.toPx()
        val px = weldTarget.x + vx * u
        val py = weldTarget.y + vy * u + 185.dp.toPx() * u * u
        drawCircle(
            color = (if (sp % 2 == 0) Color.White else p.tertiary).copy(alpha = (1f - u) * if (arcActive) 0.95f else 0.4f),
            radius = (2f + (sp % 2)).dp.toPx(),
            center = Offset(px, py),
            blendMode = BlendMode.Screen,
        )
    }
}

// =================================================================================================
// 6. BATTLEFIELD SUPPLY DROP: Pendulum crate under descending parachute + full-screen 360° radar
// =================================================================================================
private fun DrawScope.drawBattlefieldDropScene(
    w: Float, h: Float, t: Float, fast: Float, sway: Float, progress: Float,
    stars: List<Triple<Float, Float, Float>>, p: CinematicThemePalette, fullScreen: Boolean,
) {
    val radarCenter = Offset(w * 0.5f, h * (if (fullScreen) 0.52f else 0.54f))
    val maxR = maxOf(w, h) * 0.58f

    // Full-screen 360° rotating green radar rings & sweep beam
    for (ring in 1..4) {
        drawCircle(
            color = p.primary.copy(alpha = 0.16f),
            radius = maxR * (ring / 4f),
            center = radarCenter,
            style = Stroke(1.2.dp.toPx()),
        )
    }
    rotate(degrees = t * 360f, pivot = radarCenter) {
        drawArc(
            brush = Brush.sweepGradient(listOf(Color.Transparent, p.primary.copy(alpha = 0.34f), Color.Transparent), radarCenter),
            startAngle = 0f,
            sweepAngle = 62f,
            useCenter = true,
            topLeft = Offset(radarCenter.x - maxR, radarCenter.y - maxR),
            size = Size(maxR * 2f, maxR * 2f),
            blendMode = BlendMode.Screen,
        )
        drawLine(p.primary.copy(alpha = 0.72f), radarCenter, Offset(radarCenter.x + maxR, radarCenter.y), 2.dp.toPx(), blendMode = BlendMode.Screen)
    }

    // Glowing drop zone reticle at bottom
    val groundY = h * (if (fullScreen) 0.80f else 0.84f)
    val pulseR = (28f + 16f * sway).dp.toPx()
    drawOval(
        color = p.primary.copy(alpha = 0.55f),
        topLeft = Offset(w * 0.5f - pulseR * 1.4f, groundY - pulseR * 0.32f),
        size = Size(pulseR * 2.8f, pulseR * 0.64f),
        style = Stroke(2.2.dp.toPx()),
        blendMode = BlendMode.Screen,
    )
    drawOval(
        brush = Brush.radialGradient(listOf(p.primary.copy(alpha = 0.38f), Color.Transparent), Offset(w * 0.5f, groundY), pulseR * 1.5f),
        topLeft = Offset(w * 0.5f - pulseR * 1.4f, groundY - pulseR * 0.32f),
        size = Size(pulseR * 2.8f, pulseR * 0.64f),
        blendMode = BlendMode.Screen,
    )

    // Descending cargo crate swinging like a pendulum under billowing parachute
    val unit = minOf(w, h) * (if (fullScreen) 0.17f else 0.28f)
    val startY = h * 0.16f
    val targetY = groundY - unit * 0.85f
    val dropY = startY + (targetY - startY) * progress
    val swingAngle = sin(fast * 2f * PI).toFloat() * 16f * (1f - progress * 0.35f)
    val pivot = Offset(w * 0.5f, dropY - unit * 1.1f)

    rotate(degrees = swingAngle, pivot = pivot) {
        val canopyY = pivot.y + unit * 0.2f
        val canopyW = unit * 1.45f
        val canopy = Path().apply {
            moveTo(pivot.x - canopyW * 0.5f, canopyY)
            quadraticBezierTo(pivot.x, canopyY - unit * 0.88f, pivot.x + canopyW * 0.5f, canopyY)
            close()
        }
        drawPath(canopy, Brush.verticalGradient(listOf(p.secondary, p.primary.copy(alpha = 0.85f)), canopyY - unit, canopyY))
        // Suspension lines
        val crateTop = Offset(pivot.x, pivot.y + unit * 1.12f)
        for (l in listOf(-0.48f, -0.18f, 0.18f, 0.48f)) {
            drawLine(Color.White.copy(alpha = 0.72f), Offset(pivot.x + canopyW * l, canopyY), crateTop, 1.3.dp.toPx())
        }
        // Supply crate
        val crateS = unit * 0.66f
        drawRoundRect(
            color = Color(0xFF365314),
            topLeft = Offset(crateTop.x - crateS * 0.5f, crateTop.y),
            size = Size(crateS, crateS * 0.78f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        )
        drawRoundRect(
            color = p.secondary,
            topLeft = Offset(crateTop.x - crateS * 0.5f, crateTop.y),
            size = Size(crateS, crateS * 0.78f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            style = Stroke(2.dp.toPx()),
        )
        drawLine(p.primary, Offset(crateTop.x - crateS * 0.28f, crateTop.y + crateS * 0.39f), Offset(crateTop.x + crateS * 0.28f, crateTop.y + crateS * 0.39f), 2.5.dp.toPx())
    }

    // Subtle rising tactical embers
    for ((sx, sy, sr) in stars.take(18)) {
        val ey = ((sy - fast * 0.45f) % 1f + 1f) % 1f
        drawCircle(p.secondary.copy(alpha = 0.45f), radius = (sr * 0.65f).dp.toPx(), center = Offset(sx * w, ey * h), blendMode = BlendMode.Screen)
    }
}

// =================================================================================================
// 7. J.A.R.V.I.S. CORE: Counter-rotating arc reactor rings, radial light waves & orbiting telemetry
// =================================================================================================
private fun DrawScope.drawJarvisCoreScene(
    w: Float, h: Float, t: Float, fast: Float, sway: Float, progress: Float,
    stars: List<Triple<Float, Float, Float>>, p: CinematicThemePalette, fullScreen: Boolean,
) {
    val c = Offset(w * 0.5f, h * (if (fullScreen) 0.48f else 0.50f))
    val baseR = minOf(w, h) * (if (fullScreen) 0.30f else 0.44f)

    // Expanding radial light wave pulse
    val waveR = baseR * (0.4f + fast * 1.45f)
    drawCircle(
        color = p.primary.copy(alpha = (1f - fast) * 0.38f),
        radius = waveR,
        center = c,
        style = Stroke(2.5.dp.toPx()),
        blendMode = BlendMode.Screen,
    )

    // Subtle background HUD scanline
    val scanY = t * h
    drawLine(
        brush = Brush.horizontalGradient(listOf(Color.Transparent, p.primary.copy(alpha = 0.38f), Color.Transparent)),
        start = Offset(0f, scanY),
        end = Offset(w, scanY),
        strokeWidth = 2.dp.toPx(),
        blendMode = BlendMode.Screen,
    )

    // Outer clockwise segmented ring
    rotate(degrees = t * 360f, pivot = c) {
        for (i in 0 until 12) {
            drawArc(
                color = (if (i % 3 == 0) p.tertiary else p.primary).copy(alpha = 0.72f),
                startAngle = i * 30f + 4f,
                sweepAngle = 18f,
                useCenter = false,
                topLeft = Offset(c.x - baseR, c.y - baseR),
                size = Size(baseR * 2f, baseR * 2f),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                blendMode = BlendMode.Screen,
            )
        }
    }

    // Middle counter-clockwise precision dashed ring
    val midR = baseR * 0.74f
    rotate(degrees = -t * 540f, pivot = c) {
        drawCircle(
            color = p.secondary.copy(alpha = 0.65f),
            radius = midR,
            center = c,
            style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
            blendMode = BlendMode.Screen,
        )
    }

    // Progress-reactive inner luminous energy ring
    val innerR = baseR * 0.50f
    drawArc(
        color = p.primary,
        startAngle = -90f,
        sweepAngle = 360f * progress,
        useCenter = false,
        topLeft = Offset(c.x - innerR, c.y - innerR),
        size = Size(innerR * 2f, innerR * 2f),
        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
        blendMode = BlendMode.Screen,
    )

    // Glowing triangular arc core pulsing softly
    val coreScale = 0.90f + 0.16f * sway
    val coreR = baseR * 0.28f * coreScale
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.95f), p.primary.copy(alpha = 0.65f), Color.Transparent), c, coreR * 2.1f),
        radius = coreR * 2.1f,
        center = c,
        blendMode = BlendMode.Screen,
    )
    val tri = Path().apply {
        moveTo(c.x, c.y + coreR * 0.92f)
        lineTo(c.x - coreR * 0.88f, c.y - coreR * 0.58f)
        lineTo(c.x + coreR * 0.88f, c.y - coreR * 0.58f)
        close()
    }
    drawPath(tri, Color.White, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round), blendMode = BlendMode.Screen)

    // Orbiting telemetry nodes
    for (i in 0 until 6) {
        val ang = ((t * 360f * if (i % 2 == 0) 1f else -1f) + i * 60f) * (PI / 180.0)
        val orbR = if (i % 2 == 0) baseR * 1.12f else midR * 0.88f
        val ox = c.x + (orbR * cos(ang)).toFloat()
        val oy = c.y + (orbR * sin(ang)).toFloat()
        drawCircle(
            color = if (i % 3 == 0) p.tertiary else p.primary,
            radius = (3.5f + (i % 2) * 1.5f).dp.toPx(),
            center = Offset(ox, oy),
            blendMode = BlendMode.Screen,
        )
    }

    // Distant neural particle specks
    for ((sx, sy, sr) in stars.take(20)) {
        val a = 0.20f + 0.40f * abs(sin((fast * 2f + sx * 8f) * PI).toFloat())
        drawCircle(p.secondary.copy(alpha = a), radius = (sr * 0.55f).dp.toPx(), center = Offset(sx * w, sy * h), blendMode = BlendMode.Screen)
    }
}
