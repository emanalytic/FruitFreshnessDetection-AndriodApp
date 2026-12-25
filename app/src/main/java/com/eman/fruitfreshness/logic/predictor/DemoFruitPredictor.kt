package com.eman.fruitfreshness.logic.predictor

/**
 * [MODEL PLACEHOLDER] Fake predictor used until the real on-device model is added.
 * It NEVER inspects the photo and NEVER produces a real confidence score.
 *
 * To plug in the real model later: create e.g. LiteRTFruitPredictor implementing
 * FruitPredictor and replace the instance in AppContainer.predictor. No UI,
 * ViewModel, Room, or navigation changes are needed.
 */
class DemoFruitPredictor : FruitPredictor {
    override suspend fun predict(input: PredictionInput): FruitPrediction {
        return FruitPrediction(
            fruit = "Sample fruit",
            category = FruitCategory.FRESH,
            confidence = 0f, // No invented accuracy or confidence for a demo result.
            recommendation = FruitCategory.FRESH.defaultRecommendation,
            isDemo = true,
            isUncertain = false,
            reason = "DEMO SAMPLE - no model is loaded yet. This is not a prediction of your photo."
        )
    }
}
