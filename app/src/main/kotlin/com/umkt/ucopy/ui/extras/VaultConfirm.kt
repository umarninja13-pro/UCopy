package com.umkt.ucopy.ui.extras

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.umkt.ucopy.R
import com.umkt.ucopy.ui.state.ClipViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DeleteGuard {
    var sealed by mutableStateOf<List<String>?>(null)
    private var action: (() -> Unit)? = null

    fun run(viewModel: ClipViewModel, ids: Collection<String>, onAllowed: () -> Unit) {
        val locked = ids.mapNotNull { viewModel.findItem(it)?.content }.filter { Vault.isSealed(it) }
        if (locked.isEmpty() || Vault.sessionActive) {
            onAllowed()
        } else {
            action = onAllowed
            sealed = locked
        }
    }

    fun confirm() {
        val a = action
        clear()
        a?.invoke()
    }

    fun clear() {
        action = null
        sealed = null
    }
}

@Composable
fun rememberDeleteGuard(): DeleteGuard = remember { DeleteGuard() }

@Composable
fun DeleteGuardDialog(guard: DeleteGuard) {
    val locked = guard.sealed ?: return
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) guard.clear() },
        title = { Text(stringResource(R.string.vault_confirm_title)) },
        text = {
            PinField(
                value = pin,
                onChange = { pin = it; wrong = false },
                label = stringResource(R.string.vault_pin_hint),
                error = if (wrong) stringResource(R.string.vault_wrong_pin) else null
            )
        },
        confirmButton = {
            TextButton(
                enabled = pin.isNotEmpty() && !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        val ok = withContext(Dispatchers.Default) { locked.all { Vault.verify(it, pin) } }
                        busy = false
                        if (ok) guard.confirm() else wrong = true
                    }
                }
            ) { Text(stringResource(R.string.vault_confirm_action)) }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = { guard.clear() }) { Text(stringResource(R.string.vault_cancel)) }
        }
    )
}
