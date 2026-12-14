# Official release readiness

This document is the release gate for the first public/stable release. A green CI run or a signed APK alone is not sufficient to declare the app production-ready.

## Current baseline (2026-12-14)

- Application ID: `com.chinacallerid`
- Last signed test baseline: `0.5.1` / `versionCode 15`
- Release-preparation branch: `chore/official-release-prep`; its hardening changes have not yet passed CI or produced a new APK.
- Existing organization signing certificate must remain unchanged.
- Feature PR #2 remains Draft and must not be merged as a release decision.
- The 0.5.1 baseline passed unit tests, lint, release assembly, signing-certificate verification, and package/version identity checks in CI run `49202970755`.
- No target-device acceptance result has yet been recorded for this baseline.
- The current exact-match identity seed contains 4 telecom and 11 courier/postal public hotlines. It is not a caller-authentication mechanism.
- No licensed/authorized bulk scam or nuisance-number dataset has been approved. Verified-risk warnings remain unavailable.

## Release principles

1. Never change the application ID or signing certificate for an in-place update.
2. Never publish a debug APK or a test artifact as a stable release.
3. Every release increments both `versionCode` and `versionName`; version codes are strictly monotonic.
4. Do not merge or publish until the owner explicitly approves the tested candidate.
5. Keep private signing material in GitHub Actions secrets only. Never place keystores, passwords, private keys, or signing logs in the repository or public artifacts.
6. CI success proves reproducible build/test/signature checks only; it does not prove Samsung firmware compatibility.
7. Do not add scraped, leaked, user-submitted, or otherwise unlicensed phone-number datasets as confirmed risk intelligence.

## Required gates

### A. Source and build integrity

- [ ] Review all changes in the release candidate PR; no unrelated feature or generated binary changes.
- [ ] Confirm the workflow builds the pinned source revision and the release artifact comes from that same revision.
- [ ] Unit tests pass for Debug and Release variants.
- [ ] Lint passes for Debug and Release variants.
- [ ] Release APK builds with the organization signing key.
- [ ] APK signature certificate SHA-256 equals `signing/release-certificate.sha256`.
- [ ] APK package is exactly `com.chinacallerid`.
- [ ] APK `versionName` and `versionCode` match the reviewed release metadata.
- [ ] Record artifact SHA-256 and CI run/artifact identifiers in the release notes or release record.
- [ ] Confirm no debug-only suffix, test endpoint, placeholder, or diagnostic-only behavior is present in the release variant.

### B. Privacy, security, and permissions

- [ ] Review every manifest permission and exported component; each must have a documented purpose and minimum required exposure.
- [ ] Review AccessibilityService scope and package allowlist. No global screen scraping, gesture capability, or unrelated app traversal.
- [ ] Verify phone numbers, contacts, call logs, accessibility text, and SIM identifiers are not uploaded or written to logs.
- [ ] Verify diagnostics are privacy-safe and user-initiated; redact personal data from exported reports.
- [ ] Review backup behavior and sensitive preferences/database contents; document whether app backup is appropriate.
- [ ] Review update download URL validation, APK handoff, receiver export state, and Android's user-confirmed install flow.
- [ ] Verify no silent install, automatic call rejection, automatic answering, or unexpected default-dialer takeover.
- [ ] Verify privacy notice, data retention, third-party data attribution, and support/contact information are included before public distribution.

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

- The manifest currently declares `android:allowBackup="true"`. This is not changed in this preparation patch; backup inclusion/exclusion and device-transfer behavior must be explicitly reviewed before stable release.
- The manifest requests `INTERNET`, `READ_PHONE_STATE`, `POST_NOTIFICATIONS`, and `REQUEST_INSTALL_PACKAGES`. Their user-visible purpose and necessity must be documented in the final privacy/permission review.
- The risk preference previously defaulted to enabled despite there being no authorized risk dataset. The preparation branch now hard-gates the risk-warning setting off, disables the UI switch, and adds regression tests until an authorized dataset is available.
- The overlay diagnostics currently persist aggregate counters, event types, and supported package names locally; they intentionally do not persist phone-number text, contact names, or screen contents. The export/report path must still be reviewed before release.

## Current blockers

1. Release-preparation changes have not yet passed CI; no APK has been built from `chore/official-release-prep`.
2. Real-device acceptance on SM-F731N has not been recorded for the current candidate.
3. The Samsung native dialer/phone-settings integration probe result is still required before making any system-integration claim.
4. Public hotline records cover only a small, explicit set of published customer-service numbers.
5. No authorized bulk scam/spam risk-number dataset or redistribution license has been established.
6. Privacy notice, backup decision, and final permission/exported-component review must be completed before public stable distribution.

## Candidate test record

| Field | Value |
|---|---|
| Last signed test baseline | 0.5.1 / 15 |
| Baseline source branch | `feature/official-release-identity-settings` |
| Baseline source commit | `422ae047559e33782d9c7d66bbcde1ce2b411908` |
| Baseline CI run | `49202970755` |
| Preparation branch | `chore/official-release-prep` |
| Preparation source commit | Pending CI |
| Device acceptance | Pending |
| Owner approval | Pending |
| Stable publication | Not authorized |
