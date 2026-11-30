/*
 This is the source code of DeshaGram.

 Copyright @DeshaGram, 2026
*/

package com.exteragram.messenger.ai.agent

import com.exteragram.messenger.ai.ensureDeshaGramServices
import com.exteragram.messenger.ai.getServices
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.telegram.messenger.FileLog
import java.util.concurrent.TimeUnit

// Lightweight one-shot AI call used outside the agent chat (channel/group creation, quick drafts).
object DeshaGramQuickAi {

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    fun ask(system: String, user: String): String? {
        val services = runCatching {
            ensureDeshaGramServices()
            getServices().filter { !it.isOnDevice && !it.url.isNullOrEmpty() }
        }.getOrNull().orEmpty()
        val ordered = services.sortedBy {
            when (it.id) {
                com.exteragram.messenger.ai.DESHAGRAM_FREE_ID -> 0
                com.exteragram.messenger.ai.DESHAGRAM_DEEPSEEK_ID -> 1
                else -> 2
            }
        }
        for (service in ordered) {
            val text = request(service.url, service.model, service.key, system, user) ?: continue
            if (text.isNotBlank()) return text
        }
        return null
    }

    private fun request(url: String?, model: String?, key: String?, system: String, user: String): String? {
        if (url.isNullOrBlank()) return null
        try {
            val base = url.trimEnd('/')
            val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
            val messages = JSONArray()
                .put(JSONObject().put("role", "system").put("content", system))
                .put(JSONObject().put("role", "user").put("content", user))
            val body = JSONObject()
                .put("model", model ?: "qwen3-8b")
                .put("messages", messages)
                .put("stream", false)
                .put("temperature", 0.7)
                .put("max_tokens", 700)
                .toString()
            val builder = Request.Builder()
                .url(endpoint)
                .post(body.toRequestBody("application/json".toMediaType()))
                .header("Authorization", "Bearer " + (key ?: "free"))
                .header("User-Agent", "DeshaGram/13.2.2")
            if (endpoint.contains("api.free.ai")) {
                builder.header("Origin", "https://free.ai")
            }
            http.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) return null
                val text = response.body?.string().orEmpty()
                val json = JSONObject(text)
                val message = json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message") ?: return null
                val content = message.optString("content")
                return content.ifEmpty { message.optString("reasoning_content") }
            }
        } catch (e: Exception) {
            FileLog.e(e)
            return null
        }
    }
}