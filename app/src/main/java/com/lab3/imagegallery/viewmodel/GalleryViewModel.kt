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

/**
 * Lab3 Homework - ViewModel (Slide 43)
 *
 * Manages:
 * 1. Search state (query + category)
 * 2. Paged image data (Flow<PagingData<ProcessedImage>>)
 * 3. Smart Search: debounce input, combine with category filter
 *
 * Uses AndroidViewModel to access Application context for Room DB.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class GalleryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ImageRepository(application)

    // Current search state
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow("")

    /** Current search query for UI display */
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    /** Current selected category */
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    /**
     * Lab3 Homework - Smart Search (Slide 43)
     *
     * Combines query + category using flatMapLatest:
     * - Debounces input (300ms) to avoid API spam while typing
     * - Automatically cancels previous search when new one comes in
     * - Caches data in ViewModelScope to survive scrolling
     */
    val images: Flow<PagingData<ProcessedImage>> =
        combine(_searchQuery, _selectedCategory) { query, category ->
            Pair(query, category)
        }
        .debounce(300L)  // Wait 300ms after last keystroke
        .distinctUntilChanged()
        .flatMapLatest { (query, category) ->
            repository.searchImages(query.trim(), category)
        }
        .cachedIn(viewModelScope)  // Cache paged data in ViewModel scope

    /**
     * Update search query (triggers Smart Search)
     */
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /**
     * Set category filter
     */
    fun setCategory(category: String) {
        _selectedCategory.value = category
        // Reset search when changing category
        _searchQuery.value = ""
    }

    /**
     * Clear search and reset to editor's choice
     */
    fun clearSearch() {
        _searchQuery.value = ""
        _selectedCategory.value = ""
    }
}
