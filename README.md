# Chisto APK Build Instructions

Chisto is a lightweight Android/TV debloater and app manager, based on Canta.
This project builds two APKs from the same UI:

| Flavor | App id | Launcher | Purpose |
| --- | --- | --- | --- |
| `phone` | `io.github.samolego.canta` | standard `LAUNCHER` | phones and tablets |
| `tv` | `io.github.samolego.canta.tv` | `LEANBACK_LAUNCHER` + TV banner | Android TV / boxes |

The TV build uses a separate app id, so both can be installed at once.

## Download

РђРєС‚СѓР°Р»СЊРЅР°СЏ РІРµСЂСЃРёСЏ: **[Chisto 4.2.2](https://github.com/moseszz007/Chisto/releases/tag/v4.2.2)**

- [РЎРјР°СЂС‚С„РѕРЅ / РїР»Р°РЅС€РµС‚ вЂ” Chisto-4.2.2-phone-release.apk](https://github.com/moseszz007/Chisto/releases/download/v4.2.2/Chisto-4.2.2-phone-release.apk)
- [Android TV / РїСЂРёСЃС‚Р°РІРєР° вЂ” Chisto-TV-4.2.2-release.apk](https://github.com/moseszz007/Chisto/releases/download/v4.2.2/Chisto-TV-4.2.2-release.apk)

РћР±Р° APK РїРѕРґРїРёСЃР°РЅС‹. РџР°РєРµС‚ РѕСЃС‚Р°РІР»РµРЅ РѕС‚ Canta, РїРѕСЌС‚РѕРјСѓ РІРµСЂСЃРёСЏ СЃС‚Р°РІРёС‚СЃСЏ РїРѕРІРµСЂС… Рё СЃРѕС…СЂР°РЅСЏРµС‚ РЅР°СЃС‚СЂРѕР№РєРё Рё РґРѕСЃС‚СѓРї Shizuku.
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
- **TV clean-up plan**: 173 tested profiles (47 brands) from Clean Your TV, matched by model/brand/SDK
- **mDNS discovery** of TVs advertising wireless debugging
- "Select All" functionality
- Quick category filters
- ProGuard/resource optimization for size
- APK signing configuration

## Notes

- The build process requires Gradle (included in the repository).
- The ADB backend needs no Shizuku or root on the target device; the target must have network ADB (usually port 5555) enabled and authorized once.

## Credits

The TV clean-up profiles come from [Clean Your TV](https://github.com/Gathin23/cleanyourtv)
(MIT), converted to JSON by the [Clean Your TV app](https://github.com/udhaykumarbala/cleanyourtv-app)
(MIT) and bundled as `composeApp/src/commonMain/composeResources/files/tv-profiles.json`.
Canta only reads the data: it never replaces the TV launcher.
