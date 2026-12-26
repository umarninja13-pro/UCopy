@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.umkt.ucopy.ui.home

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.umkt.ucopy.R
import com.umkt.ucopy.data.UserPreferences

object BadgeShapePref {
    private const val KEY = "badge_shape"
    private const val DEFAULT = "cookie9"
    private var loaded = false

    var current by mutableStateOf(DEFAULT)
        private set

    fun load(context: Context) {
        if (loaded) return
        current = UserPreferences(context.applicationContext).getString(KEY, DEFAULT)
        loaded = true
    }

    fun set(context: Context, value: String) {
        UserPreferences(context.applicationContext).putString(KEY, value)
        current = value
        loaded = true
    }
}

internal val BadgeShapeKeys = listOf("cookie9", "cookie12", "clover", "sunny", "flower", "circle")

@Composable
fun badgeShapeFor(key: String): Shape = when (key) {
    "cookie12" -> MaterialShapes.Cookie12Sided.toShape()
    "clover" -> MaterialShapes.Clover4Leaf.toShape()
    "sunny" -> MaterialShapes.Sunny.toShape()
    "flower" -> MaterialShapes.Flower.toShape()
    "circle" -> CircleShape
    else -> MaterialShapes.Cookie9Sided.toShape()
}

@Composable
fun rememberBadgeShape(): Shape {
    BadgeShapePref.load(LocalContext.current)
    return badgeShapeFor(BadgeShapePref.current)
}

@Composable
private fun shapeName(key: String): String = stringResource(
    when (key) {
        "cookie12" -> R.string.shape_scallop
        "clover" -> R.string.shape_clover
        "sunny" -> R.string.shape_sunny
        "flower" -> R.string.shape_flower
        "circle" -> R.string.shape_circle
        else -> R.string.shape_cookie
    }
)

@Composable
fun BadgeShapeDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    BadgeShapePref.load(context)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_badge_shape)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                BadgeShapeKeys.chunked(3).forEach { rowKeys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        rowKeys.forEach { key ->
                            val selected = BadgeShapePref.current == key
                            val label = shapeName(key)
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.secondaryContainer,
                                        badgeShapeFor(key)
                                    )
                                    .semantics {
                                        contentDescription = label
                                        this.selected = selected
                                    }
                                    .clickable(role = Role.RadioButton) { BadgeShapePref.set(context, key) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    )
}
