package io.github.fanti1.audiolivre.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SpeechTextTest {

    @Test
    fun `Portuguese goes through the full normalizer, unchanged`() {
        val corpus = File("../qa/stress_corpus.txt").takeIf { it.isFile } ?: File("qa/stress_corpus.txt")
        val lines = corpus.readLines().filter { it.isNotBlank() && !it.startsWith("#") }
        assertTrue(lines.size > 50)
        for (line in lines) assertEquals(line, PtBrNormalizer.normalize(line), SpeechText.prepare(line, "pt"))
    }

    @Test
    fun `other languages keep their numbers for the voice and lose only typography`() {
        assertEquals(
            "\"Well,\" she said, it was 1984, and the room, number 12, was cold.",
            SpeechText.prepare("“Well,” she said — it was 1984, and the room (number 12) was cold.", "en"),
        )
        assertEquals("Er kam um 3 Uhr.", SpeechText.prepare("Er kam um 3 Uhr.*", "de"))
        assertEquals("\"Oui\", dit-il.", SpeechText.prepare("« Oui », dit-il.", "fr"))
    }

    @Test
    fun `long sentences are cut where each language breathes`() {
        val english = "word ".repeat(70) + "and then the rest of it " + "word ".repeat(40)
        val pieces = SpeechChunker.split(english.trim(), language = "en")
        assertTrue(pieces.toString(), pieces.size == 2 && pieces[1].startsWith("and then"))

        // Chinese has no spaces: the cut comes after a full-width comma.
        val chinese = "我".repeat(300) + "，" + "你".repeat(300)
        val cut = SpeechChunker.split(chinese, language = "zh")
        assertEquals("我".repeat(300) + "，", cut[0])
    }
}
