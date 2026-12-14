package com.github.kr328.clash.design

import android.content.Context
import android.view.View
import androidx.appcompat.app.AlertDialog
import com.github.kr328.clash.design.databinding.DesignAboutBinding
import com.github.kr328.clash.design.databinding.DesignSettingsBinding
import com.github.kr328.clash.design.util.applyFrom
import com.github.kr328.clash.design.util.bindAppBarElevation
import com.github.kr328.clash.design.util.layoutInflater
import com.github.kr328.clash.design.util.root

class SettingsDesign(context: Context) : Design<SettingsDesign.Request>(context, observeWindow = false) {
    enum class Request {
        StartApp, StartNetwork, StartOverride, StartMetaFeature, OpenProviders, OpenLogs, OpenHelp, OpenAbout,
    }

    private val binding = DesignSettingsBinding
        .inflate(context.layoutInflater, context.root, false)

    override val root: View
        get() = binding.root

    init {
        binding.self = this

        binding.activityBarLayout.applyFrom(context, R.string.settings)

        binding.scrollRoot.bindAppBarElevation(binding.activityBarLayout)
    }

    fun showProviders(visible: Boolean) {
        binding.providersView.visibility = if (visible) View.VISIBLE else View.GONE
    }

    fun showAbout(versionName: String) {
        val about = DesignAboutBinding.inflate(context.layoutInflater)
        about.versionName = versionName
        AlertDialog.Builder(context).setView(about.root).show()
    }

    fun request(request: Request) {
        requests.trySend(request)
    }
}