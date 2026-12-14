# China Caller ID

Android app for mainland-China caller-region lookup and Samsung SM-F731N / China Unicom 5G diagnostics.

## Modules
- Caller ID: local SQLite region lookup plus an exact-match, provenance-backed seed directory for published courier and telecom customer-service hotlines. Calls are always passed through.
- Identity labels: currently includes 4 operator service codes and 11 courier/postal service codes. These identify published service hotlines only; they do not verify the identity of a caller using an ordinary mobile number.
- Visible region overlay (in development): an opt-in AccessibilityService reads visible number text and screen bounds in supported dialer, in-call, contacts, and messaging screens, then draws non-touchable translucent labels above those apps. It does not modify Samsung Phone's internal layout. Compatibility with the target Samsung firmware is not yet device-verified.
- 5G diagnostics: best-effort device/build/SIM/network observations through public Android APIs, plus the published SM-F731N NR band profile. It does not claim to unlock modem bands, edit CSC, or force NR modes.

## Offline phone-prefix data
The CI build runs `python scripts/build_phone_prefix_asset.py` to download the pinned MIT-licensed upstream `phone.dat` and convert it to `app/src/main/assets/phone_prefixes.csv`. Run this script before a local build if you want the database bundled. See `THIRD_PARTY_NOTICES.md`.

The mobile prefix index covers mainland-China mobile allocation prefixes; fixed-line area codes are provided by a separate directory. A separate exact-number directory recognizes a limited set of government-published courier and operator service hotlines. It does not infer company identity from mobile prefixes. Unknown numbers return no identity label rather than a guess.

Phone-prefix attribution is approximate. Number portability means the originally assigned carrier may differ from the current carrier. This is not subscriber identity verification.

## In-app updates

The app checks the latest stable GitHub Release for this repository when the user taps **检查软件更新**. Published releases must include the signed APK asset named `china-caller-id.apk`; the app validates the GitHub download URL before handing the APK to Android Download Manager. When the download completes, an internal receiver hands the APK to Android PackageInstaller and opens the system confirmation UI. Android retains control of installation confirmation. On Android 8 and later, the app may need permission under **Install unknown apps**. The app never silently installs updates.

To prepare an update, increment both `versionCode` and `versionName` in `app/build.gradle.kts`, update `CHANGELOG.md`, and merge the reviewed source to `main`. A push to `main` only runs Android CI and creates a signed build artifact; it does not publish a GitHub Release. Stable publication is a separate, owner-approved manual workflow dispatch that must name the exact `main` commit, its successful Android CI run ID, and the APK SHA-256. The publisher downloads that exact CI artifact, rechecks its digest, organization signing certificate, package identity, and version metadata, then creates the matching tag and GitHub Release. Keep the same application ID and organization signing key for every release. Do not distribute debug APKs as updates.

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

For GitHub Actions, this repository reuses the organization-level Actions secrets already used by CoverOS:
- `SIGNING_KEYSTORE_BASE64`: base64-encoded shared organization keystore.
- `SIGNING_STORE_PASSWORD`: keystore password.
- `SIGNING_KEY_PASSWORD`: private-key password.

The workflow discovers the single private-key alias from the keystore rather than assuming a particular alias name. It decodes the keystore only into the runner's temporary directory, verifies that the private key can be unlocked, builds the signed release APK, and checks its certificate SHA-256 against `signing/release-certificate.sha256` before uploading it. Debug CI artifacts are validation-only and must not be distributed as upgrades.

The first signed GitHub Release (0.3.0) has been published and its APK certificate and package identity were verified by CI. The organization-level signing key is already configured in Actions secrets and must remain unchanged for every future update: Android requires the same signing identity for in-place upgrades. Keep the keystore and passwords out of the repository, chat, build logs, and public artifacts. Increment `versionCode` for every published update.

Do not create a replacement keystore or use a local/debug key for a public update. The release workflow uses the existing organization key, verifies its certificate SHA-256 against `signing/release-certificate.sha256`, and only then publishes the APK.
