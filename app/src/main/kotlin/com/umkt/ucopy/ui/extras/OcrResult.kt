package com.umkt.ucopy.ui.extras

sealed interface OcrResult {
    data class Found(val text: String) : OcrResult
    data object Missing : OcrResult
    data object Empty : OcrResult
    data object Failed : OcrResult
}
