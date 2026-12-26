# Chisto

**Chisto** — лёгкий менеджер и деблоатер приложений для Android и Android TV. Позволяет отключать и удалять системные и пользовательские приложения через Shizuku, root или ADB, без компьютера. Основано на [Canta](https://github.com/samolego/Canta).

## Chisto APK Build Instructions

Chisto is a lightweight Android/TV debloater and app manager, based on Canta.
This project builds two APKs from the same UI:

| Flavor | App id | Launcher | Purpose |
| --- | --- | --- | --- |
| `phone` | `io.github.samolego.canta` | standard `LAUNCHER` | phones and tablets |
| `tv` | `io.github.samolego.canta.tv` | `LEANBACK_LAUNCHER` + TV banner | Android TV / boxes |

The TV build uses a separate app id, so both can be installed at once.

## Download

Latest release: **[Chisto 4.4.1](https://github.com/moseszz007/Chisto/releases/tag/v4.4.1)**

- [Phone / tablet - androidApp-phone-release.apk](https://github.com/moseszz007/Chisto/releases/download/v4.4.1/androidApp-phone-release.apk)
- [Android TV / box - androidApp-tv-release.apk](https://github.com/moseszz007/Chisto/releases/download/v4.4.1/androidApp-tv-release.apk)
- [SHA256 checksums](https://github.com/moseszz007/Chisto/releases/download/v4.4.1/SHA256SUMS.txt)

Both APKs are signed. The package name is kept from Canta, so updates install over the previous version and keep settings and Shizuku access.

## Building

Open PowerShell in this directory and run:

```powershell
# Phone (regular interface)
.\gradlew :androidApp:assemblePhoneDebug

# Android TV
.\gradlew :androidApp:assembleTvDebug
```

Release builds:

```powershell
.\gradlew :androidApp:assemblePhoneRelease
.\gradlew :androidApp:assembleTvRelease
```

Create a `key.properties` file with your keystore to sign release builds.

## Output location

- `androidApp/build/outputs/apk/phone/debug/androidApp-phone-debug.apk`
- `androidApp/build/outputs/apk/tv/debug/androidApp-tv-debug.apk`
- `.../release/androidApp-phone-release.apk` and `androidApp-tv-release.apk`

## Features

- Android TV focus handling (works on phones too)
- Three privilege backends: Shizuku, root (`su`) and ADB over Wi-Fi for remote devices
- **Disable by default** (apps stay installed and keep their data) with a Disabled tab to switch them back on
- **Restore point**: one tap to undo the last disable/uninstall
- **Midnight-teal design**: always-dark navy glass cards, teal/violet accents, animated aurora backdrop, staggered tile and wizard transitions, with bundled Inter (text) and Syne (headings) fonts under the SIL OFL
- **TV clean-up wizard**: step-by-step review (recommended / at your discretion / not touched sections), clear description and tested-list count for every package, then disable or uninstall with one tap; the merged database has 1496 packages (ChistyTV + TVCleanzer/CleanYourTV, 472 tested lists, 9 platform rule sets)
- **On-device journal**: restore apps disabled by Chisto, even after reconnecting
- **TV report** with copy support
- **AdGuard DNS** one-click with a connectivity check and rollback
- **CleanYourTV Launcher** install and set as home
- **LeanKey** keyboard install, switch and restore
- **SmartTube + Happ** install and Happ subscription import
- **mDNS discovery** of TVs advertising wireless debugging
- "Select All" functionality
- Quick category filters
- Brief Russian descriptions of apps in the list and the full text in the app dialog
  (a bundled translation of the UAD descriptions, English as the fallback)
- ProGuard/resource optimization for size
- APK signing configuration

## Notes

- The build process requires Gradle (included in the repository).
- The ADB backend needs no Shizuku or root on the target device; the target must have network ADB (usually port 5555) enabled and authorized once.
- The Russian descriptions in `composeApp/src/commonMain/composeResources/files/uad_lists_ru.json`
  are machine-translated from the UAD list. If the UAD list gets new entries that are
  missing from the bundled file, Canta translates them at runtime and caches the result in
  `descriptions_ru.json`. Regenerate the bundled file with
  `py -3.10 tools/translate_uad_ru.py <uad_lists.json> <output.json>` after major UAD updates.

## Credits

The TV clean-up profiles are derived from [ChistyTV](https://github.com/by-sonic/chistytv)
(MIT, by-sonic), based on the CleanYourTV community lists (MIT), and bundled as
`composeApp/src/commonMain/composeResources/files/tv-profiles.json` and
`composeApp/src/commonMain/composeResources/files/chistytv-packages.json`.
The bundled CleanYourTV Launcher is installed only when the user asks; Chisto never replaces the launcher automatically.
