package com.example.data.remote

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.data.model.GitHubRelease
import com.example.data.model.GitHubReleaseAsset
import com.example.data.model.GitHubWorkflowRun
import com.example.data.model.GitHubWorkflowRunsResponse
import com.squareup.moshi.Moshi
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
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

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
    private val moshi = Moshi.Builder().build()

    // Shared HTTP client avoids rebuilding connection pools, TLS caches & threads on every update check/download
    private val sharedHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .followRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    private fun buildService(token: String?): GitHubUpdatesApi {
        val authToken = token?.trim()?.takeIf { it.isNotBlank() }
        val client = sharedHttpClient.newBuilder()
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val builder = chain.request().newBuilder()
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                if (authToken != null) {
                    builder.header("Authorization", "Bearer $authToken")
                }
                chain.proceed(builder.build())
            }
            .build()
        return Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(client)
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
            val (releases, runs) = coroutineScope {
                val releasesDeferred = async { service.listReleases(owner, repo).filterNot { it.draft } }
                val runsDeferred = async {
                    try {
                        service.listWorkflowRuns(owner, repo).workflowRuns
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
                releasesDeferred.await() to runsDeferred.await()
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

        val requestBuilder = Request.Builder().url(downloadUrl)
        if (useApiAsset && authToken != null) {
            requestBuilder
                .header("Accept", "application/octet-stream")
                .header("Authorization", "Bearer $authToken")
        }

        sharedHttpClient.newCall(requestBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Download failed (HTTP ${response.code}).")
            }

            val body = response.body ?: throw IllegalStateException("Empty download response.")
            val total = if (body.contentLength() > 0L) body.contentLength() else asset.size
            var downloaded = 0L
            val startNs = System.nanoTime()
            var lastEmitMs = 0L
            var lastEmitPercent = -1

            body.byteStream().use { input ->
                BufferedOutputStream(FileOutputStream(targetFile), 64 * 1024).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val nowMs = System.currentTimeMillis()
                        val pct = if (total > 0L) ((downloaded * 100L) / total).toInt() else -1
                        val done = total > 0L && downloaded >= total
                        // Emit at most ~3x/sec or on meaningful % change to eliminate UI jank/lag
                        if (done || (nowMs - lastEmitMs >= 350L && pct != lastEmitPercent)) {
                            val elapsedSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.1)
                            val speed = (downloaded / elapsedSec).toLong()
                            emit(DownloadProgress.Progress(downloaded, total, speed))
                            lastEmitMs = nowMs
                            lastEmitPercent = pct
                        }
                    }
                    output.flush()
                }
            }
        }

        verifyApkForInstall(context, targetFile, expectedSize = asset.size).getOrElse { err ->
            targetFile.delete()
            throw err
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

    fun verifyApkForInstall(
        context: Context,
        apkFile: File,
        expectedSize: Long = -1L,
    ): Result<Unit> {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return Result.failure(IllegalStateException("Downloaded APK file is empty or missing. Please download again."))
        }
        if (expectedSize > 0L && apkFile.length() != expectedSize) {
            return Result.failure(
                IllegalStateException(
                    "Incomplete APK download (${apkFile.length()} of $expectedSize bytes). Check your connection and retry."
                )
            )
        }
        val magic = ByteArray(4)
        val readMagic = runCatching {
            FileInputStream(apkFile).use { it.read(magic) }
        }.getOrDefault(0)
        val isZipHeader = readMagic == 4 &&
            magic[0] == 0x50.toByte() &&
            magic[1] == 0x4B.toByte() &&
            magic[2] == 0x03.toByte() &&
            magic[3] == 0x04.toByte()
        if (!isZipHeader) {
            return Result.failure(
                IllegalStateException("Downloaded file is not a valid APK package (may be an HTML error or expired link). Re-download or check your GitHub token.")
            )
        }

        val pm = context.packageManager
        val archiveInfo = getArchivePackageInfo(pm, apkFile.absolutePath)
            ?: return Result.failure(
                IllegalStateException("Android couldn't parse this APK (corrupt archive or incompatible manifest). Rebuild and try again.")
            )

        if (archiveInfo.packageName != context.packageName) {
            return Result.failure(
                IllegalStateException(
                    "Package ID mismatch: APK is '${archiveInfo.packageName}', installed app is '${context.packageName}'."
                )
            )
        }

        val installedInfo = getInstalledPackageInfo(pm, context.packageName)
        if (installedInfo != null) {
            val archiveVersion = PackageInfoCompat.getLongVersionCode(archiveInfo)
            val installedVersion = PackageInfoCompat.getLongVersionCode(installedInfo)
            if (archiveVersion < installedVersion) {
                return Result.failure(
                    IllegalStateException(
                        "Version downgrade blocked: APK is build #$archiveVersion, installed app is #$installedVersion. Uninstall the current app first to install this build."
                    )
                )
            }

            val archiveCerts = extractSigningCertSha256(archiveInfo)
            val installedCerts = extractSigningCertSha256(installedInfo)
            if (archiveCerts.isNotEmpty() && installedCerts.isNotEmpty() && archiveCerts.intersect(installedCerts).isEmpty()) {
                val archiveShort = archiveCerts.first().take(12).uppercase()
                val installedShort = installedCerts.first().take(12).uppercase()
                return Result.failure(
                    IllegalStateException(
                        "Signing key mismatch ($archiveShort vs $installedShort). Uninstall the existing app once to install this APK, and sync DEBUG_KEYSTORE_BASE64 in GitHub Secrets for future updates."
                    )
                )
            }
        }

        return Result.success(Unit)
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> {
        verifyApkForInstall(context, apkFile).onFailure { err ->
            return Result.failure(err)
        }
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                clipData = ClipData.newRawUri("Studio Mobile Update", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) == null) {
                return Result.failure(IllegalStateException("No system package installer found on this device."))
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Could not launch installer.", e))
        }
    }

    @Suppress("DEPRECATION")
    private fun getArchivePackageInfo(pm: PackageManager, apkPath: String): PackageInfo? {
        return runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                    pm.getPackageArchiveInfo(
                        apkPath,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
                    )
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ->
                    pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNING_CERTIFICATES)
                else ->
                    pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNATURES)
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun getInstalledPackageInfo(pm: PackageManager, packageName: String): PackageInfo? {
        return runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                    pm.getPackageInfo(
                        packageName,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
                    )
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ->
                    pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                else ->
                    pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun extractSigningCertSha256(pkgInfo: PackageInfo): Set<String> {
        val rawSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pkgInfo.signingInfo
            if (info != null) {
                if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
            } else {
                pkgInfo.signatures
            }
        } else {
            pkgInfo.signatures
        } ?: return emptySet()

        val digest = MessageDigest.getInstance("SHA-256")
        return rawSignatures.mapNotNull { sig ->
            runCatching {
                digest.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
            }.getOrNull()
        }.toSet()
    }
}
