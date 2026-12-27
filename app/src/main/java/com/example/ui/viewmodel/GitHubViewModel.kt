package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.SecureTokenStore
import com.example.data.model.GitHubRepo
import com.example.data.model.ProjectFile
import com.example.data.model.ProjectStack
import com.example.data.model.StudioProject
import com.example.data.remote.GitHubRepository
import com.example.data.repository.StudioRepository
import com.example.data.repository.ThemePackCatalog
import com.example.data.repository.ThemePackSpec
import com.example.ui.state.GitHubUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GitHubViewModel(
    private val userId: String,
    private val tokenStore: SecureTokenStore,
    private val gitHubRepository: GitHubRepository,
    private val studioRepository: StudioRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GitHubUiState())
    val uiState: StateFlow<GitHubUiState> = _uiState.asStateFlow()

    private var activeToken: String? = null

    init {
        restoreSavedConnection()
    }

    private fun restoreSavedConnection() {
        val saved = tokenStore.getGitHubToken(userId)
        if (saved.isNullOrBlank()) return
        activeToken = saved
        connectWithToken(saved, persist = false)
    }

    fun connectWithToken(rawToken: String, persist: Boolean = true, preserveRepo: Boolean = false) {
        val token = rawToken.trim()
        if (token.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please paste a GitHub Personal Access Token.") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingConnection = true,
                    errorMessage = null,
                    infoMessage = null,
                    secretsAccessDenied = false,
                    secretsNotice = null,
                )
            }
            gitHubRepository.verifyAndFetchAccount(token)
                .onSuccess { verified ->
                    activeToken = token
                    if (persist) {
                        tokenStore.saveGitHubToken(userId, token)
                    }
                    val missingHint = when {
                        verified.diagnostic.isFineGrained -> null
                        verified.diagnostic.hasRepoScope == false ->
                            "Note: This Classic token is missing 'repo' scope. Push & Secrets won't work until updated."
                        verified.diagnostic.hasWorkflowScope == false ->
                            "Note: Add 'workflow' scope if you want to push CI auto-update workflows."
                        else -> null
                    }
                    _uiState.update {
                        it.copy(
                            isCheckingConnection = false,
                            isConnected = true,
                            user = verified.user,
                            tokenDiagnostic = verified.diagnostic,
                            errorMessage = null,
                            secretsAccessDenied = false,
                            secretsNotice = missingHint,
                            infoMessage = if (persist) {
                                if (preserveRepo) "Token updated for @${verified.user.login}!"
                                else "Connected as @${verified.user.login}"
                            } else null,
                        )
                    }
                    refreshRepositories()
                    if (preserveRepo && _uiState.value.selectedRepo != null) {
                        loadRepoSecrets()
                    }
                }
                .onFailure { err ->
                    if (!persist && !preserveRepo) {
                        tokenStore.clearGitHubToken(userId)
                        activeToken = null
                    }
                    _uiState.update {
                        it.copy(
                            isCheckingConnection = false,
                            isConnected = if (preserveRepo) it.isConnected else false,
                            user = if (preserveRepo) it.user else null,
                            errorMessage = err.localizedMessage ?: "Failed to connect to GitHub.",
                        )
                    }
                }
        }
    }

    fun replaceToken(rawToken: String, onSuccess: () -> Unit = {}) {
        val token = rawToken.trim()
        if (token.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please paste a GitHub Personal Access Token.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingConnection = true, errorMessage = null, infoMessage = null) }
            gitHubRepository.verifyAndFetchAccount(token)
                .onSuccess { verified ->
                    val previousLogin = _uiState.value.user?.login
                    val accountChanged = !previousLogin.isNullOrBlank() &&
                        !previousLogin.equals(verified.user.login, ignoreCase = true)
                    activeToken = token
                    tokenStore.saveGitHubToken(userId, token)
                    _uiState.update {
                        it.copy(
                            isCheckingConnection = false,
                            isConnected = true,
                            user = verified.user,
                            tokenDiagnostic = verified.diagnostic,
                            repos = if (accountChanged) emptyList() else it.repos,
                            selectedRepo = if (accountChanged) null else it.selectedRepo,
                            branches = if (accountChanged) emptyList() else it.branches,
                            selectedBranch = if (accountChanged) "" else it.selectedBranch,
                            contents = if (accountChanged) emptyList() else it.contents,
                            currentPath = if (accountChanged) "" else it.currentPath,
                            previewFilePath = if (accountChanged) null else it.previewFilePath,
                            previewFileContent = if (accountChanged) null else it.previewFileContent,
                            repoSecrets = if (accountChanged) emptyList() else it.repoSecrets,
                            secretsAccessDenied = false,
                            secretsNotice = null,
                            infoMessage = if (accountChanged) {
                                "Switched GitHub account to @${verified.user.login}."
                            } else {
                                "Token updated (${verified.diagnostic.tokenTypeLabel}) for @${verified.user.login}."
                            },
                        )
                    }
                    refreshRepositories()
                    if (!accountChanged && _uiState.value.selectedRepo != null) {
                        loadRepoSecrets()
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isCheckingConnection = false,
                            errorMessage = err.localizedMessage ?: "Invalid GitHub token.",
                        )
                    }
                }
        }
    }

    fun getActiveTokenForProfile(): String? = activeToken

    fun disconnect() {
        tokenStore.clearGitHubToken(userId)
        activeToken = null
        _uiState.value = GitHubUiState(infoMessage = "GitHub disconnected.")
    }

    fun clearNotices() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun updateRepoQuery(query: String) {
        _uiState.update { it.copy(repoQuery = query) }
    }

    fun refreshRepositories() {
        val token = activeToken ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRepos = true, errorMessage = null) }
            gitHubRepository.listRepositories(token)
                .onSuccess { repos ->
                    _uiState.update { cur ->
                        val updatedSelected = cur.selectedRepo?.let { sel ->
                            repos.firstOrNull { it.fullName == sel.fullName }
                        } ?: repos.firstOrNull()
                        cur.copy(
                            isLoadingRepos = false,
                            repos = repos,
                            selectedRepo = updatedSelected,
                            selectedBranch = updatedSelected?.defaultBranch ?: cur.selectedBranch,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingRepos = false,
                            errorMessage = err.localizedMessage ?: "Could not load repositories.",
                        )
                    }
                }
        }
    }

    fun createRepository(
        name: String,
        description: String,
        isPrivate: Boolean,
        autoInit: Boolean,
        onCreated: (GitHubRepo) -> Unit = {},
    ) {
        val token = activeToken ?: return
        if (name.trim().isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Repository name is required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingRepo = true, errorMessage = null) }
            gitHubRepository.createRepository(token, name, description, isPrivate, autoInit)
                .onSuccess { repo ->
                    _uiState.update { cur ->
                        cur.copy(
                            isCreatingRepo = false,
                            repos = listOf(repo) + cur.repos,
                            selectedRepo = repo,
                            selectedBranch = repo.defaultBranch,
                            infoMessage = "Created ${repo.fullName}",
                        )
                    }
                    selectRepository(repo)
                    onCreated(repo)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isCreatingRepo = false,
                            errorMessage = err.localizedMessage ?: "Failed to create repository.",
                        )
                    }
                }
        }
    }

    fun selectRepository(repo: GitHubRepo) {
        _uiState.update {
            it.copy(
                selectedRepo = repo,
                selectedBranch = repo.defaultBranch,
                currentPath = "",
                previewFilePath = null,
                previewFileContent = null,
                lastPushResult = null,
                repoSecrets = emptyList(),
                secretsAccessDenied = false,
                secretsNotice = null,
            )
        }
        loadBranches(repo)
        browseDirectory(repo, "", repo.defaultBranch)
    }

    fun selectBranch(branch: String) {
        val repo = _uiState.value.selectedRepo ?: return
        _uiState.update {
            it.copy(
                selectedBranch = branch,
                currentPath = "",
                previewFilePath = null,
                previewFileContent = null,
            )
        }
        browseDirectory(repo, "", branch)
    }

    private fun loadBranches(repo: GitHubRepo) {
        val token = activeToken ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBranches = true) }
            gitHubRepository.listBranches(token, repo.owner.login, repo.name)
                .onSuccess { branches ->
                    _uiState.update { cur ->
                        val resolvedBranch = when {
                            branches.any { it.name == cur.selectedBranch } -> cur.selectedBranch
                            branches.isNotEmpty() -> branches.first().name
                            else -> repo.defaultBranch
                        }
                        cur.copy(
                            isLoadingBranches = false,
                            branches = branches,
                            selectedBranch = resolvedBranch,
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingBranches = false) }
                }
        }
    }

    fun browseDirectory(repo: GitHubRepo, path: String, branch: String = _uiState.value.selectedBranch) {
        val token = activeToken ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingContents = true, currentPath = path, errorMessage = null) }
            gitHubRepository.listDirectory(token, repo.owner.login, repo.name, path, branch)
                .onSuccess { items ->
                    _uiState.update { it.copy(isLoadingContents = false, contents = items) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingContents = false,
                            errorMessage = err.localizedMessage ?: "Failed to load repo contents.",
                        )
                    }
                }
        }
    }

    fun navigateUpDirectory() {
        val repo = _uiState.value.selectedRepo ?: return
        val cur = _uiState.value.currentPath
        if (cur.isBlank()) return
        val parent = if ('/' in cur) cur.substringBeforeLast('/') else ""
        browseDirectory(repo, parent)
    }

    fun previewFile(path: String) {
        val token = activeToken ?: return
        val repo = _uiState.value.selectedRepo ?: return
        val branch = _uiState.value.selectedBranch
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingContents = true, errorMessage = null) }
            gitHubRepository.fetchFileText(token, repo.owner.login, repo.name, path, branch)
                .onSuccess { text ->
                    _uiState.update {
                        it.copy(
                            isLoadingContents = false,
                            previewFilePath = path,
                            previewFileContent = text,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingContents = false,
                            errorMessage = err.localizedMessage ?: "Could not open file.",
                        )
                    }
                }
        }
    }

    fun closePreviewFile() {
        _uiState.update { it.copy(previewFilePath = null, previewFileContent = null) }
    }

    fun pushProjectFiles(
        projectId: String,
        files: List<ProjectFile>,
        commitMessage: String,
        onComplete: () -> Unit = {},
    ) {
        val token = activeToken ?: run {
            _uiState.update { it.copy(errorMessage = "Connect your GitHub account first.") }
            return
        }
        val repo = _uiState.value.selectedRepo ?: run {
            _uiState.update { it.copy(errorMessage = "Select a target repository.") }
            return
        }
        val branch = _uiState.value.selectedBranch.ifBlank { repo.defaultBranch }
        if (files.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Select at least one file to push.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isPushing = true, errorMessage = null, lastPushResult = null) }
            gitHubRepository.pushFiles(
                token = token,
                repo = repo,
                branch = branch,
                commitMessage = commitMessage,
                files = files,
            ).onSuccess { result ->
                studioRepository.updateProjectGitHubLink(
                    projectId = projectId,
                    repoFullName = repo.fullName,
                    branch = branch,
                    lastCommitSha = result.commitSha.take(7),
                )
                _uiState.update {
                    it.copy(
                        isPushing = false,
                        lastPushResult = result,
                        infoMessage = "Pushed ${result.pushedFileCount} file(s) to ${repo.fullName}@$branch",
                    )
                }
                loadBranches(repo)
                onComplete()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPushing = false,
                        errorMessage = err.localizedMessage ?: "Push failed.",
                    )
                }
            }
        }
    }

    fun loadRepoSecrets() {
        val token = activeToken ?: return
        val repo = _uiState.value.selectedRepo ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingSecrets = true,
                    secretsAccessDenied = false,
                    secretsNotice = null,
                )
            }
            gitHubRepository.listRepoSecrets(token, repo.owner.login, repo.name)
                .onSuccess { secrets ->
                    _uiState.update {
                        it.copy(
                            isLoadingSecrets = false,
                            repoSecrets = secrets,
                            secretsAccessDenied = false,
                            secretsNotice = null,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Could not load Actions secrets."
                    val isPermOr403 = msg.contains("403") ||
                        msg.contains("permission", ignoreCase = true) ||
                        msg.contains("not accessible", ignoreCase = true) ||
                        msg.contains("rate limit", ignoreCase = true)
                    _uiState.update {
                        it.copy(
                            isLoadingSecrets = false,
                            repoSecrets = emptyList(),
                            secretsAccessDenied = isPermOr403,
                            secretsNotice = msg,
                            // Keep permission notice localized inside Secrets card so Commit File stays clean
                            errorMessage = if (isPermOr403) null else msg,
                        )
                    }
                }
        }
    }

    fun uploadRepoSecret(secretName: String, secretValue: String, onSuccess: () -> Unit = {}) {
        val token = activeToken ?: run {
            _uiState.update { it.copy(errorMessage = "Connect your GitHub account first.") }
            return
        }
        val repo = _uiState.value.selectedRepo ?: run {
            _uiState.update { it.copy(errorMessage = "Select a target repository first.") }
            return
        }
        val cleanName = secretName.trim().uppercase()
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingSecret = true, errorMessage = null, infoMessage = null) }
            gitHubRepository.uploadRepoSecret(
                token = token,
                owner = repo.owner.login,
                repo = repo.name,
                secretName = cleanName,
                secretValue = secretValue,
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        isUploadingSecret = false,
                        secretsAccessDenied = false,
                        secretsNotice = null,
                        infoMessage = "Encrypted & saved secret $cleanName in ${repo.fullName}.",
                    )
                }
                loadRepoSecrets()
                onSuccess()
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to upload secret $cleanName."
                val isPermOr403 = msg.contains("403") || msg.contains("permission", ignoreCase = true)
                _uiState.update {
                    it.copy(
                        isUploadingSecret = false,
                        secretsAccessDenied = isPermOr403,
                        secretsNotice = if (isPermOr403) msg else it.secretsNotice,
                        errorMessage = if (isPermOr403) null else msg,
                    )
                }
            }
        }
    }

    fun pushDirectFile(
        path: String,
        content: String,
        commitMessage: String,
        onSuccess: () -> Unit = {},
    ) {
        val token = activeToken ?: run {
            _uiState.update { it.copy(errorMessage = "Connect your GitHub account first.") }
            return
        }
        val repo = _uiState.value.selectedRepo ?: run {
            _uiState.update { it.copy(errorMessage = "Select a target repository first.") }
            return
        }
        val branch = _uiState.value.selectedBranch.ifBlank { repo.defaultBranch }
        val normalizedPath = path.trim().trimStart('/').replace('\\', '/')
        val file = ProjectFile(
            id = "direct_${normalizedPath.hashCode()}",
            path = normalizedPath,
            language = normalizedPath.substringAfterLast('.', "txt"),
            content = content,
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isPushingFile = true, errorMessage = null, infoMessage = null) }
            gitHubRepository.pushFiles(
                token = token,
                repo = repo,
                branch = branch,
                commitMessage = commitMessage,
                files = listOf(file),
            ).onSuccess { res ->
                _uiState.update {
                    it.copy(
                        isPushingFile = false,
                        lastPushResult = res,
                        infoMessage = "Committed $normalizedPath to ${repo.fullName}@$branch (${res.commitSha.take(7)}).",
                    )
                }
                loadBranches(repo)
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPushingFile = false,
                        errorMessage = err.localizedMessage ?: "Failed to commit $normalizedPath.",
                    )
                }
            }
        }
    }

    fun pushBinaryFile(
        path: String,
        bytes: ByteArray,
        commitMessage: String,
        onSuccess: () -> Unit = {},
    ) {
        val token = activeToken ?: run {
            _uiState.update { it.copy(errorMessage = "Connect your GitHub account first.") }
            return
        }
        val repo = _uiState.value.selectedRepo ?: run {
            _uiState.update { it.copy(errorMessage = "Select a target repository first.") }
            return
        }
        val branch = _uiState.value.selectedBranch.ifBlank { repo.defaultBranch }
        val normalizedPath = path.trim().trimStart('/').replace('\\', '/')
        if (normalizedPath.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter a target file path in the repository.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isPushingFile = true, errorMessage = null, infoMessage = null) }
            gitHubRepository.pushBinaryOrLargeFile(
                token = token,
                repo = repo,
                branch = branch,
                path = normalizedPath,
                bytes = bytes,
                commitMessage = commitMessage,
            ).onSuccess { res ->
                val kb = (bytes.size / 1024.0)
                val sizeLabel = if (kb >= 1024.0) String.format("%.2f MB", kb / 1024.0) else "${bytes.size / 1024} KB"
                _uiState.update {
                    it.copy(
                        isPushingFile = false,
                        lastPushResult = res,
                        infoMessage = "Committed $normalizedPath ($sizeLabel) to ${repo.fullName}@$branch (${res.commitSha.take(7)}).",
                    )
                }
                loadBranches(repo)
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPushingFile = false,
                        errorMessage = err.localizedMessage ?: "Failed to commit $normalizedPath.",
                    )
                }
            }
        }
    }

    fun checkRemoteThemePacks(
        repo: GitHubRepo? = _uiState.value.selectedRepo,
        branch: String? = _uiState.value.selectedBranch,
        onResult: (packs: List<ThemePackSpec>, statusMessage: String) -> Unit,
    ) {
        val token = activeToken
        if (token.isNullOrBlank()) {
            onResult(emptyList(), "Connect GitHub to check for remote theme pack updates. Showing ${ThemePackCatalog.builtInPacks.size} built-in packs.")
            return
        }
        if (repo == null) {
            onResult(emptyList(), "Select a GitHub repo first to check ${ThemePackCatalog.MANIFEST_FILENAME}. Showing ${ThemePackCatalog.builtInPacks.size} built-in packs.")
            return
        }
        val targetBranch = branch.orEmpty().ifBlank { repo.defaultBranch }
        viewModelScope.launch {
            gitHubRepository.fetchFileText(
                token = token,
                owner = repo.owner.login,
                repo = repo.name,
                path = ThemePackCatalog.MANIFEST_FILENAME,
                branch = targetBranch,
            ).onSuccess { jsonText ->
                val parsed = ThemePackCatalog.parseRemoteManifest(jsonText)
                if (parsed.isEmpty()) {
                    onResult(
                        emptyList(),
                        "Found ${ThemePackCatalog.MANIFEST_FILENAME} in ${repo.name}, but no valid packs were listed.",
                    )
                } else {
                    onResult(
                        parsed,
                        "Synced ${parsed.size} theme pack(s) from ${repo.fullName}@$targetBranch.",
                    )
                }
            }.onFailure { err ->
                val msg = err.localizedMessage.orEmpty()
                if (msg.contains("404") || msg.contains("Not Found", ignoreCase = true)) {
                    onResult(
                        emptyList(),
                        "Built-in catalog up to date (${ThemePackCatalog.builtInPacks.size} packs · v${ThemePackCatalog.CATALOG_VERSION}). No ${ThemePackCatalog.MANIFEST_FILENAME} found in ${repo.name} yet.",
                    )
                } else {
                    onResult(
                        emptyList(),
                        "Update check failed: ${msg.ifBlank { "Network or permission error." }}",
                    )
                }
            }
        }
    }

    fun pushThemePacksManifest(
        repo: GitHubRepo? = _uiState.value.selectedRepo,
        branch: String? = _uiState.value.selectedBranch,
        onDone: (String) -> Unit,
    ) {
        val token = activeToken
        if (token.isNullOrBlank()) {
            onDone("Connect GitHub first to publish ${ThemePackCatalog.MANIFEST_FILENAME}.")
            return
        }
        if (repo == null) {
            onDone("Select a GitHub repo first to publish ${ThemePackCatalog.MANIFEST_FILENAME}.")
            return
        }
        val targetBranch = branch.orEmpty().ifBlank { repo.defaultBranch }
        val json = ThemePackCatalog.exportCatalogJson()
        val file = ProjectFile(
            id = "theme_manifest",
            path = ThemePackCatalog.MANIFEST_FILENAME,
            language = "json",
            content = json,
        )
        viewModelScope.launch {
            gitHubRepository.pushFiles(
                token = token,
                repo = repo,
                branch = targetBranch,
                commitMessage = "chore: publish Studio Mobile theme packs catalog (v${ThemePackCatalog.CATALOG_VERSION})",
                files = listOf(file),
            ).onSuccess { res ->
                onDone("Published ${ThemePackCatalog.MANIFEST_FILENAME} to ${repo.fullName}@$targetBranch (${res.commitSha.take(7)}).")
            }.onFailure { err ->
                onDone("Could not publish manifest: ${err.localizedMessage ?: "GitHub error"}")
            }
        }
    }

    /**
     * Links a GitHub repository to a Studio Project (creating one if needed)
     * and pulls up to 25 source/config files into the cloud workspace.
     */
    fun syncRepoToProject(
        repo: GitHubRepo,
        existingProjects: List<StudioProject>,
        onSynced: (projectId: String) -> Unit = {},
    ) {
        val token = activeToken ?: run {
            _uiState.update { it.copy(errorMessage = "Connect your GitHub account first.") }
            return
        }
        val branch = if (_uiState.value.selectedRepo?.fullName == repo.fullName) {
            _uiState.value.selectedBranch.ifBlank { repo.defaultBranch }
        } else {
            repo.defaultBranch
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSyncingProject = true,
                    selectedRepo = repo,
                    selectedBranch = branch,
                    errorMessage = null,
                    infoMessage = "Syncing ${repo.fullName} into Projects…",
                )
            }
            val matchedProject = existingProjects.firstOrNull {
                it.githubRepoFullName.equals(repo.fullName, ignoreCase = true)
            }
            val projectIdResult: Result<String> = if (matchedProject != null) {
                Result.success(matchedProject.id)
            } else {
                val guessedStack = when (repo.language?.lowercase()) {
                    "kotlin", "java" -> ProjectStack.ANDROID
                    "typescript", "javascript", "html", "css" -> ProjectStack.WEB
                    "python", "go", "rust" -> ProjectStack.API
                    else -> ProjectStack.ANDROID
                }
                studioRepository.createProject(
                    name = repo.name,
                    description = repo.description?.take(400).orEmpty().ifBlank { "Synced from ${repo.fullName}" },
                    stack = guessedStack,
                )
            }

            projectIdResult.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncingProject = false,
                        errorMessage = err.localizedMessage ?: "Could not create project for ${repo.name}.",
                    )
                }
                return@launch
            }

            val projectId = projectIdResult.getOrNull() ?: return@launch
            studioRepository.updateProjectGitHubLink(
                projectId = projectId,
                repoFullName = repo.fullName,
                branch = branch,
                lastCommitSha = null,
            )

            gitHubRepository.fetchRepoSyncFiles(
                token = token,
                owner = repo.owner.login,
                repo = repo.name,
                branch = branch,
                maxFiles = 25,
            ).onSuccess { fetchedFiles ->
                var savedCount = 0
                for (file in fetchedFiles) {
                    studioRepository.saveProjectFile(
                        projectId = projectId,
                        existingFileId = null,
                        path = file.path,
                        language = file.language,
                        content = file.content,
                    ).onSuccess { savedCount++ }
                }
                _uiState.update {
                    it.copy(
                        isSyncingProject = false,
                        infoMessage = "Synced ${repo.name} ($savedCount file(s)) to Projects!",
                    )
                }
                onSynced(projectId)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncingProject = false,
                        infoMessage = "Linked ${repo.name} to Projects.",
                        errorMessage = err.localizedMessage ?: "Could not fetch repo files.",
                    )
                }
                onSynced(projectId)
            }
        }
    }
}
