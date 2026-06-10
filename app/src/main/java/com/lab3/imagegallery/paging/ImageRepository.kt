package com.lab3.imagegallery.paging

import android.content.Context
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.lab3.imagegallery.analyzer.ImageProcessor
import com.lab3.imagegallery.api.RetrofitClient
import com.lab3.imagegallery.database.AppDatabase
import com.lab3.imagegallery.model.ProcessedImage
import kotlinx.coroutines.flow.Flow

/**
 * Repository for image gallery data
 * Creates Pager instances with AI cache integration
 */
class ImageRepository(context: Context) {

    private val apiService = RetrofitClient.pixabayService
    private val imageProcessor = ImageProcessor(context)
    private val aiCacheDao = AppDatabase.getInstance(context).aiCacheDao()
    private val favoriteDao = AppDatabase.getInstance(context).favoriteDao()

    companion object {
        private const val PAGE_SIZE = 20
        private const val PREFETCH_DISTANCE = 6
    }

    /**
     * Get paginated images by search query
     * Returns Flow<PagingData<ProcessedImage>> for collection in ViewModel
     */
    fun searchImages(query: String, category: String = ""): Flow<PagingData<ProcessedImage>> {
        return Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                prefetchDistance = PREFETCH_DISTANCE,
                enablePlaceholders = false
            ),
            pagingSourceFactory = {
                ImageGalleryPagingSource(
                    apiService = apiService,
                    imageProcessor = imageProcessor,
                    aiCacheDao = aiCacheDao,
                    query = query,
                    category = category
                )
            }
        ).flow
    }

    /**
     * Get editor's choice images (no query)
     */
    fun getEditorChoice(): Flow<PagingData<ProcessedImage>> {
        return searchImages("") // Empty query → editor's choice endpoint
    }

    /**
     * Get Flow of all favorite image IDs to update bookmark icons in real-time
     */
    fun getFavoriteIdsFlow(): Flow<List<Long>> = favoriteDao.getFavoriteIdsFlow()

    /**
     * Get Flow of all favorite entities to display on screen
     */
    fun getAllFavoritesFlow(): Flow<List<FavoriteEntity>> = favoriteDao.getAllFavoritesFlow()

    /**
     * Check if an image is favorited
     */
    suspend fun isFavorite(id: Long): Boolean = favoriteDao.isFavorite(id)

    /**
     * Add an image to favorites
     */
    suspend fun addFavorite(processedImage: ProcessedImage) {
        favoriteDao.insertFavorite(FavoriteEntity.fromProcessedImage(processedImage))
    }

    /**
     * Remove an image from favorites by ID
     */
    suspend fun removeFavorite(id: Long) {
        favoriteDao.deleteFavoriteById(id)
    }
}
