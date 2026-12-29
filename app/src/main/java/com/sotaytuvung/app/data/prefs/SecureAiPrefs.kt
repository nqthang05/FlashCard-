package com.sotaytuvung.app.data.prefs

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class AiImageConfig(
    val endpoint: String = "",
    val apiKey: String = "",
    val model: String = "",
    val promptTemplate: String = DEFAULT_PROMPT_TEMPLATE
) {
    val isConfigured: Boolean
        get() = endpoint.isNotBlank() && apiKey.isNotBlank()

    fun buildPrompt(word: String, meaning: String, customHint: String?): String {
        val base = promptTemplate
            .replace("{word}", word.trim())
            .replace("{meaning}", meaning.trim())
        return if (!customHint.isNullOrBlank()) "$base Focus on: ${customHint.trim()}." else base
    }

    companion object {
        const val DEFAULT_PROMPT_TEMPLATE =
            "Simple 2D minimalist cartoon line-art illustration for language flashcard representing the word '{word}' ({meaning}). Clean soft dark-gray outlines, muted warm pastel watercolor accents, off-white cream background #FFFEFA, centered single object/scene, strictly no text, no letters, no labels, no watermark."
    }
}

/**
 * Stores optional AI image generation settings.
 * API Key is encrypted with an AES-256-GCM key held inside the hardware-backed Android Keystore
 * (zero hardcoded keys, zero deprecated third-party security-crypto dependency).
 */
class SecureAiPrefs(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AiImageConfig {
        val encryptedKey = prefs.getString(KEY_API_KEY_ENC, null)
        val decryptedKey = if (!encryptedKey.isNullOrBlank()) decrypt(encryptedKey) else ""
        return AiImageConfig(
            endpoint = prefs.getString(KEY_ENDPOINT, "").orEmpty(),
            apiKey = decryptedKey,
            model = prefs.getString(KEY_MODEL, "").orEmpty(),
            promptTemplate = prefs.getString(KEY_PROMPT, AiImageConfig.DEFAULT_PROMPT_TEMPLATE)
                ?.takeIf { it.isNotBlank() } ?: AiImageConfig.DEFAULT_PROMPT_TEMPLATE
        )
    }

    fun save(config: AiImageConfig) {
        val encryptedKey = if (config.apiKey.isNotBlank()) encrypt(config.apiKey.trim()) else ""
        prefs.edit()
            .putString(KEY_ENDPOINT, config.endpoint.trim())
            .putString(KEY_API_KEY_ENC, encryptedKey)
            .putString(KEY_MODEL, config.model.trim())
            .putString(KEY_PROMPT, config.promptTemplate.trim().ifBlank { AiImageConfig.DEFAULT_PROMPT_TEMPLATE })
            .apply()
    }

    fun clearApiKey() {
        prefs.edit().remove(KEY_API_KEY_ENC).apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrDefault("")
    }

    private fun decrypt(encoded: String): String {
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_LENGTH) return@runCatching ""
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
            val cipherBytes = combined.copyOfRange(GCM_IV_LENGTH, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        }.getOrDefault("")
    }

    companion object {
        private const val PREFS_NAME = "sotay_secure_ai_prefs"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "sotay_ai_api_key_alias"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12

        private const val KEY_ENDPOINT = "endpoint"
        private const val KEY_API_KEY_ENC = "api_key_enc"
        private const val KEY_MODEL = "model"
        private const val KEY_PROMPT = "prompt_template"
    }
}
