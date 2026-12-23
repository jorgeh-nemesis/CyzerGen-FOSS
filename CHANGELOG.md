# Changelog

All notable changes to Cyzer Gen are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.1.0] - 2026-12-23

### Added

- Persisted PIN lockout: the fifth wrong PIN starts a 30-second lockout that doubles up to 30 minutes.
  The counter and deadline survive restarts, and a countdown replaces the old "restart the app" message.
- Re-lock whenever the app leaves the foreground; the recent-passwords list and current secret are
  cleared at the same time.
- Biometric unlock is now bound to an Android Keystore key that requires authentication for every use
  and is invalidated by new fingerprint enrollment. Unlocking requires the Keystore to accept the
  authenticated cipher.
- Bundled Inter and JetBrains Mono typography (SIL OFL 1.1) per Cyzer identity v3.0.
- Unit tests for the lockout policy and the clipboard clear decision (20 host-side tests in total).

### Changed

- The **NIST Strong** preset is now length-focused: 24 characters of letters and digits with no
  required symbols, matching the NIST tab's advice.
- The clipboard timer runs in an app-wide scope and keeps only a hash of the copied text. When Android
  hides the clipboard from the background app, it is cleared without checking its contents.
- `FLAG_SECURE` is applied to release builds only; debug builds leave it off.
- Release builds are minified and resource-shrunk with R8.
- Dependencies: `security-crypto` 1.1.0 (stable), Java 17 target, and dependency versions moved into the
  version catalog.

### Fixed

- Restarting the app no longer resets the PIN attempt counter.
- Biometric unlock no longer depends on a key that was not tied to authentication. Biometric unlock
  enabled in v1.0.0 must be turned on again.

### Removed

- The empty placeholder `LockViewModelTest` and the unreachable biometric steps of the change-PIN wizard.

## [1.0.0] - 2026-12-15

### Added

- First signed FOSS release of Cyzer Gen.
- Password generation with per-class toggles, an exclude-similar option and an
  8-64 character length slider.
- Passphrase generation with word count and capitalization controls.
- One-tap presets (NIST Strong, Memorable, PIN-only, URL-safe), live entropy
  and strength meter, and a NIST SP 800-63B reference tab.
- Clipboard auto-clear after 45 seconds, optional PIN/biometric lock, and
  `FLAG_SECURE` screen capture blocking.
- English and Brazilian Portuguese interfaces.
- Cyzer Suite Icons dark launcher icon plus dark and transparent source SVGs
  under `assets/cyzer-suite-icons/`.
- Signed release APK published with `SHA256SUMS.txt`.
