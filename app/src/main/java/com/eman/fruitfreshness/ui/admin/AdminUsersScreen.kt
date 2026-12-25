package com.eman.fruitfreshness.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eman.fruitfreshness.data.model.AdminUser
import com.eman.fruitfreshness.logic.admin.AdminViewModel

@Composable
internal fun AdminUsersScreen(viewModel: AdminViewModel, modifier: Modifier = Modifier) {
    val users by viewModel.users.collectAsStateWithLifecycle()
    val scans by viewModel.scans.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("All") }
    var pendingDelete by remember { mutableStateOf<AdminUser?>(null) }

    val scanCounts = remember(scans) { scans.groupingBy { it.uid }.eachCount() }
    val visible = users.filter { user ->
        val matchesQuery = query.isBlank() ||
            user.name.contains(query, ignoreCase = true) ||
            user.email.contains(query, ignoreCase = true)
        val matchesRole = roleFilter == "All" || user.role == roleFilter.lowercase()
        matchesQuery && matchesRole
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove user profile?") },
            text = {
                Text(
                    "Removes ${target.name.ifBlank { target.email }} from Firestore. " +
                        "The Firebase Authentication account can only be deleted from Firebase Console."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteUserProfile(target.uid)
                    pendingDelete = null
                }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search by name or email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "admin", "consumer").forEach { option ->
                    FilterChip(
                        selected = roleFilter == option,
                        onClick = { roleFilter = option },
                        label = { Text(if (option == "All") "All roles" else option.replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Showing ${visible.size} of ${users.size} users",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (visible.isEmpty()) {
            AdminEmptyState("No users match your search")
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 20.dp,
                vertical = 4.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(visible, key = { it.uid }) { user ->
                AdminUserCard(
                    user = user,
                    scanCount = scanCounts[user.uid] ?: 0,
                    onRoleChange = { viewModel.setUserRole(user.uid, it) },
                    onStatusChange = { viewModel.setUserStatus(user.uid, it) },
                    onDelete = { pendingDelete = user }
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun AdminUserCard(
    user: AdminUser,
    scanCount: Int,
    onRoleChange: (String) -> Unit,
    onStatusChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    AdminCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResultBadge(if (user.isAdmin) "Admin" else "Consumer")
            ResultBadge(if (user.isActive) "Active" else "Disabled")
        }
        Spacer(Modifier.height(10.dp))
        Text(
            user.name.ifBlank { "(No name)" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            user.email.ifBlank { "(No email)" },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Joined: ${formatDate(user.createdAt)}   ·   Last active: ${formatDate(user.lastActiveAt)}   ·   Scans: $scanCount",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onRoleChange(if (user.isAdmin) "consumer" else "admin") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (user.isAdmin) "Make consumer" else "Make admin")
            }
            OutlinedButton(
                onClick = { onStatusChange(if (user.isActive) "disabled" else "active") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (user.isActive) "Disable" else "Enable")
            }
        }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onDelete) {
            Text("Remove profile", color = MaterialTheme.colorScheme.error)
        }
    }
}
