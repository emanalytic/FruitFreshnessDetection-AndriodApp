package com.eman.fruitfreshness.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.eman.fruitfreshness.data.model.ModelInfo
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ValidatedModel(
    val fileName: String,
    val sizeBytes: Long,
    val stagedFile: File
)

/**
 * Manages the on-device model file used by LiteRTFruitPredictor.
 * By default the bundled fruit_freshness.tflite asset is used; an Admin can upload/replace it
 * with a compatible .tflite model which is validated, stored in internal storage and activated
 * for future scans on this device. Cloud metadata is recorded in Firestore config/model.
 */
class ModelStore(
    private val context: Context,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val activeFile = File(context.filesDir, "active_model.tflite")
    private val pendingFile = File(context.cacheDir, "pending_model.tflite")
    private val prefs = context.getSharedPreferences("freshcheck_model", Context.MODE_PRIVATE)

    /** Called after a model is installed or restored so the predictor reloads its interpreter. */
    var onModelChanged: (() -> Unit)? = null

    private val _activeModel = MutableStateFlow(loadCurrentInfo())
    val activeModel: StateFlow<ModelInfo> = _activeModel.asStateFlow()

    fun activeModelFile(): File? = activeFile.takeIf { it.exists() && it.length() > 0L }

    fun loadModelBuffer(): MappedByteBuffer {
        val custom = activeModelFile()
        if (custom != null) {
            FileInputStream(custom).use { input ->
                return input.channel.map(FileChannel.MapMode.READ_ONLY, 0, custom.length())
            }
        }
        val assetFd = context.assets.openFd(BUNDLED_FILE_NAME)
        FileInputStream(assetFd.fileDescriptor).use { input ->
            return input.channel.map(
                FileChannel.MapMode.READ_ONLY,
                assetFd.startOffset,
                assetFd.declaredLength
            )
        }
    }

    /** Validates file name, size and TFLite tensor contract before anything is installed. */
    suspend fun validate(uri: Uri): ValidatedModel = withContext(Dispatchers.IO) {
        val name = displayName(uri) ?: "uploaded_model.tflite"
        if (!name.lowercase().endsWith(".tflite")) {
            throw IllegalArgumentException("Only .tflite model files are supported.")
        }
        val declaredSize = fileSize(uri)
        if (declaredSize > 0L && declaredSize > MAX_SIZE_BYTES) {
            throw IllegalArgumentException("File is too large (maximum 50 MB).")
        }

        pendingFile.delete()
        context.contentResolver.openInputStream(uri)?.use { input ->
            pendingFile.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalArgumentException("Could not read the selected file.")

        val size = pendingFile.length()
        if (size <= 0L) throw IllegalArgumentException("The selected file is empty.")
        if (size > MAX_SIZE_BYTES) {
            pendingFile.delete()
            throw IllegalArgumentException("File is too large (maximum 50 MB).")
        }

        try {
            Interpreter(pendingFile).use { interpreter ->
                val inTensor = interpreter.getInputTensor(0)
                val outTensor = interpreter.getOutputTensor(0)
                require(inTensor.shape().contentEquals(intArrayOf(1, 224, 224, 3))) {
                    "Input shape must be [1, 224, 224, 3], found ${inTensor.shape().contentToString()}."
                }
                require(inTensor.dataType().name == "FLOAT32") {
                    "Input type must be FLOAT32, found ${inTensor.dataType()}."
                }
                require(outTensor.shape().contentEquals(intArrayOf(1, 1))) {
                    "Output shape must be [1, 1], found ${outTensor.shape().contentToString()}."
                }
                require(outTensor.dataType().name == "FLOAT32") {
                    "Output type must be FLOAT32, found ${outTensor.dataType()}."
                }
            }
        } catch (e: Exception) {
            pendingFile.delete()
            val cause = e.message ?: "unrecognised TFLite file"
            throw IllegalArgumentException("Incompatible model: $cause", e)
        }

        ValidatedModel(name, size, pendingFile)
    }

    /** Activates a validated model on this device and records its version in Firestore config. */
    suspend fun install(validated: ValidatedModel, version: String): ModelInfo = withContext(Dispatchers.IO) {
        val cleanVersion = version.trim().ifBlank { "Admin upload" }
        val staged = validated.stagedFile
        if (!staged.exists()) throw IllegalArgumentException("Selected model file is no longer available.")

        activeFile.delete()
        if (!staged.renameTo(activeFile)) {
            staged.copyTo(activeFile, overwrite = true)
            staged.delete()
        }
        val installedAt = System.currentTimeMillis()
        prefs.edit()
            .putString(KEY_NAME, validated.fileName)
            .putString(KEY_VERSION, cleanVersion)
            .putLong(KEY_SIZE, validated.sizeBytes)
            .putLong(KEY_INSTALLED_AT, installedAt)
            .apply()

        val base = ModelInfo.from(context)
        val info = base.copy(
            fileName = validated.fileName,
            version = cleanVersion,
            sizeBytes = validated.sizeBytes,
            isCustom = true,
            lastUpdated = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(installedAt))
        )
        _activeModel.value = info
        onModelChanged?.invoke()

        // Cloud record for admins; local activation succeeds even if offline or rules are not published.
        try {
            firestore.collection("config").document("model").set(
                mapOf(
                    "fileName" to info.fileName,
                    "version" to info.version,
                    "sizeBytes" to info.sizeBytes,
                    "isCustom" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Offline / permission error must not leave the device with a broken model.
        }
        info
    }

    suspend fun restoreBundled(): ModelInfo = withContext(Dispatchers.IO) {
        activeFile.delete()
        pendingFile.delete()
        prefs.edit().clear().apply()
        val info = ModelInfo.from(context)
        _activeModel.value = info
        onModelChanged?.invoke()
        try {
            firestore.collection("config").document("model").set(
                mapOf(
                    "fileName" to info.fileName,
                    "version" to info.version,
                    "sizeBytes" to info.sizeBytes,
                    "isCustom" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Ignore cloud errors; bundled model is active locally.
        }
        info
    }

    fun discardPending() {
        pendingFile.delete()
    }

    private fun loadCurrentInfo(): ModelInfo {
        val custom = activeModelFile() ?: return ModelInfo.from(context)
        val base = ModelInfo.from(context)
        val installedAt = prefs.getLong(KEY_INSTALLED_AT, custom.lastModified())
        return base.copy(
            fileName = prefs.getString(KEY_NAME, custom.name) ?: custom.name,
            version = prefs.getString(KEY_VERSION, "Admin upload") ?: "Admin upload",
            sizeBytes = custom.length(),
            isCustom = true,
            lastUpdated = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(installedAt))
        )
    }

    private fun displayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: uri.lastPathSegment
        } catch (_: Exception) {
            uri.lastPathSegment
        }
    }

    private fun fileSize(uri: Uri): Long {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else -1L
            } ?: -1L
        } catch (_: Exception) {
            -1L
        }
    }

    private companion object {
        const val BUNDLED_FILE_NAME = "fruit_freshness.tflite"
        const val MAX_SIZE_BYTES = 50L * 1024L * 1024L
        const val KEY_NAME = "model_name"
        const val KEY_VERSION = "model_version"
        const val KEY_SIZE = "model_size"
        const val KEY_INSTALLED_AT = "model_installed_at"
    }
}
