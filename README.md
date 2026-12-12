# China Caller ID

Android app for mainland-China caller-region lookup and Samsung SM-F731N / China Unicom 5G diagnostics.

## Modules
- Caller ID: Android CallScreeningService integration (keeps Samsung Phone as the default dialer), a local SQLite prefix database, and a notification containing the matched region. Calls are always passed through.
- 5G diagnostics: best-effort device/build/SIM/network observations through public Android APIs, plus the published SM-F731N NR band profile. It does not claim to unlock modem bands, edit CSC, or force NR modes.

## Offline phone-prefix data
The CI build runs `python scripts/build_phone_prefix_asset.py` to download the pinned MIT-licensed upstream `phone.dat` and convert it to `app/src/main/assets/phone_prefixes.csv`. Run this script before a local build if you want the database bundled. See `THIRD_PARTY_NOTICES.md`.

Phone-prefix attribution is approximate. Number portability means the originally assigned carrier may differ from the current carrier. This is not subscriber identity verification.

## Build
```bash
python scripts/build_phone_prefix_asset.py
gradle testDebugUnitTest assembleDebug
```

## Limitations and permissions
The app requests the Call Screening role only when the user explicitly enables it. Android may limit which call details are provided. The role can affect other call-screening apps, so check Samsung spam protection before granting it. Telephony diagnostics are best-effort and depend on Android version, permissions, carrier privileges, and firmware. Ordinary apps cannot change protected modem/network configuration or Samsung CSC settings.

## Signing
Release signing is intentionally not configured with placeholder credentials. Configure a private keystore in secure CI secrets or a local untracked properties file before producing a release APK. Never commit keystores or passwords.
