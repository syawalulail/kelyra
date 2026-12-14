package com.example.kelyra.data.security

import android.util.Base64
import java.security.SecureRandom
import java.security.spec.KeySpec
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Password hashing utility using PBKDF2WithHmacSHA256.
 *
 * This is built into the JVM/Android crypto providers (javax.crypto / java.security),
 * so it needs no extra Gradle dependency.
 *
 * Stored format (kept in the existing UserEntity.passwordHash column, no DB migration
 * needed): "pbkdf2_sha256$<iterations>$<saltBase64>$<hashBase64>"
 *
 * Backward compatibility: values that do NOT start with "pbkdf2_sha256$" are treated as
 * legacy plaintext passwords (how this app stored passwords before this fix, including
 * the bundled demo/seed accounts). [verify] still accepts those so nobody gets locked
 * out; callers should re-hash and persist the upgraded value after a successful legacy
 * verification (see [isLegacyPlaintext]).
 */
object PasswordHasher {
    private const val PREFIX = "pbkdf2_sha256"
    private const val SEP = "$"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val SALT_BYTES = 16

    fun hash(plainPassword: String): String {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val hashBytes = pbkdf2(plainPassword, salt, ITERATIONS)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(hashBytes, Base64.NO_WRAP)
        return PREFIX + SEP + ITERATIONS + SEP + saltB64 + SEP + hashB64
    }

    /**
     * Returns true if [plainPassword] matches [stored]. Supports both the PBKDF2 format
     * produced by [hash] and legacy plaintext values.
     */
    fun verify(plainPassword: String, stored: String): Boolean {
        if (stored.isBlank()) return false
        if (!stored.startsWith(PREFIX + SEP)) {
            // Legacy plaintext account.
            return plainPassword == stored
        }
        return try {
            val parts = stored.split(SEP)
            if (parts.size < 4) return false
            val iterations = parts[1].toIntOrNull() ?: ITERATIONS
            val salt = Base64.decode(parts[2], Base64.NO_WRAP)
            val expectedHash = Base64.decode(parts[3], Base64.NO_WRAP)
            val actualHash = pbkdf2(plainPassword, salt, iterations)
            constantTimeEquals(expectedHash, actualHash)
        } catch (e: Exception) {
            false
        }
    }

    fun isLegacyPlaintext(stored: String): Boolean =
        stored.isNotBlank() && !stored.startsWith(PREFIX + SEP)

    private fun pbkdf2(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec: KeySpec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        return factory.generateSecret(spec).encoded
    }

    private fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        if (a.size != b.size) return false
        var result = 0
        for (i in a.indices) {
            result = result or (a[i].toInt() xor b[i].toInt())
        }
        return result == 0
    }
}
