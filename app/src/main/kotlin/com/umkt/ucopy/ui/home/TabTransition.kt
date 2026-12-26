package com.umkt.ucopy.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

@Composable
fun TabTransition(tab: HomeTab, content: @Composable () -> Unit) {
    val last = remember { mutableIntStateOf(tab.ordinal) }
    val direction = if (tab.ordinal >= last.intValue) 1f else -1f
    SideEffect { last.intValue = tab.ordinal }
    key(tab) {
        val dir = remember { direction }
        val progress = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            progress.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progress.value
                    alpha = p
                    translationX = (1f - p) * size.width * 0.2f * dir
                }
        ) {
            content()
        }
    }
}
