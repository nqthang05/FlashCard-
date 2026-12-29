package com.sotaytuvung.app.data.media

import android.util.Base64
import com.sotaytuvung.app.data.local.VocabCardEntity
import com.sotaytuvung.app.data.prefs.SecureAiPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * Optional on-demand / background AI illustration generator.
 * Supports OpenAI Images compatible endpoints (`/images/generations`) and
 * Gemini Imagen REST endpoints (`:predict` / `:generateContent`).
 * Never invoked automatically during card flip.
 */
class AiImageGenerator(
    private val secureAiPrefs: SecureAiPrefs,
    private val imageStorage: ImageStorageManager
) {

    fun isConfigured(): Boolean = secureAiPrefs.load().isConfigured

    suspend fun generateForCard(card: VocabCardEntity): Result<String> = withContext(Dispatchers.IO) {
        val config = secureAiPrefs.load()
        if (!config.isConfigured) {
            return@withContext Result.failure(
                IllegalStateException("Chưa cấu hình API Endpoint hoặc API Key AI trong Cài đặt.")
            )
        }

        runCatching {
            val prompt = config.buildPrompt(card.word, card.meaning, card.imagePrompt)
            val isGemini = config.endpoint.contains("generativelanguage.googleapis.com", ignoreCase = true) ||
                config.endpoint.contains(":predict", ignoreCase = true) ||
                config.endpoint.contains(":generateContent", ignoreCase = true)

            val rawImageBytes = if (isGemini) {
                callGeminiEndpoint(config.endpoint, config.apiKey, prompt)
            } else {
                callOpenAiCompatibleEndpoint(config.endpoint, config.apiKey, config.model, prompt)
            } ?: throw IllegalStateException("Phản hồi API không chứa dữ liệu ảnh hợp lệ.")

            imageStorage.saveCompressedWebp(rawImageBytes)
                ?: throw IllegalStateException("Không thể nén ảnh AI sang định dạng WebP.")
        }
    }

    private fun callOpenAiCompatibleEndpoint(
        endpoint: String,
        apiKey: String,
        model: String,
        prompt: String
    ): ByteArray? {
        val body = JSONObject().apply {
            if (model.isNotBlank()) put("model", model)
            put("prompt", prompt)
            put("n", 1)
            put("size", "512x512")
            put("response_format", "b64_json")
        }

        val responseText = postJson(
            urlStr = endpoint,
            headers = mapOf(
                "Authorization" to "Bearer $apiKey",
                "Content-Type" to "application/json"
            ),
            bodyJson = body.toString()
        )
        val root = JSONObject(responseText)
        val data = root.optJSONArray("data") ?: return null
        if (data.length() == 0) return null
        val first = data.getJSONObject(0)
        val b64 = first.optString("b64_json")
        if (b64.isNotBlank()) {
            return Base64.decode(b64, Base64.DEFAULT)
        }
        val url = first.optString("url")
        if (url.isNotBlank()) {
            return downloadBytes(url)
        }
        return null
    }

    private fun callGeminiEndpoint(
        endpoint: String,
        apiKey: String,
        prompt: String
    ): ByteArray? {
        val finalUrl = if (endpoint.contains("key=")) endpoint else {
            val sep = if (endpoint.contains("?")) "&" else "?"
            "${endpoint}${sep}key=$apiKey"
        }

        val isGenerateContent = finalUrl.contains(":generateContent", ignoreCase = true)
        val body = if (isGenerateContent) {
            JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", prompt))
                        )
                    )
                )
            }
        } else {
            // Imagen :predict style
            JSONObject().apply {
                put(
                    "instances",
                    JSONArray().put(JSONObject().put("prompt", prompt))
                )
                put(
                    "parameters",
                    JSONObject()
                        .put("sampleCount", 1)
                        .put("aspectRatio", "1:1")
                )
            }
        }

        val responseText = postJson(
            urlStr = finalUrl,
            headers = mapOf(
                "Content-Type" to "application/json",
                "x-goog-api-key" to apiKey
            ),
            bodyJson = body.toString()
        )
        val root = JSONObject(responseText)

        // Imagen :predict response
        val predictions = root.optJSONArray("predictions")
        if (predictions != null && predictions.length() > 0) {
            val b64 = predictions.getJSONObject(0).optString("bytesBase64Encoded")
            if (b64.isNotBlank()) return Base64.decode(b64, Base64.DEFAULT)
        }

        // Gemini :generateContent inlineData response
        val candidates = root.optJSONArray("candidates")
        if (candidates != null && candidates.length() > 0) {
            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts")
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val inline = parts.getJSONObject(i).optJSONObject("inlineData")
                    val data = inline?.optString("data").orEmpty()
                    if (data.isNotBlank()) return Base64.decode(data, Base64.DEFAULT)
                }
            }
        }
        return null
    }

    private fun postJson(
        urlStr: String,
        headers: Map<String, String>,
        bodyJson: String
    ): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 45_000
            doOutput = true
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(bodyJson)
                writer.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("API trả mã lỗi HTTP $code: ${text.take(180)}")
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadBytes(urlStr: String): ByteArray? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 20_000
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { it.readBytes() }
            } else null
        } finally {
            conn.disconnect()
        }
    }
}
