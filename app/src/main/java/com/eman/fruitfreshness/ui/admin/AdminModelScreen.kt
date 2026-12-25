package com.eman.fruitfreshness.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eman.fruitfreshness.data.model.ModelInfo

@Composable
internal fun AdminModelScreen(info: ModelInfo, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Model information", style = MaterialTheme.typography.headlineSmall)

        AdminCard(title = "TensorFlow Lite model") {
            DetailRow("File", info.fileName)
            DetailRow("Format", info.format)
            DetailRow("Version", info.version)
            DetailRow("Architecture", info.architecture)
            DetailRow("Input", info.inputSpec)
            DetailRow("Output", info.outputSpec)
            DetailRow("Last updated", info.lastUpdated)
        }

        AdminCard(title = "Supported fruit classes", subtitle = "Classes present in the training dataset") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                info.supportedClasses.forEach { name ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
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

        AdminCard(title = "Scope") {
            Text(
                info.note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}
