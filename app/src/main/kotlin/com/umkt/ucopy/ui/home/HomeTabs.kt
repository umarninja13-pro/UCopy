package com.umkt.ucopy.ui.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.umkt.ucopy.R
import com.umkt.ucopy.ui.state.ClipViewModel
import com.umkt.ucopy.ui.state.UiState

enum class HomeTab(val filter: Int, val isList: Boolean) {
    NOTES(0, true),
    TASKS(1, true),
    VAULT(2, true),
    LABELS(0, false),
    SETTINGS(0, false)
}

private fun HomeTab.icon(): ImageVector = when (this) {
    HomeTab.NOTES -> Icons.Default.Home
    HomeTab.TASKS -> Icons.Default.CheckCircle
    HomeTab.VAULT -> Icons.Default.Lock
    HomeTab.LABELS -> Icons.AutoMirrored.Filled.Label
    HomeTab.SETTINGS -> Icons.Default.Settings
}

@Composable
private fun HomeTab.title(): String = stringResource(
    when (this) {
        HomeTab.NOTES -> R.string.tab_notes
        HomeTab.TASKS -> R.string.tab_tasks
        HomeTab.VAULT -> R.string.tab_vault
        HomeTab.LABELS -> R.string.tab_labels
        HomeTab.SETTINGS -> R.string.tab_settings
    }
)

@Composable
fun HomeBottomBar(current: HomeTab, onSelect: (HomeTab) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        HomeTab.values().forEach { tab ->
            val title = tab.title()
            NavigationBarItem(
                selected = current == tab,
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon(), contentDescription = null) },
                label = { Text(title, maxLines = 1) },
                alwaysShowLabel = true
            )
        }
    }
}

@Composable
fun HomeTabHost(
    tab: HomeTab,
    paddingValues: PaddingValues,
    state: UiState,
    categories: List<String>,
    viewModel: ClipViewModel,
    deletedItemsCount: Int,
    isClipboardListenerRunning: Boolean,
    onThemeClick: () -> Unit,
    onRecycleBinClick: () -> Unit,
    onAboutClick: () -> Unit,
    onListenerClick: () -> Unit,
    onBackupRestoreClick: () -> Unit,
    onImportClick: () -> Unit,
    onDesignClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onEditLabelsClick: () -> Unit,
    onCreateLabelClick: () -> Unit,
    onOpenNotes: () -> Unit,
    list: @Composable () -> Unit
) {
    when (tab) {
        HomeTab.SETTINGS -> SettingsScreen(
            paddingValues = paddingValues,
            deletedItemsCount = deletedItemsCount,
            isClipboardListenerRunning = isClipboardListenerRunning,
            onDesignClick = onDesignClick,
            onThemeClick = onThemeClick,
            onLanguageClick = onLanguageClick,
            onListenerClick = onListenerClick,
            onImportClick = onImportClick,
            onBackupRestoreClick = onBackupRestoreClick,
            onRecycleBinClick = onRecycleBinClick,
            onAboutClick = onAboutClick
        )
        HomeTab.LABELS -> LabelsTab(
            paddingValues = paddingValues,
            categories = categories,
            viewModel = viewModel,
            onCreateLabelClick = onCreateLabelClick,
            onEditLabelsClick = onEditLabelsClick,
            onOpenNotes = onOpenNotes
        )
        HomeTab.VAULT -> VaultTab(
            paddingValues = paddingValues,
            isEmpty = state.items.isEmpty() && state.searchQuery.isBlank(),
            viewModel = viewModel,
            list = list
        )
        else -> list()
    }
}
