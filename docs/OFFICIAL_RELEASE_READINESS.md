# Official release readiness

This document is the release gate for the first public/stable release. A green CI run or a signed APK alone is not sufficient to declare the app production-ready.

## Current baseline (2026-12-14)

- Application ID: `com.chinacallerid`
- Preparation build metadata: `0.5.1` / `versionCode 15` (unchanged; this is a hardening test build, not a new public version).
- Release-preparation branch: `chore/official-release-prep`.
- Latest signed hardening candidate source commit: `9c0059d9f4a20cb967c5b6e75f473cd811ecd0e0` (subsequent commits currently update release/privacy documentation only and require their own CI run).
- Latest signed candidate CI run: `49219722802` — all steps passed, including unit tests, lint, debug validation build, signed release assembly, certificate SHA-256 check, and package/version identity check.
- Signed test artifact ID: `16720675721`; artifact name: `signed-test-apk`; artifact ZIP SHA-256: `337005f1bd5c5e7a411cad85a2e54f7cd9ea5ff6ed18f87bb2903abb0263f4b8`.
- Extracted APK SHA-256: `27edf64960242056fba24fa74482816c8a44375316c9b272ecea8b314cd0d673`.
- Existing organization signing certificate must remain unchanged; CI verified the APK certificate against `signing/release-certificate.sha256`.
- Feature PR #2 and release-preparation PR #5 remain Draft. Neither is approved for merge or publication.
- No target-device acceptance result has yet been recorded for this candidate.
- The current exact-match identity seed contains 4 telecom and 11 courier/postal public hotlines. It is not a caller-authentication mechanism.
- No licensed/authorized bulk scam or nuisance-number dataset has been approved. Verified-risk warnings remain unavailable.

## Release principles

1. Never change the application ID or signing certificate for an in-place update.
2. Never publish a debug APK or a test artifact as a stable release.
3. Every public release increments both `versionCode` and `versionName`; version codes are strictly monotonic.
4. Do not merge or publish until the owner explicitly approves the tested candidate.
5. Keep private signing material in GitHub Actions secrets only. Never place keystores, passwords, private keys, or signing logs in the repository or public artifacts.
6. CI success proves reproducible build/test/signature checks only; it does not prove Samsung firmware compatibility.
7. Do not add scraped, leaked, user-submitted, or otherwise unlicensed phone-number datasets as confirmed risk intelligence.

## Required gates

### A. Source and build integrity

- [x] Unit tests pass in latest signed candidate CI run `49219722802`.
- [x] Lint passes in latest signed candidate CI run `49219722802`.
- [x] Release APK builds with the organization signing key.
- [x] APK signature certificate SHA-256 matches `signing/release-certificate.sha256` in CI.
- [x] APK package is `com.chinacallerid`; version metadata is `0.5.1` / `15`.
- [x] CI artifact ZIP digest matches GitHub's artifact digest; extracted APK SHA-256 is recorded above.
- [x] In-app update metadata requires the exact official asset/release URL and a valid GitHub SHA-256 digest; downloaded APK bytes are re-hashed before PackageInstaller receives them. Tests cover missing/malformed digests and tampered bytes.
- [x] Curated hotline identity records expire 365 days after source verification and are evaluated against the current date; expired records no longer produce labels.
- [ ] Review all changes in the release candidate PR; no unrelated feature or generated binary changes.
- [ ] Confirm the workflow builds the pinned source revision and the release artifact comes from that same revision.
- [ ] Confirm no debug-only suffix, test endpoint, placeholder, or diagnostic-only behavior is present in the release variant.

### B. Privacy, security, and permissions

- [x] Source review: launcher activity is the only exported activity; update receivers are not exported; CallScreeningService and AccessibilityService are exported only behind their Android binding permissions; Quick Settings tile is protected by `BIND_QUICK_SETTINGS_TILE`. Manifest permissions have documented purposes. Device/OS behavior and final owner review remain pending.
- [ ] Review AccessibilityService scope and package allowlist. No global screen scraping, gesture capability, or unrelated app traversal.
- [ ] Verify phone numbers, contacts, call logs, accessibility text, and SIM identifiers are not uploaded or written to logs.
- [x] Diagnostics persist aggregate counters, event types, and timestamps only; no package names, phone numbers, contact names, or screen text are included in the report. Sharing is user initiated. Regression test verifies legacy package field removal.
- [x] Backup policy is explicit: retain user display preferences, exclude aggregate accessibility diagnostics and transient updater state from cloud/device-transfer backups, and exclude the regenerable bundled caller-region database. Legacy and Android 12+ rules are both present; `allowBackup` remains enabled so user settings can migrate.
- [ ] Review update download URL validation, APK handoff, receiver export state, and Android's user-confirmed install flow.
- [ ] Verify no silent install, automatic call rejection, automatic answering, or unexpected default-dialer takeover.
- [ ] Finalize privacy notice, retention language, third-party data attribution, and verified operator/support contact information before public distribution.

### C. Data quality and legal provenance

- [ ] Every bundled external dataset has a recorded source, license/permission, attribution, version or retrieval date, and reproducible build process.
- [ ] Exact public hotline matching is described as a directory match, not caller authentication.
- [ ] Unknown numbers remain unknown; no enterprise or risk label is inferred from mobile prefixes.
- [ ] Scam/spam risk dataset is not enabled until redistribution rights, update cadence, correction/revocation, expiry, and provenance are documented.
- [ ] Community reports remain local and labeled as user reports/suspected nuisance; report volume alone never confirms fraud.
- [ ] Expired, disputed, withdrawn, and corrected records stop producing strong warnings.

### D. Target-device acceptance

Primary device: Samsung Galaxy Z Flip5 SM-F731N, Android 16 / One UI 8.5.

- [ ] Same-signature in-place upgrade from the previous installed version succeeds without uninstalling.
- [ ] First launch, permission states, process restart, reboot, and offline database lookup work.
- [ ] Caller-region notification and existing call behavior pass without missed, rejected, or silenced calls.
- [ ] Call-log repeated rows each receive the correct independent label.
- [ ] Dial-pad typing, deletion, and number replacement update labels correctly.
- [ ] Incoming-call screens tested separately while locked and unlocked; do not infer one result from the other.
- [ ] Cover screen and inner screen tested separately.
- [ ] Scrolling, fold/unfold, rotation, screen lock/unlock, and app switching produce no stale or misplaced overlays.
- [ ] Labels do not cover or intercept answer/end controls.
- [ ] Quick Settings tile and in-app master switch remain synchronized.
- [ ] 5G/SIM diagnostics are checked against device settings and carrier state; unsupported fields are reported as unavailable, not guessed.
- [ ] Device test report contains no phone numbers, IMEI, IMSI, ICCID, contact names, or unredacted call screenshots.

### E. Release operation and rollback

- [ ] Owner explicitly approves the exact commit SHA and artifact SHA-256.
- [ ] Release notes list user-visible changes, limitations, permissions, and known issues.
- [ ] Stable release is published only from the reviewed main-branch commit using the existing organization key.
- [ ] Published asset name is exactly `china-caller-id.apk` for in-app update compatibility.
- [ ] Tag and GitHub Release version match the APK metadata.
- [ ] Verify in-app update discovery and user-confirmed installation from the preceding stable version.
- [ ] Retain the prior stable APK and its SHA-256 as a rollback reference; never attempt a downgrade with a lower versionCode.
- [ ] Keep the release candidate PR Draft until all required gates are satisfied.

## Audit findings and safeguards

- The manifest retains `android:allowBackup="true"` to preserve user preference migration. `@xml/backup_rules` and `@xml/data_extraction_rules` exclude `caller_region_overlay_diagnostics.xml`, `caller_id_update.xml`, and the regenerable `caller_regions.db` from legacy, cloud, and device-transfer backups. The app preference files `caller_info_preferences.xml` and `overlay_display.xml` remain eligible for migration.
- The manifest requests `INTERNET`, `READ_PHONE_STATE`, `POST_NOTIFICATIONS`, and `REQUEST_INSTALL_PACKAGES`. Their purposes are documented in the privacy draft; final necessity and UI disclosure still require owner review.
- The risk preference previously defaulted to enabled despite there being no authorized risk dataset. The preparation branch now hard-gates the risk-warning setting off, disables the UI switch, and adds regression tests until an authorized dataset is available.
- The overlay diagnostics now persist aggregate counters, event types, and timestamps only; no supported or unsupported application package names are retained. Each event also removes the legacy `last_event_package` preference left by older builds. The report explicitly states that it excludes phone numbers, contact names, SMS text, screen text, and app package names. Automated coverage verifies removal of a pre-existing legacy package field. The remaining review is to inspect the full diagnostic export path and confirm the UI disclosure matches the final APK.
- The update flow now checks the GitHub asset SHA-256 metadata and verifies the downloaded APK bytes before handing the file to Android PackageInstaller. Android still enforces package signature continuity and user confirmation.
- The AccessibilityService XML declares view-content retrieval and interactive-window access, but disables gesture execution. Source review confirms root package filtering occurs before node-tree traversal; however SystemUI is intentionally allowlisted for Samsung lock-screen/cover-call compatibility and can expose unrelated SystemUI windows. Do not mark this gate complete until a safe window-type/call-state restriction is proven on target hardware.

## Current blockers

1. Source-level review of permissions and exported components is partially complete. SystemUI remains in the accessibility package allowlist because Samsung may host locked/cover incoming-call UI there; the current service enumerates all accessible windows on all displays and then filters by package, so unrelated SystemUI surfaces may still be traversed. The in-app consent text and privacy draft now disclose this scope accurately. Do not narrow this blindly: first obtain Samsung lock-screen/cover-call window evidence, then add a tested window-type or call-state restriction. Diagnostic report text and legacy-field cleanup are implemented; source review of export state and update validation is complete, while end-to-end device verification remains pending.
2. Real-device acceptance on SM-F731N has not been recorded for the current candidate.
3. The Samsung native dialer/phone-settings integration probe result is still required before making any system-integration claim.
4. Public hotline records cover only a small, explicit set of published customer-service numbers.
5. No authorized bulk scam/spam risk-number dataset or redistribution license has been established.
6. Privacy notice and final permission/exported-component review must be completed before public stable distribution. Backup inclusion/exclusion rules are implemented and passed Android CI run `49215623345`; retain the device-transfer and preference-migration acceptance check.

## Candidate test record

| Field | Value |
|---|---|
| Preparation branch | `chore/official-release-prep` |
| Signed candidate source commit | `9c0059d9f4a20cb967c5b6e75f473cd811ecd0e0` |
| Signed candidate CI run | `49219722802` (success) |
| Preparation APK metadata | `0.5.1` / `15` |
| Signed artifact ID | `16720675721` |
| Artifact ZIP SHA-256 | `337005f1bd5c5e7a411cad85a2e54f7cd9ea5ff6ed18f87bb2903abb0263f4b8` |
| APK SHA-256 | `27edf64960242056fba24fa74482816c8a44375316c9b272ecea8b314cd0d673` |
| Device acceptance | Pending |
| Owner approval | Pending |
| Stable publication | Not authorized |


## CI status update — 2026-12-14

- Workflow run `49220635929` for commit `a740bdffda3c683f5f36f6a219be44fb461e0e62` failed during Robolectric test runtime artifact retrieval. The logs show `MavenArtifactFetcher` / `IOException` failures; the configured single retry also failed.
- The 28 reported test failures are all associated with that remote artifact-fetch stack trace. This run does not establish that the changed application code has passed tests.
- Lint, debug validation, signed Release APK assembly, organization-certificate verification, and artifact upload were skipped after the test task failed.
- The current PR head `09ac9f7ece359da92ba80bf866f0822f6d2e7d31` contains the manual, exact-commit/exact-artifact release gate. It has not yet produced a successful CI run or a new signed APK artifact.
- The earlier successful signed APK at `9c0059d9f4a20cb967c5b6e75f473cd811ecd0e0` remains historical evidence only; it is not the current PR candidate and must not be used as the stable release artifact.
- Stable publication remains unauthorized. Do not mark the source/build gate complete until the current reviewed head has a successful CI run and its exact signed APK digest is recorded.
