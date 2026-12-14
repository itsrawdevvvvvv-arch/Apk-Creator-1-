package app.voxa.dictation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.util.Log
import java.io.IOException

/**
 * Transcribe -> clean -> deliver. The Android twin of the desktop finish() path.
 */
object Pipeline {

    private val KEY = Regex("^[A-Za-z0-9_\\-]{20,}$")

    suspend fun run(c: Context, wav: ByteArray, secs: Double): String {
        val st = Store.state
        val cfg = st.cfg
        if (!KEY.matches(cfg.groqKey)) throw IOException("Add your free Groq key in Settings first.")
        val hint = st.dict.joinToString(", ") { it.to }
            .replace(Regex("[^\\w ,.\\-]"), "")
            .take(400)
        Dictation.status = if (cfg.translate) "Turning Hindi into English…" else "Transcribing…"
        val raw = if (cfg.translate) Groq.translateToEnglish(cfg.groqKey, wav, hint)
        else Groq.transcribe(cfg.groqKey, wav, cfg.lang, hint)
        if (raw.isBlank()) throw IOException("Heard nothing. Check your microphone.")
        Log.d("Voxa", "heard in ${secs}s: $raw")
        return finish(c, raw, secs)
    }

    private suspend fun finish(c: Context, raw: String, secs: Double): String {
        val st = Store.state
        val cfg = st.cfg
        var out: String

        val wake = cfg.wake.replace(Regex("[^\\w]"), "")
        val wakeRe = if (wake.isBlank()) null
        else Regex("^\\s*(hey|ok|okay)[,]?\\s+" + Proc.esc(wake) + "[,.!]?\\s*", RegexOption.IGNORE_CASE)

        if (wakeRe != null && wakeRe.containsMatchIn(raw)) {
            val instruction = wakeRe.replace(raw, "").trim()
            Dictation.status = "Thinking…"
            val selected = PasteAccessibilityService.instance?.readSelection().orEmpty()
            val prompt = if (selected.isNotBlank())
                "You are a writing assistant inside a dictation app. Apply this spoken instruction to the selected " +
                    "text and return ONLY the rewritten text, nothing else.\nInstruction: $instruction\n" +
                    "Selected text:\n\"\"\"$selected\"\"\""
            else
                "You are a writing assistant inside a dictation app. Do what this spoken instruction asks and " +
                    "return ONLY the text to insert at the cursor, nothing else (no preamble, no quotes).\n" +
                    "Instruction: $instruction"
            out = Groq.chat(cfg.groqKey, prompt, true)
                ?: throw IOException("Command Mode could not reach Groq.")
        } else {
            val (cmdText, wantEnter) = Proc.voiceCmds(raw)
            var s = Proc.applySnips(Proc.applyDict(cmdText, st.dict), st.snips)
            val (body, trail) = Proc.trailingBreak(s)
            s = body
            val mode = MODES.firstOrNull { it.id == cfg.mode } ?: MODES[0]
            val localOnly = cfg.mode == "raw" || !cfg.aiClean ||
                (cfg.mode == "clean" && Proc.words(s) < 7 && !Proc.needsAi(s))
            out = if (localOnly) {
                if (cfg.mode == "raw") s else Proc.basic(s)
            } else {
                Dictation.status = "Polishing…"
                val instr = if (cfg.mode == "custom") cfg.custom else mode.p
                val terms = st.dict.joinToString(", ") { it.to }.ifBlank { "(none)" }
                val prompt = "$instr\nSpell these terms exactly: $terms.\n" +
                    "Keep any URLs or snippet text exactly as written. ${Proc.SMART}\n" +
                    "Return ONLY the final text with no preamble, quotes or explanation.\n" +
                    "Dictated text:\n\"\"\"$s\"\"\""
                val ai = try {
                    Groq.chat(cfg.groqKey, prompt, cfg.mode == "email" || cfg.mode == "custom")
                } catch (e: Exception) {
                    Log.w("Voxa", "cleanup failed: ${e.message}")
                    null
                }
                if (ai != null) Proc.applyDict(ai, st.dict) else Proc.basic(s)
            }
            out = Proc.fixTokens(out) + trail
            if (wantEnter) out += "\n"
        }

        val entry = Entry(
            t = System.currentTimeMillis(),
            raw = raw,
            out = out,
            words = Proc.words(out),
            rw = Proc.words(raw),
            secs = secs,
            mode = cfg.mode
        )
        Store.addEntry(entry)

        val pasted = Deliver.send(c, out, cfg.autoPaste)
        if (cfg.notify) {
            Notify.show(
                c,
                if (pasted) "Pasted ${entry.words} words" else "Copied to clipboard",
                out
            )
        }
        return out
    }
}

object Deliver {

    /** Returns true when the text went straight into the focused field. */
    fun send(c: Context, text: String, autoPaste: Boolean): Boolean {
        if (autoPaste) {
            val acc = PasteAccessibilityService.instance
            if (acc != null && acc.paste(text)) return true
        }
        copy(c, text)
        return false
    }

    fun copy(c: Context, text: String) {
        try {
            val cm = c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("Voxa", text))
        } catch (e: Exception) {
            Log.w("Voxa", "clipboard: ${e.message}")
        }
    }
}

object Notify {
    const val CH = "voxa"

    fun channel(c: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        if (nm.getNotificationChannel(CH) != null) return
        val ch = android.app.NotificationChannel(CH, "Voxa", android.app.NotificationManager.IMPORTANCE_LOW)
        ch.description = "Dictation results and the floating bubble"
        nm.createNotificationChannel(ch)
    }

    fun builder(c: Context): android.app.Notification.Builder {
        val b = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            android.app.Notification.Builder(c, CH)
        else
            @Suppress("DEPRECATION") android.app.Notification.Builder(c)
        b.setSmallIcon(R.drawable.ic_mic)
            .setContentTitle("Voxa")
            .setContentIntent(
                android.app.PendingIntent.getActivity(
                    c, 0,
                    android.content.Intent(c, MainActivity::class.java),
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                )
            )
        return b
    }

    fun show(c: Context, title: String, text: String) {
        try {
            channel(c)
            val n = builder(c)
                .setContentTitle(title)
                .setContentText(text.take(120))
                .setStyle(android.app.Notification.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .build()
            val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            nm.notify(2, n)
        } catch (e: Exception) {
            Log.w("Voxa", "notify: ${e.message}")
        }
    }
}
