# Clash Meta Themes — changes by Wodecj, 2026-10-30

Based on MetaCubeX/ClashMetaForAndroid commit
`1a4f949213fcbb7f0c9e2a4a21138642d84b8f22`.
Mihomo submodule remains pinned to `3f27ef39f8c96bbfbc8b0b9bb10f5c9ef60149d8`.

- Added default/ocean/forest/sunset/custom local-image activity backgrounds.
- Added persistent theme settings, 70/85/95% readability overlays, reset and local image deletion.
- Image import is limited to 20 MiB, decoded with sampling, and saved atomically in private app storage.
- Changed default application ID to `com.github.wodecj.clash.themes` (meta flavor adds `.meta`).
- Fork version: 2.11.36-themes.1, version code 211037.
- Release signing requires a private keystore path; removed debug-key fallback for release builds.
- Fixed upstream CMake version detection for detached/shallow checkouts and source archives.
- Replaced the upstream file browser back override with an AndroidX lifecycle callback to pass lint.
- Added a dedicated Android build workflow with source archive and SHA-256 checksums.
- Moved inherited automation to `.github/upstream-workflows/` for reference only.

Original LICENSE and NOTICE are retained. New changes are provided under GPL-3.0-or-later.
This is an independent modified distribution; it is not an official MetaCubeX release.
No background photos are bundled. Built-in gradients are defined in code.

Privacy addition: a selected background is processed only on the device, stored in the app's
private files directory and never uploaded by this feature. Reset deletes that local copy.
Existing upstream network and VPN behavior is described in PRIVACY_POLICY.md.

## Version 2 — 2026-10-30

- Replaced three overlay presets with a 0–100% slider (1% increments).
- Dragging previews the overlay across open screens without recreating activities; releasing saves the percentage.
- Added percentage labels and endpoint explanations in English and Simplified Chinese.
- Migrates old Soft/Balanced/Strong preferences to 70/85/95%; clamps saved percentages to 0–100.
- 0% applies no overlay; 100% fully covers the background. Cards and toolbars retain their own surfaces.
- Version name 2.11.36-themes.2, version code 211038, same application ID and private signing certificate for in-place upgrades.

## Version 3 — 2026-10-30

- Added asynchronous startup checks against this repository's GitHub Latest release API.
- Compares version numbers numerically, ignores drafts/previews/older versions and releases without a compatible APK.
- Prompts with release notes and download / remind tomorrow / skip this version actions.
- Chooses the device ABI APK with universal fallback; only accepts HTTPS download URLs belonging to this repository.
- Uses a one-minute in-process request cooldown, a per-session prompt limit, and five-second connect/read timeouts.
- Adds unit tests for release parsing, numerical ordering, ABI fallback and rejected downloads. No FlyClash/Diodos code was copied.
- Version name 2.11.36-themes.3, code 211039, same package and signing certificate.

Privacy addition: opening the main screen contacts api.github.com to check the public latest release.
No token, subscription contents or proxy configuration are sent. GitHub receives normal connection metadata (IP address and app User-Agent).
Downloading is initiated only after the user selects Download update and opens in the system browser.

## Version 4 — 2026-10-31

- Fixed wallpaper being covered by solid proxy node cards and the toolbar/tab strip.
- In non-default background modes these surfaces follow the 0–100% overlay slider; 0% removes unselected node surfaces.
- Keeps selected nodes visibly tinted (at least 65% fill) and adds contrast shadows to text at low concentrations.
- Refreshes surface opacity during live preview and on returning to an existing screen.
- Clips proxy rows to the scrolling content area so text does not overlap transparent toolbar tabs.
- Retains original surfaces when the default theme is selected. Added surface-alpha regression tests.
- Version name 2.11.36-themes.4, code 211040; same signing certificate and package.

## Version 5 — 2026-10-31

- Extended wallpaper transparency to home action cards and recycled profile cards; runtime-bound running/stopped colors retain the chosen alpha.
- Enforced toolbar transparency after layout; profile rows clip below the transparent toolbar.
- Added long-press vertical drag ordering of profile cards, saved locally by UUID and restored after refresh/restart.
- Keeps active profile identity unchanged, appends newly added profiles, ignores deleted/stale IDs.
- Defers profile dataset replacement while a drag is active; keeps the three-dot menu and normal activation clicks.
- Added profile ordering regression tests. Default background retains original solid surfaces.
- Version 2.11.36-themes.5, code 211041, same application ID and signing certificate.

## Version 6 — 2026-10-31

- Made the stopped home status card fully transparent, with zero card elevation, at every overlay concentration and in default background mode as well.
- Binds the real running state explicitly; only running status keeps the colored highlight.
- Removed the forced dark theme from the status card: stopped text/icons follow the page theme, running text/icons stay white.
- Updates text contrast and icon tint when the service state changes. Added stopped/running surface regression tests.
- Version 2.11.36-themes.6, code 211042; same package and signing certificate.

## Version 7 — 2026-10-31

- Added persistent background image fitting choices: Fit (show all, preserve aspect ratio), Fill (center crop), Stretch (fill without preserving aspect ratio).
- Defaults to Fit for new and existing installations without a saved fitting preference, so stored wallpapers no longer silently lose their edges.
- Existing private PNG files retain the full sampled image, so no reimport is needed. Unused screen areas use the page background color.
- Restoring default background also restores Fit. Existing opacity controls, status styles and profile ordering are unchanged.
- Version 2.11.36-themes.7, code 211043; same package and signing certificate.

## Version 8 — 2026-10-31

- Removed wallpaper text contrast shadows from the shared page traversal, home status labels, profile rows and custom-drawn proxy node text, at every overlay concentration.
- Removed the unused contrast-shadow color helper and status shadow tracking. Card elevation shadows retain their existing behavior.
- Version 2.11.36-themes.8, code 211044; same package and signing certificate.

## Version 9 — 2026-11-05

- Added a draggable Crop to fill preview with the current page aspect ratio, center reset, cancel and explicit save/apply.
- Shares normalized crop positioning and rendering between the preview and actual wallpapers; clamps dragging to image edges without exposing blank areas.
- Persists the crop position across restarts, defaults existing images to centered, and resets position on image import or background reset. Retains the original image.
- Added crop geometry regression checks for wide/tall images, preview/full-size equivalence and matching aspect ratios.
- Version 2.11.36-themes.9, code 211045; same package and signing certificate.

## Version 10 — 2026-11-05

- Added two-finger zoom (1–4 times the fill scale) to the crop preview, anchored beneath the moving pinch focus. Enlarged images can be panned in both directions when they overflow both axes.
- Persists zoom with crop position and uses it for actual wallpaper rendering. Reset crop restores 1x and center; cancel does not save changes. Image import and default reset also clear zoom.
- Rebases the remaining finger after a pinch to avoid a jump on returning to single-finger dragging. Keeps edge bounds while scaling down.
- Added regression checks for focal-point preservation, both-axis movement after zooming, zoom limits, edge clamping and preview/full-size consistency.
- Version 2.11.36-themes.10, code 211046; same package and signing certificate.

## Version 11 — 2026-12-14

- Replaced the home screen with a three-tab bottom navigation bar (`Proxy`, `Profiles`, `Settings`) sharing the wallpaper and system insets.
- Moved the proxy start/stop toggle into the `Proxy` tab bar, and moved `Providers`, `Logs`, `Help`, and `About` into `Settings`.
- Added offline proxy group and node preview from the active imported profile and locally cached providers without starting the core or fetching remote URLs.
- Allowed selecting proxy nodes while stopped; selections are persisted via `IProfileManager` in the background service process and restored when VPN starts.
- Added unit tests for offline YAML parsing, local provider resolution, and selection restoration.
- Version 2.11.36-themes.11, code 211047; same package and signing certificate.

## Version 12 — 2026-12-14

- Automatically runs proxy health checks right after starting the proxy or loading a profile, starting with the active proxy group and refreshing all groups in place using the selected sort rule (`Default` / `Title` / `Delay`).
- Refreshes live proxy groups when returning to the `Proxy` tab and after manual delay tests across shared nodes, without needing to leave the screen.
- Enabled selecting the `Delay` sort option in the proxy menu even while stopped so sorting takes effect immediately upon startup.
- Synced the toolbar testing spinner with the active ViewPager tab when switching pages.
- Version 2.11.36-themes.12, code 211048; same package and signing certificate.
