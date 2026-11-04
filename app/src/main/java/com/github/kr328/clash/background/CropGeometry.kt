// SPDX-License-Identifier: GPL-3.0-or-later
package com.github.kr328.clash.background

import kotlin.math.max

internal data class CropGeometry(val scale: Float, val overflowX: Float, val overflowY: Float) {
    fun panX(position: Float, distance: Float): Float = pan(position, distance, overflowX)
    fun panY(position: Float, distance: Float): Float = pan(position, distance, overflowY)

    private fun pan(position: Float, distance: Float, overflow: Float): Float =
        if (overflow < 0.01f) position else (position - distance / overflow).coerceIn(0f, 1f)
}

internal fun cropGeometry(imageWidth: Int, imageHeight: Int, width: Int, height: Int, zoom: Float = 1f): CropGeometry {
    val scale = max(width.toFloat() / imageWidth, height.toFloat() / imageHeight) * zoom.coerceIn(1f, 4f)
    return CropGeometry(scale, max(0f, imageWidth * scale - width), max(0f, imageHeight * scale - height))
}

internal fun scaledCropPosition(position: Float, oldOverflow: Float, newOverflow: Float,
    ratio: Float, oldFocus: Float, newFocus: Float): Float =
    if (newOverflow < 0.01f) 0.5f else
        (((oldFocus + oldOverflow * position) * ratio - newFocus) / newOverflow).coerceIn(0f, 1f)
