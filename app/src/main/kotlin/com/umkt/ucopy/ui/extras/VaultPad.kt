package com.umkt.ucopy.ui.extras

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.compose.ui.window.DialogProperties
import com.umkt.ucopy.R
import com.umkt.ucopy.ui.home.rememberBadgeShape

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VaultPad(
    title: String,
    hint: String,
    error: String?,
    busy: Boolean,
    resetKey: Int,
    onSubmit: (String) -> Unit,
    onClose: () -> Unit,
    onBio: (() -> Unit)? = null
) {
    var pin by remember { mutableStateOf("") }
    LaunchedEffect(resetKey) { pin = "" }
    Dialog(
        onDismissRequest = { if (!busy) onClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        ClearWindowBars()
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
                IconButton(
                    onClick = onClose,
                    enabled = !busy,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp).size(48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.vault_cancel))
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = MaterialShapes.Cookie12Sided.toShape(),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.size(80.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(text = title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = error ?: hint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.heightIn(min = 40.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    PinDots(pin.length)
                    Spacer(Modifier.height(24.dp))
                    PinKeys(
                        enabled = !busy,
                        onDigit = { pin += it },
                        onDelete = { pin = pin.dropLast(1) },
                        onBio = onBio
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { if (pin.isNotEmpty()) onSubmit(pin) },
                        enabled = pin.isNotEmpty() && !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    ) { Text(stringResource(R.string.vault_confirm_action)) }
                }
            }
        }
    }
}

@Composable
private fun PinDots(count: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        val total = maxOf(4, count)
        repeat(total) { index ->
            val filled = index < count
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(
                        if (filled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}

@Composable
private fun PinKeys(enabled: Boolean, onDigit: (String) -> Unit, onDelete: () -> Unit, onBio: (() -> Unit)?) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { digit -> PadKey(label = digit, enabled = enabled) { onDigit(digit) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (onBio != null) {
                PadKey(
                    icon = Icons.Default.Fingerprint,
                    description = stringResource(R.string.vault_bio_key),
                    enabled = enabled,
                    onClick = onBio
                )
            } else {
                Spacer(Modifier.size(72.dp))
            }
            PadKey(label = "0", enabled = enabled) { onDigit("0") }
            PadKey(
                icon = Icons.AutoMirrored.Filled.Backspace,
                description = stringResource(R.string.vault_key_delete),
                enabled = enabled,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun PadKey(
    label: String? = null,
    icon: ImageVector? = null,
    description: String = label.orEmpty(),
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = rememberBadgeShape(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.size(72.dp).semantics { contentDescription = description }
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (label != null) {
                Text(label, style = MaterialTheme.typography.headlineSmall)
            } else if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun ClearWindowBars() {
    val view = LocalView.current
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        window.setDimAmount(0f)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = light
        controller.isAppearanceLightNavigationBars = light
    }
}
