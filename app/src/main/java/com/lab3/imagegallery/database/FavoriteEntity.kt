package com.lab3.imagegallery.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.lab3.imagegallery.model.ImageItem
import com.lab3.imagegallery.model.ProcessedImage

/**
 * Room Entity representing a bookmarked/favorited image
 */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey
    val id: Long,

    @ColumnInfo(name = "webformat_url")
    val webformatUrl: String,

    @ColumnInfo(name = "large_image_url")
    val largeImageUrl: String,

    @ColumnInfo(name = "preview_url")
    val previewUrl: String = "",

    @ColumnInfo(name = "user")
    val user: String,

    @ColumnInfo(name = "tags")
    val tags: String,

    @ColumnInfo(name = "likes")
    val likes: Int,

    @ColumnInfo(name = "downloads")
    val downloads: Int,

    @ColumnInfo(name = "comments")
    val comments: Int = 0,

    @ColumnInfo(name = "views")
    val views: Int = 0,

    @ColumnInfo(name = "detected_labels")
    val detectedLabels: String, // Comma-separated labels

    @ColumnInfo(name = "dominant_label")
    val dominantLabel: String,

    @ColumnInfo(name = "timestamp")
    val timestamp: Long = System.currentTimeMillis()
) {
    /**
     * Map to ProcessedImage model for UI consumption
     */
    fun toProcessedImage(): ProcessedImage {
        val imageItem = ImageItem(
            id = id,
            pageUrl = "",
            type = "photo",
            tags = tags,
            previewUrl = previewUrl.ifEmpty { webformatUrl },
            previewWidth = 0,
            previewHeight = 0,
            webformatUrl = webformatUrl,
            webformatWidth = 0,
            webformatHeight = 0,
            largeImageUrl = largeImageUrl,
            imageWidth = 0,
            imageHeight = 0,
            downloads = downloads,
            likes = likes,
            comments = comments,
            userId = 0,
            user = user,
            userImageUrl = ""
        )
        return ProcessedImage(
            imageItem = imageItem,
            detectedLabels = detectedLabels.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            dominantLabel = dominantLabel,
            confidence = 1.0f,
            isProcessed = true
        )
    }

    companion object {
        /**
         * Create FavoriteEntity from ProcessedImage
         */
        fun fromProcessedImage(processed: ProcessedImage): FavoriteEntity {
            val item = processed.imageItem
            return FavoriteEntity(
                id = item.id,
                webformatUrl = item.webformatUrl,
                largeImageUrl = item.largeImageUrl,
                previewUrl = item.previewUrl,
                user = item.user,
                tags = item.tags,
                likes = item.likes,
                downloads = item.downloads,
                comments = item.comments,
                detectedLabels = processed.detectedLabels.joinToString(","),
                dominantLabel = processed.dominantLabel
            )
        }
    }
}
