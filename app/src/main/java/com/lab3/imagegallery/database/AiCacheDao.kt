package com.lab3.imagegallery.database

import androidx.room.*

/**
 * Lab3 Homework - AI Cache Entity
 *
 * Slide 43: "AI Cache" — Stores ML Kit detection results so we don't
 * need to re-process images that were already analyzed.
 *
 * Key insight: Object detection takes time/resources, so caching results
 * by imageId avoids redundant processing on subsequent loads.
 */
@Entity(tableName = "ai_cache")
data class AiCacheEntity(
    @PrimaryKey
    @ColumnInfo(name = "image_id")
    val imageId: Long,

    @ColumnInfo(name = "detected_labels")
    val detectedLabels: String,      // JSON array of labels (stored as comma-separated)

    @ColumnInfo(name = "dominant_label")
    val dominantLabel: String,

    @ColumnInfo(name = "confidence")
    val confidence: Float,

    @ColumnInfo(name = "timestamp")
    val timestamp: Long = System.currentTimeMillis()  // Cache expiry tracking
)

/**
 * DAO for AI Cache operations
 * Provides insert, query, and delete operations
 */
@Dao
interface AiCacheDao {

    /** Get cached result for a specific image ID */
    @Query("SELECT * FROM ai_cache WHERE image_id = :imageId")
    suspend fun getCacheByImageId(imageId: Long): AiCacheEntity?

    /** Insert or update cache entry */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCache(cache: AiCacheEntity)

    /** Insert multiple cache entries at once */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(caches: List<AiCacheEntity>)

    /** Get all cached entries (for debugging) */
    @Query("SELECT * FROM ai_cache ORDER BY timestamp DESC")
    suspend fun getAllCache(): List<AiCacheEntity>

    /** Delete old cache entries (older than 7 days) */
    @Query("DELETE FROM ai_cache WHERE timestamp < :expiryTime")
    suspend fun deleteOldCache(expiryTime: Long)

    /** Delete a specific cache entry */
    @Query("DELETE FROM ai_cache WHERE image_id = :imageId")
    suspend fun deleteCacheById(imageId: Long)

    /** Count cached entries */
    @Query("SELECT COUNT(*) FROM ai_cache")
    suspend fun getCacheCount(): Int

    /** Search cache by label (Smart Search integration) */
    @Query("SELECT * FROM ai_cache WHERE detected_labels LIKE '%' || :label || '%'")
    suspend fun searchByLabel(label: String): List<AiCacheEntity>
}
