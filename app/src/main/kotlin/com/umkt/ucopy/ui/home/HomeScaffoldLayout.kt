
package com.umkt.ucopy.ui.home

import androidx.compose.ui.res.stringResource
import com.umkt.ucopy.R

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.umkt.ucopy.ui.fab.PasteSnackbarHost
import com.umkt.ucopy.model.Clip
import com.umkt.ucopy.ui.common.MultiSelectState
import com.umkt.ucopy.ui.common.ViewDensity
import com.umkt.ucopy.ui.fab.FloatingActionMenu
import com.umkt.ucopy.ui.state.ClipViewModel
import com.umkt.ucopy.ui.state.UiState
import com.umkt.ucopy.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun HomeScaffoldLayout(
    drawerState: DrawerState,
    scopeDrawer: CoroutineScope,
    viewModel: ClipViewModel,
    categories: List<String>,
    viewDensity: ViewDensity,
    state: UiState,
    isClipboardListenerRunning: Boolean,
    deletedItemsCount: Int,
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
    snackbarHostState: SnackbarHostState,
    multiSelect: MultiSelectState,
    isSearchActive: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchClear: () -> Unit,
    onSearchToggle: () -> Unit,
    allSelected: Boolean,
    onSelectAll: () -> Unit,
    onShareSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onExportClick: () -> Unit,
    onCancelSelection: () -> Unit,
    onSortClick: () -> Unit,
    onViewToggle: () -> Unit,
    onViewLongClick: () -> Unit,
    filteredCount: Int,
    themeMode: ThemeMode,
    onCategoryClick: (String?) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (Clip) -> Unit,
    onEdit: (Clip) -> Unit,
    onDelete: (String) -> Unit,
    onCardClick: (Clip) -> Unit,
    onPinToggle: (String) -> Unit,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    selectedItem: Clip?,
    onBlankNote: () -> Unit,
    onQuickNote: () -> Unit,
    onTodoList: () -> Unit,
    onPasteNote: () -> Unit = {},
    pasteHost: SnackbarHostState? = null
) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.NOTES) }
    val vaultLocked = tab == HomeTab.VAULT && !com.umkt.ucopy.ui.extras.Vault.sessionActive
    val shownState = rememberVaultState(tab, state, viewModel)
    val titleScroll = rememberTitleScroll(tab)
    val vaultBar = com.umkt.ucopy.ui.extras.rememberVaultBar(viewModel)
    val panelHasContent = false
    LaunchedEffect(tab) {
        viewModel.setTab(tab.filter)
    }
    BackHandler(enabled = tab != HomeTab.NOTES && selectedItem == null && !multiSelect.isActive && !isSearchActive) {
        tab = HomeTab.NOTES
    }
    val requestedTab = TabRequest.value
    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            tab = requestedTab
            TabRequest.value = null
        }
    }
    run {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = titleScroll.modifier,
                bottomBar = {
                    BottomSlide(!multiSelect.isActive) {
                        HomeBottomBar(tab) {
                            viewModel.setTab(it.filter)
                            tab = it
                        }
                    }
                },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.navigationBarsPadding()) },
                topBar = {
                    Column(modifier = androidx.compose.ui.Modifier.background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer)) {
                    TopCollapse(!multiSelect.isActive) {
                        titleScroll.Bar(tab) {
                            HomeBarActions(
                                tab = tab,
                                locked = vaultLocked,
                                filtered = state.selectedCategory != null,
                                density = viewDensity,
                                onClearFilter = { viewModel.setCategory(null) },
                                onSearch = onSearchToggle,
                                onView = onViewToggle,
                                onViewLong = onViewLongClick,
                                onSort = onSortClick,
                                onEditLabels = onEditLabelsClick,
                                onCreateLabel = onCreateLabelClick,
                                vault = vaultBar
                            )
                        }
                    }
                    TitlePanel(panelHasContent && !multiSelect.isActive) {
                    Column {
                    if (tab.isList && !vaultLocked) HomeTopBar(
                        onMenuClick = { viewModel.setCategory(null) },
                        isSearchActive = isSearchActive,
                        searchQuery = searchQuery,
                        onSearchQueryChange = onSearchQueryChange,
                        onSearchClear = onSearchClear,
                        onSearchToggle = onSearchToggle,
                        multiSelect = multiSelect,
                        state = state,
                        allSelected = allSelected,
                        onSelectAll = onSelectAll,
                        onShareSelected = onShareSelected,
                        onDeleteSelected = onDeleteSelected,
                        onExportClick = onExportClick,
                        onCancelSelection = onCancelSelection,
                        onSortClick = onSortClick,
                        onViewToggle = onViewToggle,
                        onViewLongClick = onViewLongClick,
                        sortOption = state.sortOption,
                        itemCount = filteredCount,
                        currentViewDensity = viewDensity
                    )
                    if (tab == HomeTab.TASKS && !multiSelect.isActive) TasksProgress(state)
                    }
                    }
                    }
                }
            ) { scaffoldPadding ->
                val paddingValues = if (panelHasContent && !multiSelect.isActive) scaffoldPadding else androidx.compose.foundation.layout.PaddingValues(
                    top = scaffoldPadding.calculateTopPadding() + androidx.compose.ui.unit.Dp(12f),
                    bottom = scaffoldPadding.calculateBottomPadding()
                )
                TabTransition(tab) {
                HomeTabHost(
                    tab = tab,
                    paddingValues = paddingValues,
                    state = state,
                    categories = categories,
                    viewModel = viewModel,
                    deletedItemsCount = deletedItemsCount,
                    isClipboardListenerRunning = isClipboardListenerRunning,
                    onThemeClick = onThemeClick,
                    onRecycleBinClick = onRecycleBinClick,
                    onAboutClick = onAboutClick,
                    onListenerClick = onListenerClick,
                    onBackupRestoreClick = onBackupRestoreClick,
                    onImportClick = onImportClick,
                    onDesignClick = onDesignClick,
                    onLanguageClick = onLanguageClick,
                    onEditLabelsClick = onEditLabelsClick,
                    onCreateLabelClick = onCreateLabelClick,
                    onOpenNotes = { tab = HomeTab.NOTES }
                ) {
                HomeContent(
                    paddingValues = paddingValues,
                    state = shownState,
                    viewDensity = viewDensity,
                    multiSelect = multiSelect,
                    themeMode = themeMode,
                    onCategoryClick = onCategoryClick,
                    onCopy = onCopy,
                    onShare = onShare,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    onCardClick = onCardClick,
                    onPinToggle = onPinToggle,
                    filteredCount = filteredCount,
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    showImport = tab == HomeTab.NOTES,
                    onImportClick = onImportClick
                )
                }
                }
            }

            vaultBar.dialogs()

            if (pasteHost != null) {
                PasteSnackbarHost(pasteHost, Modifier.align(Alignment.TopCenter))
            }

            FabPop(!multiSelect.isActive && selectedItem == null && tab.isList && !vaultLocked) {
                when (tab) {
                    HomeTab.TASKS -> Box(modifier = Modifier.navigationBarsPadding().padding(bottom = androidx.compose.ui.unit.Dp(80f))) {
                        TasksFab(onCreate = onTodoList)
                    }
                    HomeTab.VAULT -> Box(modifier = Modifier.navigationBarsPadding().padding(bottom = androidx.compose.ui.unit.Dp(80f))) {
                        VaultFab(onCreate = onBlankNote)
                    }
                    else -> FloatingActionMenu(
                        onBlankNote = onBlankNote,
                        onQuickNote = onQuickNote,
                        onTodoList = onTodoList,
                        onPaste = onPasteNote,
                        onImport = onImportClick,
                        showTodo = false,
                        bottomInset = androidx.compose.ui.unit.Dp(80f)
                    )
                }
            }
        }
    }
}

