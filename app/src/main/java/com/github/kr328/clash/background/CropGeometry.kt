// SPDX-License-Identifier: GPL-3.0-or-later
package com.github.kr328.clash.background

import kotlin.math.max

internal data class CropGeometry(val scale: Float, val overflowX: Float, val overflowY: Float) {
    fun panX(position: Float, distance: Float): Float = pan(position, distance, overflowX)
    fun panY(position: Float, distance: Float): Float = pan(position, distance, overflowY)

    private fun pan(position: Float, distance: Float, overflow: Float): Float =
        if (overflow < 0.01f) position else (position - distance / overflow).coerceIn(0f, 1f)
}

internal fun cropGeometry(imageWidth: Int, imageHeight: Int, width: Int, height: Int): CropGeometry {
    val scale = max(width.toFloat() / imageWidth, height.toFloat() / imageHeight)
    return CropGeometry(scale, max(0f, imageWidth * scale - width), max(0f, imageHeight * scale - height))
}
