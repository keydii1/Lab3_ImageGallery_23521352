package com.lab3.imagegallery.ui

import android.app.DownloadManager
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import coil.ImageLoader
import coil.load
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.lab3.imagegallery.R
import com.lab3.imagegallery.database.AppDatabase
import com.lab3.imagegallery.database.FavoriteEntity
import com.lab3.imagegallery.model.ImageItem
import com.lab3.imagegallery.model.ProcessedImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Premium Detail Screen for a single image, utilizing collapsing toolbars,
 * parallax image folding, interactive ZoomableImageView, full metadata statistics,
 * offline Room bookmark saving, Sharing chooser, DownloadManager, and WallpaperSetter dialogs.
 */
class ImageDetailActivity : AppCompatActivity() {

    private var isFavorite = false
    private lateinit var fabFavorite: FloatingActionButton

    companion object {
        private const val EXTRA_IMAGE_ID = "extra_image_id"
        private const val EXTRA_IMAGE_URL = "extra_image_url"
        private const val EXTRA_LARGE_URL = "extra_large_url"
        private const val EXTRA_USER = "extra_user"
        private const val EXTRA_TAGS = "extra_tags"
        private const val EXTRA_LIKES = "extra_likes"
        private const val EXTRA_DOWNLOADS = "extra_downloads"
        private const val EXTRA_COMMENTS = "extra_comments"
        private const val EXTRA_LABELS = "extra_labels"
        private const val EXTRA_DOMINANT = "extra_dominant"

        fun newIntent(context: Context, item: ProcessedImage): Intent {
            return Intent(context, ImageDetailActivity::class.java).apply {
                putExtra(EXTRA_IMAGE_ID, item.imageItem.id)
                putExtra(EXTRA_IMAGE_URL, item.imageItem.webformatUrl)
                putExtra(EXTRA_LARGE_URL, item.imageItem.largeImageUrl)
                putExtra(EXTRA_USER, item.imageItem.user)
                putExtra(EXTRA_TAGS, item.imageItem.tags)
                putExtra(EXTRA_LIKES, item.imageItem.likes)
                putExtra(EXTRA_DOWNLOADS, item.imageItem.downloads)
                putExtra(EXTRA_COMMENTS, item.imageItem.comments)
                putExtra(EXTRA_LABELS, item.detectedLabels.toTypedArray())
                putExtra(EXTRA_DOMINANT, item.dominantLabel)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_image_detail)

        setSupportActionBar(findViewById(R.id.toolbar_detail))
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = ""
        }

        // Get data from intent
        val imageId = intent.getLongExtra(EXTRA_IMAGE_ID, -1)
        val webformatUrl = intent.getStringExtra(EXTRA_IMAGE_URL) ?: ""
        val largeImageUrl = intent.getStringExtra(EXTRA_LARGE_URL) ?: webformatUrl
        val user = intent.getStringExtra(EXTRA_USER) ?: ""
        val tags = intent.getStringExtra(EXTRA_TAGS) ?: ""
        val likes = intent.getIntExtra(EXTRA_LIKES, 0)
        val downloads = intent.getIntExtra(EXTRA_DOWNLOADS, 0)
        val comments = intent.getIntExtra(EXTRA_COMMENTS, 0)
        val labels = intent.getStringArrayExtra(EXTRA_LABELS) ?: emptyArray()
        val dominantLabel = intent.getStringExtra(EXTRA_DOMINANT) ?: ""

        // Reconstruct ProcessedImage object for database additions
        val reconstructedItem = ProcessedImage(
            imageItem = ImageItem(
                id = imageId, pageUrl = "", type = "photo", tags = tags, previewUrl = webformatUrl,
                previewWidth = 0, previewHeight = 0, webformatUrl = webformatUrl, webformatWidth = 0, webformatHeight = 0,
                largeImageUrl = largeImageUrl, imageWidth = 0, imageHeight = 0, downloads = downloads, likes = likes,
                comments = comments, userId = 0, user = user, userImageUrl = ""
            ),
            detectedLabels = labels.toList(),
            dominantLabel = dominantLabel,
            confidence = 1.0f,
            isProcessed = labels.isNotEmpty()
        )

        // Bind views
        val ivDetail: ZoomableImageView = findViewById(R.id.iv_detail_image)
        val tvUser: TextView = findViewById(R.id.tv_detail_user)
        val tvLikes: TextView = findViewById(R.id.tv_detail_likes)
        val tvDownloads: TextView = findViewById(R.id.tv_detail_downloads)
        val tvViews: TextView = findViewById(R.id.tv_detail_views)
        val tvAiTitle: TextView = findViewById(R.id.tv_ai_title)
        val chipGroupLabels: ChipGroup = findViewById(R.id.chip_group_labels)
        val chipGroupTags: ChipGroup = findViewById(R.id.chip_group_tags)
        fabFavorite = findViewById(R.id.fab_favorite)

        val btnShare: View = findViewById(R.id.btn_share)
        val btnDownload: View = findViewById(R.id.btn_download)
        val btnWallpaper: View = findViewById(R.id.btn_wallpaper)

        // Setup Shimmer loader
        val shimmer = ShimmerDrawable()
        ivDetail.load(largeImageUrl) {
            crossfade(true)
            placeholder(shimmer)
            error(R.drawable.placeholder_image)
        }

        tvUser.text = user
        tvLikes.text = "$likes Likes"
        tvDownloads.text = "$downloads Saves"
        tvViews.text = "$comments Comments"

        // Setup AI labels chips
        if (labels.isNotEmpty()) {
            tvAiTitle.visibility = View.VISIBLE
            chipGroupLabels.visibility = View.VISIBLE
            labels.forEach { label ->
                val chip = Chip(this).apply {
                    text = label
                    isClickable = true
                    chipBackgroundColor = resources.getColorStateList(R.color.chip_ai_background, theme)
                    setTextColor(resources.getColorStateList(R.color.text_primary, theme))
                    setOnClickListener {
                        searchInMain(label)
                    }
                }
                chipGroupLabels.addView(chip)
            }
        }

        // Setup Tags chips
        tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { tag ->
            val chip = Chip(this).apply {
                text = tag
                isClickable = true
                chipBackgroundColor = resources.getColorStateList(R.color.surface_card, theme)
                setTextColor(resources.getColorStateList(R.color.text_secondary, theme))
                setOnClickListener {
                    searchInMain(tag)
                }
            }
            chipGroupTags.addView(chip)
        }

        // Check favorite status from local DB
        val favoriteDao = AppDatabase.getInstance(this).favoriteDao()
        lifecycleScope.launch {
            isFavorite = favoriteDao.isFavorite(imageId)
            updateFavoriteFab()
        }

        fabFavorite.setOnClickListener {
            lifecycleScope.launch {
                if (isFavorite) {
                    favoriteDao.deleteFavoriteById(imageId)
                    isFavorite = false
                    Toast.makeText(this@ImageDetailActivity, "Removed from Bookmarks", Toast.LENGTH_SHORT).show()
                } else {
                    favoriteDao.insertFavorite(FavoriteEntity.fromProcessedImage(reconstructedItem))
                    isFavorite = true
                    Toast.makeText(this@ImageDetailActivity, "Saved to Bookmarks", Toast.LENGTH_SHORT).show()
                }
                updateFavoriteFab()
            }
        }

        // Actions
        btnShare.setOnClickListener {
            shareImageLink(largeImageUrl)
        }

        btnDownload.setOnClickListener {
            downloadImage(largeImageUrl, imageId)
        }

        btnWallpaper.setOnClickListener {
            showWallpaperDialog(largeImageUrl)
        }
    }

    private fun updateFavoriteFab() {
        if (isFavorite) {
            fabFavorite.setImageResource(R.drawable.ic_heart_filled)
            fabFavorite.imageTintList = resources.getColorStateList(R.color.error, theme)
        } else {
            fabFavorite.setImageResource(R.drawable.ic_heart_outline)
            fabFavorite.imageTintList = resources.getColorStateList(R.color.white, theme)
        }
    }

    private fun searchInMain(query: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("extra_search_query", query)
        }
        startActivity(intent)
        finish()
    }

    private fun shareImageLink(url: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Pixabay Image")
            putExtra(Intent.EXTRA_TEXT, "Check out this beautiful image: $url")
        }
        startActivity(Intent.createChooser(shareIntent, "Share Image Link"))
    }

    private fun downloadImage(url: String, id: Long) {
        try {
            val downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle("Gallery Image $id")
                setDescription("Downloading from Pixabay API...")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "pixabay_$id.jpg")
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
            }
            downloadManager.enqueue(request)
            Toast.makeText(this, "Download started...", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to download: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showWallpaperDialog(url: String) {
        val options = arrayOf("Home Screen", "Lock Screen", "Both Screens")
        MaterialAlertDialogBuilder(this)
            .setTitle("Set Wallpaper")
            .setItems(options) { dialog, which ->
                val target = when (which) {
                    0 -> WallpaperManager.FLAG_SYSTEM
                    1 -> WallpaperManager.FLAG_LOCK
                    else -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                setWallpaper(url, target)
                dialog.dismiss()
            }
            .show()
    }

    private fun setWallpaper(imageUrl: String, which: Int) {
        Toast.makeText(this, "Setting wallpaper... Please wait.", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val loader = ImageLoader(this@ImageDetailActivity)
                val request = ImageRequest.Builder(this@ImageDetailActivity)
                    .data(imageUrl)
                    .allowHardware(false) // Required for wallpaper conversion
                    .build()
                val result = loader.execute(request)
                if (result is SuccessResult) {
                    val bitmap = (result.drawable as BitmapDrawable).bitmap
                    val wallpaperManager = WallpaperManager.getInstance(this@ImageDetailActivity)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        wallpaperManager.setBitmap(bitmap, null, true, which)
                    } else {
                        wallpaperManager.setBitmap(bitmap)
                    }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@ImageDetailActivity, "Wallpaper set successfully!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@ImageDetailActivity, "Failed to decode image.", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@ImageDetailActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
