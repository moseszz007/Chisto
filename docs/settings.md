---
title: Canta - Settings
description: Configure Canta settings for optimal use
---
# Settings

Canta offers several configuration options to customize your experience. This page explains each setting and how it affects app functionality.

## Available Settings

<div class="screenshot-container">
  <img src="/images/phoneScreenshots/screenshot-settings.png" alt="Settings screen" class="phone-screenshot">
  <div class="screenshot-caption">
    Canta settings screen
  </div>
</div>

### Privileged Access (Android)

**Description:** Chooses how Canta gets permission to manage apps. There are three backends:

| Backend | What it does | Requirements |
| --- | --- | --- |
| **Shizuku** | Calls the system package APIs through the Shizuku/Sui service on this device. | Shizuku installed and running. |
| **Root (su)** | Runs the bundled helper APK through `su` on this device. | Root access (Magisk, KernelSU, …). |
| **ADB over Wi-Fi** | Connects to another device (a TV, a box, a phone) over the network and manages its apps remotely. | Network debugging enabled on the target; accept the authorization prompt there. |

Switching the backend restarts Canta. The ADB backend needs no Shizuku and no root on the target device — it is the recommended way to clean an Android TV from a phone.

::: tip
For a TV, enable "USB debugging" / "Network debugging" (port 5555). If the device only offers wireless debugging with a pairing code, pair it with a computer first or enable network ADB; pairing codes are not supported yet.
:::

### Auto-update Bloat List

**Description:** When enabled, Canta automatically checks for and downloads the latest app classification data from the [Universal Debloater Alliance](https://github.com/Universal-Debloater-Alliance/universal-android-preinstalled-lists) repository.

- **Enabled (Default):** Ensures you have the most up-to-date information about apps, including newly identified bloatware and revised safety recommendations.
- **Disabled:** Canta will use only the locally stored bloat list data without checking for updates.

::: tip
Enable this setting to ensure you have the most accurate information about which apps are safe to remove.
:::

### Disable vs Uninstall

The button on the "Installed apps" tab always **disables** the selected apps. They stay installed, keep their data and can be switched back on from the "Disabled apps" tab at any time.

To remove apps for the user instead, open the "Selected apps" panel above the list and press **Uninstall**. Uninstalled apps can be restored from the "Uninstalled apps" tab.

::: tip
Disabling is safer and faster, especially on TVs: nothing is removed, so a wrong choice costs one tap to undo.
:::

### Restore Point

After every disable or uninstall, Canta keeps the list of apps it changed. The last action can be undone from this row or from the success dialog: disabled apps are enabled again, uninstalled ones are reinstalled. Enabling or reinstalling clears the restore point because it is already the undo.

### Confirm Before Uninstall

**Description:** Shows a confirmation dialog before uninstalling selected apps.

- **Enabled (Default):** Displays a confirmation dialog showing the number of apps you're about to uninstall, helping prevent accidental removals.
- **Disabled:** Immediately proceeds with uninstallation when you tap the trash icon, without asking for confirmation.

::: warning
We recommend keeping this enabled to avoid accidentally uninstalling important apps.
:::

## Advanced Settings

Canta includes advanced settings for power users who need more control over the app's behavior.

### Allow Unsafe Selections

**Description:** Controls whether you can select apps that are marked with the 🟣 **Unsafe** badge for uninstallation.
You can bypass this restriction by using presets, too.

- **Disabled (Default):** Apps marked as unsafe cannot be selected for uninstallation, protecting you from accidentally removing critical system components.
- **Enabled:** Allows selection of unsafe apps, giving experienced users full control over what they can uninstall.

::: danger IMPORTANT
Enabling this setting allows you to select apps that could break vital system functionality. Only enable this if you understand the risks and know exactly what you're doing. There's a high chance you'll experience bootlooping!
:::

### Bloat List URL

**Description:** Specifies the source URL where Canta downloads app classification data, badges, and descriptions.

- **Default:** Points to the Universal Debloater Alliance repository
- **Custom:** You can specify an alternative source that follows the same data format

This setting allows organizations or advanced users to maintain their own app classification databases.

### Commits URL

**Description:** Defines where Canta checks for updates to the bloat list data.

- **Default:** Points to the commits API of the Universal Debloater Alliance repository
- **Custom:** Can be changed to track updates from alternative sources

This works in conjunction with the "Auto-update Bloat List" setting to determine when new data is available.

::: tip ADVANCED USAGE
The Bloat List URL and Commits URL settings are primarily intended for developers testing custom app databases.
:::

## Hidden Features

### Select All

The Canta TV build includes a "Select All" button for remote-friendly bulk selection. On phones it is intentionally hidden. On TV, tapping the version number in Settings multiple times can additionally enable it for the "Recommended" filter.

::: warning CAUTION
Use this feature carefully, as mass uninstallation could affect device functionality.
:::
