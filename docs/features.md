---
title: Canta - Features
description: Features of Canta.
---
# Features

## Core Features

### Safe Removal
By default Canta **disables** apps for the current user: the APK and all data stay on the device, and the app can be switched back on from the "Disabled apps" tab. To remove apps for the user instead, press **Uninstall** in the selected-apps panel; they can be reinstalled from the "Uninstalled apps" tab.
Nothing is deleted permanently, so a critical system component can always be put back — though a wrong choice can still bootloop the device until it is restored.

::: info
Canta calls Android System APIs directly to change apps, similar to how ADB does it.
:::

### One-tap Undo
After disabling or uninstalling, Canta keeps a restore point with the apps it changed. The success dialog and Settings both offer **Undo**, which enables or reinstalls exactly those apps.

### TV clean-up plans
For Android TV and Google TV, Canta includes the 173 tested profiles from the Clean Your TV community (47 brands): it reads the TV's brand, model, device name and Android version, picks the matching profile, and shows what that model's testers found safe to switch off. Optional packages are listed separately and are never applied automatically. Canta does not replace the TV's launcher.

### Finding a TV
With the ADB over Wi-Fi backend, the connection dialog can discover TVs advertising wireless debugging over mDNS (`_adb-tls-connect._tcp`), so the address usually doesn't need to be typed.

### Install set (batch APK installation)
With the ADB over Wi-Fi backend, Canta can install a whole set of APKs on the connected TV or box:
* pick the APK files once with the system file picker (multiple selection is supported);
* Canta copies them into its private storage, so the set survives restarts and the source files can be moved or deleted;
* adjust `-r` (replace), `-g` (grant permissions) and `-d` (allow downgrade);
* press **Install all** to install every APK in order on the connected device.

The set is not uploaded anywhere and works only for separate APKs. Split APKs of a single app (`.apks`/App Bundle) need a different installation flow.

### System Requirements
* Android 9.0 (SDK 28) or higher
* No root required
* Elevates permissions using one of:
  * [Shizuku](https://shizuku.rikka.app/) on the same device,
  * root (`su`) on the same device,
  * ADB over Wi-Fi, which manages another device (a TV, a box, a phone) remotely.

::: tip
The ADB backend needs neither Shizuku nor root on the managed device: enable network
debugging on it, enter its address in Canta and accept the authorization prompt on its screen.
:::

## Cool Features

### App Management
* Filter apps by type (system apps, user apps) or badge
* Search functionality
* Batch selection for multiple uninstalls
* See app info and size details

### Presets
* Create reusable app removal configurations
* Import and export presets as JSON
* Share presets across devices and with others

### App Badges
* 🟢 **Safe to Remove** - Non-essential apps. Still review them, though.
* 🟡 **Advanced** - May affect some functionality.
* 🔴 **Expert** - Can break important functionality.
* 🟣 **Unsafe** - Apps that can break vital system components.

### User Interface
App uses a modern Material Design 3 interface that adapts to your device's theme preferences.
The interface provides detailed information about each app while maintaining simplicity in its controls.
Finding specific apps is effortless thanks to the quick search functionality and comprehensive filtering options.

<div class="screenshot-container">
  <img src="/images/phoneScreenshots/screenshot-main.png" alt="Main screen" class="phone-screenshot">
  <div class="screenshot-caption">
      Canta Home Screen
  </div>
</div>

## Advanced Features

### Presets System
Canta's preset system allows you to create, manage, and share collections of apps for removal. This feature enables:

* **Device Consistency**: Apply the same bloatware removal across multiple devices
* **Community Sharing**: Share your carefully curated removal lists with others
* **Quick Setup**: Rapidly configure new devices with proven app configurations
* **Backup & Restore**: Save your uninstall preferences before major changes

Presets are stored locally and can be exported as JSON for easy sharing. When importing presets, Canta automatically validates app availability on your device and filters out incompatible entries.

[Learn more about Presets →](/presets)

## Privacy & Security

### Privacy-Focused
Canta can operate without internet connection and collects no data whatsoever.
There's no analytics or tracking built into the app.

::: warning NOTE
Badges information and app descriptions are fetched from GitHub repository if connected to the internet.
No data is uploaded whatsoever.
:::

### Open Source
Canta is licensed under LGPL-3.0, with its complete source code available on [GitHub](https://github.com/samolego/Canta). This transparency ensures you can verify the app's functionality and contribute to its development if you wish.
