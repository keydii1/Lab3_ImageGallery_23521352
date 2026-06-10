package com.lab3.imagegallery.ui

import android.animation.ValueAnimator
import android.graphics.*
import android.graphics.drawable.Drawable
import android.view.animation.LinearInterpolator

/**
 * Premium custom ShimmerDrawable designed to paint a shining metallic animation
 * as a placeholder during network image loading. Avoids heavy external library dependencies.
 */
class ShimmerDrawable : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var offset = 0f
    private val animator = ValueAnimator.ofFloat(-1f, 2f).apply {
        duration = 1200
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            offset = it.animatedValue as Float
            invalidateSelf()
        }
    }

    init {
        paint.style = Paint.Style.FILL
    }

    override fun draw(canvas: Canvas) {
        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()
        if (width <= 0 || height <= 0) return

        val startX = offset * width
        val endX = startX + width

        // Colors matching our obsidian-lavender theme
        val colors = intArrayOf(
            Color.parseColor("#1B142C"),
            Color.parseColor("#2F244C"),
            Color.parseColor("#1B142C")
        )
        val positions = floatArrayOf(0.0f, 0.5f, 1.0f)

        paint.shader = LinearGradient(
            startX, 0f, endX, 0f,
            colors, positions,
            Shader.TileMode.CLAMP
        )

        canvas.drawRect(bounds, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        if (!animator.isRunning) {
            animator.start()
        }
    }

    /**
     * Stop ValueAnimator loop to release memory resources
     */
    fun stopAnimation() {
        animator.cancel()
    }
}
