# China Caller ID

Android app for mainland-China caller-region lookup and Samsung SM-F731N / China Unicom 5G diagnostics.

## Scope
- Caller ID: Android CallScreeningService, keeping Samsung Phone as default dialer; offline prefix database integration is a follow-up milestone.
- 5G diagnostics: best-effort observations through public Android APIs. No modem unlocking, CSC editing, or forced network-mode changes.

## Status
Initial source scaffold. A legally redistributable Chinese phone-prefix dataset and real SM-F731N field testing are still required. This is not yet a proven 5G repair tool.

## Build
`gradle testDebugUnitTest assembleDebug`

Release signing is intentionally not configured with placeholder credentials. Keep keystores and passwords out of source control.
