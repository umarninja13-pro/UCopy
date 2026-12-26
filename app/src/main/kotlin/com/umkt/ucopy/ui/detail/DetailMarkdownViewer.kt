package com.umkt.ucopy.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.umkt.ucopy.ui.design.DesignMode
import com.umkt.ucopy.ui.design.LocalDesignConfig
import com.umkt.ucopy.ui.markdown.MarkdownTasks
import com.umkt.ucopy.ui.markdown.SelectableMarkdownView

@Composable
fun DetailMarkdownViewer(
    content: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kit: NoteModeKit? = null,
    onContentChange: (String) -> Unit = {}
) {
    if (kit == null) {
        SelectableMarkdownView(
            markdown = content,
            onTap = onClick,
            modifier = modifier
        )
        return
    }
    val latestContent by rememberUpdatedState(content)
    val latestChange by rememberUpdatedState(onContentChange)
    val design = LocalDesignConfig.current
    val fadeColor = if (design.mode == DesignMode.NOTEBOOKS) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.background
    }
    Box(modifier = modifier) {
        SelectableMarkdownView(
            markdown = content,
            onTap = onClick,
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            seek = kit.previewSeek,
            onRatio = { kit.previewRatio = it },
            nativeBar = false,
            initialScrollFraction = { kit.editFraction() },
            onScrollFraction = { kit.previewFraction = it },
            onTaskToggle = { index, total ->
                MarkdownTasks.toggle(latestContent, index, total)?.let { latestChange(it) }
            },
            findQuery = if (kit.findActive) kit.findQuery else "",
            findIndex = kit.findIndex,
            onFindCount = { kit.findCount = it },
            onSelectionActive = { kit.selectionActive = it }
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(32.dp)
                .background(Brush.verticalGradient(listOf(fadeColor.copy(alpha = 0f), fadeColor)))
        )
        ReadingProgressBar(
            progress = { kit.previewFraction },
            modifier = Modifier.align(Alignment.CenterEnd),
            ratio = { kit.previewRatio },
            onSeek = { kit.previewSeek = it },
            onSeekEnd = { kit.previewSeek = -1f }
        )
    }
}
