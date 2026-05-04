package com.lab3.imagegallery.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.paging.LoadState
import androidx.paging.LoadStateAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lab3.imagegallery.R

/**
 * LoadStateAdapter showing loading/error states at bottom of gallery
 */
class GalleryLoadStateAdapter(
    private val retry: () -> Unit
) : LoadStateAdapter<GalleryLoadStateAdapter.LoadStateViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, loadState: LoadState): LoadStateViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_load_state, parent, false)
        return LoadStateViewHolder(view, retry)
    }

    override fun onBindViewHolder(holder: LoadStateViewHolder, loadState: LoadState) {
        holder.bind(loadState)
    }

    class LoadStateViewHolder(
        itemView: View,
        retry: () -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val progressBar: ProgressBar = itemView.findViewById(R.id.progress_bar)
        private val tvError: TextView = itemView.findViewById(R.id.tv_error_message)
        private val btnRetry: Button = itemView.findViewById(R.id.btn_retry)

        init {
            btnRetry.setOnClickListener { retry() }
        }

        fun bind(loadState: LoadState) {
            progressBar.visibility = if (loadState is LoadState.Loading) View.VISIBLE else View.GONE
            tvError.visibility = if (loadState is LoadState.Error) View.VISIBLE else View.GONE
            btnRetry.visibility = if (loadState is LoadState.Error) View.VISIBLE else View.GONE

            if (loadState is LoadState.Error) {
                tvError.text = loadState.error.message
            }
        }
    }
}
