package com.eman.fruitfreshness.ui.history

import android.text.format.DateUtils
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eman.fruitfreshness.data.local.PredictionHistoryEntity
import com.eman.fruitfreshness.data.model.FruitTypeInfo
import com.eman.fruitfreshness.data.model.UNLABELED_FRUIT
import com.eman.fruitfreshness.data.model.displayFruitLabel
import com.eman.fruitfreshness.logic.history.HistoryViewModel
import com.eman.fruitfreshness.ui.common.SelectedImagePreview
import com.eman.fruitfreshness.ui.theme.FreshGreen
import com.eman.fruitfreshness.ui.theme.RottenRed
import com.eman.fruitfreshness.ui.theme.SoftAmber

private val RESULT_OPTIONS = listOf("All", "Fresh", "Rotten", "Uncertain")
private val DATE_OPTIONS = listOf("All", "Today", "Last 7 days", "Last 30 days")

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    fruitTypes: List<FruitTypeInfo> = emptyList(),
    modifier: Modifier = Modifier
) {
    val allItems by viewModel.history.collectAsStateWithLifecycle()
    val items by viewModel.filteredHistory.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val result by viewModel.resultFilter.collectAsStateWithLifecycle()
    val fruit by viewModel.fruitFilter.collectAsStateWithLifecycle()
    val date by viewModel.dateFilter.collectAsStateWithLifecycle()
    val savedFruitOptions by viewModel.fruitOptions.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<PredictionHistoryEntity?>(null) }

    val fruitOptions = remember(fruitTypes, savedFruitOptions) {
        (listOf("All") + fruitTypes.map { it.name.trim() } + savedFruitOptions.drop(1))
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }
    val filtersActive = query.isNotBlank() || result != "All" || fruit != "All" || date != "All"

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete scan?") },
            text = { Text("This removes the scan from your history and synced records.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(item)
                    pendingDelete = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (allItems.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No scans yet", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                "Photos you scan will show up here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setSearchQuery,
                placeholder = { Text("Search fruit, result or date") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            FilterRow(label = "Result") {
                RESULT_OPTIONS.forEach { option ->
                    FilterChip(
                        selected = result == option,
                        onClick = { viewModel.setResultFilter(option) },
                        label = { Text(option) }
                    )
                }
            }
            FilterRow(label = "Fruit") {
                fruitOptions.take(15).forEach { option ->
                    FilterChip(
                        selected = fruit == option,
                        onClick = { viewModel.setFruitFilter(option) },
                        label = { Text(option) }
                    )
                }
            }
            FilterRow(label = "Date") {
                DATE_OPTIONS.forEach { option ->
                    FilterChip(
                        selected = date == option,
                        onClick = { viewModel.setDateFilter(option) },
                        label = { Text(option) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Showing ${items.size} of ${allItems.size} scans",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (filtersActive) {
                    TextButton(onClick = viewModel::clearFilters) {
                        Text("Clear filters")
                    }
                }
            }
        }

        if (items.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No matching scans", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Try a different search or clear the filters.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.id }) { item ->
                HistoryRow(item, onDelete = { pendingDelete = item })
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun FilterRow(label: String, chips: @Composable () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(6.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        chips()
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun HistoryRow(item: PredictionHistoryEntity, onDelete: () -> Unit) {
    val accent = when {
        item.isUncertain || item.category == null -> SoftAmber
        item.category.equals("Rotten", ignoreCase = true) -> RottenRed
        else -> FreshGreen
    }
    val label = when {
        item.isUncertain || item.category == null -> "Uncertain"
        item.category.equals("Rotten", ignoreCase = true) -> "Rotten"
        else -> "Fresh"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            SelectedImagePreview(
                imagePath = item.imagePath,
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Surface(color = accent.copy(alpha = 0.12f), shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = label,
                        color = accent,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = formatRelativeTime(item.createdAt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(2.dp))
                val detail = buildString {
                    val label = item.fruit.displayFruitLabel()
                    if (label != UNLABELED_FRUIT) {
                        append(label).append(" · ")
                    }
                    append("Confidence ${(item.confidence * 100).toInt()}%")
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete scan",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatRelativeTime(createdAt: Long): String {
    return DateUtils.getRelativeTimeSpanString(
        createdAt,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS
    ).toString()
}
