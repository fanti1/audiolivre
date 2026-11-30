package io.github.fanti1.audiolivre.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.fanti1.audiolivre.BuildConfig
import io.github.fanti1.audiolivre.R
import io.github.fanti1.audiolivre.data.SupportReport
import io.github.fanti1.audiolivre.ui.theme.EbookTheme
import io.github.fanti1.audiolivre.ui.theme.LiterataFamily
import io.github.fanti1.audiolivre.ui.theme.enableEdgeToEdgeBars
import kotlinx.coroutines.launch

internal object AppLinks {
    const val REPO = "https://github.com/fanti1/audiolivre"
    const val ISSUES = "$REPO/issues"
    const val RELEASES = "$REPO/releases"
    const val LICENSE = "$REPO/blob/main/LICENSE"
    const val AUTHOR = "https://github.com/fanti1"
}

// `license` is a name that needs no translating; `licenseText` one that does.
private class Credit(val name: String, val use: Int, val license: String, val url: String, val licenseText: Int? = null)

// The same projects as the README's credits table; keep the two in step.
private val CREDITS = listOf(
    Credit("sherpa-onnx", R.string.credit_sherpa, "Apache 2.0", "https://github.com/k2-fsa/sherpa-onnx"),
    Credit("ONNX Runtime", R.string.credit_onnx, "MIT", "https://github.com/microsoft/onnxruntime"),
    Credit("Piper", R.string.credit_piper, "", "https://huggingface.co/rhasspy/piper-voices", R.string.credit_piper_license),
    Credit("TTS-Portuguese Corpus", R.string.credit_edresson, "CC BY 4.0", "https://github.com/Edresson/TTS-Portuguese-Corpus"),
    Credit("eSpeak NG", R.string.credit_espeak, "GPL-3.0", "https://github.com/espeak-ng/espeak-ng"),
    Credit("Firefox Translations (Mozilla)", R.string.credit_firefox, "MPL 2.0", "https://github.com/mozilla/translations"),
    Credit("slimt", R.string.credit_slimt, "", "https://github.com/DavidVentura/slimt", R.string.credit_slimt_license),
    Credit("SentencePiece · ruy · cpuinfo", R.string.credit_sentencepiece, "Apache 2.0 · Apache 2.0 · BSD", "https://github.com/google/sentencepiece"),
    Credit("PdfBox-Android", R.string.credit_pdfbox, "Apache 2.0", "https://github.com/TomRoush/PdfBox-Android"),
    Credit("Apache Commons Compress", R.string.credit_unpack, "Apache 2.0", "https://commons.apache.org/proper/commons-compress/"),
    Credit("XZ for Java", R.string.credit_unpack, "", "https://tukaani.org/xz/java.html", R.string.credit_public_domain),
    Credit("Literata · Inter", R.string.credit_fonts, "SIL Open Font License 1.1", "https://github.com/googlefonts/literata"),
    Credit("Atkinson Hyperlegible", R.string.credit_atkinson, "SIL Open Font License 1.1", "https://www.brailleinstitute.org/freefont/"),
    Credit("OpenDyslexic", R.string.credit_dyslexic, "SIL Open Font License 1.1", "https://opendyslexic.org"),
    Credit("FLORES-200 (Meta)", R.string.credit_flores, "CC BY-SA 4.0", "https://github.com/facebookresearch/flores"),
    Credit("Jetpack Compose · AndroidX · Kotlin", R.string.credit_jetpack, "Apache 2.0", "https://developer.android.com/jetpack"),
)

class AboutActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdgeBars()
        super.onCreate(savedInstanceState)
        setContent {
            EbookTheme {
                InfoScaffold(title = stringResource(R.string.action_about), onBack = ::finish) {
                    AboutContent(
                        onManual = { startActivity(Intent(this@AboutActivity, ManualActivity::class.java)) },
                        onPrivacy = { startActivity(Intent(this@AboutActivity, PrivacyActivity::class.java)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.AboutContent(onManual: () -> Unit, onPrivacy: () -> Unit) {
    val open = rememberLinkOpener()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(16.dp))
        Text("Audiolivre", style = MaterialTheme.typography.headlineMedium, fontFamily = LiterataFamily)
        Text(
            stringResource(R.string.version, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.tagline), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.about_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }

    InfoGroup(stringResource(R.string.help)) {
        InfoRow(stringResource(R.string.how_to_use_app), stringResource(R.string.how_to_use_app_note), onClick = onManual)
        InfoDivider()
        InfoRow(stringResource(R.string.support_report), stringResource(R.string.support_report_note)) {
            scope.launch { report = SupportReport.build(context) }
        }
    }

    report?.let { text ->
        SupportReportDialog(
            report = text,
            onShare = { shareText(context, text) },
            onDismiss = { report = null },
        )
    }

    InfoGroup(stringResource(R.string.project)) {
        InfoRow(stringResource(R.string.source_code), "github.com/fanti1/audiolivre", external = true) { open(AppLinks.REPO) }
        InfoDivider()
        InfoRow(stringResource(R.string.report_problem), stringResource(R.string.report_problem_note), external = true) { open(AppLinks.ISSUES) }
        InfoDivider()
        InfoRow(stringResource(R.string.new_versions), stringResource(R.string.new_versions_note), external = true) { open(AppLinks.RELEASES) }
        InfoDivider()
        InfoRow(stringResource(R.string.made_by), "fanti1", external = true) { open(AppLinks.AUTHOR) }
    }

    InfoGroup(stringResource(R.string.privacy_title)) {
        InfoRow(stringResource(R.string.privacy_lgpd), stringResource(R.string.privacy_lgpd_note), onClick = onPrivacy)
    }

    InfoGroup(stringResource(R.string.license)) {
        Text(
            stringResource(R.string.license_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
        InfoDivider()
        InfoRow(stringResource(R.string.read_full_license), "GNU General Public License v3.0", external = true) { open(AppLinks.LICENSE) }
    }

    InfoGroup(stringResource(R.string.made_with)) {
        CREDITS.forEachIndexed { i, credit ->
            if (i > 0) InfoDivider()
            val license = credit.licenseText?.let { stringResource(it) } ?: credit.license
            InfoRow(credit.name, "${stringResource(credit.use)} · $license", external = true) { open(credit.url) }
        }
    }
}

// The scaffold shared by the About and Privacy screens: a back arrow, a title and a scrolling column.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InfoScaffold(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
internal fun InfoGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 12.dp).semantics { heading() },
    )
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(content = content)
    }
}

@Composable
internal fun InfoRow(title: String, subtitle: String? = null, external: Boolean = false, onClick: () -> Unit) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(12.dp))
            Icon(
                painterResource(if (external) R.drawable.ic_open_in_new else R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(if (external) 18.dp else 24.dp),
            )
        }
    }
}

@Composable
internal fun InfoDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
}

// A phone without a browser has nothing to open the link with; the tap then does nothing instead of crashing.
@Composable
internal fun rememberLinkOpener(): (String) -> Unit {
    val handler = LocalUriHandler.current
    return remember(handler) { { url: String -> runCatching { handler.openUri(url) } } }
}
