package com.eman.fruitfreshness.ui.help

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HelpScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("How to get a good scan", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))

        HelpCard(
            title = "Use good light",
            body = "Natural light works best. Avoid dark or blurry photos."
        )
        HelpCard(
            title = "One item at a time",
            body = "Place a single fruit or vegetable in the frame so the result is clearer."
        )
        HelpCard(
            title = "Check the full item",
            body = "Show any spots or damaged areas. The result is an estimate, not a guarantee."
        )
        HelpCard(
            title = "What the app can check",
            body = "Fresh or rotten for common items like apples, bananas, bitter gourd, capsicum, oranges, and tomatoes."
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun HelpCard(title: String, body: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
