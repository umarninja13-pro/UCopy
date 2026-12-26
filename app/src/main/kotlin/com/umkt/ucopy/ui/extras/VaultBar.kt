package com.umkt.ucopy.ui.extras

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.umkt.ucopy.R
import com.umkt.ucopy.ui.state.ClipViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Stable
class VaultBarState(
    val showFingerprint: Boolean,
    val onFingerprint: () -> Unit,
    val onChangePin: () -> Unit,
    val dialogs: @Composable () -> Unit
)

@Composable
fun rememberVaultBar(viewModel: ClipViewModel): VaultBarState {
    val context = LocalContext.current
    val helper = remember { context.fragmentActivity()?.let { VaultBioHelper(it) } }
    var enabled by remember { mutableStateOf(VaultBio.enabled(context)) }
    var changing by remember { mutableStateOf(false) }
    val title = stringResource(R.string.vault_bio_prompt)
    val negative = stringResource(R.string.vault_bio_use_pin)
    val notEnrolled = stringResource(R.string.vault_bio_not_enrolled)
    val done = stringResource(R.string.vault_bio_enabled)
    val status = helper?.status() ?: BioStatus.UNSUPPORTED
    return VaultBarState(
        showFingerprint = Vault.sessionActive && !enabled && status != BioStatus.UNSUPPORTED,
        onFingerprint = {
            if (status == BioStatus.NOT_ENROLLED) {
                Toast.makeText(context, notEnrolled, Toast.LENGTH_LONG).show()
            } else {
                helper?.show(
                    title = title,
                    negative = negative,
                    onSuccess = {
                        val pin = Vault.sessionPinOrNull()
                        if (pin != null && VaultBio.save(context, pin)) {
                            enabled = true
                            Toast.makeText(context, done, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        },
        onChangePin = { changing = true },
        dialogs = {
            if (changing) {
                ChangePinDialog(viewModel) {
                    changing = false
                    enabled = VaultBio.enabled(context)
                }
            }
        }
    )
}

@Composable
private fun ChangePinDialog(viewModel: ClipViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notes = remember { viewModel.allNotes().filter { Vault.isSealed(it.content) } }
    var stage by remember { mutableIntStateOf(0) }
    var oldPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    val changed = stringResource(R.string.vault_pin_changed)

    fun fail(res: Int) {
        errorRes = res
        tick++
    }

    VaultPad(
        title = stringResource(R.string.vault_change_title),
        hint = stringResource(
            when (stage) {
                0 -> R.string.vault_change_old
                1 -> R.string.vault_change_new
                else -> R.string.vault_pin_confirm
            }
        ),
        error = errorRes?.let { stringResource(it) },
        busy = busy,
        resetKey = tick,
        onClose = onDone,
        onSubmit = { pin ->
            errorRes = null
            when (stage) {
                0 -> {
                    busy = true
                    scope.launch {
                        val ok = withContext(Dispatchers.Default) {
                            VaultMaster.check(context, pin) || notes.any { Vault.verify(it.content, pin) }
                        }
                        busy = false
                        if (ok) { oldPin = pin; stage = 1; tick++ } else fail(R.string.vault_wrong_pin)
                    }
                }
                1 -> if (pin.length < 4) fail(R.string.vault_pin_short) else { newPin = pin; stage = 2; tick++ }
                else -> if (pin != newPin) {
                    stage = 1
                    fail(R.string.vault_pin_mismatch)
                } else {
                    busy = true
                    scope.launch {
                        val sealed = withContext(Dispatchers.Default) {
                            val result = notes.mapNotNull { clip ->
                                Vault.decryptWith(clip.content, oldPin)?.let { plain ->
                                    Triple(clip, plain, Vault.lock(clip.id, plain, pin))
                                }
                            }
                            VaultMaster.set(context, pin)
                            result
                        }
                        sealed.forEach { (clip, plain, content) ->
                            viewModel.addOrUpdateItem(clip.title, content, clip.id, clip.category, clip.todoItems, false, false)
                            Vault.putPreview(clip.id, content, plain)
                        }
                        kotlinx.coroutines.delay(700)
                        Vault.closeAll()
                        Vault.startSession(pin)
                        if (VaultBio.enabled(context)) VaultBio.save(context, pin)
                        Toast.makeText(context, changed, Toast.LENGTH_SHORT).show()
                        busy = false
                        onDone()
                    }
                }
            }
        }
    )
}
