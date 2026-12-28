package com.lenscraft.studio.media

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class BackendAiConfig(
    val endpointUrl: String = "",
    val bearerToken: String = ""
) {
    val isConfigured: Boolean
        get() = endpointUrl.startsWith("https://")
}

/**
 * Secure Backend Integration for Cloud AI features:
 * - Tokens are encrypted at rest using Android Keystore (AES-256-GCM).
 * - Only HTTPS endpoints are accepted.
 * - API keys are never hardcoded in the APK.
 */

data class AiEditPlan(
    val summary: String,
    val trimStartSec: Double,
    val trimEndSec: Double,
    val speedMultiplier: Float,
    val filterPreset: String,
    val animationName: String,
    val overlayText: String,
    val audioEffect: String
)

object AiBackendClient {
    private const val PREFS = "lenscraft_ai_backend_sec"
    private const val KEY_URL = "backend_url"
    private const val KEY_ENC_TOKEN = "enc_token"
    private const val KEY_TOKEN_IV = "enc_token_iv"
    private const val KEYSTORE_ALIAS = "LensCraftTokenKey"

    private fun getOrCreateAesKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): Pair<String, String> {
        if (plain.isEmpty()) return "" to ""
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
        val enc = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(enc, Base64.NO_WRAP) to
            Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
    }

    private fun decrypt(encB64: String, ivB64: String): String {
        if (encB64.isEmpty() || ivB64.isEmpty()) return ""
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val enc = Base64.decode(encB64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateAesKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(enc), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun loadConfig(context: Context): BackendAiConfig {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val url = prefs.getString(KEY_URL, "") ?: ""
        val enc = prefs.getString(KEY_ENC_TOKEN, "") ?: ""
        val iv = prefs.getString(KEY_TOKEN_IV, "") ?: ""
        return BackendAiConfig(endpointUrl = url, bearerToken = decrypt(enc, iv))
    }

    fun saveConfig(context: Context, config: BackendAiConfig) {
        val (enc, iv) = encrypt(config.bearerToken.trim())
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_URL, config.endpointUrl.trim())
            .putString(KEY_ENC_TOKEN, enc)
            .putString(KEY_TOKEN_IV, iv)
            .apply()
    }


    private fun postJson(cfg: BackendAiConfig, path: String, payload: JSONObject): JSONObject {
        require(cfg.isConfigured) {
            "कृपया पहले Profile → Cloud AI में अपना HTTPS Render Server URL सेव करें।"
        }
        val url = URL("${cfg.endpointUrl.trimEnd('/')}$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 45000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            if (cfg.bearerToken.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer ${cfg.bearerToken}")
                setRequestProperty("x-app-token", cfg.bearerToken)
            }
        }
        conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.readText().orEmpty()
        conn.disconnect()
        if (code !in 200..299) error("Server $code: $text")
        return JSONObject(text)
    }

    suspend fun requestAutoEditPlan(
        context: Context,
        videoDescription: String,
        durationSec: Int,
        format: String,
        mood: String
    ): Result<AiEditPlan> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = loadConfig(context)
            val body = JSONObject().apply {
                put("videoDescription", videoDescription)
                put("durationSec", durationSec)
                put("format", format)
                put("mood", mood)
            }
            val resp = postJson(cfg, "/api/creator/auto-edit-plan", body)
            val plan = resp.optJSONObject("plan") ?: resp
            AiEditPlan(
                summary = plan.optString("summary", "AI एडिट प्लान तैयार!"),
                trimStartSec = plan.optDouble("trimStartSec", 0.0).coerceAtLeast(0.0),
                trimEndSec = plan.optDouble("trimEndSec", durationSec.toDouble()).coerceAtLeast(1.0),
                speedMultiplier = plan.optDouble("speedMultiplier", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                filterPreset = plan.optString("filterPreset", "cinematic"),
                animationName = plan.optString("animation", if (mood.equals("Comedy", true)) "pulse" else "zoom_in"),
                overlayText = plan.optString("overlayText", plan.optString("captionSummary", "")).lines().firstOrNull()?.substringAfter(": ")?.take(44).orEmpty(),
                audioEffect = plan.optString("audioEffect", "enhance")
            )
        }
    }

    suspend fun requestAutoCaptionSrt(
        context: Context,
        audioBase64: String,
        mimeType: String,
        language: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = loadConfig(context)
            val body = JSONObject().apply {
                put("audioBase64", audioBase64)
                put("mimeType", mimeType)
                put("language", language)
            }
            val resp = postJson(cfg, "/api/creator/auto-caption", body)
            resp.optString("srt", "").ifBlank { error("कैप्शन खाली लौटा।") }
        }
    }

    suspend fun requestAiSuggestions(
        context: Context,
        mediaType: String,
        metadataSummary: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = loadConfig(context)
            require(cfg.isConfigured) {
                "Configure a valid HTTPS Cloud AI Backend URL in Studio -> Profile -> Cloud AI."
            }
            val url = URL("${cfg.endpointUrl.trimEnd('/')}/v1/suggestions")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12000
                readTimeout = 20000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                if (cfg.bearerToken.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${cfg.bearerToken}")
                }
            }
            val body = JSONObject().apply {
                put("mediaType", mediaType)
                put("summary", metadataSummary)
            }.toString()
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.readText().orEmpty()
            conn.disconnect()
            if (code !in 200..299) error("Server $code: $text")
            JSONObject(text).optString("suggestion", text)
        }
    }
}
