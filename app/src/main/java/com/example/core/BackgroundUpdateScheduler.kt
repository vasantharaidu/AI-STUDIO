package com.example.core

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.SemVerComparator
import com.example.data.remote.UpdaterRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val TAG = "BackgroundUpdates"
private const val UPDATE_CHECK_JOB_ID = 7401
private const val CHECK_INTERVAL_MS = 30L * 60L * 1000L // 30 minutes
private const val PREFS_NAME = "bg_update_check_prefs"
private const val KEY_LAST_NOTIFIED_TAG = "last_notified_tag"

/**
 * Zero-dependency Android JobScheduler scheduler so the app continues checking
 * for new GitHub releases in the background with zero extra APK size bloat.
 */
object BackgroundUpdateScheduler {
    fun schedulePeriodicCheck(context: Context) {
        runCatching {
            val appCtx = context.applicationContext
            val scheduler = appCtx.getSystemService(JobScheduler::class.java) ?: return
            if (scheduler.getPendingJob(UPDATE_CHECK_JOB_ID) != null) return

            val component = ComponentName(appCtx, UpdateCheckJobService::class.java)
            val jobInfo = JobInfo.Builder(UPDATE_CHECK_JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(CHECK_INTERVAL_MS)
                .build()

            val result = scheduler.schedule(jobInfo)
            Log.d(TAG, "Background update check scheduled (result=$result)")
        }.onFailure { err ->
            Log.w(TAG, "Could not schedule background update check", err)
        }
    }
}

class UpdateCheckJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        activeJob = serviceScope.launch {
            try {
                val appCtx = applicationContext
                val prefs = PreferencesStore(appCtx)
                val autoCheck = prefs.autoCheckUpdates.first()
                val repoFullName = prefs.updateRepoFullName.first().trim()
                if (!autoCheck || !repoFullName.contains("/")) {
                    jobFinished(params, false)
                    return@launch
                }

                val updaterRepo = UpdaterRepository()
                val releasesResult = updaterRepo.fetchReleasesAndRuns(repoFullName, token = null)
                val releases = releasesResult.getOrNull()?.first.orEmpty()
                val latest = releases.firstOrNull { !it.prerelease } ?: releases.firstOrNull()
                if (latest != null && SemVerComparator.compare(latest.tagName, BuildConfig.VERSION_NAME) > 0) {
                    val statePrefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    val lastNotified = statePrefs.getString(KEY_LAST_NOTIFIED_TAG, null)
                    if (lastNotified != latest.tagName) {
                        UpdateNotificationHelper.postUpdateAvailableNotification(appCtx, latest)
                        statePrefs.edit().putString(KEY_LAST_NOTIFIED_TAG, latest.tagName).apply()
                    }
                }
                jobFinished(params, false)
            } catch (e: Exception) {
                Log.w(TAG, "Background update check failed", e)
                jobFinished(params, true)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        return true
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
