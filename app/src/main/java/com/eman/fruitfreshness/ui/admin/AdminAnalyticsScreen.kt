package com.eman.fruitfreshness.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eman.fruitfreshness.logic.admin.AdminViewModel
import com.eman.fruitfreshness.ui.common.BarChart
import com.eman.fruitfreshness.ui.common.ChartCard
import com.eman.fruitfreshness.ui.common.DistributionDonut
import com.eman.fruitfreshness.ui.common.HorizontalBars
import com.eman.fruitfreshness.ui.theme.FreshGreen
import com.eman.fruitfreshness.ui.theme.RottenRed
import com.eman.fruitfreshness.ui.theme.SoftAmber

private val DATE_RANGES = listOf("All time", "Today", "Last 7 days", "Last 30 days", "Last 90 days")

@Composable
internal fun AdminAnalyticsScreen(viewModel: AdminViewModel, modifier: Modifier = Modifier) {
    val stats by viewModel.statistics.collectAsStateWithLifecycle()
    val range by viewModel.statsDateRange.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Statistics", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Prediction data collected from Firebase",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DATE_RANGES.forEach { option ->
                FilterChip(
                    selected = range == option,
                    onClick = { viewModel.setStatsDateRange(option) },
                    label = { Text(option) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AdminKpiCard("Total predictions", stats.totalPredictions.toString(), FreshGreen, Modifier.weight(1f))
            AdminKpiCard("Fresh", stats.fresh.toString(), Color(0xFF2F9E68), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AdminKpiCard("Rotten", stats.rotten.toString(), RottenRed, Modifier.weight(1f))
            AdminKpiCard("Uncertain", stats.uncertain.toString(), SoftAmber, Modifier.weight(1f))
        }

        ChartCard(title = "Prediction activity", subtitle = "$range · Firebase predictions") {
            BarChart(points = stats.activity, chartHeight = 170)
        }

        ChartCard(title = "Freshness categories", subtitle = "Counts by result · $range") {
            DistributionDonut(
                fresh = stats.fresh,
                rotten = stats.rotten,
                uncertain = stats.uncertain
            )
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                stats.byCategory.forEach { point ->
                    val accent = when (point.label) {
                        "Fresh" -> FreshGreen
                        "Rotten" -> RottenRed
                        else -> SoftAmber
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(point.label, style = MaterialTheme.typography.bodyMedium, color = accent)
                        Text(
                            "${point.count}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        ChartCard(
            title = "Predictions per fruit type",
            subtitle = "$range · based on optional user labels"
        ) {
            HorizontalBars(points = stats.byFruit)
        }
        Spacer(Modifier.height(20.dp))
    }
}
