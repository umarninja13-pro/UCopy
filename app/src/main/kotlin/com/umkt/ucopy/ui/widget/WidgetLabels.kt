package com.umkt.ucopy.ui.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.umkt.ucopy.R

@Composable
internal fun widgetOptionLabel(option: String): String {
    val id = when (option) {
        "LIGHT" -> R.string.widget_opt_light
        "DARK" -> R.string.widget_opt_dark
        "AMOLED" -> R.string.widget_opt_amoled
        "TRANSPARENT" -> R.string.widget_opt_transparent
        "SMALL" -> R.string.widget_opt_small
        "MEDIUM" -> R.string.widget_opt_medium
        "LARGE" -> R.string.widget_opt_large
        "EXTRA_LARGE" -> R.string.widget_opt_extra_large
        "DEFAULT" -> R.string.widget_opt_default
        "SERIF" -> R.string.widget_opt_serif
        "MONOSPACE" -> R.string.widget_opt_monospace
        "CURSIVE" -> R.string.widget_opt_cursive
        else -> null
    }
    return if (id != null) stringResource(id) else option.lowercase().replaceFirstChar { it.uppercase() }
}
