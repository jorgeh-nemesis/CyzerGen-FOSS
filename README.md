# Cyzer Gen FOSS

An offline-first Android password & passphrase generator built with Kotlin and Jetpack Compose — the companion generator to **Cyzer Pass**.

Cyzer Gen creates strong, random credentials entirely on-device. No network, no cloud, no telemetry. Generate, copy, and hand off to your vault; nothing is ever sent anywhere.

## Screenshots

| Passwords or passphrases with a live entropy meter and one-tap copy | Built-in NIST guidance and an optional PIN or fingerprint lock |
| --- | --- |
| ![Cyzer Gen generator screen in passphrase mode with the strength meter, next to a generated password and the security policies settings](assets/screenshots/cyzer-gen-generator.png) | ![Cyzer Gen NIST guidelines tab, next to the PIN keypad with fingerprint unlock](assets/screenshots/cyzer-gen-nist-unlock.png) |

## Key Security Properties

* **No network access:** `android.permission.INTERNET` is never declared. Generation, strength estimation, and clipboard handling are 100% local.
* **CSPRNG:** passwords are generated with `java.security.SecureRandom`, guaranteeing at least one character from every enabled character class.
* **Clipboard auto-clear:** copied passwords are flagged sensitive on Android 13+ and the clipboard is cleared **45 seconds** later by a timer that keeps running while the app is locked or in the background. It holds only a hash of the copied text. Android 10+ hides the clipboard from apps in the background; in that case the app clears it without checking what it holds, and it only skips the clear when it can read the clipboard and finds something else.
* **No persisted history:** the recent-passwords list is in-memory only (last 5) and is never written to disk, a database, or backups. It is cleared whenever the app locks.
* **Optional app lock:** a 4–6 digit PIN, stored as a BCrypt hash (cost 12) in `EncryptedSharedPreferences`. Optional — the generator works with no lock configured. If the Keystore-backed store cannot be opened (for example after a restore), the unusable lock is reset instead of trapping you on the lock screen.
* **PIN brute-force resistance:** the fifth wrong PIN starts a 30-second lockout that doubles with each further failure, up to 30 minutes. The counter and deadline are persisted, so restarting the app does not reset them, and within one boot the wait is measured on the monotonic clock so changing the device clock does not shorten it.
* **Re-lock:** the app locks whenever it leaves the foreground.
* **Verified Cyzer Pass hand-off:** the exported "generate for Cyzer Pass" activity accepts requests only from `com.cyzer.cyzerpass` signed with the Cyzer suite certificate, checked before anything is generated or returned. The optional PIN/fingerprint lock is enforced first. The generated password goes back only through the activity result, and the focused external screen offers no clipboard or recent-history actions.
* **Biometric unlock:** fingerprint unlock uses `BiometricPrompt` with `BIOMETRIC_STRONG` and an Android Keystore AES key that requires user authentication for every use and is invalidated when a new fingerprint is enrolled. The app unlocks only after the Keystore accepts the authenticated cipher. The PIN always remains the fallback, and a successful biometric unlock clears the PIN lockout. Biometric unlock enabled in v1.0.0 used a key that was not tied to authentication, so it must be turned on again.
* **Screen capture blocked:** release builds set `FLAG_SECURE`, which prevents screenshots, screen recordings and task-switcher previews of generated secrets. Debug builds leave it off for development.
* **Release hardening:** release builds are minified and resource-shrunk with R8.

## Features

* **Password mode** with per-class toggles (lower / upper / digits / symbols), an exclude-similar-characters option, and an 8–64 length slider.
* **Passphrase mode** built on a 2,053-word English wordlist, with a 3–10 word count and per-word capitalization.
* **One-tap presets:** NIST Strong (24 characters of letters and digits, no required symbols: length over forced complexity), Memorable (five capitalized words), PIN-only (six digits) and URL-safe (16 characters).
* **Live entropy & strength meter:** a segmented, animated meter plus bit count updates in real time as you change length or character sets.
* **NIST Guidelines tab:** a short, readable summary of NIST SP 800-63B recommendations (length over complexity, no forced rotation, mutation masking).
* **Copy feedback:** copy icon morphs to a checkmark with light haptic feedback — no toast, no popup.
* **Generate for Cyzer Pass:** when Cyzer Pass asks for a password, Gen opens a focused generator (same options, presets and entropy meter) whose **Use password** action returns the secret straight to the Pass editor.
* **English & Brazilian Portuguese**, switchable at runtime.
* Shared design language with Cyzer Pass (accent `#2EFC54` on dark elevated surfaces) and Cyzer identity v3.0 typography: Inter for the interface and JetBrains Mono for the wordmark, generated secrets and PIN digits, both bundled (SIL OFL 1.1; licenses in `assets/fonts/`).

## Project structure

```
app/src/main/java/com/cyzer/cyzergen/
  MainActivity.kt                 Entry point, locale + lock gate
  GeneratePasswordActivity.kt     Verified Cyzer Pass request handler (activity result)
  contract/
    GeneratePasswordContract.kt   Versioned action/extras + caller package and certificate pin
  domain/
    PasswordGenerator.kt          SecureRandom password/passphrase generation
    CharacterPools.kt             Shared character pools + pool-size math
    EntropyCalculator.kt          Bits + strength thresholds
    WordList.kt                   Passphrase wordlist
  data/
    PreferencesManager.kt         Locale / lock preferences
    AuthManager.kt                PIN verification + persisted lockout
    LockoutPolicy.kt              Backoff rules (monotonic clock, injectable for tests)
    SecurePreferencesManager.kt   BCrypt PIN hash + lockout state (EncryptedSharedPreferences)
    BiometricKeyManager.kt        Authentication-bound Keystore key for biometric unlock
  ui/
    MainActivity hosts MainScreen (Generator / NIST tabs)
    screens/                      Generator, external GeneratePasswordScreen, lock, PIN wizards
    components/                   Keypad, PIN dots, wordmark, strength meter, copy button
    theme/                        Shared Cyzer palette, shapes, bundled Inter / JetBrains Mono typography
  util/
    SecureClipboard.kt            Sensitive clipboard + 45 s app-scoped auto-clear
    LocaleHelper.kt               Runtime locale wrapping
```

## Requirements

* JDK 17
* Android SDK with `compileSdk 37` and platform 37 installed
* `minSdk 24` · `targetSdk 37`
* The bundled Gradle wrapper

## Building

```bash
git clone https://github.com/jorgeh-nemesis/CyzerGen-FOSS.git
cd CyzerGen-FOSS
./gradlew assembleDebug      # debug build
./gradlew assembleRelease    # release build
```

Release builds are minified and resource-shrunk with R8, and signed with the Cyzer suite key. See
[`RELEASE.md`](RELEASE.md) for the maintainer procedure.

## Testing

```bash
./gradlew test
```

The 25 host-side tests cover password generation (character classes, exclusions), the entropy
calculator, the persisted lockout policy (backoff, restart persistence, clock changes), the
clipboard clear decision, the Cyzer Pass contract (action/version constants, certificate pin) and
passphrase strength thresholds.

## Icons

The **Cyzer Suite Icons** source SVGs for this app live in
[`assets/cyzer-suite-icons/`](assets/cyzer-suite-icons/):

* `cyzer-gen-dark.svg` — dark variant used by the launcher icons
* `cyzer-gen-transparent.svg` — transparent-background variant

## Download

The latest signed APK is published on GitHub Releases in the Cyzer
organization:

* [CyzerCorp/CyzerGen-FOSS · latest release](https://github.com/CyzerCorp/CyzerGen-FOSS/releases/latest)
* Asset: `CyzerGen-v1.5.0.apk`

[`CyzerCorp/CyzerGen-FOSS`](https://github.com/CyzerCorp/CyzerGen-FOSS) is a
read-only download mirror of
[`jorgeh-nemesis/CyzerGen-FOSS`](https://github.com/jorgeh-nemesis/CyzerGen-FOSS).
Branches, tags and releases are synced automatically by
[`mirror.yml`](.github/workflows/mirror.yml); issues and pull requests are
handled in the canonical repository. See [`docs/MIRROR.md`](docs/MIRROR.md).

Cyzer Gen requires Android 7.0 or newer (`minSdk 24`). If you previously
installed a debug build, uninstall it before installing the release APK;
debug and release builds use different signing keys.

## Verifying the APK

Each release includes `SHA256SUMS.txt` and is signed with the Cyzer suite
release key. Its certificate fingerprint is:

`57:AD:4C:6E:22:75:2E:D4:99:CF:37:D5:AD:FF:8F:06:6F:90:08:68:AE:EE:FF:94:3B:A2:34:87:5F:B2:0A:5C`

Verify a download:

```bash
sha256sum -c SHA256SUMS.txt
apksigner verify --print-certs CyzerGen-v1.5.0.apk
```

The certificate digest printed by `apksigner` must match the fingerprint above.

## Maintainer

Developed and maintained by **Cyzer**.

* Website: [cyzer.com.br](https://cyzer.com.br)
* Source / Issues / Pull requests: [jorgeh-nemesis/CyzerGen-FOSS](https://github.com/jorgeh-nemesis/CyzerGen-FOSS)
* Downloads: [CyzerCorp/CyzerGen-FOSS](https://github.com/CyzerCorp/CyzerGen-FOSS) (read-only mirror)
* Mirror runbook: [`docs/MIRROR.md`](docs/MIRROR.md)

## License

Mozilla Public License 2.0 (MPL-2.0), see `LICENSE` for details.
