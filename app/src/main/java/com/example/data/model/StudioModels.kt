package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ModelCategory(val label: String) {
    GENERAL("Text, Code & Reasoning"),
    IMAGE_GEN("Image Studio (Nano Banana)"),
}

enum class ImageAspectOption(val label: String, val aspectRatio: AspectRatio) {
    SQUARE("1:1", AspectRatio.SQUARE_1x1),
    LANDSCAPE_16_9("16:9", AspectRatio.LANDSCAPE_16x9),
    PORTRAIT_9_16("9:16", AspectRatio.PORTRAIT_9x16),
    LANDSCAPE_4_3("4:3", AspectRatio.LANDSCAPE_4x3),
    PORTRAIT_3_4("3:4", AspectRatio.PORTRAIT_3x4),
}

enum class ImageSizeOption(val label: String, val imageSize: ImageSize) {
    SIZE_1K("1K", ImageSize.SIZE_1K),
    SIZE_2K("2K", ImageSize.SIZE_2K),
    SIZE_4K("4K", ImageSize.SIZE_4K),
}

data class GroundingSource(
    val title: String,
    val uri: String,
    val domain: String,
)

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

data class RunPresetSpec(
    val id: String,
    val label: String,
    val modelId: String,
    val thinking: ThinkingOption,
    val temperature: Float,
    val topP: Float,
    val outputMode: OutputMode = OutputMode.TEXT,
    val enableSearch: Boolean = false,
    val enableUrlContext: Boolean = false,
    val enableCodeExec: Boolean = false,
    val systemInstruction: String,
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
    val category: ModelCategory = ModelCategory.GENERAL,
    val isSyncedFromWeb: Boolean = false,
    val requiresBlaze: Boolean = false,
) {
    val isImageModel: Boolean get() = category == ModelCategory.IMAGE_GEN

    companion object {
        val HYDROGEN = GeminiModelSpec(
            modelId = "gemini-4-hydrogen",
            displayName = "Gemini 4 Hydrogen",
            shortBadge = "Hydrogen",
            tagline = "Flagship efficiency for coding, multimodal, Search, and structured JSON.",
            supportedThinkingLevels = listOf(
                ThinkingOption.LOW,
                ThinkingOption.MEDIUM,
                ThinkingOption.HIGH,
            ),
            defaultThinkingLevel = ThinkingOption.LOW,
            maxContextHint = "Flagship",
            latencyTier = "Balanced",
            category = ModelCategory.GENERAL,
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
            category = ModelCategory.GENERAL,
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
            category = ModelCategory.GENERAL,
        )

        val NANO_BANANA_21 = GeminiModelSpec(
            modelId = "gemini-nano-banana-2.1",
            displayName = "Nano Banana 2.1",
            shortBadge = "Banana 2.1",
            tagline = "Default image generation & editing model (1K, 2K, 4K). Blaze plan.",
            supportedThinkingLevels = listOf(
                ThinkingOption.MINIMAL,
                ThinkingOption.MEDIUM,
                ThinkingOption.HIGH,
            ),
            defaultThinkingLevel = ThinkingOption.MEDIUM,
            supportsStructuredJson = false,
            maxContextHint = "Image Gen",
            latencyTier = "Fast Img",
            category = ModelCategory.IMAGE_GEN,
            requiresBlaze = true,
        )

        val PRO_IMAGE = GeminiModelSpec(
            modelId = "gemini-3-pro-image",
            displayName = "Nano Banana Pro",
            shortBadge = "Banana Pro",
            tagline = "Studio-grade image creation & high-fidelity typography (1K–4K).",
            supportedThinkingLevels = listOf(
                ThinkingOption.MINIMAL,
                ThinkingOption.MEDIUM,
                ThinkingOption.HIGH,
            ),
            defaultThinkingLevel = ThinkingOption.MEDIUM,
            supportsStructuredJson = false,
            maxContextHint = "Pro Image",
            latencyTier = "Studio Img",
            category = ModelCategory.IMAGE_GEN,
            requiresBlaze = true,
        )

        val FLASH_LITE_IMAGE = GeminiModelSpec(
            modelId = "gemini-3.1-flash-lite-image",
            displayName = "Nano Banana 2 Lite",
            shortBadge = "Banana Lite",
            tagline = "Ultra-fast, cost-effective image generation & edits (1K–4K).",
            supportedThinkingLevels = listOf(
                ThinkingOption.MINIMAL,
                ThinkingOption.MEDIUM,
                ThinkingOption.HIGH,
            ),
            defaultThinkingLevel = ThinkingOption.MINIMAL,
            supportsStructuredJson = false,
            maxContextHint = "Lite Image",
            latencyTier = "Quick Img",
            category = ModelCategory.IMAGE_GEN,
            requiresBlaze = true,
        )

        val GENERAL_MODELS = listOf(HYDROGEN, FLASH_LITE, FLASH_38)
        val IMAGE_MODELS = listOf(NANO_BANANA_21, PRO_IMAGE, FLASH_LITE_IMAGE)
        val AVAILABLE_MODELS = GENERAL_MODELS + IMAGE_MODELS
        val DEFAULT = HYDROGEN

        val RUN_PRESETS = listOf(
            RunPresetSpec(
                id = "coding",
                label = "Coding",
                modelId = HYDROGEN.modelId,
                thinking = ThinkingOption.LOW,
                temperature = 0.25f,
                topP = 0.90f,
                enableCodeExec = true,
                systemInstruction = "You are a principal Kotlin & full-stack engineer. Output clean, compile-ready code with clear filenames, zero placeholders, and concise explanations.",
            ),
            RunPresetSpec(
                id = "ui_arch",
                label = "UI Architect",
                modelId = HYDROGEN.modelId,
                thinking = ThinkingOption.MEDIUM,
                temperature = 0.55f,
                topP = 0.92f,
                systemInstruction = "You are a Material Design 3 mobile UI architect. Design spacious, accessible Jetpack Compose screens with 48dp touch targets, adaptive layouts, and clean color tokens.",
            ),
            RunPresetSpec(
                id = "web_research",
                label = "Web Research",
                modelId = HYDROGEN.modelId,
                thinking = ThinkingOption.LOW,
                temperature = 0.4f,
                topP = 0.92f,
                enableSearch = true,
                enableUrlContext = true,
                systemInstruction = "Answer with up-to-date facts grounded in Google Search and provided URLs. Be clear, structured, and cite key takeaways concisely.",
            ),
            RunPresetSpec(
                id = "strict_json",
                label = "Strict JSON",
                modelId = HYDROGEN.modelId,
                thinking = ThinkingOption.LOW,
                temperature = 0.1f,
                topP = 0.85f,
                outputMode = OutputMode.JSON,
                systemInstruction = "Return accurate, strictly typed JSON matching the active response schema.",
            ),
            RunPresetSpec(
                id = "creative",
                label = "Creative",
                modelId = FLASH_38.modelId,
                thinking = ThinkingOption.LOW,
                temperature = 1.1f,
                topP = 0.97f,
                systemInstruction = "Think boldly and propose original, memorable mobile product ideas, microcopy, and visual concepts.",
            ),
            RunPresetSpec(
                id = "fast_draft",
                label = "Fast Draft",
                modelId = FLASH_LITE.modelId,
                thinking = ThinkingOption.MINIMAL,
                temperature = 0.6f,
                topP = 0.95f,
                systemInstruction = "Respond rapidly with crisp, actionable bullet points tailored for mobile reading.",
            ),
        )

        fun byId(id: String, extra: List<GeminiModelSpec> = emptyList()): GeminiModelSpec =
            AVAILABLE_MODELS.firstOrNull { it.modelId == id }
                ?: extra.firstOrNull { it.modelId == id }
                ?: DEFAULT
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
