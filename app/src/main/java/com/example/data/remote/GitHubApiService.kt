package com.example.data.remote

import android.util.Base64
import com.example.core.GitHubSealedBox
import com.example.data.model.ActionsPublicKeyResponse
import com.example.data.model.ActionsSecretSummary
import com.example.data.model.ActionsSecretsListResponse
import com.example.data.model.CreateBlobRequest
import com.example.data.model.CreateBlobResponse
import com.example.data.model.CreateCommitRequest
import com.example.data.model.CreateCommitResponse
import com.example.data.model.CreateRepoRequest
import com.example.data.model.CreateTreeEntry
import com.example.data.model.CreateTreeRequest
import com.example.data.model.CreateTreeResponse
import com.example.data.model.GitCommitDetailResponse
import com.example.data.model.GitHubBranch
import com.example.data.model.GitHubContentItem
import com.example.data.model.GitHubRepo
import com.example.data.model.GitHubUser
import com.example.data.model.GitRefResponse
import com.example.data.model.GitTreeResponse
import com.example.data.model.ProjectFile
import com.example.data.model.PushResult
import com.example.data.model.PutActionsSecretRequest
import com.example.data.model.CreateIssueRequest
import com.example.data.model.CreateIssueResponse
import com.example.data.model.PutFileRequest
import com.example.data.model.PutFileResponse
import com.example.data.model.UpdateRefRequest
import com.squareup.moshi.Moshi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

interface GitHubApiService {
    @GET("user")
    suspend fun getAuthenticatedUser(): GitHubUser

    @GET("user")
    suspend fun getAuthenticatedUserResponse(): Response<GitHubUser>

    @GET("user/repos")
    suspend fun listRepositories(
        @Query("sort") sort: String = "updated",
        @Query("per_page") perPage: Int = 100,
        @Query("page") page: Int = 1,
        @Query("affiliation") affiliation: String = "owner,collaborator,organization_member",
    ): List<GitHubRepo>

    @POST("user/repos")
    suspend fun createRepository(@Body request: CreateRepoRequest): GitHubRepo

    @GET("repos/{owner}/{repo}/branches")
    suspend fun listBranches(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 50,
    ): List<GitHubBranch>

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getContentsList(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Query("ref") ref: String,
    ): List<GitHubContentItem>

    @GET("repos/{owner}/{repo}/contents")
    suspend fun getRootContents(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("ref") ref: String,
    ): List<GitHubContentItem>

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getFileContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Query("ref") ref: String,
    ): GitHubContentItem

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun putFileContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Body request: PutFileRequest,
    ): PutFileResponse

    @GET("repos/{owner}/{repo}/git/ref/heads/{branch}")
    suspend fun getBranchRef(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("branch", encoded = true) branch: String,
    ): GitRefResponse

    @GET("repos/{owner}/{repo}/git/commits/{sha}")
    suspend fun getGitCommit(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("sha") sha: String,
    ): GitCommitDetailResponse

    @GET("repos/{owner}/{repo}/git/trees/{tree_sha}")
    suspend fun getGitTree(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("tree_sha") treeSha: String,
        @Query("recursive") recursive: Int = 1,
    ): GitTreeResponse

    @POST("repos/{owner}/{repo}/git/blobs")
    suspend fun createBlob(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body request: CreateBlobRequest,
    ): CreateBlobResponse

    @POST("repos/{owner}/{repo}/git/trees")
    suspend fun createTree(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body request: CreateTreeRequest,
    ): CreateTreeResponse

    @POST("repos/{owner}/{repo}/git/commits")
    suspend fun createCommit(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body request: CreateCommitRequest,
    ): CreateCommitResponse

    @PATCH("repos/{owner}/{repo}/git/refs/heads/{branch}")
    suspend fun updateBranchRef(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("branch", encoded = true) branch: String,
        @Body request: UpdateRefRequest,
    ): GitRefResponse

    @GET("repos/{owner}/{repo}/actions/secrets")
    suspend fun listActionsSecrets(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 50,
    ): ActionsSecretsListResponse

    @GET("repos/{owner}/{repo}/actions/secrets/public-key")
    suspend fun getActionsPublicKey(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
    ): ActionsPublicKeyResponse

    @PUT("repos/{owner}/{repo}/actions/secrets/{secret_name}")
    suspend fun putActionsSecret(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("secret_name") secretName: String,
        @Body request: PutActionsSecretRequest,
    ): Response<Unit>

    @POST("repos/{owner}/{repo}/issues")
    suspend fun createIssue(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body request: CreateIssueRequest,
    ): CreateIssueResponse

    @POST("repos/{owner}/{repo}/actions/workflows/{workflow_id}/dispatches")
    suspend fun dispatchWorkflow(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("workflow_id") workflowId: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>,
    ): Response<Unit>
}

data class GitHubTokenDiagnostic(
    val isFineGrained: Boolean,
    val oauthScopes: List<String>,
    val hasRepoScope: Boolean?,
    val hasWorkflowScope: Boolean?,
) {
    val tokenTypeLabel: String
        get() = if (isFineGrained) "Fine-grained PAT" else "Classic PAT"

    val hasAllClassicScopes: Boolean
        get() = !isFineGrained && hasRepoScope == true && hasWorkflowScope == true
}

data class GitHubVerifiedAccount(
    val user: GitHubUser,
    val diagnostic: GitHubTokenDiagnostic,
)

class GitHubRepository {
    private val moshi: Moshi = Moshi.Builder().build()

    private fun buildService(token: String): GitHubApiService {
        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("Authorization", "Bearer ${token.trim()}")
                    .build()
                chain.proceed(request)
            }
            .build()

        return Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GitHubApiService::class.java)
    }

    private fun parseGitHubErrorMessage(e: HttpException): String? {
        return try {
            val raw = e.response()?.errorBody()?.string().orEmpty()
            if (raw.isBlank()) return null
            val obj = org.json.JSONObject(raw)
            obj.optString("message").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun readableError(e: Exception): String {
        return if (e is HttpException) {
            val ghMessage = parseGitHubErrorMessage(e)
            val remaining = e.response()?.headers()?.get("X-RateLimit-Remaining")
            val acceptedPerms = e.response()?.headers()?.get("X-Accepted-GitHub-Permissions")
            when (e.code()) {
                401 -> "GitHub token is invalid or expired (401). Tap Replace Token to sign in again."
                403 -> {
                    when {
                        remaining == "0" -> "GitHub API rate limit reached (403). Wait a few minutes and tap Refresh."
                        ghMessage?.contains("resource not accessible", ignoreCase = true) == true -> {
                            val needed = if (!acceptedPerms.isNullOrBlank()) " Needs: $acceptedPerms." else " Needs: Contents, Actions & Secrets (Read/Write)."
                            "Token lacks permission for this action (403).$needed"
                        }
                        ghMessage?.contains("workflow", ignoreCase = true) == true -> {
                            "Token needs the 'workflow' permission to push CI files (403). Replace your token with repo + workflow scopes."
                        }
                        !ghMessage.isNullOrBlank() -> "GitHub 403: $ghMessage"
                        else -> "GitHub permission denied (403). Make sure your token has repo + workflow (Classic) or Contents, Actions & Secrets Read/Write (Fine-grained)."
                    }
                }
                404 -> {
                    if (!ghMessage.isNullOrBlank() && ghMessage.contains("not found", ignoreCase = true)) {
                        "Not found on GitHub (404). Make sure your token has access to this repository."
                    } else {
                        "Repository, branch, or file not found (404)."
                    }
                }
                409 -> "Branch conflict (409). Refresh branches and retry."
                422 -> ghMessage?.let { "GitHub validation error (422): $it" }
                    ?: "GitHub validation error (422). Check repo name or file paths."
                else -> ghMessage?.let { "GitHub API error (${e.code()}): $it" }
                    ?: "GitHub API error (${e.code()})."
            }
        } else {
            e.localizedMessage ?: "Network error contacting GitHub."
        }
    }

    suspend fun verifyAndFetchUser(token: String): Result<GitHubUser> =
        verifyAndFetchAccount(token).map { it.user }

    suspend fun verifyAndFetchAccount(token: String): Result<GitHubVerifiedAccount> = withContext(Dispatchers.IO) {
        try {
            val clean = token.trim()
            require(clean.isNotBlank()) { "Please enter a GitHub Personal Access Token." }
            val response = buildService(clean).getAuthenticatedUserResponse()
            if (!response.isSuccessful) {
                throw HttpException(response)
            }
            val user = response.body() ?: error("GitHub returned an empty user profile.")
            val isFineGrained = clean.startsWith("github_pat_")
            val rawScopes = response.headers()["X-OAuth-Scopes"].orEmpty()
            val scopes = rawScopes.split(",")
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
            val hasRepo = if (isFineGrained) null else ("repo" in scopes)
            val hasWorkflow = if (isFineGrained) null else ("workflow" in scopes)
            Result.success(
                GitHubVerifiedAccount(
                    user = user,
                    diagnostic = GitHubTokenDiagnostic(
                        isFineGrained = isFineGrained,
                        oauthScopes = scopes,
                        hasRepoScope = hasRepo,
                        hasWorkflowScope = hasWorkflow,
                    ),
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    suspend fun listRepositories(token: String): Result<List<GitHubRepo>> = withContext(Dispatchers.IO) {
        try {
            val service = buildService(token)
            val all = mutableListOf<GitHubRepo>()
            for (page in 1..3) {
                val batch = service.listRepositories(perPage = 100, page = page)
                all.addAll(batch)
                if (batch.size < 100) break
            }
            Result.success(all.distinctBy { it.id })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    /**
     * Fetches key text/source files from a GitHub repo (up to maxFiles) for syncing into a Studio Project.
     */
    suspend fun fetchRepoSyncFiles(
        token: String,
        owner: String,
        repo: String,
        branch: String,
        maxFiles: Int = 25,
    ): Result<List<ProjectFile>> = withContext(Dispatchers.IO) {
        try {
            val service = buildService(token)
            val textExtensions = setOf(
                "kt", "kts", "java", "xml", "json", "md", "yml", "yaml", "properties",
                "ts", "tsx", "js", "jsx", "css", "html", "py", "go", "rs", "swift",
                "sql", "sh", "txt", "toml", "rules", "gradle", "env",
            )
            val queue = ArrayDeque<String>()
            queue.add("")
            val collected = mutableListOf<ProjectFile>()
            var dirsScanned = 0

            while (queue.isNotEmpty() && collected.size < maxFiles && dirsScanned < 10) {
                val dirPath = queue.removeFirst()
                dirsScanned++
                val entries = try {
                    if (dirPath.isBlank()) service.getRootContents(owner, repo, branch)
                    else service.getContentsList(owner, repo, dirPath, branch)
                } catch (_: HttpException) {
                    emptyList()
                }
                for (item in entries) {
                    if (collected.size >= maxFiles) break
                    if (item.type == "dir") {
                        val skip = item.name.startsWith(".") && item.name != ".github"
                        if (!skip && item.name !in setOf("build", "node_modules", "dist", "captures", ".gradle")) {
                            queue.addLast(item.path)
                        }
                    } else if (item.type == "file" && item.size in 1..750_000) {
                        val ext = item.name.substringAfterLast('.', "").lowercase()
                        val isTextConfig = item.name.startsWith("README") || item.name == "Dockerfile" ||
                            item.name == ".gitignore" || ext in textExtensions
                        if (isTextConfig) {
                            val content = try {
                                val fileObj = service.getFileContent(owner, repo, item.path, branch)
                                val raw = fileObj.content?.replace("\n", "") ?: ""
                                if (fileObj.encoding == "base64" && raw.isNotEmpty()) {
                                    String(Base64.decode(raw, Base64.DEFAULT), StandardCharsets.UTF_8)
                                } else {
                                    raw
                                }
                            } catch (_: Exception) {
                                null
                            }
                            if (!content.isNullOrBlank()) {
                                collected.add(
                                    ProjectFile(
                                        path = item.path,
                                        language = ext.ifBlank { "text" },
                                        content = content.take(790_000),
                                    )
                                )
                            }
                        }
                    }
                }
            }
            Result.success(collected)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    suspend fun createRepository(
        token: String,
        name: String,
        description: String,
        isPrivate: Boolean,
        autoInit: Boolean,
    ): Result<GitHubRepo> = withContext(Dispatchers.IO) {
        try {
            val repo = buildService(token).createRepository(
                CreateRepoRequest(
                    name = name.trim(),
                    description = description.trim(),
                    isPrivate = isPrivate,
                    autoInit = autoInit,
                )
            )
            Result.success(repo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    suspend fun listBranches(token: String, owner: String, repo: String): Result<List<GitHubBranch>> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(buildService(token).listBranches(owner, repo))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(IllegalStateException(readableError(e), e))
            }
        }

    suspend fun listDirectory(
        token: String,
        owner: String,
        repo: String,
        path: String,
        branch: String,
    ): Result<List<GitHubContentItem>> = withContext(Dispatchers.IO) {
        try {
            val service = buildService(token)
            val items = if (path.isBlank()) {
                service.getRootContents(owner, repo, branch)
            } else {
                service.getContentsList(owner, repo, path.trimStart('/'), branch)
            }
            Result.success(items.sortedWith(compareBy({ it.type != "dir" }, { it.name.lowercase() })))
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 404) {
                Result.success(emptyList())
            } else {
                Result.failure(IllegalStateException(readableError(e), e))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    suspend fun fetchFileText(
        token: String,
        owner: String,
        repo: String,
        path: String,
        branch: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val item = buildService(token).getFileContent(owner, repo, path.trimStart('/'), branch)
            val raw = item.content?.replace("\n", "") ?: return@withContext Result.success("")
            val decoded = if (item.encoding == "base64") {
                String(Base64.decode(raw, Base64.DEFAULT), StandardCharsets.UTF_8)
            } else {
                raw
            }
            Result.success(decoded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    /**
     * Pushes one or more ProjectFiles to GitHub.
     * Uses the Git Data API (blobs -> tree -> single commit -> ref update) when the branch exists
     * for clean atomic multi-file commits. Falls back to the Contents API if the repository is empty.
     */
    suspend fun pushFiles(
        token: String,
        repo: GitHubRepo,
        branch: String,
        commitMessage: String,
        files: List<ProjectFile>,
    ): Result<PushResult> = withContext(Dispatchers.IO) {
        try {
            require(files.isNotEmpty()) { "Select at least one file to push." }
            val cleanMessage = commitMessage.trim().ifBlank { "Update files from Studio Mobile" }
            val service = buildService(token)
            val owner = repo.owner.login
            val repoName = repo.name

            val existingHeadSha: String? = try {
                service.getBranchRef(owner, repoName, branch).refObject.sha
            } catch (e: HttpException) {
                if (e.code() == 404 || e.code() == 409) null else throw e
            }

            if (existingHeadSha != null) {
                // Atomic single-commit push via Git Data API
                val headCommit = service.getGitCommit(owner, repoName, existingHeadSha)
                val treeEntries = files.map { file ->
                    val normalizedPath = file.path.trim().trimStart('/').replace('\\', '/')
                    require(normalizedPath.isNotBlank() && !normalizedPath.contains("..")) {
                        "Invalid file path: ${file.path}"
                    }
                    val blob = service.createBlob(
                        owner,
                        repoName,
                        CreateBlobRequest(content = file.content, encoding = "utf-8"),
                    )
                    CreateTreeEntry(path = normalizedPath, sha = blob.sha)
                }
                val newTree = service.createTree(
                    owner,
                    repoName,
                    CreateTreeRequest(baseTree = headCommit.tree.sha, tree = treeEntries),
                )
                val newCommit = service.createCommit(
                    owner,
                    repoName,
                    CreateCommitRequest(
                        message = cleanMessage,
                        tree = newTree.sha,
                        parents = listOf(existingHeadSha),
                    ),
                )
                service.updateBranchRef(
                    owner,
                    repoName,
                    branch,
                    UpdateRefRequest(sha = newCommit.sha, force = false),
                )
                Result.success(
                    PushResult(
                        commitSha = newCommit.sha,
                        commitUrl = newCommit.htmlUrl ?: "${repo.htmlUrl}/commit/${newCommit.sha}",
                        pushedFileCount = files.size,
                        repoFullName = repo.fullName,
                        branch = branch,
                    )
                )
            } else {
                // Empty repository fallback: Contents API initializes the branch on first file
                var lastSha = ""
                var lastUrl = repo.htmlUrl
                for (file in files) {
                    val normalizedPath = file.path.trim().trimStart('/').replace('\\', '/')
                    require(normalizedPath.isNotBlank() && !normalizedPath.contains("..")) {
                        "Invalid file path: ${file.path}"
                    }
                    val encoded = Base64.encodeToString(
                        file.content.toByteArray(StandardCharsets.UTF_8),
                        Base64.NO_WRAP,
                    )
                    val existingSha = try {
                        service.getFileContent(owner, repoName, normalizedPath, branch).sha
                    } catch (_: HttpException) {
                        null
                    }
                    val response = service.putFileContent(
                        owner = owner,
                        repo = repoName,
                        path = normalizedPath,
                        request = PutFileRequest(
                            message = cleanMessage,
                            content = encoded,
                            branch = branch,
                            sha = existingSha,
                        ),
                    )
                    response.commit?.let {
                        lastSha = it.sha
                        lastUrl = it.htmlUrl ?: "${repo.htmlUrl}/commit/${it.sha}"
                    }
                }
                Result.success(
                    PushResult(
                        commitSha = lastSha,
                        commitUrl = lastUrl,
                        pushedFileCount = files.size,
                        repoFullName = repo.fullName,
                        branch = branch,
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    suspend fun listRepoSecrets(
        token: String,
        owner: String,
        repo: String,
    ): Result<List<ActionsSecretSummary>> = withContext(Dispatchers.IO) {
        try {
            val response = buildService(token).listActionsSecrets(owner, repo)
            Result.success(response.secrets.sortedBy { it.name })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    suspend fun uploadRepoSecret(
        token: String,
        owner: String,
        repo: String,
        secretName: String,
        secretValue: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanName = secretName.trim().uppercase()
            require(cleanName.matches(Regex("^[A-Z_][A-Z0-9_]*$"))) {
                "Secret name must use A-Z, 0-9, and underscores (cannot start with a digit)."
            }
            require(!cleanName.startsWith("GITHUB_")) {
                "Secret names cannot start with GITHUB_."
            }
            require(secretValue.isNotEmpty()) {
                "Secret value cannot be empty."
            }
            val service = buildService(token)
            val publicKey = service.getActionsPublicKey(owner, repo)
            val encryptedValue = GitHubSealedBox.encryptForGitHub(secretValue, publicKey.key)
            val response = service.putActionsSecret(
                owner = owner,
                repo = repo,
                secretName = cleanName,
                request = PutActionsSecretRequest(
                    encryptedValue = encryptedValue,
                    keyId = publicKey.keyId,
                ),
            )
            if (!response.isSuccessful) {
                throw HttpException(response)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    /**
     * Commits any text or binary file up to 25 MB directly to GitHub using base64 Git blobs.
     * Supports images, JSON, keystores, archives, source code, and configs seamlessly.
     */
    suspend fun pushBinaryOrLargeFile(
        token: String,
        repo: GitHubRepo,
        branch: String,
        path: String,
        bytes: ByteArray,
        commitMessage: String,
    ): Result<PushResult> = withContext(Dispatchers.IO) {
        try {
            val maxBytes = 25 * 1024 * 1024
            require(bytes.isNotEmpty()) { "Selected file is empty." }
            require(bytes.size <= maxBytes) { "File exceeds the 25 MB limit (${bytes.size / (1024 * 1024)} MB)." }
            val normalizedPath = path.trim().trimStart('/').replace('\\', '/')
            require(normalizedPath.isNotBlank() && !normalizedPath.contains("..")) {
                "Invalid target path: $path"
            }
            val cleanMessage = commitMessage.trim().ifBlank { "chore: commit $normalizedPath from Studio Mobile" }
            val service = buildService(token)
            val owner = repo.owner.login
            val repoName = repo.name
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)

            val existingHeadSha: String? = try {
                service.getBranchRef(owner, repoName, branch).refObject.sha
            } catch (e: HttpException) {
                if (e.code() == 404 || e.code() == 409) null else throw e
            }

            if (existingHeadSha != null) {
                val headCommit = service.getGitCommit(owner, repoName, existingHeadSha)
                val blob = service.createBlob(
                    owner,
                    repoName,
                    CreateBlobRequest(content = encoded, encoding = "base64"),
                )
                val newTree = service.createTree(
                    owner,
                    repoName,
                    CreateTreeRequest(
                        baseTree = headCommit.tree.sha,
                        tree = listOf(CreateTreeEntry(path = normalizedPath, sha = blob.sha)),
                    ),
                )
                val newCommit = service.createCommit(
                    owner,
                    repoName,
                    CreateCommitRequest(
                        message = cleanMessage,
                        tree = newTree.sha,
                        parents = listOf(existingHeadSha),
                    ),
                )
                service.updateBranchRef(
                    owner,
                    repoName,
                    branch,
                    UpdateRefRequest(sha = newCommit.sha, force = false),
                )
                Result.success(
                    PushResult(
                        commitSha = newCommit.sha,
                        commitUrl = newCommit.htmlUrl ?: "${repo.htmlUrl}/commit/${newCommit.sha}",
                        pushedFileCount = 1,
                        repoFullName = repo.fullName,
                        branch = branch,
                    )
                )
            } else {
                val existingSha = try {
                    service.getFileContent(owner, repoName, normalizedPath, branch).sha
                } catch (_: HttpException) {
                    null
                }
                val response = service.putFileContent(
                    owner = owner,
                    repo = repoName,
                    path = normalizedPath,
                    request = PutFileRequest(
                        message = cleanMessage,
                        content = encoded,
                        branch = branch,
                        sha = existingSha,
                    ),
                )
                val sha = response.commit?.sha.orEmpty()
                Result.success(
                    PushResult(
                        commitSha = sha,
                        commitUrl = response.commit?.htmlUrl ?: "${repo.htmlUrl}/commit/$sha",
                        pushedFileCount = 1,
                        repoFullName = repo.fullName,
                        branch = branch,
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    suspend fun triggerWorkflowDispatch(
        token: String,
        owner: String,
        repo: String,
        branch: String,
        releaseNotes: String,
        workflowFile: String = "android-release.yml",
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val payload = mapOf(
                "ref" to branch.ifBlank { "main" },
                "inputs" to mapOf(
                    "release_notes" to releaseNotes.take(4000),
                ),
            )
            val response = buildService(token).dispatchWorkflow(
                owner = owner,
                repo = repo,
                workflowId = workflowFile,
                body = payload,
            )
            if (!response.isSuccessful) {
                throw HttpException(response)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    suspend fun fetchLatestBranchCommit(
        token: String,
        owner: String,
        repo: String,
        branch: String,
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        try {
            val service = buildService(token)
            val safeBranch = branch.ifBlank { "main" }
            val ref = service.getBranchRef(owner, repo, safeBranch)
            val sha = ref.refObject.sha
            val msg = runCatching {
                service.getGitCommit(owner, repo, sha).message.orEmpty().lineSequence().firstOrNull().orEmpty()
            }.getOrDefault("")
            Result.success(sha to msg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    suspend fun createIssue(
        token: String,
        owner: String,
        repo: String,
        title: String,
        body: String,
        labels: List<String> = emptyList(),
    ): Result<CreateIssueResponse> = withContext(Dispatchers.IO) {
        try {
            val service = buildService(token)
            val created = service.createIssue(
                owner = owner,
                repo = repo,
                request = CreateIssueRequest(
                    title = title,
                    body = body,
                    labels = labels,
                ),
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    /**
     * Returns sorted list of readable source/config file paths in the repo using one recursive tree call.
     */
    suspend fun fetchRepoTreePaths(
        token: String,
        owner: String,
        repo: String,
        branch: String,
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val service = buildService(token)
            val safeBranch = branch.ifBlank { "main" }
            val ref = service.getBranchRef(owner, repo, safeBranch)
            val commit = service.getGitCommit(owner, repo, ref.refObject.sha)
            val treeResp = service.getGitTree(owner, repo, commit.tree.sha, recursive = 1)
            val skippedDirs = setOf("build/", ".gradle/", "node_modules/", "dist/", ".git/", "captures/")
            val textExtensions = setOf(
                "kt", "kts", "java", "xml", "json", "md", "yml", "yaml", "properties",
                "ts", "tsx", "js", "jsx", "css", "html", "py", "go", "rs", "swift",
                "sql", "sh", "txt", "toml", "rules", "gradle", "pro",
            )
            val paths = treeResp.tree
                .asSequence()
                .filter { it.type == "blob" && (it.size ?: 0L) in 1..400_000L }
                .map { it.path }
                .filter { path ->
                    skippedDirs.none { path.startsWith(it) || path.contains("/$it") }
                }
                .filter { path ->
                    val name = path.substringAfterLast('/')
                    val ext = name.substringAfterLast('.', "").lowercase()
                    ext in textExtensions || name.startsWith("README") || name == "Dockerfile" || name == ".gitignore"
                }
                .sorted()
                .toList()
            Result.success(paths)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    /**
     * Fetches up to [paths].size small text files in parallel from GitHub for repo-aware AI edits.
     */
    suspend fun fetchMultipleFiles(
        token: String,
        owner: String,
        repo: String,
        branch: String,
        paths: List<String>,
        maxBytesPerFile: Int = 14_000,
    ): Map<String, String> = withContext(Dispatchers.IO) {
        if (paths.isEmpty()) return@withContext emptyMap()
        val service = buildService(token)
        val safeBranch = branch.ifBlank { "main" }
        coroutineScope {
            paths.distinct().take(6).map { path ->
                async {
                    try {
                        val item = service.getFileContent(owner, repo, path.trimStart('/'), safeBranch)
                        val raw = item.content?.replace("\n", "") ?: return@async null
                        val decoded = if (item.encoding == "base64") {
                            String(Base64.decode(raw, Base64.DEFAULT), StandardCharsets.UTF_8)
                        } else {
                            raw
                        }
                        path to decoded.take(maxBytesPerFile)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                }
            }.awaitAll().filterNotNull().toMap()
        }
    }
}
