package com.example.kelyra.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Encrypted-at-rest storage for the app's most sensitive admin settings — Midtrans
 * server/client key, FCM server key, SMTP/CDN API keys, Google client secret, etc (see
 * [com.example.kelyra.data.model.PaymentGatewaySettings]).
 *
 * Previously this whole settings blob was written as plain JSON into a regular,
 * unencrypted SharedPreferences file ("kelyra_admin_prefs"), fully readable by anyone
 * with root or `adb backup` access to the device. This wraps it in AndroidX Security
 * Crypto's EncryptedSharedPreferences instead, which:
 *  - encrypts both keys and values with AES256-GCM / AES256-SIV,
 *  - protects the encryption key itself inside the Android Keystore (hardware-backed on
 *    most devices), so the key material never sits in the APK or in a plain backup.
 *
 * IMPORTANT (read this before assuming "the key is now safe"): this hardens *local
 * storage on disk*, it does not turn the client into a safe place to hold a *production*
 * payment provider's server-side secret. A Midtrans Server Key is a merchant credential
 * meant to live on a trusted backend — a sufficiently determined attacker with a rooted,
 * unlocked device can still pull it out of a running app process, because the OS must
 * decrypt it back to plaintext for the app to use it in a network call. The durable fix
 * is a backend proxy that holds the real server key so it never ships inside the APK at
 * all; see the notes in MidtransApiClient.kt and the Midtrans section of AdminScreen.
 */
object SecureSettingsStore {
    private const val FILE_NAME = "kelyra_secure_prefs"

    @Volatile
    private var cached: SharedPreferences? = null

    fun get(context: Context): SharedPreferences {
        return cached ?: synchronized(this) {
            cached ?: build(context.applicationContext).also { cached = it }
        }
    }

    private fun build(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            // Extremely rare (e.g. Keystore corruption on a broken device). Fall back to
            // a plain, clearly-separate file rather than crashing app startup — this only
            // ever affects the admin API-key settings, never login/passwords.
            context.applicationContext.getSharedPreferences(FILE_NAME + "_fallback", Context.MODE_PRIVATE)
        }
    }
}
