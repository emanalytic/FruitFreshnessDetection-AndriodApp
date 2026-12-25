package com.eman.fruitfreshness.ui.admin

import android.content.Context
import android.content.pm.PackageManager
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eman.fruitfreshness.data.model.ModelInfo
import com.eman.fruitfreshness.logic.admin.AdminViewModel

@Composable
internal fun AdminSettingsScreen(
    viewModel: AdminViewModel,
    modelInfo: ModelInfo,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val autoSync by viewModel.autoSync.collectAsStateWithLifecycle()
    val version = rememberAppVersion(context)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("App settings", style = MaterialTheme.typography.headlineSmall)

        AdminCard(title = "Sync") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-sync scans", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Upload scan metadata to Firestore when online.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = autoSync, onCheckedChange = { viewModel.setAutoSync(it) })
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = { viewModel.syncNow() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Sync pending scans now")
            }
        }

        AdminCard(title = "Application") {
            DetailRow("App version", version)
            DetailRow("Model", modelInfo.fileName)
            DetailRow("Model version", modelInfo.version)
            DetailRow("User roles & permissions", "Managed in Firestore (users collection)")
        }

        AdminCard(title = "Data") {
            Text(
                "Scan results are stored on the device first and synced as metadata only. " +
                    "Photos are not uploaded. Roles and disabled status take effect the next time " +
                    "a user loads their profile.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Button(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Sign out")
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun rememberAppVersion(context: Context): String {
    return androidx.compose.runtime.remember {
        try {
            val info = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
    }
}
