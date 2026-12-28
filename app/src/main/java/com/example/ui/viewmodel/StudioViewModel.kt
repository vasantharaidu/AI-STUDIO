package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppDatabaseMode
import com.example.core.PreferencesStore
import com.example.core.ProjectIsolationConfig
import com.example.core.ProjectIsolationStore
import com.example.core.RepoAgentHelper
import com.example.core.RepoWorkspaceTarget
import com.example.core.StudioAgentEngine
import com.example.core.StudioCatalogSync
import com.example.data.model.ExtractedCodeBlock
import com.example.data.model.GeminiModelSpec
import com.example.data.model.ImageAspectOption
import com.example.data.model.ImageSizeOption
import com.example.data.model.JsonSchemaField
import com.example.data.model.OutputMode
import com.example.data.model.ProjectFile
import com.example.data.model.ProjectStack
import com.example.data.model.PromptSession
import com.example.data.model.PromptTemplate
import com.example.data.model.RunPresetSpec
import com.example.data.model.SchemaFieldType
import com.example.data.model.SessionMessage
import com.example.data.model.StudioProject
import com.example.data.model.TemplateCategory
import com.example.data.model.ThinkingOption
import com.example.data.model.UiDataState
import com.example.data.remote.ChatTurnInput
import com.example.data.remote.GeminiRepository
import com.example.data.remote.GenerationParams
import com.example.data.remote.GitHubRepository
import com.example.data.remote.StreamChunkEvent
import com.example.data.repository.StarterCatalog
import com.example.data.repository.StudioRepository
import com.example.ui.state.AttachedFile
import com.example.ui.state.AttachedImage
import com.example.ui.state.BuildUiState
import com.example.ui.state.ChatBubbleItem
import com.example.ui.state.CoachSuggestion
import com.example.ui.state.CompareSlotState
import com.example.ui.state.StudioComposerMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "StudioViewModel"

class StudioViewModel(
    private val repository: StudioRepository,
    private val geminiRepository: GeminiRepository,
    private val preferencesStore: PreferencesStore,
    private val userId: String = "",
    private val isolationStore: ProjectIsolationStore? = null,
) : ViewModel() {

    private val _buildState = MutableStateFlow(BuildUiState())
    val buildState: StateFlow<BuildUiState> = _buildState.asStateFlow()

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _isolationConfigs = MutableStateFlow<Map<String, ProjectIsolationConfig>>(emptyMap())
    val isolationConfigs: StateFlow<Map<String, ProjectIsolationConfig>> = _isolationConfigs.asStateFlow()

    private val _projectFilesState = MutableStateFlow<UiDataState<List<ProjectFile>>>(UiDataState.Success(emptyList()))
    val projectFilesState: StateFlow<UiDataState<List<ProjectFile>>> = _projectFilesState.asStateFlow()

    private var activeGenerationJob: Job? = null
    private var activeFilesJob: Job? = null
    private val gitHubRepository = GitHubRepository()
    private val studioAgentEngine = StudioAgentEngine(geminiRepository, gitHubRepository)
    private var repoTargetProvider: (() -> RepoWorkspaceTarget?)? = null
    private var onApkBuildDispatched: (() -> Unit)? = null

    fun setRepoWorkspaceProvider(provider: () -> RepoWorkspaceTarget?) {
        repoTargetProvider = provider
    }

    fun setOnApkBuildDispatched(callback: () -> Unit) {
        onApkBuildDispatched = callback
    }

    fun toggleRepoMode() {
        _buildState.update { it.copy(repoModeEnabled = !it.repoModeEnabled) }
    }

    fun toggleAutoCommitRepo() {
        _buildState.update { it.copy(autoCommitRepo = !it.autoCommitRepo) }
    }

    val projectsState: StateFlow<UiDataState<List<StudioProject>>> = repository.observeProjects()
        .map<List<StudioProject>, UiDataState<List<StudioProject>>> { UiDataState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiDataState.Error(firestoreError?.message ?: error.message ?: "Failed to load projects"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiDataState.Loading,
        )

    val sessionsState: StateFlow<UiDataState<List<PromptSession>>> = repository.observeSessions()
        .map<List<PromptSession>, UiDataState<List<PromptSession>>> { UiDataState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiDataState.Error(firestoreError?.message ?: error.message ?: "Failed to load sessions"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiDataState.Loading,
        )

    val templatesState: StateFlow<UiDataState<List<PromptTemplate>>> = repository.observeTemplates()
        .map<List<PromptTemplate>, UiDataState<List<PromptTemplate>>> { UiDataState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiDataState.Error(firestoreError?.message ?: error.message ?: "Failed to load templates"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiDataState.Loading,
        )

    init {
        if (isolationStore != null && userId.isNotBlank()) {
            _isolationConfigs.value = isolationStore.loadAllConfigs(userId)
        }
        viewModelScope.launch {
            val savedModelId = preferencesStore.defaultModelId.first()
            val blazeEnabled = preferencesStore.hasBlazePlan.first()
            val saverEnabled = preferencesStore.tokenSaverEnabled.first()
            val rawSpec = GeminiModelSpec.byId(savedModelId)
            val spec = if (rawSpec.requiresBlaze && !blazeEnabled) GeminiModelSpec.DEFAULT else rawSpec
            _buildState.update {
                it.copy(
                    hasBlazePlan = blazeEnabled,
                    tokenSaverEnabled = saverEnabled,
                    selectedModel = spec,
                    thinkingOption = spec.defaultThinkingLevel,
                )
            }
        }
    }

    // --- BUILD / MODEL CONTROLS ---
    fun selectModel(spec: GeminiModelSpec) {
        _buildState.update { current ->
            val compatibleThinking = if (current.thinkingOption in spec.supportedThinkingLevels) {
                current.thinkingOption
            } else {
                spec.defaultThinkingLevel
            }
            current.copy(
                selectedModel = spec,
                thinkingOption = compatibleThinking,
                fallbackBanner = null,
            )
        }
        viewModelScope.launch { preferencesStore.setDefaultModelId(spec.modelId) }
    }

    fun selectThinkingOption(option: ThinkingOption) {
        _buildState.update { current ->
            if (option in current.selectedModel.supportedThinkingLevels) {
                current.copy(thinkingOption = option)
            } else {
                current
            }
        }
    }

    fun updateSystemInstruction(text: String) {
        _buildState.update { it.copy(systemInstruction = text.take(8000)) }
    }

    fun updateTemperature(value: Float) {
        _buildState.update { it.copy(temperature = value.coerceIn(0f, 2f)) }
    }

    fun updateTopP(value: Float) {
        _buildState.update { it.copy(topP = value.coerceIn(0.1f, 1f)) }
    }

    fun updateMaxOutputTokens(value: Int) {
        _buildState.update { it.copy(maxOutputTokens = value.coerceIn(256, 16384)) }
    }

    fun updateOutputMode(mode: OutputMode) {
        _buildState.update { it.copy(outputMode = mode) }
    }

    fun toggleGoogleSearch() {
        _buildState.update { it.copy(enableGoogleSearch = !it.enableGoogleSearch) }
    }

    fun toggleUrlContext() {
        _buildState.update { it.copy(enableUrlContext = !it.enableUrlContext) }
    }

    fun toggleCodeExecution() {
        _buildState.update { it.copy(enableCodeExecution = !it.enableCodeExecution) }
    }

    fun setImageAspectRatio(option: ImageAspectOption) {
        _buildState.update { it.copy(imageAspectRatio = option) }
    }

    fun setImageSize(option: ImageSizeOption) {
        _buildState.update { it.copy(imageSize = option) }
    }

    fun applyRunPreset(preset: RunPresetSpec) {
        val spec = GeminiModelSpec.byId(preset.modelId, _buildState.value.catalogSync.syncedModels)
        _buildState.update { cur ->
            val safeThinking = if (preset.thinking in spec.supportedThinkingLevels) {
                preset.thinking
            } else {
                spec.defaultThinkingLevel
            }
            cur.copy(
                selectedModel = spec,
                thinkingOption = safeThinking,
                temperature = preset.temperature,
                topP = preset.topP,
                outputMode = preset.outputMode,
                enableGoogleSearch = preset.enableSearch,
                enableUrlContext = preset.enableUrlContext,
                enableCodeExecution = preset.enableCodeExec,
                systemInstruction = preset.systemInstruction,
                statusSnackbar = "Applied \"${preset.label}\" preset",
            )
        }
    }

    fun loadCachedWebCatalog(context: Context) {
        val cached = StudioCatalogSync.loadCached(context)
        _buildState.update { it.copy(catalogSync = cached) }
    }

    fun runWebAiStudioSelfCheck(context: Context, customCatalogUrl: String? = null) {
        if (_buildState.value.catalogSync.isSyncing) return
        viewModelScope.launch {
            _buildState.update { cur ->
                cur.copy(catalogSync = cur.catalogSync.copy(isSyncing = true, lastError = null))
            }
            val result = StudioCatalogSync.syncFromWeb(
                context = context,
                currentState = _buildState.value.catalogSync,
                customCatalogUrl = customCatalogUrl,
            )
            result.onSuccess { updated ->
                _buildState.update { cur ->
                    cur.copy(
                        catalogSync = updated,
                        statusSnackbar = if (updated.pendingApprovalModels.isNotEmpty()) {
                            "Self-check found ${updated.pendingApprovalModels.size} new model(s) — tap Review to approve."
                        } else {
                            updated.lastCheckNote ?: "Self-check complete."
                        },
                    )
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Couldn't reach web AI Studio feed."
                _buildState.update { cur ->
                    cur.copy(
                        catalogSync = cur.catalogSync.copy(isSyncing = false, lastError = msg),
                        statusSnackbar = "Self-check error: $msg",
                    )
                }
            }
        }
    }

    fun approvePendingCatalogUpdates(context: Context) {
        val updated = StudioCatalogSync.approvePending(context, _buildState.value.catalogSync)
        _buildState.update { cur ->
            cur.copy(
                catalogSync = updated,
                statusSnackbar = updated.lastCheckNote ?: "Approved new models.",
            )
        }
    }

    fun dismissPendingCatalogUpdates(context: Context) {
        val updated = StudioCatalogSync.dismissPending(context, _buildState.value.catalogSync)
        _buildState.update { cur ->
            cur.copy(
                catalogSync = updated,
                statusSnackbar = updated.lastCheckNote ?: "Skipped pending updates.",
            )
        }
    }

    fun setHasBlazePlan(enabled: Boolean) {
        _buildState.update { cur ->
            val fallbackNeeded = !enabled && cur.selectedModel.requiresBlaze
            val nextModel = if (fallbackNeeded) GeminiModelSpec.DEFAULT else cur.selectedModel
            cur.copy(
                hasBlazePlan = enabled,
                selectedModel = nextModel,
                thinkingOption = if (fallbackNeeded) nextModel.defaultThinkingLevel else cur.thinkingOption,
                statusSnackbar = if (enabled) {
                    "Blaze mode enabled — Image Studio (Nano Banana) unlocked."
                } else {
                    "Free (Spark) mode active — showing only free models & features."
                },
            )
        }
        viewModelScope.launch { preferencesStore.setHasBlazePlan(enabled) }
    }

    fun setComposerMode(mode: StudioComposerMode) {
        _buildState.update { it.copy(composerMode = mode, buildStepLabel = null) }
    }

    fun toggleTokenSaver() {
        val next = !_buildState.value.tokenSaverEnabled
        _buildState.update { cur ->
            cur.copy(
                tokenSaverEnabled = next,
                lastTokensSaved = if (next) cur.lastTokensSaved else 0,
                statusSnackbar = if (next) {
                    "Smart Token Saver ON — trims repetitive turns for crisp, low-token replies."
                } else {
                    "Smart Token Saver OFF — sending full conversation history."
                },
            )
        }
        viewModelScope.launch { preferencesStore.setTokenSaverEnabled(next) }
    }

    fun allAvailableModels(): List<GeminiModelSpec> =
        (GeminiModelSpec.AVAILABLE_MODELS + _buildState.value.catalogSync.syncedModels)
            .distinctBy { it.modelId }
            .filter { _buildState.value.hasBlazePlan || !it.requiresBlaze }

    fun addSchemaField(name: String, type: SchemaFieldType, description: String, required: Boolean) {
        val cleanName = name.trim().replace(Regex("[^a-zA-Z0-9_]"), "")
        if (cleanName.isEmpty()) return
        _buildState.update { current ->
            val next = current.schemaFields + JsonSchemaField(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                type = type,
                description = description.trim(),
                required = required,
            )
            current.copy(schemaFields = next)
        }
    }

    fun removeSchemaField(fieldId: String) {
        _buildState.update { current ->
            current.copy(schemaFields = current.schemaFields.filterNot { it.id == fieldId })
        }
    }

    fun updatePromptDraft(text: String) {
        _buildState.update { it.copy(promptDraft = text) }
    }

    fun clearSnackbar() {
        _buildState.update { it.copy(statusSnackbar = null) }
    }

    fun showMessage(msg: String) {
        _buildState.update { it.copy(statusSnackbar = msg) }
    }

    fun attachImageUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            if (_buildState.value.attachedImages.size >= 4) {
                showMessage("Maximum 4 images per prompt.")
                return@launch
            }
            val bitmap = geminiRepository.loadScaledBitmap(context, uri)
            if (bitmap == null) {
                showMessage("Could not load selected image.")
                return@launch
            }
            _buildState.update { current ->
                current.copy(
                    attachedImages = current.attachedImages + AttachedImage(
                        id = UUID.randomUUID().toString(),
                        uri = uri,
                        bitmap = bitmap,
                    )
                )
            }
        }
    }

    fun attachFileUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val maxBytes = 25L * 1024L * 1024L
            val result = withContext(Dispatchers.IO) {
                var displayName = "attachment.txt"
                var sizeBytes = 0L
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) displayName = cursor.getString(nameIdx)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
                if (sizeBytes > maxBytes) {
                    return@withContext Result.failure<AttachedFile>(IllegalArgumentException("File exceeds 25 MB limit."))
                }
                val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = stream.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > maxBytes) {
                            return@withContext Result.failure<AttachedFile>(IllegalArgumentException("File exceeds 25 MB limit."))
                        }
                        if (out.size() < 200_000) {
                            val toWrite = minOf(read, 200_000 - out.size())
                            out.write(buf, 0, toWrite)
                        }
                    }
                    sizeBytes = maxOf(sizeBytes, total)
                    out.toByteArray()
                } ?: return@withContext Result.failure<AttachedFile>(IllegalStateException("Could not read selected file."))

                val textPreview = String(bytes, StandardCharsets.UTF_8)
                Result.success(
                    AttachedFile(
                        id = UUID.randomUUID().toString(),
                        displayName = displayName,
                        sizeBytes = sizeBytes,
                        textContent = textPreview,
                    )
                )
            }
            result.onSuccess { file ->
                _buildState.update { cur ->
                    cur.copy(
                        attachedFiles = cur.attachedFiles + file,
                        statusSnackbar = "Attached ${file.displayName}",
                    )
                }
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not attach file.")
            }
        }
    }

    fun removeAttachedFile(id: String) {
        _buildState.update { current ->
            current.copy(attachedFiles = current.attachedFiles.filterNot { it.id == id })
        }
    }

    fun removeAttachedImage(id: String) {
        _buildState.update { current ->
            current.copy(attachedImages = current.attachedImages.filterNot { it.id == id })
        }
    }

    fun startNewSession(projectId: String? = null) {
        activeGenerationJob?.cancel()
        _buildState.update { current ->
            current.copy(
                activeSessionId = null,
                activeProjectId = projectId,
                sessionTitle = "New Session",
                messages = emptyList(),
                promptDraft = "",
                attachedImages = emptyList(),
                attachedFiles = emptyList(),
                isGenerating = false,
                fallbackBanner = null,
            )
        }
    }

    fun sendPrompt(overridePrompt: String? = null) {
        val state = _buildState.value
        if (state.isGenerating) return

        val basePrompt = (overridePrompt ?: state.promptDraft).trim()
        val images = state.attachedImages
        val files = state.attachedFiles
        if (basePrompt.isEmpty() && images.isEmpty() && files.isEmpty()) return

        val filesContext = if (files.isNotEmpty() && overridePrompt == null) {
            files.joinToString("\n\n") { f ->
                val clipped = f.textContent.take(60_000)
                "--- Attached file: ${f.displayName} (${f.sizeBytes} bytes) ---\n```\n$clipped\n```"
            }
        } else {
            ""
        }
        val promptText = buildString {
            if (basePrompt.isNotEmpty()) append(basePrompt)
            if (filesContext.isNotEmpty()) {
                if (isNotEmpty()) append("\n\n")
                append(filesContext)
            }
        }

        val rawHistoryTurns = state.messages
            .filter { !it.isError && it.text.isNotBlank() }
            .map { ChatTurnInput(role = if (it.role == "model") "model" else "user", text = it.text) }

        val historyTurns: List<ChatTurnInput>
        val savedTokEst: Int
        if (state.tokenSaverEnabled && rawHistoryTurns.isNotEmpty()) {
            val seenUserPrompts = mutableSetOf<String>()
            val deduped = buildList {
                var skipNextModel = false
                for (turn in rawHistoryTurns) {
                    if (turn.role == "user") {
                        val norm = turn.text.trim().lowercase().replace(Regex("\\s+"), " ")
                        if (norm.isNotEmpty() && !seenUserPrompts.add(norm)) {
                            skipNextModel = true
                            continue
                        }
                        skipNextModel = false
                        add(turn)
                    } else if (!skipNextModel) {
                        add(turn)
                    }
                }
            }
            historyTurns = deduped.takeLast(6)
            val rawChars = rawHistoryTurns.sumOf { it.text.length }
            val trimmedChars = historyTurns.sumOf { it.text.length }
            savedTokEst = ((rawChars - trimmedChars).coerceAtLeast(0) + 3) / 4
        } else {
            historyTurns = rawHistoryTurns
            savedTokEst = 0
        }

        val userBubble = ChatBubbleItem(
            id = UUID.randomUUID().toString(),
            role = "user",
            text = promptText.ifEmpty { "Analyze attached image(s)" },
            hasImage = images.isNotEmpty(),
            imageThumbnails = images.map { it.bitmap },
        )
        val modelBubbleId = UUID.randomUUID().toString()
        val placeholderBubble = ChatBubbleItem(
            id = modelBubbleId,
            role = "model",
            text = "",
            modelId = state.selectedModel.modelId,
            isStreaming = true,
        )

        val derivedTitle = if (state.messages.isEmpty()) {
            promptText.ifBlank { "Vision Prompt" }.replace('\n', ' ').take(48)
        } else {
            state.sessionTitle
        }

        _buildState.update { current ->
            current.copy(
                sessionTitle = derivedTitle,
                messages = current.messages + userBubble + placeholderBubble,
                promptDraft = if (overridePrompt == null) "" else current.promptDraft,
                attachedImages = emptyList(),
                attachedFiles = emptyList(),
                isGenerating = true,
                lastTokensSaved = savedTokEst,
                fallbackBanner = null,
            )
        }

        // Learn user's goals locally so the Linked-App AI Coach adapts automatically
        if (isolationStore != null && userId.isNotBlank() && basePrompt.length >= 8) {
            isolationStore.recordActivity(userId, basePrompt)
        }

        // Auto-detect whether the user wants a conversational answer or a real app/repo build
        val canBuildFiles = !state.selectedModel.isImageModel && state.outputMode == OutputMode.TEXT
        val autoDetectedBuild = state.composerMode == StudioComposerMode.AUTO &&
            canBuildFiles &&
            detectBuildIntent(basePrompt)
        val isBuildAppMode = canBuildFiles && (
            state.composerMode == StudioComposerMode.BUILD_APP || autoDetectedBuild
        )
        val linkedProject = (projectsState.value as? UiDataState.Success)?.data
            ?.firstOrNull { it.id == state.activeProjectId }
        val effectiveSystemInstruction = buildString {
            when {
                isBuildAppMode -> append(
                    "You are an expert AI coding & app-building assistant (like Claude Artifacts & Google AI Studio Build). " +
                        "Immediately create or edit the complete, working files requested — no placeholders, TODOs, or filler.\n" +
                        "Output rules:\n" +
                        "1. Start line 1 with: `APP_NAME: <Short 2-4 Word Name>`\n" +
                        "2. Write 1–2 concise sentences explaining what you built or changed.\n" +
                        "3. Put every complete source file in its own fenced markdown code block with its exact file path on line 1 (e.g. `// src/App.kt` or `<!-- index.html -->`).\n" +
                        "4. For web/HTML apps, output a single self-contained `index.html` with inline CSS/JS when possible so it previews live right inside the app.\n" +
                        "5. Default to Kotlin + Jetpack Compose + Material 3 unless the user asks for web/HTML/API/another stack."
                )
                state.composerMode == StudioComposerMode.AUTO -> append(
                    "You are Studio Mobile, a sharp, helpful AI assistant (like ChatGPT & Claude). " +
                        "Answer naturally, clearly, and concisely with clean markdown. " +
                        "If the user asks for code, a web page, or a document, wrap it cleanly in fenced code blocks with the filename on line 1 so it becomes an interactive Artifact."
                )
            }
            if (state.systemInstruction.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append(state.systemInstruction.trim())
            }
            if (state.tokenSaverEnabled) {
                if (isNotEmpty()) append("\n\n")
                append(
                    "Infer the user's real goal from context and deliver superior, complete, ready-to-use output on the first pass using minimum tokens. " +
                        "Never repeat earlier answers, restate the prompt, add filler intros/outros, or ask unnecessary/repetitive clarifying questions — " +
                        "pick the smartest default and note any key assumption in one short line. Only ask a question if strictly blocked."
                )
            }
            if (linkedProject != null) {
                val isoCfg = _isolationConfigs.value[linkedProject.id]
                if (isNotEmpty()) append("\n\n")
                append(ProjectIsolationStore.isolationSystemPromptSnippet(linkedProject.name, isoCfg))
            }
        }

        val connectedRepoTarget = if (canBuildFiles && state.repoModeEnabled && state.composerMode != StudioComposerMode.CHAT) {
            repoTargetProvider?.invoke()
        } else null
        val wantsStandaloneWebDemo = basePrompt.lowercase().let { p ->
            ("single html" in p || "single-file" in p || "html page" in p || "landing page" in p) &&
                !p.contains("repo") && !p.contains("commit") && !p.contains("push")
        }
        val useAutonomousAgent = connectedRepoTarget != null &&
            !wantsStandaloneWebDemo &&
            (state.composerMode == StudioComposerMode.AUTO || state.composerMode == StudioComposerMode.BUILD_APP) &&
            detectAgentIntent(basePrompt, hasPriorContext = historyTurns.isNotEmpty())

        if (useAutonomousAgent && connectedRepoTarget != null) {
            activeGenerationJob = viewModelScope.launch {
                _buildState.update {
                    it.copy(buildStepLabel = "Agent scanning ${connectedRepoTarget.repo.name}…")
                }
                val startTime = System.currentTimeMillis()
                val res = studioAgentEngine.execute(
                    goal = promptText,
                    recentHistory = historyTurns,
                    repoTarget = connectedRepoTarget,
                    modelSpec = state.selectedModel,
                    thinkingOption = state.thinkingOption,
                    autoCommit = state.autoCommitRepo,
                    onStepUpdate = { steps, statusLabel ->
                        _buildState.update { cur ->
                            cur.copy(
                                buildStepLabel = statusLabel,
                                messages = cur.messages.map { msg ->
                                    if (msg.id == modelBubbleId) {
                                        msg.copy(agentSteps = steps, isStreaming = true)
                                    } else msg
                                },
                            )
                        }
                    },
                )
                val latency = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
                res.onSuccess { agentOut ->
                    if (agentOut.workflowTriggered) {
                        onApkBuildDispatched?.invoke()
                    }
                    val snack = when {
                        agentOut.workflowTriggered && agentOut.commitSha != null ->
                            "Committed ${agentOut.commitSha.take(7)} & started APK build!"
                        agentOut.commitSha != null ->
                            "Committed ${agentOut.writtenFiles.size} file(s) to ${agentOut.repoFullName} (${agentOut.commitSha.take(7)})!"
                        agentOut.workflowTriggered ->
                            "APK build started on ${agentOut.repoFullName}!"
                        agentOut.writtenFiles.isNotEmpty() ->
                            "Staged ${agentOut.writtenFiles.size} file(s) — tap Commit below."
                        else -> null
                    }
                    _buildState.update { cur ->
                        cur.copy(
                            isGenerating = false,
                            buildStepLabel = null,
                            statusSnackbar = snack ?: cur.statusSnackbar,
                            messages = cur.messages.map { msg ->
                                if (msg.id == modelBubbleId) {
                                    msg.copy(
                                        text = agentOut.summary,
                                        modelId = state.selectedModel.modelId,
                                        latencyMs = latency,
                                        isStreaming = false,
                                        isError = false,
                                        agentSteps = agentOut.steps,
                                        builtProjectName = connectedRepoTarget.repo.name,
                                        repoFullName = agentOut.repoFullName,
                                        repoBranch = agentOut.repoBranch,
                                        repoCommitMessage = agentOut.commitMessage,
                                        repoCommitSha = agentOut.commitSha,
                                        repoCommitUrl = agentOut.commitUrl,
                                        repoChanges = agentOut.fileChanges,
                                        pendingRepoFiles = if (agentOut.commitSha == null) agentOut.writtenFiles else emptyList(),
                                        repoWorkflowTriggered = agentOut.workflowTriggered,
                                    )
                                } else msg
                            },
                        )
                    }
                    autoSaveActiveSession()
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    markBubbleError(modelBubbleId, err.localizedMessage ?: "Agent run failed.")
                }
            }
            return
        }

        val repoTarget = if (isBuildAppMode && state.repoModeEnabled) {
            connectedRepoTarget
        } else null

        if (isBuildAppMode) {
            _buildState.update {
                it.copy(
                    buildStepLabel = if (repoTarget != null) {
                        "Reading ${repoTarget.repo.name} file tree…"
                    } else {
                        "Planning & writing app files…"
                    }
                )
            }
        }

        val params = GenerationParams(
            modelSpec = state.selectedModel,
            thinkingOption = state.thinkingOption,
            systemInstruction = effectiveSystemInstruction,
            temperature = state.temperature,
            topP = state.topP,
            maxOutputTokens = if (isBuildAppMode) maxOf(state.maxOutputTokens, 12288) else maxOf(state.maxOutputTokens, 8192),
            outputMode = state.outputMode,
            schemaFields = state.schemaFields,
            enableGoogleSearch = state.enableGoogleSearch,
            enableUrlContext = state.enableUrlContext,
            enableCodeExecution = state.enableCodeExecution,
        )

        if (state.selectedModel.isImageModel) {
            activeGenerationJob = viewModelScope.launch {
                val res = geminiRepository.generateImage(
                    modelSpec = state.selectedModel,
                    promptText = promptText,
                    attachedBitmaps = images.map { it.bitmap },
                    aspectRatio = state.imageAspectRatio,
                    imageSize = state.imageSize,
                )
                res.onSuccess { imgResult ->
                    _buildState.update { cur ->
                        cur.copy(
                            isGenerating = false,
                            messages = cur.messages.map { msg ->
                                if (msg.id == modelBubbleId) {
                                    msg.copy(
                                        text = imgResult.captionText.ifBlank {
                                            "Generated with ${GeminiModelSpec.byId(imgResult.modelIdUsed).displayName} (${state.imageAspectRatio.label}, ${state.imageSize.label})"
                                        },
                                        modelId = imgResult.modelIdUsed,
                                        latencyMs = imgResult.latencyMs,
                                        generatedBitmap = imgResult.bitmap,
                                        isStreaming = false,
                                        isError = false,
                                    )
                                } else msg
                            },
                        )
                    }
                }.onFailure { err ->
                    val rawMsg = err.localizedMessage ?: err.message ?: "Image generation failed."
                    markBubbleError(modelBubbleId, rawMsg)
                }
            }
            return
        }

        activeGenerationJob = viewModelScope.launch {
            val accumulator = StringBuilder()
            try {
                // Step 1: Read real GitHub repo tree & relevant files when repo-aware Build mode is active
                var loadedRepoFiles: Map<String, String> = emptyMap()
                var effectivePromptForRun = promptText
                var effectiveParams = params
                if (repoTarget != null) {
                    val treeResult = gitHubRepository.fetchRepoTreePaths(
                        token = repoTarget.token,
                        owner = repoTarget.repo.owner.login,
                        repo = repoTarget.repo.name,
                        branch = repoTarget.branch,
                    )
                    val treePaths = treeResult.getOrNull().orEmpty()
                    if (treePaths.isNotEmpty()) {
                        val pickedPaths = RepoAgentHelper.pickRelevantFiles(
                            prompt = basePrompt,
                            treePaths = treePaths,
                            maxFiles = 5,
                        )
                        _buildState.update {
                            it.copy(buildStepLabel = "Loading ${pickedPaths.size} file${if (pickedPaths.size == 1) "" else "s"} from ${repoTarget.repo.name}…")
                        }
                        loadedRepoFiles = gitHubRepository.fetchMultipleFiles(
                            token = repoTarget.token,
                            owner = repoTarget.repo.owner.login,
                            repo = repoTarget.repo.name,
                            branch = repoTarget.branch,
                            paths = pickedPaths,
                        )
                        val repoContext = RepoAgentHelper.buildRepoContextPrompt(
                            repoFullName = repoTarget.repo.fullName,
                            branch = repoTarget.branch,
                            treePaths = treePaths,
                            fileContents = loadedRepoFiles,
                        )
                        effectivePromptForRun = "$repoContext\n\n### User Request\n$promptText"
                        effectiveParams = params.copy(
                            systemInstruction = params.systemInstruction +
                                "\n\nREPO-AWARE EDIT RULES:\n" +
                                "- You are editing the REAL connected GitHub repository above.\n" +
                                "- Reuse existing package names, imports, theme colors, helpers, and architecture.\n" +
                                "- Use the EXACT relative file path from the repository tree as line 1 of every code block (e.g. `// app/src/main/java/...`).\n" +
                                "- Output only files you create or modify — complete, compile-ready contents with no ellipsis/TODO stubs."
                        )
                    }
                    _buildState.update {
                        it.copy(buildStepLabel = "Writing edits for ${repoTarget.repo.name}…")
                    }
                }

                geminiRepository.streamReply(
                    history = historyTurns,
                    promptText = effectivePromptForRun,
                    attachedBitmaps = images.map { it.bitmap },
                    params = effectiveParams,
                ).collect { event ->
                    when (event) {
                        is StreamChunkEvent.FallbackNotice -> {
                            _buildState.update { cur ->
                                cur.copy(
                                    fallbackBanner = "Switched to ${GeminiModelSpec.byId(event.toModelId).shortBadge} due to transient demand.",
                                    messages = cur.messages.map { msg ->
                                        if (msg.id == modelBubbleId) msg.copy(modelId = event.toModelId) else msg
                                    },
                                )
                            }
                        }
                        is StreamChunkEvent.Delta -> {
                            accumulator.append(event.text)
                            val snapshotText = accumulator.toString()
                            _buildState.update { cur ->
                                cur.copy(
                                    messages = cur.messages.map { msg ->
                                        if (msg.id == modelBubbleId) {
                                            msg.copy(text = snapshotText, modelId = event.activeModelId, isStreaming = true)
                                        } else {
                                            msg
                                        }
                                    }
                                )
                            }
                        }
                        is StreamChunkEvent.Done -> {
                            val finalBody = event.fullText.ifBlank { "Model returned an empty response." }
                            val emptyErr = event.fullText.isBlank()
                            val extractedBlocks = if (isBuildAppMode && !emptyErr) {
                                StarterCatalog.extractCodeBlocks(finalBody)
                            } else emptyList()

                            if (isBuildAppMode && extractedBlocks.isNotEmpty()) {
                                val appName = Regex("(?m)^\\s*APP_NAME:\\s*(.+)$")
                                    .find(finalBody)?.groupValues?.get(1)?.trim()?.take(36)
                                    ?.takeIf { it.isNotBlank() }
                                    ?: linkedProject?.name
                                    ?: basePrompt.split(Regex("\\s+")).take(3).joinToString(" ")
                                        .replace(Regex("[^a-zA-Z0-9 ]"), "").trim()
                                        .ifBlank { "Built App" }
                                val detectedStack = detectProjectStack(basePrompt, extractedBlocks)
                                _buildState.update { cur ->
                                    cur.copy(
                                        buildStepLabel = "Saving ${extractedBlocks.size} files to \"$appName\"…",
                                        lastTotalTokens = event.totalTokens ?: cur.lastTotalTokens,
                                        messages = cur.messages.map { msg ->
                                            if (msg.id == modelBubbleId) {
                                                msg.copy(
                                                    text = finalBody,
                                                    modelId = event.modelIdUsed,
                                                    latencyMs = event.latencyMs,
                                                    groundingSources = event.groundingSources,
                                                    isStreaming = false,
                                                    isError = false,
                                                    hitMaxTokens = event.hitMaxTokens,
                                                )
                                            } else msg
                                        },
                                    )
                                }

                                // Auto-create or reuse isolated Project and save every built file
                                val targetProjId = linkedProject?.id ?: run {
                                    val created = repository.createProject(
                                        name = appName,
                                        description = basePrompt.take(180),
                                        stack = detectedStack,
                                        defaultModelId = event.modelIdUsed,
                                    ).getOrNull()
                                    if (created != null) {
                                        val cfg = ProjectIsolationConfig(
                                            projectId = created,
                                            dbMode = if (detectedStack == ProjectStack.ANDROID) {
                                                AppDatabaseMode.ROOM_LOCAL
                                            } else {
                                                AppDatabaseMode.FIRESTORE_SEPARATE
                                            },
                                            dbNamespace = ProjectIsolationStore.generateDbNamespace(appName),
                                        )
                                        if (isolationStore != null && userId.isNotBlank()) {
                                            isolationStore.saveConfig(userId, cfg)
                                            _isolationConfigs.value = isolationStore.loadAllConfigs(userId)
                                        } else {
                                            _isolationConfigs.update { it + (created to cfg) }
                                        }
                                        val manifest = ProjectIsolationStore.buildIsolationManifest(appName, detectedStack.label, cfg)
                                        repository.saveProjectFile(
                                            projectId = created,
                                            existingFileId = null,
                                            path = "DATABASE_ISOLATION.md",
                                            language = "markdown",
                                            content = manifest,
                                        )
                                    }
                                    created
                                }

                                val savedPaths = mutableListOf<String>()
                                if (targetProjId != null) {
                                    for (block in extractedBlocks) {
                                        repository.saveProjectFile(
                                            projectId = targetProjId,
                                            existingFileId = null,
                                            path = block.suggestedPath,
                                            language = block.language,
                                            content = block.code,
                                        ).onSuccess { savedPaths.add(block.suggestedPath) }
                                    }
                                    selectProject(targetProjId)
                                }

                                val repoFiles = if (repoTarget != null) {
                                    extractedBlocks.mapNotNull { block ->
                                        val cleanPath = RepoAgentHelper.sanitizeRepoPath(block.suggestedPath)
                                            ?: return@mapNotNull null
                                        ProjectFile(
                                            path = cleanPath,
                                            language = block.language,
                                            content = block.code,
                                        )
                                    }
                                } else emptyList()
                                val repoChanges = if (repoTarget != null) {
                                    repoFiles.map { pf ->
                                        RepoAgentHelper.computeLineChange(
                                            path = pf.path,
                                            oldContent = loadedRepoFiles[pf.path],
                                            newContent = pf.content,
                                        )
                                    }
                                } else emptyList()
                                val commitMsg = if (repoTarget != null && repoFiles.isNotEmpty()) {
                                    RepoAgentHelper.buildCommitMessage(basePrompt, repoFiles)
                                } else null

                                var autoCommitSha: String? = null
                                var autoCommitUrl: String? = null
                                var autoCommitError: String? = null
                                if (repoTarget != null && repoFiles.isNotEmpty() && state.autoCommitRepo) {
                                    _buildState.update {
                                        it.copy(buildStepLabel = "Committing ${repoFiles.size} files to ${repoTarget.repo.name}…")
                                    }
                                    gitHubRepository.pushFiles(
                                        token = repoTarget.token,
                                        repo = repoTarget.repo,
                                        branch = repoTarget.branch,
                                        commitMessage = commitMsg ?: "feat(studio): update files",
                                        files = repoFiles,
                                    ).onSuccess { res ->
                                        autoCommitSha = res.commitSha
                                        autoCommitUrl = res.commitUrl
                                    }.onFailure { err ->
                                        autoCommitError = err.localizedMessage ?: "Auto-commit failed."
                                    }
                                }

                                val snackText = when {
                                    autoCommitSha != null ->
                                        "Committed ${repoFiles.size} files to ${repoTarget?.repo?.name} (${autoCommitSha.orEmpty().take(7)})!"
                                    autoCommitError != null ->
                                        "Saved locally, commit failed: $autoCommitError"
                                    repoTarget != null && repoFiles.isNotEmpty() ->
                                        "Ready to commit ${repoFiles.size} file${if (repoFiles.size == 1) "" else "s"} to ${repoTarget.repo.name}"
                                    targetProjId != null ->
                                        "Built \"$appName\" — saved ${savedPaths.size} files to Projects!"
                                    else ->
                                        "Generated ${extractedBlocks.size} files — tap Save All to store in a project."
                                }

                                _buildState.update { cur ->
                                    cur.copy(
                                        isGenerating = false,
                                        buildStepLabel = null,
                                        activeProjectId = targetProjId ?: cur.activeProjectId,
                                        statusSnackbar = snackText,
                                        messages = cur.messages.map { msg ->
                                            if (msg.id == modelBubbleId) {
                                                msg.copy(
                                                    builtProjectId = targetProjId,
                                                    builtProjectName = appName,
                                                    builtFiles = if (savedPaths.isNotEmpty()) savedPaths else extractedBlocks.map { it.suggestedPath },
                                                    repoFullName = repoTarget?.repo?.fullName,
                                                    repoBranch = repoTarget?.branch,
                                                    repoCommitMessage = commitMsg,
                                                    repoCommitSha = autoCommitSha,
                                                    repoCommitUrl = autoCommitUrl,
                                                    repoChanges = repoChanges,
                                                    pendingRepoFiles = if (autoCommitSha == null) repoFiles else emptyList(),
                                                )
                                            } else msg
                                        },
                                    )
                                }
                                autoSaveActiveSession()
                            } else {
                                _buildState.update { cur ->
                                    cur.copy(
                                        isGenerating = false,
                                        buildStepLabel = null,
                                        lastTotalTokens = event.totalTokens ?: cur.lastTotalTokens,
                                        messages = cur.messages.map { msg ->
                                            if (msg.id == modelBubbleId) {
                                                msg.copy(
                                                    text = finalBody,
                                                    modelId = event.modelIdUsed,
                                                    latencyMs = event.latencyMs,
                                                    groundingSources = event.groundingSources,
                                                    isStreaming = false,
                                                    isError = emptyErr,
                                                    hitMaxTokens = event.hitMaxTokens,
                                                )
                                            } else {
                                                msg
                                            }
                                        },
                                    )
                                }
                                if (!emptyErr) autoSaveActiveSession()
                            }
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Generation timed out", e)
                if (accumulator.isNotEmpty()) {
                    _buildState.update { cur ->
                        cur.copy(
                            isGenerating = false,
                            buildStepLabel = null,
                            messages = cur.messages.map { msg ->
                                if (msg.id == modelBubbleId) {
                                    msg.copy(text = accumulator.toString(), isStreaming = false, hitMaxTokens = true)
                                } else msg
                            },
                        )
                    }
                } else {
                    markBubbleError(modelBubbleId, "Generation timed out. Try Flash-Lite or shorten your prompt.")
                }
            } catch (e: CancellationException) {
                _buildState.update { cur ->
                    cur.copy(
                        isGenerating = false,
                        buildStepLabel = null,
                        messages = cur.messages.map { msg ->
                            if (msg.id == modelBubbleId) {
                                msg.copy(
                                    text = accumulator.toString().ifBlank { "Stopped." },
                                    isStreaming = false,
                                )
                            } else {
                                msg
                            }
                        },
                    )
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini generation error", e)
                val rawMsg = e.localizedMessage ?: e.message ?: "Generation failed. Check connection and try again."
                val lower = rawMsg.lowercase()
                val isMaxTokens = "max_tokens" in lower || e.javaClass.simpleName.contains("ResponseStopped", ignoreCase = true)
                if (isMaxTokens && accumulator.isNotEmpty()) {
                    _buildState.update { cur ->
                        cur.copy(
                            isGenerating = false,
                            buildStepLabel = null,
                            messages = cur.messages.map { msg ->
                                if (msg.id == modelBubbleId) {
                                    msg.copy(text = accumulator.toString(), isStreaming = false, isError = false, hitMaxTokens = true)
                                } else msg
                            },
                        )
                    }
                    autoSaveActiveSession()
                    return@launch
                }
                val displayMsg = if ("app check" in lower || "app id" in lower || "attestation" in lower || "403" in lower) {
                    "$rawMsg\n\nThis phone's debug token isn't registered with Firebase App Check yet. Copy the token below, register it in Firebase Console → App Check → Apps → Manage debug tokens, then tap Retry."
                } else if (isMaxTokens) {
                    "Output exceeded length limit before finishing. Tap Retry or try asking for smaller steps."
                } else {
                    rawMsg
                }
                markBubbleError(modelBubbleId, displayMsg)
            }
        }
    }

    private fun markBubbleError(bubbleId: String, message: String) {
        _buildState.update { cur ->
            cur.copy(
                isGenerating = false,
                buildStepLabel = null,
                messages = cur.messages.map { msg ->
                    if (msg.id == bubbleId) {
                        msg.copy(text = message, isStreaming = false, isError = true)
                    } else {
                        msg
                    }
                },
            )
        }
    }

    private fun detectBuildIntent(prompt: String): Boolean {
        val lower = prompt.lowercase()
        val hasFileRef = Regex("""\b[\w-]+\.(kt|kts|xml|tsx|jsx|ts|js|html|css|py|go|sql|json)\b""").containsMatchIn(lower)
        if (hasFileRef) return true
        val strongPhrases = listOf(
            "build an app", "build app", "create an app", "create app", "make an app", "make app",
            "build a web", "build website", "create a web", "create website", "make a website",
            "landing page", "dashboard", "calculator app", "todo app", "portfolio site",
            "html page", "single html", "web app", "android app", "compose screen",
            "edit the repo", "update the repo", "fix the bug in", "fix bug in", "commit this",
            "add a feature", "add feature", "refactor ", "implement ", "generate files",
            "scaffold", "create a game", "make a game", "build a game",
        )
        return strongPhrases.any { lower.contains(it) }
    }

    private fun detectAgentIntent(prompt: String, hasPriorContext: Boolean): Boolean {
        val lower = prompt.trim().lowercase()
        val actionPhrases = listOf(
            "get the changes done", "do the changes", "make the changes", "apply the changes",
            "apply changes", "apply this", "apply it", "do it", "ship it", "commit", "push",
            "build apk", "build the apk", "trigger build", "release apk",
            "edit the repo", "update the repo", "modify the repo", "check the repo",
            "scan the repo", "inspect the repo", "fix the bug", "fix this bug", "fix it",
            "list files", "read file", "update ", "refactor ", "implement ",
        )
        if (actionPhrases.any { lower.contains(it) }) return true
        val hasFileRef = Regex("""\b[\w-]+\.(kt|kts|xml|tsx|jsx|ts|js|html|css|py|go|sql|json|yml|yaml|md)\b""").containsMatchIn(lower)
        if (hasFileRef && (lower.contains("edit") || lower.contains("update") || lower.contains("fix") || lower.contains("change") || lower.contains("read"))) {
            return true
        }
        return hasPriorContext && (lower == "go ahead" || lower == "proceed" || lower == "yes do it" || lower == "yes please" || lower == "done?")
    }

    fun continueTruncatedReply(bubbleId: String) {
        val state = _buildState.value
        if (state.isGenerating) return
        val target = state.messages.firstOrNull { it.id == bubbleId } ?: return
        if (target.text.isBlank()) return

        val baseText = target.text
        val tailAnchor = baseText.takeLast(600)
        _buildState.update { cur ->
            cur.copy(
                isGenerating = true,
                buildStepLabel = "Continuing response…",
                messages = cur.messages.map { msg ->
                    if (msg.id == bubbleId) msg.copy(isStreaming = true, hitMaxTokens = false) else msg
                },
            )
        }

        activeGenerationJob = viewModelScope.launch {
            val extra = StringBuilder()
            try {
                val params = GenerationParams(
                    modelSpec = state.selectedModel,
                    thinkingOption = state.thinkingOption,
                    systemInstruction = "Continue seamlessly from the exact point where your previous message stopped. Do NOT repeat text that was already written and do NOT add preamble.",
                    temperature = state.temperature,
                    topP = state.topP,
                    maxOutputTokens = maxOf(state.maxOutputTokens, 12288),
                    outputMode = OutputMode.TEXT,
                )
                val prompt = "Continue directly after this ending snippet (without repeating it):\n\n$tailAnchor"
                geminiRepository.streamReply(
                    history = emptyList(),
                    promptText = prompt,
                    attachedBitmaps = emptyList(),
                    params = params,
                ).collect { ev ->
                    when (ev) {
                        is StreamChunkEvent.Delta -> {
                            extra.append(ev.text)
                            val merged = baseText + extra.toString()
                            _buildState.update { cur ->
                                cur.copy(
                                    messages = cur.messages.map { msg ->
                                        if (msg.id == bubbleId) msg.copy(text = merged, isStreaming = true) else msg
                                    },
                                )
                            }
                        }
                        is StreamChunkEvent.Done -> {
                            val merged = baseText + ev.fullText
                            _buildState.update { cur ->
                                cur.copy(
                                    isGenerating = false,
                                    buildStepLabel = null,
                                    messages = cur.messages.map { msg ->
                                        if (msg.id == bubbleId) {
                                            msg.copy(
                                                text = merged,
                                                isStreaming = false,
                                                hitMaxTokens = ev.hitMaxTokens,
                                                latencyMs = msg.latencyMs + ev.latencyMs,
                                            )
                                        } else msg
                                    },
                                )
                            }
                            autoSaveActiveSession()
                        }
                        is StreamChunkEvent.FallbackNotice -> Unit
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Continue reply failed", e)
                val merged = baseText + extra.toString()
                _buildState.update { cur ->
                    cur.copy(
                        isGenerating = false,
                        buildStepLabel = null,
                        statusSnackbar = "Couldn't continue: ${e.localizedMessage ?: "network error"}",
                        messages = cur.messages.map { msg ->
                            if (msg.id == bubbleId) msg.copy(text = merged, isStreaming = false, hitMaxTokens = true) else msg
                        },
                    )
                }
            }
        }
    }

    private fun detectProjectStack(prompt: String, blocks: List<ExtractedCodeBlock>): ProjectStack {
        val lower = prompt.lowercase()
        val exts = blocks.map { it.suggestedPath.substringAfterLast('.', "").lowercase() }.toSet()
        return when {
            "html" in exts || "tsx" in exts || "jsx" in exts || "css" in exts ||
                lower.contains("website") || lower.contains("web app") || lower.contains("react") -> ProjectStack.WEB
            "py" in exts || "go" in exts || "sql" in exts ||
                lower.contains("backend") || lower.contains("rest api") || lower.contains("server") -> ProjectStack.API
            else -> ProjectStack.ANDROID
        }
    }

    fun commitBubbleToRepo(bubbleId: String, triggerBuildApk: Boolean = false) {
        val bubble = _buildState.value.messages.firstOrNull { it.id == bubbleId } ?: return
        val files = bubble.pendingRepoFiles
        if (files.isEmpty()) {
            if (triggerBuildApk && !bubble.repoCommitSha.isNullOrBlank()) {
                triggerApkBuildForBubble(bubbleId)
            }
            return
        }
        val target = repoTargetProvider?.invoke()
        if (target == null) {
            showMessage("Connect a GitHub repository first.")
            return
        }
        viewModelScope.launch {
            _buildState.update { cur ->
                cur.copy(
                    buildStepLabel = "Committing ${files.size} file${if (files.size == 1) "" else "s"} to ${target.repo.name}…",
                    messages = cur.messages.map { if (it.id == bubbleId) it.copy(isCommittingRepo = true) else it },
                )
            }
            val commitMsg = bubble.repoCommitMessage ?: "feat(studio): update ${files.size} file(s)"
            gitHubRepository.pushFiles(
                token = target.token,
                repo = target.repo,
                branch = bubble.repoBranch ?: target.branch,
                commitMessage = commitMsg,
                files = files,
            ).onSuccess { res ->
                var workflowOk = false
                var workflowErr: String? = null
                if (triggerBuildApk) {
                    _buildState.update {
                        it.copy(buildStepLabel = "Triggering GitHub Actions APK build…")
                    }
                    gitHubRepository.triggerWorkflowDispatch(
                        token = target.token,
                        owner = target.repo.owner.login,
                        repo = target.repo.name,
                        branch = res.branch,
                        releaseNotes = commitMsg,
                    ).onSuccess {
                        workflowOk = true
                        onApkBuildDispatched?.invoke()
                    }.onFailure { err ->
                        workflowErr = err.localizedMessage ?: "Couldn't start APK build workflow."
                    }
                }
                val notice = when {
                    workflowOk -> "Committed ${res.commitSha.take(7)} & started APK build — track in Updates!"
                    workflowErr != null -> "Committed ${res.commitSha.take(7)}, but build failed: $workflowErr"
                    else -> "Committed ${files.size} files to ${res.repoFullName} (${res.commitSha.take(7)})!"
                }
                _buildState.update { cur ->
                    cur.copy(
                        buildStepLabel = null,
                        statusSnackbar = notice,
                        messages = cur.messages.map {
                            if (it.id == bubbleId) {
                                it.copy(
                                    repoCommitSha = res.commitSha,
                                    repoCommitUrl = res.commitUrl,
                                    pendingRepoFiles = emptyList(),
                                    repoWorkflowTriggered = workflowOk,
                                    isCommittingRepo = false,
                                )
                            } else it
                        },
                    )
                }
            }.onFailure { err ->
                _buildState.update { cur ->
                    cur.copy(
                        buildStepLabel = null,
                        statusSnackbar = err.localizedMessage ?: "Commit failed.",
                        messages = cur.messages.map { if (it.id == bubbleId) it.copy(isCommittingRepo = false) else it },
                    )
                }
            }
        }
    }

    fun triggerApkBuildForBubble(bubbleId: String) {
        val bubble = _buildState.value.messages.firstOrNull { it.id == bubbleId } ?: return
        val target = repoTargetProvider?.invoke()
        if (target == null) {
            showMessage("Connect a GitHub repository first.")
            return
        }
        viewModelScope.launch {
            _buildState.update { cur ->
                cur.copy(
                    buildStepLabel = "Starting APK build on ${target.repo.name}…",
                    messages = cur.messages.map { if (it.id == bubbleId) it.copy(isCommittingRepo = true) else it },
                )
            }
            gitHubRepository.triggerWorkflowDispatch(
                token = target.token,
                owner = target.repo.owner.login,
                repo = target.repo.name,
                branch = bubble.repoBranch ?: target.branch,
                releaseNotes = bubble.repoCommitMessage ?: "Studio Mobile build",
            ).onSuccess {
                onApkBuildDispatched?.invoke()
                _buildState.update { cur ->
                    cur.copy(
                        buildStepLabel = null,
                        statusSnackbar = "APK build started! You'll get notified when ready in App Updates.",
                        messages = cur.messages.map {
                            if (it.id == bubbleId) {
                                it.copy(repoWorkflowTriggered = true, isCommittingRepo = false)
                            } else it
                        },
                    )
                }
            }.onFailure { err ->
                _buildState.update { cur ->
                    cur.copy(
                        buildStepLabel = null,
                        statusSnackbar = err.localizedMessage ?: "Couldn't trigger GitHub Actions workflow.",
                        messages = cur.messages.map { if (it.id == bubbleId) it.copy(isCommittingRepo = false) else it },
                    )
                }
            }
        }
    }

    fun stopGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
    }

    fun retryLastPrompt() {
        val msgs = _buildState.value.messages
        val lastUser = msgs.lastOrNull { it.role == "user" } ?: return
        _buildState.update { cur ->
            val trimmed = if (cur.messages.lastOrNull()?.role == "model") {
                cur.messages.dropLast(1)
            } else {
                cur.messages
            }
            val withoutLastUser = if (trimmed.lastOrNull()?.id == lastUser.id) trimmed.dropLast(1) else trimmed
            cur.copy(messages = withoutLastUser)
        }
        sendPrompt(overridePrompt = lastUser.text)
    }

    fun editAndRerunUserTurn(bubbleId: String, newText: String) {
        val cleaned = newText.trim()
        if (cleaned.isEmpty() || _buildState.value.isGenerating) return
        _buildState.update { cur ->
            val idx = cur.messages.indexOfFirst { it.id == bubbleId }
            val trimmed = if (idx >= 0) cur.messages.take(idx) else cur.messages
            cur.copy(messages = trimmed)
        }
        sendPrompt(overridePrompt = cleaned)
    }

    fun deleteTurn(bubbleId: String) {
        _buildState.update { cur ->
            cur.copy(messages = cur.messages.filterNot { it.id == bubbleId })
        }
    }

    fun setCompareLeftModel(spec: GeminiModelSpec) {
        _buildState.update { cur ->
            cur.copy(compareState = cur.compareState.copy(left = cur.compareState.left.copy(model = spec)))
        }
    }

    fun setCompareRightModel(spec: GeminiModelSpec) {
        _buildState.update { cur ->
            cur.copy(compareState = cur.compareState.copy(right = cur.compareState.right.copy(model = spec)))
        }
    }

    fun runModelCompare(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _buildState.value.compareState.isRunning) return
        val curState = _buildState.value
        val leftSpec = curState.compareState.left.model
        val rightSpec = curState.compareState.right.model

        _buildState.update { cur ->
            cur.copy(
                compareState = cur.compareState.copy(
                    prompt = clean,
                    isRunning = true,
                    left = CompareSlotState(model = leftSpec, isLoading = true),
                    right = CompareSlotState(model = rightSpec, isLoading = true),
                )
            )
        }

        fun launchSlot(spec: GeminiModelSpec, isLeft: Boolean) {
            viewModelScope.launch {
                val buf = StringBuilder()
                val params = GenerationParams(
                    modelSpec = spec,
                    thinkingOption = spec.defaultThinkingLevel,
                    systemInstruction = curState.systemInstruction,
                    temperature = curState.temperature,
                    topP = curState.topP,
                    maxOutputTokens = curState.maxOutputTokens.coerceAtLeast(1024),
                    outputMode = OutputMode.TEXT,
                    enableGoogleSearch = curState.enableGoogleSearch,
                    enableUrlContext = curState.enableUrlContext,
                )
                try {
                    geminiRepository.streamReply(
                        history = emptyList(),
                        promptText = clean,
                        attachedBitmaps = emptyList(),
                        params = params,
                    ).collect { ev ->
                        when (ev) {
                            is StreamChunkEvent.Delta -> {
                                buf.append(ev.text)
                                val snap = buf.toString()
                                _buildState.update { c ->
                                    val cs = c.compareState
                                    val updated = if (isLeft) {
                                        cs.copy(left = cs.left.copy(text = snap, isLoading = true))
                                    } else {
                                        cs.copy(right = cs.right.copy(text = snap, isLoading = true))
                                    }
                                    c.copy(compareState = updated)
                                }
                            }
                            is StreamChunkEvent.Done -> {
                                _buildState.update { c ->
                                    val cs = c.compareState
                                    val updated = if (isLeft) {
                                        cs.copy(left = cs.left.copy(text = ev.fullText, latencyMs = ev.latencyMs, isLoading = false))
                                    } else {
                                        cs.copy(right = cs.right.copy(text = ev.fullText, latencyMs = ev.latencyMs, isLoading = false))
                                    }
                                    c.copy(
                                        compareState = updated.copy(
                                            isRunning = updated.left.isLoading || updated.right.isLoading
                                        )
                                    )
                                }
                            }
                            is StreamChunkEvent.FallbackNotice -> Unit
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val errText = e.localizedMessage ?: "Compare request failed."
                    _buildState.update { c ->
                        val cs = c.compareState
                        val updated = if (isLeft) {
                            cs.copy(left = cs.left.copy(isLoading = false, error = errText))
                        } else {
                            cs.copy(right = cs.right.copy(isLoading = false, error = errText))
                        }
                        c.copy(
                            compareState = updated.copy(
                                isRunning = updated.left.isLoading || updated.right.isLoading
                            )
                        )
                    }
                }
            }
        }

        launchSlot(leftSpec, isLeft = true)
        launchSlot(rightSpec, isLeft = false)
    }

    fun adoptCompareWinner(prompt: String, answer: String, modelId: String, latencyMs: Long) {
        val userBubble = ChatBubbleItem(id = UUID.randomUUID().toString(), role = "user", text = prompt)
        val modelBubble = ChatBubbleItem(
            id = UUID.randomUUID().toString(),
            role = "model",
            text = answer,
            modelId = modelId,
            latencyMs = latencyMs,
        )
        _buildState.update { cur ->
            val title = if (cur.messages.isEmpty()) prompt.replace('\n', ' ').take(48) else cur.sessionTitle
            cur.copy(
                sessionTitle = title,
                messages = cur.messages + userBubble + modelBubble,
                statusSnackbar = "Added ${GeminiModelSpec.byId(modelId, cur.catalogSync.syncedModels).shortBadge} answer to session",
            )
        }
    }

    fun applyTemplateToBuild(template: PromptTemplate) {
        val spec = GeminiModelSpec.byId(template.recommendedModel)
        _buildState.update { cur ->
            cur.copy(
                selectedModel = spec,
                thinkingOption = spec.defaultThinkingLevel,
                systemInstruction = template.systemInstruction,
                outputMode = template.outputModeEnum(),
                promptDraft = template.promptText,
                statusSnackbar = "Loaded \"${template.title}\"",
            )
        }
    }

    fun loadCustomPrompt(title: String, promptText: String, systemInstruction: String = "") {
        _buildState.update { cur ->
            cur.copy(
                systemInstruction = if (systemInstruction.isNotBlank()) systemInstruction else cur.systemInstruction,
                promptDraft = promptText,
                statusSnackbar = "Loaded \"$title\"",
            )
        }
    }

    fun enhancePromptDraft() {
        val current = _buildState.value
        if (current.isEnhancingPrompt || current.isGenerating) return
        val draft = current.promptDraft
        viewModelScope.launch {
            _buildState.update { it.copy(isEnhancingPrompt = true) }
            geminiRepository.enhancePrompt(draft)
                .onSuccess { improved ->
                    _buildState.update {
                        it.copy(
                            isEnhancingPrompt = false,
                            promptDraft = improved,
                            statusSnackbar = if (draft.isBlank()) "Generated a ready-to-build app prompt!" else "Prompt enhanced with design & database details!",
                        )
                    }
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Could not enhance prompt."
                    _buildState.update {
                        it.copy(
                            isEnhancingPrompt = false,
                            statusSnackbar = "Auto-Prompt error: $msg",
                        )
                    }
                }
        }
    }

    fun linkProjectToBuild(project: StudioProject?) {
        _buildState.update {
            it.copy(
                activeProjectId = project?.id,
                coachSuggestions = if (project?.id == it.activeProjectId) it.coachSuggestions else emptyList(),
                coachError = null,
            )
        }
        if (project != null) {
            _selectedProjectId.value = project.id
            if (isolationStore != null && userId.isNotBlank()) {
                isolationStore.recordActivity(userId, "Working on ${project.name} (${project.stackEnum().shortLabel})")
            }
            refreshCoachSuggestions(project)
        }
    }

    fun refreshCoachSuggestions(project: StudioProject) {
        if (_buildState.value.isLoadingCoach) return
        val isoCfg = _isolationConfigs.value[project.id]
        val dbSummary = isoCfg?.shortDescription()
            ?: "Separate standalone database (never share a pooled DB across apps)"
        val signals = if (isolationStore != null && userId.isNotBlank()) {
            isolationStore.getRecentSignals(userId)
        } else {
            emptyList()
        }
        viewModelScope.launch {
            _buildState.update { it.copy(isLoadingCoach = true, coachError = null) }
            geminiRepository.suggestForLinkedApp(
                projectName = project.name,
                stackLabel = project.stackEnum().label,
                description = project.description,
                dbSummary = dbSummary,
                repoName = project.githubRepoFullName,
                recentSignals = signals,
            ).onSuccess { list ->
                _buildState.update {
                    it.copy(
                        isLoadingCoach = false,
                        coachSuggestions = list,
                        coachError = null,
                    )
                }
            }.onFailure { err ->
                _buildState.update {
                    it.copy(
                        isLoadingCoach = false,
                        coachError = err.localizedMessage ?: "Couldn't load AI Coach suggestions.",
                    )
                }
            }
        }
    }

    fun applyCoachSuggestion(suggestion: CoachSuggestion) {
        if (isolationStore != null && userId.isNotBlank()) {
            isolationStore.recordActivity(userId, suggestion.title)
        }
        _buildState.update {
            it.copy(
                promptDraft = suggestion.prompt,
                statusSnackbar = "Coach loaded \"${suggestion.title}\"",
            )
        }
    }

    fun loadFileIntoBuildPrompt(fileName: String, content: String) {
        val prompt = "Analyze and improve this file (`$fileName`):\n\n```\n${content.take(60_000)}\n```"
        _buildState.update { cur ->
            cur.copy(promptDraft = prompt, statusSnackbar = "Loaded $fileName into prompt")
        }
    }

    // --- CLOUD SESSIONS ---
    fun saveCurrentSession(titleOverride: String? = null, projectIdOverride: String? = null) {
        val state = _buildState.value
        if (state.messages.isEmpty()) {
            showMessage("Send a message before saving the session.")
            return
        }
        val title = titleOverride?.trim().takeIf { !it.isNullOrBlank() } ?: state.sessionTitle
        val projectId = projectIdOverride ?: state.activeProjectId
        val msgs = state.messages.filter { !it.isError && it.text.isNotBlank() }.map {
            SessionMessage(
                role = it.role,
                text = it.text,
                modelName = it.modelId,
                hasImage = it.hasImage,
                latencyMs = it.latencyMs,
            )
        }
        viewModelScope.launch {
            repository.saveSessionWithMessages(
                sessionId = state.activeSessionId,
                projectId = projectId,
                title = title,
                modelName = state.selectedModel.modelId,
                thinkingOption = state.thinkingOption,
                systemInstruction = state.systemInstruction,
                temperature = state.temperature.toDouble(),
                outputMode = state.outputMode,
                messages = msgs,
            ).onSuccess { savedId ->
                _buildState.update {
                    it.copy(
                        activeSessionId = savedId,
                        activeProjectId = projectId,
                        sessionTitle = title,
                        statusSnackbar = "Session saved to cloud",
                    )
                }
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to save session")
            }
        }
    }

    private fun autoSaveActiveSession() {
        val state = _buildState.value
        val validMessages = state.messages.filter { !it.isError && !it.isStreaming && it.text.isNotBlank() }
        if (validMessages.size < 2) return
        val sessionMsgs = validMessages.map {
            SessionMessage(
                role = it.role,
                text = it.text,
                modelName = it.modelId,
                hasImage = it.hasImage,
                latencyMs = it.latencyMs,
            )
        }
        viewModelScope.launch {
            repository.saveSessionWithMessages(
                sessionId = state.activeSessionId,
                projectId = state.activeProjectId,
                title = state.sessionTitle.ifBlank { "New Chat" },
                modelName = state.selectedModel.modelId,
                thinkingOption = state.thinkingOption,
                systemInstruction = state.systemInstruction,
                temperature = state.temperature.toDouble(),
                outputMode = state.outputMode,
                messages = sessionMsgs,
            ).onSuccess { savedId ->
                _buildState.update { cur ->
                    if (cur.activeSessionId.isNullOrBlank()) cur.copy(activeSessionId = savedId) else cur
                }
            }
        }
    }

    fun openSession(session: PromptSession) {
        viewModelScope.launch {
            repository.loadSessionMessages(session.id)
                .onSuccess { msgs ->
                    val spec = GeminiModelSpec.byId(session.modelName, _buildState.value.catalogSync.syncedModels)
                    _buildState.update {
                        it.copy(
                            activeSessionId = session.id,
                            activeProjectId = session.projectId,
                            sessionTitle = session.title,
                            selectedModel = spec,
                            thinkingOption = session.thinkingOption(),
                            systemInstruction = session.systemInstruction,
                            temperature = session.temperature.toFloat().coerceIn(0f, 2f),
                            outputMode = session.outputModeEnum(),
                            messages = msgs.map { m ->
                                ChatBubbleItem(
                                    id = m.id.ifBlank { UUID.randomUUID().toString() },
                                    role = m.role,
                                    text = m.text,
                                    modelId = m.modelName,
                                    latencyMs = m.latencyMs,
                                    hasImage = m.hasImage,
                                )
                            },
                            isGenerating = false,
                            fallbackBanner = null,
                        )
                    }
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Failed to open session")
                }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
                .onSuccess {
                    if (_buildState.value.activeSessionId == sessionId) {
                        startNewSession()
                    }
                    showMessage("Session deleted")
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Failed to delete session")
                }
        }
    }

    // --- PROJECTS & FILES ---
    fun selectProject(projectId: String?) {
        _selectedProjectId.value = projectId
        activeFilesJob?.cancel()
        if (projectId.isNullOrBlank()) {
            _projectFilesState.value = UiDataState.Success(emptyList())
            return
        }
        _projectFilesState.value = UiDataState.Loading
        activeFilesJob = viewModelScope.launch {
            repository.observeProjectFiles(projectId)
                .map<List<ProjectFile>, UiDataState<List<ProjectFile>>> { UiDataState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiDataState.Error(firestoreError?.message ?: error.message ?: "Failed to load files"))
                }
                .collect { state ->
                    _projectFilesState.value = state
                }
        }
    }

    fun createProject(
        name: String,
        description: String,
        stack: ProjectStack,
        dbMode: AppDatabaseMode = AppDatabaseMode.ROOM_LOCAL,
        dbNamespace: String = ProjectIsolationStore.generateDbNamespace(name),
        customHostOrProjectId: String = "",
        onCreated: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.createProject(
                name = name,
                description = description,
                stack = stack,
                defaultModelId = _buildState.value.selectedModel.modelId,
            ).onSuccess { id ->
                val cfg = ProjectIsolationConfig(
                    projectId = id,
                    dbMode = dbMode,
                    dbNamespace = dbNamespace.ifBlank { ProjectIsolationStore.generateDbNamespace(name) },
                    customHostOrProjectId = customHostOrProjectId.trim(),
                )
                if (isolationStore != null && userId.isNotBlank()) {
                    isolationStore.saveConfig(userId, cfg)
                    isolationStore.recordActivity(userId, "Created separate app $name (${dbMode.shortLabel})")
                    _isolationConfigs.value = isolationStore.loadAllConfigs(userId)
                } else {
                    _isolationConfigs.update { it + (id to cfg) }
                }
                // Auto-create isolated DB blueprint file inside the new project so it never defaults to a pooled DB
                val manifest = ProjectIsolationStore.buildIsolationManifest(name, stack.label, cfg)
                repository.saveProjectFile(
                    projectId = id,
                    existingFileId = null,
                    path = "DATABASE_ISOLATION.md",
                    language = "markdown",
                    content = manifest,
                )
                showMessage("Created separate app \"$name\" (${dbMode.shortLabel})")
                onCreated(id)
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to create project")
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
                .onSuccess {
                    if (_selectedProjectId.value == projectId) selectProject(null)
                    if (_buildState.value.activeProjectId == projectId) {
                        _buildState.update { it.copy(activeProjectId = null, coachSuggestions = emptyList()) }
                    }
                    if (isolationStore != null && userId.isNotBlank()) {
                        isolationStore.removeConfig(userId, projectId)
                        _isolationConfigs.value = isolationStore.loadAllConfigs(userId)
                    } else {
                        _isolationConfigs.update { it - projectId }
                    }
                    showMessage("Project deleted")
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Failed to delete project")
                }
        }
    }

    fun updateProjectGitHubRepo(
        projectId: String,
        repoFullName: String,
        branch: String,
    ) {
        val cleanRepo = repoFullName.trim()
        val cleanBranch = branch.trim().ifBlank { if (cleanRepo.isNotBlank()) "main" else "" }
        viewModelScope.launch {
            repository.updateProjectGitHubLink(
                projectId = projectId,
                repoFullName = cleanRepo,
                branch = cleanBranch,
                lastCommitSha = null,
            ).onSuccess {
                showMessage(
                    if (cleanRepo.isBlank()) "Unlinked GitHub repository from app"
                    else "Linked app to $cleanRepo@$cleanBranch"
                )
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Couldn't update GitHub repository")
            }
        }
    }

    fun switchAllProjectsGitHubRepos(
        targets: List<Pair<String, Pair<String, String>>>,
        onComplete: (updated: Int, failed: Int) -> Unit = { _, _ -> },
    ) {
        if (targets.isEmpty()) {
            onComplete(0, 0)
            return
        }
        viewModelScope.launch {
            var updated = 0
            var failed = 0
            for ((projectId, repoAndBranch) in targets) {
                val (repoFullName, branch) = repoAndBranch
                val cleanRepo = repoFullName.trim()
                val cleanBranch = branch.trim().ifBlank { if (cleanRepo.isNotBlank()) "main" else "" }
                val res = repository.updateProjectGitHubLink(
                    projectId = projectId,
                    repoFullName = cleanRepo,
                    branch = cleanBranch,
                    lastCommitSha = null,
                )
                if (res.isSuccess) updated++ else failed++
            }
            showMessage(
                if (failed == 0) "Switched $updated app(s) to new GitHub repo(s)"
                else "Switched $updated app(s); $failed failed"
            )
            onComplete(updated, failed)
        }
    }

    fun saveFile(
        projectId: String,
        existingFileId: String? = null,
        path: String,
        language: String,
        content: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.saveProjectFile(
                projectId = projectId,
                existingFileId = existingFileId,
                path = path,
                language = language,
                content = content,
            ).onSuccess {
                showMessage("Saved $path")
                onDone()
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to save file")
            }
        }
    }

    fun deleteFile(projectId: String, fileId: String) {
        viewModelScope.launch {
            repository.deleteProjectFile(projectId, fileId)
                .onSuccess { showMessage("File deleted") }
                .onFailure { err -> showMessage(err.localizedMessage ?: "Failed to delete file") }
        }
    }

    fun saveAllCodeBlocks(projectId: String, blocks: List<ExtractedCodeBlock>, onDone: () -> Unit = {}) {
        if (blocks.isEmpty()) return
        viewModelScope.launch {
            var savedCount = 0
            for (block in blocks) {
                repository.saveProjectFile(
                    projectId = projectId,
                    existingFileId = null,
                    path = block.suggestedPath,
                    language = block.language,
                    content = block.code,
                ).onSuccess { savedCount++ }
            }
            showMessage("Saved $savedCount/${blocks.size} files to project")
            onDone()
        }
    }

    // --- TEMPLATES ---
    fun saveTemplate(
        existingId: String? = null,
        title: String,
        category: TemplateCategory,
        promptText: String,
        systemInstruction: String,
        recommendedModel: String,
        outputMode: OutputMode,
    ) {
        viewModelScope.launch {
            repository.saveTemplate(
                existingId = existingId,
                title = title,
                category = category,
                promptText = promptText,
                systemInstruction = systemInstruction,
                recommendedModel = recommendedModel,
                outputMode = outputMode,
            ).onSuccess {
                showMessage("Template saved")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to save template")
            }
        }
    }

    fun deleteTemplate(templateId: String) {
        viewModelScope.launch {
            repository.deleteTemplate(templateId)
                .onSuccess { showMessage("Template deleted") }
                .onFailure { err -> showMessage(err.localizedMessage ?: "Failed to delete template") }
        }
    }
}
