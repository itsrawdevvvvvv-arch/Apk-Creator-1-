package app.voxa.dictation

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

data class Cfg(
    val engine: String = "groq",
    val groqKey: String = "",
    val lang: String = "en",
    val wake: String = "Voxa",
    val mode: String = "clean",
    val autoPaste: Boolean = true,
    val aiClean: Boolean = true,
    val translate: Boolean = false,
    val notify: Boolean = false,
    val hands: Boolean = true,
    val bubble: Boolean = true,
    val custom: String = "Write like a confident founder: short sentences, no fluff."
)

data class Entry(
    val t: Long,
    val raw: String,
    val out: String,
    val words: Int,
    val rw: Int,
    val secs: Double,
    val mode: String
)

data class Word(val from: String, val to: String)
data class Snip(val trigger: String, val text: String)
data class Use(val t: Long, val secs: Double)

data class State(
    val cfg: Cfg = Cfg(),
    val hist: List<Entry> = emptyList(),
    val dict: List<Word> = listOf(
        Word("claude code", "Claude Code"),
        Word("n eight n", "n8n"),
        Word("go high level", "GoHighLevel")
    ),
    val snips: List<Snip> = listOf(
        Snip("my booking link", "You can grab a time that works for you here: https://cal.com/your-link")
    ),
    val use: List<Use> = emptyList()
)

object Store {
    private const val PREFS = "voxa"
    private const val KEY = "voxa-data"
    private var ctx: Context? = null

    var state by mutableStateOf(State())
        private set

    fun init(c: Context) {
        if (ctx != null) return
        ctx = c.applicationContext
        state = read()
    }

    fun update(f: (State) -> State) {
        state = f(state)
        write()
    }

    fun addEntry(e: Entry) = update { st ->
        val hist = (listOf(e) + st.hist).take(500)
        val use = if (st.cfg.engine == "groq") (st.use + Use(e.t, e.secs)).sortedBy { it.t } else st.use
        st.copy(hist = hist, use = use)
    }

    fun deleteEntry(t: Long) = update { st -> st.copy(hist = st.hist.filter { it.t != t }) }

    private fun read(): State {
        val c = ctx ?: return State()
        val raw = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return State()
        return try { decode(JSONObject(raw)) } catch (e: Exception) { State() }
    }

    private fun write() {
        val c = ctx ?: return
        try {
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY, encode(state).toString()).apply()
        } catch (e: Exception) {
            // storage full or corrupt — keep running in memory
        }
    }

    private fun encode(s: State): JSONObject = JSONObject().apply {
        put("cfg", JSONObject().apply {
            put("engine", s.cfg.engine); put("groqKey", s.cfg.groqKey); put("lang", s.cfg.lang)
            put("wake", s.cfg.wake); put("mode", s.cfg.mode); put("autoPaste", s.cfg.autoPaste)
            put("aiClean", s.cfg.aiClean); put("translate", s.cfg.translate)
            put("notify", s.cfg.notify); put("hands", s.cfg.hands)
            put("bubble", s.cfg.bubble); put("custom", s.cfg.custom)
        })
        put("hist", JSONArray().apply {
            s.hist.forEach {
                put(JSONObject().apply {
                    put("t", it.t); put("raw", it.raw); put("out", it.out); put("words", it.words)
                    put("rw", it.rw); put("secs", it.secs); put("mode", it.mode)
                })
            }
        })
        put("dict", JSONArray().apply {
            s.dict.forEach { put(JSONObject().put("from", it.from).put("to", it.to)) }
        })
        put("snips", JSONArray().apply {
            s.snips.forEach { put(JSONObject().put("trigger", it.trigger).put("text", it.text)) }
        })
        put("use", JSONArray().apply {
            s.use.forEach { put(JSONObject().put("t", it.t).put("secs", it.secs)) }
        })
    }

    private fun decode(o: JSONObject): State {
        val base = State()
        val c = o.optJSONObject("cfg")
        val cfg = if (c == null) base.cfg else Cfg(
            engine = c.optString("engine", base.cfg.engine),
            groqKey = c.optString("groqKey", base.cfg.groqKey),
            lang = c.optString("lang", base.cfg.lang),
            wake = c.optString("wake", base.cfg.wake),
            mode = c.optString("mode", base.cfg.mode),
            autoPaste = c.optBoolean("autoPaste", base.cfg.autoPaste),
            aiClean = c.optBoolean("aiClean", base.cfg.aiClean),
            translate = c.optBoolean("translate", base.cfg.translate),
            notify = c.optBoolean("notify", base.cfg.notify),
            hands = c.optBoolean("hands", base.cfg.hands),
            bubble = c.optBoolean("bubble", base.cfg.bubble),
            custom = c.optString("custom", base.cfg.custom)
        )
        val hist = mutableListOf<Entry>()
        o.optJSONArray("hist")?.let { a ->
            for (i in 0 until a.length()) {
                val e = a.optJSONObject(i) ?: continue
                hist += Entry(
                    e.optLong("t"), e.optString("raw"), e.optString("out"),
                    e.optInt("words"), e.optInt("rw"), e.optDouble("secs", 0.0),
                    e.optString("mode", "clean")
                )
            }
        }
        val dict = mutableListOf<Word>()
        o.optJSONArray("dict")?.let { a ->
            for (i in 0 until a.length()) {
                val e = a.optJSONObject(i) ?: continue
                dict += Word(e.optString("from"), e.optString("to"))
            }
        }
        val snips = mutableListOf<Snip>()
        o.optJSONArray("snips")?.let { a ->
            for (i in 0 until a.length()) {
                val e = a.optJSONObject(i) ?: continue
                snips += Snip(e.optString("trigger"), e.optString("text"))
            }
        }
        val use = mutableListOf<Use>()
        o.optJSONArray("use")?.let { a ->
            for (i in 0 until a.length()) {
                val e = a.optJSONObject(i) ?: continue
                use += Use(e.optLong("t"), e.optDouble("secs", 0.0))
            }
        }
        return base.copy(
            cfg = cfg,
            hist = if (hist.isEmpty()) base.hist else hist,
            dict = if (dict.isEmpty()) base.dict else dict,
            snips = if (snips.isEmpty()) base.snips else snips,
            use = use
        )
    }
}
