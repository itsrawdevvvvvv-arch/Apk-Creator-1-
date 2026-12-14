package app.voxa.dictation

data class Mode(val id: String, val n: String, val d: String, val p: String)

val MODES = listOf(
    Mode(
        "clean", "Clean", "Removes ums and repeats, fixes punctuation. Keeps your words.",
        "Clean up this dictated text: remove filler words (um, uh, like, you know), false starts and repetitions, " +
            "fix punctuation, capitalization and obvious mis-hearings. Keep the speaker's wording, tone and meaning. " +
            "If the speaker corrects themselves (\"no wait, I mean...\"), keep only the correction."
    ),
    Mode(
        "email", "Email", "Polished, friendly and professional, with paragraphs.",
        "Turn this dictated text into a polished, friendly, professional email body. Use short paragraphs. " +
            "Keep every fact and request. Do not invent a subject, names or a signature that were not said."
    ),
    Mode(
        "chat", "Chat", "Short and casual for Slack, Discord or texts.",
        "Turn this dictated text into a short, casual chat message for Slack or a text. Lowercase is fine, " +
            "no greeting or sign-off, keep it brief and natural."
    ),
    Mode(
        "prompt", "AI prompt", "Clear, structured instructions for Claude Code, Cursor or ChatGPT.",
        "Turn this dictated text into a clear, well-structured prompt for an AI coding assistant. Keep every " +
            "requirement, file name and technical term exactly. Use short paragraphs or a numbered list of steps " +
            "where it helps. Do not add requirements that were not said."
    ),
    Mode(
        "notes", "Notes", "Bullet points you can scan later.",
        "Turn this dictated text into concise bullet-point notes using \"- \" bullets. Keep every fact, number, " +
            "name and action item."
    ),
    Mode("custom", "Custom", "Your own instructions, below.", ""),
    Mode("raw", "Raw", "Exactly what the engine heard. No AI.", "")
)

/** The local half of Voxa: dictionary, snippets, voice commands, token fixes. */
object Proc {

    private val FILL = Regex(
        "\\b(um+|uh+|erm|uhm|you know|i mean|sort of|kind of)\\b[,.]?\\s*",
        RegexOption.IGNORE_CASE
    )
    private val META = ".\\+*?[^]\$(){}=!<>|:-"

    private val NEED_AI = Regex(
        "\\b(actually|i mean|no wait|scratch that|rather)\\b|\\b(one|first)\\b.*\\b(two|second)\\b",
        RegexOption.IGNORE_CASE
    )

    const val SMART = "Also: if the speaker corrects themselves (\"actually\", \"I mean\", \"no wait\", \"scratch that\"), " +
        "keep only the corrected version. If they list things with number or sequence words (\"one ... two ...\", " +
        "\"first ... second ...\"), format them as a numbered list with one item per line. " +
        "Keep the tokens [[NL]] and [[NP]] exactly as written."

    fun esc(s: String): String {
        val sb = StringBuilder()
        for (ch in s) {
            if (META.indexOf(ch) >= 0) sb.append('\\')
            sb.append(ch)
        }
        return sb.toString()
    }

    fun words(s: String): Int = if (s.isBlank()) 0 else s.trim().split(Regex("\\s+")).count { it.isNotEmpty() }

    fun needsAi(s: String): Boolean = NEED_AI.containsMatchIn(s)

    fun applyDict(input: String, dict: List<Word>): String {
        var s = input
        for (d in dict) {
            if (d.from.isBlank()) continue
            s = Regex("\\b" + esc(d.from) + "\\b", RegexOption.IGNORE_CASE).replace(s, d.to)
        }
        return s
    }

    fun applySnips(input: String, snips: List<Snip>): String {
        var s = input
        for (n in snips) {
            if (n.trigger.isBlank()) continue
            s = Regex("\\b" + esc(n.trigger) + "\\b[.!]?", RegexOption.IGNORE_CASE).replace(s, n.text)
        }
        return s
    }

    fun basic(input: String): String {
        var s = FILL.replace(input, "")
        s = Regex("\\s+([,.!?])").replace(s, "\$1")
        s = Regex("\\s{2,}").replace(s, " ").trim()
        if (s.isEmpty()) return s
        s = s[0].uppercase() + s.substring(1)
        if (!Regex("[.!?]\$").containsMatchIn(s)) s += "."
        return s
    }

    /** Pulls "new line", "new paragraph" and a trailing "press enter" out of the text. */
    fun voiceCmds(input: String): Pair<String, Boolean> {
        var enter = false
        var s = input
        val pressEnter = Regex("[\\s,.]*\\b(press|hit)\\s+enter\\b[\\s.!]*\$", RegexOption.IGNORE_CASE)
        if (pressEnter.containsMatchIn(s)) {
            enter = true
            s = pressEnter.replace(s, "")
        }
        s = Regex("[\\s,.]*\\bnew\\s+paragraph\\b[\\s,.]*", RegexOption.IGNORE_CASE).replace(s, " [[NP]] ")
        s = Regex("[\\s,.]*\\b(new\\s+line|next\\s+line)\\b[\\s,.]*", RegexOption.IGNORE_CASE).replace(s, " [[NL]] ")
        return Pair(s.trim(), enter)
    }

    fun fixTokens(input: String): String {
        var s = Regex("\\s*\\[\\[NP\\]\\]\\s*").replace(input, "\n\n")
        s = Regex("\\s*\\[\\[NL\\]\\]\\s*").replace(s, "\n")
        s = Regex("(\\n)([a-z])").replace(s) { m -> m.groupValues[1] + m.groupValues[2].uppercase() }
        return s.trim()
    }

    fun trailingBreak(s: String): Pair<String, String> {
        val m = Regex("(\\[\\[N[PL]\\]\\]\\s*)+$").find(s) ?: return Pair(s, "")
        val trail = if (m.value.contains("NP")) "\n\n" else "\n"
        return Pair(s.removeRange(m.range), trail)
    }
}
