package io.github.fanti1.audiolivre.data

import android.content.Context
import androidx.annotation.StringRes
import java.io.IOException

// An error the reader is shown as it is, so it is worded for them and kept as a string resource: it reads in the
// phone's language. The code that throws it needs no Context (book formats are plain JVM code); the screen that
// shows it turns it into text.
open class UserFacingException(
    @StringRes val messageRes: Int,
    vararg val args: Any,
    cause: Throwable? = null,
) : IOException("user-facing error #$messageRes ${args.toList()}", cause) {
    fun text(context: Context): String = context.getString(messageRes, *args)
}

// What to tell the reader about an error: its own words when it has them, else the exception's message.
fun Throwable.readerMessage(context: Context): String? =
    (this as? UserFacingException)?.text(context) ?: message
