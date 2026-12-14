package app.voxa.dictation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

object Groq {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .build()

    private const val BASE = "https://api.groq.com/openai/v1"

    private fun err(body: String, code: Int): String {
        val msg = try {
            JSONObject(body).optJSONObject("error")?.optString("message")
        } catch (e: Exception) {
            null
        }
        return (msg ?: body).trim().take(220).ifBlank { "Groq returned HTTP $code" }
    }

    private fun post(path: String, key: String, body: RequestBody): String {
        val req = Request.Builder()
            .url("$BASE$path")
            .header("Authorization", "Bearer $key")
            .post(body)
            .build()
        client.newCall(req).execute().use { r ->
            val text = r.body?.string().orEmpty()
            if (!r.isSuccessful) throw IOException(err(text, r.code))
            return text
        }
    }

    /** Plain transcript in the spoken language. */
    suspend fun transcribe(key: String, wav: ByteArray, lang: String, hint: String): String =
        withContext(Dispatchers.IO) {
            val b = MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("model", "whisper-large-v3-turbo")
                .addFormDataPart("response_format", "text")
                .addFormDataPart("file", "rec.wav", wav.toRequestBody("audio/wav".toMediaType()))
            if (lang != "auto") b.addFormDataPart("language", lang)
            if (hint.isNotBlank()) b.addFormDataPart("prompt", hint)
            post("/audio/transcriptions", key, b.build()).trim()
        }

    /**
     * Speaks any language, writes English. The translations endpoint only accepts
     * whisper-large-v3 (turbo cannot translate) and only outputs English.
     */
    suspend fun translateToEnglish(key: String, wav: ByteArray, hint: String): String =
        withContext(Dispatchers.IO) {
            val b = MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("model", "whisper-large-v3")
                .addFormDataPart("response_format", "text")
                .addFormDataPart("temperature", "0")
                .addFormDataPart("file", "rec.wav", wav.toRequestBody("audio/wav".toMediaType()))
            if (hint.isNotBlank()) b.addFormDataPart("prompt", hint)
            post("/audio/translations", key, b.build()).trim()
        }

    /** Verbose transcript with word-level timings, used to build the SRT. */
    suspend fun transcribeVerbose(
        key: String,
        bytes: ByteArray,
        fileName: String,
        mime: String,
        hint: String
    ): JSONObject = withContext(Dispatchers.IO) {
        val b = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("model", "whisper-large-v3")
            .addFormDataPart("response_format", "verbose_json")
            .addFormDataPart("temperature", "0")
            .addFormDataPart("timestamp_granularities[]", "word")
            .addFormDataPart("timestamp_granularities[]", "segment")
            .addFormDataPart("file", fileName, bytes.toRequestBody(mime.toMediaType()))
        if (hint.isNotBlank()) b.addFormDataPart("prompt", hint)
        val text = post("/audio/transcriptions", key, b.build())
        try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IOException("Groq sent an unreadable transcript")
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
            val body = payload.toString().toRequestBody("application/json".toMediaType())
            val text = post("/chat/completions", key, body)
            val j = try { JSONObject(text) } catch (e: Exception) { throw IOException("Groq sent an unreadable reply") }
            val content = j.optJSONArray("choices")?.optJSONObject(0)
                ?.optJSONObject("message")?.optString("content").orEmpty().trim()
            if (content.isBlank()) throw IOException("Groq sent an empty reply")
            content
        }

    /**
     * Translates subtitle lines to English one-for-one, so the word timings stay valid.
     * Returns exactly one string per input line.
     */
    suspend fun translateLines(key: String, lines: List<String>): List<String> {
        if (lines.isEmpty()) return emptyList()
        val input = JSONArray().apply { lines.forEach { put(it) } }.toString()
        val prompt = "You are a professional subtitle translator. Translate every item of this JSON array " +
            "into natural, correctly spelled English. Keep the meaning literal and complete. Do not merge, " +
            "split, reorder or drop any item. Return ONLY a JSON array of ${lines.size} strings, in the same " +
            "order, with no other text.\n\n$input"
        val reply = chat(key, prompt, true) ?: throw IOException("Groq sent an empty reply")
        val start = reply.indexOf('[')
        val end = reply.lastIndexOf(']')
        if (start < 0 || end <= start) throw IOException("Could not read the translated subtitles")
        val arr = try {
            JSONArray(reply.substring(start, end + 1))
        } catch (e: Exception) {
            throw IOException("Could not read the translated subtitles")
        }
        if (arr.length() != lines.size) throw IOException("Translation came back short — try again")
        return (0 until arr.length()).map { arr.optString(it, lines[it]) }
    }
}
