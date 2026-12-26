package com.umkt.ucopy.ui.card

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PinBadge(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Box(modifier = modifier.size(30.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = size.minDimension
            val c = Offset(s / 2f, s / 2f)
            drawCircle(color, s / 3f, c)
            for (i in 0 until 8) {
                val a = i * Math.PI / 4
                drawCircle(
                    color,
                    s / 6f,
                    Offset(c.x + (s / 3f * cos(a)).toFloat(), c.y + (s / 3f * sin(a)).toFloat())
                )
            }
        }
        Icon(
            Icons.Default.PushPin,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(14.dp)
        )
    }
}
