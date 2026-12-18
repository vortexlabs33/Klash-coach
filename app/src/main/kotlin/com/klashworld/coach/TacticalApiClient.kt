package com.klashworld.coach

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

enum class ApiProvider(
    val label: String,
    val endpoint: String,
    val defaultModel: String
) {
    GROQ(
        label = "Groq",
        endpoint = "https://api.groq.com/openai/v1/chat/completions",
        defaultModel = "llama-3.3-70b-versatile"
    ),
    OPENROUTER(
        label = "OpenRouter",
        endpoint = "https://openrouter.ai/api/v1/chat/completions",
        defaultModel = "openrouter/free"
    )
}

class TacticalApiClient(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("klash_coach_prefs", Context.MODE_PRIVATE)

    fun saveConfig(provider: ApiProvider, apiKey: String) {
        prefs.edit()
            .putString("provider", provider.name)
            .putString("api_key", apiKey.trim())
            .apply()
    }

    fun getProvider(): ApiProvider {
        val raw = prefs.getString("provider", ApiProvider.GROQ.name)
        return runCatching { ApiProvider.valueOf(raw ?: ApiProvider.GROQ.name) }
            .getOrDefault(ApiProvider.GROQ)
    }

    fun getApiKey(): String = prefs.getString("api_key", "").orEmpty()

    fun hasApiKey(): Boolean = getApiKey().isNotBlank()

    suspend fun askCoach(contextSnapshot: String, fallbackLine: String): String = withContext(Dispatchers.IO) {
        val key = getApiKey()
        if (key.isBlank()) return@withContext fallbackLine

        val provider = getProvider()
        var conn: HttpURLConnection? = null
        try {
            val url = URL(provider.endpoint)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8_000
                readTimeout = 12_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $key")
                setRequestProperty("Content-Type", "application/json")
                if (provider == ApiProvider.OPENROUTER) {
                    setRequestProperty("X-Title", "KLASH COACH")
                }
            }

            val messages = JSONArray().apply {
                put(
                    JSONObject()
                        .put("role", "system")
                        .put(
                            "content",
                            "You are KLASH COACH for Dream League Soccer. Give one short, grounded tactical instruction (max 25 words). Never invent stamina percentages or fake observations."
                        )
                )
                put(JSONObject().put("role", "user").put("content", contextSnapshot))
            }

            val payload = JSONObject()
                .put("model", provider.defaultModel)
                .put("messages", messages)
                .put("max_tokens", 80)
                .toString()

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }

            if (conn.responseCode !in 200..299) return@withContext fallbackLine

            val rawResponse = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(rawResponse)
            val choices = json.optJSONArray("choices") ?: return@withContext fallbackLine
            val first = choices.optJSONObject(0) ?: return@withContext fallbackLine
            val content = first.optJSONObject("message")?.optString("content")?.trim()
            if (content.isNullOrEmpty()) fallbackLine else content
        } catch (_: Exception) {
            fallbackLine
        } finally {
            conn?.disconnect()
        }
    }
}
