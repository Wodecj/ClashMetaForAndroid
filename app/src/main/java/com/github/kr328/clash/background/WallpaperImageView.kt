// SPDX-License-Identifier: GPL-3.0-or-later
package com.github.kr328.clash.background

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.widget.ImageView.ScaleType
import androidx.appcompat.widget.AppCompatImageView
import com.github.kr328.clash.design.model.BackgroundImageScale

internal class WallpaperImageView(
    context: Context,
    private val mode: BackgroundImageScale,
    x: Float,
    y: Float,
    zoom: Float = 1f,
    private val draggable: Boolean = false,
) : AppCompatImageView(context) {
    var cropX = x.coerceIn(0f, 1f)
        private set
    var cropY = y.coerceIn(0f, 1f)
        private set
    var cropZoom = zoom.coerceIn(1f, 4f)
        private set
    private var activePointer = -1
    private var lastX = 0f
    private var lastY = 0f
    private val cropMatrix = Matrix()
    private val scaleDetector by lazy {
        ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            private var focusX = 0f
            private var focusY = 0f

            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                focusX = detector.focusX
                focusY = detector.focusY
                return geometry() != null
            }

            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val before = geometry() ?: return false
                cropZoom = (cropZoom * detector.scaleFactor).coerceIn(1f, 4f)
                val after = geometry() ?: return false
                val ratio = after.scale / before.scale
                cropX = scaledCropPosition(cropX, before.overflowX, after.overflowX, ratio, focusX, detector.focusX)
                cropY = scaledCropPosition(cropY, before.overflowY, after.overflowY, ratio, focusY, detector.focusY)
                focusX = detector.focusX
                focusY = detector.focusY
                invalidate()
                return true
            }
        }).apply { isQuickScaleEnabled = false }
    }

    init {
        scaleType = when (mode) {
            BackgroundImageScale.Fit -> ScaleType.FIT_CENTER
            BackgroundImageScale.Fill -> ScaleType.MATRIX
            BackgroundImageScale.Stretch -> ScaleType.FIT_XY
        }
        isClickable = draggable
    }

    fun centerCrop() {
        cropX = 0.5f
        cropY = 0.5f
        cropZoom = 1f
        invalidate()
    }

    private fun geometry(): CropGeometry? {
        val image = drawable ?: return null
        if (image.intrinsicWidth <= 0 || image.intrinsicHeight <= 0 || width <= 0 || height <= 0) return null
        return cropGeometry(image.intrinsicWidth, image.intrinsicHeight, width, height, cropZoom)
    }

    override fun onDraw(canvas: Canvas) {
        if (mode == BackgroundImageScale.Fill) geometry()?.let {
            cropMatrix.setScale(it.scale, it.scale)
            cropMatrix.postTranslate(-it.overflowX * cropX, -it.overflowY * cropY)
            imageMatrix = cropMatrix
        }
        super.onDraw(canvas)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!draggable) return super.onTouchEvent(event)
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activePointer = event.getPointerId(0)
                lastX = event.x
                lastY = event.y
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(activePointer)
                if (event.pointerCount == 1 && !scaleDetector.isInProgress && index >= 0) {
                    val x = event.getX(index)
                    val y = event.getY(index)
                    geometry()?.let {
                        cropX = it.panX(cropX, x - lastX)
                        cropY = it.panY(cropY, y - lastY)
                    }
                    lastX = x
                    lastY = y
                    invalidate()
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                // Rebase to the surviving finger so returning to a drag does not jump.
                val index = if (event.actionIndex == 0) 1 else 0
                activePointer = event.getPointerId(index)
                lastX = event.getX(index)
                lastY = event.getY(index)
            }
            MotionEvent.ACTION_UP -> {
                activePointer = -1
                parent?.requestDisallowInterceptTouchEvent(false)
                performClick()
            }
            MotionEvent.ACTION_CANCEL -> {
                activePointer = -1
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()
}
