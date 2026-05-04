package com.lab3.imagegallery.analyzer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.lab3.imagegallery.model.ImageItem
import com.lab3.imagegallery.model.ProcessedImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Lab3 Homework - Image Processor
 *
 * Uses ML Kit Image Labeling to detect objects in images from Pixabay.
 * This is the core AI component of the homework:
 * - Downloads image from URL
 * - Runs ML Kit ImageLabeler (on-device model, no internet needed)
 * - Returns list of detected labels with confidence scores
 *
 * ML Kit ImageLabeler supports 400+ labels (animals, plants, objects, scenes, etc.)
 */
class ImageProcessor(private val context: Context) {

    companion object {
        private const val TAG = "ImageProcessor"
        private const val MIN_CONFIDENCE = 0.65f  // Only keep labels ≥ 65% confidence
        private const val MAX_LABELS = 5           // Return top 5 labels
    }

    // ML Kit ImageLabeler with default on-device model
    private val labeler = ImageLabeling.getClient(
        ImageLabelerOptions.Builder()
            .setConfidenceThreshold(MIN_CONFIDENCE)
            .build()
    )

    /**
     * Process an ImageItem: download preview → run ML Kit → return ProcessedImage
     *
     * @param imageItem The image to analyze
     * @return ProcessedImage with detected labels
     */
    suspend fun processImage(imageItem: ImageItem): ProcessedImage {
        return try {
            // Step 1: Download the preview image (smaller = faster)
            val bitmap = downloadBitmap(imageItem.previewUrl)
                ?: return ProcessedImage(
                    imageItem = imageItem,
                    isProcessed = false
                )

            // Step 2: Run ML Kit labeling
            val labels = runImageLabeler(bitmap)

            // Step 3: Build ProcessedImage result
            ProcessedImage(
                imageItem = imageItem,
                detectedLabels = labels.map { it.first },
                dominantLabel = labels.firstOrNull()?.first ?: "",
                confidence = labels.firstOrNull()?.second ?: 0f,
                isProcessed = true
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to process image ${imageItem.id}", e)
            ProcessedImage(imageItem = imageItem, isProcessed = false)
        }
    }

    /**
     * Run ML Kit Image Labeler on a Bitmap
     * Uses coroutine suspension to convert callback-based API to suspend function
     *
     * @return List of (label, confidence) pairs sorted by confidence desc
     */
    private suspend fun runImageLabeler(bitmap: Bitmap): List<Pair<String, Float>> {
        return suspendCancellableCoroutine { continuation ->
            val inputImage = InputImage.fromBitmap(bitmap, 0)

            labeler.process(inputImage)
                .addOnSuccessListener { labels ->
                    val results = labels
                        .sortedByDescending { it.confidence }
                        .take(MAX_LABELS)
                        .map { Pair(it.text, it.confidence) }

                    Log.d(TAG, "Detected ${results.size} labels: ${results.map { it.first }}")
                    continuation.resume(results)
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "ML Kit labeling failed", e)
                    continuation.resumeWithException(e)
                }
        }
    }

    /**
     * Download an image from URL to Bitmap
     * Runs on IO dispatcher to avoid blocking main thread
     */
    private suspend fun downloadBitmap(url: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val connection = URL(url).openConnection()
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.connect()
            BitmapFactory.decodeStream(connection.getInputStream())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to download bitmap from $url", e)
            null
        }
    }

    /**
     * Process multiple images in batch
     * Returns results as they complete (not necessarily in order)
     */
    suspend fun processImages(images: List<ImageItem>): List<ProcessedImage> {
        return images.map { processImage(it) }
    }

    /**
     * Release ML Kit resources
     */
    fun close() {
        labeler.close()
    }
}
