package com.rtc.companion.domain.usecase

import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Salted-hash helper for the caregiver PIN. The PIN is never stored in plaintext.
 *
 * Uses PBKDF2 with HMAC-SHA256 — a standard, deliberately slow key-derivation function, so
 * that a short numeric PIN is not cheap to brute-force from the stored hash. The random
 * per-PIN salt means identical PINs never produce identical hashes.
 *
 * Stored format: "saltHex:hashHex".
 */
object PinHash {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_LENGTH_BYTES = 16

    fun hash(pin: String): String {
        require(pin.isNotEmpty()) { "PIN must not be empty" }
        val salt = ByteArray(SALT_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
        val derived = deriveKey(pin, salt)
        return "${salt.toHex()}:${derived.toHex()}"
    }

    fun matches(pin: String, stored: String): Boolean {
        // The JDK's PBKDF2 rejects empty passwords, and an empty PIN can never be a valid
        // match anyway, so reject it before attempting derivation.
        if (pin.isEmpty()) return false
        val parts = stored.split(":")
        if (parts.size != 2) return false
        val salt = parts[0].fromHex() ?: return false
        val expected = parts[1].fromHex() ?: return false
        val actual = deriveKey(pin, salt)
        return constantTimeEquals(expected, actual)
    }

    private fun deriveKey(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            // Clear the PIN copy held by the spec as soon as derivation completes.
            spec.clearPassword()
        }
    }

    private fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        if (a.size != b.size) return false
        var result = 0
        for (i in a.indices) result = result or (a[i].toInt() xor b[i].toInt())
        return result == 0
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.fromHex(): ByteArray? =
        if (length % 2 != 0) null
        else runCatching {
            chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        }.getOrNull()
}

/**
 * Verifies an entered PIN against the stored hash.
 *
 * Property 1 (PIN verification governs caregiver access): access is granted iff the
 * entered PIN matches the stored PIN.
 */
class PinVerifier {
    fun verify(entered: String, storedHash: String?): Boolean =
        storedHash != null && PinHash.matches(entered, storedHash)
}

enum class Role { USER, CAREGIVER }

/**
 * Enforces separation between User_Mode and Caregiver_Mode.
 *
 * Property 2 (User_Mode blocks editing): editing of schedules/rules/scripts is permitted
 * iff the current role is CAREGIVER.
 */
class RoleGuard(initial: Role = Role.USER) {
    var role: Role = initial
        private set

    /** Enters caregiver only if the PIN check passed; otherwise stays USER. */
    fun enterCaregiver(pinOk: Boolean): Role {
        if (pinOk) role = Role.CAREGIVER
        return role
    }

    fun exitCaregiver(): Role {
        role = Role.USER
        return role
    }

    fun canEditSchedulesAndRules(): Boolean = role == Role.CAREGIVER
}
