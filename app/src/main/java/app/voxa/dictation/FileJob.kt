package app.voxa.dictation

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Audio file -> English SRT, with the file saved to Downloads. */
object FileJob {

    var busy by mutableStateOf(false)
        private set
    var status by mutableStateOf("")
        private set
    var error by mutableStateOf("")
    var name by mutableStateOf("")
        private set
    var sizeMb by mutableStateOf(0.0)
        private set
    var srt by mutableStateOf("")
        private set
    var cueCount by mutableStateOf(0)
        private set
    var note by mutableStateOf("")
        private set
    var saved by mutableStateOf("")
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private const val LIMIT = 25_000_000

    fun reset() {
        if (busy) return
        name = ""
        sizeMb = 0.0
        srt = ""
        cueCount = 0
        note = ""
        saved = ""
        error = ""
        status = ""
    }

    fun run(ctx: Context, uri: Uri, english: Boolean) {
        if (busy) return
        val key = Store.state.cfg.groqKey
        if (!Regex("^[A-Za-z0-9_\\-]{20,}$").matches(key)) {
            error = "Add your free Groq key in Settings first."
            return
        }
        busy = true
        error = ""
        srt = ""
        saved = ""
        note = ""
        cueCount = 0
        status = "Opening your file…"

        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) { read(ctx, uri) }
                name = file.name
                sizeMb = file.bytes.size / 1_000_000.0
                if (file.bytes.size > LIMIT) {
                    throw IOException(
                        "That file is " + String.format("%.1f", sizeMb) +
                            " MB. Groq takes up to 25 MB — trim it or pick a shorter clip."
                    )
                }
                status = "Listening to your file…"
                val dict = Store.state.dict
                val hint = dict.joinToString(", ") { it.to }.replace(Regex("[^\\w ,.\\-]"), "").take(400)
                val json = Groq.transcribeVerbose(key, file.bytes, file.fileName, file.mime, hint)
                val words = Srt.wordsFrom(json)
                if (words.isEmpty()) throw IOException("No speech found in that file.")
                var list = Srt.cues(words)
                if (english) {
                    val detected = json.optString("language", "")
                    if (!detected.startsWith("en", true)) {
                        status = "Translating to English…"
                        val clean = list.map { Proc.applyDict(it.text, dict) }
                        val englishLines = Groq.translateLines(key, clean)
                        list = list.mapIndexed { i, c -> c.copy(text = englishLines[i]) }
                        note = "Translated from " + detected.ifBlank { "the spoken language" } + " to English."
                    }
                } else {
                    list = list.map { c -> c.copy(text = Proc.applyDict(c.text, dict)) }
                }
                srt = Srt.render(list)
                cueCount = list.size
                status = ""
            } catch (e: Exception) {
                error = e.message?.take(220) ?: "Could not read that file."
                status = ""
            } finally {
                busy = false
            }
        }
    }

    fun save(ctx: Context): String {
        if (srt.isBlank()) return ""
        val fileName = baseName(name) + ".srt"
        val msg = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/x-subrip")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Voxa")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = ctx.contentResolver
                val target = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IOException("Could not create the file")
                resolver.openOutputStream(target)?.use { it.write(srt.toByteArray()) }
                    ?: throw IOException("Could not write the file")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(target, values, null, null)
                "Saved to Downloads/Voxa/$fileName"
            } else {
                val dir = File(ctx.getExternalFilesDir(null), "Voxa")
                dir.mkdirs()
                File(dir, fileName).writeText(srt)
                "Saved to Android/data/app.voxa.dictation/files/Voxa/$fileName"
            }
        } catch (e: Exception) {
            "Could not save: " + (e.message ?: "unknown error")
        }
        saved = msg
        return msg
    }

    fun share(ctx: Context) {
        if (srt.isBlank()) return
        try {
            val dir = File(ctx.cacheDir, "Voxa")
            dir.mkdirs()
            val f = File(dir, baseName(name) + ".srt")
            f.writeText(srt)
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/x-subrip"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, baseName(name) + ".srt")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(send, "Share subtitles").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            Log.w("Voxa", "share: " + e.message)
        }
    }

    private fun baseName(n: String): String {
        val base = n.substringBeforeLast('.', n).ifBlank { "voxa-audio" }
        return base.replace(Regex("[^A-Za-z0-9 _-]"), "_").take(60).trim().ifBlank { "voxa-audio" }
    }

    private fun read(ctx: Context, uri: Uri): AudioFile {
        val resolver = ctx.contentResolver
        var display = "audio"
        resolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (ni >= 0) display = c.getString(ni) ?: display
            }
        }
        var mime = resolver.getType(uri).orEmpty()
        if (mime.isBlank()) mime = guessMime(display)
        val ext = extFor(mime)
        if (ext.isEmpty()) {
            throw IOException("Voxa reads MP3, WAV, M4A, OGG, FLAC, MP4 and WebM audio.")
        }
        val safe = if (display.contains('.')) display else display + ext
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IOException("Could not open that file.")
        return AudioFile(bytes, display, mime, safe)
    }

    private fun guessMime(n: String): String = when (n.substringAfterLast('.', "").lowercase()) {
        "mp3", "mpga", "mpeg" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "m4a", "mp4" -> "audio/mp4"
        "ogg", "oga" -> "audio/ogg"
        "flac" -> "audio/flac"
        "webm" -> "audio/webm"
        else -> ""
    }

    private fun extFor(mime: String): String = when {
        mime.contains("mpeg", true) || mime.contains("mp3", true) -> ".mp3"
        mime.contains("wav", true) -> ".wav"
        mime.contains("mp4", true) || mime.contains("m4a", true) || mime.contains("aac", true) -> ".m4a"
        mime.contains("ogg", true) || mime.contains("opus", true) -> ".ogg"
        mime.contains("flac", true) -> ".flac"
        mime.contains("webm", true) -> ".webm"
        else -> ""
    }

    private class AudioFile(
        val bytes: ByteArray,
        val name: String,
        val mime: String,
        val fileName: String
    )
}
