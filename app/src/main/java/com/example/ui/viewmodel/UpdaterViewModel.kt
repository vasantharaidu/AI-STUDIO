package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.PreferencesStore
import com.example.core.SecureTokenStore
import com.example.data.model.AiUpdateExperience
import com.example.data.model.AiUpdateGenState
import com.example.data.model.GitHubRelease
import com.example.data.model.GitHubReleaseAsset
import com.example.data.model.GitHubRepo
import com.example.data.model.ProjectFile
import com.example.data.model.SemVerComparator
import com.example.data.model.UpdaterStatus
import com.example.data.model.UpdaterUiState
import com.example.data.remote.AiUpdateGenerator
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
    private val aiUpdateGenerator: AiUpdateGenerator = AiUpdateGenerator(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(UpdaterUiState())
    val uiState: StateFlow<UpdaterUiState> = _uiState.asStateFlow()

    private var downloadJob: Job? = null
    private var aiGenJob: Job? = null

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

    fun openAiUpdateWindow(
        targetRelease: GitHubRelease? = null,
        forceRegenerate: Boolean = false,
    ) {
        _uiState.update { it.copy(showAiUpdateWindow = true) }
        val currentState = _uiState.value
        val shouldGenerate = forceRegenerate ||
            currentState.aiUpdateState !is AiUpdateGenState.Ready ||
            (targetRelease != null &&
                (currentState.aiUpdateState as? AiUpdateGenState.Ready)?.experience?.targetVersion != targetRelease.tagName)
        if (shouldGenerate) {
            generateUniqueAiExperience(targetRelease)
        }
    }

    fun closeAiUpdateWindow() {
        _uiState.update { it.copy(showAiUpdateWindow = false) }
    }

    fun regenerateAiUpdateExperience(targetRelease: GitHubRelease? = null) {
        generateUniqueAiExperience(targetRelease)
    }

    private fun generateUniqueAiExperience(targetRelease: GitHubRelease? = null) {
        aiGenJob?.cancel()
        val snap = _uiState.value
        val latestRelease = targetRelease
            ?: (snap.status as? UpdaterStatus.UpdateAvailable)?.release
            ?: (snap.status as? UpdaterStatus.Downloading)?.release
            ?: (snap.status as? UpdaterStatus.ReadyToInstall)?.release
            ?: snap.releases.firstOrNull()

        val targetVersion = latestRelease?.tagName
            ?: "v1.0.${BuildConfig.VERSION_CODE + 1}"

        val commitContext = buildString {
            latestRelease?.body?.takeIf { it.isNotBlank() }?.let {
                appendLine(it)
            }
            if (snap.workflowRuns.isNotEmpty()) {
                appendLine("Recent CI commits:")
                snap.workflowRuns.take(5).forEach { run ->
                    val msg = run.headCommit?.message?.lineSequence()?.firstOrNull()
                    if (!msg.isNullOrBlank()) {
                        appendLine("- $msg (${run.conclusion ?: run.status})")
                    }
                }
            }
        }

        aiGenJob = viewModelScope.launch {
            _uiState.update { it.copy(aiUpdateState = AiUpdateGenState.Generating) }
            val result = aiUpdateGenerator.generateUniqueUpdateExperience(
                repoFullName = snap.repoFullName,
                installedVersion = BuildConfig.VERSION_NAME,
                targetVersion = targetVersion,
                releaseBodyOrCommits = commitContext,
                avoidCodenames = snap.seenCodenames,
            )
            result.onSuccess { exp ->
                _uiState.update { st ->
                    val updatedSeen = (st.seenCodenames + exp.codename).distinct().takeLast(20)
                    st.copy(
                        aiUpdateState = AiUpdateGenState.Ready(exp),
                        seenCodenames = updatedSeen,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        aiUpdateState = AiUpdateGenState.Error(
                            err.localizedMessage ?: "Failed to generate unique AI update experience."
                        )
                    )
                }
            }
        }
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

                    // Detect whether the repo actually has new commits since the last CI build
                    val lastBuiltSha = runs.firstOrNull()?.headSha?.takeIf { it.isNotBlank() }
                    val branchHint = runs.firstOrNull()?.headBranch?.takeIf { it.isNotBlank() } ?: "main"
                    val parts = repo.split("/")
                    var latestSha: String? = null
                    var latestMsg: String? = null
                    if (!token.isNullOrBlank() && parts.size == 2) {
                        gitHubRepository.fetchLatestBranchCommit(
                            token = token,
                            owner = parts[0],
                            repo = parts[1],
                            branch = branchHint,
                        ).onSuccess { (sha, msg) ->
                            latestSha = sha
                            latestMsg = msg
                        }
                    }
                    val hasNewChanges = when {
                        latestSha.isNullOrBlank() -> false
                        lastBuiltSha.isNullOrBlank() -> true
                        else -> !latestSha.equals(lastBuiltSha, ignoreCase = true)
                    }

                    _uiState.update {
                        it.copy(
                            status = status,
                            releases = releases,
                            workflowRuns = runs,
                            lastCheckedMs = checkedMs,
                            latestRepoCommitSha = latestSha,
                            latestRepoCommitMessage = latestMsg,
                            lastBuiltCommitSha = lastBuiltSha,
                            hasNewRepoChanges = hasNewChanges,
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
        // Keep download smooth directly inside the futuristic Sci-Fi Install Page without hijacking with a modal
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
                val msg = err.localizedMessage ?: "Could not open package installer."
                _uiState.update {
                    it.copy(
                        status = UpdaterStatus.Error(msg),
                        actionBanner = msg,
                    )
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

    /**
     * Pushes an auto-update build strictly when new changes exist in the GitHub repo (unless force = true).
     * Never auto-opens the AI Window or triggers from app launch / install screen.
     */
    fun pushAutoUpdate(
        repo: GitHubRepo,
        branch: String,
        aiExperience: AiUpdateExperience? = null,
        force: Boolean = false,
    ) {
        val token = tokenStore.getGitHubToken(userId) ?: run {
            _uiState.update { it.copy(actionBanner = "Connect your GitHub account first in the GitHub tab.") }
            return
        }
        val targetBranch = branch.ifBlank { repo.defaultBranch }
        val notes = aiExperience?.let { exp ->
            buildString {
                appendLine("### ${exp.codename} — ${exp.headline}")
                appendLine()
                if (exp.releaseNotesMarkdown.isNotBlank()) {
                    appendLine(exp.releaseNotesMarkdown)
                } else {
                    appendLine(exp.storySummary)
                    if (exp.highlights.isNotEmpty()) {
                        appendLine()
                        exp.highlights.forEach { appendLine("- $it") }
                    }
                }
                appendLine()
                appendLine("_AI Update Seed: `${exp.seedId}`_")
            }
        }.orEmpty()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAutoUpdateDispatching = true,
                    repoFullName = repo.fullName,
                    actionBanner = null,
                )
            }

            // First verify whether there are real new commits on the target branch
            val latestCommit = gitHubRepository.fetchLatestBranchCommit(
                token = token,
                owner = repo.owner.login,
                repo = repo.name,
                branch = targetBranch,
            ).getOrNull()
            val lastBuiltSha = _uiState.value.workflowRuns.firstOrNull()?.headSha?.takeIf { it.isNotBlank() }

            if (!force && latestCommit != null && !lastBuiltSha.isNullOrBlank() &&
                latestCommit.first.equals(lastBuiltSha, ignoreCase = true)
            ) {
                _uiState.update {
                    it.copy(
                        isAutoUpdateDispatching = false,
                        latestRepoCommitSha = latestCommit.first,
                        latestRepoCommitMessage = latestCommit.second,
                        lastBuiltCommitSha = lastBuiltSha,
                        hasNewRepoChanges = false,
                        actionBanner = "No new changes in ${repo.name} since build ${lastBuiltSha.take(7)}. Push code changes first, or tap Force Rebuild.",
                    )
                }
                return@launch
            }

            // First trigger workflow_dispatch directly; if workflow doesn't exist yet (404), push workflow YAML first!
            val dispatchResult = gitHubRepository.triggerWorkflowDispatch(
                token = token,
                owner = repo.owner.login,
                repo = repo.name,
                branch = targetBranch,
                releaseNotes = notes,
            )

            if (dispatchResult.isSuccess) {
                _uiState.update {
                    it.copy(
                        isAutoUpdateDispatching = false,
                        lastBuiltCommitSha = latestCommit?.first ?: it.lastBuiltCommitSha,
                        hasNewRepoChanges = false,
                        actionBanner = "Auto-update triggered for new repo changes on ${repo.fullName} ($targetBranch)!",
                    )
                }
                preferencesStore.setUpdateRepoFullName(repo.fullName)
                checkForUpdates(repo.fullName)
            } else {
                // Fallback: push workflow file first so push triggers the build automatically
                val workflowFile = ProjectFile(
                    id = "wf",
                    path = ".github/workflows/android-release.yml",
                    language = "yaml",
                    content = AUTO_RELEASE_WORKFLOW_YAML,
                )
                gitHubRepository.pushFiles(
                    token = token,
                    repo = repo,
                    branch = targetBranch,
                    commitMessage = "ci: auto-update build (${aiExperience?.codename ?: "Studio Mobile"})",
                    files = listOf(workflowFile),
                ).onSuccess { res ->
                    _uiState.update {
                        it.copy(
                            isAutoUpdateDispatching = false,
                            hasNewRepoChanges = false,
                            actionBanner = "Auto-update workflow pushed & build started (${res.commitSha.take(7)})!",
                        )
                    }
                    preferencesStore.setUpdateRepoFullName(repo.fullName)
                    checkForUpdates(repo.fullName)
                }.onFailure { err ->
                    val origErr = dispatchResult.exceptionOrNull()?.localizedMessage
                    _uiState.update {
                        it.copy(
                            isAutoUpdateDispatching = false,
                            actionBanner = origErr ?: err.localizedMessage ?: "Failed to push auto-update.",
                        )
                    }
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
    inputs:
      release_notes:
        description: "Optional extra release notes"
        required: false
        default: ""

permissions:
  contents: write

jobs:
  build-and-release:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout repository
        uses: actions/checkout@v4
        with:
          fetch-depth: 0

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "17"

      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v4

      - name: Setup debug.keystore
        env:
          DEBUG_KEYSTORE_BASE64: ${'$'}{{ secrets.DEBUG_KEYSTORE_BASE64 }}
        run: |
          if [ -f "debug.keystore" ]; then
            echo "Using existing debug.keystore."
          elif [ -n "${'$'}DEBUG_KEYSTORE_BASE64" ]; then
            printf '%s' "${'$'}DEBUG_KEYSTORE_BASE64" | tr -d '[:space:]' | base64 -d > debug.keystore
            echo "Restored debug.keystore from DEBUG_KEYSTORE_BASE64 secret."
          elif [ -f "debug.keystore.base64" ]; then
            tr -d '[:space:]' < debug.keystore.base64 | base64 -d > debug.keystore
            echo "Restored debug.keystore from debug.keystore.base64."
          else
            echo "::warning::DEBUG_KEYSTORE_BASE64 secret not set; generating a temporary debug.keystore."
            keytool -genkeypair -noprompt \
              -keystore debug.keystore \
              -storepass android \
              -alias androiddebugkey \
              -keypass android \
              -keyalg RSA \
              -keysize 2048 \
              -validity 10000 \
              -dname "CN=Android Debug,O=Android,C=US"
          fi
          keytool -list -v -keystore debug.keystore -storepass android -alias androiddebugkey | grep -E "SHA1:|SHA256:" || true

      - name: Restore google-services.json
        env:
          GOOGLE_SERVICES_JSON: ${'$'}{{ secrets.GOOGLE_SERVICES_JSON }}
        run: |
          if [ -f "app/google-services.json" ]; then
            echo "Using existing app/google-services.json."
          elif [ -n "${'$'}GOOGLE_SERVICES_JSON" ]; then
            mkdir -p app
            printf '%s' "${'$'}GOOGLE_SERVICES_JSON" > app/google-services.json
            echo "Restored app/google-services.json from GOOGLE_SERVICES_JSON secret."
          else
            echo "::error::app/google-services.json is missing. Add it as a GitHub Actions secret named GOOGLE_SERVICES_JSON."
            exit 1
          fi
          if ! grep -q '"project_info"' app/google-services.json; then
            echo "::error::app/google-services.json is not valid Firebase config JSON."
            exit 1
          fi

      - name: Make Gradle wrapper executable
        run: chmod +x ./gradlew || true

      - name: Build Debug APK
        env:
          BUILD_VERSION_CODE: ${'$'}{{ github.run_number }}
          BUILD_VERSION_NAME: 1.0.${'$'}{{ github.run_number }}
          FIREBASE_APPCHECK_DEBUG_TOKEN: ${'$'}{{ secrets.FIREBASE_APPCHECK_DEBUG_TOKEN }}
        run: |
          if [ -n "${'$'}FIREBASE_APPCHECK_DEBUG_TOKEN" ]; then
            echo "Injecting App Check debug token from FIREBASE_APPCHECK_DEBUG_TOKEN secret."
          else
            echo "::warning::FIREBASE_APPCHECK_DEBUG_TOKEN secret is not set. Gemini AI requests on standalone debug APKs will fail with 'Firebase App Check token is invalid' unless you register a debug token in Firebase Console and save it as this secret."
          fi
          if [ -f "./gradlew" ]; then
            ./gradlew :app:assembleDebug --no-daemon
          else
            gradle :app:assembleDebug --no-daemon
          fi

      - name: Prepare versioned APK asset
        id: apk
        env:
          RUN_NUMBER: ${'$'}{{ github.run_number }}
        run: |
          VERSION_TAG="v1.0.${'$'}{RUN_NUMBER}"
          APK_SRC=${'$'}(find app/build/outputs/apk/debug -name "*.apk" | head -n 1)
          if [ -z "${'$'}APK_SRC" ]; then
            echo "::error::No APK found in app/build/outputs/apk/debug!"
            exit 1
          fi
          APK_NAME="StudioMobile-${'$'}{VERSION_TAG}.apk"
          mkdir -p dist
          cp "${'$'}APK_SRC" "dist/${'$'}{APK_NAME}"
          SHA256=${'$'}(sha256sum "dist/${'$'}{APK_NAME}" | awk '{print ${'$'}1}')
          echo "version_tag=${'$'}{VERSION_TAG}" >> "${'$'}GITHUB_OUTPUT"
          echo "apk_path=dist/${'$'}{APK_NAME}" >> "${'$'}GITHUB_OUTPUT"
          echo "apk_name=${'$'}{APK_NAME}" >> "${'$'}GITHUB_OUTPUT"
          echo "sha256=${'$'}{SHA256}" >> "${'$'}GITHUB_OUTPUT"

      - name: Generate Changelog from Git Commits
        id: changelog
        env:
          RELEASE_NOTES: ${'$'}{{ inputs.release_notes }}
          VERSION_TAG: ${'$'}{{ steps.apk.outputs.version_tag }}
          SHA256: ${'$'}{{ steps.apk.outputs.sha256 }}
          COMMIT_SHA: ${'$'}{{ github.sha }}
          BRANCH_NAME: ${'$'}{{ github.ref_name }}
        run: |
          mkdir -p dist
          LAST_TAG=${'$'}(git describe --tags --abbrev=0 2>/dev/null || echo "")
          {
            echo "## Studio Mobile ${'$'}{VERSION_TAG}"
            echo ""
            if [ -n "${'$'}RELEASE_NOTES" ]; then
              printf '%s\n\n' "${'$'}RELEASE_NOTES"
            fi
            echo "### Changes"
            if [ -n "${'$'}LAST_TAG" ]; then
              COMMITS=${'$'}(git log "${'$'}{LAST_TAG}..HEAD" --pretty=format:"- %s (\`%h\` by %an)")
              if [ -n "${'$'}COMMITS" ]; then
                printf '%s\n' "${'$'}COMMITS"
              else
                echo "- Rebuild of \`${'$'}{LAST_TAG}\`."
              fi
            else
              git log -n 15 --pretty=format:"- %s (\`%h\` by %an)"
            fi
            echo ""
            echo ""
            echo "### Build Details"
            echo "- Commit: \`${'$'}{COMMIT_SHA}\`"
            echo "- Branch: \`${'$'}{BRANCH_NAME}\`"
            echo "- SHA-256: \`${'$'}{SHA256}\`"
          } > dist/CHANGELOG.md

      - name: Upload APK artifact
        uses: actions/upload-artifact@v4
        with:
          name: ${'$'}{{ steps.apk.outputs.apk_name }}
          path: ${'$'}{{ steps.apk.outputs.apk_path }}

      - name: Publish GitHub Release with APK & Changelog
        uses: softprops/action-gh-release@v2
        with:
          tag_name: ${'$'}{{ steps.apk.outputs.version_tag }}
          name: "Studio Mobile ${'$'}{{ steps.apk.outputs.version_tag }}"
          body_path: dist/CHANGELOG.md
          files: ${'$'}{{ steps.apk.outputs.apk_path }}
          make_latest: "true"
"""
