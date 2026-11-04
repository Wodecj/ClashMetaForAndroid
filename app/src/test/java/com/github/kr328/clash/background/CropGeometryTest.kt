// SPDX-License-Identifier: GPL-3.0-or-later
package com.github.kr328.clash.background

import org.junit.Assert.assertEquals
import org.junit.Test

class CropGeometryTest {
    @Test fun zoomUnlocksBothDirectionsAndClampsToFillAndFourTimes() {
        val zoomed = cropGeometry(2000, 1000, 500, 1000, 2f)
        assertEquals(3500f, zoomed.overflowX, 0.001f)
        assertEquals(1000f, zoomed.overflowY, 0.001f)
        assertEquals(0.4f, zoomed.panY(0.5f, 100f), 0.001f)
        assertEquals(1f, cropGeometry(2000, 1000, 500, 1000, 0.1f).scale, 0.001f)
        assertEquals(4f, cropGeometry(2000, 1000, 500, 1000, 9f).scale, 0.001f)
    }

    @Test fun pinchKeepsTheImagePointUnderMovingFingers() {
        val before = cropGeometry(1000, 2000, 400, 400)
        val after = cropGeometry(1000, 2000, 400, 400, 2f)
        val x = scaledCropPosition(0.5f, before.overflowX, after.overflowX, 2f, 160f, 180f)
        val y = scaledCropPosition(0.5f, before.overflowY, after.overflowY, 2f, 200f, 220f)
        assertEquals((160f + before.overflowX * 0.5f) / before.scale,
            (180f + after.overflowX * x) / after.scale, 0.001f)
        assertEquals((200f + before.overflowY * 0.5f) / before.scale,
            (220f + after.overflowY * y) / after.scale, 0.001f)
    }

    @Test fun zoomBackToFillAndPinchingAtEdgesCannotExposeBlankSpace() {
        assertEquals(0.5f, scaledCropPosition(0f, 400f, 0f, 0.5f, 100f, 100f), 0.001f)
        assertEquals(0f, scaledCropPosition(0f, 400f, 100f, 0.5f, 0f, 400f), 0.001f)
        assertEquals(1f, scaledCropPosition(1f, 400f, 100f, 0.5f, 400f, 0f), 0.001f)
    }

    @Test fun zoomedPreviewMatchesFullSizePosition() {
        val preview = cropGeometry(2000, 1000, 200, 400, 2f)
        val full = cropGeometry(2000, 1000, 500, 1000, 2f)
        assertEquals(preview.panX(0.5f, 40f), full.panX(0.5f, 100f), 0.001f)
        assertEquals(preview.panY(0.5f, 40f), full.panY(0.5f, 100f), 0.001f)
    }

    @Test fun wideImagePansHorizontallyWithoutExposingEmptyEdges() {
        val geometry = cropGeometry(2000, 1000, 500, 1000)
        assertEquals(1500f, geometry.overflowX, 0.001f)
        assertEquals(0f, geometry.overflowY, 0.001f)
        assertEquals(0f, geometry.panX(0.5f, 2000f), 0.001f)
        assertEquals(1f, geometry.panX(0.5f, -2000f), 0.001f)
        assertEquals(0.5f, geometry.panY(0.5f, 100f), 0.001f)
    }

    @Test fun previewAndFullSizeViewportKeepTheSameCrop() {
        val preview = cropGeometry(1000, 2000, 400, 400)
        val full = cropGeometry(1000, 2000, 1000, 1000)
        assertEquals(preview.panY(0.5f, 80f), full.panY(0.5f, 200f), 0.001f)
        assertEquals(0.3f, preview.panY(0.5f, 80f), 0.001f)
        assertEquals(0.5f, preview.panX(0.5f, 80f), 0.001f)
    }

    @Test fun matchingAspectRatioHasNoCroppingOrPanning() {
        val geometry = cropGeometry(1000, 2000, 500, 1000)
        assertEquals(0.5f, geometry.scale, 0.001f)
        assertEquals(0f, geometry.overflowX, 0.001f)
        assertEquals(0f, geometry.overflowY, 0.001f)
        assertEquals(0.5f, geometry.panY(0.5f, 10000f), 0.001f)
    }
}
