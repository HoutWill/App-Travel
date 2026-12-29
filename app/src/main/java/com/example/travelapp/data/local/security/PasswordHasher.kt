package com.example.travelapp.data.local.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PasswordHasher @Inject constructor() {

    companion object {
        private const val PBKDF2_PREFIX = "pbkdf2_sha256"
        private const val DEFAULT_ITERATIONS = 100_000
        private const val KEY_LENGTH_BITS = 256
    }

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hash(password: String, salt: String): String {
        val derived = pbkdf2(password, salt, DEFAULT_ITERATIONS)
        return "$PBKDF2_PREFIX$$DEFAULT_ITERATIONS$$derived"
    }

    fun verify(password: String, salt: String, expectedHash: String): Boolean {
        val candidate = if (expectedHash.startsWith("$PBKDF2_PREFIX$")) {
            val parts = expectedHash.split("$")
            val iterations = parts.getOrNull(1)?.toIntOrNull() ?: return false
            val derived = pbkdf2(password, salt, iterations)
            "$PBKDF2_PREFIX$$iterations$$derived"
        } else {
            // Backwards-compatible verification for legacy SHA-256 local accounts.
            legacySha256(password, salt)
        }
        return MessageDigest.isEqual(
            candidate.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8),
        )
    }

    private fun pbkdf2(password: String, salt: String, iterations: Int): String {
        val spec = PBEKeySpec(
            password.toCharArray(),
            salt.toByteArray(Charsets.UTF_8),
            iterations,
            KEY_LENGTH_BITS,
        )
        return try {
            val skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            skf.generateSecret(spec).encoded.joinToString("") { "%02x".format(it) }
        } finally {
            spec.clearPassword()
        }
    }

    internal fun legacySha256(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$password".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }
}
