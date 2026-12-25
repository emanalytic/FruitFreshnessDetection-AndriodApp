package com.eman.fruitfreshness.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eman.fruitfreshness.logic.admin.AdminViewModel
import com.eman.fruitfreshness.ui.common.BarChart
import com.eman.fruitfreshness.ui.common.ChartCard
import com.eman.fruitfreshness.ui.common.DistributionDonut
import com.eman.fruitfreshness.ui.common.HorizontalBars

@Composable
internal fun AdminAnalyticsScreen(viewModel: AdminViewModel, modifier: Modifier = Modifier) {
    val analytics by viewModel.analytics.collectAsStateWithLifecycle()
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val range by viewModel.analyticsRange.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Analytics", style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Daily", "Weekly", "Monthly").forEach { option ->
                FilterChip(
                    selected = range == option,
                    onClick = { viewModel.setAnalyticsRange(option) },
                    label = { Text(option) }
                )
            }
        }

        ChartCard(title = "Scan activity", subtitle = "$range scan counts") {
            BarChart(points = analytics.activity, chartHeight = 170)
        }
        ChartCard(title = "Fresh vs Rotten", subtitle = "Result distribution") {
            DistributionDonut(
                fresh = overview.fresh,
                rotten = overview.rotten,
                uncertain = (overview.totalScans - overview.fresh - overview.rotten).coerceAtLeast(0)
            )
        }
        ChartCard(title = "Most scanned items", subtitle = "Based on optional user labels") {
            HorizontalBars(points = analytics.topFruits)
        }
        Spacer(Modifier.height(20.dp))
    }
}
