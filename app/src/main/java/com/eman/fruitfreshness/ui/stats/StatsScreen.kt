package com.eman.fruitfreshness.ui.stats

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eman.fruitfreshness.logic.stats.StatsViewModel
import com.eman.fruitfreshness.ui.common.BarChart
import com.eman.fruitfreshness.ui.common.ChartCard
import com.eman.fruitfreshness.ui.common.DistributionDonut
import com.eman.fruitfreshness.ui.common.HorizontalBars
import com.eman.fruitfreshness.ui.theme.FreshGreen
import com.eman.fruitfreshness.ui.theme.RottenRed
import com.eman.fruitfreshness.ui.theme.SoftAmber

@Composable
fun StatsScreen(viewModel: StatsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Text("Insights", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            "Your scan activity at a glance.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(18.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricTile("Total", state.total.toString(), Color(0xFF6C8CE0), Modifier.weight(1f))
            MetricTile("Fresh", state.fresh.toString(), FreshGreen, Modifier.weight(1f))
            MetricTile("Rotten", state.rotten.toString(), RottenRed, Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))

        ChartCard(title = "Last 7 days", subtitle = "Scans per day") {
            BarChart(points = state.daily, chartHeight = 150)
        }
        Spacer(Modifier.height(14.dp))

        ChartCard(title = "Results", subtitle = "Fresh and rotten distribution") {
            DistributionDonut(fresh = state.fresh, rotten = state.rotten)
        }
        Spacer(Modifier.height(14.dp))

        ChartCard(title = "Most scanned items", subtitle = "Based on your labels") {
            HorizontalBars(points = state.fruits)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun MetricTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}
