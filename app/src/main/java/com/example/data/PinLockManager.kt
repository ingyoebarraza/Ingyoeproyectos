package com.example.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Local-only privacy lock manager supporting fingerprint biometrics and an optional
 * salted SHA-256 4-digit PIN backup.
 */
class PinLockManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isPinEnabled(): Boolean = prefs.getString(KEY_PIN_HASH, null) != null

    fun setPin(pin: String): Boolean {
        if (!pin.matches(Regex("^\\d{4}$"))) return false
        val salt = java.util.UUID.randomUUID().toString()
        val hash = sha256("$salt:$pin")
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .apply()
        return true
    }

    fun verifyPin(pin: String): Boolean {
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val stored = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return sha256("$salt:$pin") == stored
    }

    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .apply()
    }

    fun isBiometricEnabled(): Boolean = prefs.getBoolean(KEY_BIO_ENABLED, false)

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIO_ENABLED, enabled).apply()
    }

    fun hasAskedBiometricPermission(): Boolean = prefs.getBoolean(KEY_BIO_ASKED, false)

    fun markBiometricPermissionAsked() {
        prefs.edit().putBoolean(KEY_BIO_ASKED, true).apply()
    }

    fun isAnyLockEnabled(): Boolean = isBiometricEnabled() || isPinEnabled()

    private fun sha256(input: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val PREFS_NAME = "lovex2_privacy_prefs"
        const val KEY_PIN_SALT = "pin_salt"
        const val KEY_PIN_HASH = "pin_hash"
        const val KEY_BIO_ENABLED = "bio_enabled"
        const val KEY_BIO_ASKED = "bio_asked"
    }
}
