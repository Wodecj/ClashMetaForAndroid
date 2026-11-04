// SPDX-License-Identifier: GPL-3.0-or-later
package com.github.kr328.clash.background

import android.app.Dialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.github.kr328.clash.design.R
import com.github.kr328.clash.design.model.BackgroundImageScale
import com.github.kr328.clash.design.util.resolveThemedColor

internal fun backgroundCropDialog(
    context: Context,
    bitmap: Bitmap,
    aspect: Float,
    x: Float,
    y: Float,
    zoom: Float,
    onSave: (Float, Float, Float) -> Unit,
): Dialog {
    val dialog = Dialog(context)
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
    val preview = WallpaperImageView(context, BackgroundImageScale.Fill, x, y, zoom, draggable = true).apply {
        setImageBitmap(bitmap)
        contentDescription = context.getString(R.string.background_crop_hint)
    }
    val root = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(context.resolveThemedColor(android.R.attr.windowBackground))
    }
    root.addView(TextView(context).apply {
        text = context.getString(R.string.background_crop_hint)
        setTextColor(context.resolveThemedColor(com.google.android.material.R.attr.colorOnSurface))
        val padding = (16 * resources.displayMetrics.density).toInt()
        setPadding(padding, padding, padding, padding)
    }, LinearLayout.LayoutParams(-1, -2))
    val viewport = object : FrameLayout(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val availableWidth = MeasureSpec.getSize(widthMeasureSpec)
            val availableHeight = MeasureSpec.getSize(heightMeasureSpec)
            val width = minOf(availableWidth, (availableHeight * aspect).toInt()).coerceAtLeast(1)
            val height = (width / aspect).toInt().coerceAtLeast(1)
            super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY))
        }
    }.apply { addView(preview, FrameLayout.LayoutParams(-1, -1)) }
    root.addView(FrameLayout(context).apply {
        setBackgroundColor(Color.BLACK)
        addView(viewport, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
    }, LinearLayout.LayoutParams(-1, 0, 1f))
    val actions = LinearLayout(context)
    fun button(label: Int, action: () -> Unit) {
        actions.addView(Button(context).apply {
            setText(label)
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(0, -2, 1f))
    }
    button(android.R.string.cancel) { dialog.dismiss() }
    button(R.string.background_crop_center) { preview.centerCrop() }
    button(R.string.background_crop_save) {
        dialog.dismiss()
        onSave(preview.cropX, preview.cropY, preview.cropZoom)
    }
    root.addView(actions, LinearLayout.LayoutParams(-1, -2))
    dialog.setContentView(root)
    dialog.show()
    dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    return dialog
}
