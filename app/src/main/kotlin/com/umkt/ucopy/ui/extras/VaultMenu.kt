package com.umkt.ucopy.ui.extras

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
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
import com.umkt.ucopy.R
import com.umkt.ucopy.model.Clip
import com.umkt.ucopy.ui.home.HomeTab
import com.umkt.ucopy.ui.home.TabRequest
import com.umkt.ucopy.ui.state.ClipViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun VaultMenu(
    state: TextFieldState,
    item: Clip,
    title: String,
    viewModel: ClipViewModel?,
    onClose: () -> Unit,
    copilot: (() -> Unit)? = null
) {
    if (viewModel == null) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var showLock by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }

    Box {
        androidx.compose.material3.FilledTonalIconButton(onClick = { menu = true }, shape = com.umkt.ucopy.ui.home.rememberBadgeShape()) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            if (copilot != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ai_copilot)) },
                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                    onClick = {
                        menu = false
                        copilot()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.export)) },
                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                onClick = {
                    menu = false
                    showExport = true
                }
            )
            if (Vault.isOpen(item.id)) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.vault_remove_lock)) },
                    leadingIcon = { Icon(Icons.Default.LockOpen, contentDescription = null) },
                    onClick = {
                        menu = false
                        Vault.release(item.id)
                        viewModel.addOrUpdateItem(
                            title, state.text.toString(), item.id, item.category,
                            item.todoItems, false, false
                        )
                        Toast.makeText(context, R.string.vault_removed, Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.vault_lock_note)) },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    onClick = {
                        menu = false
                        if (item.id.isNotEmpty()) showLock = true
                        else Toast.makeText(context, R.string.vault_save_first, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }

    NoteExportHost(
        show = showExport,
        clipProvider = { item.copy(title = title, content = state.text.toString()) },
        onDismiss = { showExport = false }
    )

    if (showLock) {
        VaultPinPrompt(
            onDismiss = { showLock = false },
            onPin = { pin ->
                scope.launch {
                    val sealed = withContext(Dispatchers.Default) {
                        Vault.lock(item.id, state.text.toString(), pin)
                    }
                    viewModel.addOrUpdateItem(title, sealed, item.id, item.category, item.todoItems, false, false)
                    Vault.closeAll()
                    showLock = false
                    TabRequest.value = HomeTab.VAULT
                    Toast.makeText(context, R.string.vault_locked_done, Toast.LENGTH_LONG).show()
                    onClose()
                }
            }
        )
    }
}
