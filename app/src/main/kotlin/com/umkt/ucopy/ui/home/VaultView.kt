package com.umkt.ucopy.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.umkt.ucopy.ui.extras.Vault
import com.umkt.ucopy.ui.state.ClipViewModel
import com.umkt.ucopy.ui.state.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

@Composable
fun rememberVaultState(tab: HomeTab, state: UiState, viewModel: ClipViewModel): UiState {
    val active = tab == HomeTab.VAULT && Vault.sessionActive
    var version by remember { mutableStateOf(0) }

    LaunchedEffect(active, state.items) {
        val pin = Vault.sessionPinOrNull()
        if (!active || pin == null) return@LaunchedEffect
        val missing = state.items.mapNotNull { clip ->
            val raw = viewModel.findItem(clip.id)?.content ?: return@mapNotNull null
            if (Vault.isSealed(raw) && Vault.needsPreview(clip.id, raw)) clip.id to raw else null
        }
        if (missing.isEmpty()) return@LaunchedEffect
        withContext(Dispatchers.Default) {
            coroutineScope {
                missing.map { (id, raw) ->
                    async {
                        val text = Vault.decryptWith(raw, pin)
                        if (text != null) Vault.putPreview(id, raw, text) else Vault.markFailed(id, raw)
                    }
                }.awaitAll()
            }
        }
        version += 1
    }

    if (!active || version < 0) return state
    return state.copy(
        items = state.items.map { clip ->
            val raw = viewModel.findItem(clip.id)?.content
            val text = if (raw != null) Vault.preview(clip.id, raw) else null
            if (text != null) clip.copy(content = text) else clip
        }
    )
}
