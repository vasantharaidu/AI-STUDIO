package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.data.model.GitHubRelease
import com.example.data.model.GitHubReleaseAsset
import com.example.data.model.GitHubWorkflowRun
import com.example.data.model.GitHubWorkflowRunsResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

interface GitHubUpdatesApi {
    @GET("repos/{owner}/{repo}/releases")
    suspend fun listReleases(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 15,
    ): List<GitHubRelease>

    @GET("repos/{owner}/{repo}/actions/runs")
    suspend fun listWorkflowRuns(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 8,
    ): GitHubWorkflowRunsResponse
}

sealed interface DownloadProgress {
    data class Progress(
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long,
    ) : DownloadProgress
    data class Complete(val file: File) : DownloadProgress
}

class UpdaterRepository {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private fun buildClient(token: String?): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .addInterceptor { chain ->
                val builder = chain.request().newBuilder()
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                if (!token.isNullOrBlank()) {
                    builder.header("Authorization", "Bearer ${token.trim()}")
                }
                chain.proceed(builder.build())
            }
            .build()
    }

    private fun buildService(token: String?): GitHubUpdatesApi {
        return Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(buildClient(token))
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GitHubUpdatesApi::class.java)
    }

    private fun parseRepoFullName(fullName: String): Pair<String, String>? {
        val clean = fullName.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removeSuffix(".git")
            .trim('/')
        val parts = clean.split("/")
        if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) return null
        return parts[0] to parts[1]
    }

    suspend fun fetchReleasesAndRuns(
        repoFullName: String,
        token: String?,
    ): Result<Pair<List<GitHubRelease>, List<GitHubWorkflowRun>>> = withContext(Dispatchers.IO) {
        try {
            val (owner, repo) = parseRepoFullName(repoFullName)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Enter repository as owner/repo (e.g. alice/studio-mobile).")
                )
            val service = buildService(token)
            val releases = service.listReleases(owner, repo).filterNot { it.draft }
            val runs = try {
                service.listWorkflowRuns(owner, repo).workflowRuns
            } catch (_: Exception) {
                emptyList()
            }
            Result.success(releases to runs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            val msg = when (e.code()) {
                404 -> "Repository or releases not found (404). Make sure the repo exists (or connect a token if private)."
                403 -> "GitHub rate limit or permission error (403). Connect your token in the GitHub tab."
                401 -> "Invalid GitHub token (401). Reconnect in the GitHub tab."
                else -> "GitHub API error (${e.code()})."
            }
            Result.failure(IllegalStateException(msg, e))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Network error checking updates.", e))
        }
    }

    fun downloadApk(
        context: Context,
        asset: GitHubReleaseAsset,
        token: String?,
    ): Flow<DownloadProgress> = flow {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean older cached APKs
        updatesDir.listFiles()?.forEach { old -> if (old.isFile) old.delete() }

        val safeFileName = asset.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }
        val targetFile = File(updatesDir, safeFileName)

        // Use API asset URL when token is present (supports private repos), else browser URL
        val authToken = token?.trim()?.takeIf { it.isNotBlank() }
        val useApiAsset = authToken != null && asset.url.isNotBlank()
        val downloadUrl = if (useApiAsset) asset.url else asset.browserDownloadUrl

        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        val requestBuilder = Request.Builder().url(downloadUrl)
        if (useApiAsset && authToken != null) {
            requestBuilder
                .header("Accept", "application/octet-stream")
                .header("Authorization", "Bearer $authToken")
        }

        client.newCall(requestBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Download failed (HTTP ${response.code}).")
            }

            val body = response.body ?: throw IllegalStateException("Empty download response.")
            val total = if (body.contentLength() > 0L) body.contentLength() else asset.size
            var downloaded = 0L
            val startNs = System.nanoTime()
            var lastEmitMs = 0L

            body.byteStream().use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val nowMs = System.currentTimeMillis()
                        if (nowMs - lastEmitMs >= 120L || (total > 0L && downloaded >= total)) {
                            val elapsedSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.1)
                            val speed = (downloaded / elapsedSec).toLong()
                            emit(DownloadProgress.Progress(downloaded, total, speed))
                            lastEmitMs = nowMs
                        }
                    }
                    output.flush()
                }
            }
        }
        emit(DownloadProgress.Complete(targetFile))
    }.flowOn(Dispatchers.IO)

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Could not launch installer.", e))
        }
    }
}
