package com.umkt.ucopy.ui.detail

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextLayoutResult

@Stable
class NoteModeKit(
    val scrollState: ScrollState,
    val contentState: TextFieldState
) {
    var findActive by mutableStateOf(false)
    var findQuery by mutableStateOf("")
    var findIndex by mutableIntStateOf(0)
    var findCount by mutableIntStateOf(0)
    var matchStarts by mutableStateOf(IntArray(0))
    var navTick by mutableIntStateOf(0)
    var previewFraction by mutableFloatStateOf(0f)
    var previewSeek by mutableFloatStateOf(-1f)
    var previewRatio by mutableFloatStateOf(0f)

    var layout: TextLayoutResult? = null
    var layoutCounter: Int = 0
    var viewportPx: Int = 0
    var selectionActive: Boolean = false

    fun editFraction(): Float {
        val max = scrollState.maxValue
        return if (max > 0) (scrollState.value.toFloat() / max).coerceIn(0f, 1f) else 0f
    }

    fun openFind() {
        findActive = true
    }

    fun closeFind() {
        findActive = false
        findQuery = ""
        findIndex = 0
        findCount = 0
        matchStarts = IntArray(0)
        navTick++
    }

    fun setQuery(query: String) {
        findQuery = query
        findIndex = 0
        navTick++
    }

    fun next() {
        if (findCount > 0) {
            findIndex = (findIndex + 1) % findCount
            navTick++
        }
    }

    fun previous() {
        if (findCount > 0) {
            findIndex = (findIndex - 1 + findCount) % findCount
            navTick++
        }
    }
}

@Composable
fun rememberNoteModeKit(scrollState: ScrollState, contentState: TextFieldState): NoteModeKit =
    remember(scrollState, contentState) { NoteModeKit(scrollState, contentState) }
