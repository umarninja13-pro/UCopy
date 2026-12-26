package com.umkt.ucopy.ui.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.umkt.ucopy.R
import androidx.compose.ui.graphics.Color
import com.umkt.ucopy.model.Clip
import com.umkt.ucopy.ui.design.DesignMode
import com.umkt.ucopy.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailTopBar(
    item: Clip,
    isPinned: Boolean,
    themeMode: ThemeMode,
    designMode: DesignMode,
    showTodoMenu: Boolean,
    onShowTodoMenuChange: (Boolean) -> Unit,
    onBackClick: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onTagsClick: () -> Unit,
    onPinClick: () -> Unit,
    hasCheckedItems: Boolean,
    onUntickAll: () -> Unit,
    onDeleteTicked: () -> Unit,
    isEditing: Boolean,
    onToggleEdit: () -> Unit,
    showEditButton: Boolean = true,
    extraMenu: @Composable () -> Unit = {}
) {
    val barColor = if (themeMode == ThemeMode.AMOLED) Color.Black else MaterialTheme.colorScheme.surfaceContainer
    androidx.compose.foundation.layout.Column {
    TopAppBar(
        title = { },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
        },
        actions = {
            if (showEditButton) {
                IconButton(onClick = onToggleEdit) {
                    Icon(
                        if (isEditing) Icons.Default.Check else Icons.Default.Edit,
                        contentDescription = stringResource(if (isEditing) R.string.done else R.string.edit),
                        tint = if (isEditing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (item.isTodo) {
                Box {
                    IconButton(onClick = { onShowTodoMenuChange(true) }) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.more_options))
                    }
                    DropdownMenu(
                        expanded = showTodoMenu,
                        onDismissRequest = { onShowTodoMenuChange(false) }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.untick_all_items)) },
                            enabled = hasCheckedItems,
                            onClick = {
                                onShowTodoMenuChange(false)
                                onUntickAll()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete_ticked_items)) },
                            enabled = hasCheckedItems,
                            onClick = {
                                onShowTodoMenuChange(false)
                                onDeleteTicked()
                            }
                        )
                    }
                }
            }
            androidx.compose.material3.FilledTonalIconButton(onClick = onCopy, shape = com.umkt.ucopy.ui.home.rememberBadgeShape()) {
                Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.copy))
            }
            androidx.compose.material3.FilledTonalIconButton(onClick = onShare, shape = com.umkt.ucopy.ui.home.rememberBadgeShape()) {
                Icon(Icons.Default.Share, contentDescription = stringResource(R.string.share))
            }
            androidx.compose.material3.FilledTonalIconButton(onClick = onTagsClick, shape = com.umkt.ucopy.ui.home.rememberBadgeShape()) {
                Icon(
                    Icons.AutoMirrored.Outlined.Label,
                    contentDescription = stringResource(R.string.edit_label),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            androidx.compose.material3.FilledTonalIconButton(onClick = onPinClick, shape = com.umkt.ucopy.ui.home.rememberBadgeShape()) {
                Icon(
                    if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (isPinned) stringResource(R.string.unpin) else stringResource(R.string.pin),
                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            extraMenu()
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = barColor, scrolledContainerColor = barColor)
    )
    com.umkt.ucopy.ui.common.TopCorners(barColor)
    }
}