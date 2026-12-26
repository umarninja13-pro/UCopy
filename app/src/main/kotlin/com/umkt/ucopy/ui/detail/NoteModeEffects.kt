package com.umkt.ucopy.ui.detail

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.umkt.ucopy.ui.markdown.PreviewCache
import com.umkt.ucopy.ui.markdown.warmMarkdownPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val WARM_MIN_CHARS = 1500
private const val WARM_DELAY_MS = 600L

@Composable
fun NoteModeEffects(kit: NoteModeKit, isEditing: Boolean, textNote: Boolean, content: String) {
    val context = LocalContext.current
    val linkColor = MaterialTheme.colorScheme.primary.toArgb()
    val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f).toArgb()

    LaunchedEffect(isEditing) {
        if (!textNote) return@LaunchedEffect
        if (isEditing) {
            val target = kit.previewFraction
            val startCounter = kit.layoutCounter
            withTimeoutOrNull(700L) {
                while (kit.layoutCounter == startCounter) delay(16L)
            }
            delay(80L)
            val max = kit.scrollState.maxValue
            if (target > 0f && max > 0) kit.scrollState.scrollTo((max * target).toInt())
        } else {
            kit.previewFraction = kit.editFraction()
        }
    }

    LaunchedEffect(kit.findActive, kit.findQuery, kit.navTick, isEditing) {
        if (!isEditing || !kit.findActive) return@LaunchedEffect
        val starts = withContext(Dispatchers.Default) { FindOps.indexAll(content, kit.findQuery) }
        kit.matchStarts = starts
        kit.findCount = starts.size
        if (starts.isEmpty()) {
            kit.findIndex = 0
            return@LaunchedEffect
        }
        if (kit.findIndex >= starts.size) kit.findIndex = 0
        val layout = kit.layout ?: return@LaunchedEffect
        val offset = starts[kit.findIndex].coerceIn(0, layout.layoutInput.text.length)
        val top = layout.getLineTop(layout.getLineForOffset(offset))
        val target = (top - kit.viewportPx / 3f).toInt().coerceIn(0, kit.scrollState.maxValue)
        kit.scrollState.animateScrollTo(target)
    }

    LaunchedEffect(content) {
        if (!isEditing || !kit.findActive || kit.findQuery.isEmpty()) return@LaunchedEffect
        delay(250L)
        val starts = withContext(Dispatchers.Default) { FindOps.indexAll(content, kit.findQuery) }
        kit.matchStarts = starts
        kit.findCount = starts.size
        if (kit.findIndex >= starts.size) kit.findIndex = 0
    }

    LaunchedEffect(content, linkColor) {
        if (!isEditing || !textNote || content.length < WARM_MIN_CHARS) return@LaunchedEffect
        delay(WARM_DELAY_MS)
        withContext(Dispatchers.Default) { warmMarkdownPreview(context, content, linkColor, highlightBg) }
    }

    DisposableEffect(Unit) {
        onDispose { PreviewCache.clear() }
    }
}
