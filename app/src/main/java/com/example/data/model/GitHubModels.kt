package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GitHubUser(
    val login: String,
    val name: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "public_repos") val publicRepos: Int = 0,
    @Json(name = "total_private_repos") val totalPrivateRepos: Int? = null,
    @Json(name = "html_url") val htmlUrl: String = "",
)

@JsonClass(generateAdapter = true)
data class GitHubRepo(
    val id: Long,
    val name: String,
    @Json(name = "full_name") val fullName: String,
    val description: String? = null,
    @Json(name = "private") val isPrivate: Boolean = false,
    @Json(name = "default_branch") val defaultBranch: String = "main",
    val language: String? = null,
    @Json(name = "stargazers_count") val stargazersCount: Int = 0,
    @Json(name = "updated_at") val updatedAt: String? = null,
    @Json(name = "html_url") val htmlUrl: String = "",
    val owner: GitHubOwner,
)

@JsonClass(generateAdapter = true)
data class GitHubOwner(
    val login: String,
)

@JsonClass(generateAdapter = true)
data class GitHubBranch(
    val name: String,
    val commit: GitHubBranchCommit,
)

@JsonClass(generateAdapter = true)
data class GitHubBranchCommit(
    val sha: String,
)

@JsonClass(generateAdapter = true)
data class GitHubContentItem(
    val name: String,
    val path: String,
    val sha: String,
    val size: Long = 0L,
    val type: String, // "file" or "dir"
    val content: String? = null,
    val encoding: String? = null,
    @Json(name = "html_url") val htmlUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class CreateRepoRequest(
    val name: String,
    val description: String,
    @Json(name = "private") val isPrivate: Boolean,
    @Json(name = "auto_init") val autoInit: Boolean,
)

@JsonClass(generateAdapter = true)
data class PutFileRequest(
    val message: String,
    val content: String, // Base64 encoded
    val branch: String,
    val sha: String? = null,
)

@JsonClass(generateAdapter = true)
data class PutFileResponse(
    val commit: GitHubCommitSummary? = null,
)

@JsonClass(generateAdapter = true)
data class GitHubCommitSummary(
    val sha: String,
    @Json(name = "html_url") val htmlUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class GitRefResponse(
    val ref: String,
    @Json(name = "object") val refObject: GitRefObject,
)

@JsonClass(generateAdapter = true)
data class GitRefObject(
    val sha: String,
)

@JsonClass(generateAdapter = true)
data class GitCommitDetailResponse(
    val sha: String,
    val tree: GitTreeRef,
    val message: String? = null,
)

@JsonClass(generateAdapter = true)
data class GitTreeRef(
    val sha: String,
)

@JsonClass(generateAdapter = true)
data class CreateBlobRequest(
    val content: String,
    val encoding: String = "utf-8",
)

@JsonClass(generateAdapter = true)
data class CreateBlobResponse(
    val sha: String,
)

@JsonClass(generateAdapter = true)
data class CreateTreeRequest(
    @Json(name = "base_tree") val baseTree: String,
    val tree: List<CreateTreeEntry>,
)

@JsonClass(generateAdapter = true)
data class CreateTreeEntry(
    val path: String,
    val mode: String = "100644",
    val type: String = "blob",
    val sha: String,
)

@JsonClass(generateAdapter = true)
data class CreateTreeResponse(
    val sha: String,
)

@JsonClass(generateAdapter = true)
data class CreateCommitRequest(
    val message: String,
    val tree: String,
    val parents: List<String>,
)

@JsonClass(generateAdapter = true)
data class CreateCommitResponse(
    val sha: String,
    @Json(name = "html_url") val htmlUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class UpdateRefRequest(
    val sha: String,
    val force: Boolean = false,
)

data class PushResult(
    val commitSha: String,
    val commitUrl: String,
    val pushedFileCount: Int,
    val repoFullName: String,
    val branch: String,
)

@JsonClass(generateAdapter = true)
data class ActionsPublicKeyResponse(
    @Json(name = "key_id") val keyId: String,
    val key: String, // Base64-encoded 32-byte X25519 public key
)

@JsonClass(generateAdapter = true)
data class ActionsSecretSummary(
    val name: String,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class ActionsSecretsListResponse(
    @Json(name = "total_count") val totalCount: Int = 0,
    val secrets: List<ActionsSecretSummary> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class PutActionsSecretRequest(
    @Json(name = "encrypted_value") val encryptedValue: String,
    @Json(name = "key_id") val keyId: String,
)

@JsonClass(generateAdapter = true)
data class CreateIssueRequest(
    val title: String,
    val body: String,
    val labels: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class CreateIssueResponse(
    val number: Int,
    @Json(name = "html_url") val htmlUrl: String = "",
    val title: String = "",
)

@JsonClass(generateAdapter = true)
data class GitTreeNode(
    val path: String = "",
    val type: String = "", // "blob" or "tree"
    val size: Long? = null,
)

@JsonClass(generateAdapter = true)
data class GitTreeResponse(
    val tree: List<GitTreeNode> = emptyList(),
    val truncated: Boolean = false,
)
