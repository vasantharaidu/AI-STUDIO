package com.example.core

import android.util.Base64
import io.xconn.cryptology.SealedBox
import java.nio.charset.StandardCharsets

/**
 * Encrypts plaintext secrets for the GitHub Actions Secrets REST API using
 * libsodium-compatible X25519 sealed boxes (pure Java, no native binaries).
 */
object GitHubSealedBox {
    private const val EXPECTED_PUBLIC_KEY_BYTES = 32

    fun encryptForGitHub(plaintext: String, base64PublicKey: String): String {
        val cleanKey = base64PublicKey.trim().replace("\n", "").replace("\r", "")
        val recipientPublicKey = Base64.decode(cleanKey, Base64.DEFAULT)
        require(recipientPublicKey.size == EXPECTED_PUBLIC_KEY_BYTES) {
            "Unexpected GitHub Actions public key length (${recipientPublicKey.size} bytes)."
        }
        val secretBytes = plaintext.toByteArray(StandardCharsets.UTF_8)
        val sealedBytes = SealedBox.seal(secretBytes, recipientPublicKey)
        return Base64.encodeToString(sealedBytes, Base64.NO_WRAP)
    }
}
