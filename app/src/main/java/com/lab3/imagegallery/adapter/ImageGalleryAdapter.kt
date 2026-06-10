package com.lab3.imagegallery.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.RoundedCornersTransformation
import com.lab3.imagegallery.R
import com.lab3.imagegallery.model.ProcessedImage
import com.lab3.imagegallery.ui.ShimmerDrawable

/**
 * Lab3 Homework - Adapter with local favorites integration
 *
 * Displays gallery images in a grid with:
 * - Object detection labels (from ML Kit)
 * - Dominant label badge
 * - Image metadata (user, likes)
 * - Inline Bookmark/Favorite toggle button
 * - Animated ShimmerDrawable loading placeholder
 *
 * Uses ViewHolder pattern for performance
 */
class ImageGalleryAdapter(
    private val onFavoriteClick: (ProcessedImage) -> Unit,
    private val onImageClick: (ProcessedImage) -> Unit
) : PagingDataAdapter<ProcessedImage, ImageGalleryAdapter.GalleryViewHolder>(DIFF_CALLBACK) {

    private var favoriteIds: List<Long> = emptyList()

    /**
     * Update the list of favorited image IDs and refresh the list UI
     */
    fun setFavoriteIds(ids: List<Long>) {
        this.favoriteIds = ids
        notifyDataSetChanged()
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<ProcessedImage>() {
            override fun areItemsTheSame(oldItem: ProcessedImage, newItem: ProcessedImage): Boolean {
                return oldItem.imageItem.id == newItem.imageItem.id
            }

            override fun areContentsTheSame(oldItem: ProcessedImage, newItem: ProcessedImage): Boolean {
                return oldItem == newItem
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GalleryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_gallery_image, parent, false)
        return GalleryViewHolder(view, onFavoriteClick)
    }

    override fun onBindViewHolder(holder: GalleryViewHolder, position: Int) {
        val item = getItem(position) ?: return
        val isFavorite = favoriteIds.contains(item.imageItem.id)
        holder.bind(item, isFavorite)
        holder.itemView.setOnClickListener { onImageClick(item) }
    }

    /**
     * ViewHolder - caches view references for performance
     */
    class GalleryViewHolder(
        itemView: View,
        private val onFavoriteClick: (ProcessedImage) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val ivImage: ImageView = itemView.findViewById(R.id.iv_gallery_image)
        private val tvDominantLabel: TextView = itemView.findViewById(R.id.tv_dominant_label)
        private val tvLabels: TextView = itemView.findViewById(R.id.tv_labels)
        private val tvUser: TextView = itemView.findViewById(R.id.tv_user)
        private val tvLikes: TextView = itemView.findViewById(R.id.tv_likes)
        private val viewAiBadge: View = itemView.findViewById(R.id.view_ai_badge)
        private val btnFavorite: ImageView = itemView.findViewById(R.id.btn_favorite)

        fun bind(item: ProcessedImage, isFavorite: Boolean) {
            // Setup animated shimmer loading placeholder
            val shimmer = ShimmerDrawable()
            
            // Load image with Coil
            ivImage.load(item.imageItem.webformatUrl) {
                crossfade(true)
                placeholder(shimmer)
                error(R.drawable.placeholder_image)
                transformations(RoundedCornersTransformation(16f))
            }

            // Show ML Kit results
            if (item.isProcessed && item.dominantLabel.isNotEmpty()) {
                tvDominantLabel.text = item.dominantLabel
                tvDominantLabel.visibility = View.VISIBLE
                viewAiBadge.visibility = View.VISIBLE

                if (item.detectedLabels.size > 1) {
                    tvLabels.text = item.labelsText
                    tvLabels.visibility = View.VISIBLE
                } else {
                    tvLabels.visibility = View.GONE
                }
            } else {
                tvDominantLabel.visibility = View.GONE
                tvLabels.visibility = View.GONE
                viewAiBadge.visibility = View.GONE
            }

            // Image metadata
            tvUser.text = item.imageItem.user
            tvLikes.text = "${item.imageItem.likes}"

            // Bookmark status
            if (isFavorite) {
                btnFavorite.setImageResource(R.drawable.ic_heart_filled)
            } else {
                btnFavorite.setImageResource(R.drawable.ic_heart_outline)
            }

            btnFavorite.setOnClickListener {
                onFavoriteClick(item)
            }
        }
    }
}
