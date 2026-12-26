package com.umkt.ucopy.ui.detail

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.collectLatest

@Composable
fun NoteEditorFrame(
    kit: NoteModeKit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        content()
        if (enabled) {
            if (kit.findActive && kit.matchStarts.isNotEmpty()) FindHighlights(kit)
            ReadingProgressBar(
                progress = { kit.editFraction() },
                modifier = Modifier.align(Alignment.CenterEnd),
                ratio = {
                    val viewport = kit.viewportPx.toFloat()
                    if (viewport > 0f) viewport / (viewport + kit.scrollState.maxValue) else 0f
                },
                onSeek = { fraction ->
                    val state = kit.scrollState
                    state.dispatchRawDelta(fraction * state.maxValue - state.value)
                }
            )
        }
    }
}

@Composable
private fun BoxScope.FindHighlights(kit: NoteModeKit) {
    val all = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.30f)
    val current = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
    Canvas(modifier = Modifier.matchParentSize()) {
        val layout = kit.layout ?: return@Canvas
        val starts = kit.matchStarts
        val length = kit.findQuery.length
        if (length == 0 || starts.isEmpty()) return@Canvas
        val scroll = kit.scrollState.value.toFloat()
        val textLength = layout.layoutInput.text.length
        val firstVisible = layout.getOffsetForPosition(Offset(0f, scroll))
        val lastVisible = layout.getOffsetForPosition(Offset(0f, scroll + size.height))
        val active = kit.findIndex % starts.size
        translate(left = 16.dp.toPx(), top = -scroll) {
            for (i in starts.indices) {
                val s = starts[i]
                if (s + length < firstVisible) continue
                if (s > lastVisible) break
                val e = (s + length).coerceAtMost(textLength)
                if (s >= e) continue
                drawPath(layout.getPathForRange(s, e), if (i == active) current else all)
            }
        }
    }
}

@Composable
fun ReadingProgressBar(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    ratio: () -> Float = { 0f },
    onSeek: ((Float) -> Unit)? = null,
    onSeekEnd: () -> Unit = {}
) {
    val color = MaterialTheme.colorScheme.primary
    var visible by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val alpha by animateFloatAsState(
        targetValue = if (visible || dragging) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "readingBarAlpha"
    )
    val thickness by animateDpAsState(
        targetValue = if (dragging) 10.dp else 5.dp,
        label = "readingBarWidth"
    )
    LaunchedEffect(Unit) {
        snapshotFlow { progress() }.drop(1).collectLatest {
            visible = true
            delay(1200L)
            visible = false
        }
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(32.dp)
    ) {
        if (alpha > 0.02f) {
            val density = LocalDensity.current
            val margin = with(density) { 8.dp.toPx() }
            val pad = with(density) { 12.dp.toPx() }
            val track = (constraints.maxHeight - 2 * margin).coerceAtLeast(1f)
            val share = ratio().coerceIn(0f, 1f)
            val thumb = if (share <= 0f) {
                with(density) { 56.dp.toPx() }
            } else {
                (share * track).coerceIn(with(density) { 40.dp.toPx() }, track * 0.7f).coerceAtMost(track)
            }
            val range = (track - thumb).coerceAtLeast(1f)
            val current = if (dragging) dragFraction else progress().coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(0, (margin + range * current - pad).roundToInt()) }
                    .width(32.dp)
                    .height(with(density) { (thumb + 2 * pad).toDp() })
                    .pointerInput(onSeek, range) {
                        if (onSeek == null) return@pointerInput
                        detectVerticalDragGestures(
                            onDragStart = {
                                dragFraction = progress().coerceIn(0f, 1f)
                                dragging = true
                            },
                            onDragEnd = {
                                dragging = false
                                onSeekEnd()
                            },
                            onDragCancel = {
                                dragging = false
                                onSeekEnd()
                            },
                            onVerticalDrag = { change, amount ->
                                change.consume()
                                dragFraction = (dragFraction + amount / range).coerceIn(0f, 1f)
                                onSeek(dragFraction)
                            }
                        )
                    }
                    .drawBehind {
                        val w = thickness.toPx()
                        drawRoundRect(
                            color = color.copy(alpha = 0.75f * alpha),
                            topLeft = Offset(size.width - w, pad),
                            size = Size(w, size.height - pad * 2),
                            cornerRadius = CornerRadius(w / 2f)
                        )
                    }
            )
        }
    }
}
