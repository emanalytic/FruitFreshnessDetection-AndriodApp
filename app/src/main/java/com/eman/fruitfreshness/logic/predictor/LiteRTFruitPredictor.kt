package com.eman.fruitfreshness.logic.predictor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.eman.fruitfreshness.data.local.ModelStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import kotlin.math.roundToInt

/**
 * Real on-device predictor using the bundled fruit_freshness.tflite model, or an Admin-uploaded
 * compatible .tflite model stored by [ModelStore].
 *
 * Model (verified against the .tflite file):
 * - Input : [1, 224, 224, 3] float32, RGB, pixels in 0..255 range.
 *           preprocess_input() is baked into the model graph, so DO NOT normalize to -1..1 here.
 * - Output: [1, 1] float32 sigmoid = probability the image is ROTTEN.
 *
 * The model classifies Fresh vs Rotten only (trained on Apples, Banana, Bitter Gourd,
 * Capsicum, Oranges, Tomato). It does NOT identify fruit type.
 */
class LiteRTFruitPredictor(private val modelStore: ModelStore) : FruitPredictor {

    @Volatile
    private var interpreter: Interpreter? = null
    private val lock = Any()

    override fun reloadModel() {
        synchronized(lock) {
            try {
                interpreter?.close()
            } catch (_: Exception) {
                // Ignore close failures; a fresh interpreter will be created on the next scan.
            }
            interpreter = null
        }
    }

    override suspend fun predict(input: PredictionInput): FruitPrediction = withContext(Dispatchers.Default) {
        try {
            val bitmap = decodeBitmap(input.imagePath)
                ?: return@withContext uncertain("Could not read the image. Please try another photo.")

            try {
                val inputBuffer = preprocess(bitmap)
                val outputBuffer = Array(1) { FloatArray(1) }

                val tflite = getInterpreter()
                synchronized(lock) {
                    // Run on a single interpreter instance; synchronized to avoid concurrent use.
                    tflite.run(inputBuffer, outputBuffer)
                }

                val rottenProbability = outputBuffer[0][0].coerceIn(0f, 1f)
                val freshProbability = 1f - rottenProbability

                val isRotten = rottenProbability >= 0.5f
                val category = if (isRotten) FruitCategory.ROTTEN else FruitCategory.FRESH
                val confidence = if (isRotten) rottenProbability else freshProbability

                // Keep the recommendation text factual and safe (no medical/guaranteed claims).
                val recommendation = if (isRotten) {
                    "Model result: likely rotten (${pct(rottenProbability)} rotten, ${pct(freshProbability)} fresh). " +
                        "Do not eat. Discard it safely and check nearby fruit."
                } else {
                    "Model result: likely fresh (${pct(freshProbability)} fresh, ${pct(rottenProbability)} rotten). " +
                        "Wash before eating and store it properly."
                }

                FruitPrediction(
                    fruit = "Fruit/Vegetable", // Model does NOT identify fruit type.
                    category = category,
                    confidence = confidence,
                    recommendation = recommendation,
                    isDemo = false,
                    isUncertain = false,
                    reason = "Model: MobileNetV2 Fresh/Rotten (sigmoid). Confidence is a model score, not a guarantee."
                )
            } finally {
                bitmap.recycle()
            }
        } catch (e: Exception) {
            // Never crash the app because of a prediction failure.
            uncertain("Prediction failed: ${e.message ?: "unknown error"}. Please try another photo.")
        }
    }

    private fun uncertain(message: String): FruitPrediction = FruitPrediction(
        fruit = "Unknown",
        category = null,
        confidence = 0f,
        recommendation = "No reliable result. Please use a clear photo of a single fruit or vegetable.",
        isDemo = false,
        isUncertain = true,
        reason = message
    )

    private fun getInterpreter(): Interpreter {
        interpreter?.let { return it }
        synchronized(lock) {
            interpreter?.let { return it }
            val model = loadModelFile()
            val options = Interpreter.Options().apply {
                // Small, safe default; keeps UI responsive. (XNNPACK is used by TFLite when available.)
                setNumThreads(2)
            }
            val created = Interpreter(model, options)

            // Verify tensor shapes/types against the actual model (model file is the authority).
            val inTensor = created.getInputTensor(0)
            val outTensor = created.getOutputTensor(0)
            require(inTensor.shape().contentEquals(intArrayOf(1, IMAGE_SIZE, IMAGE_SIZE, 3))) {
                "Unexpected input shape: ${inTensor.shape().contentToString()}"
            }
            require(inTensor.dataType().name == "FLOAT32") {
                "Unexpected input type: ${inTensor.dataType()}"
            }
            require(outTensor.shape().contentEquals(intArrayOf(1, 1))) {
                "Unexpected output shape: ${outTensor.shape().contentToString()}"
            }
            require(outTensor.dataType().name == "FLOAT32") {
                "Unexpected output type: ${outTensor.dataType()}"
            }

            interpreter = created
            return created
        }
    }

    private fun loadModelFile(): MappedByteBuffer = modelStore.loadModelBuffer()

    private fun decodeBitmap(path: String): Bitmap? {
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return null

        // Decode bounds first, then sample down to avoid OOM on large camera photos.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, IMAGE_SIZE, IMAGE_SIZE)
        val decoded = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }) ?: return null

        // Resize exactly to model input. RGB is handled by reading Bitmap pixels (ARGB) and
        // writing R,G,B channels in order below.
        return if (decoded.width == IMAGE_SIZE && decoded.height == IMAGE_SIZE) {
            decoded
        } else {
            val scaled = Bitmap.createScaledBitmap(decoded, IMAGE_SIZE, IMAGE_SIZE, true)
            if (scaled != decoded) decoded.recycle()
            scaled
        }
    }

    private fun preprocess(bitmap: Bitmap): ByteBuffer {
        val buffer = ByteBuffer.allocateDirect(4 * IMAGE_SIZE * IMAGE_SIZE * 3).order(ByteOrder.nativeOrder())
        val pixels = IntArray(IMAGE_SIZE * IMAGE_SIZE)
        bitmap.getPixels(pixels, 0, IMAGE_SIZE, 0, 0, IMAGE_SIZE, IMAGE_SIZE)

        // Pixels kept in 0..255 float range (model contains preprocess_input() internally).
        // Channel order: RGB.
        var i = 0
        for (y in 0 until IMAGE_SIZE) {
            for (x in 0 until IMAGE_SIZE) {
                val pixel = pixels[i++]
                val r = ((pixel shr 16) and 0xFF).toFloat()
                val g = ((pixel shr 8) and 0xFF).toFloat()
                val b = (pixel and 0xFF).toFloat()
                buffer.putFloat(r)
                buffer.putFloat(g)
                buffer.putFloat(b)
            }
        }
        buffer.rewind()
        return buffer
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        var halfWidth = width / 2
        var halfHeight = height / 2
        while ((halfWidth / inSampleSize) >= reqWidth && (halfHeight / inSampleSize) >= reqHeight) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun pct(value: Float): String = "${(value * 100f).roundToInt()}%"

    companion object {
        private const val IMAGE_SIZE = 224
    }
}
