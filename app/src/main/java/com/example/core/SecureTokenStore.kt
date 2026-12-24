package com.example.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "SecureTokenStore"
private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val KEY_ALIAS = "studio_mobile_github_pat_key"
private const val PREFS_NAME = "studio_mobile_secure_prefs"
private const val KEY_CIPHERTEXT = "gh_token_ct"
private const val KEY_IV = "gh_token_iv"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_TAG_BITS = 128

/**
 * Encrypts and stores the user's GitHub Personal Access Token locally using
 * a hardware-backed (when available) AES-GCM key in Android Keystore.
 * Tokens are scoped per Firebase user ID so switching Google accounts never leaks tokens.
 */
class SecureTokenStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun saveGitHubToken(userId: String, token: String): Boolean {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val encrypted = cipher.doFinal(token.trim().toByteArray(StandardCharsets.UTF_8))
            val iv = cipher.iv
            prefs.edit()
                .putString("${KEY_CIPHERTEXT}_$userId", Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString("${KEY_IV}_$userId", Base64.encodeToString(iv, Base64.NO_WRAP))
                .apply()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encrypt GitHub token", e)
            false
        }
    }

    fun getGitHubToken(userId: String): String? {
        return try {
            val ctBase64 = prefs.getString("${KEY_CIPHERTEXT}_$userId", null) ?: return null
            val ivBase64 = prefs.getString("${KEY_IV}_$userId", null) ?: return null
            val ciphertext = Base64.decode(ctBase64, Base64.NO_WRAP)
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decrypt GitHub token", e)
            null
        }
    }

    fun clearGitHubToken(userId: String) {
        prefs.edit()
            .remove("${KEY_CIPHERTEXT}_$userId")
            .remove("${KEY_IV}_$userId")
            .apply()
    }
}
