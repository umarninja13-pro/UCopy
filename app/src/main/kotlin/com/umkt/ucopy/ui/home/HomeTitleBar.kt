@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package com.umkt.ucopy.ui.home

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.umkt.ucopy.R

class TitleScroll internal constructor(private val behavior: TopAppBarScrollBehavior) {
    private val expander = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val state = behavior.state
            if (available.y <= 0f || state.heightOffset >= 0f) return Offset.Zero
            val before = state.heightOffset
            state.heightOffset = (before + available.y).coerceAtMost(0f)
            return Offset(0f, state.heightOffset - before)
        }
    }

    val modifier: Modifier
        get() = Modifier.nestedScroll(behavior.nestedScrollConnection).nestedScroll(expander)

    @Composable
    fun Bar(tab: HomeTab, actions: @Composable RowScope.() -> Unit) {
        val title = stringResource(
            when (tab) {
                HomeTab.NOTES -> R.string.tab_notes
                HomeTab.TASKS -> R.string.tab_tasks
                HomeTab.VAULT -> R.string.tab_vault
                HomeTab.LABELS -> R.string.tab_labels
                HomeTab.SETTINGS -> R.string.tab_settings
            }
        )
        val base = MaterialTheme.typography
        val slim = base.copy(
            displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Normal, fontSize = 34.sp, lineHeight = 42.sp),
            headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Normal, fontSize = 28.sp, lineHeight = 36.sp),
            headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Normal, fontSize = 26.sp, lineHeight = 34.sp),
            titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Normal)
        )
        MaterialTheme(colorScheme = MaterialTheme.colorScheme, shapes = MaterialTheme.shapes, typography = slim) {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                scrollBehavior = behavior
            )
        }
    }
}

@Composable
fun rememberTitleScroll(tab: HomeTab): TitleScroll {
    val behavior = key(tab) { TopAppBarDefaults.exitUntilCollapsedScrollBehavior() }
    return remember(behavior) { TitleScroll(behavior) }
}

@Composable
fun TitlePanel(hasContent: Boolean, content: @Composable () -> Unit) {
    if (hasContent) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            content()
        }
    } else {
        androidx.compose.foundation.layout.Column {
            content()
            com.umkt.ucopy.ui.common.TopCorners()
        }
    }
}
