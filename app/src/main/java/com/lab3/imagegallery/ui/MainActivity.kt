package com.lab3.imagegallery.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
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
 */
class MainActivity : AppCompatActivity() {

    private val viewModel: GalleryViewModel by viewModels()
    private lateinit var galleryAdapter: ImageGalleryAdapter

    // UI components
    private lateinit var recyclerView: RecyclerView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var layoutEmpty: View
    private lateinit var tvEmpty: TextView
    private lateinit var ivEmptyIcon: ImageView
    private lateinit var chipGroupCategory: ChipGroup
    private lateinit var chipFavorites: Chip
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
        supportActionBar?.title = "AI Image Gallery"

        initViews()
        setupSearchView()
        setupCategoryChips()
        setupFavoritesChip()
        setupRecyclerView()
        observeImages()
        observeFavoriteIds()
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        intent.getStringExtra("extra_search_query")?.let { query ->
            chipFavorites.isChecked = false
            chipGroupCategory.clearCheck()
            viewModel.setSearchQuery(query)
            searchView.setQuery(query, false)
            searchView.clearFocus()
        }
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.recycler_view_gallery)
        swipeRefreshLayout = findViewById(R.id.swipe_refresh_layout)
        progressBar = findViewById(R.id.progress_bar_initial)
        layoutEmpty = findViewById(R.id.layout_empty)
        tvEmpty = findViewById(R.id.tv_empty)
        ivEmptyIcon = findViewById(R.id.iv_empty_icon)
        chipGroupCategory = findViewById(R.id.chip_group_category)
        chipFavorites = findViewById(R.id.chip_favorites)

        swipeRefreshLayout.setColorSchemeResources(R.color.accent, R.color.primary)
        swipeRefreshLayout.setOnRefreshListener {
            galleryAdapter.refresh()
        }
    }

    private fun setupSearchView() {
        searchView = findViewById(R.id.search_view)
        searchView.queryHint = "Search images or objects..."

        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                chipFavorites.isChecked = false
                viewModel.setSearchQuery(query ?: "")
                searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                if (newText != null) {
                    if (newText.isNotEmpty()) {
                        chipFavorites.isChecked = false
                    }
                    viewModel.setSearchQuery(newText)
                }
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
                chipFavorites.isChecked = false
                viewModel.setCategory(key)
                searchView.setQuery("", false)
                searchView.clearFocus()
            }
            chipGroupCategory.addView(chip)
        }
        chipGroupCategory.isSingleSelection = true
    }

    private fun setupFavoritesChip() {
        chipFavorites.setOnClickListener {
            val isChecked = chipFavorites.isChecked
            viewModel.setFavoritesOnly(isChecked)
            if (isChecked) {
                chipGroupCategory.clearCheck()
                searchView.setQuery("", false)
                searchView.clearFocus()
            } else {
                // Check "All" chip by default
                (chipGroupCategory.getChildAt(0) as? Chip)?.isChecked = true
                viewModel.setCategory("")
            }
        }
    }

    private fun setupRecyclerView() {
        galleryAdapter = ImageGalleryAdapter(
            onFavoriteClick = { processedImage ->
                viewModel.toggleFavorite(processedImage)
            },
            onImageClick = { processedImage ->
                openImageDetail(processedImage)
            }
        )

        val gridLayoutManager = GridLayoutManager(this, 2).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int {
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

        galleryAdapter.addLoadStateListener { loadStates ->
            val isLoading = loadStates.refresh is LoadState.Loading
            val isEmpty = galleryAdapter.itemCount == 0

            progressBar.visibility = if (isLoading && isEmpty) View.VISIBLE else View.GONE
            swipeRefreshLayout.isRefreshing = isLoading && !isEmpty

            when (val refresh = loadStates.refresh) {
                is LoadState.Error -> {
                    layoutEmpty.visibility = View.VISIBLE
                    ivEmptyIcon.setImageResource(R.drawable.ic_gallery)
                    tvEmpty.text = "Error: ${refresh.error.message}\nCheck your internet or API key."
                }
                is LoadState.NotLoading -> {
                    if (isEmpty) {
                        layoutEmpty.visibility = View.VISIBLE
                        if (chipFavorites.isChecked) {
                            ivEmptyIcon.setImageResource(R.drawable.ic_heart_filled)
                            tvEmpty.text = "No bookmarked images yet.\nTap the heart icon on any image to save it!"
                        } else {
                            ivEmptyIcon.setImageResource(R.drawable.ic_gallery)
                            tvEmpty.text = "No images found.\nTry a different search term."
                        }
                    } else {
                        layoutEmpty.visibility = View.GONE
                    }
                }
                else -> layoutEmpty.visibility = View.GONE
            }
        }
    }

    private fun observeImages() {
        lifecycleScope.launch {
            viewModel.images.collectLatest { pagingData ->
                galleryAdapter.submitData(pagingData)
            }
        }
    }

    private fun observeFavoriteIds() {
        lifecycleScope.launch {
            viewModel.favoriteIds.collectLatest { ids ->
                galleryAdapter.setFavoriteIds(ids)
            }
        }
    }

    private fun openImageDetail(processedImage: ProcessedImage) {
        val intent = ImageDetailActivity.newIntent(this, processedImage)
        startActivity(intent)
    }
}
