package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GitHubRelease(
    val id: Long,
    @Json(name = "tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    @Json(name = "published_at") val publishedAt: String? = null,
    @Json(name = "html_url") val htmlUrl: String = "",
    val assets: List<GitHubReleaseAsset> = emptyList(),
) {
    fun apkAsset(): GitHubReleaseAsset? =
        assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }

    fun iosAsset(): GitHubReleaseAsset? =
        assets.firstOrNull { it.name.endsWith(".ipa", ignoreCase = true) }
}

enum class BuildTargetPlatform(
    val shortLabel: String,
    val label: String,
    val artifactExt: String,
    val runnerLabel: String,
    val workflowFile: String,
    val workflowPath: String,
    val buildActionLabel: String,
) {
    ANDROID(
        shortLabel = "Android",
        label = "Android (.apk)",
        artifactExt = ".apk",
        runnerLabel = "ubuntu-latest",
        workflowFile = "android-release.yml",
        workflowPath = ".github/workflows/android-release.yml",
        buildActionLabel = "Build Android",
    ),
    IOS(
        shortLabel = "iOS",
        label = "iOS (.ipa)",
        artifactExt = ".ipa",
        runnerLabel = "macos-latest",
        workflowFile = "ios-release.yml",
        workflowPath = ".github/workflows/ios-release.yml",
        buildActionLabel = "Build iOS",
    ),
    BOTH(
        shortLabel = "Both",
        label = "Android + iOS",
        artifactExt = ".apk & .ipa",
        runnerLabel = "ubuntu + macos",
        workflowFile = "mobile-release.yml",
        workflowPath = ".github/workflows/mobile-release.yml",
        buildActionLabel = "Build Both",
    ),
}

@JsonClass(generateAdapter = true)
data class GitHubReleaseAsset(
    val id: Long,
    val name: String,
    val size: Long = 0L,
    @Json(name = "download_count") val downloadCount: Int = 0,
    @Json(name = "browser_download_url") val browserDownloadUrl: String,
    val url: String = "",
    @Json(name = "content_type") val contentType: String = "",
)

@JsonClass(generateAdapter = true)
data class GitHubWorkflowRunsResponse(
    @Json(name = "total_count") val totalCount: Int = 0,
    @Json(name = "workflow_runs") val workflowRuns: List<GitHubWorkflowRun> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GitHubWorkflowRun(
    val id: Long,
    val name: String? = null,
    @Json(name = "run_number") val runNumber: Int = 0,
    val status: String = "", // queued, in_progress, completed
    val conclusion: String? = null, // success, failure, cancelled
    @Json(name = "head_branch") val headBranch: String? = null,
    @Json(name = "head_sha") val headSha: String? = null,
    @Json(name = "html_url") val htmlUrl: String = "",
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
    @Json(name = "head_commit") val headCommit: GitHubHeadCommit? = null,
)

@JsonClass(generateAdapter = true)
data class GitHubHeadCommit(
    val message: String? = null,
)

sealed interface UpdaterStatus {
    data object Idle : UpdaterStatus
    data object Checking : UpdaterStatus
    data class UpToDate(val latestTag: String?) : UpdaterStatus
    data class UpdateAvailable(val release: GitHubRelease, val apkAsset: GitHubReleaseAsset?) : UpdaterStatus
    data class Downloading(
        val release: GitHubRelease,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long,
    ) : UpdaterStatus {
        val progress: Float
            get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }
    data class ReadyToInstall(val release: GitHubRelease, val apkFilePath: String) : UpdaterStatus
    data class Error(val message: String) : UpdaterStatus
}

enum class UpdateMoodTheme {
    AURORA,
    COSMIC,
    CIRCUIT,
    EMBER,
    PRISM,
    OCEAN,
}

enum class UpdateVisualStyle {
    ORBITAL,
    WAVEFORM,
    CONSTELLATION,
    PRISM_SHARDS,
}

data class AiUpdateExperience(
    val seedId: String,
    val generatedAtMs: Long,
    val targetVersion: String,
    val codename: String,
    val headline: String,
    val moodTheme: UpdateMoodTheme,
    val visualStyle: UpdateVisualStyle,
    val accentHex: String,
    val secondaryHex: String,
    val storySummary: String,
    val highlights: List<String>,
    val releaseNotesMarkdown: String,
    val proTip: String,
    val modelUsed: String,
)

sealed interface AiUpdateGenState {
    data object Idle : AiUpdateGenState
    data object Generating : AiUpdateGenState
    data class Ready(val experience: AiUpdateExperience) : AiUpdateGenState
    data class Error(val message: String) : AiUpdateGenState
}

data class UpdaterUiState(
    val status: UpdaterStatus = UpdaterStatus.Idle,
    val repoFullName: String = "",
    val autoCheckEnabled: Boolean = true,
    val autoPushEnabled: Boolean = false,
    val lastCheckedMs: Long = 0L,
    val releases: List<GitHubRelease> = emptyList(),
    val workflowRuns: List<GitHubWorkflowRun> = emptyList(),
    val isWorkflowPushing: Boolean = false,
    val isAutoUpdateDispatching: Boolean = false,
    val showAiUpdateWindow: Boolean = false,
    val aiUpdateState: AiUpdateGenState = AiUpdateGenState.Idle,
    val seenCodenames: List<String> = emptyList(),
    val hasNewRepoChanges: Boolean = false,
    val latestRepoCommitSha: String? = null,
    val latestRepoCommitMessage: String? = null,
    val lastBuiltCommitSha: String? = null,
    val selectedBuildPlatform: BuildTargetPlatform = BuildTargetPlatform.ANDROID,
    val actionBanner: String? = null,
)

object SemVerComparator {
    private val NUMERIC_PARTS = Regex("\\d+")

    fun parseParts(versionTag: String): List<Int> {
        val clean = versionTag.trim().removePrefix("v").removePrefix("V")
        return NUMERIC_PARTS.findAll(clean).mapNotNull { it.value.toIntOrNull() }.toList()
    }

    /**
     * Returns > 0 if remoteTag is strictly newer than localVersion,
     * 0 if equal, < 0 if older.
     */
    fun compare(remoteTag: String, localVersion: String): Int {
        val remote = parseParts(remoteTag)
        val local = parseParts(localVersion)
        val maxLen = maxOf(remote.size, local.size)
        for (i in 0 until maxLen) {
            val r = remote.getOrElse(i) { 0 }
            val l = local.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }
}
