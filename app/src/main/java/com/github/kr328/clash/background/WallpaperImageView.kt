// SPDX-License-Identifier: GPL-3.0-or-later
package com.github.kr328.clash.background

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.view.MotionEvent
import android.widget.ImageView.ScaleType
import androidx.appcompat.widget.AppCompatImageView
import com.github.kr328.clash.design.model.BackgroundImageScale

internal class WallpaperImageView(
    context: Context,
    private val mode: BackgroundImageScale,
    x: Float,
    y: Float,
    private val draggable: Boolean = false,
) : AppCompatImageView(context) {
    var cropX = x.coerceIn(0f, 1f)
        private set
    var cropY = y.coerceIn(0f, 1f)
        private set
    private var lastX = 0f
    private var lastY = 0f
    private val cropMatrix = Matrix()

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
        invalidate()
    }

    private fun geometry(): CropGeometry? {
        val image = drawable ?: return null
        if (image.intrinsicWidth <= 0 || image.intrinsicHeight <= 0 || width <= 0 || height <= 0) return null
        return cropGeometry(image.intrinsicWidth, image.intrinsicHeight, width, height)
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
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                geometry()?.let {
                    cropX = it.panX(cropX, event.x - lastX)
                    cropY = it.panY(cropY, event.y - lastY)
                }
                lastX = event.x
                lastY = event.y
                invalidate()
            }
            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                performClick()
            }
            MotionEvent.ACTION_CANCEL -> parent?.requestDisallowInterceptTouchEvent(false)
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()
}
