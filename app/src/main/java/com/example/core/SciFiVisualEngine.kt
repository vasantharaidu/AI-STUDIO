package com.example.core

import android.content.Context
import android.graphics.Color as AndroidColor
import android.util.Log
import androidx.compose.ui.graphics.Color
import com.example.data.model.GeminiModelSpec
import com.example.data.model.ThinkingOption
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.random.Random

private const val TAG = "SciFiVisualEngine"

enum class InstallTheme(val title: String) {
    ROCKET_MISSION("Rocket Mission Ascent"),
    BATTLEFIELD("Tactical Battlefield Grid"),
    SPACE_PETROL("Space Station Refuel"),
    KITE_FLYING("Cosmic Kite Festival"),
    MOTO_RACING("Neon Highway Racing"),
    CAR_MANUFACTURING("Robotic Chassis Assembly"),
    JARVIS_CORE("Jarvis Arc Reactor AI"),
}

enum class SciFiFieldLayer {
    WARP_STREAKS,
    MATRIX_GRID,
    SONAR_RINGS,
    NEBULA_DRIFT,
    WAVE_SPECTRUM,
    STAR_LATTICE,
    DATA_RAIN,
}

enum class SciFiCoreEmblem {
    HEX_REACTOR,
    DIAMOND_PRISM,
    IRIS_APERTURE,
    HELIX_PULSE,
    TURBINE_RING,
    PULSAR_STAR,
    OCTA_SHIELD,
}

enum class SciFiHudFrame {
    CORNER_BRACKETS,
    TECH_CHAMFER,
    DUAL_RAILS,
    TARGET_RETICLE,
}

data class SciFiVisualBlueprint(
    val seedId: String,
    val updateKey: String,
    val codename: String,
    val tagline: String,
    val codeTag: String,
    val primaryHex: String,
    val secondaryHex: String,
    val tertiaryHex: String,
    val backdropTopHex: String,
    val backdropBottomHex: String,
    val theme: InstallTheme,
    val fieldLayer: SciFiFieldLayer,
    val coreEmblem: SciFiCoreEmblem,
    val hudFrame: SciFiHudFrame,
    val ringCount: Int,
    val particleCount: Int,
    val orbitCount: Int,
    val speedMultiplier: Float,
    val creatorName: String,
    val generatedByAi: Boolean,
    val createdAtMs: Long = System.currentTimeMillis(),
) {
    val primaryColor: Color get() = parseHexColor(primaryHex, Color(0xFF00E5FF))
    val secondaryColor: Color get() = parseHexColor(secondaryHex, Color(0xFF8B5CF6))
    val tertiaryColor: Color get() = parseHexColor(tertiaryHex, Color(0xFF22FFB8))
    val backdropTopColor: Color get() = parseHexColor(backdropTopHex, Color(0xFF060E1C))
    val backdropBottomColor: Color get() = parseHexColor(backdropBottomHex, Color(0xFF0D0820))
}

fun parseHexColor(hex: String, fallback: Color): Color {
    val clean = hex.trim().let { if (it.startsWith("#")) it else "#$it" }
    return try {
        Color(AndroidColor.parseColor(clean))
    } catch (_: Exception) {
        fallback
    }
}

class SciFiVisualStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getBlueprintForUpdate(updateKey: String): SciFiVisualBlueprint? {
        val raw = prefs.getString(blueprintKey(updateKey), null) ?: return null
        return runCatching { decodeBlueprint(JSONObject(raw)) }.getOrNull()
    }

    fun saveBlueprint(blueprint: SciFiVisualBlueprint) {
        prefs.edit().putString(blueprintKey(blueprint.updateKey), encodeBlueprint(blueprint).toString()).apply()
        val seen = getSeenCodenames().toMutableList()
        seen.removeAll { it.equals(blueprint.codename, ignoreCase = true) }
        seen.add(0, blueprint.codename)
        val arr = JSONArray()
        seen.take(MAX_SEEN).forEach { arr.put(it) }
        prefs.edit().putString(KEY_SEEN_CODENAMES, arr.toString()).apply()

        val count = prefs.getInt(KEY_GEN_COUNT, 0) + 1
        prefs.edit().putInt(KEY_GEN_COUNT, count).apply()
    }

    fun getSeenCodenames(): List<String> {
        val raw = prefs.getString(KEY_SEEN_CODENAMES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun getGenerationCount(): Int = prefs.getInt(KEY_GEN_COUNT, 0)

    /**
     * Advances through all 7 distinct cinematic themes on every visit so the update
     * and installation screen always showcases a genuinely different scene & look.
     */
    fun nextRotatedTheme(): InstallTheme {
        val nextIdx = (prefs.getInt(KEY_THEME_ROTATION_IDX, -1) + 1) % InstallTheme.entries.size
        prefs.edit().putInt(KEY_THEME_ROTATION_IDX, nextIdx).apply()
        return InstallTheme.entries[nextIdx]
    }

    fun getLastThemeIndex(): Int = prefs.getInt(KEY_THEME_ROTATION_IDX, 0).coerceIn(0, InstallTheme.entries.lastIndex)

    fun saveSelectedTheme(theme: InstallTheme) {
        prefs.edit().putInt(KEY_THEME_ROTATION_IDX, theme.ordinal).apply()
    }

    private fun blueprintKey(updateKey: String): String =
        "bp_" + updateKey.lowercase(Locale.US).replace(Regex("[^a-z0-9._-]"), "_")

    private fun encodeBlueprint(bp: SciFiVisualBlueprint): JSONObject = JSONObject().apply {
        put("seedId", bp.seedId)
        put("updateKey", bp.updateKey)
        put("codename", bp.codename)
        put("tagline", bp.tagline)
        put("codeTag", bp.codeTag)
        put("primaryHex", bp.primaryHex)
        put("secondaryHex", bp.secondaryHex)
        put("tertiaryHex", bp.tertiaryHex)
        put("backdropTopHex", bp.backdropTopHex)
        put("backdropBottomHex", bp.backdropBottomHex)
        put("theme", bp.theme.name)
        put("fieldLayer", bp.fieldLayer.name)
        put("coreEmblem", bp.coreEmblem.name)
        put("hudFrame", bp.hudFrame.name)
        put("ringCount", bp.ringCount)
        put("particleCount", bp.particleCount)
        put("orbitCount", bp.orbitCount)
        put("speedMultiplier", bp.speedMultiplier.toDouble())
        put("creatorName", bp.creatorName)
        put("generatedByAi", bp.generatedByAi)
        put("createdAtMs", bp.createdAtMs)
    }

    private fun decodeBlueprint(obj: JSONObject): SciFiVisualBlueprint = SciFiVisualBlueprint(
        seedId = obj.optString("seedId", UUID.randomUUID().toString().take(6).uppercase(Locale.US)),
        updateKey = obj.optString("updateKey", "latest"),
        codename = obj.optString("codename", "NOVA PULSE"),
        tagline = obj.optString("tagline", "Adaptive futuristic update interface"),
        codeTag = obj.optString("codeTag", "GEN // LIVE"),
        primaryHex = obj.optString("primaryHex", "#00E5FF"),
        secondaryHex = obj.optString("secondaryHex", "#8B5CF6"),
        tertiaryHex = obj.optString("tertiaryHex", "#22FFB8"),
        backdropTopHex = obj.optString("backdropTopHex", "#060E1C"),
        backdropBottomHex = obj.optString("backdropBottomHex", "#0D0820"),
        theme = InstallTheme.entries.firstOrNull { it.name == obj.optString("theme") }
            ?: InstallTheme.ROCKET_MISSION,
        fieldLayer = SciFiFieldLayer.entries.firstOrNull { it.name == obj.optString("fieldLayer") }
            ?: SciFiFieldLayer.WARP_STREAKS,
        coreEmblem = SciFiCoreEmblem.entries.firstOrNull { it.name == obj.optString("coreEmblem") }
            ?: SciFiCoreEmblem.HEX_REACTOR,
        hudFrame = SciFiHudFrame.entries.firstOrNull { it.name == obj.optString("hudFrame") }
            ?: SciFiHudFrame.CORNER_BRACKETS,
        ringCount = obj.optInt("ringCount", 3).coerceIn(2, 5),
        particleCount = obj.optInt("particleCount", 20).coerceIn(10, 36),
        orbitCount = obj.optInt("orbitCount", 3).coerceIn(2, 6),
        speedMultiplier = obj.optDouble("speedMultiplier", 1.0).toFloat().coerceIn(0.65f, 1.65f),
        creatorName = obj.optString("creatorName", "vasantharaidu"),
        generatedByAi = obj.optBoolean("generatedByAi", false),
        createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
    )

    companion object {
        private const val PREFS_NAME = "studio_scifi_visual_blueprints"
        private const val KEY_SEEN_CODENAMES = "seen_codenames_v1"
        private const val KEY_GEN_COUNT = "generation_count_v1"
        private const val KEY_THEME_ROTATION_IDX = "theme_rotation_idx_v1"
        private const val MAX_SEEN = 30
    }
}

object SciFiVisualGenerator {
    private const val TIMEOUT_MS = 22_000L

    suspend fun generateWithAi(
        updateKey: String,
        releaseSummary: String,
        avoidCodenames: List<String>,
        creatorName: String,
        generationIndex: Int,
    ): Result<SciFiVisualBlueprint> = withContext(Dispatchers.IO) {
        try {
            val schema = Schema.obj(
                properties = mapOf(
                    "codename" to Schema.string(description = "Brand-new 2-word futuristic sci-fi codename in uppercase, e.g. 'ASTRAL HELIX'"),
                    "tagline" to Schema.string(description = "Short 5 to 9 word futuristic description for this update visual"),
                    "primaryHex" to Schema.string(description = "Bright vivid neon hex color like #00F0FF"),
                    "secondaryHex" to Schema.string(description = "Complementary neon hex color like #9B5CFF"),
                    "tertiaryHex" to Schema.string(description = "Third accent hex color like #22FFB8"),
                    "backdropTopHex" to Schema.string(description = "Very dark rich top hex color like #06101E"),
                    "backdropBottomHex" to Schema.string(description = "Very dark rich bottom hex color like #11061D"),
                    "theme" to Schema.string(description = "One of: ROCKET_MISSION, BATTLEFIELD, SPACE_PETROL, KITE_FLYING, MOTO_RACING, CAR_MANUFACTURING, JARVIS_CORE"),
                    "fieldLayer" to Schema.string(description = "One of: WARP_STREAKS, MATRIX_GRID, SONAR_RINGS, NEBULA_DRIFT, WAVE_SPECTRUM, STAR_LATTICE, DATA_RAIN"),
                    "coreEmblem" to Schema.string(description = "One of: HEX_REACTOR, DIAMOND_PRISM, IRIS_APERTURE, HELIX_PULSE, TURBINE_RING, PULSAR_STAR, OCTA_SHIELD"),
                    "hudFrame" to Schema.string(description = "One of: CORNER_BRACKETS, TECH_CHAMFER, DUAL_RAILS, TARGET_RETICLE"),
                    "ringCount" to Schema.integer(description = "Integer from 2 to 5"),
                    "particleCount" to Schema.integer(description = "Integer from 12 to 36"),
                    "orbitCount" to Schema.integer(description = "Integer from 2 to 6"),
                    "speedMultiplier" to Schema.double(description = "Float from 0.7 to 1.6"),
                )
            )
            val model = Firebase.ai.generativeModel(
                modelName = GeminiModelSpec.FLASH_LITE.modelId,
                generationConfig = generationConfig {
                    temperature = 1.15f
                    maxOutputTokens = 1024
                    responseMimeType = "application/json"
                    responseSchema = schema
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = ThinkingOption.MINIMAL.sdkLevel
                    }
                },
                systemInstruction = content {
                    text("You are a master UI art director creating totally unique, immersive full-screen themes for software updates (Rocket missions, battlefields, space fuel stations, cosmic kite festivals, moto racing, car manufacturing, and Jarvis AI cores). Pick a brand-new theme and glowing neon palette every time.")
                },
            )
            val seedToken = UUID.randomUUID().toString().replace("-", "").take(6).uppercase(Locale.US)
            val avoidList = avoidCodenames.take(20).joinToString(", ").ifBlank { "none yet" }
            val prompt = """
                Design a brand-new cinematic installation theme (#${generationIndex + 1}, seed $seedToken).
                Update Version / Key: $updateKey
                Update Summary: ${releaseSummary.ifBlank { "Fresh Studio Mobile release build" }}
                Concept Creator: $creatorName
                Choose a fresh theme among ROCKET_MISSION, BATTLEFIELD, SPACE_PETROL, KITE_FLYING, MOTO_RACING, CAR_MANUFACTURING, JARVIS_CORE.
                DO NOT reuse any of these codenames: $avoidList
            """.trimIndent()

            val response = withTimeout(TIMEOUT_MS) {
                model.generateContent(prompt)
            }
            val raw = response.text?.trim().orEmpty()
            if (raw.isBlank()) {
                return@withContext Result.failure(IllegalStateException("AI returned an empty sci-fi visual recipe."))
            }
            val obj = JSONObject(raw)
            val codename = obj.optString("codename", "VECTOR $seedToken")
                .trim().uppercase(Locale.US).take(24)
            val theme = InstallTheme.entries.firstOrNull {
                it.name.equals(obj.optString("theme").trim(), ignoreCase = true)
            } ?: InstallTheme.entries[Random.nextInt(InstallTheme.entries.size)]
            val fieldLayer = SciFiFieldLayer.entries.firstOrNull {
                it.name.equals(obj.optString("fieldLayer").trim(), ignoreCase = true)
            } ?: SciFiFieldLayer.entries[Random.nextInt(SciFiFieldLayer.entries.size)]
            val coreEmblem = SciFiCoreEmblem.entries.firstOrNull {
                it.name.equals(obj.optString("coreEmblem").trim(), ignoreCase = true)
            } ?: SciFiCoreEmblem.entries[Random.nextInt(SciFiCoreEmblem.entries.size)]
            val hudFrame = SciFiHudFrame.entries.firstOrNull {
                it.name.equals(obj.optString("hudFrame").trim(), ignoreCase = true)
            } ?: SciFiHudFrame.entries[Random.nextInt(SciFiHudFrame.entries.size)]

            Result.success(
                SciFiVisualBlueprint(
                    seedId = seedToken,
                    updateKey = updateKey,
                    codename = codename,
                    tagline = obj.optString("tagline", "Cinematic full-screen update experience").trim().take(72),
                    codeTag = "GEN #${generationIndex + 1} // ${updateKey.take(10).uppercase(Locale.US)}",
                    primaryHex = obj.optString("primaryHex", "#00E5FF"),
                    secondaryHex = obj.optString("secondaryHex", "#8B5CF6"),
                    tertiaryHex = obj.optString("tertiaryHex", "#22FFB8"),
                    backdropTopHex = obj.optString("backdropTopHex", "#060D1A"),
                    backdropBottomHex = obj.optString("backdropBottomHex", "#10061C"),
                    theme = theme,
                    fieldLayer = fieldLayer,
                    coreEmblem = coreEmblem,
                    hudFrame = hudFrame,
                    ringCount = obj.optInt("ringCount", 3).coerceIn(2, 5),
                    particleCount = obj.optInt("particleCount", 22).coerceIn(10, 36),
                    orbitCount = obj.optInt("orbitCount", 3).coerceIn(2, 6),
                    speedMultiplier = obj.optDouble("speedMultiplier", 1.0).toFloat().coerceIn(0.65f, 1.65f),
                    creatorName = creatorName,
                    generatedByAi = true,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI sci-fi visual generation failed", e)
            Result.failure(e)
        }
    }

    fun localSeedBlueprint(
        updateKey: String,
        creatorName: String,
        salt: Int = 0,
    ): SciFiVisualBlueprint {
        val h = abs((updateKey + ":" + salt).hashCode())
        val palettes = listOf(
            Triple("#00E5FF", "#8B5CF6", "#22FFB8") to ("#06101E" to "#0F0720"),
            Triple("#00F5A0", "#00D9F5", "#A78BFA") to ("#041413" to "#06111F"),
            Triple("#FF4D9D", "#6366F1", "#38BDF8") to ("#150618" to "#080B1C"),
            Triple("#FFB020", "#FF4D8D", "#00E5FF") to ("#160B07" to "#150714"),
            Triple("#38BDF8", "#F5C451", "#22FFB8") to ("#07101C" to "#14110A"),
        )
        val (accents, bg) = palettes[h % palettes.size]
        val theme = InstallTheme.entries[(h + salt) % InstallTheme.entries.size]
        val field = SciFiFieldLayer.entries[(h / 3) % SciFiFieldLayer.entries.size]
        val core = SciFiCoreEmblem.entries[(h / 7) % SciFiCoreEmblem.entries.size]
        val hud = SciFiHudFrame.entries[(h / 11) % SciFiHudFrame.entries.size]
        val seedId = Integer.toHexString(h).uppercase(Locale.US).take(6)
        return SciFiVisualBlueprint(
            seedId = seedId,
            updateKey = updateKey,
            codename = "${theme.name.replace("_", " ")} $seedId",
            tagline = "Immersive ${theme.title.lowercase(Locale.US)} installation simulation",
            codeTag = "SEED // ${updateKey.take(10).uppercase(Locale.US)}",
            primaryHex = accents.first,
            secondaryHex = accents.second,
            tertiaryHex = accents.third,
            backdropTopHex = bg.first,
            backdropBottomHex = bg.second,
            theme = theme,
            fieldLayer = field,
            coreEmblem = core,
            hudFrame = hud,
            ringCount = 2 + (h % 4),
            particleCount = 14 + (h % 20),
            orbitCount = 2 + (h % 5),
            speedMultiplier = 0.8f + ((h % 7) * 0.1f),
            creatorName = creatorName,
            generatedByAi = false,
        )
    }

    fun blueprintForTheme(
        theme: InstallTheme,
        updateKey: String,
        creatorName: String,
    ): SciFiVisualBlueprint {
        val (primary, secondary, tertiary, top, bottom, tagline) = when (theme) {
            InstallTheme.ROCKET_MISSION -> ThemeMeta("#FF7A18", "#38BDF8", "#FFE58F", "#030714", "#1F1B33", "Multi-stage orbital ascent with glowing thruster plumes")
            InstallTheme.BATTLEFIELD -> ThemeMeta("#F59E0B", "#4ADE80", "#EF4444", "#0E140F", "#281A10", "Tactical ridge scan with searchlights, choppers & armor")
            InstallTheme.SPACE_PETROL -> ThemeMeta("#06B6D4", "#34D399", "#E2E8F0", "#04081A", "#062933", "Zero-G astronaut refueling an orbital fuel tank")
            InstallTheme.KITE_FLYING -> ThemeMeta("#FB7185", "#FACC15", "#22C55E", "#0284C7", "#FDBA74", "Sunny sky meadow with kids flying colorful kites")
            InstallTheme.MOTO_RACING -> ThemeMeta("#EC4899", "#22D3EE", "#FBBF24", "#0C051C", "#250B38", "Synthwave highway sprint with leaning superbike")
            InstallTheme.CAR_MANUFACTURING -> ThemeMeta("#FACC15", "#38BDF8", "#FB923C", "#0B1117", "#1E1914", "Automated robotic arms welding a chassis on track")
            InstallTheme.JARVIS_CORE -> ThemeMeta("#00F0FF", "#38BDF8", "#F59E0B", "#020812", "#061A2E", "Holographic command deck with triangular arc reactor")
        }
        return SciFiVisualBlueprint(
            seedId = "${theme.ordinal + 1}X${updateKey.hashCode().let { abs(it) % 900 + 100 }}",
            updateKey = updateKey,
            codename = theme.title.uppercase(Locale.US),
            tagline = tagline,
            codeTag = "SCENE ${theme.ordinal + 1}/${InstallTheme.entries.size} · ${updateKey.take(8).uppercase(Locale.US)}",
            primaryHex = primary,
            secondaryHex = secondary,
            tertiaryHex = tertiary,
            backdropTopHex = top,
            backdropBottomHex = bottom,
            theme = theme,
            fieldLayer = SciFiFieldLayer.entries[theme.ordinal % SciFiFieldLayer.entries.size],
            coreEmblem = SciFiCoreEmblem.entries[theme.ordinal % SciFiCoreEmblem.entries.size],
            hudFrame = SciFiHudFrame.entries[theme.ordinal % SciFiHudFrame.entries.size],
            ringCount = 3,
            particleCount = 24,
            orbitCount = 3,
            speedMultiplier = 1.0f,
            creatorName = creatorName,
            generatedByAi = false,
        )
    }

    private data class ThemeMeta(
        val primary: String,
        val secondary: String,
        val tertiary: String,
        val top: String,
        val bottom: String,
        val tagline: String,
    )
}
