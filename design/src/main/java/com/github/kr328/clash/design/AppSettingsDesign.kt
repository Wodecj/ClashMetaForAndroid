// Modified by Wodecj, 2026-10-30: background controls.
package com.github.kr328.clash.design

import android.content.Context
import android.view.View
import com.github.kr328.clash.design.databinding.DesignSettingsCommonBinding
import com.github.kr328.clash.design.model.Behavior
import com.github.kr328.clash.design.model.DarkMode
import com.github.kr328.clash.design.preference.*
import com.github.kr328.clash.design.store.UiStore
import com.github.kr328.clash.design.util.applyFrom
import com.github.kr328.clash.design.util.bindAppBarElevation
import com.github.kr328.clash.design.util.layoutInflater
import com.github.kr328.clash.design.util.root
import com.github.kr328.clash.service.store.ServiceStore

class AppSettingsDesign(
    context: Context,
    uiStore: UiStore,
    srvStore: ServiceStore,
    behavior: Behavior,
    running: Boolean,
    onHideIconChange: (hide: Boolean) -> Unit,
    onBackgroundOpacityPreview: (Int) -> Unit,
) : Design<AppSettingsDesign.Request>(context) {
    enum class Request {
        ReCreateAllActivities, PickBackground, ResetBackground, PreviewBackgroundCrop
    }

    private val binding = DesignSettingsCommonBinding
        .inflate(context.layoutInflater, context.root, false)

    override val root: View
        get() = binding.root

    init {
        binding.surface = surface

        binding.activityBarLayout.applyFrom(context)

        binding.scrollRoot.bindAppBarElevation(binding.activityBarLayout)

        val screen = preferenceScreen(context) {
            category(R.string.behavior)

            switch(
                value = behavior::autoRestart,
                icon = R.drawable.ic_baseline_restore,
                title = R.string.auto_restart,
                summary = R.string.allow_clash_auto_restart,
            )

            category(R.string.interface_)

            selectableList(
                value = uiStore::backgroundTheme,
                values = com.github.kr328.clash.design.model.BackgroundTheme.values(),
                valuesText = arrayOf(R.string.background_default, R.string.background_ocean,
                    R.string.background_forest, R.string.background_sunset, R.string.background_custom),
                icon = R.drawable.ic_baseline_brightness_4,
                title = R.string.background_theme
            ) {
                listener = OnChangedListener { requests.trySend(Request.ReCreateAllActivities) }
            }
            clickable(R.string.background_pick, summary = R.string.background_pick_summary) {
                clicked { requests.trySend(Request.PickBackground) }
            }
            selectableList(
                value = uiStore::backgroundImageScale,
                values = com.github.kr328.clash.design.model.BackgroundImageScale.values(),
                valuesText = arrayOf(R.string.background_scale_fit, R.string.background_scale_fill,
                    R.string.background_scale_stretch),
                title = R.string.background_image_scale
            ) {
                listener = OnChangedListener { requests.trySend(Request.ReCreateAllActivities) }
            }
            clickable(R.string.background_crop_preview, summary = R.string.background_crop_summary) {
                clicked { requests.trySend(Request.PreviewBackgroundCrop) }
            }
            backgroundOpacitySlider(uiStore::backgroundOpacityPercent, onBackgroundOpacityPreview)
            clickable(R.string.background_reset) {
                clicked { requests.trySend(Request.ResetBackground) }
            }

            selectableList(
                value = uiStore::darkMode,
                values = DarkMode.values(),
                valuesText = arrayOf(
                    R.string.follow_system_android_10,
                    R.string.always_light,
                    R.string.always_dark
                ),
                icon = R.drawable.ic_baseline_brightness_4,
                title = R.string.dark_mode
            ) {
                listener = OnChangedListener {
                    requests.trySend(Request.ReCreateAllActivities)
                }
            }

            switch(
                value = uiStore::hideAppIcon,
                icon = R.drawable.ic_baseline_hide,
                title = R.string.hide_app_icon_title,
                summary = R.string.hide_app_icon_desc,
            ) {
                listener = OnChangedListener {
                    onHideIconChange(uiStore::hideAppIcon.get())
                }
            }

            switch(
                value = uiStore::hideFromRecents,
                icon = R.drawable.ic_baseline_stack,
                title = R.string.hide_from_recents_title,
                summary = R.string.hide_from_recents_desc,
            ) {
                listener = OnChangedListener {
                    requests.trySend(Request.ReCreateAllActivities)
                }
            }

            category(R.string.service)

            switch(
                value = srvStore::dynamicNotification,
                icon = R.drawable.ic_baseline_domain,
                title = R.string.show_traffic,
                summary = R.string.show_traffic_summary
            ) {
                enabled = !running
            }
        }

        binding.content.addView(screen.root)
    }
}
