package com.example.ui.state

import android.graphics.Bitmap
import android.net.Uri
import com.example.core.AgentToolStep
import com.example.core.RepoFileChangeSummary
import com.example.core.WebCatalogSyncState
import com.example.data.model.ActionsSecretSummary
import com.example.data.model.GeminiModelSpec
import com.example.data.model.GitHubBranch
import com.example.data.model.GitHubContentItem
import com.example.data.model.GitHubRepo
import com.example.data.model.GitHubUser
import com.example.data.model.GroundingSource
import com.example.data.model.ImageAspectOption
import com.example.data.model.ImageSizeOption
import com.example.data.model.JsonSchemaField
import com.example.data.model.OutputMode
import com.example.data.model.ProjectFile
import com.example.data.model.PushResult
import com.example.data.model.SchemaFieldType
import com.example.data.model.ThinkingOption
import com.example.data.remote.GitHubTokenDiagnostic

enum class StudioTab(val route: String, val label: String) {
    BUILD("build", "Build"),
    PROJECTS("projects", "Projects"),
    PROMPTS("prompts", "Prompts"),
    GITHUB("github", "GitHub"),
    UPDATES("updates", "Updates"),
}

data class AttachedImage(
    val id: String,
    val uri: Uri,
    val bitmap: Bitmap,
)

data class AttachedFile(
    val id: String,
    val displayName: String,
    val sizeBytes: Long,
    val textContent: String,
)

enum class StudioComposerMode(val label: String) {
    AUTO("Auto"),
    BUILD_APP("Build"),
    CHAT("Chat"),
}

data class ChatBubbleItem(
    val id: String,
    val role: String, // "user" or "model"
    val text: String,
    val modelId: String? = null,
    val latencyMs: Long = 0L,
    val isStreaming: Boolean = false,
    val hasImage: Boolean = false,
    val isError: Boolean = false,
    val imageThumbnails: List<Bitmap> = emptyList(),
    val generatedBitmap: Bitmap? = null,
    val groundingSources: List<GroundingSource> = emptyList(),
    val builtProjectId: String? = null,
    val builtProjectName: String? = null,
    val builtFiles: List<String> = emptyList(),
    val repoFullName: String? = null,
    val repoBranch: String? = null,
    val repoCommitMessage: String? = null,
    val repoCommitSha: String? = null,
    val repoCommitUrl: String? = null,
    val repoChanges: List<RepoFileChangeSummary> = emptyList(),
    val pendingRepoFiles: List<ProjectFile> = emptyList(),
    val repoWorkflowTriggered: Boolean = false,
    val isCommittingRepo: Boolean = false,
    val hitMaxTokens: Boolean = false,
    val agentSteps: List<AgentToolStep> = emptyList(),
)

data class CoachSuggestion(
    val title: String,
    val reason: String,
    val prompt: String,
)

data class CompareSlotState(
    val model: GeminiModelSpec = GeminiModelSpec.HYDROGEN,
    val isLoading: Boolean = false,
    val text: String = "",
    val latencyMs: Long = 0L,
    val error: String? = null,
)

data class CompareUiState(
    val prompt: String = "",
    val isRunning: Boolean = false,
    val left: CompareSlotState = CompareSlotState(model = GeminiModelSpec.HYDROGEN),
    val right: CompareSlotState = CompareSlotState(model = GeminiModelSpec.FLASH_LITE),
)

data class BuildUiState(
    val activeSessionId: String? = null,
    val activeProjectId: String? = null,
    val sessionTitle: String = "New Session",
    val composerMode: StudioComposerMode = StudioComposerMode.AUTO,
    val repoModeEnabled: Boolean = true,
    val autoCommitRepo: Boolean = false,
    val buildStepLabel: String? = null,
    val selectedModel: GeminiModelSpec = GeminiModelSpec.DEFAULT,
    val thinkingOption: ThinkingOption = GeminiModelSpec.DEFAULT.defaultThinkingLevel,
    val systemInstruction: String = "",
    val temperature: Float = 0.7f,
    val topP: Float = 0.95f,
    val maxOutputTokens: Int = 8192,
    val outputMode: OutputMode = OutputMode.TEXT,
    val enableGoogleSearch: Boolean = false,
    val enableUrlContext: Boolean = false,
    val enableCodeExecution: Boolean = false,
    val imageAspectRatio: ImageAspectOption = ImageAspectOption.SQUARE,
    val imageSize: ImageSizeOption = ImageSizeOption.SIZE_1K,
    val hasBlazePlan: Boolean = false,
    val tokenSaverEnabled: Boolean = true,
    val lastTotalTokens: Int? = null,
    val lastTokensSaved: Int = 0,
    val schemaFields: List<JsonSchemaField> = listOf(
        JsonSchemaField(id = "f1", name = "summary", type = SchemaFieldType.STRING, description = "Concise summary"),
        JsonSchemaField(id = "f2", name = "items", type = SchemaFieldType.STRING_LIST, description = "Key bullet points"),
    ),
    val messages: List<ChatBubbleItem> = emptyList(),
    val promptDraft: String = "",
    val attachedImages: List<AttachedImage> = emptyList(),
    val attachedFiles: List<AttachedFile> = emptyList(),
    val isGenerating: Boolean = false,
    val isEnhancingPrompt: Boolean = false,
    val coachSuggestions: List<CoachSuggestion> = emptyList(),
    val isLoadingCoach: Boolean = false,
    val coachError: String? = null,
    val catalogSync: WebCatalogSyncState = WebCatalogSyncState(),
    val compareState: CompareUiState = CompareUiState(),
    val fallbackBanner: String? = null,
    val statusSnackbar: String? = null,
)

data class GitHubUiState(
    val isCheckingConnection: Boolean = false,
    val isConnected: Boolean = false,
    val user: GitHubUser? = null,
    val tokenDiagnostic: GitHubTokenDiagnostic? = null,
    val isLoadingRepos: Boolean = false,
    val repos: List<GitHubRepo> = emptyList(),
    val repoQuery: String = "",
    val selectedRepo: GitHubRepo? = null,
    val branches: List<GitHubBranch> = emptyList(),
    val selectedBranch: String = "main",
    val isLoadingBranches: Boolean = false,
    val currentPath: String = "",
    val contents: List<GitHubContentItem> = emptyList(),
    val isLoadingContents: Boolean = false,
    val previewFilePath: String? = null,
    val previewFileContent: String? = null,
    val isPushing: Boolean = false,
    val lastPushResult: PushResult? = null,
    val isCreatingRepo: Boolean = false,
    val repoSecrets: List<ActionsSecretSummary> = emptyList(),
    val isLoadingSecrets: Boolean = false,
    val secretsAccessDenied: Boolean = false,
    val secretsNotice: String? = null,
    val isUploadingSecret: Boolean = false,
    val isPushingFile: Boolean = false,
    val isSyncingProject: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)
