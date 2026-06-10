package com.lab3.imagegallery.paging

import android.util.Log
import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.lab3.imagegallery.BuildConfig
import com.lab3.imagegallery.api.PixabayApiService
import com.lab3.imagegallery.analyzer.ImageProcessor
import com.lab3.imagegallery.database.AiCacheDao
import com.lab3.imagegallery.database.AiCacheEntity
import com.lab3.imagegallery.model.ImageItem
import com.lab3.imagegallery.model.ProcessedImage

/**
 * Lab3 Homework - Paging Source (Slide 42)
 *
 * Fetches images from Pixabay page by page.
 * Each page is processed through ML Kit (with AI cache check first).
 *
 * Flow:
 * 1. Fetch page from Pixabay API
 * 2. For each image: check AI cache → if miss, run ImageProcessor → save to cache
 * 3. Return ProcessedImage list to adapter
 */
class ImageGalleryPagingSource(
    private val apiService: PixabayApiService,
    private val imageProcessor: ImageProcessor,
    private val aiCacheDao: AiCacheDao,
    private val query: String,
    private val category: String = ""
) : PagingSource<Int, ProcessedImage>() {

    companion object {
        private const val TAG = "ImageGalleryPagingSource"
        private const val STARTING_PAGE = 1
        private const val PAGE_SIZE = 20
        // Cache expiry: 7 days in milliseconds
        private const val CACHE_EXPIRY_MS = 7 * 24 * 60 * 60 * 1000L
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ProcessedImage> {
        val page = params.key ?: STARTING_PAGE

        return try {
            Log.d(TAG, "Loading page $page for query='$query'")

            // Step 1: Fetch images from Pixabay API
            val response = if (query.isEmpty()) {
                apiService.getEditorChoice(
                    apiKey = BuildConfig.PIXABAY_API_KEY,
                    page = page,
                    perPage = PAGE_SIZE
                )
            } else {
                apiService.searchImages(
                    apiKey = BuildConfig.PIXABAY_API_KEY,
                    query = query,
                    category = category,
                    page = page,
                    perPage = PAGE_SIZE
                )
            }

            val images = response.hits
            Log.d(TAG, "Fetched ${images.size} images from Pixabay")

            // Step 2: Process images through ML Kit (with AI cache)
            val processedImages = processWithCache(images)

            // Step 3: Determine next/prev page keys
            val nextKey = if (images.isEmpty() || images.size < PAGE_SIZE) null else page + 1
            val prevKey = if (page == STARTING_PAGE) null else page - 1

            LoadResult.Page(
                data = processedImages,
                prevKey = prevKey,
                nextKey = nextKey
            )

        } catch (e: Exception) {
            Log.e(TAG, "Error loading page $page", e)
            LoadResult.Error(e)
        }
    }

    /**
     * Lab3 Homework - AI Cache logic (Slide 43)
     *
     * Coordinates the image loading lifecycle with Room database persistence:
     * 1. Check Room database (AI cache) for existing result
     * 2. If cache hit and not expired → use cached result instantly (improves scrolling frame rate)
     * 3. If cache miss → run ML Kit asynchronously → save to cache for subsequent calls
     */
    private suspend fun processWithCache(images: List<ImageItem>): List<ProcessedImage> {
        // Clean expired cache entries first
        aiCacheDao.deleteOldCache(System.currentTimeMillis() - CACHE_EXPIRY_MS)

        return images.map { imageItem ->
            // Check AI Cache
            val cached = aiCacheDao.getCacheByImageId(imageItem.id)

            if (cached != null) {
                // Cache HIT: return cached detection result
                Log.d(TAG, "Cache HIT for image ${imageItem.id}: ${cached.dominantLabel}")
                ProcessedImage(
                    imageItem = imageItem,
                    detectedLabels = cached.detectedLabels
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() },
                    dominantLabel = cached.dominantLabel,
                    confidence = cached.confidence,
                    isProcessed = true
                )
            } else {
                // Cache MISS: run ML Kit ImageProcessor
                Log.d(TAG, "Cache MISS for image ${imageItem.id} → running ML Kit")
                val processed = imageProcessor.processImage(imageItem)

                // Save result to AI Cache
                if (processed.isProcessed) {
                    aiCacheDao.insertCache(
                        AiCacheEntity(
                            imageId = imageItem.id,
                            detectedLabels = processed.detectedLabels.joinToString(","),
                            dominantLabel = processed.dominantLabel,
                            confidence = processed.confidence
                        )
                    )
                }

                processed
            }
        }
    }

    override fun getRefreshKey(state: PagingState<Int, ProcessedImage>): Int? {
        return state.anchorPosition?.let { anchorPosition ->
            val anchorPage = state.closestPageToPosition(anchorPosition)
            anchorPage?.prevKey?.plus(1) ?: anchorPage?.nextKey?.minus(1)
        }
    }
}
