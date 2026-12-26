@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.umkt.ucopy.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewCompact
import androidx.compose.material.icons.filled.ViewDay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.umkt.ucopy.R
import com.umkt.ucopy.ui.common.ViewDensity

@Composable
private fun BarBadge(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .padding(end = 8.dp)
            .size(48.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer, rememberBadgeShape())
            .combinedClickable(role = Role.Button, onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun RowScope.HomeBarActions(
    tab: HomeTab,
    locked: Boolean,
    filtered: Boolean,
    density: ViewDensity,
    onClearFilter: () -> Unit,
    onSearch: () -> Unit,
    onView: () -> Unit,
    onViewLong: () -> Unit,
    onSort: () -> Unit,
    onEditLabels: () -> Unit,
    onCreateLabel: () -> Unit,
    vault: com.umkt.ucopy.ui.extras.VaultBarState? = null
) {
    when {
        tab == HomeTab.LABELS -> {
            TextButton(onClick = onEditLabels) { Text(stringResource(R.string.edit)) }
            BarBadge(Icons.Default.Add, stringResource(R.string.create_new_label), onCreateLabel)
        }
        tab.isList && !locked -> {
            if (tab == HomeTab.VAULT && vault != null) {
                if (vault.showFingerprint) {
                    BarBadge(Icons.Default.Fingerprint, stringResource(R.string.vault_bio_key), vault.onFingerprint)
                }
                BarBadge(Icons.Default.Key, stringResource(R.string.vault_change_title), vault.onChangePin)
            }
            if (filtered) BarBadge(Icons.Default.Close, stringResource(R.string.clear_label_filter), onClearFilter)
            BarBadge(Icons.Default.Search, stringResource(R.string.search_hint), onSearch)
            BarBadge(
                when (density) {
                    ViewDensity.COMPACT -> Icons.Default.ViewCompact
                    ViewDensity.COMFORTABLE -> Icons.Default.ViewAgenda
                    ViewDensity.GRID -> Icons.Default.GridView
                    ViewDensity.DETAILED -> Icons.Default.ViewDay
                },
                stringResource(R.string.toggle_view),
                onView,
                onViewLong
            )
            BarBadge(Icons.Default.SwapVert, stringResource(R.string.sort), onSort)
        }
    }
}
