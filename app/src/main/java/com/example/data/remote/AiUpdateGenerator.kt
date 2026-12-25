package com.example.data.remote

import android.util.Log
import com.example.data.model.AiUpdateExperience
import com.example.data.model.UpdateMoodTheme
import com.example.data.model.UpdateVisualStyle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AiUpdateGenerator"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
)

private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

class AiUpdateGenerator {

    private val experienceSchema: Schema = Schema.obj(
        properties = mapOf(
            "codename" to Schema.string(description = "A fresh, evocative 2-word release codename never used before"),
            "headline" to Schema.string(description = "Punchy 4-8 word headline summarizing this release"),
            "moodTheme" to Schema.enumeration(
                values = UpdateMoodTheme.entries.map { it.name },
                description = "Visual color mood matching the release vibe",
            ),
            "visualStyle" to Schema.enumeration(
                values = UpdateVisualStyle.entries.map { it.name },
                description = "Procedural canvas geometry for the update screen",
            ),
            "accentHex" to Schema.string(description = "Bright primary accent color in #RRGGBB hex format"),
            "secondaryHex" to Schema.string(description = "Harmonious secondary accent color in #RRGGBB hex format"),
            "storySummary" to Schema.string(description = "Inspiring 2-sentence overview tailored to this version"),
            "highlights" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 concise bullet highlights derived from the changes",
            ),
            "releaseNotesMarkdown" to Schema.string(description = "Clean GitHub release notes markdown for publishing"),
            "proTip" to Schema.string(description = "One short practical tip to try right after updating"),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        temperature = 1.15f
        responseMimeType = "application/json"
        responseSchema = experienceSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
        )
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    suspend fun generateUniqueUpdateExperience(
        repoFullName: String,
        installedVersion: String,
        targetVersion: String,
        releaseBodyOrCommits: String,
        avoidCodenames: List<String>,
    ): Result<AiUpdateExperience> {
        val seedId = UUID.randomUUID().toString().take(8).uppercase()
        val nowMs = System.currentTimeMillis()
        val visualHint = UpdateVisualStyle.entries.random()
        val moodHint = UpdateMoodTheme.entries.random()
        val avoided = avoidCodenames.takeLast(12).joinToString(", ").ifBlank { "none yet" }
        val contextSnippet = releaseBodyOrCommits.trim().take(2500).ifBlank {
            "Continuous studio enhancements, animation polish, GitHub sync reliability, and expanded blueprints."
        }

        val prompt = """
            Create a completely UNIQUE, memorable in-app update window experience for Studio Mobile.
            - Unique seed: $seedId (timestamp: $nowMs)
            - Repository: ${repoFullName.ifBlank { "Studio Mobile" }}
            - Installed version: v$installedVersion -> Target version: $targetVersion
            - Suggested visual flavor: $moodHint / $visualHint (you may pick another moodTheme or visualStyle so it feels fresh)
            - Do NOT reuse any of these previous codenames: $avoided
            - Actual release changes / commits:
            $contextSnippet

            Make the codename, headline, colors, storySummary, highlights, releaseNotesMarkdown, and proTip distinctly tailored to this exact seed and version so no two updates ever look or read alike.
            Output vivid, readable accent hex colors (#RRGGBB) suitable for a dark obsidian canvas.
        """.trimIndent()

        return try {
            val (jsonText, modelUsed) = try {
                val raw = withTimeout(PRIMARY_TIMEOUT_MS) {
                    val buf = StringBuilder()
                    primaryModel.generateContentStream(prompt).collect { chunk ->
                        buf.append(chunk.text.orEmpty())
                    }
                    buf.toString()
                }
                raw to PRIMARY_MODEL
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary AI update generator timed out; failing over", e)
                val raw = withTimeout(FALLBACK_TIMEOUT_MS) {
                    val buf = StringBuilder()
                    fallbackModel.generateContentStream(prompt).collect { chunk ->
                        buf.append(chunk.text.orEmpty())
                    }
                    buf.toString()
                }
                raw to FALLBACK_MODEL
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransient(e)) throw e
                Log.w(TAG, "Primary AI update generator hit transient error; failing over", e)
                val raw = withTimeout(FALLBACK_TIMEOUT_MS) {
                    val buf = StringBuilder()
                    fallbackModel.generateContentStream(prompt).collect { chunk ->
                        buf.append(chunk.text.orEmpty())
                    }
                    buf.toString()
                }
                raw to FALLBACK_MODEL
            }

            if (jsonText.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty update experience."))
            }

            val obj = JSONObject(jsonText)
            val moodRaw = obj.optString("moodTheme", moodHint.name)
            val styleRaw = obj.optString("visualStyle", visualHint.name)
            val mood = UpdateMoodTheme.entries.firstOrNull { it.name.equals(moodRaw, ignoreCase = true) } ?: moodHint
            val style = UpdateVisualStyle.entries.firstOrNull { it.name.equals(styleRaw, ignoreCase = true) } ?: visualHint

            val accentCandidate = obj.optString("accentHex", "").trim()
            val secondaryCandidate = obj.optString("secondaryHex", "").trim()
            val (defaultPrimaryHex, defaultSecondaryHex) = defaultHexesForMood(mood)

            val highlightsArr = obj.optJSONArray("highlights")
            val highlights = buildList {
                if (highlightsArr != null) {
                    for (i in 0 until highlightsArr.length()) {
                        val item = highlightsArr.optString(i).trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }

            val experience = AiUpdateExperience(
                seedId = seedId,
                generatedAtMs = nowMs,
                targetVersion = targetVersion,
                codename = obj.optString("codename").ifBlank { "Pulse $seedId" },
                headline = obj.optString("headline").ifBlank { "Fresh Studio Update $targetVersion" },
                moodTheme = mood,
                visualStyle = style,
                accentHex = if (HEX_COLOR_REGEX.matches(accentCandidate)) accentCandidate else defaultPrimaryHex,
                secondaryHex = if (HEX_COLOR_REGEX.matches(secondaryCandidate)) secondaryCandidate else defaultSecondaryHex,
                storySummary = obj.optString("storySummary"),
                highlights = highlights,
                releaseNotesMarkdown = obj.optString("releaseNotesMarkdown"),
                proTip = obj.optString("proTip"),
                modelUsed = modelUsed,
            )
            Result.success(experience)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI update generation timed out", e)
            Result.failure(IllegalStateException("AI update generator timed out. Check connection and retry.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI update generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Could not generate AI update experience.", e))
        }
    }

    private fun defaultHexesForMood(mood: UpdateMoodTheme): Pair<String, String> = when (mood) {
        UpdateMoodTheme.AURORA -> "#34D399" to "#38BDF8"
        UpdateMoodTheme.COSMIC -> "#818CF8" to "#C084FC"
        UpdateMoodTheme.CIRCUIT -> "#22D3EE" to "#34D399"
        UpdateMoodTheme.EMBER -> "#FB923C" to "#F43F5E"
        UpdateMoodTheme.PRISM -> "#38BDF8" to "#F472B6"
        UpdateMoodTheme.OCEAN -> "#0EA5E9" to "#2DD4BF"
    }
}
