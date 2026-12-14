package app.voxa.dictation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

object Groq {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    private fun err(body: String, code: Int): String {
        val msg = try {
            JSONObject(body).optJSONObject("error")?.optString("message")
        } catch (e: Exception) {
            null
        }
        return (msg ?: body).trim().take(200).ifBlank { "Groq returned HTTP $code" }
    }

    suspend fun transcribe(key: String, wav: ByteArray, lang: String, hint: String): String =
        withContext(Dispatchers.IO) {
            val b = MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("model", "whisper-large-v3-turbo")
                .addFormDataPart("response_format", "text")
                .addFormDataPart("file", "rec.wav", wav.toRequestBody("audio/wav".toMediaType()))
            if (lang != "auto") b.addFormDataPart("language", lang)
            if (hint.isNotBlank()) b.addFormDataPart("prompt", hint)
            val req = Request.Builder()
                .url("https://api.groq.com/openai/v1/audio/transcriptions")
                .header("Authorization", "Bearer $key")
                .post(b.build())
                .build()
            client.newCall(req).execute().use { r ->
                val text = r.body?.string().orEmpty()
                if (!r.isSuccessful) throw IOException(err(text, r.code))
                text.trim()
            }
        }

    suspend fun chat(key: String, prompt: String, big: Boolean): String? =
        withContext(Dispatchers.IO) {
            val model = if (big) "openai/gpt-oss-120b" else "openai/gpt-oss-20b"
            val payload = JSONObject().apply {
                put("model", model)
                put("temperature", 0.2)
                put("reasoning_effort", "low")
                put("max_completion_tokens", 2000)
                put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
            }
            val req = Request.Builder()
                .url("https://api.groq.com/openai/v1/chat/completions")
                .header("Authorization", "Bearer $key")
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { r ->
                val text = r.body?.string().orEmpty()
                if (!r.isSuccessful) throw IOException(err(text, r.code))
                val j = try { JSONObject(text) } catch (e: Exception) { throw IOException("Groq sent an unreadable reply") }
                val content = j.optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("message")?.optString("content").orEmpty().trim()
                if (content.isBlank()) throw IOException("Groq sent an empty reply")
                content
            }
        }
}
