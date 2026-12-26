package com.eman.fruitfreshness.ui.result

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eman.fruitfreshness.data.model.DEFAULT_CATEGORIES
import com.eman.fruitfreshness.data.model.FreshnessCategoryInfo
import com.eman.fruitfreshness.data.model.FruitTypeInfo
import com.eman.fruitfreshness.data.model.SCAN_LABELS
import com.eman.fruitfreshness.data.model.UNLABELED_FRUIT
import com.eman.fruitfreshness.data.model.categoryFor
import com.eman.fruitfreshness.logic.predictor.FruitCategory
import com.eman.fruitfreshness.logic.predictor.FruitPrediction
import com.eman.fruitfreshness.logic.predictor.ResultViewModel
import com.eman.fruitfreshness.ui.common.SelectedImagePreview
import com.eman.fruitfreshness.ui.theme.FreshGreen
import com.eman.fruitfreshness.ui.theme.RottenRed
import com.eman.fruitfreshness.ui.theme.SoftAmber

@Composable
fun ResultScreen(
    imagePath: String?,
    viewModel: ResultViewModel,
    onBack: () -> Unit,
    onHome: () -> Unit,
    fruitTypes: List<FruitTypeInfo> = emptyList(),
    categories: List<FreshnessCategoryInfo> = emptyList(),
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(imagePath) {
        if (imagePath != null) viewModel.analyze(imagePath)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SelectedImagePreview(
            imagePath = imagePath,
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(24.dp))
        )
        Spacer(Modifier.height(18.dp))

        when {
            state.loading -> {
                Spacer(Modifier.height(20.dp))
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text("Analyzing photo...", style = MaterialTheme.typography.bodyMedium)
            }

            state.error != null -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.error ?: "Something went wrong.",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            state.prediction != null -> {
                PredictionCard(state.prediction!!, categories)
                if (state.saved) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "What did you scan?",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val labels = fruitTypes.map { it.name.trim() }.filter { it.isNotBlank() }
                            .ifEmpty { SCAN_LABELS }
                        (listOf(UNLABELED_FRUIT) + labels).forEach { label ->
                            FilterChip(
                                selected = state.selectedFruit == label,
                                onClick = { viewModel.setFruitLabel(label) },
                                label = { Text(if (label == UNLABELED_FRUIT) "Skip" else label) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Scan another photo")
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onHome,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Back to home")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PredictionCard(
    prediction: FruitPrediction,
    categories: List<FreshnessCategoryInfo>
) {
    val isUncertain = prediction.isUncertain || prediction.category == null
    val accent = when {
        isUncertain -> SoftAmber
        prediction.category == FruitCategory.ROTTEN -> RottenRed
        else -> FreshGreen
    }
    val freshInfo = categories.categoryFor("Fresh") ?: DEFAULT_CATEGORIES[0]
    val rottenInfo = categories.categoryFor("Rotten") ?: DEFAULT_CATEGORIES[1]
    val uncertainInfo = categories.categoryFor("Uncertain") ?: DEFAULT_CATEGORIES[2]
    val title = when {
        isUncertain -> "Hard to tell"
        prediction.category == FruitCategory.ROTTEN -> "Looks rotten"
        else -> "Looks fresh"
    }
    val subtitle = when {
        isUncertain -> uncertainInfo.recommendation.ifBlank { DEFAULT_CATEGORIES[2].recommendation }
        prediction.category == FruitCategory.ROTTEN -> rottenInfo.recommendation.ifBlank { DEFAULT_CATEGORIES[1].recommendation }
        else -> freshInfo.recommendation.ifBlank { DEFAULT_CATEGORIES[0].recommendation }
    }

    val freshPct = when (prediction.category) {
        FruitCategory.FRESH -> prediction.confidence
        FruitCategory.ROTTEN -> 1f - prediction.confidence
        null -> 0f
    }
    val rottenPct = when (prediction.category) {
        FruitCategory.ROTTEN -> prediction.confidence
        FruitCategory.FRESH -> 1f - prediction.confidence
        null -> 0f
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = accent.copy(alpha = 0.12f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = when {
                        isUncertain -> uncertainInfo.displayName
                        prediction.category == FruitCategory.ROTTEN -> rottenInfo.displayName
                        else -> freshInfo.displayName
                    },
                    color = accent,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                color = accent,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (!isUncertain) {
                Spacer(Modifier.height(18.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ConfidencePill(
                        label = freshInfo.displayName,
                        value = "${(freshPct * 100).toInt()}%",
                        color = FreshGreen,
                        modifier = Modifier.weight(1f)
                    )
                    ConfidencePill(
                        label = rottenInfo.displayName,
                        value = "${(rottenPct * 100).toInt()}%",
                        color = RottenRed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = prediction.recommendation,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (!prediction.isDemo && !isUncertain) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Confidence is a model estimate, not a guarantee.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ConfidencePill(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.10f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.SemiBold)
        }
    }
}
