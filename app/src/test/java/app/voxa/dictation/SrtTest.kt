package app.voxa.dictation

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SrtTest {

    private fun words(vararg pairs: Triple<String, Double, Double>): List<SrtWord> =
        pairs.map { SrtWord(it.first, it.second, it.third) }

    @Test
    fun stampsAreStandardSrt() {
        assertEquals("00:00:00,000", Srt.stamp(0.0))
        assertEquals("00:00:01,500", Srt.stamp(1.5))
        assertEquals("01:01:01,250", Srt.stamp(3661.25))
        assertEquals("00:00:00,000", Srt.stamp(-3.0))
        assertEquals("00:00:59,999", Srt.stamp(59.9999))
    }

    @Test
    fun cuesBreakOnLengthAndSentenceEnd() {
        val list = words(
            Triple("Hello", 0.0, 0.4),
            Triple("there.", 0.4, 0.9),
            Triple("This", 0.9, 1.2),
            Triple("is", 1.2, 1.4),
            Triple("a", 1.4, 1.5),
            Triple("test.", 1.5, 2.0)
        )
        val cues = Srt.cues(list)
        assertEquals(2, cues.size)
        assertEquals("Hello there.", cues[0].text)
        assertEquals("This is a test.", cues[1].text)
        assertEquals(0.0, cues[0].start, 0.0001)
        assertEquals(0.9, cues[0].end, 0.0001)
    }

    @Test
    fun longRunsAreSplitAndStayShortEnoughToRead() {
        val list = (0 until 15).map { SrtWord("w$it", it.toDouble(), it + 0.5) }
        val cues = Srt.cues(list)
        assertEquals(3, cues.size)
        for (c in cues) {
            assertTrue("cue too long: " + c.text, c.text.split(" ").size <= 7)
            assertTrue("cue spans too much time", c.end - c.start <= 4.5)
        }
        assertEquals("w0 w1 w2 w3 w4", cues[0].text)
    }

    @Test
    fun renderedFileMatchesTheSrtFormat() {
        val out = Srt.render(
            listOf(
                Cue(0.0, 1.5, "Namaste, this is English."),
                Cue(2.0, 3.25, "Second line here.")
            )
        )
        val expected = "1\n00:00:00,000 --> 00:00:01,500\nNamaste, this is English.\n\n" +
            "2\n00:00:02,000 --> 00:00:03,250\nSecond line here.\n"
        assertEquals(expected, out)
    }

    @Test
    fun zeroLengthCueGetsAnEndTime() {
        val out = Srt.render(listOf(Cue(1.0, 1.0, "same time")))
        assertTrue(out.contains("00:00:01,000 --> 00:00:02,000"))
    }

    @Test
    fun readsWordsOutOfGroqVerboseJson() {
        val json = JSONObject(
            """{"text":"hi there","language":"hi","words":[
                {"word":"hi","start":0.0,"end":0.4},
                {"word":"there","start":0.4,"end":0.9},
                {"word":"  ","start":0.9,"end":0.9}]}"""
        )
        val w = Srt.wordsFrom(json)
        assertEquals(2, w.size)
        assertEquals("hi", w[0].text)
        assertEquals(0.9, w[1].end, 0.0001)
        assertEquals("hi there", Srt.cues(w)[0].text)
    }
}

class ProcTest {

    @Test
    fun fillersGoAndSentencesGetPunctuated() {
        assertEquals("So like send it tomorrow.", Proc.basic("um so like send it tomorrow"))
        assertEquals("Hello world.", Proc.basic("hello world"))
        assertFalse(Proc.basic("uh hi").contains("uh"))
    }

    @Test
    fun dictionaryIsCaseInsensitiveAndWordBounded() {
        val dict = listOf(Word("claude code", "Claude Code"), Word("n eight n", "n8n"))
        assertEquals("open Claude Code now", Proc.applyDict("open claude code now", dict))
        assertEquals("n8n works", Proc.applyDict("N eight N works", dict))
        assertEquals("claude coder stays", Proc.applyDict("claude coder stays", dict))
    }

    @Test
    fun snippetsExpandTheTrigger() {
        val snips = listOf(Snip("my booking link", "https://cal.com/x"))
        assertEquals("Here: https://cal.com/x", Proc.applySnips("Here: my booking link", snips))
    }

    @Test
    fun voiceCommandsBecomeTokensAndEnterFlag() {
        val (s, enter) = Proc.voiceCmds("Sounds good new line thanks press enter")
        assertTrue(enter)
        assertTrue(s.contains("[[NL]]"))
        assertFalse(s.contains("press enter"))
        assertEquals("a\nB", Proc.fixTokens("a[[NL]]b"))
        assertEquals("a\n\nB", Proc.fixTokens("a[[NP]]b"))
    }

    @Test
    fun trailingBreakIsPulledOut() {
        val (body, trail) = Proc.trailingBreak("Done [[NP]] ")
        assertEquals("Done", body.trim())
        assertEquals("\n\n", trail)
    }

    @Test
    fun smartCleanupIsOnlyNeededSometimes() {
        assertTrue(Proc.needsAi("coffee at 2 actually 3"))
        assertTrue(Proc.needsAi("one eggs two milk"))
        assertFalse(Proc.needsAi("send it tomorrow"))
    }
}
