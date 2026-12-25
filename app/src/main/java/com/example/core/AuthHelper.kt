package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.lifecycleScope
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

private const val AUTH_TAG = "Auth"
private var autoSignInJob: Job? = null

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Suppress("DEPRECATION")
private fun getAppSigningBytes(context: Context): ByteArray? {
    val pm = context.packageManager
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val signingInfo = info.signingInfo ?: return null
        val signers = if (signingInfo.hasMultipleSigners()) {
            signingInfo.apkContentsSigners
        } else {
            signingInfo.signingCertificateHistory
        }
        signers.firstOrNull()?.toByteArray()
    } else {
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
        info.signatures?.firstOrNull()?.toByteArray()
    }
}

fun getAppSigningSha1(context: Context): String? {
    return try {
        val sigBytes = getAppSigningBytes(context) ?: return null
        val digest = MessageDigest.getInstance("SHA-1").digest(sigBytes)
        digest.joinToString(":") { "%02X".format(it) }
    } catch (e: Exception) {
        Log.w(AUTH_TAG, "Unable to read app signing SHA-1: ${e.message}")
        null
    }
}

fun getAppSigningSha256(context: Context): String? {
    return try {
        val sigBytes = getAppSigningBytes(context) ?: return null
        val digest = MessageDigest.getInstance("SHA-256").digest(sigBytes)
        digest.joinToString(":") { "%02X".format(it) }
    } catch (e: Exception) {
        Log.w(AUTH_TAG, "Unable to read app signing SHA-256: ${e.message}")
        null
    }
}

private fun isConfigOrAuthRejection(message: String?): Boolean {
    if (message.isNullOrBlank()) return false
    val lower = message.lowercase()
    return lower.contains("28444") ||
        lower.contains("developer console") ||
        lower.contains("developer_error") ||
        lower.contains("not authorized") ||
        lower.contains("not set up correctly") ||
        lower.contains("12500") ||
        lower.contains("10:") ||
        lower.contains("sha") ||
        lower.contains("reauth") ||
        lower.contains("configuration")
}

private fun buildFriendlyAuthError(context: Context, step: String, error: Throwable): String {
    val raw = error.localizedMessage ?: error.message.orEmpty()
    val sha1 = getAppSigningSha1(context)
    val shaLine = if (!sha1.isNullOrBlank()) "\n\nApp SHA-1: $sha1" else ""
    val pkgLine = "\nPackage: ${context.packageName}"
    return if (isConfigOrAuthRejection(raw)) {
        "Google Sign-In rejected this build's signing key (SHA-1 mismatch).\n" +
            "Reason ($step): $raw" +
            shaLine + pkgLine
    } else if (raw.isNotBlank()) {
        "Sign-in failed at $step: $raw (${error.javaClass.simpleName})$shaLine"
    } else {
        "Sign-in failed at $step (${error.javaClass.simpleName}).$shaLine"
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    autoSignInJob?.cancel()
    val runnerScope = (activity as? ComponentActivity)?.lifecycleScope ?: scope
    autoSignInJob = runnerScope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                withContext(NonCancellable) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                }
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(AUTH_TAG, "Silent auto sign-in skipped: ${e.message}")
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit = {},
) {
    // Cancel any overlapping startup auto-sign-in attempt so Credential Manager handles only this request.
    autoSignInJob?.cancel()
    autoSignInJob = null

    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: google-services.json was not included when building this APK.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    // Use Activity lifecycleScope instead of Compose rememberCoroutineScope so recomposition never cancels sign-in.
    val runnerScope = (activity as? ComponentActivity)?.lifecycleScope ?: scope
    runnerScope.launch {
        var step = "account_picker"
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            step = "token_parse"
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                step = "firebase_auth"
                val result = withContext(NonCancellable) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                }
                if (result.user != null) {
                    onAuthSuccess()
                } else {
                    onAuthError("Google Sign-In returned an empty user session at firebase_auth.")
                }
            } else {
                onAuthError("Unexpected credential type received: ${credential.type}")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            val msg = e.message.orEmpty()
            val sha1 = getAppSigningSha1(context)
            val shaLine = if (!sha1.isNullOrBlank()) "\nApp SHA-1: $sha1" else ""
            if (isConfigOrAuthRejection(msg)) {
                onAuthError(buildFriendlyAuthError(context, step, e))
            } else {
                onAuthCancelled()
                onAuthError(
                    "Sign-in was dismissed at $step" +
                        (if (msg.isNotBlank()) ": $msg" else " without a reason.") +
                        "$shaLine\nPackage: ${context.packageName}"
                )
            }
        } catch (e: NoCredentialException) {
            Log.w(AUTH_TAG, "No Google credentials found: ${e.message}", e)
            onAuthError("No Google account found on this device. Add a Gmail account in Android Settings and try again.")
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.e(AUTH_TAG, "Credential provider unavailable: ${e.message}", e)
            onAuthError("Google Sign-In is unavailable on this device. Update Google Play Services and try again.")
        } catch (e: GetCredentialException) {
            Log.e(AUTH_TAG, "Credential Manager error: ${e.type} - ${e.message}", e)
            onAuthError(buildFriendlyAuthError(context, "$step/${e.type}", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed at $step", e)
            onAuthError(buildFriendlyAuthError(context, step, e))
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
