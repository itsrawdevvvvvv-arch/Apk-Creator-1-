package app.voxa.dictation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * The one place that knows whether Voxa is idle, listening or working.
 * Both the app screen and the floating bubble drive this.
 */
object Dictation {

    var phase by mutableStateOf("idle")
        private set
    var status by mutableStateOf("Ready to listen")
    var live by mutableStateOf("")
    var wave by mutableStateOf(FloatArray(44) { 0f })
    var note by mutableStateOf("")
    var handsFree by mutableStateOf(false)

    private var rec: Recorder? = null
    private var startedAt = 0L
    private var lastLevelAt = 0L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val main = Handler(Looper.getMainLooper())
    private val listeners = mutableListOf<(String) -> Unit>()
    private var app: Context? = null

    fun init(c: Context) {
        if (app == null) app = c.applicationContext
    }

    fun watch(f: (String) -> Unit) {
        if (!listeners.contains(f)) listeners += f
    }

    fun unwatch(f: (String) -> Unit) {
        listeners -= f
    }

    private fun setPhase(p: String) {
        phase = p
        listeners.toList().forEach { runCatching { it(p) } }
    }

    fun hasMic(c: Context): Boolean =
        ContextCompat.checkSelfPermission(c, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun toggle(c: Context) {
        when (phase) {
            "idle" -> start(c)
            "rec" -> stop(c)
        }
    }

    fun start(c: Context) {
        if (phase != "idle") return
        if (!hasMic(c)) {
            say(c, "Microphone permission is off. Open Voxa and allow it.")
            return
        }
        if (!Regex("^[A-Za-z0-9_\\-]{20,}$").matches(Store.state.cfg.groqKey)) {
            say(c, "Add your free Groq key in Settings first.")
            return
        }
        val r = Recorder { level -> onLevel(level) }
        if (!r.start()) {
            say(c, "Microphone unavailable. Is another app recording?")
            return
        }
        rec = r
        startedAt = SystemClock.elapsedRealtime()
        live = ""
        wave = FloatArray(44) { 0f }
        note = ""
        status = "Listening…"
        setPhase("rec")
    }

    fun stop(c: Context) {
        val r = rec ?: return
        rec = null
        handsFree = false
        val (wav, secs) = r.stop()
        if (secs < 0.4) {
            status = "Ready to listen"
            say(c, "Too short — hold on a moment longer.")
            setPhase("idle")
            return
        }
        status = "Transcribing…"
        setPhase("busy")
        scope.launch {
            try {
                val out = Pipeline.run(c, wav, secs)
                live = out
                status = "Ready to listen"
            } catch (e: Exception) {
                status = "Ready to listen"
                say(c, e.message?.take(180) ?: "Something went wrong.")
            } finally {
                setPhase("idle")
            }
        }
    }

    fun cancel(c: Context) {
        val r = rec ?: return
        rec = null
        handsFree = false
        r.cancel()
        status = "Ready to listen"
        setPhase("idle")
    }

    fun elapsed(): Double = if (startedAt == 0L) 0.0 else (SystemClock.elapsedRealtime() - startedAt) / 1000.0

    private fun onLevel(level: Float) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastLevelAt < 55) return
        lastLevelAt = now
        main.post {
            wave = wave.copyOfRange(1, wave.size) + level
        }
    }

    private fun say(c: Context, msg: String) {
        note = msg
        main.post {
            try {
                Toast.makeText(c.applicationContext, msg, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                // toast can fail on some OEM builds; the note still shows in the app
            }
        }
    }
}
