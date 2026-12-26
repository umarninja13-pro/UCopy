@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.umkt.ucopy.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.umkt.ucopy.R
import com.umkt.ucopy.ui.extras.Vault
import com.umkt.ucopy.ui.extras.VaultUnlockDialog
import com.umkt.ucopy.ui.state.ClipViewModel

@Composable
private fun VaultHero(message: String, title: String? = null) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Surface(
            shape = MaterialShapes.Cookie12Sided.toShape(),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            modifier = Modifier.size(96.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun VaultTab(paddingValues: PaddingValues, isEmpty: Boolean, viewModel: ClipViewModel, list: @Composable () -> Unit) {
    if (!Vault.sessionActive) {
        var ask by remember { mutableStateOf(false) }
        val context = androidx.compose.ui.platform.LocalContext.current
        val setup = remember {
            !com.umkt.ucopy.ui.extras.VaultMaster.exists(context) &&
                viewModel.allNotes().none { Vault.isSealed(it.content) }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                VaultHero(
                    title = stringResource(if (setup) R.string.vault_setup_title else R.string.vault_locked_title),
                    message = stringResource(if (setup) R.string.vault_setup_hint else R.string.vault_locked_hint)
                )
                Button(
                    onClick = { ask = true },
                    modifier = Modifier.heightIn(min = 56.dp)
                ) {
                    Text(stringResource(if (setup) R.string.vault_setup_action else R.string.vault_unlock))
                }
            }
        }
        if (ask) {
            VaultUnlockDialog(viewModel = viewModel, onDismiss = { ask = false })
        }
    } else if (isEmpty) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            VaultHero(message = stringResource(R.string.vault_empty))
        }
    } else {
        list()
    }
}
