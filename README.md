# Cyzer Gen FOSS

An offline-first Android password & passphrase generator built with Kotlin and Jetpack Compose — the companion generator to **Cyzer Pass**.

Cyzer Gen creates strong, random credentials entirely on-device. No network, no cloud, no telemetry. Generate, copy, and hand off to your vault; nothing is ever sent anywhere.

## Key Security Properties

* **No network access:** `android.permission.INTERNET` is never declared. Generation, strength estimation, and clipboard handling are 100% local.
* **CSPRNG:** passwords are generated with `java.security.SecureRandom`, guaranteeing at least one character from every enabled character class.
* **Clipboard auto-clear:** copied passwords are flagged sensitive on Android 13+ and wiped after **45 seconds** — only if the clipboard still holds what Cyzer Gen put there, so a newer copy is never clobbered.
* **No persisted history:** the recent-passwords list is in-memory only (last 5) and is never written to disk, a database, or backups.
* **Optional app lock:** PIN and/or biometric (fingerprint) unlock, backed by Android Keystore, with a PIN fallback. Optional — the generator works with no lock configured.
* **Screen capture blocked:** `FLAG_SECURE` prevents screenshots and task-switcher previews of generated secrets.

## Features

* **Password mode** with per-class toggles (lower / upper / digits / symbols), an exclude-similar-characters option, and an 8–64 length slider.
* **Passphrase mode** built on a large English wordlist, with word count and per-word capitalization.
* **One-tap presets:** NIST Strong, Memorable, PIN-only, URL-safe.
* **Live entropy & strength meter:** a segmented, animated meter plus bit count updates in real time as you change length or character sets.
* **NIST Guidelines tab:** a short, readable summary of NIST SP 800-63B recommendations (length over complexity, no forced rotation, mutation masking).
* **Copy feedback:** copy icon morphs to a checkmark with light haptic feedback — no toast, no popup.
* **English & Brazilian Portuguese**, switchable at runtime.
* Shared design language with Cyzer Pass (accent `#2EFC54` on dark elevated surfaces).

## Project structure

```
app/src/main/java/com/cyzer/cyzergen/
  MainActivity.kt                 Entry point, locale + lock gate
  domain/
    PasswordGenerator.kt          SecureRandom password/passphrase generation
    CharacterPools.kt             Shared character pools + pool-size math
    EntropyCalculator.kt          Bits + strength thresholds
    WordList.kt                   Passphrase wordlist
  data/
    PreferencesManager.kt         Locale / lock preferences
    AuthManager.kt                PIN verification + lockout
    BiometricKeyManager.kt        Keystore-backed biometric key
  ui/
    MainActivity hosts MainScreen (Generator / NIST tabs)
    screens/                      Generator, lock, PIN setup/change wizards
    components/                   Keypad, PIN dots, wordmark, strength meter, copy button
    theme/                        Shared Cyzer palette, shapes, typography
  util/
    SecureClipboard.kt            Sensitive clipboard + 45s auto-clear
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

Release signing is optional. Provide your own keystore via the standard Android signing setup if you want a signed release APK.

## Testing

```bash
./gradlew test
```

## Icons

The **Cyzer Suite Icons** source SVGs for this app live in
[`assets/cyzer-suite-icons/`](assets/cyzer-suite-icons/):

* `cyzer-gen-dark.svg` — dark variant used by the launcher icons
* `cyzer-gen-transparent.svg` — transparent-background variant

## Maintainer

Developed and maintained by **Cyzer**.

* Website: [cyzer.com.br](https://cyzer.com.br)
* Source / Issues: [GitHub Repository](https://github.com/jorgeh-nemesis/CyzerGen-FOSS)

## License

Mozilla Public License 2.0 (MPL-2.0), see `LICENSE` for details.
