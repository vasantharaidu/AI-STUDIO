package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.data.model.GeminiModelSpec
import com.example.data.model.JsonSchemaField
import com.example.data.model.OutputMode
import com.example.data.model.SchemaFieldType
import com.example.data.model.ThinkingOption
import com.example.ui.state.CoachSuggestion
import com.google.firebase.Firebase
import org.json.JSONObject
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import kotlin.math.max

private const val TAG = "GeminiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_DIMENSION = 1280

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GenerationParams(
    val modelSpec: GeminiModelSpec = GeminiModelSpec.DEFAULT,
    val thinkingOption: ThinkingOption = GeminiModelSpec.DEFAULT.defaultThinkingLevel,
    val systemInstruction: String = "",
    val temperature: Float = 0.7f,
    val topP: Float = 0.95f,
    val maxOutputTokens: Int = 4096,
    val outputMode: OutputMode = OutputMode.TEXT,
    val schemaFields: List<JsonSchemaField> = emptyList(),
)

data class ChatTurnInput(
    val role: String, // "user" or "model"
    val text: String,
)

sealed interface StreamChunkEvent {
    data class Delta(val text: String, val activeModelId: String) : StreamChunkEvent
    data class FallbackNotice(val fromModelId: String, val toModelId: String) : StreamChunkEvent
    data class Done(val fullText: String, val modelIdUsed: String, val latencyMs: Long) : StreamChunkEvent
}

class GeminiRepository {
    private val modelCache = mutableMapOf<String, GenerativeModel>()

    private fun safeThinkingLevel(modelSpec: GeminiModelSpec, requested: ThinkingOption): ThinkingLevel {
        return if (requested in modelSpec.supportedThinkingLevels) {
            requested.sdkLevel
        } else {
            modelSpec.defaultThinkingLevel.sdkLevel
        }
    }

    private fun buildSchema(fields: List<JsonSchemaField>): Schema? {
        val validFields = fields.filter { it.name.trim().isNotEmpty() }
        if (validFields.isEmpty()) return null
        val properties = linkedMapOf<String, Schema>()
        val optional = mutableListOf<String>()
        for (field in validFields) {
            val key = field.name.trim()
            val desc = field.description.trim().ifBlank { null }
            properties[key] = when (field.type) {
                SchemaFieldType.STRING -> Schema.string(description = desc)
                SchemaFieldType.INTEGER -> Schema.integer(description = desc)
                SchemaFieldType.DOUBLE -> Schema.double(description = desc)
                SchemaFieldType.BOOLEAN -> Schema.boolean(description = desc)
                SchemaFieldType.STRING_LIST -> Schema.array(items = Schema.string(), description = desc)
            }
            if (!field.required) {
                optional.add(key)
            }
        }
        return Schema.obj(properties = properties, optionalProperties = optional)
    }

    private fun getOrCreateModel(
        modelSpec: GeminiModelSpec,
        thinkingOption: ThinkingOption,
        params: GenerationParams,
    ): GenerativeModel {
        val effectiveThinking = if (thinkingOption in modelSpec.supportedThinkingLevels) {
            thinkingOption
        } else {
            modelSpec.defaultThinkingLevel
        }
        val safeLevel = effectiveThinking.sdkLevel
        val schemaKey = if (params.outputMode == OutputMode.JSON) {
            params.schemaFields.joinToString("|") { "${it.name}:${it.type.name}:${it.required}:${it.description}" }
        } else {
            "TEXT"
        }
        val cacheKey = listOf(
            modelSpec.modelId,
            effectiveThinking.wireName,
            params.temperature,
            params.topP,
            params.maxOutputTokens,
            params.outputMode.name,
            params.systemInstruction.hashCode(),
            schemaKey.hashCode(),
        ).joinToString("::")

        return synchronized(modelCache) {
            modelCache.getOrPut(cacheKey) {
                val sysText = params.systemInstruction.trim()
                val sysContent: Content? = if (sysText.isNotEmpty()) {
                    content { text(sysText) }
                } else {
                    null
                }
                val jsonSchema = if (params.outputMode == OutputMode.JSON) {
                    buildSchema(params.schemaFields)
                } else {
                    null
                }
                val effectiveMaxTokens = if (params.outputMode == OutputMode.JSON) {
                    params.maxOutputTokens.coerceAtLeast(4096)
                } else {
                    params.maxOutputTokens.coerceIn(256, 8192)
                }
                Firebase.ai.generativeModel(
                    modelName = modelSpec.modelId,
                    generationConfig = generationConfig {
                        temperature = params.temperature.coerceIn(0f, 2f)
                        topP = params.topP.coerceIn(0.1f, 1f)
                        maxOutputTokens = effectiveMaxTokens
                        if (params.outputMode == OutputMode.JSON) {
                            responseMimeType = "application/json"
                            if (jsonSchema != null) {
                                responseSchema = jsonSchema
                            }
                        }
                        thinkingConfig = thinkingConfig {
                            thinkingLevel = safeLevel
                        }
                    },
                    systemInstruction = sysContent,
                )
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    fun streamReply(
        history: List<ChatTurnInput>,
        promptText: String,
        attachedBitmaps: List<Bitmap>,
        params: GenerationParams,
    ): Flow<StreamChunkEvent> = flow {
        val startTime = System.currentTimeMillis()
        val primarySpec = params.modelSpec
        val fallbackSpec = GeminiModelSpec.FLASH_LITE
        val canFallback = primarySpec.modelId != fallbackSpec.modelId

        val historyContents = history.map { turn ->
            content(role = turn.role) { text(turn.text) }
        }
        val userContent = content(role = "user") {
            for (bmp in attachedBitmaps) {
                image(bmp)
            }
            if (promptText.isNotBlank()) {
                text(promptText)
            } else if (attachedBitmaps.isNotEmpty()) {
                text("Analyze this image in detail.")
            }
        }

        suspend fun runAttempt(
            spec: GeminiModelSpec,
            thinking: ThinkingOption,
            timeoutMs: Long,
        ): String {
            val model = getOrCreateModel(spec, thinking, params)
            val buffer = StringBuilder()
            withTimeout(timeoutMs) {
                val stream = if (historyContents.isEmpty()) {
                    model.generateContentStream(userContent)
                } else {
                    model.startChat(history = historyContents).sendMessageStream(userContent)
                }
                stream.collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        emit(StreamChunkEvent.Delta(text = delta, activeModelId = spec.modelId))
                    }
                }
            }
            return buffer.toString()
        }

        var primaryTextProduced = false
        val (fullText, usedModelId) = try {
            val model = getOrCreateModel(primarySpec, params.thinkingOption, params)
            val buffer = StringBuilder()
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val stream = if (historyContents.isEmpty()) {
                    model.generateContentStream(userContent)
                } else {
                    model.startChat(history = historyContents).sendMessageStream(userContent)
                }
                stream.collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        primaryTextProduced = true
                        buffer.append(delta)
                        emit(StreamChunkEvent.Delta(text = delta, activeModelId = primarySpec.modelId))
                    }
                }
            }
            buffer.toString() to primarySpec.modelId
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (!canFallback || primaryTextProduced) throw e
            Log.w(TAG, "Primary ${primarySpec.modelId} timed out; falling back to ${fallbackSpec.modelId}", e)
            emit(StreamChunkEvent.FallbackNotice(primarySpec.modelId, fallbackSpec.modelId))
            runAttempt(fallbackSpec, ThinkingOption.MINIMAL, FALLBACK_TIMEOUT_MS) to fallbackSpec.modelId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!canFallback || primaryTextProduced || !isTransientAiFailure(e)) {
                Log.e(TAG, "Gemini call failed (no fallback)", e)
                throw e
            }
            Log.w(TAG, "Primary ${primarySpec.modelId} transient error; falling back to ${fallbackSpec.modelId}", e)
            emit(StreamChunkEvent.FallbackNotice(primarySpec.modelId, fallbackSpec.modelId))
            runAttempt(fallbackSpec, ThinkingOption.MINIMAL, FALLBACK_TIMEOUT_MS) to fallbackSpec.modelId
        }

        val latencyMs = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
        emit(StreamChunkEvent.Done(fullText = fullText, modelIdUsed = usedModelId, latencyMs = latencyMs))
    }

    suspend fun enhancePrompt(rawDraft: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleaned = rawDraft.trim()
            val model = getOrCreateModel(
                modelSpec = GeminiModelSpec.FLASH_LITE,
                thinkingOption = ThinkingOption.MINIMAL,
                params = GenerationParams(
                    modelSpec = GeminiModelSpec.FLASH_LITE,
                    thinkingOption = ThinkingOption.MINIMAL,
                    systemInstruction = "You are an expert Android & full-stack prompt engineer. Return ONLY the improved, ready-to-run build prompt text with zero preamble, markdown fences, or commentary.",
                    temperature = 0.7f,
                    maxOutputTokens = 1024,
                    outputMode = OutputMode.TEXT,
                ),
            )
            val instruction = if (cleaned.isEmpty()) {
                "Invent one creative, practical, beginner-friendly mobile app idea and write a crisp build prompt for it. Include: app name & goal, 4 core screens, Material 3 theme/color direction, recommended free-tier database (e.g., Firestore Spark, Supabase Free, or Room), and Kotlin/Jetpack Compose MVVM architecture."
            } else {
                "Expand and sharpen this rough app-building prompt into a clear, actionable engineering prompt (under 180 words). Preserve the user's goal, and add concrete screens, Material 3 design/theme suggestions, a free-tier-first database recommendation (e.g., Firestore Spark, Supabase Free, Neon, or Room), security/auth notes, and clean architecture:\n\n\"$cleaned\""
            }
            val response = withTimeout(PRIMARY_TIMEOUT_MS) {
                model.generateContent(instruction)
            }
            val resultText = response.text?.trim().orEmpty()
            if (resultText.isBlank()) {
                Result.failure(IllegalStateException("AI returned an empty prompt. Try again."))
            } else {
                Result.success(resultText)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Prompt enhancement failed", e)
            Result.failure(e)
        }
    }

    suspend fun suggestForLinkedApp(
        projectName: String,
        stackLabel: String,
        description: String,
        dbSummary: String,
        repoName: String?,
        recentSignals: List<String>,
    ): Result<List<CoachSuggestion>> = withContext(Dispatchers.IO) {
        try {
            val suggestionSchema = Schema.obj(
                properties = mapOf(
                    "suggestions" to Schema.array(
                        items = Schema.obj(
                            properties = mapOf(
                                "title" to Schema.string(description = "Short 3-6 word actionable suggestion title"),
                                "reason" to Schema.string(description = "One friendly sentence explaining why this helps this app or designer"),
                                "prompt" to Schema.string(description = "Ready-to-run build prompt tailored to this linked app"),
                            ),
                        ),
                        description = "Exactly 3 tailored next-step suggestions for the linked app",
                    )
                )
            )
            val model = Firebase.ai.generativeModel(
                modelName = GeminiModelSpec.FLASH_LITE.modelId,
                generationConfig = generationConfig {
                    temperature = 0.65f
                    maxOutputTokens = 2048
                    responseMimeType = "application/json"
                    responseSchema = suggestionSchema
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = ThinkingOption.MINIMAL.sdkLevel
                    }
                },
                systemInstruction = content {
                    text("You are a friendly, beginner-focused app coach inside Studio Mobile. Analyze the user's linked app, its isolated database setup, and their recent work patterns, then propose exactly 3 practical, distinct next-step suggestions (e.g., UX/design polish, isolated DB schema/security, or feature/GitHub CI step). Never suggest using a shared pooled database across apps.")
                },
            )
            val signalsBlock = if (recentSignals.isNotEmpty()) {
                recentSignals.joinToString("\n") { "- $it" }
            } else {
                "- Fresh app designer exploring this project"
            }
            val userMsg = """
                Linked App: $projectName
                Stack: $stackLabel
                Description: ${description.ifBlank { "No description yet" }}
                Database Isolation: $dbSummary
                GitHub Repo: ${repoName?.ifBlank { "Not linked yet" } ?: "Not linked yet"}
                Recent User Activity & Needs:
                $signalsBlock

                Return exactly 3 personalized next-step suggestions for this specific app.
            """.trimIndent()

            val response = withTimeout(PRIMARY_TIMEOUT_MS) {
                model.generateContent(userMsg)
            }
            val rawJson = response.text?.trim().orEmpty()
            if (rawJson.isBlank()) {
                return@withContext Result.failure(IllegalStateException("AI Coach returned an empty response. Try again."))
            }
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("suggestions")
                ?: return@withContext Result.failure(IllegalStateException("Could not parse AI Coach suggestions."))
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    val reason = obj.optString("reason").trim()
                    val prompt = obj.optString("prompt").trim()
                    if (title.isNotBlank() && prompt.isNotBlank()) {
                        add(CoachSuggestion(title = title, reason = reason, prompt = prompt))
                    }
                }
            }.take(3)
            if (parsed.isEmpty()) {
                Result.failure(IllegalStateException("AI Coach didn't produce suggestions. Tap Refresh to try again."))
            } else {
                Result.success(parsed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Linked-app coach suggestions failed", e)
            Result.failure(e)
        }
    }

    suspend fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW <= 0 || rawH <= 0) return@withContext null

            var sampleSize = 1
            while (max(rawW / sampleSize, rawH / sampleSize) > MAX_IMAGE_DIMENSION * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val maxDim = max(decoded.width, decoded.height)
            val scaled = if (maxDim > MAX_IMAGE_DIMENSION) {
                val scale = MAX_IMAGE_DIMENSION.toFloat() / maxDim.toFloat()
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                decoded
            }

            // Re-compress slightly if huge to keep well below 20MB inline media limit
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            val bytes = out.toByteArray()
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: scaled
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode picked image", e)
            null
        }
    }
}
