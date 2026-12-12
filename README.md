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

The release build reads signing credentials only from environment variables:
- `ANDROID_KEYSTORE_PATH`: path to the private JKS/PKCS12 keystore.
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

For GitHub Actions, add repository Actions secrets named `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`. Store the base64-encoded keystore in `ANDROID_KEYSTORE_BASE64`; the workflow decodes it only into the runner's temporary directory and uploads a signed release APK only when all four secrets are present. Without signing credentials, release tasks fail rather than silently producing an unsigned release. Debug CI artifacts are validation-only and must not be distributed as upgrades.

Create and back up one long-lived release keystore before the first public release. Never rotate or replace it for routine updates: Android requires the same signing identity for in-place upgrades. Keep the keystore and passwords out of the repository, chat, build logs, and public artifacts. Increment `versionCode` for every published update.

Release signing is intentionally not configured with placeholder credentials. Configure a private keystore in secure CI secrets or a local untracked properties file before producing a release APK. Never commit keystores or passwords.
