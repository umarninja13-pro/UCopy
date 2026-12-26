package com.umkt.ucopy.ui.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.umkt.ucopy.R

private enum class Tint { PRIMARY, SECONDARY, TERTIARY, NEUTRAL }

private class SettingsItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val tint: Tint,
    val onClick: () -> Unit
)

@Composable
fun SettingsScreen(
    paddingValues: PaddingValues,
    deletedItemsCount: Int,
    isClipboardListenerRunning: Boolean,
    onDesignClick: () -> Unit,
    onThemeClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onListenerClick: () -> Unit,
    onImportClick: () -> Unit,
    onBackupRestoreClick: () -> Unit,
    onRecycleBinClick: () -> Unit,
    onAboutClick: () -> Unit
) {
    var showShapes by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = paddingValues.calculateTopPadding())
            .verticalScroll(rememberScrollState())
            .padding(bottom = paddingValues.calculateBottomPadding() + 16.dp)
    ) {
        SettingsHero()
        SettingsGroup(
            stringResource(R.string.settings_appearance),
            listOf(
                SettingsItem(Icons.Default.Palette, stringResource(R.string.design), stringResource(R.string.settings_design_sub), Tint.PRIMARY, onDesignClick),
                SettingsItem(Icons.Default.Settings, stringResource(R.string.theme), stringResource(R.string.settings_theme_sub), Tint.SECONDARY, onThemeClick),
                SettingsItem(Icons.Default.Language, stringResource(R.string.language), stringResource(R.string.settings_language_sub), Tint.TERTIARY, onLanguageClick),
                SettingsItem(Icons.Default.Star, stringResource(R.string.settings_badge_shape), stringResource(R.string.settings_badge_shape_sub), Tint.PRIMARY) { showShapes = true }
            )
        )
        SettingsGroup(
            stringResource(R.string.settings_data),
            listOf(
                SettingsItem(
                    if (isClipboardListenerRunning) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                    stringResource(if (isClipboardListenerRunning) R.string.listener_on else R.string.listener_off),
                    stringResource(R.string.settings_listener_sub),
                    if (isClipboardListenerRunning) Tint.PRIMARY else Tint.NEUTRAL,
                    onListenerClick
                ),
                SettingsItem(Icons.Default.FileDownload, stringResource(R.string.import_drawer_label), stringResource(R.string.settings_import_sub), Tint.SECONDARY, onImportClick),
                SettingsItem(Icons.Default.Backup, stringResource(R.string.backup_restore), stringResource(R.string.settings_backup_sub), Tint.TERTIARY, onBackupRestoreClick),
                SettingsItem(Icons.Default.Delete, stringResource(R.string.recycle_bin_count, deletedItemsCount), stringResource(R.string.settings_recycle_sub), Tint.NEUTRAL, onRecycleBinClick)
            )
        )
        SettingsGroup(
            stringResource(R.string.settings_app),
            listOf(SettingsItem(Icons.Default.Info, stringResource(R.string.about), stringResource(R.string.settings_about_sub), Tint.SECONDARY, onAboutClick))
        )
    }
    if (showShapes) BadgeShapeDialog(onDismiss = { showShapes = false })
}

@Composable
private fun SettingsHero() {
    val scheme = MaterialTheme.colorScheme
    val shape = rememberBadgeShape()
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(64.dp).background(scheme.primary, shape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(28.dp))
            }
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = scheme.onPrimaryContainer
                )
                Text(
                    text = stringResource(R.string.settings_hero_sub),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, items: List<SettingsItem>) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 30.dp, end = 24.dp, top = 22.dp, bottom = 8.dp)
    )
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        items.forEachIndexed { index, item ->
            SettingsTile(item, first = index == 0, last = index == items.lastIndex)
        }
    }
}

@Composable
private fun SettingsTile(item: SettingsItem, first: Boolean, last: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val inner by animateDpAsState(
        targetValue = if (pressed) 24.dp else 6.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "tileCorner"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        label = "tileScale"
    )
    val outer: Dp = 24.dp
    val shape = RoundedCornerShape(
        topStart = if (first) outer else inner,
        topEnd = if (first) outer else inner,
        bottomStart = if (last) outer else inner,
        bottomEnd = if (last) outer else inner
    )
    val (holder, onHolder) = when (item.tint) {
        Tint.PRIMARY -> scheme.primaryContainer to scheme.onPrimaryContainer
        Tint.SECONDARY -> scheme.secondaryContainer to scheme.onSecondaryContainer
        Tint.TERTIARY -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        Tint.NEUTRAL -> scheme.surfaceContainerHighest to scheme.onSurfaceVariant
    }
    val badge = rememberBadgeShape()
    Surface(
        shape = shape,
        color = scheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .clickable(interactionSource = source, indication = LocalIndication.current, onClick = item.onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(48.dp).background(holder, badge),
                contentAlignment = Alignment.Center
            ) {
                Icon(item.icon, contentDescription = null, tint = onHolder, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = scheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
