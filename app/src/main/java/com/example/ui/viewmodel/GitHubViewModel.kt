package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.SecureTokenStore
import com.example.data.model.GitHubRepo
import com.example.data.model.ProjectFile
import com.example.data.remote.GitHubRepository
import com.example.data.repository.StudioRepository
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

    fun connectWithToken(rawToken: String, persist: Boolean = true) {
        val token = rawToken.trim()
        if (token.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please paste a GitHub Personal Access Token.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingConnection = true, errorMessage = null, infoMessage = null) }
            gitHubRepository.verifyAndFetchUser(token)
                .onSuccess { user ->
                    activeToken = token
                    if (persist) {
                        tokenStore.saveGitHubToken(userId, token)
                    }
                    _uiState.update {
                        it.copy(
                            isCheckingConnection = false,
                            isConnected = true,
                            user = user,
                            errorMessage = null,
                            infoMessage = if (persist) "Connected as @${user.login}" else null,
                        )
                    }
                    refreshRepositories()
                }
                .onFailure { err ->
                    if (!persist) {
                        tokenStore.clearGitHubToken(userId)
                        activeToken = null
                    }
                    _uiState.update {
                        it.copy(
                            isCheckingConnection = false,
                            isConnected = false,
                            user = null,
                            errorMessage = err.localizedMessage ?: "Failed to connect to GitHub.",
                        )
                    }
                }
        }
    }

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
            _uiState.update { it.copy(isLoadingSecrets = true, errorMessage = null) }
            gitHubRepository.listRepoSecrets(token, repo.owner.login, repo.name)
                .onSuccess { secrets ->
                    _uiState.update { it.copy(isLoadingSecrets = false, repoSecrets = secrets) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingSecrets = false,
                            errorMessage = err.localizedMessage ?: "Could not load Actions secrets.",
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
                        infoMessage = "Encrypted & saved secret $cleanName in ${repo.fullName}.",
                    )
                }
                loadRepoSecrets()
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isUploadingSecret = false,
                        errorMessage = err.localizedMessage ?: "Failed to upload secret $cleanName.",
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
}
