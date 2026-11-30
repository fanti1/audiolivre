package io.github.fanti1.audiolivre.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

// Books that arrive through "Open with" (a file manager, WhatsApp, an e-mail attachment). The app that sends one
// usually lends it only for as long as the receiving screen lives; the library keeps books for good, so such a
// book is kept as a copy in the app's own storage, served back to the app by its FileProvider. A file the sender
// lets the app keep reading (a document picked from the system's file browser) is used where it is, as the
// "Adicionar livro" button does.
object OpenedBooks {

    private const val DIR = "opened"

    private fun authority(context: Context) = "${context.packageName}.books"

    private fun dir(context: Context) = File(context.filesDir, DIR)

    // A URI the library can open again any time later: the original when it can be kept, else a copy.
    fun keep(context: Context, uri: Uri): Uri {
        val kept = runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }.isSuccess
        if (kept || uri.authority == authority(context)) return uri

        val name = safeName(displayName(context, uri) ?: uri.lastPathSegment ?: "book")
        val target = File(dir(context).apply { mkdirs() }, name)
        // The same file opened twice lands on the same copy, so the library has one entry with one position.
        val size = sizeOf(context, uri)
        if (!(target.isFile && size > 0 && target.length() == size)) {
            val temp = File(target.path + ".part")
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("unreadable $uri")
            input.use { source -> temp.outputStream().use { source.copyTo(it) } }
            if (!temp.renameTo(target)) {
                temp.delete()
                throw IOException("could not keep $name")
            }
        }
        return FileProvider.getUriForFile(context, authority(context), target)
    }

    // The copy behind a book removed from the library; the reader's own file is never touched.
    fun deleteCopy(context: Context, uri: Uri) {
        if (uri.authority != authority(context)) return
        val name = uri.lastPathSegment ?: return
        File(dir(context), safeName(name)).delete()
    }

    private fun displayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst() && !it.isNull(0)) it.getString(0) else null }
    }.getOrNull()

    private fun sizeOf(context: Context, uri: Uri): Long = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else 0L } ?: 0L
    }.getOrDefault(0L)

    // Keeps the name readable (it becomes the book's title) but never a path.
    private fun safeName(name: String): String =
        name.substringAfterLast('/').replace(Regex("""[\\:*?"<>|\u0000-\u001F]"""), "_").trim().trimStart('.').ifEmpty { "book" }
}
