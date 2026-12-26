package com.umkt.ucopy.ui.extras

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import com.umkt.ucopy.R
import com.umkt.ucopy.model.Clip
import com.umkt.ucopy.ui.state.ClipViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun insertText(state: TextFieldState, text: String, block: Boolean) {
    val current = state.text.toString()
    val start = state.selection.min.coerceIn(0, current.length)
    val end = state.selection.max.coerceIn(0, current.length)
    val lead = if (block && start > 0 && current[start - 1] != '\n') "\n" else ""
    val insert = lead + text + if (block) "\n" else ""
    state.edit {
        replace(start, end, insert)
        selection = TextRange(start + insert.length)
    }
}

fun applyTemplate(state: TextFieldState, body: String) {
    if (state.text.isBlank()) {
        state.edit {
            replace(0, length, body)
            placeCursorAtEnd()
        }
    } else {
        insertText(state, body, true)
    }
}

@Composable
fun NoteInsertMenu(
    state: TextFieldState,
    item: Clip,
    title: String,
    viewModel: ClipViewModel?,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    val scan = rememberOcrScan(state)
    val leave = rememberLeaveEditor()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val markdown = NoteImages.import(context, uri)
                if (markdown != null) {
                    insertText(state, markdown, true)
                } else {
                    Toast.makeText(context, R.string.insert_image_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val markdown = NoteFiles.import(context, uri)
                if (markdown != null) {
                    insertText(state, markdown, true)
                } else {
                    Toast.makeText(context, R.string.insert_file_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Box {
        IconButton(onClick = { menu = true }) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.insert_menu))
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.insert_image)) },
                leadingIcon = { Icon(Icons.Default.Image, contentDescription = null) },
                onClick = {
                    menu = false
                    leave()
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ocr_scan)) },
                leadingIcon = { Icon(Icons.Default.DocumentScanner, contentDescription = null) },
                onClick = {
                    menu = false
                    scan.pick()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.insert_file)) },
                leadingIcon = { Icon(Icons.Default.AttachFile, contentDescription = null) },
                onClick = {
                    menu = false
                    leave()
                    filePicker.launch(arrayOf("*/*"))
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.insert_note_link)) },
                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                onClick = { menu = false; showPicker = true }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.insert_template)) },
                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                onClick = { menu = false; showTemplates = true }
            )
        }
    }

    OcrBusy(scan)

    if (showTemplates) TemplateSheet(state = state, onDismiss = { showTemplates = false })

    if (showPicker && viewModel != null) {
        NotePicker(
            notes = remember { viewModel.allNotes().filter { it.id != item.id } },
            onPick = { clip ->
                insertText(state, NoteLinks.markdown(NoteLinks.label(clip), clip.id), false)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}
