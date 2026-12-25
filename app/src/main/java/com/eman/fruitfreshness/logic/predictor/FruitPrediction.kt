package com.eman.fruitfreshness.logic.predictor

/**
 * Following the project prompt: two freshness categories, Fresh and Rotten.
 * In the later Admin step, recommendation strings can be loaded from Firestore
 * so the Admin can edit category texts.
 */
enum class FruitCategory(val displayName: String, val defaultRecommendation: String) {
    FRESH("Fresh", "Looks fresh. Wash before eating and store it properly."),
    ROTTEN("Rotten", "Do not eat. Discard it safely and check nearby fruit.")
}

/**
 * One analysis result.
 * @param isDemo true for every fake/placeholder result; must be clearly shown on screen
 *               and stored with history so demo rows can be removed later.
 * @param isUncertain true when the image is unclear or unsupported; no confident answer is shown.
 */
data class FruitPrediction(
    val fruit: String,
    val category: FruitCategory?,
    val confidence: Float,
    val recommendation: String,
    val isDemo: Boolean,
    val isUncertain: Boolean = false,
    val reason: String? = null
)
