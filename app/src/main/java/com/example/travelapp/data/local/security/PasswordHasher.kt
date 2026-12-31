package com.example.travelapp.data.local.security

import android.os.Build
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PasswordHasher @Inject constructor() {

    companion object {
        private const val PBKDF2_SHA256_PREFIX = "pbkdf2_sha256"
        private const val PBKDF2_SHA1_PREFIX = "pbkdf2_sha1"
        private const val ALGO_SHA256 = "PBKDF2WithHmacSHA256"
        private const val ALGO_SHA1 = "PBKDF2WithHmacSHA1"
        private const val DEFAULT_ITERATIONS = 100_000
        private const val KEY_LENGTH_BITS = 256
    }

    private val preferredAlgorithm: String by lazy {
        val sdkInt = runCatching { Build.VERSION.SDK_INT }.getOrDefault(0)
        // SDK_INT == 0 under local JVM unit tests; probe JCA so JVM and API 26+ use SHA-256
        // while API 24-25 fall back cleanly to PBKDF2WithHmacSHA1.
        val canUseSha256 = sdkInt == 0 || sdkInt >= Build.VERSION_CODES.O
        if (canUseSha256 && runCatching { SecretKeyFactory.getInstance(ALGO_SHA256) }.isSuccess) {
            ALGO_SHA256
        } else {
            ALGO_SHA1
        }
    }

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hash(password: String, salt: String): String {
        val algorithm = preferredAlgorithm
        val prefix = if (algorithm == ALGO_SHA256) PBKDF2_SHA256_PREFIX else PBKDF2_SHA1_PREFIX
        val derived = pbkdf2(password, salt, DEFAULT_ITERATIONS, algorithm)
        return "$prefix$$DEFAULT_ITERATIONS$$derived"
    }

    fun verify(password: String, salt: String, expectedHash: String): Boolean {
        val candidate = when {
            expectedHash.startsWith("$PBKDF2_SHA256_PREFIX$") -> {
                val parts = expectedHash.split("$")
                if (parts.size != 3) return false
                val iterations = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return false
                val derived = runCatching {
                    pbkdf2(password, salt, iterations, ALGO_SHA256)
                }.getOrNull() ?: return false
                "$PBKDF2_SHA256_PREFIX$$iterations$$derived"
            }

            expectedHash.startsWith("$PBKDF2_SHA1_PREFIX$") -> {
                val parts = expectedHash.split("$")
                if (parts.size != 3) return false
                val iterations = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return false
                val derived = runCatching {
                    pbkdf2(password, salt, iterations, ALGO_SHA1)
                }.getOrNull() ?: return false
                "$PBKDF2_SHA1_PREFIX$$iterations$$derived"
            }

            else -> {
                // Backwards-compatible verification for legacy SHA-256 local accounts.
                legacySha256(password, salt)
            }
        }
        return MessageDigest.isEqual(
            candidate.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8),
        )
    }

    internal fun hashWithSha1(password: String, salt: String): String {
        val derived = pbkdf2(password, salt, DEFAULT_ITERATIONS, ALGO_SHA1)
        return "$PBKDF2_SHA1_PREFIX$$DEFAULT_ITERATIONS$$derived"
    }

    private fun pbkdf2(password: String, salt: String, iterations: Int, algorithm: String): String {
        val spec = PBEKeySpec(
            password.toCharArray(),
            salt.toByteArray(Charsets.UTF_8),
            iterations,
            KEY_LENGTH_BITS,
        )
        return try {
            val skf = SecretKeyFactory.getInstance(algorithm)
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
