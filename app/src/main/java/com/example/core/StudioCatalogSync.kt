package com.example.core

import android.content.Context
import com.example.data.model.GeminiModelSpec
import com.example.data.model.ModelCategory
import com.example.data.model.ThinkingOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val PREFS_NAME = "studio_web_catalog_sync"
private const val KEY_CACHED_MODELS = "cached_synced_models_json"
private const val KEY_PENDING_MODELS = "pending_synced_models_json"
private const val KEY_CACHED_FEATURES = "cached_synced_features_json"
private const val KEY_LAST_SYNC_MS = "last_sync_epoch_ms"
private const val KEY_SOURCE_LABEL = "last_sync_source"

private const val OFFICIAL_MODELS_DOC_URL = "https://firebase.google.com/docs/ai-logic/models.md.txt"

// Never surface deprecated/shutdown models even if mentioned in docs
private val DEPRECATED_PREFIXES = listOf(
    "gemini-1.0",
    "gemini-1.5",
    "gemini-2.0",
    "gemini-2.5",
    "gemini-pro",
    "gemini-3.1-flash-image",
    "text-bison",
)

private val MODEL_ID_REGEX = Regex("""\bgemini-[0-9]+(?:\.[0-9]+)?-[a-z0-9-]+(?:\.[0-9]+)?\b""")

data class StudioFeatureFlag(
    val id: String,
    val title: String,
    val description: String,
    val status: String = "LIVE", // "LIVE", "NEW", "BETA", "UPCOMING"
    val isAvailableInMobile: Boolean = true,
)

data class WebCatalogSyncState(
    val syncedModels: List<GeminiModelSpec> = emptyList(),
    val pendingApprovalModels: List<GeminiModelSpec> = emptyList(),
    val webFeatures: List<StudioFeatureFlag> = StudioCatalogSync.defaultFeatureFlags(),
    val lastSyncedEpochMs: Long = 0L,
    val sourceLabel: String = "Built-in latest",
    val isSyncing: Boolean = false,
    val lastCheckNote: String? = null,
    val lastError: String? = null,
)

/**
 * Keeps Studio Mobile aligned with web AI Studio / Firebase AI Logic releases.
 * Self-checks either a user's `studio-catalog.json` (when linked) or the official
 * Firebase AI Logic models feed. Newly discovered models are staged in
 * [WebCatalogSyncState.pendingApprovalModels] and ONLY enabled after explicit user approval.
 */
object StudioCatalogSync {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun defaultFeatureFlags(): List<StudioFeatureFlag> = listOf(
        StudioFeatureFlag("search_grounding", "Google Search Grounding", "Live web answers with clickable source citations", "LIVE", true),
        StudioFeatureFlag("url_context", "URL Context", "Paste any webpage URL for Gemini to read directly", "LIVE", true),
        StudioFeatureFlag("code_execution", "Code Execution", "Run Python server-side inside the chat stream", "LIVE", true),
        StudioFeatureFlag("nano_banana", "Image Studio (Nano Banana)", "Generate & edit 1K/2K/4K images from prompts", "NEW", true),
        StudioFeatureFlag("structured_json", "Structured JSON Schema", "Strict typed output builder with live schema fields", "LIVE", true),
        StudioFeatureFlag("model_compare", "Side-by-Side Compare", "Run two models on the same prompt and pick winner", "NEW", true),
        StudioFeatureFlag("get_code", "Get Code Exporter", "1-tap Kotlin, cURL, Python & JS snippets", "NEW", true),
        StudioFeatureFlag("voice_dictation", "Voice-to-Prompt", "Hands-free mobile dictation in the composer", "LIVE", true),
        StudioFeatureFlag("token_counter", "Live Token Counter", "Real-time input token estimate & actual usage stats", "LIVE", true),
    )

    fun loadCached(context: Context): WebCatalogSyncState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val approved = parseStoredModels(prefs.getString(KEY_CACHED_MODELS, null).orEmpty())
        val pending = parseStoredModels(prefs.getString(KEY_PENDING_MODELS, null).orEmpty())
        val features = parseStoredFeatures(prefs.getString(KEY_CACHED_FEATURES, null).orEmpty())
            .ifEmpty { defaultFeatureFlags() }
        return WebCatalogSyncState(
            syncedModels = approved,
            pendingApprovalModels = pending,
            webFeatures = features,
            lastSyncedEpochMs = prefs.getLong(KEY_LAST_SYNC_MS, 0L),
            sourceLabel = prefs.getString(KEY_SOURCE_LABEL, "Built-in latest") ?: "Built-in latest",
        )
    }

    private fun serializeModels(list: List<GeminiModelSpec>): String {
        val arr = JSONArray()
        list.forEach { spec ->
            arr.put(
                JSONObject().apply {
                    put("modelId", spec.modelId)
                    put("displayName", spec.displayName)
                    put("shortBadge", spec.shortBadge)
                    put("tagline", spec.tagline)
                    put("category", spec.category.name)
                    put("latencyTier", spec.latencyTier)
                    put("isSyncedFromWeb", true)
                }
            )
        }
        return arr.toString()
    }

    fun saveCached(context: Context, state: WebCatalogSyncState) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val featArr = JSONArray()
        state.webFeatures.forEach { feat ->
            featArr.put(
                JSONObject().apply {
                    put("id", feat.id)
                    put("title", feat.title)
                    put("description", feat.description)
                    put("status", feat.status)
                    put("isAvailableInMobile", feat.isAvailableInMobile)
                }
            )
        }
        prefs.edit()
            .putString(KEY_CACHED_MODELS, serializeModels(state.syncedModels))
            .putString(KEY_PENDING_MODELS, serializeModels(state.pendingApprovalModels))
            .putString(KEY_CACHED_FEATURES, featArr.toString())
            .putLong(KEY_LAST_SYNC_MS, state.lastSyncedEpochMs)
            .putString(KEY_SOURCE_LABEL, state.sourceLabel)
            .apply()
    }

    suspend fun syncFromWeb(
        context: Context,
        currentState: WebCatalogSyncState,
        customCatalogUrl: String? = null,
    ): Result<WebCatalogSyncState> = withContext(Dispatchers.IO) {
        try {
            val approvedIds = (GeminiModelSpec.AVAILABLE_MODELS + currentState.syncedModels).map { it.modelId }.toSet()

            // 1. If a custom studio-catalog.json URL exists (e.g. from linked GitHub repo), try it first
            if (!customCatalogUrl.isNullOrBlank()) {
                val customResult = fetchJsonCatalog(customCatalogUrl)
                if (customResult != null) {
                    val newOnly = customResult.syncedModels.filterNot { it.modelId in approvedIds }
                    val staged = currentState.copy(
                        pendingApprovalModels = newOnly,
                        webFeatures = customResult.webFeatures,
                        lastSyncedEpochMs = System.currentTimeMillis(),
                        sourceLabel = customResult.sourceLabel,
                        isSyncing = false,
                        lastCheckNote = if (newOnly.isNotEmpty()) {
                            "Self-check found ${newOnly.size} new model(s) waiting for your approval."
                        } else {
                            "You are already up to date with ${customResult.sourceLabel}."
                        },
                        lastError = null,
                    )
                    saveCached(context, staged)
                    return@withContext Result.success(staged)
                }
            }

            // 2. Otherwise self-check live against official Firebase AI Logic models feed
            val request = Request.Builder()
                .url(OFFICIAL_MODELS_DOC_URL)
                .header("Accept", "text/plain")
                .build()
            val body = httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Catalog check returned HTTP ${resp.code}. Try again shortly.")
                    )
                }
                resp.body?.string().orEmpty()
            }

            val discoveredNew = MODEL_ID_REGEX.findAll(body)
                .map { it.value.trim().lowercase() }
                .distinct()
                .filterNot { id -> id in approvedIds }
                .filterNot { id -> DEPRECATED_PREFIXES.any { id.startsWith(it) } }
                .filterNot { id -> id.contains("embedding") || id.contains("tts") || id.contains("live") || id.contains("imagen") || id.contains("veo") }
                .take(12)
                .map { id -> buildSpecFromId(id) }
                .toList()

            val staged = currentState.copy(
                pendingApprovalModels = discoveredNew,
                webFeatures = defaultFeatureFlags(),
                lastSyncedEpochMs = System.currentTimeMillis(),
                sourceLabel = "Firebase AI Logic feed",
                isSyncing = false,
                lastCheckNote = if (discoveredNew.isNotEmpty()) {
                    "Self-check found ${discoveredNew.size} new model(s) waiting for your approval."
                } else {
                    "Self-check complete — all latest models are already active."
                },
                lastError = null,
            )
            saveCached(context, staged)
            Result.success(staged)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun approvePending(context: Context, currentState: WebCatalogSyncState): WebCatalogSyncState {
        val merged = (currentState.syncedModels + currentState.pendingApprovalModels)
            .distinctBy { it.modelId }
        val updated = currentState.copy(
            syncedModels = merged,
            pendingApprovalModels = emptyList(),
            lastCheckNote = "Approved & activated ${currentState.pendingApprovalModels.size} new model(s).",
        )
        saveCached(context, updated)
        return updated
    }

    fun dismissPending(context: Context, currentState: WebCatalogSyncState): WebCatalogSyncState {
        val updated = currentState.copy(
            pendingApprovalModels = emptyList(),
            lastCheckNote = "Skipped pending web updates. Your active models were not changed.",
        )
        saveCached(context, updated)
        return updated
    }

    private fun fetchJsonCatalog(url: String): WebCatalogSyncState? {
        return try {
            val req = Request.Builder().url(url).build()
            val text = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string().orEmpty()
            }
            if (text.isBlank()) return null
            val root = JSONObject(text)
            val models = parseStoredModels(root.optJSONArray("models")?.toString().orEmpty())
                .filterNot { spec -> DEPRECATED_PREFIXES.any { spec.modelId.startsWith(it) } }
            val features = parseStoredFeatures(root.optJSONArray("features")?.toString().orEmpty())
                .ifEmpty { defaultFeatureFlags() }
            WebCatalogSyncState(
                syncedModels = models,
                webFeatures = features,
                sourceLabel = root.optString("source", "GitHub studio-catalog.json"),
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun buildSpecFromId(modelId: String): GeminiModelSpec {
        val isImage = modelId.contains("image") || modelId.contains("banana")
        val pretty = modelId.split("-")
            .joinToString(" ") { part ->
                part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
        val short = pretty.removePrefix("Gemini ").take(16)
        return GeminiModelSpec(
            modelId = modelId,
            displayName = pretty,
            shortBadge = short,
            tagline = if (isImage) {
                "Auto-synced image model from web AI Studio catalog."
            } else {
                "Auto-synced latest Gemini model from web AI Studio catalog."
            },
            supportedThinkingLevels = if (isImage) {
                listOf(ThinkingOption.MINIMAL, ThinkingOption.MEDIUM, ThinkingOption.HIGH)
            } else {
                listOf(ThinkingOption.LOW, ThinkingOption.MEDIUM, ThinkingOption.HIGH)
            },
            defaultThinkingLevel = if (isImage) ThinkingOption.MEDIUM else ThinkingOption.LOW,
            maxContextHint = "Synced",
            latencyTier = if (modelId.contains("lite")) "Fast" else "Latest",
            category = if (isImage) ModelCategory.IMAGE_GEN else ModelCategory.GENERAL,
            isSyncedFromWeb = true,
        )
    }

    private fun parseStoredModels(raw: String): List<GeminiModelSpec> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("modelId").trim()
                    if (id.isBlank()) continue
                    if (DEPRECATED_PREFIXES.any { id.startsWith(it) }) continue
                    val cat = runCatching { ModelCategory.valueOf(obj.optString("category")) }
                        .getOrDefault(if (id.contains("image") || id.contains("banana")) ModelCategory.IMAGE_GEN else ModelCategory.GENERAL)
                    add(
                        GeminiModelSpec(
                            modelId = id,
                            displayName = obj.optString("displayName").ifBlank { buildSpecFromId(id).displayName },
                            shortBadge = obj.optString("shortBadge").ifBlank { buildSpecFromId(id).shortBadge },
                            tagline = obj.optString("tagline").ifBlank { "Auto-synced from web AI Studio." },
                            supportedThinkingLevels = if (cat == ModelCategory.IMAGE_GEN) {
                                listOf(ThinkingOption.MINIMAL, ThinkingOption.MEDIUM, ThinkingOption.HIGH)
                            } else {
                                listOf(ThinkingOption.LOW, ThinkingOption.MEDIUM, ThinkingOption.HIGH)
                            },
                            defaultThinkingLevel = if (cat == ModelCategory.IMAGE_GEN) ThinkingOption.MEDIUM else ThinkingOption.LOW,
                            maxContextHint = "Synced",
                            latencyTier = obj.optString("latencyTier").ifBlank { "Latest" },
                            category = cat,
                            isSyncedFromWeb = true,
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseStoredFeatures(raw: String): List<StudioFeatureFlag> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val title = obj.optString("title").trim()
                    if (id.isBlank() || title.isBlank()) continue
                    add(
                        StudioFeatureFlag(
                            id = id,
                            title = title,
                            description = obj.optString("description"),
                            status = obj.optString("status", "LIVE"),
                            isAvailableInMobile = obj.optBoolean("isAvailableInMobile", true),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
