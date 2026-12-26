package com.umkt.ucopy.ui.detail

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs

private const val DOMINANCE = 1.5f
private const val DEBOUNCE_MS = 150L

@Composable
fun Modifier.noteModeSwipe(
    kit: NoteModeKit,
    enabled: Boolean,
    isEditing: Boolean,
    onSwitch: (toEditing: Boolean) -> Unit
): Modifier {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val haptics = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val distancePx = with(density) { 72.dp.toPx() }
    val velocityPx = with(density) { 420.dp.toPx() }
    val flickPx = with(density) { 650.dp.toPx() }
    val slop = viewConfig.touchSlop
    val longPressMs = viewConfig.longPressTimeoutMillis
    val currentOnSwitch by rememberUpdatedState(onSwitch)

    return pointerInput(enabled, isEditing, direction) {
        if (!enabled) return@pointerInput
        var lastSwitch = 0L
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            var dx = 0f
            var dy = 0f
            var locked = false
            var rejected = false
            var fired = false
            while (!fired) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                if (event.changes.size > 1) rejected = true
                val delta = change.positionChange()
                dx += delta.x
                dy += delta.y
                tracker.addPosition(change.uptimeMillis, change.position)
                if (rejected) continue
                if (!locked) {
                    if (change.uptimeMillis - down.uptimeMillis > longPressMs && abs(dx) <= slop && abs(dy) <= slop) {
                        rejected = true
                        continue
                    }
                    if (abs(dy) > slop * 2 && abs(dy) > abs(dx) * 1.2f) {
                        rejected = true
                        continue
                    }
                    if (abs(dx) > slop && abs(dx) > abs(dy) * DOMINANCE) {
                        val selecting = if (isEditing) !kit.contentState.selection.collapsed else kit.selectionActive
                        if (selecting) {
                            rejected = true
                            continue
                        }
                        locked = true
                    } else {
                        continue
                    }
                }
                val rtl = direction == LayoutDirection.Rtl
                val signed = if (rtl) -dx else dx
                val vx = tracker.calculateVelocity().x.let { if (rtl) -it else it }
                val trigger = if (isEditing) {
                    abs(vx) >= flickPx && abs(signed) >= distancePx * 0.75f
                } else {
                    abs(signed) >= distancePx || (abs(vx) >= velocityPx && abs(signed) >= slop * 2)
                }
                if (!trigger) continue
                val toPreview = signed < 0
                val now = System.currentTimeMillis()
                if (toPreview == isEditing && now - lastSwitch >= DEBOUNCE_MS) {
                    lastSwitch = now
                    fired = true
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnSwitch(!toPreview)
                }
            }
        }
    }
}
