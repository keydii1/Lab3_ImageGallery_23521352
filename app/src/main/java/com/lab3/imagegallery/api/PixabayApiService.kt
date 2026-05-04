package com.lab3.imagegallery.api

import com.lab3.imagegallery.model.PixabayResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit interface for Pixabay API
 * Lab3 Homework: Access https://pixabay.com/api/docs/
 *
 * Free plan: 100 requests/min, 500 requests/day
 * Endpoint: GET https://pixabay.com/api/
 */
interface PixabayApiService {

    /**
     * Search images from Pixabay
     *
     * @param apiKey  Your Pixabay API key
     * @param query   Search term (e.g., "yellow flowers", "dogs")
     * @param imageType  "all" | "photo" | "illustration" | "vector"
     * @param orientation "all" | "horizontal" | "vertical"
     * @param category  Category filter (animals, backgrounds, fashion, nature, science, etc.)
     * @param perPage   Results per page (3–200, default 20)
     * @param page      Page number (starts from 1)
     * @param safeSearch Enable safe search filtering
     */
    @GET("api/")
    suspend fun searchImages(
        @Query("key") apiKey: String,
        @Query("q") query: String,
        @Query("image_type") imageType: String = "photo",
        @Query("orientation") orientation: String = "all",
        @Query("category") category: String = "",
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1,
        @Query("safesearch") safeSearch: Boolean = true,
        @Query("lang") lang: String = "en"
    ): PixabayResponse

    /**
     * Get editorial/curated images (no query needed)
     */
    @GET("api/")
    suspend fun getEditorChoice(
        @Query("key") apiKey: String,
        @Query("editors_choice") editorsChoice: Boolean = true,
        @Query("image_type") imageType: String = "photo",
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): PixabayResponse
}
