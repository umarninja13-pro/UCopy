@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.umkt.ucopy.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun TopCorners(color: Color = MaterialTheme.colorScheme.surfaceContainer) {
    val radius = 28.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.dp)
            .wrapContentHeight(align = Alignment.Top, unbounded = true)
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(radius)) {
            val r = radius.toPx()
            val left = Path().apply {
                moveTo(0f, 0f)
                lineTo(r, 0f)
                arcTo(Rect(0f, 0f, 2 * r, 2 * r), 270f, -90f, false)
                lineTo(0f, 0f)
                close()
            }
            val right = Path().apply {
                moveTo(size.width, 0f)
                lineTo(size.width - r, 0f)
                arcTo(Rect(size.width - 2 * r, 0f, size.width, 2 * r), 270f, 90f, false)
                lineTo(size.width, 0f)
                close()
            }
            drawPath(left, color)
            drawPath(right, color)
        }
    }
}

@Composable
fun ScreenBar(
    title: String,
    onBack: () -> Unit,
    backLabel: String,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Column {
        TopAppBar(
            title = { Text(text = title, fontWeight = FontWeight.Normal) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backLabel)
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        )
        TopCorners()
    }
}
