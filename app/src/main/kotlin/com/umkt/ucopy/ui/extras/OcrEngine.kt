package com.umkt.ucopy.ui.extras

import android.content.Context
import android.net.Uri
import java.io.File

object OcrEngine {
    @Suppress("UNUSED_PARAMETER")
    suspend fun read(context: Context, uri: Uri, wanted: List<String>): OcrResult {
        File(context.applicationContext.filesDir, "tessdata").takeIf { it.exists() }?.deleteRecursively()
        return OcrOnnx.read(context, uri)
    }
}
