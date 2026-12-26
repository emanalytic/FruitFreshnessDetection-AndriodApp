package com.eman.fruitfreshness.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eman.fruitfreshness.data.local.ValidatedModel
import com.eman.fruitfreshness.data.model.ModelInfo
import com.eman.fruitfreshness.logic.admin.AdminViewModel
import kotlinx.coroutines.launch

@Composable
internal fun AdminModelScreen(viewModel: AdminViewModel, modifier: Modifier = Modifier) {
    val current by viewModel.activeModel.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf<String?>(null) } // "upload" | "replace"
    var checking by remember { mutableStateOf(false) }
    var validated by remember { mutableStateOf<ValidatedModel?>(null) }
    var version by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var activating by remember { mutableStateOf(false) }

    val pickModel = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            mode = null
            return@rememberLauncherForActivityResult
        }
        checking = true
        validated = null
        version = ""
        error = null
        scope.launch {
            viewModel.validateModel(uri).fold(
                onSuccess = { result ->
                    checking = false
                    validated = result
                },
                onFailure = { e ->
                    checking = false
                    error = e.message ?: "Could not read the selected file."
                }
            )
        }
    }

    fun cancelSelection() {
        viewModel.discardPendingModel()
        validated = null
        version = ""
        error = null
        mode = null
        activating = false
    }

    if (checking) {
        AlertDialog(
            onDismissRequest = { cancelSelection() },
            title = { Text("Checking model file") },
            text = { Text("Validating .tflite format, file size and input/output tensors...") },
            dismissButton = { TextButton(onClick = { cancelSelection() }) { Text("Cancel") } },
            confirmButton = {}
        )
    }

    error?.let { message ->
        AlertDialog(
            onDismissRequest = { cancelSelection() },
            title = { Text("Model not accepted") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { cancelSelection() }) { Text("OK") } },
            dismissButton = null
        )
    }

    val pending = validated
    if (pending != null && mode != null) {
        val isReplace = mode == "replace"
        AlertDialog(
            onDismissRequest = { cancelSelection() },
            title = { Text(if (isReplace) "Confirm model replacement" else "Upload AI model") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Format and size check passed: .tflite · ${formatSize(pending.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (isReplace) {
                        DetailRow("Current model", "${current.fileName} · ${current.version} (${formatSize(current.sizeBytes)})")
                    }
                    DetailRow("Selected file", pending.fileName)
                    OutlinedTextField(
                        value = version,
                        onValueChange = { version = it },
                        label = { Text("Model version") },
                        placeholder = { Text("e.g. v2.0") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        if (isReplace) {
                            "Replacing activates this model on this device for future scans. The previous model is overwritten."
                        } else {
                            "Uploading stores and activates this model on this device for future scans."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !activating,
                    onClick = {
                        activating = true
                        scope.launch {
                            viewModel.activateModel(pending, version, isReplace).fold(
                                onSuccess = { cancelSelection() },
                                onFailure = { e ->
                                    activating = false
                                    error = e.message ?: "Could not activate the model."
                                }
                            )
                        }
                    }
                ) {
                    Text(if (activating) "Saving..." else if (isReplace) "Confirm replace" else "Upload & activate")
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelSelection() }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("AI Model", style = MaterialTheme.typography.headlineSmall)

        AdminCard(
            title = "Current model",
            subtitle = if (current.isCustom) "Admin-uploaded model active on this device" else "Bundled app model"
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        if (current.isCustom) "UPLOADED" else "BUNDLED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            DetailRow("File", current.fileName)
            DetailRow("Version", current.version)
            DetailRow("Size", formatSize(current.sizeBytes))
            DetailRow("Format", current.format)
            DetailRow("Architecture", current.architecture)
            DetailRow("Input", current.inputSpec)
            DetailRow("Output", current.outputSpec)
            DetailRow("Last updated", current.lastUpdated)
            if (current.isCustom) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { viewModel.restoreBundledModel() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Restore bundled model")
                }
            }
        }

        AdminCard(
            title = "Upload model",
            subtitle = "Add a compatible TensorFlow Lite model and set its version."
        ) {
            Button(
                onClick = {
                    mode = "upload"
                    pickModel.launch(arrayOf("*/*"))
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Upload Model")
            }
        }

        AdminCard(
            title = "Update or replace",
            subtitle = "Select a new .tflite file to replace the current model after confirmation."
        ) {
            DetailRow("Active", "${current.fileName} · ${current.version}")
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    mode = "replace"
                    pickModel.launch(arrayOf("*/*"))
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Update or Replace")
            }
        }

        AdminCard(title = "Supported fruit classes", subtitle = "Classes present in the training dataset") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                current.supportedClasses.forEach { name ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        AdminCard(title = "Compatibility & scope") {
            Text(
                "Uploaded files must be .tflite, at most 50 MB, with input [1, 224, 224, 3] FLOAT32 " +
                    "and output [1, 1] FLOAT32 rotten probability. The installed model is stored and used " +
                    "on this device for future scans; model version metadata is saved to Firestore config.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
                current.note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes <= 0L -> "—"
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    else -> "%.0f KB".format(bytes / 1024.0)
}
