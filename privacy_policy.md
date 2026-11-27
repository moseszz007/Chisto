# Privacy Policy for Canta

## Introduction
This Privacy Policy describes how Canta ("we", "our", or "app") handles information.
Canta is a FOSS (Free and Open Source Software) debloater app powered by Shizuku that allows users to uninstall applications without root access.

## Information Collection and Use
Canta does not collect, store, transmit, or share any personal information.
The app functions on your device. It may connect to the internet only to fetch public app data used by the app itself (see below); it does not send your personal data.

## App Permissions
Canta requires the following permissions:

- **Shizuku API access**: Required to perform app uninstallation functions without root access. The Shizuku API allows Canta to execute commands with elevated privileges.
- **Package visibility**: Required to see and interact with other installed applications on your device.

These permissions are used solely for the core functionality of the app and not for data collection.

## Third-Party Libraries & Data Sources
Canta uses the following third-party libraries and public data sources:

- **Shizuku**: An API that enables apps to perform operations that typically require elevated permissions. We do not share any data with Shizuku developers. For more information about Shizuku's privacy practices, please visit [https://shizuku.rikka.app/](https://shizuku.rikka.app/).
- **Universal Android Debloater** (UAD) list: Canta downloads the public UAD app list from GitHub to show app descriptions and removal recommendations. The request goes to GitHub; no personal data is included.
- **Google Translate** (unofficial endpoint): if a UAD app description is missing from the bundled Russian translation, Canta may send that English description text to Google Translate to obtain a Russian translation and cache it locally. Only the description text is sent; no personal data, package lists, or device identifiers are sent.

## Data Storage
Canta may store information on your device, e.g. app descriptions, translations, and settings.
This information is stored locally and is **not** accessible to us. The only network requests are the public data requests described above.

## Changes to This Privacy Policy
If needed, we may update our Privacy Policy from time to time.
Thus, you are advised to review this page periodically for any changes.
We will notify you of any changes by posting the new Privacy Policy on this page.

## Contact Us
If you have any questions or suggestions about this Privacy Policy, do not hesitate to contact us through our GitHub repository at [https://github.com/samolego/Canta](https://github.com/samolego/Canta).
