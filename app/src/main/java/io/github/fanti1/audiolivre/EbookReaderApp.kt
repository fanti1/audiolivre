package io.github.fanti1.audiolivre

import android.app.Application
import io.github.fanti1.audiolivre.data.CrashLog
import io.github.fanti1.audiolivre.data.EventLog
import io.github.fanti1.audiolivre.data.LibraryStore
import io.github.fanti1.audiolivre.data.VoiceSettingsStore
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first

class EbookReaderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        EventLog.install(this)
        PDFBoxResourceLoader.init(applicationContext)
        // Settled before any screen asks which language to read in; two small DataStore reads, once.
        runBlocking {
            VoiceSettingsStore(this@EbookReaderApp).keepPortugueseIfUpdating {
                LibraryStore(this@EbookReaderApp).books.first().isNotEmpty()
            }
        }
    }
}
