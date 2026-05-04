package com.lab3.imagegallery.ui

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.lifecycle.lifecycleScope
import androidx.paging.LoadState
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.lab3.imagegallery.R
import com.lab3.imagegallery.adapter.GalleryLoadStateAdapter
import com.lab3.imagegallery.adapter.ImageGalleryAdapter
import com.lab3.imagegallery.model.ProcessedImage
import com.lab3.imagegallery.viewmodel.GalleryViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Lab3 Homework - Main Activity: Image Gallery with Object Detection
 *
 * Features:
 * - Grid gallery of Pixabay images
 * - Real-time Smart Search with debounce (Slide 43)
 * - Category filter chips (animals, nature, fashion, etc.)
 * - ML Kit object detection labels shown on each image
 * - AI Cache for instant reload (Slide 43)
 * - Infinite scroll via Paging 3
 */
class MainActivity : AppCompatActivity() {

    private val viewModel: GalleryViewModel by viewModels()
    private lateinit var galleryAdapter: ImageGalleryAdapter

    // UI components
    private lateinit var recyclerView: RecyclerView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var tvEmpty: TextView
    private lateinit var chipGroupCategory: ChipGroup
    private lateinit var searchView: SearchView

    // Pixabay image categories
    private val categories = listOf(
        "" to "All",
        "animals" to "Animals",
        "nature" to "Nature",
        "fashion" to "Fashion",
        "science" to "Science",
        "backgrounds" to "Backgrounds",
        "architecture" to "Architecture",
        "food" to "Food & Drink",
        "sports" to "Sports",
        "transportation" to "Transport",
        "travel" to "Travel",
        "people" to "People"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.title = "Image Gallery"

        initViews()
        setupSearchView()
        setupCategoryChips()
        setupRecyclerView()
        observeImages()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.recycler_view_gallery)
        swipeRefreshLayout = findViewById(R.id.swipe_refresh_layout)
        progressBar = findViewById(R.id.progress_bar_initial)
        tvEmpty = findViewById(R.id.tv_empty)
        chipGroupCategory = findViewById(R.id.chip_group_category)

        swipeRefreshLayout.setColorSchemeResources(R.color.primary, R.color.accent)
        swipeRefreshLayout.setOnRefreshListener {
            galleryAdapter.refresh()
        }
    }

    /**
     * Lab3 Homework - Smart Search (Slide 43)
     * Query flows into ViewModel which debounces and triggers paging
     */
    private fun setupSearchView() {
        searchView = findViewById(R.id.search_view)
        searchView.queryHint = "Search images or objects..."

        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                viewModel.setSearchQuery(query ?: "")
                searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                // Smart Search: ViewModel debounces this automatically
                viewModel.setSearchQuery(newText ?: "")
                return true
            }
        })
    }

    private fun setupCategoryChips() {
        categories.forEach { (key, label) ->
            val chip = Chip(this).apply {
                text = label
                isCheckable = true
                isChecked = key.isEmpty() // "All" is checked by default
                chipBackgroundColor = resources.getColorStateList(R.color.chip_background_selector, theme)
                setTextColor(resources.getColorStateList(R.color.chip_text_selector, theme))
            }
            chip.setOnClickListener {
                viewModel.setCategory(key)
                searchView.setQuery("", false)
                searchView.clearFocus()
            }
            chipGroupCategory.addView(chip)
        }
        chipGroupCategory.isSingleSelection = true
    }

    private fun setupRecyclerView() {
        galleryAdapter = ImageGalleryAdapter { processedImage ->
            openImageDetail(processedImage)
        }

        val gridLayoutManager = GridLayoutManager(this, 2).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int {
                    // Full width for load state items
                    return if (position == galleryAdapter.itemCount) 2 else 1
                }
            }
        }

        recyclerView.apply {
            layoutManager = gridLayoutManager
            adapter = galleryAdapter.withLoadStateFooter(
                GalleryLoadStateAdapter { galleryAdapter.retry() }
            )
            setHasFixedSize(true)
        }

        // Observe load states
        galleryAdapter.addLoadStateListener { loadStates ->
            val isLoading = loadStates.refresh is LoadState.Loading
            val isEmpty = galleryAdapter.itemCount == 0

            progressBar.visibility = if (isLoading && isEmpty) View.VISIBLE else View.GONE
            swipeRefreshLayout.isRefreshing = isLoading && !isEmpty

            when (val refresh = loadStates.refresh) {
                is LoadState.Error -> {
                    tvEmpty.visibility = View.VISIBLE
                    tvEmpty.text = "Error: ${refresh.error.message}\nCheck your API key."
                }
                is LoadState.NotLoading -> {
                    if (isEmpty) {
                        tvEmpty.visibility = View.VISIBLE
                        tvEmpty.text = "No images found.\nTry a different search term."
                    } else {
                        tvEmpty.visibility = View.GONE
                    }
                }
                else -> tvEmpty.visibility = View.GONE
            }
        }
    }

    /**
     * Collect paged data from ViewModel and submit to adapter
     */
    private fun observeImages() {
        lifecycleScope.launch {
            viewModel.images.collectLatest { pagingData ->
                galleryAdapter.submitData(pagingData)
            }
        }
    }

    private fun openImageDetail(processedImage: ProcessedImage) {
        val intent = ImageDetailActivity.newIntent(this, processedImage)
        startActivity(intent)
    }
}
