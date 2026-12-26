package com.eman.fruitfreshness.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.eman.fruitfreshness.data.model.FruitTypeInfo
import com.eman.fruitfreshness.logic.admin.AdminViewModel

private val IMAGE_KEYS = listOf("None", "apple", "banana", "orange", "tomato", "capsicum")

@Composable
internal fun AdminFruitTypesScreen(viewModel: AdminViewModel, modifier: Modifier = Modifier) {
    val saved by viewModel.fruitTypes.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf(saved) }
    var editingIndex by remember { mutableStateOf<Int?>(null) } // null = closed, -1 = new
    var pendingDelete by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(saved) { draft = saved }

    val isValid = draft.isNotEmpty() &&
        draft.all { it.name.isNotBlank() } &&
        draft.map { it.name.lowercase() }.distinct().size == draft.size
    val hasChanges = draft != saved
    val editing = if (editingIndex == -1) null else editingIndex?.let { draft.getOrNull(it) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                "Fruit types and the freshness guide shown in Help and result labels.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "The bundled model predicts Fresh or Rotten only — fruit names are editable labels.",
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
                    Text("Add fruit")
                }
                Button(
                    onClick = { viewModel.saveFruitTypes(draft) },
                    enabled = hasChanges && isValid,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save changes")
                }
            }
            if (draft.any { it.name.isBlank() } || draft.map { it.name.lowercase() }.distinct().size != draft.size) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Each fruit needs a unique, non-empty name.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        if (draft.isEmpty()) {
            AdminEmptyState("No fruit types yet. Add one to get started.")
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(draft, key = { it.name + it.imageKey.orEmpty() }) { item ->
                AdminCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            item.name.ifBlank { "Untitled" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { editingIndex = draft.indexOf(item) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit fruit type")
                        }
                        IconButton(onClick = { pendingDelete = draft.indexOf(item) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete fruit type",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    if (item.freshSigns.isNotBlank()) DetailRow("Fresh signs", item.freshSigns)
                    if (item.rottenSigns.isNotBlank()) DetailRow("Spoilage signs", item.rottenSigns)
                    if (item.storageTip.isNotBlank()) DetailRow("Storage tip", item.storageTip)
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (editingIndex != null) {
        FruitTypeEditor(
            initial = editing,
            existingNames = draft.filterIndexed { index, _ -> index != editingIndex }.map { it.name },
            onDismiss = { editingIndex = null },
            onSave = { updated ->
                val index = editingIndex ?: return@FruitTypeEditor
                draft = if (index == -1) draft + updated else draft.toMutableList().also { it[index] = updated }
                editingIndex = null
            }
        )
    }

    pendingDelete?.let { index ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove ${draft.getOrNull(index)?.name ?: "fruit type"}?") },
            text = { Text("Tap Save changes to publish the removal.") },
            confirmButton = {
                TextButton(onClick = {
                    draft = draft.toMutableList().also { it.removeAt(index) }
                    pendingDelete = null
                }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FruitTypeEditor(
    initial: FruitTypeInfo?,
    existingNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (FruitTypeInfo) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var freshSigns by remember { mutableStateOf(initial?.freshSigns.orEmpty()) }
    var rottenSigns by remember { mutableStateOf(initial?.rottenSigns.orEmpty()) }
    var storageTip by remember { mutableStateOf(initial?.storageTip.orEmpty()) }
    var imageKey by remember { mutableStateOf(initial?.imageKey ?: "None") }
    val duplicate = existingNames.any { it.equals(name.trim(), ignoreCase = true) }
    val canSave = name.isNotBlank() && !duplicate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add fruit type" else "Edit fruit type") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (duplicate) {
                    Text("This name already exists.", color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = freshSigns,
                    onValueChange = { freshSigns = it },
                    label = { Text("Fresh signs") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rottenSigns,
                    onValueChange = { rottenSigns = it },
                    label = { Text("Spoilage signs") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = storageTip,
                    onValueChange = { storageTip = it },
                    label = { Text("Storage tip") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Help guide photo", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IMAGE_KEYS.forEach { key ->
                        FilterChip(
                            selected = imageKey == key,
                            onClick = { imageKey = key },
                            label = { Text(key) }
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
                        FruitTypeInfo(
                            name = name.trim(),
                            freshSigns = freshSigns.trim(),
                            rottenSigns = rottenSigns.trim(),
                            storageTip = storageTip.trim(),
                            imageKey = imageKey.takeIf { it != "None" }
                        )
                    )
                }
            ) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
