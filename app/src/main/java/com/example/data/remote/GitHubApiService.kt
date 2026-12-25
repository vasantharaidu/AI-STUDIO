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
import com.example.data.model.ProjectFile
import com.example.data.model.PushResult
import com.example.data.model.PutActionsSecretRequest
import com.example.data.model.PutFileRequest
import com.example.data.model.PutFileResponse
import com.example.data.model.UpdateRefRequest
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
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

    @GET("user/repos")
    suspend fun listRepositories(
        @Query("sort") sort: String = "updated",
        @Query("per_page") perPage: Int = 50,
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
}

class GitHubRepository {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private fun buildService(token: String): GitHubApiService {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.NONE
        }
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
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GitHubApiService::class.java)
    }

    private fun readableError(e: Exception): String {
        return if (e is HttpException) {
            when (e.code()) {
                401 -> "Invalid or expired GitHub token (401). Check your PAT."
                403 -> "GitHub permission denied or rate limit reached (403). Fine-grained PATs need Contents + Actions Secrets write access."
                404 -> "Repository, branch, or file not found (404)."
                409 -> "Branch conflict (409). Refresh branches and retry."
                422 -> "GitHub validation error (422). Check repo name or file paths."
                else -> "GitHub API error (${e.code()})."
            }
        } else {
            e.localizedMessage ?: "Network error contacting GitHub."
        }
    }

    suspend fun verifyAndFetchUser(token: String): Result<GitHubUser> = withContext(Dispatchers.IO) {
        try {
            val clean = token.trim()
            require(clean.isNotBlank()) { "Please enter a GitHub Personal Access Token." }
            val user = buildService(clean).getAuthenticatedUser()
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(readableError(e), e))
        }
    }

    suspend fun listRepositories(token: String): Result<List<GitHubRepo>> = withContext(Dispatchers.IO) {
        try {
            Result.success(buildService(token).listRepositories())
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
}
