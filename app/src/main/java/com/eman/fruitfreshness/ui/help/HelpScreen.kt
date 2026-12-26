package com.eman.fruitfreshness.ui.help

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eman.fruitfreshness.R
import com.eman.fruitfreshness.data.model.AppUser
import com.eman.fruitfreshness.data.model.FreshnessCategoryInfo
import com.eman.fruitfreshness.data.model.FruitTypeInfo
import com.eman.fruitfreshness.logic.admin.AdminViewModel
import com.eman.fruitfreshness.ui.admin.categoryAccent
import com.eman.fruitfreshness.ui.theme.FreshGreen

private val FEEDBACK_TYPES = listOf("Wrong prediction", "Complaint", "Other issue")

private val FAQS = listOf(
    "What can FreshCheck detect?" to
        "The bundled on-device model checks whether a fruit or vegetable looks Fresh or Rotten. " +
        "It does not identify the fruit type — you can optionally tag the fruit yourself after a scan.",
    "How reliable is the confidence score?" to
        "The percentage is a model estimate, not a guarantee. Always inspect the item yourself, " +
        "especially when the result says Uncertain or the produce has unusual damage.",
    "Why can I choose a fruit label after scanning?" to
        "Because the model only predicts Fresh/Rotten. Your optional fruit label enables fruit " +
        "filters in History and fruit-based insights for admins.",
    "Are my photos uploaded?" to
        "No. Photos stay on your device. Only scan metadata (label, result, confidence and time) " +
        "is synced so your history and admin insights stay up to date.",
    "Can I use FreshCheck offline?" to
        "Yes. Scanning and saving to History work offline. Pending scan metadata syncs automatically " +
        "when the internet is available.",
    "How do I remove a scan from my history?" to
        "Open History, use the search box or filters to find the scan, then tap its delete icon. " +
        "It is removed from both the device and synced records.",
    "What if a prediction looks wrong?" to
        "Use the Report a problem form below to send a complaint or describe the wrong prediction. " +
        "An admin can review it in the Feedback section."
)

private fun fruitImageRes(imageKey: String?): Int? = when (imageKey?.lowercase()) {
    "apple" -> R.drawable.fruit_apple
    "banana" -> R.drawable.fruit_banana
    "orange" -> R.drawable.fruit_orange
    "tomato" -> R.drawable.fruit_tomato
    "capsicum" -> R.drawable.fruit_capsicum
    "berries" -> R.drawable.fruit_berries
    else -> null
}

@Composable
fun HelpScreen(
    user: AppUser,
    adminViewModel: AdminViewModel,
    fruitTypes: List<FruitTypeInfo> = emptyList(),
    categories: List<FreshnessCategoryInfo> = emptyList(),
    modifier: Modifier = Modifier
) {
    var type by remember { mutableStateOf(FEEDBACK_TYPES.first()) }
    var message by remember { mutableStateOf("") }
    var expandedFaq by remember { mutableStateOf<Int?>(0) }
    val status by adminViewModel.message.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Help & information", style = MaterialTheme.typography.headlineSmall)

        Text("How to get a good scan", style = MaterialTheme.typography.titleMedium)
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

        Spacer(Modifier.height(8.dp))
        Text("Frequently asked questions", style = MaterialTheme.typography.titleMedium)
        FAQS.forEachIndexed { index, (question, answer) ->
            FaqCard(
                question = question,
                answer = answer,
                expanded = expandedFaq == index,
                onToggle = { expandedFaq = if (expandedFaq == index) null else index }
            )
        }

        if (categories.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("What the results mean", style = MaterialTheme.typography.titleMedium)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    categories.forEach { category ->
                        val accent = categoryAccent(category.colorToken)
                        Row(verticalAlignment = Alignment.Top) {
                            Surface(
                                color = accent,
                                shape = CircleShape,
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(12.dp)
                            ) {}
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(category.displayName, style = MaterialTheme.typography.titleSmall)
                                if (category.description.isNotBlank()) {
                                    Text(
                                        category.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (category.recommendation.isNotBlank()) {
                                    Text(
                                        category.recommendation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (fruitTypes.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Fruit information", style = MaterialTheme.typography.titleMedium)
            Text(
                "Quick freshness signs and storage tips for the produce supported by the model.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            fruitTypes.forEach { fruit -> FruitInfoCard(fruit) }
        }

        Spacer(Modifier.height(8.dp))
        Text("Report a problem", style = MaterialTheme.typography.titleMedium)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FEEDBACK_TYPES.forEach { option ->
                        FilterChip(
                            selected = type == option,
                            onClick = { type = option },
                            label = { Text(option) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    placeholder = { Text("Tell us what happened") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (message.isNotBlank()) {
                            adminViewModel.submitFeedback(
                                uid = user.uid,
                                userName = user.name.ifBlank { user.email },
                                type = type,
                                message = message
                            )
                            message = ""
                        }
                    },
                    enabled = message.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Send report")
                }
                status?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun FaqCard(
    question: String,
    answer: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Card(
        onClick = onToggle,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    question,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse answer" else "Show answer",
                    tint = FreshGreen
                )
            }
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                Text(
                    answer,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FruitInfoCard(fruit: FruitTypeInfo) {
    val imageRes = fruitImageRes(fruit.imageKey)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            if (imageRes != null) {
                androidx.compose.foundation.Image(
                    painter = painterResource(imageRes),
                    contentDescription = fruit.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 86.dp, height = 100.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 86.dp, height = 100.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(FreshGreen.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Eco, contentDescription = null, tint = FreshGreen, modifier = Modifier.size(32.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(fruit.name, style = MaterialTheme.typography.titleMedium)
                if (fruit.freshSigns.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    InfoLine("Fresh", fruit.freshSigns, FreshGreen)
                }
                if (fruit.rottenSigns.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    InfoLine("Spoilage", fruit.rottenSigns, Color(0xFFC04848))
                }
                if (fruit.storageTip.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    InfoLine("Storage", fruit.storageTip, MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, body: String, accent: Color) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
    Text(
        body,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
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
