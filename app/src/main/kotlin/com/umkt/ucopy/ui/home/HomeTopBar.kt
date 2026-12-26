
package com.umkt.ucopy.ui.home

import androidx.compose.ui.res.stringResource
import com.umkt.ucopy.R

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.umkt.ucopy.ui.design.DesignMode
import com.umkt.ucopy.ui.design.LocalDesignConfig
import com.umkt.ucopy.ui.common.MultiSelectState
import com.umkt.ucopy.ui.common.ViewDensity
import com.umkt.ucopy.ui.state.UiState
import com.umkt.ucopy.ui.state.SortOption

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeTopBar(
    onMenuClick: () -> Unit,
    isSearchActive: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchClear: () -> Unit,
    onSearchToggle: () -> Unit,
    multiSelect: MultiSelectState,
    state: UiState,
    allSelected: Boolean,
    onSelectAll: () -> Unit,
    onShareSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onExportClick: () -> Unit,
    onCancelSelection: () -> Unit,
    onSortClick: () -> Unit,
    onViewToggle: () -> Unit,
    onViewLongClick: () -> Unit,
    sortOption: SortOption,
    itemCount: Int,
    currentViewDensity: ViewDensity
) {
    val design = LocalDesignConfig.current

    AnimatedContent(
        targetState = multiSelect.isActive,
        transitionSpec = {
            (androidx.compose.animation.slideInVertically(
                androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow)
            ) { -it / 2 } + fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 60))) togetherWith
                (androidx.compose.animation.slideOutVertically(
                    androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow)
                ) { -it / 2 } + fadeOut(androidx.compose.animation.core.tween(120)))
        },
        label = "topbar_animation"
    ) { isSelectionMode ->
        if (isSelectionMode) {
            // --- Selection Mode Top Bar ---
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.selected_count, multiSelect.selectedCount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onCancelSelection) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cancel_selection), tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
                actions = {
                    IconButton(onClick = onSelectAll, enabled = state.items.isNotEmpty()) {
                        Icon(
                            if (allSelected) Icons.Filled.CheckBox else Icons.Default.SelectAll,
                            contentDescription = stringResource(R.string.select_all),
                            tint = if (state.items.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                        )
                    }
                    IconButton(onClick = onShareSelected, enabled = multiSelect.selectedIds.isNotEmpty()) {
                        Icon(Icons.Default.Share, contentDescription = stringResource(R.string.share), tint = if (multiSelect.selectedIds.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f))
                    }
                    IconButton(onClick = onExportClick, enabled = multiSelect.selectedIds.isNotEmpty()) {
                        Icon(Icons.Default.CloudDownload, contentDescription = stringResource(R.string.export), tint = if (multiSelect.selectedIds.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f))
                    }
                    IconButton(onClick = onDeleteSelected, enabled = multiSelect.selectedIds.isNotEmpty()) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete), tint = if (multiSelect.selectedIds.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent
                )
            )
        } else {
            Spacer(modifier = Modifier.height(0.dp))
        }
    }
}


