package com.eman.fruitfreshness.data.model

import android.content.Context
import android.content.pm.PackageManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Fruit/vegetable classes used to train the provided Fresh/Rotten model. */
val SUPPORTED_TRAINING_CLASSES = listOf(
    "Apples",
    "Banana",
    "Bitter Gourd",
    "Capsicum",
    "Oranges",
    "Tomato"
)

/** Optional labels a user can attach to a scan so fruit-based filtering is meaningful. */
val SCAN_LABELS = listOf("Apples", "Banana", "Bitter Gourd", "Capsicum", "Oranges", "Tomato", "Other")

/** Unlabeled scans from the model are stored under this value. */
const val UNLABELED_FRUIT = "Not labeled"

/** Normalizes fruit labels so raw model placeholders never appear as fruit types. */
fun String?.displayFruitLabel(): String {
    val value = this?.trim().orEmpty()
    return if (value.isBlank() || value == "Fruit/Vegetable" || value.equals("Unknown", ignoreCase = true)) {
        UNLABELED_FRUIT
    } else {
        value
    }
}

data class ModelInfo(
    val fileName: String,
    val format: String,
    val version: String,
    val architecture: String,
    val inputSpec: String,
    val outputSpec: String,
    val supportedClasses: List<String>,
    val lastUpdated: String,
    val note: String,
    val sizeBytes: Long = 0L,
    val isCustom: Boolean = false
) {
    companion object {
        fun from(context: Context): ModelInfo {
            val updatedAt = try {
                val info = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(context.packageName, 0)
                }
                SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(info.lastUpdateTime))
            } catch (_: Exception) {
                "Bundled with app"
            }
            val bundledSize = try {
                context.assets.openFd("fruit_freshness.tflite").use { it.declaredLength }
            } catch (_: Exception) {
                0L
            }
            return ModelInfo(
                fileName = "fruit_freshness.tflite",
                format = "TensorFlow Lite (.tflite), Float32",
                version = "Bundled v1.0",
                architecture = "MobileNetV2-based Fresh/Rotten binary classifier (sigmoid)",
                inputSpec = "[1, 224, 224, 3] RGB Float32 (0–255, preprocessing built into model)",
                outputSpec = "[1, 1] Float32 — rotten probability (>= 0.5 = Rotten)",
                supportedClasses = SUPPORTED_TRAINING_CLASSES,
                lastUpdated = updatedAt,
                note = "The model predicts Fresh or Rotten only. It does not identify the fruit type; " +
                    "the fruit shown in scan activity is an optional label chosen by the user.",
                sizeBytes = bundledSize,
                isCustom = false
            )
        }
    }
}
