package com.example.core

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

/**
 * Helper to share the app either as a text invite / release link or as the actual
 * installed APK file via FileProvider (reusing the existing `updates/` cache path).
 */
object AppShareHelper {
    private const val SHARE_APK_PREFIX = "StudioMobile-share"

    fun buildShareUrl(repoFullName: String?): String? {
        val cleaned = repoFullName?.trim()
            ?.removePrefix("https://github.com/")
            ?.removePrefix("http://github.com/")
            ?.removeSuffix(".git")
            ?.trim('/')
            ?: return null
        val parts = cleaned.split("/")
        if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) return null
        return "https://github.com/${parts[0]}/${parts[1]}/releases/latest"
    }

    fun buildShareMessage(context: Context, repoFullName: String?): String {
        val appName = runCatching { context.getString(R.string.app_name) }.getOrDefault("Studio Mobile")
        val version = BuildConfig.VERSION_NAME
        val url = buildShareUrl(repoFullName)
        return if (url != null) {
            "Check out $appName (v$version) — build apps with Gemini, sync with GitHub, and update directly on Android.\n\nDownload latest release:\n$url"
        } else {
            "Check out $appName (v$version) — build apps with Gemini, sync with GitHub, and explore 365-day animated themes on Android."
        }
    }

    fun installedApkSizeLabel(context: Context): String? {
        return runCatching {
            val sourceDir = context.applicationInfo?.sourceDir ?: return@runCatching null
            val bytes = File(sourceDir).takeIf { it.exists() }?.length() ?: return@runCatching null
            if (bytes <= 0L) return@runCatching null
            String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }.getOrNull()
    }

    fun shareAppLink(context: Context, repoFullName: String?): Result<Unit> {
        return runCatching {
            val appName = runCatching { context.getString(R.string.app_name) }.getOrDefault("Studio Mobile")
            val message = buildShareMessage(context, repoFullName)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "$appName v${BuildConfig.VERSION_NAME}")
                putExtra(Intent.EXTRA_TEXT, message)
            }
            val chooser = Intent.createChooser(sendIntent, "Share $appName").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    suspend fun shareInstalledApk(context: Context): Result<Unit> {
        val appCtx = context.applicationContext
        val copyResult = withContext(Dispatchers.IO) {
            runCatching {
                val sourcePath = appCtx.applicationInfo?.sourceDir
                    ?: throw IllegalStateException("Installed app package path is unavailable.")
                val sourceFile = File(sourcePath)
                if (!sourceFile.exists() || !sourceFile.canRead()) {
                    throw IllegalStateException("Couldn't read the installed APK on this device.")
                }

                val shareDir = File(appCtx.cacheDir, "updates").apply { mkdirs() }
                // Clean older temporary share copies so cache stays small
                shareDir.listFiles()?.forEach { old ->
                    if (old.isFile && old.name.startsWith(SHARE_APK_PREFIX)) {
                        old.delete()
                    }
                }

                val safeVersion = BuildConfig.VERSION_NAME.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val targetFile = File(shareDir, "$SHARE_APK_PREFIX-v$safeVersion.apk")
                FileInputStream(sourceFile).use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                        output.flush()
                    }
                }
                targetFile
            }
        }

        val apkFile = copyResult.getOrElse { return Result.failure(it) }
        return runCatching {
            val appName = runCatching { context.getString(R.string.app_name) }.getOrDefault("Studio Mobile")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "$appName v${BuildConfig.VERSION_NAME}.apk")
                putExtra(Intent.EXTRA_TEXT, "$appName (v${BuildConfig.VERSION_NAME}) Android APK")
                clipData = ClipData.newRawUri("$appName APK", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Share $appName APK").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }
    }
}
