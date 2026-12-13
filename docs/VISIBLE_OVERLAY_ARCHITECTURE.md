# Visible caller-region overlay

## Product behavior

The overlay is intended to show a compact, translucent mainland-China mobile or fixed-line region label next to numbers exposed in supported dialer, contacts, and messaging accessibility trees. It covers the Samsung dialer/call UI first, then Android dialer implementations where their accessibility nodes expose the number text.

The service does not replace or modify Samsung Phone's internal views. It draws non-touchable `TYPE_APPLICATION_OVERLAY` labels positioned from accessibility node screen bounds. Labels are removed when the active window leaves the supported app allowlist.

## Required user-controlled permissions

1. **Display over other apps**: permits the non-interactive region label to be drawn above the dialer.
2. **Accessibility service**: permits reading visible text and screen bounds from supported phone UI windows. Android requires the user to enable it manually in Accessibility settings.

The service requests no gesture capability and never clicks, dials, answers, rejects, silences, or hangs up calls. It does not transmit accessibility text or phone numbers. Number normalization and region lookup use bundled local datasets. Mobile numbers resolve from the seven-digit allocation prefix; fixed-line numbers use the domestic area-code directory. No number or screen text is written to logs.

The accessibility service is deliberately restricted in code to known dialer/in-call package names. Package names and node trees can differ across Samsung firmware versions; unsupported or inaccessible windows must fail closed without displaying guessed labels.

## Display controls and system integration

- The app exposes one master preference, **号码归属地悬浮显示**, shared by the app screen and an Android Quick Settings tile. Turning it off clears existing labels immediately; turning it back on schedules a fresh scan.
- To add the tile, open Android Quick Settings, enter Edit, and add **归属地显示**. The tile is a system-owned control surface and does not require opening the app.
- A normal third-party APK cannot insert a setting into Samsung Phone's private in-app call-settings screen or change Samsung's signed system UI. The Quick Settings tile is the supported system-level shortcut available without OEM/system signing privileges. The accessibility and overlay permissions remain user-controlled Android permissions.
- Fixed-line labels display only the resolved city/region; the area code is used for lookup and is not repeated in the visible label.
- The badge uses a compact dark neutral chip, high-contrast text, subtle outline and low elevation. It remains non-touchable and placement still avoids visible number anchors and interactive controls.

## Current implementation limits

- A number is labeled only when a supported app exposes it as text or content description and it can be normalized as a mainland-China mobile or fixed-line number. Mobile allocation regions can resolve from digit seven; fixed-line labels use the longest matching domestic area code and require enough subscriber digits to avoid labeling an area-code-only fragment. The current allowlist includes Samsung/Android dialers, in-call UI, contacts, and selected messaging apps; it does not scan arbitrary apps globally. In message or container nodes containing multiple numbers, the service skips the node rather than guessing which number its bounds represent.
- Call-log rows can expose repeated numbers, and labels are positioned beside the matching accessibility node, with an edge-aware fallback above or below when the screen is crowded. Placement logic has unit tests for horizontal and vertical boundaries. The service is not allowed to mutate the native call-log row.
- Each accessibility-tree scan is bounded to a maximum depth of 24 and 4,000 visited nodes. This limits work on unusually wide vendor trees; if a supported screen exposes the relevant number only beyond that budget, the service may omit that label rather than continue an unbounded scan.
- Anchor selection prefers text widgets (`TextView`/`EditText`) and leaf accessibility nodes. Aggregate containers with children are rejected as anchors because their text may include a descendant phone number while their bounds cover an entire row. This reduces false placement but may intentionally omit a label when Samsung exposes only a non-leaf aggregate node; device inspection is needed before relaxing this rule.
- The Samsung in-call UI may run in a separate package or protected window. If its node tree is unavailable, exact anchoring cannot be guaranteed. A later device-specific validation is required before claiming lock-screen and incoming-call coverage.
- Some app surfaces hide phone numbers from accessibility services. Those surfaces cannot be labeled by this method.
- This branch is a foundation for validation, not a claim that every Samsung One UI 8.5 screen has been verified.

## Device validation required

Use the Samsung Galaxy Z Flip5 SM-F731N on Android 16 / One UI 8.5:

- Verify the actual package name and accessibility root for incoming call, active call, dial pad, recent calls, and number details.
- Verify the actual package name, number node text, and screen bounds in each surface, including Contacts and Messages if those surfaces are part of the test.
- Confirm a single label per visible number, no row mismatch, no clipping at screen edges, and correct repositioning after scroll, rotation, inner/cover display changes, and window transitions.
- Verify the incoming-call overlay while locked and unlocked.
- Verify labels do not cover answer/end controls and do not intercept touch.
- Revoke either permission and confirm labels disappear without crashes.
- Confirm no number or accessibility content is sent over the network or written to logs.

Do not publish a user-test APK until the automated build/lint checks pass and the Samsung device validation plan is ready. A CI pass alone does not establish real-device compatibility.

- Interactive call-control protection recognizes standard Android button/switch classes and any clickable custom accessibility node. Vendor controls may report `clickable=true` while `focusable=false`; requiring both flags would miss them. Candidate obstacle bounds are still clipped to the display and rejected when implausibly large, so broad clickable rows are not treated as precise call controls.

## Background and power behavior

The overlay is hosted by Android's user-enabled AccessibilityService, not by the MainActivity. It does not run a periodic polling loop or keep the main activity alive. It reacts to supported-window and text/scroll accessibility events, coalesces scans with a short debounce, bounds each tree walk, and performs database lookup on a single background executor. Removing the app task from Recents does not itself disable the accessibility service. Android can still stop/restart the process under system policy; force-stop, disabling the accessibility service, or revoking overlay permission stops the feature. A foreground-service notification is not added because the accessibility service is already system-bound and a second always-on service would add complexity and battery cost without improving this lifecycle.
