package com.umkt.ucopy.ui.extras

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umkt.ucopy.R
import kotlinx.coroutines.launch

class OcrScan internal constructor(
    val busy: State<Boolean>,
    val pending: State<Uri?>,
    val pick: () -> Unit,
    val run: (List<String>) -> Unit,
    val cancel: () -> Unit
)

@Composable
fun rememberLeaveEditor(): () -> Unit {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    return remember(focus, keyboard) {
        {
            keyboard?.hide()
            focus.clearFocus(true)
        }
    }
}

@Composable
fun rememberOcrScan(state: TextFieldState): OcrScan {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val leave = rememberLeaveEditor()
    val busy = remember { mutableStateOf(false) }
    val pending = remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && !busy.value) pending.value = uri
    }
    return remember(picker, leave, state) {
        OcrScan(
            busy = busy,
            pending = pending,
            pick = {
                leave()
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            run = { langs ->
                val uri = pending.value
                pending.value = null
                if (uri != null && !busy.value) {
                    busy.value = true
                    scope.launch {
                        val result = OcrEngine.read(context, uri, langs)
                        busy.value = false
                        when (result) {
                            is OcrResult.Found -> insertText(state, result.text, true)
                            OcrResult.Missing -> toast(context, R.string.ocr_missing)
                            OcrResult.Empty -> toast(context, R.string.ocr_empty)
                            OcrResult.Failed -> toast(context, R.string.ocr_failed)
                        }
                    }
                }
            },
            cancel = { pending.value = null }
        )
    }
}

private fun toast(context: Context, res: Int) {
    Toast.makeText(context, res, Toast.LENGTH_LONG).show()
}

@Composable
private fun OcrLanguages(scan: OcrScan) {
    val uri = scan.pending.value ?: return
    LaunchedEffect(uri) { scan.run(emptyList()) }
}

@Composable
fun OcrBusy(scan: OcrScan) {
    OcrLanguages(scan)
    if (!scan.busy.value) return
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Row(
                modifier = Modifier.padding(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CircularProgressIndicator()
                Text(stringResource(R.string.ocr_working))
            }
        }
    }
}
