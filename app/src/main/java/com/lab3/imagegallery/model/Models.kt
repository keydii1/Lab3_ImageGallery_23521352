package com.lab3.imagegallery.model

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

/**
 * Lab3 Homework - Data class: PixabayResponse
 * Wraps the JSON response from Pixabay API
 */
data class PixabayResponse(
    @SerializedName("total") val total: Int,
    @SerializedName("totalHits") val totalHits: Int,
    @SerializedName("hits") val hits: List<ImageItem>
)

/**
 * Lab3 Homework - Data class: ImageItem
 * Represents a single image from Pixabay
 * Maps to /api/?key=...&q=... JSON structure
 */
@Parcelize
data class ImageItem(
    @SerializedName("id") val id: Long,
    @SerializedName("pageURL") val pageUrl: String,
    @SerializedName("type") val type: String,
    @SerializedName("tags") val tags: String,
    @SerializedName("previewURL") val previewUrl: String,
    @SerializedName("previewWidth") val previewWidth: Int,
    @SerializedName("previewHeight") val previewHeight: Int,
    @SerializedName("webformatURL") val webformatUrl: String,
    @SerializedName("webformatWidth") val webformatWidth: Int,
    @SerializedName("webformatHeight") val webformatHeight: Int,
    @SerializedName("largeImageURL") val largeImageUrl: String,
    @SerializedName("imageWidth") val imageWidth: Int,
    @SerializedName("imageHeight") val imageHeight: Int,
    @SerializedName("downloads") val downloads: Int,
    @SerializedName("likes") val likes: Int,
    @SerializedName("comments") val comments: Int,
    @SerializedName("user_id") val userId: Long,
    @SerializedName("user") val user: String,
    @SerializedName("userImageURL") val userImageUrl: String
) : Parcelable

/**
 * Lab3 Homework - Data class: ProcessedImage
 * Combines ImageItem with ML Kit object detection results
 * Used for display in the gallery after AI analysis
 */
data class ProcessedImage(
    val imageItem: ImageItem,
    val detectedLabels: List<String> = emptyList(),   // ML Kit labels
    val dominantLabel: String = "",                    // Top detected object
    val confidence: Float = 0f,                        // Detection confidence
    val isProcessed: Boolean = false                   // Whether ML Kit ran
) {
    /** Formatted labels for display in UI */
    val labelsText: String
        get() = detectedLabels.take(3).joinToString(" • ")

    /** Tags from Pixabay API + ML Kit labels combined */
    val allTags: String
        get() = buildString {
            append(imageItem.tags)
            if (detectedLabels.isNotEmpty()) {
                append(", ")
                append(detectedLabels.joinToString(", "))
            }
        }
}
