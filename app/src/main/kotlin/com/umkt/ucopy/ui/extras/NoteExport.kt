package com.umkt.ucopy.ui.extras

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.umkt.ucopy.model.Clip
import com.umkt.ucopy.ui.sheet.ExportBottomSheet
import com.umkt.ucopy.utils.ExportImportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NoteExportHost(show: Boolean, clipProvider: () -> Clip, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val provider = rememberUpdatedState(clipProvider)

    fun say(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun run(block: suspend () -> String) {
        scope.launch {
            val message = withContext(Dispatchers.IO) { block() }
            say(message)
        }
    }

    val json = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val clip = provider.value()
        uri?.let { run { ExportImportHelper.exportItems(context, it, listOf(clip)) } }
    }
    val txt = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val clip = provider.value()
        uri?.let { run { ExportImportHelper.exportToTxt(context, it, listOf(clip)) } }
    }
    val html = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/html")) { uri ->
        val clip = provider.value()
        uri?.let { run { ExportImportHelper.exportToHtml(context, it, listOf(clip)) } }
    }
    val md = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        val clip = provider.value()
        uri?.let { run { ExportImportHelper.exportToMarkdown(context, it, listOf(clip)) } }
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val clip = provider.value()
        uri?.let { run { ExportImportHelper.exportToCsv(context, it, listOf(clip)) } }
    }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val clip = provider.value()
        uri?.let { run { ExportImportHelper.exportToPdf(context, it, listOf(clip)) } }
    }
    val png = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val clip = provider.value()
        uri?.let { run { ExportImportHelper.exportToImage(context, it, listOf(clip)) } }
    }

    if (show) {
        ExportBottomSheet(
            onDismiss = onDismiss,
            onExport = { format ->
                onDismiss()
                val base = provider.value().title.ifBlank { "note" }
                    .replace(Regex("[^\\p{L}\\p{N} _-]"), "").trim().ifEmpty { "note" }.take(40)
                when (format) {
                    "JSON" -> json.launch("$base.json")
                    "TXT" -> txt.launch("$base.txt")
                    "HTML" -> html.launch("$base.html")
                    "PDF" -> pdf.launch("$base.pdf")
                    "MD" -> md.launch("$base.md")
                    "CSV" -> csv.launch("$base.csv")
                    "PNG" -> png.launch("$base.png")
                }
            }
        )
    }
}
