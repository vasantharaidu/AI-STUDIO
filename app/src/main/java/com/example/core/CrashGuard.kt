package com.example.core

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CrashDiagnosis(
    val id: String,
    val timestampMs: Long,
    val appVersion: String,
    val buildType: String,
    val androidVersion: String,
    val deviceModel: String,
    val lastScreen: String,
    val threadName: String,
    val exceptionType: String,
    val message: String,
    val stackTrace: String,
) {
    fun formattedTime(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(timestampMs))

    fun toReportMarkdown(): String = buildString {
        appendLine("## Crash Diagnosis — Studio Mobile")
        appendLine("- **Time:** ${formattedTime()}")
        appendLine("- **App:** v$appVersion ($buildType)")
        appendLine("- **Device:** $deviceModel (Android $androidVersion)")
        appendLine("- **Last Screen:** $lastScreen")
        appendLine("- **Thread:** $threadName")
        appendLine("- **Exception:** `$exceptionType`")
        if (message.isNotBlank()) appendLine("- **Message:** $message")
        appendLine()
        appendLine("```text")
        appendLine(stackTrace.take(2400))
        appendLine("```")
    }
}

/**
 * Lightweight local crash guard that records structured diagnostics synchronously
 * before exiting so crashes can be reviewed and sent to the owner for the next fix.
 */
object CrashGuard {
    private const val PREFS_NAME = "studio_crash_guard"
    private const val KEY_HISTORY = "crash_history_json"
    private const val KEY_LAST_SCREEN = "last_screen"
    private const val MAX_RECORDS = 3

    @Volatile
    private var installed = false

    @Volatile
    private var currentScreen: String = "Launch"

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appCtx = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                recordCrash(appCtx, thread.name, throwable)
            } catch (_: Throwable) {
                // Never mask the original exception with a secondary crash
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    fun recordScreen(context: Context, screenName: String) {
        currentScreen = screenName
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_SCREEN, screenName)
                .apply()
        }
    }

    fun recordHandledIssue(context: Context, area: String, error: Throwable) {
        runCatching {
            val appCtx = context.applicationContext
            recordCrash(appCtx, "handled:$area", error)
        }
    }

    fun getLatestCrash(context: Context): CrashDiagnosis? = getCrashHistory(context).firstOrNull()

    fun getCrashHistory(context: Context): List<CrashDiagnosis> {
        val raw = runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_HISTORY, null)
        }.getOrNull() ?: return emptyList()

        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CrashDiagnosis(
                            id = o.optString("id"),
                            timestampMs = o.optLong("timestampMs", 0L),
                            appVersion = o.optString("appVersion"),
                            buildType = o.optString("buildType"),
                            androidVersion = o.optString("androidVersion"),
                            deviceModel = o.optString("deviceModel"),
                            lastScreen = o.optString("lastScreen"),
                            threadName = o.optString("threadName"),
                            exceptionType = o.optString("exceptionType"),
                            message = o.optString("message"),
                            stackTrace = o.optString("stackTrace"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun clearCrashes(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_HISTORY)
                .commit()
        }
    }

    private fun recordCrash(context: Context, threadName: String, throwable: Throwable) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val stack = sw.toString().lines().take(40).joinToString("\n")
        val now = System.currentTimeMillis()
        val entry = JSONObject().apply {
            put("id", "c_$now")
            put("timestampMs", now)
            put("appVersion", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            put("buildType", BuildConfig.BUILD_TYPE)
            put("androidVersion", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            put("deviceModel", "${Build.MANUFACTURER} ${Build.MODEL}")
            put("lastScreen", prefs.getString(KEY_LAST_SCREEN, currentScreen) ?: currentScreen)
            put("threadName", threadName)
            put("exceptionType", throwable.javaClass.name)
            put("message", throwable.localizedMessage.orEmpty().take(400))
            put("stackTrace", stack.take(3000))
        }

        val existing = runCatching {
            JSONArray(prefs.getString(KEY_HISTORY, "[]") ?: "[]")
        }.getOrDefault(JSONArray())
        val updated = JSONArray().apply {
            put(entry)
            for (i in 0 until minOf(existing.length(), MAX_RECORDS - 1)) {
                put(existing.getJSONObject(i))
            }
        }
        // commit() synchronously so the report survives immediate process exit
        prefs.edit().putString(KEY_HISTORY, updated.toString()).commit()
    }
}
