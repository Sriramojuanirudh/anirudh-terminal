package com.anirudh.terminal

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal data class LocalUserProfile(
    val id: String,
    val username: String,
    val createdAt: Long
)

internal sealed class ProfileCreationResult {
    data class Created(val profile: LocalUserProfile) : ProfileCreationResult()
    data class NameTaken(val suggestedUsername: String) : ProfileCreationResult()
    data class Invalid(val reason: String) : ProfileCreationResult()
}

/**
 * Stores the profile registry as authenticated ciphertext in app-private SharedPreferences.
 * The AES key is non-exportable and held by Android Keystore. This protects local profile
 * metadata at rest; it is deliberately separate from the future portable cloud-backup key.
 */
internal class LocalProfileStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "anirudh_local_profiles", Context.MODE_PRIVATE
    )

    fun activeProfile(): LocalUserProfile? {
        val activeId = preferences.getString(KEY_ACTIVE_PROFILE, null) ?: return null
        return readProfiles().firstOrNull { it.id == activeId }
    }

    fun profiles(): List<LocalUserProfile> = readProfiles()

    fun suggestedUsername(raw: String): String {
        val base = normalize(raw).ifBlank { "developer" }.take(16)
        val used = readProfiles().map { it.username.lowercase() }.toSet()
        if (base.lowercase() !in used) return base
        var suffix = 2
        while ("${base}_$suffix".lowercase() in used) suffix++
        return "${base}_$suffix"
    }

    fun createProfile(raw: String): ProfileCreationResult {
        val username = normalize(raw)
        if (!USERNAME.matches(username)) {
            return ProfileCreationResult.Invalid(
                "Use 3–20 characters: letters, numbers or underscores. Start with a letter."
            )
        }

        val existing = readProfiles()
        if (existing.any { it.username.equals(username, ignoreCase = true) }) {
            return ProfileCreationResult.NameTaken(suggestedUsername(username))
        }

        val profile = LocalUserProfile(
            id = UUID.randomUUID().toString(),
            username = username,
            createdAt = System.currentTimeMillis()
        )
        val updated = existing + profile
        preferences.edit()
            .putString(KEY_PROFILES, encrypt(encode(updated)))
            .putString(KEY_ACTIVE_PROFILE, profile.id)
            .commit()
        return ProfileCreationResult.Created(profile)
    }

    private fun readProfiles(): List<LocalUserProfile> {
        val encrypted = preferences.getString(KEY_PROFILES, null) ?: return emptyList()
        return try {
            val json = JSONArray(decrypt(encrypted))
            buildList {
                for (index in 0 until json.length()) {
                    val item = json.getJSONObject(index)
                    add(
                        LocalUserProfile(
                            id = item.getString("id"),
                            username = item.getString("username"),
                            createdAt = item.getLong("createdAt")
                        )
                    )
                }
            }
        } catch (error: Exception) {
            throw IllegalStateException(
                "The local profile vault could not be opened. Existing data was left untouched.",
                error
            )
        }
    }

    private fun encode(profiles: List<LocalUserProfile>): String {
        val json = JSONArray()
        profiles.forEach { profile ->
            json.put(
                JSONObject()
                    .put("id", profile.id)
                    .put("username", profile.username)
                    .put("createdAt", profile.createdAt)
            )
        }
        return json.toString()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val combined = cipher.iv + encrypted
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.size > GCM_IV_BYTES) { "Invalid encrypted profile payload." }
        val iv = combined.copyOfRange(0, GCM_IV_BYTES)
        val ciphertext = combined.copyOfRange(GCM_IV_BYTES, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun normalize(value: String): String =
        value.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")

    private companion object {
        const val KEY_PROFILES = "encrypted_profiles"
        const val KEY_ACTIVE_PROFILE = "active_profile_id"
        const val KEY_ALIAS = "anirudh_terminal_profile_v1"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
        val USERNAME = Regex("^[a-z][a-z0-9_]{2,19}$")
    }
}
