package com.eman.fruitfreshness.ui.admin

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eman.fruitfreshness.logic.admin.AdminViewModel

private val RESULT_OPTIONS = listOf("All", "Fresh", "Rotten", "Uncertain")
private val DATE_OPTIONS = listOf("All", "Today", "Last 7 days", "Last 30 days")

@Composable
internal fun AdminScansScreen(viewModel: AdminViewModel, modifier: Modifier = Modifier) {
    val scans by viewModel.filteredScans.collectAsStateWithLifecycle()
    val total by viewModel.scans.collectAsStateWithLifecycle()
    val fruitOptions by viewModel.fruitOptions.collectAsStateWithLifecycle()
    val userOptions by viewModel.userOptions.collectAsStateWithLifecycle()
    val fruit by viewModel.fruitFilter.collectAsStateWithLifecycle()
    val result by viewModel.resultFilter.collectAsStateWithLifecycle()
    val user by viewModel.userFilter.collectAsStateWithLifecycle()
    val date by viewModel.dateFilter.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            FilterRow(label = "Fruit") {
                fruitOptions.take(12).forEach { option ->
                    FilterChip(
                        selected = fruit == option,
                        onClick = { viewModel.setFruitFilter(option) },
                        label = { Text(option) }
                    )
                }
            }
            FilterRow(label = "Result") {
                RESULT_OPTIONS.forEach { option ->
                    FilterChip(
                        selected = result == option,
                        onClick = { viewModel.setResultFilter(option) },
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
            FilterRow(label = "User") {
                userOptions.forEach { (uid, label) ->
                    FilterChip(
                        selected = user == uid,
                        onClick = { viewModel.setUserFilter(uid) },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
            Text(
                "Showing ${scans.size} of ${total.size} scans",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (scans.isEmpty()) {
            AdminEmptyState("No scans match these filters")
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(scans, key = { it.id }) { scan ->
                AdminCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            scan.fruit,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        ResultBadge(scan.resultLabel)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Confidence ${(scan.confidence * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${scan.userName.ifBlank { scan.userEmail }} · ${formatDateTime(scan.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (scan.userEmail.isNotBlank() && scan.userName.isNotBlank()) {
                        Text(
                            scan.userEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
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
    Spacer(Modifier.height(12.dp))
}
