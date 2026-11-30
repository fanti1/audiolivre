package io.github.fanti1.audiolivre.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.fanti1.audiolivre.translate.ENGLISH
import io.github.fanti1.audiolivre.translate.PORTUGUESE
import io.github.fanti1.audiolivre.translate.canonicalLanguage
import io.github.fanti1.audiolivre.tts.VoiceModels
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.voiceSettingsDataStore by preferencesDataStore(name = "voice_settings")

data class VoiceSettings(
    val narratorVoice: String = VoiceModels.DEFAULT_NARRATOR.id,
    val maleCharacterVoice: String = VoiceModels.DEFAULT_MALE_CHARACTER.id,
    val femaleCharacterVoice: String = VoiceModels.DEFAULT_FEMALE_CHARACTER.id,
    val characterVoices: Boolean = true,
    // Multiplier over the calibrated audiobook pace; 1.0 = ~140 words per minute.
    val speed: Float = 1.0f,
    // The language books are heard in, as the reader set it; null follows the phone's language.
    val listenLanguage: String? = null,
    // The narrator picked for each language other than Portuguese (whose voices are the fields above).
    val languageVoices: Map<String, String> = emptyMap(),
) {
    // The language books are heard in: the reader's pick, else the phone's language when the app can speak it,
    // else English, the language most readers of a foreign book share.
    fun listenLanguage(device: Locale = Locale.getDefault()): String {
        listenLanguage?.let { return it }
        val spoken = VoiceModels.languages
        return canonicalLanguage(device.toLanguageTag()).takeIf { it in spoken }
            ?: if (ENGLISH in spoken) ENGLISH else PORTUGUESE
    }

    // The voice that reads a book in `language`, before characters are considered.
    fun narratorFor(language: String): String =
        if (language == "pt") narratorVoice
        else languageVoices[language] ?: VoiceModels.defaultFor(language)?.id ?: narratorVoice

    companion object {
        const val MIN_SPEED = 0.7f
        const val MAX_SPEED = 2.0f
        // The quick choices offered by the speed button in the reader's player.
        val SPEED_PRESETS = listOf(0.8f, 1.0f, 1.2f, 1.4f, 1.6f, 1.8f, 2.0f)
    }
}

class VoiceSettingsStore(private val context: Context) {

    val settings: Flow<VoiceSettings> = context.voiceSettingsDataStore.data.map { prefs ->
        VoiceSettings(
            narratorVoice = voice(prefs[NARRATOR_VOICE_KEY], migratedNarrator(prefs[LEGACY_NARRATOR_KEY])),
            maleCharacterVoice = voice(prefs[MALE_VOICE_KEY], VoiceModels.DEFAULT_MALE_CHARACTER.id),
            femaleCharacterVoice = voice(prefs[FEMALE_VOICE_KEY], VoiceModels.DEFAULT_FEMALE_CHARACTER.id),
            characterVoices = prefs[CHARACTERS_KEY] ?: true,
            speed = (prefs[SPEED_KEY] ?: 1.0f).coerceIn(VoiceSettings.MIN_SPEED, VoiceSettings.MAX_SPEED),
            listenLanguage = prefs[LISTEN_LANGUAGE_KEY]?.takeIf { it in VoiceModels.languages },
            languageVoices = decodeVoices(prefs[LANGUAGE_VOICES_KEY]),
        )
    }

    suspend fun setListenLanguage(language: String?) {
        context.voiceSettingsDataStore.edit {
            if (language == null) it.remove(LISTEN_LANGUAGE_KEY) else it[LISTEN_LANGUAGE_KEY] = language
        }
    }

    // Before 1.2 every book was heard in Portuguese whatever the phone's language. Someone updating keeps that
    // (they can change it in the voice settings); only a new install follows the phone.
    // Decided once, on the first start of 1.2 or later: a library filled afterwards is a new reader's.
    suspend fun keepPortugueseIfUpdating(hadBooks: suspend () -> Boolean) {
        if (context.voiceSettingsDataStore.data.first()[LANGUAGE_DECIDED_KEY] == true) return
        val updating = hadBooks()
        context.voiceSettingsDataStore.edit {
            if (updating && LISTEN_LANGUAGE_KEY !in it) it[LISTEN_LANGUAGE_KEY] = PORTUGUESE
            it[LANGUAGE_DECIDED_KEY] = true
        }
    }

    // Portuguese keeps its three roles; another language has one narrator.
    suspend fun setNarratorFor(language: String, id: String) {
        if (language == "pt") return setNarratorVoice(id)
        context.voiceSettingsDataStore.edit { prefs ->
            prefs[LANGUAGE_VOICES_KEY] = encodeVoices(decodeVoices(prefs[LANGUAGE_VOICES_KEY]) + (language to id))
        }
    }

    // "en=en-amy;es=es-davefx": short, readable in a support report, and no JSON for one small map.
    private fun decodeVoices(stored: String?): Map<String, String> =
        stored.orEmpty().split(';').mapNotNull { entry ->
            val language = entry.substringBefore('=', "")
            val id = entry.substringAfter('=', "")
            // A voice the app no longer offers, or one filed under the wrong language, is dropped.
            if (language.isEmpty() || VoiceModels.byId(id)?.language != language) null else language to id
        }.toMap()

    private fun encodeVoices(voices: Map<String, String>): String =
        voices.entries.sortedBy { it.key }.joinToString(";") { "${it.key}=${it.value}" }

    suspend fun setNarratorVoice(id: String) = edit(NARRATOR_VOICE_KEY, id)

    suspend fun setMaleCharacterVoice(id: String) = edit(MALE_VOICE_KEY, id)

    suspend fun setFemaleCharacterVoice(id: String) = edit(FEMALE_VOICE_KEY, id)

    suspend fun setCharacterVoices(value: Boolean) {
        context.voiceSettingsDataStore.edit { it[CHARACTERS_KEY] = value }
    }

    suspend fun setSpeed(value: Float) {
        context.voiceSettingsDataStore.edit { it[SPEED_KEY] = value }
    }

    private suspend fun edit(key: androidx.datastore.preferences.core.Preferences.Key<String>, id: String) {
        context.voiceSettingsDataStore.edit { it[key] = id }
    }

    // A voice the app no longer ships (or a typo in storage) must never leave the reader mute.
    private fun voice(stored: String?, fallback: String): String =
        stored?.takeIf { VoiceModels.byId(it) != null } ?: fallback

    // Before the Brazilian voices there were only two options, stored as MALE or FEMALE.
    private fun migratedNarrator(legacy: String?): String = when (legacy) {
        "FEMALE" -> VoiceModels.DEFAULT_FEMALE_CHARACTER.id
        else -> VoiceModels.DEFAULT_NARRATOR.id
    }

    private companion object {
        val NARRATOR_VOICE_KEY = stringPreferencesKey("narrator_voice")
        val MALE_VOICE_KEY = stringPreferencesKey("male_character_voice")
        val FEMALE_VOICE_KEY = stringPreferencesKey("female_character_voice")
        val LEGACY_NARRATOR_KEY = stringPreferencesKey("narrator")
        val CHARACTERS_KEY = booleanPreferencesKey("character_voices")
        val SPEED_KEY = floatPreferencesKey("speed")
        val LISTEN_LANGUAGE_KEY = stringPreferencesKey("listen_language")
        val LANGUAGE_VOICES_KEY = stringPreferencesKey("language_voices")
        val LANGUAGE_DECIDED_KEY = booleanPreferencesKey("listen_language_decided")
    }
}
