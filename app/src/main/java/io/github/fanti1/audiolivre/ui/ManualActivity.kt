package io.github.fanti1.audiolivre.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.fanti1.audiolivre.R
import io.github.fanti1.audiolivre.ui.theme.EbookTheme
import io.github.fanti1.audiolivre.ui.theme.enableEdgeToEdgeBars

// How to use the app, for whoever does not find their way on their own. Every step names a button or
// gesture the app really has: change the text when the screens change.
class ManualActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdgeBars()
        super.onCreate(savedInstanceState)
        setContent {
            EbookTheme {
                InfoScaffold(title = stringResource(R.string.action_manual), onBack = ::finish) {
                    ManualContent()
                }
            }
        }
    }
}

// Section title, then its bullets.
private val SECTIONS = listOf(
        R.string.manual_s1 to listOf(R.string.manual_s1_1, R.string.manual_s1_2, R.string.manual_s1_3, R.string.manual_s1_4, R.string.manual_s1_5),
        R.string.manual_s2 to listOf(R.string.manual_s2_1, R.string.manual_s2_2, R.string.manual_s2_3, R.string.manual_s2_4, R.string.manual_s2_5, R.string.manual_s2_6, R.string.manual_s2_7),
        R.string.manual_s3 to listOf(R.string.manual_s3_1, R.string.manual_s3_2, R.string.manual_s3_3, R.string.manual_s3_4, R.string.manual_s3_5, R.string.manual_s3_6),
        R.string.manual_s4 to listOf(R.string.manual_s4_1, R.string.manual_s4_2, R.string.manual_s4_3, R.string.manual_s4_4),
        R.string.manual_s5 to listOf(R.string.manual_s5_1, R.string.manual_s5_2, R.string.manual_s5_3, R.string.manual_s5_4),
        R.string.manual_s6 to listOf(R.string.manual_s6_1, R.string.manual_s6_2, R.string.manual_s6_3, R.string.manual_s6_4, R.string.manual_s6_5),
        R.string.manual_s7 to listOf(R.string.manual_s7_1, R.string.manual_s7_2, R.string.manual_s7_3),
        R.string.manual_s8 to listOf(R.string.manual_s8_1, R.string.manual_s8_2, R.string.manual_s8_3, R.string.manual_s8_4, R.string.manual_s8_5, R.string.manual_s8_6),
)

@Composable
private fun ColumnScope.ManualContent() {
    val open = rememberLinkOpener()

    Text(
        stringResource(R.string.manual_intro),
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(top = 8.dp),
    )

    val context = LocalContext.current
    InfoRow(stringResource(R.string.manual_tutorial), stringResource(R.string.manual_tutorial_note)) {
        context.startActivity(Intent(context, OnboardingActivity::class.java))
    }

    for ((title, bullets) in SECTIONS) {
        PolicySection(stringResource(title)) {
            for (bullet in bullets) Bullet(stringResource(bullet))
        }
    }

    InfoGroup(stringResource(R.string.manual_more_help)) {
        InfoRow(stringResource(R.string.manual_ask_github), stringResource(R.string.manual_ask_github_note), external = true) {
            open(AppLinks.ISSUES)
        }
    }
}
