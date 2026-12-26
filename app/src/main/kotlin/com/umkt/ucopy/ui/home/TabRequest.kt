package com.umkt.ucopy.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object TabRequest {
    var value by mutableStateOf<HomeTab?>(null)
}
