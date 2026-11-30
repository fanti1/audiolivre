package io.github.fanti1.audiolivre

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.fanti1.audiolivre.tts.ModelDownloader
import io.github.fanti1.audiolivre.tts.PiperEngine
import io.github.fanti1.audiolivre.tts.SpeechChunker
import io.github.fanti1.audiolivre.tts.SpeechText
import io.github.fanti1.audiolivre.tts.VoiceModels
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

// Every language's default voice, downloaded the way the reader screen does it, speaks a sentence of its own
// language. Then the voices take turns, Portuguese among them, several rounds: espeak-ng keeps one global state
// for all languages, and switching languages under it is what once crashed natively (performance-findings).
//
//   adb shell am instrument -w -e class io.github.fanti1.audiolivre.MultilingualVoiceTest \
//       -e languages en,es,de,ru,zh io.github.fanti1.audiolivre.test/androidx.test.runner.AndroidJUnitRunner
//
// Without -e languages it takes every language in the catalog (several GB of downloads the first time).
@RunWith(AndroidJUnit4::class)
class MultilingualVoiceTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val downloader = ModelDownloader(context).apply { ensureSharedData() }

    private val sentences = mapOf(
        "pt" to "Naquela noite, a cidade parecia diferente.",
        "en" to "It was 1984, and the clocks were striking thirteen.",
        "es" to "En un lugar de la Mancha vivía un hidalgo con 3 galgos.",
        "de" to "Als Gregor Samsa eines Morgens aus unruhigen Träumen erwachte.",
        "fr" to "Le 24 février 1815, la vigie de Notre-Dame signala le trois-mâts.",
        "it" to "C'era una volta un pezzo di legno.",
        "ru" to "Все счастливые семьи похожи друг на друга.",
        "zh" to "从前有一座山，山里有一座庙。",
    )

    private fun languages(): List<String> {
        val wanted = InstrumentationRegistry.getArguments().getString("languages")?.split(',')?.map { it.trim() }
        return (wanted ?: VoiceModels.languages.toList()).filter { VoiceModels.defaultFor(it) != null }
    }

    @Test
    fun everyLanguageSpeaksAndSwitchingLanguagesHolds() = runBlocking {
        val languages = languages()
        assumeTrue("no languages", languages.isNotEmpty())
        val engine = PiperEngine(downloader.voicesDir, downloader.sharedDataDir(), context.assets)
        val voices = languages.associateWith { VoiceModels.defaultFor(it)!! }
        for ((language, voice) in voices) {
            if (!voice.bundled) downloader.ensureDownloaded(voice)
            assertTrue("$language: ${voice.id} did not install", downloader.isDownloaded(voice))
        }

        repeat(3) { round ->
            for ((language, voice) in voices) {
                // Languages without a sentence here count instead, which also checks espeak-ng reads digits in that language.
                val text = sentences[language] ?: "1, 2, 3, 4, 5, 6, 7, 8, 9, 10."
                val pieces = SpeechChunker.split(SpeechText.prepare(text, language), language = language)
                val started = System.nanoTime()
                val audio = pieces.flatMap { engine.synthesize(it, voice.id, voice.id, speed = 0.7f).asList() }
                val seconds = audio.size.toFloat() / engine.sampleRate()
                Log.i(TAG, "round $round $language ${voice.id}: ${"%.1f".format(seconds)} s of speech in " +
                    "${(System.nanoTime() - started) / 1_000_000} ms")
                // A sentence of 5 to 12 words takes well over a second at the audiobook pace; less is a voice that
                // read nothing (espeak given the wrong language reads letters or skips).
                assertTrue("$language: only $seconds s", seconds > 1.2f)
                assertTrue("$language: silent", audio.any { abs(it) > 0.01f })
            }
        }
        engine.release()
    }

    private companion object {
        const val TAG = "MultilingualVoiceTest"
    }
}
