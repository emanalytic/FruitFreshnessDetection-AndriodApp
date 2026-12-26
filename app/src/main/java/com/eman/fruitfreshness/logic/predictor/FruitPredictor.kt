package com.eman.fruitfreshness.logic.predictor

/**
 * [MODEL PLACEHOLDER: image size and preprocessing]
 * [MODEL PLACEHOLDER: tools, architecture and file format]
 * [MODEL PLACEHOLDER: handling unsupported images and confidence threshold]
 *
 * The rest of the app depends ONLY on this interface. When the real on-device
 * model is ready, add a e.g. LiteRTFruitPredictor implementing FruitPredictor
 * and swap the instance provided to the ViewModel - no UI or database changes.
 */
interface FruitPredictor {
    suspend fun predict(input: PredictionInput): FruitPrediction

    /** Reloads the active model when an Admin installs or restores a model. */
    fun reloadModel() = Unit
}

/** [MODEL PLACEHOLDER] final input type depends on the model's preprocessing. */
data class PredictionInput(val imagePath: String)
