package com.umkt.ucopy.ui.fab

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umkt.ucopy.R
import com.umkt.ucopy.ui.common.pressScale
import com.umkt.ucopy.ui.design.LocalActionPreferences
import com.umkt.ucopy.ui.state.ClipViewModel
import com.umkt.ucopy.utils.PasteNote
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

private const val DOUBLE_TAP_MS = 2000L

private class PasteGuard {
    var text: String? = null
    var time: Long = 0L
}

@Composable
fun PasteButton(
    visible: Boolean,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    val animate = LocalActionPreferences.current.showListAnimations
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (animate) {
            fadeIn(tween(180, delayMillis = 120)) + scaleIn(
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                initialScale = 0.6f
            )
        } else EnterTransition.None,
        exit = if (animate) {
            fadeOut(tween(90)) + scaleOut(tween(90), targetScale = 0.6f)
        } else ExitTransition.None
    ) {
        FloatingActionButton(
            onClick = onClick,
            modifier = Modifier.size(52.dp).pressScale(0.9f),
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor
        ) {
            Icon(
                imageVector = Icons.Default.ContentPaste,
                contentDescription = stringResource(R.string.paste_note),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

class PasteUi(val onPaste: () -> Unit, val host: SnackbarHostState)

@Composable
fun PasteSnackbarHost(host: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(
        hostState = host,
        modifier = modifier.statusBarsPadding().padding(top = 64.dp, start = 16.dp, end = 16.dp)
    ) { data ->
        Snackbar(data, shape = RoundedCornerShape(16.dp))
    }
}

@Composable
fun rememberPasteAction(
    viewModel: ClipViewModel,
    scope: CoroutineScope
): PasteUi {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val guard = remember { PasteGuard() }
    val host = remember { SnackbarHostState() }
    return remember(viewModel, scope, context, haptic, host) {
        PasteUi(
            onPaste = {
                val text = PasteNote.read(context)
                if (text == null) {
                    showMessage(scope, host, context.getString(R.string.paste_empty))
                } else {
                    val now = SystemClock.elapsedRealtime()
                    val title = PasteNote.title(text).ifEmpty { context.getString(R.string.quick_clip_default_title) }
                    if (text == guard.text && now - guard.time < DOUBLE_TAP_MS) {
                        showMessage(scope, host, context.getString(R.string.paste_duplicate, title))
                    } else {
                        guard.text = text
                        guard.time = now
                        scope.launch {
                            val existing = withContext(Dispatchers.Default) {
                                PasteNote.findSame(viewModel.getAllItems(), text)
                            }
                            if (existing != null) {
                                val shown = existing.title.ifBlank { title }
                                showMessage(scope, host, context.getString(R.string.paste_duplicate, shown))
                            } else {
                                viewModel.addOrUpdateItem(title, text, showSnackbar = false)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showMessage(scope, host, context.getString(R.string.paste_saved, title))
                            }
                        }
                    }
                }
            },
            host = host
        )
    }
}

private fun showMessage(scope: CoroutineScope, host: SnackbarHostState, message: String) {
    scope.launch {
        host.currentSnackbarData?.dismiss()
        host.showSnackbar(message)
    }
}
