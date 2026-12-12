# Changelog

## Unreleased

- Prevent dual-SIM diagnostics from falling back to the base telephony manager when the selected data-SIM manager cannot be created; unavailable data is now reported as unavailable rather than attributed to the wrong SIM.
- Extend CI validation to include release unit tests and Android Lint.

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

This is an engineering preview, not a production or device-validated release. Release signing and real-device verification remain pending.
