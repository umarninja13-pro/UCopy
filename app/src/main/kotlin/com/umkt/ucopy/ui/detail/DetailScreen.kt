package com.umkt.ucopy.ui.detail

import androidx.compose.ui.res.stringResource
import com.umkt.ucopy.R

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import android.content.Context
import android.content.ContextWrapper
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebView
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umkt.ucopy.model.Clip
import com.umkt.ucopy.model.Task
import com.umkt.ucopy.ui.design.DesignMode
import com.umkt.ucopy.ui.design.LocalDesignConfig
import com.umkt.ucopy.ui.theme.ThemeMode
import com.umkt.ucopy.utils.UndoRedoHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.umkt.ucopy.ui.state.ClipViewModel
import com.umkt.ucopy.ui.markdown.MarkdownText
import com.umkt.ucopy.ui.label.LabelDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    item: Clip,
    themeMode: ThemeMode,
    onDismiss: () -> Unit,
    onCopy: (text: String) -> Unit,
    onShare: (text: String) -> Unit,
    onEdit: (title: String, content: String, category: String?, todoItems: List<Task>) -> Unit,
    onAutoSave: (title: String, content: String, category: String?, todoItems: List<Task>) -> Unit = { t, c, cat, todos -> onEdit(t, c, cat, todos) },
    onDelete: () -> Unit,
    onPinToggle: () -> Unit,
    categories: List<String> = emptyList(),
    allTags: List<String> = emptyList(),
    initialEditing: Boolean = false,
    viewModel: ClipViewModel? = null,
    newId: String = ""
) {
    var title by remember { mutableStateOf(item.title) }
    var content by remember { mutableStateOf(item.content) }
    var selectedCategory by remember { mutableStateOf(item.category) }
    var isPinned by remember { mutableStateOf(item.isPinned) }
    var todoItems by remember { mutableStateOf(item.todoItems) }

    var isEditing by remember { mutableStateOf(initialEditing) }
    var showTagsDialog by remember { mutableStateOf(false) }
    var showCoPilot by remember { mutableStateOf(false) }
    var showTodoMenu by remember { mutableStateOf(false) }
    var focusTaskId by remember { mutableStateOf<String?>(null) }
    var isUndoRedoInProgress by remember { mutableStateOf(false) }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    var viewportHeight by remember { mutableStateOf(0) }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val density = LocalDensity.current
    val marginBottomPx = with(density) { 100.dp.toPx() }
    val marginTopPx = with(density) { 20.dp.toPx() }

    val undoRedoHelper = remember { UndoRedoHelper(content) }
    val canUndo by undoRedoHelper.canUndo.collectAsState()
    val canRedo by undoRedoHelper.canRedo.collectAsState()
    val currentText by undoRedoHelper.text.collectAsState()

    val contentState = remember { TextFieldState(currentText) }
    var titleFieldValue by remember { mutableStateOf(TextFieldValue(title, selection = TextRange(title.length))) }

    var showLargeContentWarning by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (item.isTodo && item.id.isEmpty() && todoItems.isEmpty()) {
            val newTask = Task(title = "")
            todoItems = listOf(newTask)
            focusTaskId = newTask.id
        }
    }

    var lastSaved by remember {
        mutableStateOf(
            listOf<Any?>(item.title, item.content, item.category, item.todoItems.filter { it.title.isNotBlank() })
        )
    }

    fun autoSaveNow() {
        val validTodos = todoItems.filter { it.title.isNotBlank() }
        if (title.isBlank() && content.isBlank() && validTodos.isEmpty()) return
        val cat = if (selectedCategory.isNullOrBlank()) null else selectedCategory
        val snapshot = listOf<Any?>(title, content, cat, validTodos)
        if (snapshot == lastSaved) return
        lastSaved = snapshot
        onAutoSave(title, content, cat, validTodos)
    }

    val latestAutoSave by rememberUpdatedState(newValue = { autoSaveNow() })

    LaunchedEffect(title, content, selectedCategory, todoItems) {
        delay(600)
        latestAutoSave()
    }

    val activityContext = LocalContext.current
    DisposableEffect(activityContext) {
        val owner = activityContext.findComponentActivity()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                latestAutoSave()
            }
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose {
            owner?.lifecycle?.removeObserver(observer)
            latestAutoSave()
        }
    }

    fun copyText(): String =
        if (item.isTodo) {
            todoItems.filter { it.title.isNotBlank() }
                .joinToString("\n") { (if (it.isCompleted) "\u2611 " else "\u2610 ") + it.title }
        } else content

    fun performSave() {
        val validTodoItems = todoItems.filter { it.title.isNotBlank() }
        if (title.isBlank() && content.isBlank() && validTodoItems.isEmpty()) {
            onDismiss()
            return
        }
        val finalCategory = if (selectedCategory.isNullOrBlank()) null else selectedCategory
        lastSaved = listOf<Any?>(title, content, finalCategory, validTodoItems)
        onEdit(title, content, finalCategory, validTodoItems)
        keyboardController?.hide()
        focusManager.clearFocus()
        onDismiss()
    }

    fun saveAndDismiss() {
        val acknowledged = viewModel?.isLargeNoteAcknowledged(item.id) ?: false
        val wordCount = if (content.length > 60000) content.trim().split(Regex("\\s+")).count { it.isNotEmpty() } else 0
        if (wordCount > 15000 && !acknowledged) {
            showLargeContentWarning = true
        } else {
            performSave()
        }
    }

    LargeNoteWarningDialog(
        show = showLargeContentWarning,
        onDismiss = { showLargeContentWarning = false },
        onConfirm = {
            showLargeContentWarning = false
            viewModel?.acknowledgeLargeNote(item.id)
            performSave()
        }
    )

    BackHandler {
        saveAndDismiss()
    }

    fun switchMode(toEditing: Boolean) {
        if (isEditing == toEditing) return
        if (isEditing) {
            val typed = contentState.text.toString()
            if (typed != content) {
                content = typed
                undoRedoHelper.setText(typed)
            }
            autoSaveNow()
        }
        isEditing = toEditing
    }

    fun toggleEditMode() {
        isEditing = !isEditing
    }

    fun togglePin() {
        isPinned = !isPinned
        onPinToggle()
    }

    LaunchedEffect(titleFieldValue) {
        if (isEditing) {
            title = titleFieldValue.text
        }
    }

    LaunchedEffect(isEditing) {
        if (isEditing) {
            undoRedoHelper.reset(content)
            titleFieldValue = TextFieldValue(title, selection = TextRange(title.length))
            contentState.edit {
                replace(0, length, content)
                selection = TextRange(content.length)
            }
        } else {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }

    LaunchedEffect(currentText) {
        if (isEditing && contentState.text.toString() != currentText) {
            val oldText = contentState.text.toString()
            val newText = currentText
            
            var start = 0
            while (start < oldText.length && start < newText.length && oldText[start] == newText[start]) {
                start++
            }
            var endOld = oldText.length
            var endNew = newText.length
            while (endOld > start && endNew > start && oldText[endOld - 1] == newText[endNew - 1]) {
                endOld--
                endNew--
            }
            
            val safeCursorIndex = endNew.coerceIn(0, newText.length)
            contentState.edit {
                replace(0, length, newText)
                selection = TextRange(safeCursorIndex)
            }
            content = newText
        }
    }

    LaunchedEffect(contentState) {
        snapshotFlow { contentState.text.toString() }.collect { text ->
            if (isEditing && text != content) {
                content = text
                undoRedoHelper.setText(text)
            }
        }
    }

    val layoutHolder = remember { arrayOfNulls<TextLayoutResult>(1) }
    val viewportHolder = remember { IntArray(1) }

    val design = LocalDesignConfig.current

    val titleTextStyle = TextStyle(
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = when (design.mode) {
            DesignMode.NOTEBOOKS -> 22.sp
            DesignMode.LIST -> 20.sp
            DesignMode.TASK -> 20.sp
            else -> 20.sp
        },
        fontWeight = FontWeight.Medium,
        lineHeight = 28.sp
    )

    val isHtmlContent = com.umkt.ucopy.utils.HtmlDoc.isPage(content)
    val textNote = !item.isTodo && !isHtmlContent
    com.umkt.ucopy.ui.editor.CoPilotSheet(
        show = showCoPilot,
        onDismiss = { showCoPilot = false },
        state = contentState,
        title = title,
        category = selectedCategory,
        existing = (categories + allTags).distinct(),
        onTitle = { title = it },
        onCategory = { selectedCategory = it }
    )

    val modeKit = rememberNoteModeKit(scrollState, contentState)
    NoteModeEffects(modeKit, isEditing, textNote, content)

    key(themeMode) {
        Scaffold(modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                DetailTopBar(
                    item = item,
                    isPinned = isPinned,
                    themeMode = themeMode,
                    designMode = design.mode,
                    showTodoMenu = showTodoMenu,
                    onShowTodoMenuChange = { showTodoMenu = it },
                    onBackClick = { saveAndDismiss() },
                    onCopy = { onCopy(copyText()) },
                    onShare = { onShare(copyText()) },
                    onTagsClick = { showTagsDialog = true },
                    onPinClick = { togglePin() },
                    hasCheckedItems = todoItems.any { it.isCompleted },
                    onUntickAll = {
                        todoItems = todoItems.map { it.copy(isCompleted = false) }
                        autoSaveNow()
                    },
                    onDeleteTicked = {
                        todoItems = todoItems.filter { !it.isCompleted }
                        autoSaveNow()
                    },
                    isEditing = isEditing,
                    showEditButton = item.isTodo,
                    extraMenu = {
                        if (textNote) {
                            com.umkt.ucopy.ui.extras.VaultMenu(
                                state = contentState,
                                item = if (item.id.isEmpty() && newId.isNotEmpty()) item.copy(id = newId) else item,
                                title = title,
                                viewModel = viewModel,
                                onClose = onDismiss,
                                copilot = { showCoPilot = true }
                            )
                        }
                    },
                    onToggleEdit = {
                        if (isEditing) autoSaveNow()
                        isEditing = !isEditing
                    }
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .then(if (isEditing || item.isTodo || isHtmlContent) Modifier.navigationBarsPadding() else Modifier)
                    .imePadding() // Fix for keyboard overlap
                    .background(
                        when (design.mode) {
                            DesignMode.NOTEBOOKS -> MaterialTheme.colorScheme.surface
                            DesignMode.LIST -> MaterialTheme.colorScheme.background
                            else -> MaterialTheme.colorScheme.background
                        }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(1f)
                        .background(
                            when (design.mode) {
                                DesignMode.NOTEBOOKS -> MaterialTheme.colorScheme.surface
                                else -> MaterialTheme.colorScheme.background
                            }
                        )
                ) {
                    DetailTitleSection(
                        isEditing = isEditing,
                        titleFieldValue = titleFieldValue,
                        onTitleChange = { titleFieldValue = it },
                        title = title,
                        designMode = design.mode,
                        titleTextStyle = titleTextStyle,
                        focusRequester = focusRequester,
                        onEditClick = { isEditing = true }
                    )
                }

                if (!item.isTodo) {
                    NoteModeBar(
                        kit = modeKit,
                        isEditing = isEditing,
                        onModeChange = { switchMode(it) },
                        showFind = textNote
                    )
                }
                if (item.isTodo) {
                    TodoChecklist(
                        todoItems = todoItems,
                        onUpdate = { 
                            todoItems = it
                            autoSaveNow()
                        },
                        isEditing = isEditing,
                        onEditRequest = { isEditing = true },
                        focusTaskId = focusTaskId,
                        onFocusHandled = { focusTaskId = null },
                        modifier = Modifier.weight(1f)
                    )
                } else if (isEditing) {
                    NoteEditorFrame(
                        kit = modeKit,
                        enabled = textNote,
                        modifier = Modifier
                            .weight(1f)
                            .noteModeSwipe(modeKit, textNote, isEditing) { switchMode(it) }
                    ) {
                        DetailContentEditor(
                            state = contentState,
                            scrollState = scrollState,
                            focusRequester = focusRequester,
                            content = content,
                            onTextLayout = {
                                layoutHolder[0] = it
                                modeKit.layout = it
                                modeKit.layoutCounter++
                            },
                            onViewportHeight = {
                                viewportHolder[0] = it
                                modeKit.viewportPx = it
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    if (com.umkt.ucopy.utils.HtmlDoc.isPage(content)) {
                        DetailHtmlViewer(
                            content = content,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .background(MaterialTheme.colorScheme.background)
                        )
                    } else {
                        DetailMarkdownViewer(
                            content = content,
                            onClick = { if (!textNote) isEditing = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .noteModeSwipe(modeKit, textNote, isEditing) { switchMode(it) },
                            kit = modeKit,
                            onContentChange = { content = it }
                        )
                    }
                }

                if (isEditing && textNote) {
                    MarkdownToolbar(
                        state = contentState,
                        extras = {
                            com.umkt.ucopy.ui.extras.NoteInsertMenu(
                                state = contentState,
                                item = item,
                                title = title,
                                viewModel = viewModel,
                                onClose = onDismiss
                            )
                        }
                    )
                }
                if (isEditing) {
                    DetailUndoRedoBar(
                        canUndo = canUndo,
                        canRedo = canRedo,
                        onUndo = {
                            isUndoRedoInProgress = true
                            undoRedoHelper.undo()
                            coroutineScope.launch {
                                delay(150)
                                isUndoRedoInProgress = false
                            }
                        },
                        onRedo = {
                            isUndoRedoInProgress = true
                            undoRedoHelper.redo()
                            coroutineScope.launch {
                                delay(150)
                                isUndoRedoInProgress = false
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showTagsDialog) {
        LabelDialog(
            category = selectedCategory,
            categories = categories,
            onCategoryChange = { selectedCategory = it },
            onCreateLabel = { newLabel -> viewModel?.addLabel(newLabel) },
            onDismiss = { showTagsDialog = false }
        )
    }
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}
