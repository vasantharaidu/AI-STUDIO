package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val LAST_CI_TOKEN_KEY = "studio_mobile_last_ci_debug_token"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )

            // Priority 1: Launch Intent extra (required by AI Studio runtime harness).
            val intentDebugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()
            // Priority 2: Build-time secret injected from GitHub Actions CI debug builds.
            val ciDebugToken = BuildConfig.CI_APPCHECK_DEBUG_TOKEN.trim()

            if (!intentDebugToken.isNullOrEmpty()) {
                // Synchronous commit() is required before DebugAppCheckProviderFactory reads it.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, intentDebugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured from launch Intent.")
            } else if (ciDebugToken.isNotEmpty()) {
                val lastCiToken = prefs.getString(LAST_CI_TOKEN_KEY, null)
                val existingSecret = prefs.getString(DEBUG_SECRET_KEY, null)
                if (existingSecret.isNullOrBlank() || ciDebugToken != lastCiToken) {
                    prefs.edit()
                        .putString(DEBUG_SECRET_KEY, ciDebugToken)
                        .putString(LAST_CI_TOKEN_KEY, ciDebugToken)
                        .commit()
                    Log.d(TAG, "App Check debug secret configured from CI build secret.")
                }
            } else {
                Log.w(TAG, "No debug token found in Intent extra or CI build secret.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

fun getStoredAppCheckDebugToken(context: Context): String? {
    return try {
        val app = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context) ?: return null
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX${app.persistenceKey}",
            Context.MODE_PRIVATE,
        )
        prefs.getString(DEBUG_SECRET_KEY, null)?.takeIf { it.isNotBlank() }
    } catch (e: Exception) {
        Log.w(TAG, "Unable to read App Check debug token: ${e.message}")
        null
    }
}

fun saveAppCheckDebugToken(context: Context, token: String): Boolean {
    val clean = token.trim()
    if (clean.isEmpty()) return false
    return try {
        val app = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context) ?: return false
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX${app.persistenceKey}",
            Context.MODE_PRIVATE,
        )
        val saved = prefs.edit()
            .putString(DEBUG_SECRET_KEY, clean)
            .commit()
        if (saved) {
            Log.d(TAG, "Custom App Check debug token saved. Restart app to apply.")
        }
        saved
    } catch (e: Exception) {
        Log.e(TAG, "Unable to save App Check debug token", e)
        false
    }
}

fun ensureAppCheckDebugTokenGenerated(context: Context, onResult: (String?) -> Unit) {
    if (!BuildConfig.DEBUG) {
        onResult(null)
        return
    }
    val existing = getStoredAppCheckDebugToken(context)
    if (!existing.isNullOrBlank()) {
        onResult(existing)
        return
    }
    try {
        FirebaseAppCheck.getInstance().getAppCheckToken(false)
            .addOnCompleteListener {
                onResult(getStoredAppCheckDebugToken(context))
            }
    } catch (e: Exception) {
        Log.w(TAG, "Unable to trigger App Check debug token generation: ${e.message}")
        onResult(null)
    }
}

fun getFirebaseAppId(context: Context): String? {
    return try {
        val app = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context) ?: return null
        app.options.applicationId.takeIf { it.isNotBlank() }
    } catch (e: Exception) {
        Log.w(TAG, "Unable to read Firebase App ID: ${e.message}")
        null
    }
}

fun getFirebaseProjectId(context: Context): String? {
    return try {
        val app = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context) ?: return null
        app.options.projectId?.takeIf { it.isNotBlank() }
    } catch (e: Exception) {
        Log.w(TAG, "Unable to read Firebase Project ID: ${e.message}")
        null
    }
}

