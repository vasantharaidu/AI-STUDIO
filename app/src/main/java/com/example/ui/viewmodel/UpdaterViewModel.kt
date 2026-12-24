package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.PreferencesStore
import com.example.core.SecureTokenStore
import com.example.data.model.GitHubRelease
import com.example.data.model.GitHubReleaseAsset
import com.example.data.model.GitHubRepo
import com.example.data.model.ProjectFile
import com.example.data.model.SemVerComparator
import com.example.data.model.UpdaterStatus
import com.example.data.model.UpdaterUiState
import com.example.data.remote.DownloadProgress
import com.example.data.remote.GitHubRepository
import com.example.data.remote.UpdaterRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "UpdaterViewModel"

class UpdaterViewModel(
    private val userId: String,
    private val tokenStore: SecureTokenStore,
    private val preferencesStore: PreferencesStore,
    private val updaterRepository: UpdaterRepository,
    private val gitHubRepository: GitHubRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(UpdaterUiState())
    val uiState: StateFlow<UpdaterUiState> = _uiState.asStateFlow()

    private var downloadJob: Job? = null

    init {
        viewModelScope.launch {
            val savedRepo = preferencesStore.updateRepoFullName.first()
            val autoCheck = preferencesStore.autoCheckUpdates.first()
            val autoPush = preferencesStore.autoPushOnSave.first()
            val lastChecked = preferencesStore.lastCheckedMs.first()
            _uiState.update {
                it.copy(
                    repoFullName = savedRepo,
                    autoCheckEnabled = autoCheck,
                    autoPushEnabled = autoPush,
                    lastCheckedMs = lastChecked,
                )
            }
            if (autoCheck && savedRepo.isNotBlank()) {
                checkForUpdates(repoOverride = savedRepo)
            }
        }
    }

    fun updateRepoInput(fullName: String) {
        _uiState.update { it.copy(repoFullName = fullName, actionBanner = null) }
    }

    fun saveAndCheckRepo(fullName: String) {
        val clean = fullName.trim()
        _uiState.update { it.copy(repoFullName = clean) }
        viewModelScope.launch {
            preferencesStore.setUpdateRepoFullName(clean)
        }
        checkForUpdates(repoOverride = clean)
    }

    fun toggleAutoCheck(enabled: Boolean) {
        _uiState.update { it.copy(autoCheckEnabled = enabled) }
        viewModelScope.launch { preferencesStore.setAutoCheckUpdates(enabled) }
    }

    fun toggleAutoPush(enabled: Boolean) {
        _uiState.update { it.copy(autoPushEnabled = enabled) }
        viewModelScope.launch { preferencesStore.setAutoPushOnSave(enabled) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(actionBanner = null) }
    }

    fun checkForUpdates(repoOverride: String? = null) {
        val repo = (repoOverride ?: _uiState.value.repoFullName).trim()
        if (repo.isBlank()) {
            _uiState.update {
                it.copy(
                    status = UpdaterStatus.Error("Select or enter a GitHub repo (owner/repo) to check for releases.")
                )
            }
            return
        }
        val token = tokenStore.getGitHubToken(userId)
        viewModelScope.launch {
            _uiState.update { it.copy(status = UpdaterStatus.Checking, actionBanner = null) }
            preferencesStore.setUpdateRepoFullName(repo)
            updaterRepository.fetchReleasesAndRuns(repo, token)
                .onSuccess { (releases, runs) ->
                    val checkedMs = System.currentTimeMillis()
                    preferencesStore.setLastCheckedMs(checkedMs)
                    val latest = releases.firstOrNull { !it.prerelease } ?: releases.firstOrNull()
                    val status = if (latest == null) {
                        UpdaterStatus.UpToDate(latestTag = null)
                    } else {
                        val cmp = SemVerComparator.compare(latest.tagName, BuildConfig.VERSION_NAME)
                        if (cmp > 0) {
                            UpdaterStatus.UpdateAvailable(latest, latest.apkAsset())
                        } else {
                            UpdaterStatus.UpToDate(latestTag = latest.tagName)
                        }
                    }
                    _uiState.update {
                        it.copy(
                            status = status,
                            releases = releases,
                            workflowRuns = runs,
                            lastCheckedMs = checkedMs,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            status = UpdaterStatus.Error(err.localizedMessage ?: "Failed to check updates.")
                        )
                    }
                }
        }
    }

    fun downloadAndPrepareUpdate(context: Context, release: GitHubRelease) {
        val asset: GitHubReleaseAsset = release.apkAsset() ?: run {
            _uiState.update {
                it.copy(actionBanner = "Release ${release.tagName} has no APK asset attached yet.")
            }
            return
        }
        downloadJob?.cancel()
        val token = tokenStore.getGitHubToken(userId)
        downloadJob = viewModelScope.launch {
            try {
                updaterRepository.downloadApk(context.applicationContext, asset, token).collect { event ->
                    when (event) {
                        is DownloadProgress.Progress -> {
                            _uiState.update {
                                it.copy(
                                    status = UpdaterStatus.Downloading(
                                        release = release,
                                        bytesDownloaded = event.bytesDownloaded,
                                        totalBytes = event.totalBytes,
                                        speedBytesPerSec = event.speedBytesPerSec,
                                    )
                                )
                            }
                        }
                        is DownloadProgress.Complete -> {
                            _uiState.update {
                                it.copy(
                                    status = UpdaterStatus.ReadyToInstall(release, event.file.absolutePath),
                                    actionBanner = "Downloaded ${asset.name}. Tap Install Update.",
                                )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                _uiState.update {
                    it.copy(status = UpdaterStatus.UpdateAvailable(release, asset))
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "APK download failed", e)
                _uiState.update {
                    it.copy(
                        status = UpdaterStatus.Error(e.localizedMessage ?: "APK download failed.")
                    )
                }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
    }

    fun installDownloadedApk(context: Context, filePath: String) {
        if (!updaterRepository.canRequestPackageInstalls(context)) {
            _uiState.update {
                it.copy(actionBanner = "Allow 'Install unknown apps' for Studio Mobile, then tap Install again.")
            }
            updaterRepository.openInstallPermissionSettings(context)
            return
        }
        val file = File(filePath)
        if (!file.exists()) {
            _uiState.update { it.copy(status = UpdaterStatus.Error("Downloaded APK was cleared. Please download again.")) }
            return
        }
        updaterRepository.launchApkInstaller(context, file)
            .onFailure { err ->
                _uiState.update {
                    it.copy(actionBanner = err.localizedMessage ?: "Could not open package installer.")
                }
            }
    }

    fun pushAutoReleaseWorkflow(repo: GitHubRepo, branch: String) {
        val token = tokenStore.getGitHubToken(userId) ?: run {
            _uiState.update { it.copy(actionBanner = "Connect your GitHub account first in the GitHub tab.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isWorkflowPushing = true, actionBanner = null) }
            val workflowFile = ProjectFile(
                id = "wf",
                path = ".github/workflows/android-release.yml",
                language = "yaml",
                content = AUTO_RELEASE_WORKFLOW_YAML,
            )
            gitHubRepository.pushFiles(
                token = token,
                repo = repo,
                branch = branch.ifBlank { repo.defaultBranch },
                commitMessage = "ci: add Android auto-build & GitHub Release APK workflow",
                files = listOf(workflowFile),
            ).onSuccess { res ->
                _uiState.update {
                    it.copy(
                        isWorkflowPushing = false,
                        repoFullName = repo.fullName,
                        actionBanner = "Workflow pushed (${res.commitSha.take(7)})! GitHub Actions will build APKs on every push.",
                    )
                }
                preferencesStore.setUpdateRepoFullName(repo.fullName)
                checkForUpdates(repo.fullName)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isWorkflowPushing = false,
                        actionBanner = err.localizedMessage ?: "Could not push workflow file.",
                    )
                }
            }
        }
    }
}

private const val AUTO_RELEASE_WORKFLOW_YAML = """name: Android Auto-Build & Release APK

on:
  push:
    branches:
      - main
      - master
  workflow_dispatch:

permissions:
  contents: write

jobs:
  build-and-release:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
        with:
          fetch-depth: 0
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "17"
      - uses: gradle/actions/setup-gradle@v4
      - name: Build Debug APK
        run: |
          chmod +x ./gradlew || true
          ./gradlew :app:assembleDebug --no-daemon
      - name: Prepare versioned APK & changelog
        id: meta
        run: |
          TAG="v1.0.${'$'}{{ github.run_number }}"
          APK_SRC=${'$'}(find app/build/outputs/apk/debug -name "*.apk" | head -n 1)
          mkdir -p dist
          cp "${'$'}APK_SRC" "dist/StudioMobile-${'$'}TAG.apk"
          LAST_TAG=${'$'}(git describe --tags --abbrev=0 2>/dev/null || echo "")
          {
            echo "## Studio Mobile ${'$'}TAG"
            echo ""
            echo "### Changes"
            if [ -n "${'$'}LAST_TAG" ]; then
              git log "${'$'}LAST_TAG..HEAD" --pretty=format:"- %s (\`%h\` by %an)"
            else
              git log -n 15 --pretty=format:"- %s (\`%h\` by %an)"
            fi
          } > dist/CHANGELOG.md
          echo "tag=${'$'}TAG" >> "${'$'}GITHUB_OUTPUT"
          echo "apk=dist/StudioMobile-${'$'}TAG.apk" >> "${'$'}GITHUB_OUTPUT"
      - uses: softprops/action-gh-release@v2
        with:
          tag_name: ${'$'}{{ steps.meta.outputs.tag }}
          name: "Studio Mobile ${'$'}{{ steps.meta.outputs.tag }}"
          body_path: dist/CHANGELOG.md
          files: ${'$'}{{ steps.meta.outputs.apk }}
          make_latest: "true"
"""
