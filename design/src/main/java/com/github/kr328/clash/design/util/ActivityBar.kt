package com.github.kr328.clash.design.util

import android.app.Activity
import android.content.Context
import android.view.View
import androidx.annotation.StringRes
import android.widget.ImageView
import android.widget.TextView
import com.github.kr328.clash.design.R
import com.github.kr328.clash.design.view.ActivityBarLayout

fun ActivityBarLayout.applyFrom(context: Context, @StringRes tabTitle: Int = 0) {
    if (context is Activity) {
        findViewById<ImageView>(R.id.activity_bar_close_view)?.apply {
            if (tabTitle != 0) visibility = View.GONE
            setOnClickListener {
                context.onBackPressed()
            }
        }
        findViewById<TextView>(R.id.activity_bar_title_view)?.apply {
            if (tabTitle == 0) {
                text = context.title
            } else {
                setText(tabTitle)
                setPaddingRelative(resources.getDimensionPixelSize(R.dimen.item_header_margin), 0, 0, 0)
            }
        }
    }
}