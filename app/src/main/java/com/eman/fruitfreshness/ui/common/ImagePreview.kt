package com.eman.fruitfreshness.ui.common

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import java.io.File

/** Shows a photo stored in the app's private files folder, scaled down to avoid memory issues. */
@Composable
fun SelectedImagePreview(
    imagePath: String?,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(imagePath) { imagePath?.let { decodeSampledBitmap(it, 1400) } }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Selected fruit photo",
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Photo unavailable. Please choose another photo.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

private fun decodeSampledBitmap(path: String, maxDimension: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val largestSide = maxOf(bounds.outWidth, bounds.outHeight)
        val sampleSize = maxOf(1, (largestSide + maxDimension - 1) / maxDimension)
        BitmapFactory.decodeFile(
            path,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        )
    } catch (e: Exception) {
        null
    }
}

/** App-private folder where captured and picked photos are saved. */
fun ensureImagesDir(androidContext: android.content.Context): File {
    return File(androidContext.filesDir, "images").apply { mkdirs() }
}
