// SPDX-License-Identifier: GPL-3.0-or-later
package com.github.kr328.clash.background

import org.junit.Assert.assertEquals
import org.junit.Test

class CropGeometryTest {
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
