## 0.5.1

- Add an offline, provenance-backed seed directory for published mainland-China courier and telecom customer-service hotlines.
- Recognize only exact curated hotline numbers in visible dialer text; arbitrary short codes remain unclassified.
- Resolve verified organization labels before region labels, while preserving category preferences and exact-number matching.
- Keep scam/spam warnings inactive until a traceable risk-number data source is available; never infer fraud from a number prefix.

## 0.4.0

- Fix repeated call-log entries: identical phone numbers in separate rows now receive independent region labels, even when the dialer reuses the same accessibility view ID.
- Add regression tests for distinct row identities and stable identity across repeated scans.
- Increase the per-scan label capacity to 40 visible anchors.
- Refresh the app home screen with grouped cards, clearer feature hierarchy, and a dedicated device-status report.
- Improve in-app updates: after download, hand the signed APK to Android Package Installer for its normal user confirmation flow; first-time installs may require enabling this app as an allowed installer.
- Restrict the DownloadManager completion receiver to system/app-internal delivery rather than accepting broadcasts from other apps.

## 0.3.9

- Add an in-app background readiness and battery-optimization status section.
- Explain that Android automatically rebinds an enabled accessibility service after reboot; avoid adding a redundant always-running foreground process or periodic wake loop.
- Add a shortcut to Android battery-optimization settings so users can review system restrictions that may affect background recovery.
- Keep idle behavior event-driven: no periodic polling, persistent phone-number storage, or additional background wakeups.

## 0.3.8

- Enumerate accessibility windows across all logical displays on Android 13+ using getWindowsOnAllDisplays(), instead of relying on getWindows() which is scoped to the service display; this targets Samsung foldable cover-display call windows.
- Reduce accessibility event batching timeout from 120 ms to 32 ms so fast call-log scrolling and moving number anchors can be tracked with less event-delivery latency.
- Keep per-display overlay contexts and safe placement; no arbitrary-app traversal or phone-number persistence is introduced.
- Real-device validation is still required on Samsung SM-F731N (Korean firmware, One UI 8.5, Android 16), for both locked and unlocked cover-display incoming-call surfaces.

## 0.3.7

- Make caller-region scanning and overlay rendering display-aware: retain each accessibility window's display ID and use a matching display/window context, WindowManager, bounds, and density.
- Keep overlay identities and placement obstacles isolated per display, resolve dial-pad event anchors against their source window, and rebuild display hosts after display/configuration changes.

## 0.3.6

- Add an in-app, privacy-safe overlay diagnostics report for accessibility events, supported windows, scanned nodes, number candidates, local lookup outcomes, and overlay placement/rendering.
- Diagnostics store aggregate counters and package/event metadata only; phone numbers, contact names, and screen text are never persisted or exported.
- Add share/reset controls so real-device failures can be diagnosed without exposing dialed or incoming numbers.

# Changelog

## 0.3.5 - Stable overlay tracking anchors

- Give each region badge a stable identity based on the phone number and accessibility view identity, rather than its changing screen coordinates.
- Reuse existing badge views and update their positions as list rows move, reducing remove/recreate flicker during scrolling.
- Keep the existing non-touchable overlay behavior so labels do not intercept dialer controls.

## 0.3.4 - Responsive live number tracking

- Reduce dial-pad text-change scan debounce to 35 ms and scroll tracking debounce to 28 ms, with a separate 65 ms window-transition scan.
- Cache on-device region lookups during the service lifetime to avoid repeating database work while scrolling through the same numbers.
- Keep scanning restricted to supported phone and system call UI packages; no phone-number text is written to diagnostics or uploaded.

## 0.3.3 - System call-screen overlay compatibility

- Render region labels with Android's accessibility-overlay window type so the enabled accessibility service can place labels above supported dialer and system call surfaces, including lock-screen and cover-display windows where Android exposes accessible number nodes.
- Remove the unrelated draw-over-other-apps permission requirement; the accessibility service is the authorization boundary for these overlays.
- Update in-app permission guidance to reflect the dedicated accessibility overlay.


## 0.3.1 - Update validation hardening

- Validate APK asset MIME type and reject non-standard GitHub download ports or URL credentials.
- Validate the release page as an HTTPS URL on the official GitHub host.
- Add regression tests for invalid APK metadata and download endpoints.


## 0.3.0 - In-app GitHub updates

- Add an in-app check for the latest stable GitHub Release.
- Validate release metadata and the expected APK download host/path before offering an update.
- Download the signed APK through Android Download Manager and let Android handle installation confirmation.
- Require a monotonically increasing versionCode and the existing organization signing certificate for updates.


## 0.2.0 - Diagnostics lifecycle hardening

- Clear cached 5G display indicators when the Activity stops or rebinds to another SIM.
- Ignore late telephony display callbacks after the Activity leaves the started state.
- Keep the 5G diagnosis conservative when callback data is unavailable.


## 0.1.0 - Initial development

- Created the Android application and CI workflow.
- Added safe CallScreeningService pass-through and asynchronous local prefix lookup notifications.
- Added pinned MIT-licensed phone-prefix data download/conversion for CI builds.
- Added SM-F731N published NR-band diagnostics and basic China Unicom network observations.
- Added unit tests for number normalization, network type labels, and device radio profiles.

This project has a signed GitHub Release with organization certificate verification. Real-device caller-ID, network-diagnostics, and in-app update acceptance testing are still pending.
