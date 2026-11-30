package io.github.fanti1.audiolivre.translate

import android.content.Context
import io.github.fanti1.audiolivre.R
import io.github.fanti1.audiolivre.book.BookDocument
import io.github.fanti1.audiolivre.data.EventLog
import io.github.fanti1.audiolivre.data.UserFacingException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// What the reader screen shows while a book is matched to a language it can be heard in.
sealed interface TranslationStep {
    // `detected` is the language the text looks like, or null when it could not tell; `target` the language the
    // reader listens in. `sources` gives the languages a book can be translated from into a target, `speakable`
    // the languages the app has a voice for (a book in one of them can also be heard as it is). `targets` are the
    // languages the reader may switch `target` to. `answer` gets the reader's choice, or null to give up.
    data class Ask(
        val detected: String?,
        val target: String,
        val sources: (target: String) -> List<String>,
        val speakable: Set<String>,
        val targets: List<String>,
        val downloadMb: (from: String, to: String) -> Int,
        val answer: CompletableDeferred<LanguageAnswer?>,
    ) : TranslationStep

    // Handed to the translation service; it reports Downloading and Translating from there.
    data object Starting : TranslationStep

    data class Downloading(val language: String, val percent: Int?, val target: String = PORTUGUESE) : TranslationStep

    data class Translating(
        val language: String,
        val done: Int,
        val total: Int,
        val secondsLeft: Long?,
        val target: String = PORTUGUESE,
    ) : TranslationStep {
        val percent: Int get() = (done.toLong() * 100 / total.coerceAtLeast(1)).toInt()
    }
}

// The book's language as the reader confirmed it, and the language to translate it into (null: hear it as it is).
data class LanguageAnswer(val bookLanguage: String, val translateTo: String?)

// What the reader chose for a book that may need translating.
sealed interface LanguageChoice {
    // Read as it is, in `language`: already in the reader's language, or the reader wants the original.
    data class Keep(val language: String) : LanguageChoice
    data object Cancel : LanguageChoice
    data class Translate(val from: String, val to: String) : LanguageChoice
}

private fun journalDir(context: Context) = File(context.filesDir, "translation/journal")

fun translationJournalFile(context: Context, bookKey: String) = File(journalDir(context), "$bookKey.jsonl")

// The languages a half-finished translation was started from and into, so reopening the book carries on
// without asking. Older versions wrote only the first line: they always translated into Portuguese.
private fun languageFile(context: Context, bookKey: String) = File(journalDir(context), "$bookKey.lang")

fun deleteTranslationJournal(context: Context, bookKey: String) {
    translationJournalFile(context, bookKey).delete()
    languageFile(context, bookKey).delete()
}

// The step between reading a file and reading it aloud: a book in a language other than the reader's is,
// with the reader's consent, translated (and the translation is what the app keeps) or heard as it is, in a
// voice of its own language. Choosing happens on the reader screen; the translation itself runs in
// TranslationService, so it goes on with the app closed.
class BookTranslationFlow(private val context: Context) {

    private val store = TranslationModelStore(context)

    // `target` is the reader's language; `speakable` the languages there is a voice for.
    suspend fun chooseLanguage(
        book: BookDocument,
        bookKey: String,
        target: String,
        speakable: Set<String>,
        declared: String?,
        onStep: (TranslationStep) -> Unit,
    ): LanguageChoice {
        val detected = LanguageDetector.detect(book.paragraphs.map { it.text }, declared)
        if (detected == target) return LanguageChoice.Keep(target)
        if (!SlimtTranslator.isAvailable) {
            // Without the engine there is nothing to offer; a book it could not place is read as it is.
            if (detected == null) return LanguageChoice.Keep(target)
            if (detected in speakable) return LanguageChoice.Keep(detected)
            throw UserFacingException(R.string.err_no_translator_in_app, languageName(detected))
        }
        // A translation already under way was confirmed before; it simply continues.
        val started = languageFile(context, bookKey).takeIf { it.isFile }?.readLines()?.map { it.trim() }
        val startedFrom = started?.getOrNull(0)?.takeIf { it.isNotEmpty() }
        if (startedFrom != null) {
            return LanguageChoice.Translate(startedFrom, started.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: PORTUGUESE)
        }

        val catalog = store.catalog()
        val translatable = catalog.targetLanguages()
        val targets = speakable.filter { it == target || it in translatable }.sortedBy { languageName(it) }
        val answer = CompletableDeferred<LanguageAnswer?>()
        onStep(
            TranslationStep.Ask(
                detected = detected,
                target = target,
                sources = { to -> catalog.sourceLanguages(to) },
                speakable = speakable,
                targets = targets,
                downloadMb = { from, to -> megabytes(store.missingBytes(catalog.route(from, to).orEmpty())) },
                answer = answer,
            ),
        )
        val chosen = answer.await() ?: return LanguageChoice.Cancel
        val to = chosen.translateTo
        return if (to == null || to == chosen.bookLanguage) LanguageChoice.Keep(chosen.bookLanguage)
        else LanguageChoice.Translate(chosen.bookLanguage, to)
    }

// Downloads what the route lacks and translates the whole book. Run by TranslationService.
    suspend fun translate(
        book: BookDocument,
        bookKey: String,
        language: String,
        target: String,
        onStep: (TranslationStep) -> Unit,
    ): BookDocument {
        val catalog = store.catalog()
        val route = catalog.route(language, target)
            ?: throw UserFacingException(R.string.err_no_route, languageName(language), languageName(target))
        journalDir(context).mkdirs()
        languageFile(context, bookKey).writeText("$language\n$target\n")

        if (store.missingBytes(route) > 0) {
            onStep(TranslationStep.Downloading(language, null, target))
            store.install(route) { onStep(TranslationStep.Downloading(language, it.percent, target)) }
        }

        val journal = TranslationJournal(translationJournalFile(context, bookKey))
        val routeId = route.joinToString("+") { "${it.id}@${it.version}" }
        val clock = Eta()
        val words = book.paragraphs.sumOf { it.text.count(Char::isWhitespace) + 1 }
        val started = System.currentTimeMillis()
        EventLog.record("tradução começou: $routeId, $words palavras")
        val translated = runCatching {
            withContext(Dispatchers.Default) {
                SlimtTranslator.open(store, route).use { translator ->
                    BookTranslator.translate(book, translator, routeId, target, journal) { done, total ->
                        onStep(TranslationStep.Translating(language, done, total, clock.secondsLeft(done, total), target))
                    }
                }
            }
        }.onFailure { EventLog.record("tradução parou: ${it.javaClass.simpleName}") }.getOrThrow()
        EventLog.record("tradução terminou em ${(System.currentTimeMillis() - started) / 1000} s")
        deleteTranslationJournal(context, bookKey)
        return translated
    }

    private fun megabytes(bytes: Long) = ((bytes + 999_999) / 1_000_000).toInt()

    // Time left at the pace of this session (a resumed translation starts its own count).
    private class Eta {
        private var startedAt = 0L
        private var startDone = 0

        fun secondsLeft(done: Int, total: Int): Long? {
            val now = System.currentTimeMillis()
            if (startedAt == 0L) {
                startedAt = now
                startDone = done
                return null
            }
            val elapsed = now - startedAt
            val progressed = done - startDone
            // The first seconds include loading the models; a guess from them would be far off.
            if (elapsed < 8_000 || progressed <= 0) return null
            return (total - done).toLong() * elapsed / progressed / 1000
        }
    }
}
