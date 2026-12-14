// Modified by Wodecj, 2026-12-14. Three destinations share the wallpaper and system insets.
package com.github.kr328.clash.design

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.FrameLayout
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import com.github.kr328.clash.design.model.BackgroundTheme
import com.github.kr328.clash.design.store.UiStore
import com.github.kr328.clash.design.util.layoutInflater
import com.github.kr328.clash.design.util.root
import com.github.kr328.clash.design.util.resolveThemedColor
import com.github.kr328.clash.design.util.setOnInsertsChangedListener
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainDesign(context: Context, store: UiStore) : Design<MainDesign.Tab>(context, false) {
    enum class Tab(val item: Int) {
        Proxy(R.id.tab_proxy), Profiles(R.id.tab_profiles), Settings(R.id.tab_settings)
    }

    override val root: View = context.layoutInflater.inflate(R.layout.design_main, context.root, false)
    private val content = root.findViewById<FrameLayout>(R.id.tab_content)
    private val footer = root.findViewById<FrameLayout>(R.id.tab_footer)
    private val navigation = root.findViewById<BottomNavigationView>(R.id.tab_navigation)
    val profiles = ProfilesDesign(context)
    val settings = SettingsDesign(context)
    var proxy: ProxyDesign? = null
        private set
    var current = Tab.Proxy
        private set

    init {
        // The footer owns the gesture inset. Do not add it a second time inside the bar.
        ViewCompat.setOnApplyWindowInsetsListener(navigation) { _, insets -> insets }
        val base = context.resolveThemedColor(android.R.attr.windowBackground)
        val themed = store.backgroundTheme != BackgroundTheme.Default
        val density = context.resources.displayMetrics.density
        navigation.background = GradientDrawable().apply {
            cornerRadius = 32 * density
            setColor(ColorUtils.setAlphaComponent(base, if (themed) 165 else 255))
            setStroke(density.toInt().coerceAtLeast(1),
                ColorUtils.setAlphaComponent(context.resolveThemedColor(androidx.appcompat.R.attr.colorControlNormal), 40))
        }
        navigation.setOnItemSelectedListener { item ->
            val tab = Tab.values().first { it.item == item.itemId }
            if (tab != current) requests.trySend(tab)
            true
        }
        content.addView(profiles.root)
        content.addView(settings.root)
        root.setOnInsertsChangedListener { insets ->
            footer.setPaddingRelative(insets.start, 0, insets.end, insets.bottom)
            val page = insets.copy(bottom = 0)
            surface.insets = page
            settings.surface.insets = page
            profiles.surface.insets = page
            proxy?.surface?.insets = page
        }
        show(Tab.Proxy)
    }

    fun attachProxy(page: ProxyDesign) {
        proxy?.let { content.removeView(it.root) }
        proxy = page
        page.surface.insets = surface.insets
        content.addView(page.root)
        page.root.visibility = if (current == Tab.Proxy) View.VISIBLE else View.GONE
    }

    fun show(tab: Tab) {
        current = tab
        if (navigation.selectedItemId != tab.item) navigation.selectedItemId = tab.item
        profiles.root.visibility = if (tab == Tab.Profiles) View.VISIBLE else View.GONE
        settings.root.visibility = if (tab == Tab.Settings) View.VISIBLE else View.GONE
        proxy?.root?.visibility = if (tab == Tab.Proxy) View.VISIBLE else View.GONE
    }
}
