package com.umkt.ucopy.ui.extras

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun VaultUnlockDialog(viewModel: ClipViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasMaster = remember { VaultMaster.exists(context) }
    val sealed = remember { viewModel.allNotes().filter { Vault.isSealed(it.content) }.map { it.id to it.content } }
    val creating = !hasMaster && sealed.isEmpty()
    val helper = remember { context.fragmentActivity()?.let { VaultBioHelper(it) } }
    val bioReady = remember { !creating && helper?.available() == true && VaultBio.enabled(context) }
    var first by remember { mutableStateOf<String?>(null) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var offer by remember { mutableStateOf<String?>(null) }
    val bioTitle = stringResource(R.string.vault_bio_prompt)
    val usePin = stringResource(R.string.vault_bio_use_pin)

    fun fail(res: Int) {
        errorRes = res
        tick++
    }

    fun finish(pin: String) {
        val canOffer = helper?.available() == true && !VaultBio.enabled(context) && !VaultBio.asked(context)
        if (canOffer) offer = pin else onDismiss()
    }

    suspend fun open(pin: String): Boolean {
        val outcome = withContext(Dispatchers.Default) {
            coroutineScope {
                val master = async { hasMaster && VaultMaster.check(context, pin) }
                val opened = sealed.map { (id, raw) ->
                    async { Vault.decryptWith(raw, pin)?.let { id to (raw to it) } }
                }.awaitAll().filterNotNull().toMap()
                opened to (master.await() || opened.isNotEmpty())
            }
        }
        if (!outcome.second) return false
        outcome.first.forEach { (id, value) -> Vault.putPreview(id, value.first, value.second) }
        Vault.startSession(pin)
        return true
    }

    fun bio() {
        helper?.show(
            title = bioTitle,
            negative = usePin,
            onSuccess = {
                val saved = VaultBio.load(context)
                if (saved == null) {
                    fail(R.string.vault_wrong_pin)
                } else {
                    busy = true
                    scope.launch {
                        val ok = open(saved)
                        busy = false
                        if (ok) onDismiss() else fail(R.string.vault_wrong_pin)
                    }
                }
            }
        )
    }

    LaunchedEffect(Unit) { if (bioReady) bio() }

    val pending = offer
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { VaultBio.markAsked(context); onDismiss() },
            title = { Text(stringResource(R.string.vault_bio_title)) },
            text = { Text(stringResource(R.string.vault_bio_hint)) },
            confirmButton = {
                TextButton(onClick = {
                    helper?.show(
                        title = bioTitle,
                        negative = usePin,
                        onSuccess = { VaultBio.save(context, pending); onDismiss() },
                        onError = { onDismiss() }
                    )
                }) { Text(stringResource(R.string.vault_bio_enable)) }
            },
            dismissButton = {
                TextButton(onClick = { VaultBio.markAsked(context); onDismiss() }) {
                    Text(stringResource(R.string.vault_bio_skip))
                }
            }
        )
        return
    }

    val confirming = creating && first != null
    VaultPad(
        title = stringResource(if (creating) R.string.vault_create_title else R.string.vault_master_title),
        hint = stringResource(
            when {
                confirming -> R.string.vault_pin_confirm
                creating -> R.string.vault_create_hint
                else -> R.string.vault_locked_hint
            }
        ),
        error = errorRes?.let { stringResource(it) },
        busy = busy,
        resetKey = tick,
        onClose = onDismiss,
        onBio = if (bioReady) ({ bio() }) else null,
        onSubmit = { pin ->
            errorRes = null
            when {
                creating && first == null -> {
                    if (pin.length < 4) fail(R.string.vault_pin_short) else { first = pin; tick++ }
                }
                creating -> {
                    if (pin != first) {
                        first = null
                        fail(R.string.vault_pin_mismatch)
                    } else {
                        busy = true
                        scope.launch {
                            withContext(Dispatchers.Default) { VaultMaster.set(context, pin) }
                            Vault.startSession(pin)
                            busy = false
                            finish(pin)
                        }
                    }
                }
                else -> {
                    busy = true
                    scope.launch {
                        val ok = open(pin)
                        busy = false
                        if (ok) finish(pin) else fail(R.string.vault_wrong_pin)
                    }
                }
            }
        }
    )
}
