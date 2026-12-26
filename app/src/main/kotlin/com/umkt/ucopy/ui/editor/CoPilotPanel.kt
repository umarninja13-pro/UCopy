package com.umkt.ucopy.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umkt.ucopy.R
import com.umkt.ucopy.ui.home.rememberBadgeShape
import com.umkt.ucopy.utils.CoPilot
import com.umkt.ucopy.utils.CoPilotResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoPilotPanel(
    content: String,
    title: String,
    labels: List<String>,
    existing: List<String>,
    onTitle: (String) -> Unit,
    onLabel: (String) -> Unit,
    onContent: (String) -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null
) {
    var result by remember { mutableStateOf<CoPilotResult?>(null) }
    var busy by remember { mutableStateOf(false) }
    var summary by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(content, existing) {
        if (content.trim().length < 12) {
            result = null
            busy = false
        } else {
            busy = true
            delay(450)
            result = withContext(Dispatchers.Default) { CoPilot.analyze(content, existing) }
            busy = false
        }
    }

    val titleChip = result?.title?.takeIf { it.isNotBlank() && it != title }
    val labelChips = result?.labels.orEmpty().filter { suggestion -> labels.none { it.equals(suggestion, true) } }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = rememberBadgeShape(),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ai_copilot), style = MaterialTheme.typography.titleMedium)
                    val info = result
                    Text(
                        text = when {
                            busy -> stringResource(R.string.analyzing_note)
                            info != null -> stringResource(R.string.copilot_stats, info.words, info.minutes)
                            else -> stringResource(R.string.ai_placeholder)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onClose != null) {
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                    }
                }
            }
            if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))

            if (titleChip != null || labelChips.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (titleChip != null) {
                        SuggestionChip(
                            onClick = { onTitle(titleChip) },
                            label = { Text(stringResource(R.string.title_suggestion_format, titleChip), maxLines = 1) },
                            icon = { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                    labelChips.forEach { label ->
                        SuggestionChip(
                            onClick = { onLabel(label) },
                            label = { Text(stringResource(R.string.label_suggestion_format, label), maxLines = 1) },
                            icon = { Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
                TextButton(
                    onClick = {
                        titleChip?.let(onTitle)
                        labelChips.forEach(onLabel)
                    },
                    modifier = Modifier.align(Alignment.End)
                ) { Text(stringResource(R.string.copilot_apply_all)) }
            }

            result?.hints?.takeIf { it.any }?.let { hints ->
                val parts = buildList {
                    if (hints.links > 0) add(stringResource(R.string.copilot_hint_links, hints.links))
                    if (hints.phones > 0) add(stringResource(R.string.copilot_hint_phones, hints.phones))
                    if (hints.emails > 0) add(stringResource(R.string.copilot_hint_emails, hints.emails))
                    if (hints.dates > 0) add(stringResource(R.string.copilot_hint_dates, hints.dates))
                }
                Text(
                    text = stringResource(R.string.copilot_found, parts.joinToString(" \u00B7 ")),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val has = content.isNotBlank()
                AssistChip(
                    onClick = { summary = CoPilot.summary(content) },
                    enabled = has,
                    label = { Text(stringResource(R.string.copilot_tool_summary)) },
                    leadingIcon = { Icon(Icons.Default.Summarize, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                AssistChip(
                    onClick = { onContent(CoPilot.clean(content)) },
                    enabled = has,
                    label = { Text(stringResource(R.string.copilot_tool_clean)) },
                    leadingIcon = { Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                AssistChip(
                    onClick = { onContent(CoPilot.bullets(content)) },
                    enabled = has,
                    label = { Text(stringResource(R.string.copilot_tool_bullets)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                AssistChip(
                    onClick = { onContent(CoPilot.checklist(content)) },
                    enabled = has,
                    label = { Text(stringResource(R.string.copilot_tool_checklist)) },
                    leadingIcon = { Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            summary?.let { text ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = text.ifBlank { stringResource(R.string.copilot_summary_short) },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { summary = null }) { Text(stringResource(R.string.close)) }
                            if (text.isNotBlank()) {
                                TextButton(onClick = {
                                    onContent("> $text\n\n$content")
                                    summary = null
                                }) { Text(stringResource(R.string.copilot_insert_summary)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoPilotSheet(
    show: Boolean,
    onDismiss: () -> Unit,
    state: TextFieldState,
    title: String,
    category: String?,
    existing: List<String>,
    onTitle: (String) -> Unit,
    onCategory: (String) -> Unit
) {
    if (!show) return
    ModalBottomSheet(onDismissRequest = onDismiss) {
        val current = category?.split(", ")?.filter { it.isNotBlank() }.orEmpty()
        CoPilotPanel(
            content = state.text.toString(),
            title = title,
            labels = current,
            existing = existing,
            onTitle = onTitle,
            onLabel = { label ->
                if (current.none { it.equals(label, true) }) onCategory((current + label).joinToString(", "))
            },
            onContent = { updated -> state.edit { replace(0, length, updated) } },
            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp).navigationBarsPadding()
        )
    }
}
