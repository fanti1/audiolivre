package io.github.fanti1.audiolivre.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.fanti1.audiolivre.R
import io.github.fanti1.audiolivre.translate.LanguageAnswer
import io.github.fanti1.audiolivre.translate.TranslationStep
import io.github.fanti1.audiolivre.translate.languageName
import io.github.fanti1.audiolivre.translate.translatedSuffix
import java.util.Locale

@Composable
internal fun TranslationScreen(step: TranslationStep, title: String, onCancel: () -> Unit, onLeave: () -> Unit) {
    when (step) {
        is TranslationStep.Ask -> AskTranslation(step, title, onCancel)
        is TranslationStep.Starting -> Progress(
            heading = stringResource(R.string.preparing_translation_title),
            body = stringResource(R.string.one_moment),
            percent = null,
            note = null,
            onCancel = onCancel,
            onLeave = onLeave,
        )
        is TranslationStep.Downloading -> Progress(
            heading = stringResource(R.string.downloading_translator_title),
            body = stringResource(R.string.downloading_translator_body, capitalized(languageName(step.language)), languageName(step.target)),
            percent = step.percent,
            note = null,
            onCancel = onCancel,
            onLeave = onLeave,
        )
        is TranslationStep.Translating -> Progress(
            heading = stringResource(R.string.translating_into, languageName(step.target)),
            body = stringResource(R.string.translating_body, languageName(step.language), languageName(step.target)),
            percent = step.percent,
            note = timeLeft(step.secondsLeft) +
                stringResource(R.string.translating_note),
            onCancel = onCancel,
            onLeave = onLeave,
        )
    }
}

@Composable
private fun AskTranslation(step: TranslationStep.Ask, title: String, onCancel: () -> Unit) {
    val res = LocalContext.current.resources
    var target by remember { mutableStateOf(step.target) }
    val sources = remember(target) { step.sources(target) }
    val known = step.detected != null && (step.detected in sources || step.detected in step.speakable)
    var choosingBook by remember { mutableStateOf(!known) }
    var choosingTarget by remember { mutableStateOf(false) }
    var bookLanguage by remember { mutableStateOf(if (known) step.detected else null) }
    val language = bookLanguage
    val canTranslate = language != null && (language == target || language in sources)
    val canHearOriginal = language != null && language in step.speakable
    // Translating is what the reader came for when it can be done; the original is the other choice.
    var original by remember(language, target) { mutableStateOf(!canTranslate && canHearOriginal) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            when {
                known -> stringResource(R.string.book_is_in, languageName(step.detected!!))
                step.detected != null -> stringResource(R.string.book_seems_in, languageName(step.detected))
                else -> stringResource(R.string.which_language)
            },
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        if (step.detected != null && !known) {
            Text(
                stringResource(R.string.language_unsupported),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (choosingBook) {
            val options = (sources + step.speakable + target).distinct().sortedBy { languageName(it) }
            LanguageList(options, language, { code -> if (code == target) res.getString(R.string.already_in_language, capitalized(languageName(code))) else capitalized(languageName(code)) }) {
                bookLanguage = it
            }
        }

        if (language != null && language != target) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(modifier = Modifier.selectableGroup()) {
                Choice(
                    selected = !original,
                    enabled = canTranslate,
                    title = stringResource(R.string.translate_into, languageName(target)),
                    detail = if (canTranslate) {
                        stringResource(R.string.translate_into_body, title + translatedSuffix(target))
                    } else {
                        stringResource(R.string.no_translator_between, languageName(language), languageName(target))
                    },
                ) { original = false }
                Choice(
                    selected = original,
                    enabled = canHearOriginal,
                    title = stringResource(R.string.hear_original, languageName(language)),
                    detail = if (canHearOriginal) stringResource(R.string.hear_original_body, languageName(language))
                    else stringResource(R.string.no_voice_for, languageName(language)),
                ) { original = true }
            }
            val mb = if (!original && canTranslate) step.downloadMb(language, target) else 0
            if (mb > 0) {
                Text(
                    stringResource(R.string.translator_download_first, languageName(language), languageName(target), mb),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        if (choosingTarget) {
            Text(stringResource(R.string.listen_in_which), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            LanguageList(step.targets, target, { capitalized(languageName(it)) }) {
                target = it
                choosingTarget = false
            }
        }

        val ready = language != null && (if (original) canHearOriginal else canTranslate || language == target)
        Button(
            onClick = {
                val chosen = language ?: return@Button
                step.answer.complete(LanguageAnswer(chosen, if (original || chosen == target) null else target))
            },
            enabled = ready,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            Text(
                when {
                    language == target || original -> stringResource(R.string.open_without_translating)
                    else -> stringResource(R.string.translate)
                },
            )
        }
        if (!choosingBook && step.detected != null) {
            TextButton(onClick = { choosingBook = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.not_language_choose, languageName(step.detected)))
            }
        }
        if (!choosingTarget && step.targets.size > 1) {
            TextButton(onClick = { choosingTarget = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.listen_other_language))
            }
        }
        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.cancel))
        }
    }
}

@Composable
private fun Choice(selected: Boolean, enabled: Boolean, title: String, detail: String, onSelect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, enabled = enabled, onClick = onSelect, role = Role.RadioButton)
            .padding(vertical = 6.dp),
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled, modifier = Modifier.padding(12.dp))
        Column(modifier = Modifier.padding(top = 10.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LanguageList(languages: List<String>, selected: String?, label: (String) -> String, onSelect: (String) -> Unit) {
    Column(modifier = Modifier.selectableGroup()) {
        languages.forEachIndexed { i, code ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(selected = code == selected, onClick = { onSelect(code) }, role = Role.RadioButton)
                    .padding(vertical = 4.dp),
            ) {
                RadioButton(selected = code == selected, onClick = null, modifier = Modifier.padding(12.dp))
                Text(label(code), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun Progress(heading: String, body: String, percent: Int?, note: String?, onCancel: () -> Unit, onLeave: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(heading, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (percent == null) {
            LinearProgressIndicator(modifier = Modifier.padding(top = 28.dp).fillMaxWidth())
        } else {
            LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.padding(top = 28.dp).fillMaxWidth())
            Text(
                stringResource(R.string.percent, percent),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 10.dp).announcedPercent(percent),
            )
        }
        if (note != null) {
            Text(
                note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
        Button(onClick = onLeave, modifier = Modifier.padding(top = 24.dp)) {
            Text(stringResource(R.string.continue_background))
        }
        TextButton(onClick = onCancel, modifier = Modifier.padding(top = 4.dp)) {
            Text(stringResource(R.string.cancel_translation))
        }
    }
}

@Composable
private fun timeLeft(seconds: Long?): String {
    if (seconds == null) return ""
    val minutes = (seconds + 30) / 60
    return when {
        minutes < 1 -> stringResource(R.string.time_left_under_minute)
        minutes == 1L -> stringResource(R.string.time_left_minute)
        minutes < 60 -> stringResource(R.string.time_left_minutes, minutes.toInt())
        else -> stringResource(R.string.time_left_hours, (minutes / 60).toInt(), (minutes % 60).toInt())
    }
}

private fun capitalized(text: String) = text.replaceFirstChar { it.titlecase(Locale.getDefault()) }
