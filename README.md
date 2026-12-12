# China Caller ID

Android app for mainland-China caller-region lookup and Samsung SM-F731N / China Unicom 5G diagnostics.

## Modules
- Caller ID: Android CallScreeningService integration (keeps Samsung Phone as the default dialer), a local SQLite prefix database, and a notification containing the matched region. Calls are always passed through.
- 5G diagnostics: best-effort device/build/SIM/network observations through public Android APIs, plus the published SM-F731N NR band profile. It does not claim to unlock modem bands, edit CSC, or force NR modes.

## Offline phone-prefix data
The CI build runs `python scripts/build_phone_prefix_asset.py` to download the pinned MIT-licensed upstream `phone.dat` and convert it to `app/src/main/assets/phone_prefixes.csv`. Run this script before a local build if you want the database bundled. See `THIRD_PARTY_NOTICES.md`.

The bundled index currently covers seven-digit prefixes for mainland-China mobile numbers only; it does not provide landline area-code lookup. Unsupported, malformed, or unknown numbers return no attribution rather than a guess.

Phone-prefix attribution is approximate. Number portability means the originally assigned carrier may differ from the current carrier. This is not subscriber identity verification.

## Build
```bash
python scripts/build_phone_prefix_asset.py
gradle testDebugUnitTest testReleaseUnitTest lintDebug assembleDebug
```

## Limitations and permissions
The app requests the Call Screening role only when the user explicitly enables it. Android may limit which call details are provided. The role can affect other call-screening apps, so check Samsung spam protection before granting it. Telephony diagnostics are best-effort and depend on Android version, permissions, carrier privileges, and firmware. Ordinary apps cannot change protected modem/network configuration or Samsung CSC settings.

## Signing

The release build reads signing credentials only from environment variables:
- `ANDROID_KEYSTORE_PATH`: path to the private JKS/PKCS12 keystore.
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

For GitHub Actions, this repository reuses the organization-level Actions secrets already used by CoverOS:
- `SIGNING_KEYSTORE_BASE64`: base64-encoded shared organization keystore.
- `SIGNING_STORE_PASSWORD`: keystore password.
- `SIGNING_KEY_PASSWORD`: private-key password.

The workflow discovers the single private-key alias from the keystore rather than assuming a particular alias name. It decodes the keystore only into the runner's temporary directory, verifies that the private key can be unlocked, builds the signed release APK, and checks its certificate SHA-256 against `signing/release-certificate.sha256` before uploading it. Debug CI artifacts are validation-only and must not be distributed as upgrades.

Maintain one backed-up, long-lived release keystore. Never rotate or replace it for routine updates: Android requires the same signing identity for in-place upgrades. Keep the keystore and passwords out of the repository, chat, build logs, and public artifacts. Increment `versionCode` for every published update.

On pushes to `main`, GitHub Actions attempts to produce a signed release APK when all organization signing secrets are available. The workflow verifies the signing certificate and package/version identity before uploading the `signed-release-apk` artifact. If signing secrets are unavailable, the signed release step is skipped; a debug validation APK is not a substitute for an upgrade APK. Real-device validation on the SM-F731N remains a separate acceptance step. Never commit keystores or passwords.
