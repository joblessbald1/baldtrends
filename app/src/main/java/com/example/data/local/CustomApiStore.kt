package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "CustomApiStore"
private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val KEY_ALIAS = "baldtrends_custom_api_aes_key"
private const val PREFS_NAME = "baldtrends_secure_keys" // Excluded from cloud backup & device transfer
private const val KEY_SOURCES_JSON = "custom_api_sources_json"
private const val KEY_SECRET_PREFIX = "enc_custom_api_"
private const val KEY_IV_PREFIX = "iv_custom_api_"
private const val TRANSFORMATION = "AES/GCM/NoPadding"

enum class CustomApiFormat(val label: String) {
    AUTO("Auto detect"),
    JSON("App data (JSON)"),
    RSS("News feed (RSS)")
}

data class CustomApiSource(
    val id: String,
    val name: String,
    val url: String,
    val format: CustomApiFormat = CustomApiFormat.AUTO,
    val authHeaderName: String = "",
    val authHeaderPrefix: String = "",
    val requiresKey: Boolean = false,
    val hasApiKey: Boolean = false,
    val maskedKeyPreview: String = "",
    val enabled: Boolean = true,
    val lastStatus: String = "Ready",
    val lastItemCount: Int = 0,
    val lastCheckedMs: Long = 0L
)

data class CustomApiPreset(
    val name: String,
    val subtitle: String,
    val url: String,
    val format: CustomApiFormat,
    val authHeaderName: String = "",
    val authHeaderPrefix: String = "",
    val needsKey: Boolean = false
)

val BUILT_IN_API_PRESETS = listOf(
    CustomApiPreset(
        name = "TechCrunch RSS",
        subtitle = "Startup & tech news · Free, no key",
        url = "https://techcrunch.com/feed/",
        format = CustomApiFormat.RSS
    ),
    CustomApiPreset(
        name = "The Verge RSS",
        subtitle = "Consumer tech & culture · Free, no key",
        url = "https://www.theverge.com/rss/index.xml",
        format = CustomApiFormat.RSS
    ),
    CustomApiPreset(
        name = "BBC World RSS",
        subtitle = "Global breaking stories · Free, no key",
        url = "https://feeds.bbci.co.uk/news/world/rss.xml",
        format = CustomApiFormat.RSS
    ),
    CustomApiPreset(
        name = "Ars Technica RSS",
        subtitle = "Deep tech & science · Free, no key",
        url = "https://feeds.arstechnica.com/arstechnica/index",
        format = CustomApiFormat.RSS
    ),
    CustomApiPreset(
        name = "GitHub Rising Repos",
        subtitle = "Public JSON search · No key needed",
        url = "https://api.github.com/search/repositories?q=stars:>500&sort=updated&per_page=10",
        format = CustomApiFormat.JSON
    ),
    CustomApiPreset(
        name = "DEV.to Top Articles",
        subtitle = "Developer community JSON · No key",
        url = "https://dev.to/api/articles?top=1&per_page=10",
        format = CustomApiFormat.JSON
    )
)

/**
 * Stores user-added custom RSS/JSON API sources locally inside the backup-excluded
 * `baldtrends_secure_keys` SharedPreferences file, encrypting optional API keys with
 * Android Keystore AES-256-GCM. Keys are never logged or uploaded to Firestore.
 */
class CustomApiStore(context: Context) {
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

    private fun encryptKey(sourceId: String, rawKey: String): Boolean {
        val clean = rawKey.trim()
        if (clean.isEmpty()) return false
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val encrypted = cipher.doFinal(clean.toByteArray(StandardCharsets.UTF_8))
            prefs.edit()
                .putString(KEY_SECRET_PREFIX + sourceId, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(KEY_IV_PREFIX + sourceId, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .apply()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encrypt custom API key")
            false
        }
    }

    fun getDecryptedKey(sourceId: String): String? {
        val ctB64 = prefs.getString(KEY_SECRET_PREFIX + sourceId, null) ?: return null
        val ivB64 = prefs.getString(KEY_IV_PREFIX + sourceId, null) ?: return null
        return try {
            val ct = Base64.decode(ctB64, Base64.NO_WRAP)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ct), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decrypt custom API key")
            null
        }
    }

    private fun maskKey(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return if (raw.length > 8) "${raw.take(4)}••••${raw.takeLast(4)}" else "••••"
    }

    fun listSources(): List<CustomApiSource> {
        val raw = prefs.getString(KEY_SOURCES_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val key = getDecryptedKey(id)
                    val format = enumValues<CustomApiFormat>().firstOrNull {
                        it.name == obj.optString("format")
                    } ?: CustomApiFormat.AUTO
                    add(
                        CustomApiSource(
                            id = id,
                            name = obj.optString("name"),
                            url = obj.optString("url"),
                            format = format,
                            authHeaderName = obj.optString("authHeaderName"),
                            authHeaderPrefix = obj.optString("authHeaderPrefix"),
                            requiresKey = obj.optBoolean("requiresKey", !key.isNullOrBlank()),
                            hasApiKey = !key.isNullOrBlank(),
                            maskedKeyPreview = maskKey(key),
                            enabled = obj.optBoolean("enabled", true),
                            lastStatus = obj.optString("lastStatus", "Ready"),
                            lastItemCount = obj.optInt("lastItemCount", 0),
                            lastCheckedMs = obj.optLong("lastCheckedMs", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeSources(sources: List<CustomApiSource>) {
        val arr = JSONArray()
        sources.forEach { src ->
            val obj = JSONObject().apply {
                put("id", src.id)
                put("name", src.name)
                put("url", src.url)
                put("format", src.format.name)
                put("authHeaderName", src.authHeaderName)
                put("authHeaderPrefix", src.authHeaderPrefix)
                put("requiresKey", src.requiresKey)
                put("enabled", src.enabled)
                put("lastStatus", src.lastStatus)
                put("lastItemCount", src.lastItemCount)
                put("lastCheckedMs", src.lastCheckedMs)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_SOURCES_JSON, arr.toString()).apply()
    }

    fun addSource(
        name: String,
        url: String,
        format: CustomApiFormat,
        authHeaderName: String,
        authHeaderPrefix: String,
        rawApiKey: String
    ): CustomApiSource {
        val id = "api_" + UUID.randomUUID().toString().replace("-", "").take(12)
        val cleanKey = rawApiKey.trim()
        val hasKey = if (cleanKey.isNotEmpty()) encryptKey(id, cleanKey) else false
        val newSource = CustomApiSource(
            id = id,
            name = name.trim(),
            url = url.trim(),
            format = format,
            authHeaderName = authHeaderName.trim(),
            authHeaderPrefix = authHeaderPrefix,
            requiresKey = hasKey,
            hasApiKey = hasKey,
            maskedKeyPreview = if (hasKey) maskKey(cleanKey) else "",
            enabled = true,
            lastStatus = "Ready"
        )
        val updated = listSources() + newSource
        writeSources(updated)
        return newSource
    }

    fun updateSource(
        id: String,
        name: String,
        url: String,
        format: CustomApiFormat,
        authHeaderName: String,
        authHeaderPrefix: String,
        newRawApiKey: String,
        clearExistingKey: Boolean
    ): CustomApiSource? {
        val current = listSources()
        val target = current.firstOrNull { it.id == id } ?: return null
        val cleanKey = newRawApiKey.trim()
        val finalHasKey = when {
            cleanKey.isNotEmpty() -> encryptKey(id, cleanKey)
            clearExistingKey -> {
                prefs.edit()
                    .remove(KEY_SECRET_PREFIX + id)
                    .remove(KEY_IV_PREFIX + id)
                    .apply()
                false
            }
            else -> target.hasApiKey
        }
        val finalPreview = when {
            cleanKey.isNotEmpty() && finalHasKey -> maskKey(cleanKey)
            clearExistingKey -> ""
            else -> target.maskedKeyPreview
        }
        val finalRequiresKey = if (clearExistingKey && cleanKey.isEmpty()) false else (finalHasKey || target.requiresKey)
        val updatedTarget = target.copy(
            name = name.trim(),
            url = url.trim(),
            format = format,
            authHeaderName = if (finalRequiresKey) authHeaderName.trim() else "",
            authHeaderPrefix = if (finalRequiresKey) authHeaderPrefix else "",
            requiresKey = finalRequiresKey,
            hasApiKey = finalHasKey,
            maskedKeyPreview = finalPreview
        )
        writeSources(current.map { if (it.id == id) updatedTarget else it })
        return updatedTarget
    }

    fun mergeFromCloud(
        cloudSources: List<com.example.data.model.CustomApiRecord>,
        keepLocalOnly: Boolean = true
    ): List<CustomApiSource> {
        val localById = listSources().associateBy { it.id }.toMutableMap()
        val merged = mutableListOf<CustomApiSource>()
        val cloudIds = mutableSetOf<String>()

        cloudSources.forEach { rec ->
            if (rec.id.isBlank()) return@forEach
            cloudIds.add(rec.id)
            val existing = localById[rec.id]
            val format = enumValues<CustomApiFormat>().firstOrNull { it.name == rec.format } ?: CustomApiFormat.AUTO
            val localKey = getDecryptedKey(rec.id)
            val hasLocalKey = !localKey.isNullOrBlank()
            merged.add(
                CustomApiSource(
                    id = rec.id,
                    name = rec.name,
                    url = rec.url,
                    format = format,
                    authHeaderName = rec.authHeaderName,
                    authHeaderPrefix = rec.authHeaderPrefix,
                    requiresKey = rec.requiresKey || hasLocalKey,
                    hasApiKey = hasLocalKey,
                    maskedKeyPreview = maskKey(localKey),
                    enabled = rec.enabled,
                    lastStatus = existing?.lastStatus ?: if (rec.requiresKey && !hasLocalKey) "Needs key on this phone" else "Synced",
                    lastItemCount = existing?.lastItemCount ?: 0,
                    lastCheckedMs = existing?.lastCheckedMs ?: 0L
                )
            )
        }
        if (keepLocalOnly) {
            localById.values.filterNot { it.id in cloudIds }.forEach { merged.add(it) }
        } else {
            // Remove encrypted key entries for feeds deleted from another device
            val editor = prefs.edit()
            localById.keys.filterNot { it in cloudIds }.forEach { removedId ->
                editor.remove(KEY_SECRET_PREFIX + removedId).remove(KEY_IV_PREFIX + removedId)
            }
            editor.apply()
        }
        writeSources(merged)
        return merged
    }

    fun updateStatus(id: String, status: String, itemCount: Int) {
        val updated = listSources().map { src ->
            if (src.id == id) {
                src.copy(
                    lastStatus = status,
                    lastItemCount = itemCount,
                    lastCheckedMs = System.currentTimeMillis()
                )
            } else src
        }
        writeSources(updated)
    }

    fun setEnabled(id: String, enabled: Boolean) {
        val updated = listSources().map { src ->
            if (src.id == id) src.copy(enabled = enabled) else src
        }
        writeSources(updated)
    }

    fun removeSource(id: String) {
        val updated = listSources().filterNot { it.id == id }
        prefs.edit()
            .remove(KEY_SECRET_PREFIX + id)
            .remove(KEY_IV_PREFIX + id)
            .apply()
        writeSources(updated)
    }
}
