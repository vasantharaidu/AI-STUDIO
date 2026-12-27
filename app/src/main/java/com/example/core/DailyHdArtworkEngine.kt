package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import kotlin.math.abs

private const val TAG = "DailyHdArtworkEngine"
private const val IMAGE_MODEL_NAME = "gemini-nano-banana-2.1"
private const val IMAGE_TIMEOUT_MS = 60_000L
private const val CACHE_DIR_NAME = "daily_hd_themes"
private const val MAX_CACHED_IMAGES = 12
private const val PREFS_NAME = "daily_hd_artwork_v1"
private const val KEY_LATEST_FILE = "latest_hd_file"
private const val KEY_LATEST_DAY = "latest_hd_day"

/**
 * Atmospheric overlay style synced with each day's HD photograph to create
 * a live, looping video-like feel without stamping flat vector symbols over it.
 */
enum class VideoAtmosphereMood {
    STARLIGHT,
    EMBERS,
    RAIN_STREAKS,
    SNOWFALL,
    GOLDEN_MOTES,
    AURORA_RAYS,
}

data class DailyScenePrompt(
    val id: String,
    val dayOfYear: Int,
    val title: String,
    val subtitle: String,
    val badgeLabel: String,
    val atmosphere: VideoAtmosphereMood,
    val prompt: String,
    val isSpecialDate: Boolean = false,
)

sealed interface DailyArtworkUiState {
    data object Idle : DailyArtworkUiState
    data class Generating(val prompt: DailyScenePrompt) : DailyArtworkUiState
    data class Ready(val file: File, val prompt: DailyScenePrompt) : DailyArtworkUiState
    data class Error(val message: String, val prompt: DailyScenePrompt) : DailyArtworkUiState
}

private data class SceneSubject(
    val shortTitle: String,
    val visualDesc: String,
    val mood: VideoAtmosphereMood,
)

private val DAILY_SUBJECTS = listOf(
    SceneSubject("Orbital Elevator", "a towering orbital space elevator stretching from a sunlit cloud sea into deep indigo stars", VideoAtmosphereMood.STARLIGHT),
    SceneSubject("Bioluminescent Reef", "a surreal glowing coral reef beneath glassy turquoise ocean waves with shimmering light shafts", VideoAtmosphereMood.GOLDEN_MOTES),
    SceneSubject("Kyoto Lantern Rain", "a quiet cobblestone alley in Kyoto glowing with warm paper lanterns reflected in glistening rain puddles", VideoAtmosphereMood.RAIN_STREAKS),
    SceneSubject("Aurora Fjord", "a mirror-calm Icelandic fjord reflecting ribbons of emerald and violet northern lights over snowy peaks", VideoAtmosphereMood.AURORA_RAYS),
    SceneSubject("Sahara Observatory", "a futuristic glass astronomical observatory atop sweeping golden sand dunes under the Milky Way", VideoAtmosphereMood.STARLIGHT),
    SceneSubject("Himalayan Dawn", "a breathtaking Himalayan ridge above a rolling sea of clouds kissed by blazing amber sunrise rays", VideoAtmosphereMood.GOLDEN_MOTES),
    SceneSubject("Cyber Monorail", "a sleek illuminated elevated train gliding through a misty futuristic megacity skyline at blue hour", VideoAtmosphereMood.RAIN_STREAKS),
    SceneSubject("Solar Sail Launch", "a golden solar sail spacecraft unfurling dramatically above Earth's glowing blue curved horizon", VideoAtmosphereMood.STARLIGHT),
    SceneSubject("Volcanic Lightning", "dramatic volcanic ash clouds illuminated by electric cyan lightning and glowing rivers of magma at dusk", VideoAtmosphereMood.EMBERS),
    SceneSubject("Misty Viaduct", "a grand stone arch railway viaduct emerging from drifting silver highland fog at golden hour", VideoAtmosphereMood.SNOWFALL),
    SceneSubject("Bamboo Firefly Grove", "towering emerald bamboo stalks bathed in soft moonlight with hundreds of glowing amber fireflies", VideoAtmosphereMood.GOLDEN_MOTES),
    SceneSubject("Mars Canyon Dawn", "a towering Martian red-rock canyon with subtle blue dawn haze and a distant glowing outpost habitat", VideoAtmosphereMood.GOLDEN_MOTES),
    SceneSubject("Venice Moonrise", "a serene moonlit canal in Venice reflecting warm golden palazzo windows on rippling midnight water", VideoAtmosphereMood.STARLIGHT),
    SceneSubject("Floating Sky Library", "an awe-inspiring terraced glass conservatory floating peacefully above billowing sunlit cumulus clouds", VideoAtmosphereMood.GOLDEN_MOTES),
    SceneSubject("Arctic Glass Dome", "a warm glowing geodesic research dome nestled on glistening polar ice beneath shimmering auroras", VideoAtmosphereMood.AURORA_RAYS),
    SceneSubject("Monsoon Coastal Train", "a sweeping railway line hugging emerald tropical cliffs beside crashing turquoise ocean spray and dramatic clouds", VideoAtmosphereMood.RAIN_STREAKS),
    SceneSubject("Crystal Cavern", "a colossal subterranean cavern filled with translucent amethyst and sapphire crystals beside an underground mirror lake", VideoAtmosphereMood.STARLIGHT),
    SceneSubject("Balloon Valley Sunrise", "dozens of glowing hot air balloons drifting gracefully over misty ochre sandstone spires at sunrise", VideoAtmosphereMood.GOLDEN_MOTES),
    SceneSubject("Storm Lighthouse", "a historic cliffside lighthouse beam slicing dramatically through swirling indigo sea mist and glowing waves", VideoAtmosphereMood.RAIN_STREAKS),
    SceneSubject("Glacier Ice Tunnel", "a luminous cathedral-like blue glacial ice cave glowing with diffused arctic sunlight from above", VideoAtmosphereMood.SNOWFALL),
    SceneSubject("Temple Golden Hour", "intricately carved ancient stone temple spires emerging from drifting golden morning mist in tropical hills", VideoAtmosphereMood.GOLDEN_MOTES),
    SceneSubject("Orbital Ring Sunrise", "a magnificent curved orbital station interior window looking out over Earth's glowing sunrise limb", VideoAtmosphereMood.STARLIGHT),
    SceneSubject("Neon Night Harbor", "sleek reflections of cyan and coral harbor lights rippling across dark midnight ocean water under light rain", VideoAtmosphereMood.RAIN_STREAKS),
    SceneSubject("Alpine Mirror Lake", "jagged snow-dusted alpine peaks reflected perfectly in a tranquil turquoise mountain lake at twilight", VideoAtmosphereMood.SNOWFALL),
    SceneSubject("Sakura Express", "delicate cherry blossom petals drifting past a sunlit hillside railway overlooking misty distant mountains", VideoAtmosphereMood.GOLDEN_MOTES),
    SceneSubject("Desert Meteor Shower", "ancient sandstone arches framing a blazing meteor shower streaking diagonally across a velvety night sky", VideoAtmosphereMood.STARLIGHT),
    SceneSubject("Rainforest Canopy Mist", "towering emerald rainforest trees pierced by dramatic golden god-rays rising through humid silver mist", VideoAtmosphereMood.GOLDEN_MOTES),
    SceneSubject("High-Speed Coastal Bridge", "a sweeping cable-stayed sea bridge illuminated in warm amber and cool cyan curving into twilight ocean mist", VideoAtmosphereMood.AURORA_RAYS),
)

private val LIGHTING_STYLES = listOf(
    "volumetric golden hour backlighting with dramatic rim light",
    "deep twilight blue hour with radiant warm highlights",
    "ethereal silver moonlight and shimmering atmospheric mist",
    "rich amber-and-teal cinema color grading with soft lens bloom",
    "crisp high-altitude sunrise with fiery coral cloud edges",
    "moody anamorphic night lighting with glowing atmospheric haze",
    "dreamy pastel dawn mist with delicate diffused sunlight",
    "high-contrast cosmic chiaroscuro with luminous nebula glow",
)

private val CAMERA_LENSES = listOf(
    "ultra-sharp vertical 9:16 IMAX aerial drone framing",
    "wide cinematic 24mm anamorphic depth-of-field composition",
    "sweeping vertical low-angle hero perspective looking upward",
    "intimate atmospheric telephoto compression with silky bokeh",
    "grand vista matte-painting framing with open sky for clean HUD space",
    "breathtaking hyper-detailed architectural symmetry shot",
)

private fun specialDatePrompt(dayOfYear: Int): DailyScenePrompt? = when (dayOfYear) {
    1 -> DailyScenePrompt(
        id = "special_new_year",
        dayOfYear = dayOfYear,
        title = "New Year Horizon",
        subtitle = "Midnight skyline bursting with warm golden fireworks",
        badgeLabel = "NEW YEAR",
        atmosphere = VideoAtmosphereMood.EMBERS,
        isSpecialDate = true,
        prompt = hdPromptWrap("breathtaking fireworks reflecting over a glittering midnight harbor skyline welcoming the new year, warm gold and electric sapphire reflections, open dark sky at top and bottom"),
    )
    14, 15 -> DailyScenePrompt(
        id = "special_pongal_$dayOfYear",
        dayOfYear = dayOfYear,
        title = "Pongal & Sankranti Skies",
        subtitle = "Golden harvest morning filled with vibrant soaring kites",
        badgeLabel = "FESTIVAL",
        atmosphere = VideoAtmosphereMood.GOLDEN_MOTES,
        isSpecialDate = true,
        prompt = hdPromptWrap("hundreds of colorful handcrafted paper kites soaring over golden sunlit terraced rooftops at Makara Sankranti sunrise in South India, warm amber festival glow, sweeping vertical sky"),
    )
    26 -> DailyScenePrompt(
        id = "special_republic_day",
        dayOfYear = dayOfYear,
        title = "Republic Day Dawn",
        subtitle = "Saffron, white, and emerald skies over monumental arches",
        badgeLabel = "HISTORIC",
        atmosphere = VideoAtmosphereMood.GOLDEN_MOTES,
        isSpecialDate = true,
        prompt = hdPromptWrap("majestic sunrise jets painting saffron, white, and emerald smoke trails high above grand sandstone arches draped in golden morning mist, inspirational patriotic vertical composition"),
    )
    73 -> DailyScenePrompt(
        id = "special_holi",
        dayOfYear = dayOfYear,
        title = "Holi Color Clouds",
        subtitle = "Luminous clouds of magenta, gold, and cyan floating in sunlight",
        badgeLabel = "FESTIVAL",
        atmosphere = VideoAtmosphereMood.GOLDEN_MOTES,
        isSpecialDate = true,
        prompt = hdPromptWrap("dreamy slow-motion plumes of vibrant magenta, saffron, violet, and cyan festival powder suspended in backlit golden sunlight against a serene dark sky backdrop"),
    )
    102 -> DailyScenePrompt(
        id = "special_cosmonautics",
        dayOfYear = dayOfYear,
        title = "First Human in Space",
        subtitle = "Orbital sunrise curving across deep cobalt space",
        badgeLabel = "HISTORIC",
        atmosphere = VideoAtmosphereMood.STARLIGHT,
        isSpecialDate = true,
        prompt = hdPromptWrap("a lone vintage-inspired orbital capsule silhouetted against a breathtaking blazing blue sunrise along Earth's curved atmosphere, ultra-sharp space photography"),
    )
    104 -> DailyScenePrompt(
        id = "special_tamil_new_year",
        dayOfYear = dayOfYear,
        title = "Puthandu Golden Morning",
        subtitle = "Brass lamps, jasmine, and sunlit temple towers at dawn",
        badgeLabel = "FESTIVAL",
        atmosphere = VideoAtmosphereMood.GOLDEN_MOTES,
        isSpecialDate = true,
        prompt = hdPromptWrap("radiant South Indian temple towers bathed in golden sunrise mist above a courtyard glowing with warm brass oil lamps and delicate drifting jasmine petals"),
    )
    112 -> DailyScenePrompt(
        id = "special_earth_day",
        dayOfYear = dayOfYear,
        title = "Blue Marble Earth",
        subtitle = "Verdant swirling clouds and glowing sapphire oceans from orbit",
        badgeLabel = "EARTH DAY",
        atmosphere = VideoAtmosphereMood.AURORA_RAYS,
        isSpecialDate = true,
        prompt = hdPromptWrap("hyper-detailed view of planet Earth from low orbit with glowing emerald auroras dancing around swirling pearlescent cloud bands over deep sapphire oceans"),
    )
    201 -> DailyScenePrompt(
        id = "special_apollo_11",
        dayOfYear = dayOfYear,
        title = "Apollo 11 Tranquility",
        subtitle = "Earthrise glowing above silver lunar craters",
        badgeLabel = "HISTORIC",
        atmosphere = VideoAtmosphereMood.STARLIGHT,
        isSpecialDate = true,
        prompt = hdPromptWrap("crisp silver lunar horizon littered with long dramatic shadows as a luminous blue-and-white Earth rises silently into velvet black star-filled space"),
    )
    227 -> DailyScenePrompt(
        id = "special_independence_day",
        dayOfYear = dayOfYear,
        title = "Independence Sky",
        subtitle = "Warm saffron and emerald twilight clouds over calm waters",
        badgeLabel = "HISTORIC",
        atmosphere = VideoAtmosphereMood.GOLDEN_MOTES,
        isSpecialDate = true,
        prompt = hdPromptWrap("sweeping dramatic twilight sky glowing subtly with warm saffron, pearlescent cloud white, and deep emerald horizon reflections over a serene river skyline"),
    )
    235 -> DailyScenePrompt(
        id = "special_chandrayaan_3",
        dayOfYear = dayOfYear,
        title = "Chandrayaan-3 South Pole",
        subtitle = "Lunar lander gleaming on sunlit polar ridges",
        badgeLabel = "HISTORIC",
        atmosphere = VideoAtmosphereMood.STARLIGHT,
        isSpecialDate = true,
        prompt = hdPromptWrap("photorealistic lunar south pole terrain bathed in grazing golden sunlight with a sleek gleaming robotic lander casting crisp shadows toward distant deep space"),
    )
    305 -> DailyScenePrompt(
        id = "special_diwali",
        dayOfYear = dayOfYear,
        title = "Diwali Sea of Lights",
        subtitle = "Thousands of warm golden diyas & floating sky lanterns",
        badgeLabel = "FESTIVAL",
        atmosphere = VideoAtmosphereMood.EMBERS,
        isSpecialDate = true,
        prompt = hdPromptWrap("magical twilight lakeside palace glowing with thousands of warm golden earthen diyas reflected in calm dark water while glowing paper lanterns drift skyward"),
    )
    359 -> DailyScenePrompt(
        id = "special_christmas",
        dayOfYear = dayOfYear,
        title = "Alpine Winter Glow",
        subtitle = "Soft falling snow over glowing timber chalets at twilight",
        badgeLabel = "FESTIVAL",
        atmosphere = VideoAtmosphereMood.SNOWFALL,
        isSpecialDate = true,
        prompt = hdPromptWrap("serene snow-blanketed alpine valley at blue twilight with warm golden cabin lights twinkling through gently falling snow beneath majestic star-lit pines"),
    )
    else -> null
}

private fun hdPromptWrap(sceneDescription: String): String =
    "Ultra-high-definition photorealistic vertical 9:16 cinema film still of $sceneDescription. " +
        "Rich atmospheric depth, natural volumetric light, razor-sharp detail, clean darker edges at top and bottom for UI readability, " +
        "NO text, NO letters, NO logos, NO watermarks, NO UI elements, NO cartoon vector symbols."

/**
 * Deterministic 365-day HD scene engine producing a unique visual concept for every day of the year (1..366).
 * Generates real 9:16 HD artwork on-demand via Firebase AI Logic (`gemini-nano-banana-2.1`) and caches it locally
 * so the APK stays safely under 35 MB while delivering true HD visuals every day.
 */
object DailyHdArtworkEngine {

    private val imageModel by lazy {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(AspectRatio.PORTRAIT_9x16)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL_NAME,
            generationConfig = config,
        )
    }

    fun todayDayOfYear(): Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)

    fun resolveDailyPrompt(dayOfYear: Int): DailyScenePrompt {
        val safeDay = ((dayOfYear - 1) % 366 + 366) % 366 + 1
        specialDatePrompt(safeDay)?.let { return it }

        val h = abs((safeDay * 2654435761L) xor ((safeDay * 7919L) shl 7))
        val subject = DAILY_SUBJECTS[(safeDay + (h % DAILY_SUBJECTS.size).toInt()) % DAILY_SUBJECTS.size]
        val lighting = LIGHTING_STYLES[(safeDay * 5 + ((h / 11L) % LIGHTING_STYLES.size).toInt()) % LIGHTING_STYLES.size]
        val lens = CAMERA_LENSES[(safeDay * 3 + ((h / 23L) % CAMERA_LENSES.size).toInt()) % CAMERA_LENSES.size]
        val id = "d${safeDay}_${subject.shortTitle.lowercase().replace(" ", "_")}_${(h % 997L)}"

        return DailyScenePrompt(
            id = id,
            dayOfYear = safeDay,
            title = subject.shortTitle,
            subtitle = "Day $safeDay/365 · Unique HD cinema theme",
            badgeLabel = "DAY $safeDay/365",
            atmosphere = subject.mood,
            prompt = hdPromptWrap("${subject.visualDesc}, $lighting, $lens"),
        )
    }

    private fun cacheDir(context: Context): File =
        File(context.applicationContext.filesDir, CACHE_DIR_NAME).apply {
            runCatching { mkdirs() }
        }

    private fun fileForPrompt(context: Context, prompt: DailyScenePrompt): File =
        File(cacheDir(context), "${prompt.id}.jpg")

    fun getCachedFile(context: Context, prompt: DailyScenePrompt): File? = runCatching {
        val f = fileForPrompt(context, prompt)
        f.takeIf { it.exists() && it.length() > 8_000L }
    }.getOrNull()

    /**
     * Returns today's cached HD scene if already generated, or the most recent cached daily HD scene
     * so cold starts always display crisp full-bleed HD photography instantaneously.
     */
    fun getCachedFileForToday(context: Context): File? = runCatching {
        val today = resolveDailyPrompt(todayDayOfYear())
        getCachedFile(context, today)
    }.getOrNull()

    fun getLatestCachedFile(context: Context): File? = runCatching {
        getCachedFileForToday(context)?.let { return@runCatching it }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedPath = prefs.getString(KEY_LATEST_FILE, null)
        if (!savedPath.isNullOrBlank()) {
            val f = File(savedPath)
            if (f.exists() && f.length() > 8_000L) return@runCatching f
        }
        cacheDir(context).listFiles()
            ?.filter { it.isFile && it.extension == "jpg" && it.length() > 8_000L }
            ?.maxByOrNull { it.lastModified() }
    }.getOrNull()

    fun cachedCount(context: Context): Int = runCatching {
        cacheDir(context).listFiles()?.count { it.isFile && it.extension == "jpg" && it.length() > 8_000L } ?: 0
    }.getOrDefault(0)

    suspend fun generateAndCache(
        context: Context,
        prompt: DailyScenePrompt,
        forceRegenerate: Boolean = false,
    ): Result<File> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val targetFile = fileForPrompt(appContext, prompt)
        if (!forceRegenerate && targetFile.exists() && targetFile.length() > 8_000L) {
            return@withContext Result.success(targetFile)
        }
        try {
            val response = withTimeout(IMAGE_TIMEOUT_MS) {
                imageModel.generateContent(prompt.prompt)
            }
            val bitmap = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
                ?: return@withContext Result.failure(
                    IllegalStateException("No HD image returned. Ensure Firebase AI Logic is on the Blaze plan and try again.")
                )

            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }

            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LATEST_FILE, targetFile.absolutePath)
                .putInt(KEY_LATEST_DAY, prompt.dayOfYear)
                .apply()

            pruneOldCache(appContext, keepFile = targetFile)
            Result.success(targetFile)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "HD scene generation timed out for day ${prompt.dayOfYear}", e)
            Result.failure(IllegalStateException("HD image generation timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "HD scene generation failed for day ${prompt.dayOfYear}", e)
            Result.failure(e)
        }
    }

    private fun pruneOldCache(context: Context, keepFile: File) {
        val files = cacheDir(context).listFiles()
            ?.filter { it.isFile && it.extension == "jpg" }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        files.drop(MAX_CACHED_IMAGES).forEach { old ->
            if (old.absolutePath != keepFile.absolutePath) {
                old.delete()
            }
        }
    }
}
