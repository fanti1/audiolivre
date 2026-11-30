package io.github.fanti1.audiolivre.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.fanti1.audiolivre.R
import io.github.fanti1.audiolivre.ui.theme.EbookTheme
import io.github.fanti1.audiolivre.ui.theme.enableEdgeToEdgeBars

// Without a language in the path, both sites answer in the reader's browser language.
private const val MOZILLA_PRIVACY = "https://www.mozilla.org/privacy/websites/"
private const val GITHUB_PRIVACY = "https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement"

// The privacy notice, written for the LGPD (Lei 13.709/2018). Every claim here is about what the code does:
// change the text when the app starts storing, sending or asking for something new, and the README with it.
class PrivacyActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdgeBars()
        super.onCreate(savedInstanceState)
        setContent {
            EbookTheme {
                InfoScaffold(title = stringResource(R.string.privacy_title), onBack = ::finish) {
                    PrivacyContent(onAppSettings = ::openAppSettings)
                }
            }
        }
    }

    private fun openAppSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        }
    }
}

@Composable
private fun ColumnScope.PrivacyContent(onAppSettings: () -> Unit) {
    val open = rememberLinkOpener()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.privacy_summary),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                stringResource(R.string.privacy_summary_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }

    PolicySection(stringResource(R.string.privacy_stored)) {
        Paragraph(stringResource(R.string.privacy_stored_intro))
        Bullet(stringResource(R.string.privacy_stored_1))
        Bullet(stringResource(R.string.privacy_stored_2))
        Bullet(stringResource(R.string.privacy_stored_3))
        Bullet(stringResource(R.string.privacy_stored_4))
        Bullet(stringResource(R.string.privacy_stored_5))
        Bullet(stringResource(R.string.privacy_stored_6))
        Paragraph(stringResource(R.string.privacy_stored_outro))
    }

    PolicySection(stringResource(R.string.privacy_internet)) {
        Paragraph(stringResource(R.string.privacy_internet_1))
        Paragraph(stringResource(R.string.privacy_internet_2))
    }

    PolicySection(stringResource(R.string.privacy_permissions)) {
        Bullet(stringResource(R.string.privacy_perm_1))
        Bullet(stringResource(R.string.privacy_perm_2))
        Bullet(stringResource(R.string.privacy_perm_3))
        Bullet(stringResource(R.string.privacy_perm_4))
        Paragraph(stringResource(R.string.privacy_perm_outro))
    }

    PolicySection(stringResource(R.string.privacy_rights)) {
        Paragraph(stringResource(R.string.privacy_rights_intro))
        Bullet(stringResource(R.string.privacy_rights_1))
        Bullet(stringResource(R.string.privacy_rights_2))
        Bullet(stringResource(R.string.privacy_rights_3))
        FilledTonalButton(onClick = onAppSettings, modifier = Modifier.padding(top = 4.dp)) {
            Text(stringResource(R.string.privacy_app_settings))
        }
    }

    InfoGroup(stringResource(R.string.privacy_questions)) {
        InfoRow(stringResource(R.string.manual_ask_github), stringResource(R.string.manual_ask_github_note), external = true) {
            open(AppLinks.ISSUES)
        }
        InfoDivider()
        InfoRow(stringResource(R.string.privacy_github), stringResource(R.string.privacy_github_note), external = true) {
            open(GITHUB_PRIVACY)
        }
        InfoDivider()
        InfoRow(stringResource(R.string.privacy_mozilla), stringResource(R.string.privacy_mozilla_note), external = true) {
            open(MOZILLA_PRIVACY)
        }
    }

    Text(
        stringResource(R.string.privacy_updated),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp),
    )
}

@Composable
internal fun PolicySection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
        content()
    }
}

@Composable
internal fun Paragraph(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun Bullet(text: String) {
    Row {
        Text("•", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
