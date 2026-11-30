package io.github.fanti1.audiolivre.tts

import io.github.fanti1.audiolivre.translate.PORTUGUESE

// What the voice is given for a sentence, by the book's language. Portuguese has the full set of rules
// (PtBrNormalizer: numbers, dates, money, abbreviations, sounds, old spelling). Other languages get only what is
// true of any printed text: invisible characters, typographic quotes, footnote markers and spaced dashes.
// Numbers are left as digits, because each voice's espeak-ng reads them in its own language; qa/number_check.py
// measures that.
object SpeechText {

    fun prepare(text: String, language: String): String =
        if (language == PORTUGUESE) PtBrNormalizer.normalize(text) else Generic.normalize(text)

    internal object Generic {
        // French sets its guillemets off with spaces: « Oui ».
        private val GUILLEMET_OPEN = Regex("""«\s*""")
        private val GUILLEMET_CLOSE = Regex("""\s*»""")
        private val DOUBLE_QUOTES = Regex("[“”„‟«»「」『』]")
        private val SINGLE_QUOTES = Regex("[‘’‚‛´`]")
        private val FOOTNOTE = Regex("""(?<=\p{Ll}{3})\d{1,2}(?=[\s.,;:!?)"']|$)""")
        private val REFERENCE_MARKS = Regex("[*†‡]")
        private val SPACED_DASH = Regex("""\s+[—–]\s+""")
        private val EDGE_DASH = Regex("""^[—–]\s*|\s*[—–]$""")
        private val OPEN_PAREN = Regex("""\s*[(\[]\s*""")
        private val CLOSE_PAREN = Regex("""\s*[)\]]""")
        private val WHITESPACE = Regex("""\s+""")
        private val SPACE_BEFORE_PUNCTUATION = Regex("""\s+([,.;:!?…])""")
        private val COMMA_BEFORE_PUNCTUATION = Regex(""",(?=\s*[,.;:!?…])""")
        private val LEADING_PUNCTUATION = Regex("""^[\s,.;:]+""")

        fun normalize(text: String): String {
            var t = TextCleaner.clean(text)
            t = GUILLEMET_CLOSE.replace(GUILLEMET_OPEN.replace(t, "«"), "»")
            t = DOUBLE_QUOTES.replace(t, "\"")
            t = SINGLE_QUOTES.replace(t, "'")
            t = FOOTNOTE.replace(t, "")
            t = REFERENCE_MARKS.replace(t, "")
            // A spaced dash is a pause; a comma keeps it, where the dash itself is read badly or not at all.
            t = EDGE_DASH.replace(SPACED_DASH.replace(t, ", "), "")
            t = OPEN_PAREN.replace(t, ", ")
            t = CLOSE_PAREN.replace(t, ",")
            t = WHITESPACE.replace(t, " ")
            t = SPACE_BEFORE_PUNCTUATION.replace(t, "$1")
            t = COMMA_BEFORE_PUNCTUATION.replace(t, "")
            return LEADING_PUNCTUATION.replace(t, "").trim()
        }
    }
}
