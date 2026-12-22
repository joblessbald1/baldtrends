package com.example.data.local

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

private const val TAG = "SecureKeyStore"
private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val KEY_ALIAS = "baldtrends_gemini_aes_key"
private const val PREFS_NAME = "baldtrends_secure_keys"
private const val KEY_CIPHERTEXT = "enc_gemini_key"
private const val KEY_IV = "enc_gemini_iv"
private const val KEY_MODEL = "selected_gemini_model"
private const val KEY_LAST_STATUS = "last_connection_status"
private const val KEY_LAST_CHECKED = "last_checked_ms"
private const val KEY_AVAILABLE_MODELS = "available_models"
private const val TRANSFORMATION = "AES/GCM/NoPadding"

data class ApiKeyMeta(
    val hasKey: Boolean = false,
    val maskedPreview: String = "",
    val selectedModel: String = "gemini-3.5-flash-lite",
    val availableModels: List<String> = listOf("gemini-3.5-flash-lite", "gemini-4-hydrogen", "gemini-3.8-flash"),
    val lastStatus: String = "Not configured",
    val lastCheckedMs: Long = 0L
)

/**
 * Encrypts the user's personal Gemini API key on-device using Android Keystore AES-256-GCM.
 * Keys are never written in plaintext, never logged, never synced to Firestore, and excluded
 * from Android backup/device transfer via backup_rules.xml and data_extraction_rules.xml.
 */
class SecureKeyStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateSecretKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun saveApiKey(rawKey: String): Boolean {
        val clean = rawKey.trim()
        if (clean.isEmpty()) return false
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val encrypted = cipher.doFinal(clean.toByteArray(StandardCharsets.UTF_8))
            val iv = cipher.iv
            prefs.edit()
                .putString(KEY_CIPHERTEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .apply()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encrypt API key")
            false
        }
    }

    fun getApiKey(): String? {
        val ctB64 = prefs.getString(KEY_CIPHERTEXT, null) ?: return null
        val ivB64 = prefs.getString(KEY_IV, null) ?: return null
        return try {
            val ct = Base64.decode(ctB64, Base64.NO_WRAP)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ct), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decrypt API key")
            null
        }
    }

    fun removeApiKey() {
        prefs.edit()
            .remove(KEY_CIPHERTEXT)
            .remove(KEY_IV)
            .putString(KEY_LAST_STATUS, "Not configured")
            .putLong(KEY_LAST_CHECKED, 0L)
            .apply()
    }

    fun setSelectedModel(modelId: String) {
        val clean = modelId.trim()
        if (clean.isNotEmpty()) {
            prefs.edit().putString(KEY_MODEL, clean).apply()
        }
    }

    fun saveConnectionMeta(status: String, discoveredModels: List<String>? = null) {
        val editor = prefs.edit()
            .putString(KEY_LAST_STATUS, status)
            .putLong(KEY_LAST_CHECKED, System.currentTimeMillis())
        if (!discoveredModels.isNullOrEmpty()) {
            editor.putString(KEY_AVAILABLE_MODELS, discoveredModels.joinToString("\n"))
        }
        editor.apply()
    }

    fun readMeta(): ApiKeyMeta {
        val decrypted = getApiKey()
        val hasKey = !decrypted.isNullOrBlank()
        val masked = if (hasKey && decrypted != null) {
            if (decrypted.length > 8) "${decrypted.take(4)}••••••••${decrypted.takeLast(4)}"
            else "••••••••"
        } else ""
        val models = prefs.getString(KEY_AVAILABLE_MODELS, null)
            ?.split("\n")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.takeIf { it.isNotEmpty() }
            ?: listOf("gemini-3.5-flash-lite", "gemini-4-hydrogen", "gemini-3.8-flash")
        val selected = prefs.getString(KEY_MODEL, null)?.takeIf { it.isNotBlank() }
            ?: models.first()
        return ApiKeyMeta(
            hasKey = hasKey,
            maskedPreview = masked,
            selectedModel = selected,
            availableModels = models,
            lastStatus = prefs.getString(KEY_LAST_STATUS, null) ?: if (hasKey) "Saved (untested)" else "Not configured",
            lastCheckedMs = prefs.getLong(KEY_LAST_CHECKED, 0L)
        )
    }
}
