package app.voxa.dictation

import org.json.JSONObject
import java.util.Locale

data class SrtWord(val text: String, val start: Double, val end: Double)
data class Cue(val start: Double, val end: Double, val text: String)

/** Word timings from Groq verbose_json, grouped into readable subtitle cues. */
object Srt {

    fun wordsFrom(json: JSONObject): List<SrtWord> {
        val out = mutableListOf<SrtWord>()
        val arr = json.optJSONArray("words") ?: return out
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val t = o.optString("word").trim()
            if (t.isEmpty()) continue
            out += SrtWord(t, o.optDouble("start", 0.0), o.optDouble("end", 0.0))
        }
        return out
    }

    fun cues(words: List<SrtWord>, maxWords: Int = 7, maxSecs: Double = 4.5): List<Cue> {
        if (words.isEmpty()) return emptyList()
        val out = mutableListOf<Cue>()
        var cur = mutableListOf<SrtWord>()

        fun flush() {
            if (cur.isEmpty()) return
            out += Cue(cur.first().start, cur.last().end, cur.joinToString(" ") { it.text })
            cur = mutableListOf()
        }

        for (w in words) {
            if (cur.isNotEmpty()) {
                val span = w.end - cur.first().start
                val last = cur.last().text.lastOrNull()
                val sentenceEnd = last == '.' || last == '!' || last == '?' || last == '।'
                if (cur.size >= maxWords || span > maxSecs || sentenceEnd) flush()
            }
            cur += w
        }
        flush()
        return out
    }

    fun stamp(t: Double): String {
        val total = if (t < 0) 0.0 else t
        val h = (total / 3600).toInt()
        val m = ((total % 3600) / 60).toInt()
        val s = (total % 60).toInt()
        val ms = (((total - Math.floor(total)) * 1000).toInt()).coerceIn(0, 999)
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", h, m, s, ms)
    }

    fun render(cues: List<Cue>): String {
        val sb = StringBuilder()
        cues.forEachIndexed { i, c ->
            val end = if (c.end <= c.start) c.start + 1.0 else c.end
            sb.append(i + 1).append('\n')
            sb.append(stamp(c.start)).append(" --> ").append(stamp(end)).append('\n')
            sb.append(c.text.trim()).append("\n\n")
        }
        return sb.toString().trimEnd() + "\n"
    }
}
