package com.umkt.ucopy.ui.extras

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import com.umkt.ucopy.R
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NoteFiles {
    const val PREFIX = "ucopy-file://"
    private const val MAX_BYTES = 25L * 1024 * 1024
    private val SAFE = Regex("[A-Za-z0-9_.-]+")

    private fun dir(context: Context): File = File(context.filesDir, "attachments").apply { mkdirs() }

    suspend fun import(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var display = "file"
            var size = -1L
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) display = cursor.getString(nameIndex) ?: display
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
                }
            }
            if (size > MAX_BYTES) return@withContext null
            val ext = display.substringAfterLast('.', "").lowercase().filter { it.isLetterOrDigit() }.take(8)
            val stored = UUID.randomUUID().toString().replace("-", "").take(12) + if (ext.isNotEmpty()) ".$ext" else ""
            val target = File(dir(context), stored)
            var copied = 0L
            val input = resolver.openInputStream(uri) ?: return@withContext null
            input.use { source ->
                target.outputStream().use { sink ->
                    val buffer = ByteArray(16384)
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        copied += read
                        if (copied > MAX_BYTES) {
                            target.delete()
                            return@withContext null
                        }
                        sink.write(buffer, 0, read)
                    }
                }
            }
            val label = display.replace("[", "(").replace("]", ")").replace("\n", " ")
            "[" + label + "](" + PREFIX + stored + ")"
        } catch (e: Exception) {
            null
        }
    }

    fun open(context: Context, name: String) {
        if (!SAFE.matches(name) || name == "." || name == "..") return
        val file = File(dir(context), name)
        if (!file.isFile) {
            Toast.makeText(context, R.string.file_missing, Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, R.string.file_open_failed, Toast.LENGTH_SHORT).show()
        }
    }
}
