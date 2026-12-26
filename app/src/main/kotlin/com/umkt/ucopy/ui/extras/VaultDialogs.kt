@file:Suppress("DEPRECATION")

package com.umkt.ucopy.ui.extras

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.umkt.ucopy.R
import com.umkt.ucopy.model.Clip
import com.umkt.ucopy.ui.state.ClipViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun vaultHidden(selected: Clip?, viewModel: ClipViewModel): Boolean {
    if (selected == null) return false
    val real = viewModel.findItem(selected.id) ?: selected
    if (!Vault.isSealed(real.content)) return false
    return !Vault.isOpen(real.id) || selected.content == Vault.MASK || Vault.isSealed(selected.content)
}

@Composable
fun VaultGate(selected: Clip?, viewModel: ClipViewModel, onResolved: (Clip?) -> Unit) {
    val scope = rememberCoroutineScope()
    val real = selected?.let { viewModel.findItem(it.id) ?: it }
    val sealed = real != null && Vault.isSealed(real.content)

    var retry by remember(real?.id) { mutableStateOf(0) }
    LaunchedEffect(selected?.id, selected?.content) {
        if (selected != null && real != null && sealed && Vault.isOpen(real.id) &&
            (selected.content == Vault.MASK || Vault.isSealed(selected.content))
        ) {
            val plain = Vault.peek(real.id, real.content)
            if (plain != null) onResolved(real.copy(content = plain)) else { Vault.drop(real.id); retry++ }
        }
    }
    var silentTried by remember(real?.id) { mutableStateOf(false) }
    LaunchedEffect(real?.id, sealed, retry) {
        if (selected != null && real != null && sealed && !Vault.isOpen(real.id)) {
            val plain = withContext(Dispatchers.Default) { Vault.trySession(real.id, real.content) }
            if (plain != null) onResolved(real.copy(content = plain))
            silentTried = true
        }
    }
    LaunchedEffect(selected == null) {
        if (selected == null) {
            delay(1500)
            Vault.closeAll()
        }
    }

    if (selected != null && real != null && sealed && !Vault.isOpen(real.id) && silentTried) {
        var busy by remember(real.id) { mutableStateOf(false) }
        var wrong by remember(real.id) { mutableStateOf(false) }
        var pin by remember(real.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { onResolved(null) },
            title = { Text(stringResource(R.string.vault_unlock_title)) },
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
                            val plain = withContext(Dispatchers.Default) { Vault.unlock(real.id, real.content, pin) }
                            busy = false
                            if (plain == null) wrong = true else onResolved(real.copy(content = plain))
                        }
                    }
                ) { Text(stringResource(R.string.vault_unlock)) }
            },
            dismissButton = {
                TextButton(onClick = { onResolved(null) }) { Text(stringResource(R.string.vault_cancel)) }
            }
        )
    }
}

@Composable
fun VaultLockDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val short = pin.isNotEmpty() && pin.length < 4
    val mismatch = again.isNotEmpty() && again != pin
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.vault_lock_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.vault_lock_warning),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                PinField(
                    value = pin,
                    onChange = { pin = it },
                    label = stringResource(R.string.vault_pin_hint),
                    error = if (short) stringResource(R.string.vault_pin_short) else null
                )
                PinField(
                    value = again,
                    onChange = { again = it },
                    label = stringResource(R.string.vault_pin_confirm),
                    error = if (mismatch) stringResource(R.string.vault_pin_mismatch) else null
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && pin.length >= 4 && pin == again,
                onClick = { busy = true; onConfirm(pin) }
            ) { Text(stringResource(R.string.vault_lock_confirm)) }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.vault_cancel)) }
        }
    )
}

@Composable
internal fun PinField(value: String, onChange: (String) -> Unit, label: String, error: String?) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        label = { Text(label) },
        isError = error != null,
        supportingText = { if (error != null) Text(error) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
    )
}
