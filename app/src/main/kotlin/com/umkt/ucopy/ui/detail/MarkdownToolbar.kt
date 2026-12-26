package com.umkt.ucopy.ui.detail

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.filled.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.umkt.ucopy.R

@Composable
fun MarkdownToolbar(state: TextFieldState, modifier: Modifier = Modifier, extras: @Composable () -> Unit = {}) {
    var headingMenu by remember { mutableStateOf(false) }

    fun transform(block: (text: String, start: Int, end: Int) -> TextEdit?) {
        val text = state.text.toString()
        val sel = state.selection
        val edit = block(text, sel.min.coerceIn(0, text.length), sel.max.coerceIn(0, text.length)) ?: return
        state.edit {
            replace(edit.start, edit.end, edit.text)
            selection = TextRange(edit.selStart, edit.selEnd)
        }
    }

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp)
        ) {
            extras()
            ToolbarButton(Icons.Default.FormatBold, stringResource(R.string.fmt_bold)) {
                transform { t, s, e -> MarkdownOps.wrap(t, s, e, "**") }
            }
            ToolbarButton(Icons.Default.FormatItalic, stringResource(R.string.fmt_italic)) {
                transform { t, s, e -> MarkdownOps.wrap(t, s, e, "*") }
            }
            Box {
                ToolbarButton(Icons.Default.Title, stringResource(R.string.fmt_heading)) { headingMenu = true }
                DropdownMenu(expanded = headingMenu, onDismissRequest = { headingMenu = false }) {
                    val levels = listOf(
                        1 to R.string.fmt_heading_1,
                        2 to R.string.fmt_heading_2,
                        3 to R.string.fmt_heading_3,
                        0 to R.string.fmt_paragraph
                    )
                    for ((level, label) in levels) {
                        DropdownMenuItem(
                            text = { Text(stringResource(label)) },
                            onClick = {
                                headingMenu = false
                                transform { t, s, e -> MarkdownOps.heading(t, s, e, level) }
                            }
                        )
                    }
                }
            }
            ToolbarButton(Icons.AutoMirrored.Filled.FormatListBulleted, stringResource(R.string.fmt_bullets)) {
                transform { t, s, e -> MarkdownOps.toggleLines(t, s, e, LineKind.Bullet) }
            }
            ToolbarButton(Icons.Filled.FormatListNumbered, stringResource(R.string.fmt_numbered)) {
                transform { t, s, e -> MarkdownOps.toggleLines(t, s, e, LineKind.Number) }
            }
            ToolbarButton(Icons.Default.CheckBox, stringResource(R.string.fmt_checklist)) {
                transform { t, s, e -> MarkdownOps.toggleLines(t, s, e, LineKind.Check) }
            }
            ToolbarButton(Icons.Default.FormatQuote, stringResource(R.string.fmt_quote)) {
                transform { t, s, e -> MarkdownOps.toggleLines(t, s, e, LineKind.Quote) }
            }
            ToolbarButton(Icons.Default.Code, stringResource(R.string.fmt_inline_code)) {
                transform { t, s, e -> MarkdownOps.wrap(t, s, e, "`") }
            }
            ToolbarButton(Icons.Default.DataObject, stringResource(R.string.fmt_code_block)) {
                transform { t, s, e -> MarkdownOps.codeBlock(t, s, e) }
            }
            ToolbarButton(Icons.Default.Link, stringResource(R.string.fmt_link)) {
                transform { t, s, e -> MarkdownOps.link(t, s, e) }
            }
            ToolbarButton(Icons.Default.FormatStrikethrough, stringResource(R.string.fmt_strike)) {
                transform { t, s, e -> MarkdownOps.wrap(t, s, e, "~~") }
            }
            ToolbarButton(Icons.Default.HorizontalRule, stringResource(R.string.fmt_rule)) {
                transform { t, s, _ -> MarkdownOps.rule(t, s) }
            }
            ToolbarButton(Icons.AutoMirrored.Filled.FormatIndentIncrease, stringResource(R.string.fmt_indent)) {
                transform { t, s, e -> MarkdownOps.indent(t, s, e, false) }
            }
            ToolbarButton(Icons.AutoMirrored.Filled.FormatIndentDecrease, stringResource(R.string.fmt_outdent)) {
                transform { t, s, e -> MarkdownOps.indent(t, s, e, true) }
            }
        }
    }
}

@Composable
private fun ToolbarButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onTertiaryContainer
        )
    }
}
