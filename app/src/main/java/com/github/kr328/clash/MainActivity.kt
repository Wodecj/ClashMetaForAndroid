// Modified by Wodecj, 2026-10-30: check for release updates when opening the main screen.
package com.github.kr328.clash

import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.core.model.ProxyGroup
import com.github.kr328.clash.core.model.ProxySort
import com.github.kr328.clash.common.util.setUUID
import com.github.kr328.clash.design.ProfilesDesign
import com.github.kr328.clash.design.ProxyDesign
import com.github.kr328.clash.design.SettingsDesign
import com.github.kr328.clash.design.model.ProxyState
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.service.util.importedDir
import kotlinx.coroutines.CancellationException
import java.util.UUID
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.github.kr328.clash.common.constants.Intents
import com.github.kr328.clash.common.util.intent
import com.github.kr328.clash.common.util.ticker
import com.github.kr328.clash.design.MainDesign
import com.github.kr328.clash.design.ui.ToastDuration
import com.github.kr328.clash.util.startClashService
import com.github.kr328.clash.util.stopClashService
import com.github.kr328.clash.util.withClash
import com.github.kr328.clash.util.withProfile
import com.github.kr328.clash.core.bridge.Bridge
import com.github.kr328.clash.design.util.showExceptionToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.github.kr328.clash.update.AppUpdatePrompt
import kotlinx.coroutines.isActive
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import com.github.kr328.clash.design.R as DesignR

class MainActivity : BaseActivity<MainDesign>() {
    private val updatePrompt by lazy { AppUpdatePrompt(this) }
    private var updateJob: Job? = null

    override fun onResume() {
        super.onResume()
        updateJob?.cancel()
        updateJob = launch {
            delay(1500)
            updatePrompt.checkAndShow()
        }
    }

    override fun onStop() {
        updateJob?.cancel()
        updatePrompt.dismiss()
        super.onStop()
    }

    private class ProxyPage(
        val design: ProxyDesign,
        val profile: Profile?,
        val groups: List<String>,
        val snapshot: MutableMap<String, ProxyGroup>,
        val live: Boolean,
    ) {
        val states = groups.associateWith { ProxyState("?") }
    }

    private var selectedTab = MainDesign.Tab.Proxy

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("main_tab", selectedTab.name)
        super.onSaveInstanceState(outState)
    }

    override suspend fun main() {
        val screen = MainDesign(this, uiStore)
        setContentDesign(screen)
        screen.show(selectedTab)
        val elapsed = ticker(TimeUnit.MINUTES.toMillis(1))
        val traffic = ticker(TimeUnit.SECONDS.toMillis(1))
        var autoTestPending = false
        var autoTestJob: Job? = null
        var autoTestProfileUuid: UUID? = null
        val testingGroups = mutableSetOf<String>()

        suspend fun <T> attempt(block: suspend () -> T): T? = try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            screen.showExceptionToast(e)
            null
        }

        suspend fun loadGroup(target: ProxyPage, index: Int) {
            val name = target.groups.getOrNull(index) ?: return
            val group = if (target.live) withClash { queryProxyGroup(name, uiStore.proxySort) }
                else target.snapshot[name] ?: return
            val state = target.states.getValue(name)
            state.now = group.now
            val proxies = if (!target.live && uiStore.proxySort == ProxySort.Title)
                group.proxies.sortedBy { it.title.lowercase() } else group.proxies
            target.design.updateGroup(
                index,
                proxies,
                group.type == "Selector",
                state,
                target.states,
                target.live && name in testingGroups,
            )
        }

        suspend fun reloadAllGroups(target: ProxyPage) {
            target.groups.indices.forEach { loadGroup(target, it) }
        }

        suspend fun fetchProxy(): ProxyPage {
            val profile = withProfile { queryActive() }?.takeIf { it.imported }
            val running = clashRunning
            val liveGroups = if (running) withClash {
                queryProxyGroupNames(uiStore.proxyExcludeNotSelectable)
            } else emptyList()
            val live = running && liveGroups.isNotEmpty()
            val local = if (!live && profile != null) {
                val selections = withProfile { querySelections(profile.uuid) }
                    .chunked(2) { it[0] to it[1] }
                    .toMap()
                withContext(Dispatchers.IO) {
                    runCatching {
                        OfflineProxyPreview.read(importedDir.resolve(profile.uuid.toString()), selections)
                    }.getOrDefault(emptyMap())
                }
            } else emptyMap()
            val names = if (live) liveGroups else local.filterValues {
                !uiStore.proxyExcludeNotSelectable || it.type == "Selector"
            }.keys.toList()
            val mode = if (running) withClash { queryOverride(Clash.OverrideSlot.Session).mode } else null
            val message = when {
                profile == null -> DesignR.string.no_profile_selected
                !running -> DesignR.string.proxy_preview_empty
                else -> DesignR.string.proxy_empty_tips
            }
            val page = ProxyPage(
                ProxyDesign(this, mode, names, uiStore, running, profile?.name, message),
                profile, names, local.toMutableMap(), live
            )
            page.groups.indices.forEach { loadGroup(page, it) }
            screen.settings.showProviders(running && withClash { queryProviders().isNotEmpty() })
            screen.attachProxy(page.design)
            ThemeBackground.refreshSurfaces(page.design.root, uiStore)
            return page
        }

        suspend fun refreshProfiles() {
            screen.profiles.patchProfiles(withProfile { queryAll() })
        }

        fun show(tab: MainDesign.Tab) {
            selectedTab = tab
            screen.show(tab)
        }

        var page = attempt { fetchProxy() } ?: ProxyPage(
            ProxyDesign(this, null, emptyList(), uiStore, false, null, DesignR.string.no_profile_selected),
            null, emptyList(), mutableMapOf(), false
        ).also {
            screen.attachProxy(it.design)
            ThemeBackground.refreshSurfaces(it.design.root, uiStore)
        }
        attempt { refreshProfiles() }

        fun startAutoUrlTest(target: ProxyPage) {
            if (!target.live || target.groups.isEmpty()) return
            val profileUuid = target.profile?.uuid
            if (autoTestJob?.isActive == true && autoTestProfileUuid == profileUuid) {
                target.groups.forEachIndexed { idx, name ->
                    if (name in testingGroups) target.design.setUrlTesting(idx, true)
                }
                return
            }
            autoTestJob?.cancel()
            testingGroups.clear()
            autoTestProfileUuid = profileUuid
            val activeIdx = target.groups.indexOf(uiStore.proxyLastGroup).coerceAtLeast(0)
            val ordered = buildList {
                add(target.groups[activeIdx])
                target.groups.forEachIndexed { idx, name ->
                    if (idx != activeIdx) add(name)
                }
            }
            testingGroups.addAll(ordered)
            target.groups.indices.forEach { idx -> target.design.setUrlTesting(idx, true) }
            autoTestJob = launch {
                try {
                    for (name in ordered) {
                        if (!isActive || !clashRunning) break
                        try {
                            attempt { withClash { healthCheck(name) } }
                        } finally {
                            testingGroups.remove(name)
                            if (clashRunning && page.live) {
                                attempt { reloadAllGroups(page) }
                            }
                        }
                    }
                } finally {
                    val hadRemaining = ordered.any { it in testingGroups }
                    testingGroups.removeAll(ordered.toSet())
                    if (hadRemaining && isActive && clashRunning && page.live) {
                        attempt { reloadAllGroups(page) }
                    }
                }
            }
        }

        while (isActive) {
            select<Unit> {
                events.onReceive { event ->
                    when (event) {
                        Event.ActivityStart, Event.ServiceRecreated, Event.ClashStart, Event.ClashStop,
                        Event.ProfileChanged, Event.ProfileLoaded -> {
                            when (event) {
                                Event.ClashStart, Event.ProfileLoaded -> autoTestPending = true
                                Event.ClashStop, Event.ServiceRecreated -> {
                                    autoTestPending = false
                                    autoTestJob?.cancel()
                                    autoTestProfileUuid = null
                                    testingGroups.clear()
                                }
                                else -> Unit
                            }
                            attempt {
                                refreshProfiles()
                                page = fetchProxy()
                                if (autoTestPending && page.live) {
                                    autoTestPending = false
                                    startAutoUrlTest(page)
                                }
                            }
                        }
                        else -> Unit
                    }
                }
                screen.requests.onReceive { tab ->
                    show(tab)
                    if (tab == MainDesign.Tab.Proxy && clashRunning && page.live) {
                        attempt { reloadAllGroups(page) }
                    }
                }
                screen.profiles.requests.onReceive { request ->
                    attempt {
                        handleProfileRequest(screen.profiles, request)
                    }
                }
                screen.settings.requests.onReceive { request ->
                    when (request) {
                        SettingsDesign.Request.StartApp -> startActivity(AppSettingsActivity::class.intent)
                        SettingsDesign.Request.StartNetwork -> startActivity(NetworkSettingsActivity::class.intent)
                        SettingsDesign.Request.StartOverride -> startActivity(OverrideSettingsActivity::class.intent)
                        SettingsDesign.Request.StartMetaFeature -> startActivity(MetaFeatureSettingsActivity::class.intent)
                        SettingsDesign.Request.OpenProviders -> startActivity(ProvidersActivity::class.intent)
                        SettingsDesign.Request.OpenLogs -> startActivity(
                            if (LogcatService.running) LogcatActivity::class.intent else LogsActivity::class.intent
                        )
                        SettingsDesign.Request.OpenHelp -> startActivity(HelpActivity::class.intent)
                        SettingsDesign.Request.OpenAbout -> screen.settings.showAbout(queryAppVersionName())
                    }
                }
                page.design.requests.onReceive { request ->
                    val current = page
                    attempt {
                        when (request) {
                            ProxyDesign.Request.Toggle -> if (clashRunning) {
                                autoTestPending = false
                                autoTestJob?.cancel()
                                autoTestProfileUuid = null
                                testingGroups.clear()
                                stopClashService()
                            } else {
                                autoTestPending = true
                                if (!screen.startClash { show(MainDesign.Tab.Profiles) }) {
                                    autoTestPending = false
                                }
                            }
                            ProxyDesign.Request.OpenProfiles -> show(MainDesign.Tab.Profiles)
                            ProxyDesign.Request.ReLaunch -> page = fetchProxy()
                            ProxyDesign.Request.ReloadAll -> reloadAllGroups(current)
                            is ProxyDesign.Request.Reload -> loadGroup(current, request.index)
                            is ProxyDesign.Request.Select -> {
                                val group = current.groups.getOrNull(request.index) ?: return@attempt
                                if (current.live && clashRunning) {
                                    if (withClash { patchSelector(group, request.name) }) {
                                        loadGroup(current, request.index)
                                        current.design.requestRedrawVisible()
                                    }
                                } else if (!clashRunning && !current.design.running) {
                                    val profile = current.profile ?: return@attempt
                                    val local = current.snapshot[group] ?: return@attempt
                                    if (local.type != "Selector" || local.proxies.none { it.name == request.name })
                                        return@attempt
                                    if (!withProfile { patchSelection(profile.uuid, group, request.name) })
                                        return@attempt
                                    current.snapshot[group] = local.copy(now = request.name)
                                    loadGroup(current, request.index)
                                    current.design.requestRedrawVisible()
                                }
                            }
                            is ProxyDesign.Request.UrlTest -> if (current.live && clashRunning) {
                                val name = current.groups.getOrNull(request.index) ?: return@attempt
                                testingGroups.add(name)
                                launch {
                                    try {
                                        attempt { withClash { healthCheck(name) } }
                                    } finally {
                                        testingGroups.remove(name)
                                        if (clashRunning && page.live) {
                                            attempt { reloadAllGroups(page) }
                                        }
                                    }
                                }
                            } else Unit
                            is ProxyDesign.Request.PatchMode -> if (current.live && clashRunning) {
                                current.design.showModeSwitchTips()
                                withClash {
                                    val override = queryOverride(Clash.OverrideSlot.Session)
                                    override.mode = request.mode
                                    patchOverride(Clash.OverrideSlot.Session, override)
                                }
                            } else Unit
                        }
                        Unit
                    }
                }
                if (activityStarted && selectedTab == MainDesign.Tab.Profiles) {
                    elapsed.onReceive { screen.profiles.updateElapsed() }
                }
                if (activityStarted && clashRunning && selectedTab == MainDesign.Tab.Proxy) {
                    traffic.onReceive {
                        attempt { page.design.setHeader(withClash { queryTrafficTotal() }) }
                    }
                }
            }
        }
    }

    private suspend fun handleProfileRequest(page: ProfilesDesign, request: ProfilesDesign.Request) {
        when (request) {
            ProfilesDesign.Request.Create -> startActivity(NewProfileActivity::class.intent)
            ProfilesDesign.Request.UpdateAll -> try {
                withProfile {
                    queryAll().filter { it.imported && it.type != Profile.Type.File }.forEach { update(it.uuid) }
                }
            } finally {
                page.finishUpdateAll()
            }
            is ProfilesDesign.Request.Update -> withProfile { update(request.profile.uuid) }
            is ProfilesDesign.Request.Delete -> withProfile { delete(request.profile.uuid) }
            is ProfilesDesign.Request.Edit ->
                startActivity(PropertiesActivity::class.intent.setUUID(request.profile.uuid))
            is ProfilesDesign.Request.Active -> if (request.profile.imported)
                withProfile { setActive(request.profile) } else page.requestSave(request.profile)
            is ProfilesDesign.Request.Duplicate -> {
                val uuid = withProfile { clone(request.profile.uuid) }
                startActivity(PropertiesActivity::class.intent.setUUID(uuid))
            }
            is ProfilesDesign.Request.ShareQrCode -> page.showProfileQrCode(request.profile)
        }
    }

    override fun onProfileUpdateCompleted(uuid: UUID?) {
        super.onProfileUpdateCompleted(uuid)
        if (uuid == null) return
        launch {
            val name = withProfile { queryByUUID(uuid)?.name } ?: return@launch
            design?.showToast(getString(DesignR.string.toast_profile_updated_complete, name), ToastDuration.Long)
        }
    }

    override fun onProfileUpdateFailed(uuid: UUID?, reason: String?) {
        super.onProfileUpdateFailed(uuid, reason)
        if (uuid == null) return
        launch {
            val name = withProfile { queryByUUID(uuid)?.name } ?: return@launch
            design?.showToast(getString(DesignR.string.toast_profile_updated_failed, name, reason), ToastDuration.Long) {
                setAction(DesignR.string.edit) { startActivity(PropertiesActivity::class.intent.setUUID(uuid)) }
            }
        }
    }

    private suspend fun MainDesign.startClash(openProfiles: () -> Unit): Boolean {
        val active = withProfile { queryActive() }

        if (active == null || !active.imported) {
            showToast(DesignR.string.no_profile_selected, ToastDuration.Long) {
                setAction(DesignR.string.profiles) {
                    openProfiles()
                }
            }

            return false
        }

        val vpnRequest = startClashService()

        return try {
            if (vpnRequest != null) {
                val result = startActivityForResult(
                    ActivityResultContracts.StartActivityForResult(),
                    vpnRequest
                )

                if (result.resultCode == RESULT_OK) {
                    startClashService()
                    true
                } else {
                    false
                }
            } else {
                true
            }
        } catch (e: Exception) {
            design?.showToast(DesignR.string.unable_to_start_vpn, ToastDuration.Long)
            false
        }
    }

    private suspend fun queryAppVersionName(): String {
        return withContext(Dispatchers.IO) {
            packageManager.getPackageInfo(packageName, 0).versionName + "\n" + Bridge.nativeCoreVersion().replace("_", "-")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        selectedTab = MainDesign.Tab.values().firstOrNull { it.name == savedInstanceState?.getString("main_tab") }
            ?: MainDesign.Tab.Proxy
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val requestPermissionLauncher =
                registerForActivityResult(RequestPermission()
                ) { isGranted: Boolean ->
                }
            if (ContextCompat.checkSelfPermission(
                    this,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        setupShortcuts()
    }

    private fun setupShortcuts() {
        // Skip dynamic shortcut setup when the app icon is hidden.
        if (uiStore.hideAppIcon) return

        val flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
            Intent.FLAG_ACTIVITY_NO_ANIMATION

        val toggle = ShortcutInfoCompat.Builder(this, "toggle_clash")
            .setShortLabel(getString(DesignR.string.shortcut_toggle_short))
            .setLongLabel(getString(DesignR.string.shortcut_toggle_long))
            .setIcon(IconCompat.createWithResource(this, R.drawable.ic_toggle_all))
            .setIntent(
                Intent(Intents.ACTION_TOGGLE_CLASH)
                    .setClassName(this, ExternalControlActivity::class.java.name)
                    .addFlags(flags)
            )
            .setRank(0)
            .build()

        val start = ShortcutInfoCompat.Builder(this, "start_clash")
            .setShortLabel(getString(DesignR.string.shortcut_start_short))
            .setLongLabel(getString(DesignR.string.shortcut_start_long))
            .setIcon(IconCompat.createWithResource(this, R.drawable.ic_toggle_on))
            .setIntent(
                Intent(Intents.ACTION_START_CLASH)
                    .setClassName(this, ExternalControlActivity::class.java.name)
                    .addFlags(flags)
            )
            .setRank(1)
            .build()

        val stop = ShortcutInfoCompat.Builder(this, "stop_clash")
            .setShortLabel(getString(DesignR.string.shortcut_stop_short))
            .setLongLabel(getString(DesignR.string.shortcut_stop_long))
            .setIcon(IconCompat.createWithResource(this, R.drawable.ic_toggle_off))
            .setIntent(
                Intent(Intents.ACTION_STOP_CLASH)
                    .setClassName(this, ExternalControlActivity::class.java.name)
                    .addFlags(flags)
            )
            .setRank(2)
            .build()

        ShortcutManagerCompat.setDynamicShortcuts(this, listOf(toggle, start, stop))
    }
}
