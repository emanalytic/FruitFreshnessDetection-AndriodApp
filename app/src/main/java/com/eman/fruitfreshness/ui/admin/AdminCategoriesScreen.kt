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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eman.fruitfreshness.data.model.FreshnessCategoryInfo
import com.eman.fruitfreshness.logic.admin.AdminViewModel
import com.eman.fruitfreshness.ui.theme.FreshGreen
import com.eman.fruitfreshness.ui.theme.RottenRed
import com.eman.fruitfreshness.ui.theme.SoftAmber

private val COLOR_TOKENS = listOf("green", "red", "amber", "blue")

internal fun categoryAccent(token: String) = when (token.lowercase()) {
    "red" -> RottenRed
    "amber" -> SoftAmber
    "blue" -> androidx.compose.ui.graphics.Color(0xFF3B76B8)
    else -> FreshGreen
}

@Composable
internal fun AdminCategoriesScreen(viewModel: AdminViewModel, modifier: Modifier = Modifier) {
    val saved by viewModel.categories.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf(saved) }
    var editingIndex by remember { mutableStateOf<Int?>(null) } // null = closed, -1 = new
    var pendingDelete by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(saved) { draft = saved }

    val keysValid = draft.isNotEmpty() && draft.all { it.key.isNotBlank() && it.displayName.isNotBlank() } &&
        draft.map { it.key.lowercase() }.distinct().size == draft.size
    val hasChanges = draft != saved
    val editing = if (editingIndex == -1) null else editingIndex?.let { draft.getOrNull(it) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                "Manage the result labels and guidance shown to users.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "The bundled model always outputs Fresh or Rotten (0.5 threshold). " +
                    "These entries change how results are displayed, not the model itself.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { editingIndex = -1 },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add category")
                }
                Button(
                    onClick = { viewModel.saveCategories(draft) },
                    enabled = hasChanges && keysValid,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save changes")
                }
            }
            if (!keysValid) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Each category needs a unique key and display name.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        if (draft.isEmpty()) {
            AdminEmptyState("No categories yet. Add one to get started.")
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(draft, key = { it.key }) { item ->
                val accent = categoryAccent(item.colorToken)
                AdminCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = accent, shape = CircleShape, modifier = Modifier.width(14.dp).height(14.dp)) {}
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.displayName.ifBlank { "Untitled" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Key: ${item.key}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingIndex = draft.indexOf(item) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit category")
                        }
                        IconButton(onClick = { pendingDelete = draft.indexOf(item) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete category",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    if (item.description.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        DetailRow("Description", item.description)
                    }
                    if (item.recommendation.isNotBlank()) {
                        DetailRow("Recommendation", item.recommendation)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (editingIndex != null) {
        CategoryEditor(
            initial = editing,
            existingKeys = draft.filterIndexed { index, _ -> index != editingIndex }.map { it.key },
            onDismiss = { editingIndex = null },
            onSave = { updated ->
                val index = editingIndex ?: return@CategoryEditor
                draft = if (index == -1) draft + updated else draft.toMutableList().also { it[index] = updated }
                editingIndex = null
            }
        )
    }

    pendingDelete?.let { index ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${draft.getOrNull(index)?.displayName ?: "category"}?") },
            text = {
                Text(
                    "Tap Save changes to publish. Removing a built-in category restores its default label " +
                        "and guidance."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    draft = draft.toMutableList().also { it.removeAt(index) }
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
}

@Composable
private fun CategoryEditor(
    initial: FreshnessCategoryInfo?,
    existingKeys: List<String>,
    onDismiss: () -> Unit,
    onSave: (FreshnessCategoryInfo) -> Unit
) {
    var key by remember { mutableStateOf(initial?.key.orEmpty()) }
    var displayName by remember { mutableStateOf(initial?.displayName.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var recommendation by remember { mutableStateOf(initial?.recommendation.orEmpty()) }
    var colorToken by remember { mutableStateOf(initial?.colorToken ?: "green") }
    val duplicate = existingKeys.any { it.equals(key.trim(), ignoreCase = true) }
    val canSave = key.isNotBlank() && displayName.isNotBlank() && !duplicate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add category" else "Edit category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("Key (e.g. Fresh)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (duplicate) {
                    Text("This key already exists.", color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = recommendation,
                    onValueChange = { recommendation = it },
                    label = { Text("Recommendation") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Badge colour", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    COLOR_TOKENS.forEach { token ->
                        FilterChip(
                            selected = colorToken == token,
                            onClick = { colorToken = token },
                            label = { Text(token.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    onSave(
                        FreshnessCategoryInfo(
                            key = key.trim(),
                            displayName = displayName.trim(),
                            description = description.trim(),
                            recommendation = recommendation.trim(),
                            colorToken = colorToken
                        )
                    )
                }
            ) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
