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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eman.fruitfreshness.logic.admin.AdminViewModel
import com.eman.fruitfreshness.ui.common.BarChart
import com.eman.fruitfreshness.ui.common.ChartCard
import com.eman.fruitfreshness.ui.theme.FreshGreen
import com.eman.fruitfreshness.ui.theme.RottenRed
import com.eman.fruitfreshness.ui.theme.SoftAmber

@Composable
internal fun AdminDashboard(
    viewModel: AdminViewModel,
    onOpen: (AdminSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val recentScans by viewModel.scans.collectAsStateWithLifecycle()
    val recentUsers by viewModel.users.collectAsStateWithLifecycle()
    val daily by viewModel.dailyActivity.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Overview", style = MaterialTheme.typography.headlineSmall)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AdminKpiCard("Registered users", overview.totalUsers.toString(), Color(0xFF6C8CE0), Modifier.weight(1f))
            AdminKpiCard("Total scans", overview.totalScans.toString(), FreshGreen, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AdminKpiCard("Fresh results", overview.fresh.toString(), Color(0xFF2F9E68), Modifier.weight(1f))
            AdminKpiCard("Rotten results", overview.rotten.toString(), RottenRed, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AdminKpiCard("Scans today", overview.scansToday.toString(), SoftAmber, Modifier.weight(1f))
            AdminKpiCard("Recently active", overview.activeUsers.toString(), Color(0xFF9B78D6), Modifier.weight(1f))
        }

        ChartCard(title = "Last 7 days", subtitle = "Scan activity") {
            BarChart(points = daily, chartHeight = 140)
        }

        AdminCard(title = "Recent scans", subtitle = "Latest activity across all users") {
            if (recentScans.isEmpty()) {
                AdminEmptyState("No scans recorded yet")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    recentScans.take(5).forEach { scan ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    scan.userName.ifBlank { scan.userEmail },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                                Text(
                                    "${scan.fruit} · ${formatDateTime(scan.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            ResultBadge(scan.resultLabel)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = { onOpen(AdminSection.SCANS) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("View all scans")
                }
            }
        }

        AdminCard(title = "Recently active users") {
            val latestScanByUser = recentScans.groupBy { it.uid }
                .mapValues { (_, items) -> items.maxOf { it.createdAt } }
            val active = recentUsers.map { u ->
                u to maxOf(u.lastActiveAt ?: 0L, latestScanByUser[u.uid] ?: 0L)
            }.filter { it.second > 0L }
                .sortedByDescending { it.second }
                .take(5)
            if (active.isEmpty()) {
                AdminEmptyState("No recent sign-in or scan activity yet")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    active.forEach { (u, lastSeen) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.name.ifBlank { u.email }, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    formatDateTime(lastSeen),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            ResultBadge(if (u.isAdmin) "Admin" else "Consumer")
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onOpen(AdminSection.USERS) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Manage users")
            }
            Button(
                onClick = { onOpen(AdminSection.FEEDBACK) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Feedback (${overview.totalFeedbackPending})")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { onOpen(AdminSection.FRUIT_TYPES) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Fruit types")
            }
            OutlinedButton(
                onClick = { onOpen(AdminSection.CATEGORIES) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Freshness categories")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { onOpen(AdminSection.MODEL) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("AI model")
            }
            OutlinedButton(
                onClick = { onOpen(AdminSection.ANALYTICS) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Statistics")
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
