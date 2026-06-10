package com.lab3.imagegallery.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.lab3.imagegallery.model.ProcessedImage
import com.lab3.imagegallery.paging.ImageRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * Lab3 Homework - ViewModel (Slide 43)
 *
 * Manages:
 * 1. Search state (query + category + favorites filter)
 * 2. Paged image data (Flow<PagingData<ProcessedImage>>)
 * 3. Smart Search: debounce input, combine with category filter and bookmark filter
 *
 * Uses AndroidViewModel to access Application context for Room DB.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class GalleryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ImageRepository(application)

    // Current search state
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow("")
    private val _favoritesOnly = MutableStateFlow(false)

    /** Current search query for UI display */
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    /** Current selected category */
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    /** Whether favorites-only filter is enabled */
    val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

    /** Live flow of bookmarked image IDs to update heart icons globally */
    val favoriteIds: StateFlow<List<Long>> = repository.getFavoriteIdsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Lab3 Homework - Smart Search (Slide 43)
     *
     * Combines query + category + favoritesOnly using flatMapLatest:
     * - Debounces input (300ms) to avoid API spam while typing
     * - Automatically cancels previous search when new one comes in
     * - If favoritesOnly is true, routes to offline Room DB flow
     * - Caches data in ViewModelScope to survive scrolling
     */
    val images: Flow<PagingData<ProcessedImage>> =
        combine(_searchQuery, _selectedCategory, _favoritesOnly) { query, category, favOnly ->
            Triple(query, category, favOnly)
        }
        .debounce(300L)  // Wait 300ms after last keystroke
        .distinctUntilChanged()
        .flatMapLatest { (query, category, favOnly) ->
            if (favOnly) {
                // Route to favorites flow (offline cache) mapped to PagingData
                repository.getAllFavoritesFlow().map { list ->
                    PagingData.from(list.map { it.toProcessedImage() })
                }
            } else {
                repository.searchImages(query.trim(), category)
            }
        }
        .cachedIn(viewModelScope)  // Cache paged data in ViewModel scope

    /**
     * Update search query (triggers Smart Search)
     */
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isNotEmpty()) {
            _favoritesOnly.value = false // Clear favorites filter when typing search
        }
    }

    /**
     * Set category filter
     */
    fun setCategory(category: String) {
        _selectedCategory.value = category
        _searchQuery.value = "" // Reset search when changing category
        _favoritesOnly.value = false // Clear favorites filter when changing category
    }

    /**
     * Toggle favorites filter
     */
    fun setFavoritesOnly(enabled: Boolean) {
        _favoritesOnly.value = enabled
        if (enabled) {
            _selectedCategory.value = ""
            _searchQuery.value = ""
        }
    }

    /**
     * Bookmark / Unbookmark an image in local Room database
     */
    fun toggleFavorite(processed: ProcessedImage) {
        viewModelScope.launch {
            val id = processed.imageItem.id
            if (repository.isFavorite(id)) {
                repository.removeFavorite(id)
            } else {
                repository.addFavorite(processed)
            }
        }
    }

    /**
     * Clear search and reset to editor's choice
     */
    fun clearSearch() {
        _searchQuery.value = ""
        _selectedCategory.value = ""
        _favoritesOnly.value = false
    }
}
