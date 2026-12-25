package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProjectStack(val label: String, val shortLabel: String) {
    ANDROID("Android Compose", "Android"),
    WEB("Web App", "Web"),
    API("API / Backend", "API"),
    PROMPT_LAB("Prompt Lab", "Prompts"),
}

enum class OutputMode(val label: String) {
    TEXT("Markdown & Code"),
    JSON("Structured JSON"),
}

enum class TemplateCategory(val label: String) {
    CODING("Apps & Code"),
    DESIGN("UI & Design"),
    FIREBASE("Firebase"),
    ECOMMERCE("Commerce"),
    AI_AGENTS("AI & Agents"),
    GAMES("Games"),
    DATA("JSON & Data"),
    AUTOMATION("CI/CD"),
    WRITING("Docs & Copy"),
    VISION("Vision"),
}

enum class ThinkingOption(
    val wireName: String,
    val label: String,
    val sdkLevel: ThinkingLevel,
) {
    MINIMAL("MINIMAL", "Minimal", ThinkingLevel.MINIMAL),
    LOW("LOW", "Low", ThinkingLevel.LOW),
    MEDIUM("MEDIUM", "Medium", ThinkingLevel.MEDIUM),
    HIGH("HIGH", "High", ThinkingLevel.HIGH),
}

enum class SchemaFieldType(val label: String) {
    STRING("string"),
    INTEGER("integer"),
    DOUBLE("number"),
    BOOLEAN("boolean"),
    STRING_LIST("string[]"),
}

data class JsonSchemaField(
    val id: String,
    val name: String,
    val type: SchemaFieldType = SchemaFieldType.STRING,
    val description: String = "",
    val required: Boolean = true,
)

data class GeminiModelSpec(
    val modelId: String,
    val displayName: String,
    val shortBadge: String,
    val tagline: String,
    val supportedThinkingLevels: List<ThinkingOption>,
    val defaultThinkingLevel: ThinkingOption,
    val supportsVision: Boolean = true,
    val supportsStructuredJson: Boolean = true,
    val maxContextHint: String,
    val latencyTier: String,
) {
    companion object {
        val HYDROGEN = GeminiModelSpec(
            modelId = "gemini-4-hydrogen",
            displayName = "Gemini 4 Hydrogen",
            shortBadge = "Hydrogen",
            tagline = "Flagship efficiency for coding, multimodal, and structured JSON.",
            supportedThinkingLevels = listOf(
                ThinkingOption.LOW,
                ThinkingOption.MEDIUM,
                ThinkingOption.HIGH,
            ),
            defaultThinkingLevel = ThinkingOption.LOW,
            maxContextHint = "Flagship",
            latencyTier = "Balanced",
        )

        val FLASH_LITE = GeminiModelSpec(
            modelId = "gemini-3.5-flash-lite",
            displayName = "Gemini 3.5 Flash-Lite",
            shortBadge = "Flash-Lite",
            tagline = "Ultra-low latency for rapid iteration, drafts, and quick edits.",
            supportedThinkingLevels = listOf(
                ThinkingOption.MINIMAL,
                ThinkingOption.LOW,
                ThinkingOption.MEDIUM,
                ThinkingOption.HIGH,
            ),
            defaultThinkingLevel = ThinkingOption.MINIMAL,
            maxContextHint = "Fastest",
            latencyTier = "Ultra-fast",
        )

        val FLASH_38 = GeminiModelSpec(
            modelId = "gemini-3.8-flash",
            displayName = "Gemini 3.8 Flash",
            shortBadge = "3.8 Flash",
            tagline = "Strong general-purpose reasoning, architecture, and analysis.",
            supportedThinkingLevels = listOf(
                ThinkingOption.LOW,
                ThinkingOption.MEDIUM,
                ThinkingOption.HIGH,
            ),
            defaultThinkingLevel = ThinkingOption.LOW,
            maxContextHint = "General",
            latencyTier = "Fast",
        )

        val AVAILABLE_MODELS = listOf(HYDROGEN, FLASH_LITE, FLASH_38)
        val DEFAULT = HYDROGEN

        fun byId(id: String): GeminiModelSpec =
            AVAILABLE_MODELS.firstOrNull { it.modelId == id } ?: DEFAULT
    }
}

@Keep
@IgnoreExtraProperties
data class StudioProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val stack: String = ProjectStack.ANDROID.name,
    val defaultModel: String = GeminiModelSpec.DEFAULT.modelId,
    val githubRepoFullName: String? = null,
    val githubBranch: String? = null,
    val lastCommitSha: String? = null,
    val fileCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun stackEnum(): ProjectStack =
        enumValues<ProjectStack>().firstOrNull { it.name == stack } ?: ProjectStack.ANDROID
}

@Keep
@IgnoreExtraProperties
data class ProjectFile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val path: String = "",
    val language: String = "text",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PromptSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String? = null,
    val title: String = "",
    val modelName: String = GeminiModelSpec.DEFAULT.modelId,
    val thinkingLevel: String = ThinkingOption.LOW.wireName,
    val systemInstruction: String = "",
    val temperature: Double = 0.7,
    val outputMode: String = OutputMode.TEXT.name,
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun outputModeEnum(): OutputMode =
        enumValues<OutputMode>().firstOrNull { it.name == outputMode } ?: OutputMode.TEXT

    fun thinkingOption(): ThinkingOption =
        enumValues<ThinkingOption>().firstOrNull { it.wireName == thinkingLevel }
            ?: GeminiModelSpec.byId(modelName).defaultThinkingLevel
}

@Keep
@IgnoreExtraProperties
data class SessionMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionId: String = "",
    val role: String = "user",
    val text: String = "",
    val modelName: String? = null,
    val hasImage: Boolean = false,
    val latencyMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PromptTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = TemplateCategory.CODING.name,
    val promptText: String = "",
    val systemInstruction: String = "",
    val recommendedModel: String = GeminiModelSpec.DEFAULT.modelId,
    val outputMode: String = OutputMode.TEXT.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun categoryEnum(): TemplateCategory =
        enumValues<TemplateCategory>().firstOrNull { it.name == category } ?: TemplateCategory.CODING

    fun outputModeEnum(): OutputMode =
        enumValues<OutputMode>().firstOrNull { it.name == outputMode } ?: OutputMode.TEXT
}

data class SystemPreset(
    val id: String,
    val label: String,
    val instruction: String,
)

data class ExtractedCodeBlock(
    val language: String,
    val suggestedPath: String,
    val code: String,
)

sealed interface UiDataState<out T> {
    data object Loading : UiDataState<Nothing>
    data class Success<T>(val data: T) : UiDataState<T>
    data class Error(val message: String) : UiDataState<Nothing>
}
