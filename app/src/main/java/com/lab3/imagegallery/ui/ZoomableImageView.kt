package com.lab3.imagegallery.ui

import android.content.Context
import android.graphics.Matrix
import android.graphics.PointF
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.appcompat.widget.AppCompatImageView

/**
 * Custom ImageView supporting Pinch-to-Zoom, Translation Dragging, and Double-Tap Zoom gestures
 */
class ZoomableImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private var matrixValue = Matrix()
    private var mode = NONE

    private var last = PointF()
    private var start = PointF()
    private var minScale = 1f
    private var maxScale = 4f
    private var m = FloatArray(9)

    private var redundantXSpace = 0f
    private var redundantYSpace = 0f
    private var widthValue = 0f
    private var heightValue = 0f
    private var saveScale = 1f
    private var origWidth = 0f
    private var origHeight = 0f

    private var mScaleDetector: ScaleGestureDetector
    private var mGestureDetector: GestureDetector

    companion object {
        private const val NONE = 0
        private const val DRAG = 1
        private const val ZOOM = 2
        private const val CLICK = 3
    }

    init {
        super.setClickable(true)
        mScaleDetector = ScaleGestureDetector(context, ScaleListener())
        mGestureDetector = GestureDetector(context, GestureListener())
        matrixValue = Matrix()
        imageMatrix = matrixValue
        scaleType = ScaleType.MATRIX

        setOnTouchListener { _, event ->
            mScaleDetector.onTouchEvent(event)
            mGestureDetector.onTouchEvent(event)
            val curr = PointF(event.x, event.y)

            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    last.set(curr)
                    start.set(last)
                    mode = DRAG
                }
                MotionEvent.ACTION_MOVE -> {
                    if (mode == DRAG) {
                        val deltaX = curr.x - last.x
                        val deltaY = curr.y - last.y
                        val fixTransX = getFixDragTrans(deltaX, widthValue, origWidth * saveScale)
                        val fixTransY = getFixDragTrans(deltaY, heightValue, origHeight * saveScale)
                        matrixValue.postTranslate(fixTransX, fixTransY)
                        fixTrans()
                        last.set(curr.x, curr.y)
                    }
                }
                MotionEvent.ACTION_UP -> {
                    mode = NONE
                    val xDiff = Math.abs(curr.x - start.x).toInt()
                    val yDiff = Math.abs(curr.y - start.y).toInt()
                    if (xDiff < CLICK && yDiff < CLICK) {
                        performClick()
                    }
                }
                MotionEvent.ACTION_POINTER_UP -> {
                    mode = NONE
                }
            }
            imageMatrix = matrixValue
            invalidate()
            true
        }
    }

    private inner class GestureListener : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
            val targetScale = if (saveScale > 1f) 1f else 3f
            val doubleTapScale = targetScale / saveScale
            saveScale = targetScale
            matrixValue.postScale(doubleTapScale, doubleTapScale, e.x, e.y)
            fixTrans()
            imageMatrix = matrixValue
            invalidate()
            return true
        }
    }

    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
            mode = ZOOM
            return true
        }

        override fun onScale(detector: ScaleGestureDetector): Boolean {
            var mScaleFactor = detector.scaleFactor
            val origScale = saveScale
            saveScale *= mScaleFactor
            if (saveScale > maxScale) {
                saveScale = maxScale
                mScaleFactor = maxScale / origScale
            } else if (saveScale < minScale) {
                saveScale = minScale
                mScaleFactor = minScale / origScale
            }

            if (origWidth * saveScale <= widthValue || origHeight * saveScale <= heightValue) {
                matrixValue.postScale(mScaleFactor, mScaleFactor, widthValue / 2, heightValue / 2)
            } else {
                matrixValue.postScale(mScaleFactor, mScaleFactor, detector.focusX, detector.focusY)
            }
            fixTrans()
            return true
        }
    }

    private fun fixTrans() {
        matrixValue.getValues(m)
        val transX = m[Matrix.MTRANS_X]
        val transY = m[Matrix.MTRANS_Y]
        val fixTransX = getFixTrans(transX, widthValue, origWidth * saveScale)
        val fixTransY = getFixTrans(transY, heightValue, origHeight * saveScale)
        if (fixTransX != 0f || fixTransY != 0f) {
            matrixValue.postTranslate(fixTransX, fixTransY)
        }
    }

    private fun getFixTrans(trans: Float, viewSize: Float, contentSize: Float): Float {
        val minTrans: Float
        val maxTrans: Float

        if (contentSize <= viewSize) {
            minTrans = 0f
            maxTrans = viewSize - contentSize
        } else {
            minTrans = viewSize - contentSize
            maxTrans = 0f
        }

        if (trans < minTrans) return -trans + minTrans
        if (trans > maxTrans) return -trans + maxTrans
        return 0f
    }

    private fun getFixDragTrans(delta: Float, viewSize: Float, contentSize: Float): Float {
        if (contentSize <= viewSize) {
            return 0f
        }
        return delta
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        widthValue = MeasureSpec.getSize(widthMeasureSpec).toFloat()
        heightValue = MeasureSpec.getSize(heightMeasureSpec).toFloat()

        if (drawable == null || drawable.intrinsicWidth == 0 || drawable.intrinsicHeight == 0) return

        val drawableWidth = drawable.intrinsicWidth
        val drawableHeight = drawable.intrinsicHeight

        val scaleX = widthValue / drawableWidth
        val scaleY = heightValue / drawableHeight
        val scale = Math.min(scaleX, scaleY)
        matrixValue.setScale(scale, scale)

        redundantYSpace = heightValue - scale * drawableHeight
        redundantXSpace = widthValue - scale * drawableWidth
        redundantYSpace /= 2
        redundantXSpace /= 2

        matrixValue.postTranslate(redundantXSpace, redundantYSpace)

        origWidth = widthValue - 2 * redundantXSpace
        origHeight = heightValue - 2 * redundantYSpace
        imageMatrix = matrixValue
    }
}
