package com.example.core.payments.autopay

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores the Admin-device SMS ingestion secret key encrypted at rest
 * using Android Keystore AES-256-GCM. No hardcoded secret ever ships in the APK.
 */
object AutoPaySecretStore {
    private const val PREFS_NAME = "fleearn_autopay_secret_prefs"
    private const val KEY_ENC_SECRET = "enc_sms_secret"
    private const val KEY_ENC_IV = "enc_sms_secret_iv"
    private const val KEYSTORE_ALIAS = "fleearn_autopay_sms_key_v1"

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSecret(context: Context, secret: String): Boolean {
        val clean = secret.trim()
        if (clean.isBlank()) {
            clearSecret(context)
            return false
        }
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val encrypted = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
            val iv = cipher.iv
            prefs(context).edit()
                .putString(KEY_ENC_SECRET, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(KEY_ENC_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .apply()
            true
        }.getOrDefault(false)
    }

    fun getSecret(context: Context): String? {
        val sp = prefs(context)
        val encB64 = sp.getString(KEY_ENC_SECRET, null) ?: return null
        val ivB64 = sp.getString(KEY_ENC_IV, null) ?: return null
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            val plain = cipher.doFinal(Base64.decode(encB64, Base64.NO_WRAP))
            String(plain, Charsets.UTF_8).takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun hasSecret(context: Context): Boolean = !getSecret(context).isNullOrBlank()

    fun clearSecret(context: Context) {
        prefs(context).edit().remove(KEY_ENC_SECRET).remove(KEY_ENC_IV).apply()
    }
}
