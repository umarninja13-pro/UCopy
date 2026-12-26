package com.umkt.ucopy.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umkt.ucopy.R
import com.umkt.ucopy.ui.extras.Vault
import com.umkt.ucopy.ui.state.ClipViewModel

@Composable
fun LabelsTab(
    paddingValues: PaddingValues,
    categories: List<String>,
    viewModel: ClipViewModel,
    onCreateLabelClick: () -> Unit,
    onEditLabelsClick: () -> Unit,
    onOpenNotes: () -> Unit
) {
    val counts = remember(categories, viewModel.allNotes().size) {
        val notes = viewModel.allNotes().filter { !Vault.isSealed(it.content) }
        categories.associateWith { cat ->
            notes.count { it.category?.split(", ")?.contains(cat) == true }
        }
    }
    val badge = rememberBadgeShape()
    if (categories.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(paddingValues).padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.labels_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 4.dp,
                bottom = paddingValues.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            itemsIndexed(categories) { index, cat ->
                val first = index == 0
                val last = index == categories.lastIndex
                val tile = RoundedCornerShape(
                    topStart = if (first) 24.dp else 6.dp,
                    topEnd = if (first) 24.dp else 6.dp,
                    bottomStart = if (last) 24.dp else 6.dp,
                    bottomEnd = if (last) 24.dp else 6.dp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(tile)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .heightIn(min = 72.dp)
                        .clickable {
                            viewModel.setCategory(cat)
                            onOpenNotes()
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.tertiaryContainer, badge),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Label,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.labels_count, counts[cat] ?: 0),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
