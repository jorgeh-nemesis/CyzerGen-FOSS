# Changelog

All notable changes to Cyzer Gen are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.5.0] - 2027-01-01

### Changed

- Inline cards (result, generator options, presets, history, NIST and security settings) now use
  quiet frosted Haze panels with a low-alpha obsidian fill, soft sheen and hairline border over
  repositioned ambient blooms. Android 11 and older fall back to a flat dark surface.
- Preset quick-selects are arranged in a 2×2 frosted panel with full-width chip cells; option
  selectors share the same translucent glass controls.

## [1.4.0] - 2026-12-26

### Fixed

- The external **Generate for Cyzer Pass** screen no longer wraps “REGENERATE” mid-word: Use
  password and Regenerate are now stacked full-width actions, so the English and Portuguese
  labels fit on one line.

### Added

- **Generate for Cyzer Pass:** a focused generator activity answers the versioned
  `com.cyzer.cyzergen.action.GENERATE_PASSWORD` request from Cyzer Pass with the password returned
  directly as an activity result. The focused screen keeps the presets, options and entropy meter
  but has no clipboard or history actions, and Gen's own PIN/fingerprint lock is enforced first.
- **Caller verification:** requests are accepted only from the Cyzer Pass package
  (`com.cyzer.cyzerpass`) signed with the Cyzer suite certificate; the certificate is checked
  before any UI, generation or result. Unsupported contract versions return a typed error.
- Contract, certificate-pin and passphrase strength threshold unit tests (25 host-side tests in total).

## [1.3.0] - 2026-12-26

### Added

- Haze frosted glass (Haze 1.6.0) on the top bar, tabs and snackbar; content scrolls under the bar
  and blurs behind it on Android 12+.
- Frosted Haze lock-screen card over the static Signal-green blooms.
- Inline cards (generator options, password result, password history, security settings and NIST
  guideline cards) now frost the ambient blooms behind them with minimal Haze (20 dp blur), removing
  the flat plastic sheen.

### Changed

- Android 11 and older keep flat fills for top bars, snackbars, the lock card and inline cards.

## [1.2.0] - 2026-12-26

### Added

- Cyzer Signal visual refresh: brand green `#00CF6A` (with its `#06B051` companion) replaces the old
  palette, and the lock screen card, generator options, password result, NIST cards, password
  history and security settings use the grain-free dark glass surface.
- Dialogs and menus blur the content behind them on Android 12+ and draw over a frosted glass
  panel with a sheen and crisp hairline border. Older devices keep flat, solid surfaces.
- Secondary controls inside glass cards, such as character chips, use layered translucent fills
  and borders.
- Static ambient backdrop: an obsidian canvas with two faint Signal-green blooms behind every
  screen.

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
