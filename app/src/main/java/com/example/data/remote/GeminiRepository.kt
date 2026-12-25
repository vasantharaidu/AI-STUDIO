package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.data.model.GeminiModelSpec
import com.example.data.model.GroundingSource
import com.example.data.model.ImageAspectOption
import com.example.data.model.ImageSizeOption
import com.example.data.model.JsonSchemaField
import com.example.data.model.OutputMode
import com.example.data.model.SchemaFieldType
import com.example.data.model.ThinkingOption
import com.example.ui.state.CoachSuggestion
import com.google.firebase.Firebase
import org.json.JSONObject
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.CodeExecutionResultPart
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ExecutableCodePart
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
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
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L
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
    val enableGoogleSearch: Boolean = false,
    val enableUrlContext: Boolean = false,
    val enableCodeExecution: Boolean = false,
)

data class ImageGenResult(
    val bitmap: Bitmap,
    val captionText: String,
    val modelIdUsed: String,
    val latencyMs: Long,
)

data class ChatTurnInput(
    val role: String, // "user" or "model"
    val text: String,
)

sealed interface StreamChunkEvent {
    data class Delta(val text: String, val activeModelId: String) : StreamChunkEvent
    data class FallbackNotice(val fromModelId: String, val toModelId: String) : StreamChunkEvent
    data class Done(
        val fullText: String,
        val modelIdUsed: String,
        val latencyMs: Long,
        val groundingSources: List<GroundingSource> = emptyList(),
        val totalTokens: Int? = null,
    ) : StreamChunkEvent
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

    private fun buildTools(params: GenerationParams): List<Tool>? {
        if (params.outputMode == OutputMode.JSON) return null
        val list = buildList {
            if (params.enableGoogleSearch) add(Tool.googleSearch())
            if (params.enableUrlContext) add(Tool.urlContext())
            if (params.enableCodeExecution) add(Tool.codeExecution())
        }
        return list.takeIf { it.isNotEmpty() }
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
        val toolsKey = "${params.enableGoogleSearch}-${params.enableUrlContext}-${params.enableCodeExecution}"
        val cacheKey = listOf(
            modelSpec.modelId,
            effectiveThinking.wireName,
            params.temperature,
            params.topP,
            params.maxOutputTokens,
            params.outputMode.name,
            toolsKey,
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
                val toolsList = buildTools(params)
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
                    tools = toolsList,
                    systemInstruction = sysContent,
                )
            }
        }
    }

    private fun extractChunkText(parts: List<com.google.firebase.ai.type.Part>?): String {
        if (parts.isNullOrEmpty()) return ""
        return buildString {
            for (part in parts) {
                when (part) {
                    is TextPart -> if (!part.isThought) append(part.text)
                    is ExecutableCodePart -> {
                        val lang = part.language.lowercase().ifBlank { "python" }
                        append("\n\n```$lang\n${part.code.trimEnd()}\n```\n")
                    }
                    is CodeExecutionResultPart -> {
                        val status = if (part.executionSucceeded()) "Execution Output" else "Execution Error"
                        if (part.output.isNotBlank()) {
                            append("\n**$status:**\n```text\n${part.output.trimEnd()}\n```\n\n")
                        }
                    }
                    else -> Unit
                }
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

    suspend fun generateImage(
        modelSpec: GeminiModelSpec,
        promptText: String,
        attachedBitmaps: List<Bitmap>,
        aspectRatio: ImageAspectOption,
        imageSize: ImageSizeOption,
    ): Result<ImageGenResult> = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        try {
            val config = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE, ResponseModality.TEXT)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(aspectRatio.aspectRatio)
                    .setImageSize(imageSize.imageSize)
                    .build()
            }
            val model = Firebase.ai.generativeModel(
                modelName = modelSpec.modelId,
                generationConfig = config,
            )
            val input = content(role = "user") {
                for (bmp in attachedBitmaps) image(bmp)
                text(promptText.ifBlank { "Create a clean, vibrant modern mobile app hero visual." })
            }
            val response = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
                model.generateContent(input)
            }
            val parts = response.candidates.firstOrNull()?.content?.parts.orEmpty()
            val imagePart = parts.filterIsInstance<ImagePart>().firstOrNull()
            val caption = parts.filterIsInstance<TextPart>().filterNot { it.isThought }.joinToString("\n") { it.text }.trim()
            val bitmap = imagePart?.image
                ?: return@withContext Result.failure(
                    IllegalStateException("No image was returned by ${modelSpec.shortBadge}. Ensure your Firebase project is on the Blaze plan or try another prompt.")
                )
            val latencyMs = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
            Result.success(
                ImageGenResult(
                    bitmap = bitmap,
                    captionText = caption,
                    modelIdUsed = modelSpec.modelId,
                    latencyMs = latencyMs,
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Image generation timed out after 60 seconds. Try Nano Banana 2 Lite or 1K size."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image generation failed", e)
            Result.failure(e)
        }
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

        val collectedSources = linkedMapOf<String, GroundingSource>()
        var lastTotalTokens: Int? = null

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
                    chunk.usageMetadata?.totalTokenCount?.let { total ->
                        if (total > 0) lastTotalTokens = total
                    }
                    val cand = chunk.candidates.firstOrNull()
                    cand?.groundingMetadata?.groundingChunks?.forEach { gc ->
                        val web = gc.web
                        val uri = web?.uri.orEmpty()
                        if (uri.isNotBlank()) {
                            collectedSources[uri] = GroundingSource(
                                title = web?.title.orEmpty().ifBlank { web?.domain.orEmpty() },
                                uri = uri,
                                domain = web?.domain.orEmpty(),
                            )
                        }
                    }
                    val delta = if (params.enableCodeExecution) {
                        extractChunkText(cand?.content?.parts).ifEmpty { chunk.text.orEmpty() }
                    } else {
                        chunk.text.orEmpty()
                    }
                    if (delta.isNotEmpty()) {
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
                    chunk.usageMetadata?.totalTokenCount?.let { total ->
                        if (total > 0) lastTotalTokens = total
                    }
                    val cand = chunk.candidates.firstOrNull()
                    cand?.groundingMetadata?.groundingChunks?.forEach { gc ->
                        val web = gc.web
                        val uri = web?.uri.orEmpty()
                        if (uri.isNotBlank()) {
                            collectedSources[uri] = GroundingSource(
                                title = web?.title.orEmpty().ifBlank { web?.domain.orEmpty() },
                                uri = uri,
                                domain = web?.domain.orEmpty(),
                            )
                        }
                    }
                    val delta = if (params.enableCodeExecution) {
                        extractChunkText(cand?.content?.parts).ifEmpty { chunk.text.orEmpty() }
                    } else {
                        chunk.text.orEmpty()
                    }
                    if (delta.isNotEmpty()) {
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
        emit(
            StreamChunkEvent.Done(
                fullText = fullText,
                modelIdUsed = usedModelId,
                latencyMs = latencyMs,
                groundingSources = collectedSources.values.toList(),
                totalTokens = lastTotalTokens,
            )
        )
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
