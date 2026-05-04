package com.lab3.imagegallery.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import coil.load
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.lab3.imagegallery.R
import com.lab3.imagegallery.model.ProcessedImage

/**
 * Detail screen for a single gallery image
 * Shows: full-res image, ML Kit detected labels, image metadata, tags
 */
class ImageDetailActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_PROCESSED_IMAGE = "extra_processed_image"
        private const val EXTRA_IMAGE_ID = "extra_image_id"
        private const val EXTRA_IMAGE_URL = "extra_image_url"
        private const val EXTRA_LARGE_URL = "extra_large_url"
        private const val EXTRA_USER = "extra_user"
        private const val EXTRA_TAGS = "extra_tags"
        private const val EXTRA_LIKES = "extra_likes"
        private const val EXTRA_DOWNLOADS = "extra_downloads"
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
        val imageUrl = intent.getStringExtra(EXTRA_LARGE_URL)
            ?: intent.getStringExtra(EXTRA_IMAGE_URL) ?: ""
        val user = intent.getStringExtra(EXTRA_USER) ?: ""
        val tags = intent.getStringExtra(EXTRA_TAGS) ?: ""
        val likes = intent.getIntExtra(EXTRA_LIKES, 0)
        val downloads = intent.getIntExtra(EXTRA_DOWNLOADS, 0)
        val labels = intent.getStringArrayExtra(EXTRA_LABELS) ?: emptyArray()
        val dominantLabel = intent.getStringExtra(EXTRA_DOMINANT) ?: ""

        // Bind views
        val ivDetail: ImageView = findViewById(R.id.iv_detail_image)
        val tvUser: TextView = findViewById(R.id.tv_detail_user)
        val tvStats: TextView = findViewById(R.id.tv_detail_stats)
        val tvTags: TextView = findViewById(R.id.tv_detail_tags)
        val tvAiTitle: TextView = findViewById(R.id.tv_ai_title)
        val chipGroupLabels: ChipGroup = findViewById(R.id.chip_group_labels)

        // Load full-res image
        ivDetail.load(imageUrl) {
            crossfade(true)
            placeholder(R.drawable.placeholder_image)
        }

        tvUser.text = "📷 $user"
        tvStats.text = "♥ $likes likes  •  ⬇ $downloads downloads"
        tvTags.text = "🏷 $tags"

        // Show ML Kit detection results
        if (labels.isNotEmpty()) {
            tvAiTitle.visibility = View.VISIBLE
            tvAiTitle.text = "🤖 AI Detected: $dominantLabel"
            chipGroupLabels.visibility = View.VISIBLE

            labels.forEach { label ->
                val chip = Chip(this).apply {
                    text = label
                    isClickable = false
                    chipBackgroundColor = resources.getColorStateList(R.color.chip_ai_background, theme)
                }
                chipGroupLabels.addView(chip)
            }
        } else {
            tvAiTitle.visibility = View.GONE
            chipGroupLabels.visibility = View.GONE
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
