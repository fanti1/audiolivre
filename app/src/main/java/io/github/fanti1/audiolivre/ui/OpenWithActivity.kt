package io.github.fanti1.audiolivre.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.app.TaskStackBuilder
import androidx.lifecycle.lifecycleScope
import io.github.fanti1.audiolivre.R
import io.github.fanti1.audiolivre.data.EventLog
import io.github.fanti1.audiolivre.data.LibraryStore
import io.github.fanti1.audiolivre.data.OpenedBooks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// "Open with Audiolivre", from a file manager, a download or an attachment, and what makes the app eligible as
// the default for books (see the intent filters in the manifest). The book joins the library as if added with the
// "Adicionar livro" button and opens in the reader; back from it lands on the library, not in the other app's
// task.
class OpenWithActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent?.data ?: (intent?.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri)
        if (uri == null) return finish()
        lifecycleScope.launch {
            runCatching {
                val book = withContext(Dispatchers.IO) { OpenedBooks.keep(applicationContext, uri) }
                val name = withContext(Dispatchers.IO) { displayName(applicationContext, book) }
                LibraryStore(applicationContext).addOrPromote(
                    book.toString(),
                    bookTitle(name ?: getString(R.string.book_default_title)),
                    withContext(Dispatchers.IO) { sizeOf(applicationContext, book) },
                )
                EventLog.record("livro aberto por outro app")
                TaskStackBuilder.create(this@OpenWithActivity)
                    .addNextIntent(Intent(this@OpenWithActivity, LibraryActivity::class.java))
                    .addNextIntent(ReaderActivity.intent(this@OpenWithActivity, book))
                    .startActivities()
            }.onFailure {
                EventLog.record("abrir com falhou: ${it.javaClass.simpleName}")
                Toast.makeText(this@OpenWithActivity, R.string.err_cannot_open_file, Toast.LENGTH_LONG).show()
            }
            finish()
        }
    }
}
