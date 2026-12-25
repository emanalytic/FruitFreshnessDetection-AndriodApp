package com.eman.fruitfreshness.ui.admin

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eman.fruitfreshness.logic.admin.AdminViewModel

@Composable
internal fun AdminFeedbackScreen(viewModel: AdminViewModel, modifier: Modifier = Modifier) {
    val items by viewModel.filteredFeedback.collectAsStateWithLifecycle()
    val filter by viewModel.feedbackFilter.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            listOf("All", "Pending", "Resolved").forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { viewModel.setFeedbackFilter(option) },
                    label = { Text(option) }
                )
            }
        }

        if (items.isEmpty()) {
            AdminEmptyState("No feedback here yet")
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.id }) { item ->
                AdminCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.type, style = MaterialTheme.typography.titleMedium)
                        ResultBadge(if (item.status == "resolved") "Resolved" else "Pending")
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${item.userName.ifBlank { "User" }} · ${formatDateTime(item.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(item.message, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.setFeedbackStatus(
                                item.id,
                                if (item.status == "resolved") "pending" else "resolved"
                            )
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (item.status == "resolved") "Mark pending" else "Mark resolved")
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
