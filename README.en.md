# Secure Folder Bridge

[![GitHub stars](https://img.shields.io/github/stars/OneUI-Mods/secure-folder-bridge?style=flat-square&color=e0a500)](https://github.com/OneUI-Mods/secure-folder-bridge/stargazers)
[![GitHub release downloads](https://img.shields.io/github/downloads/OneUI-Mods/secure-folder-bridge/total?style=flat-square&color=007ec6)](https://github.com/OneUI-Mods/secure-folder-bridge/releases)
[![GitHub release](https://img.shields.io/github/v/release/OneUI-Mods/secure-folder-bridge?style=flat-square&color=2da44e)](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest)

[日本語](README.md) · English · [한국어](docs/README.ko.md) · [简体中文](docs/README.zh-CN.md) · [繁體中文](docs/README.zh-TW.md) · [Русский](docs/README.ru.md) · [Português (Brasil)](docs/README.pt-BR.md) · [Bahasa Indonesia](docs/README.id.md) · [Türkçe](docs/README.tr.md) · [Español](docs/README.es.md)

Installation requires Android 17 (API 37) or later.

A rooted Galaxy app that exposes Secure Folder's shared files as ordinary folders in main-profile and work-profile file managers. It connects **Internal storage / SecureFolder** to the original shared storage without copying files.

## Interface and settings

The app uses Material 3 components and follows the device's light or dark theme. On devices that support Material 3 Dynamic Color, the **Material You** switch in the app is on by default and matches the theme colors to your wallpaper. The app uses its standard blue theme when the switch is off or Dynamic Color is unavailable.

The top card shows the connection status and read/write mode. You can copy each profile's path from its destination card. While connected, the destination, access mode and lock settings are fixed. Error details appear in a separate card.

Choose **Open-source licenses** from the top-right menu to browse and search a single full-screen list of licenses for the app and its open-source libraries. Select an entry to read the full license text on the details screen and copy it to the clipboard.

## Supported languages

The app UI supports **12 locales** (the standard 10 locales plus German and French):

- English (`en`), 日本語 (`ja`), 한국어 (`ko`), 简体中文 (`zh-CN`), 繁體中文 (`zh-TW`), Русский (`ru`), Português (Brasil) (`pt-BR`), Bahasa Indonesia (`id`), Türkçe (`tr`), Español (`es`), Deutsch (`de`), and Français (`fr`).

By default, the app follows your device language. Choose **Language** from the top-right menu—or go to Android **Settings → Apps → Secure Folder Bridge → Language**—to change only this app's language.

## Usage

1. Install the app from [OneUI Mods Manager](https://github.com/OneUI-Mods/OneUIModsManager) or [GitHub Releases](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest) and grant it root access in KernelSU.
2. Enable **Connect folder**. If Secure Folder needs to be unlocked, the bridge waits without opening the unlock screen by default. Tap the waiting notification or open Secure Folder directly. The bridge connects as soon as you unlock it.
3. Open **Internal storage / SecureFolder** in Samsung My Files or another file manager.

Add the **Folder Bridge** tile from the Quick Settings editor. Tap to connect. Tap again while connected, connecting, or waiting for an unlock to disconnect or cancel the request. By default, the panel stays open even while the bridge waits for you to unlock Secure Folder.

Tap **Allow notifications** in the app to receive unlock reminders for automatic and tile connections. If disconnection fails, files may still be shared. Check the error details and the folder locations.

## Lock behavior and automatic connection

**By default, apps with shared-storage access can still open the original files after the screen turns off or the phone or Secure Folder locks again.** Disconnect to stop sharing.

- **Quick connect (on by default)** lets you connect immediately after you unlock Secure Folder once following a restart. As long as its storage stays decrypted, you can connect even if Secure Folder locks again. Turn this option off to disconnect when Secure Folder locks and require an unlock to reconnect.
- **Stay connected with screen off (on by default)** keeps sharing when the screen turns off or the phone locks, while reducing background polling frequency to save standby power. Turn it off to disconnect in either case. Turn off both this option and Quick connect to restore the previous strict behavior.
- **Confirm before connecting (off by default)** adds a confirmation dialog in the app. The tile always connects with one tap.
- **Open unlock screen automatically (off by default)** opens the Secure Folder unlock screen only when needed and only for connections you start from the app or the Quick Settings tile.
- **Connect after startup (on by default)** tries to connect once after the first phone unlock. If necessary, it waits with a notification without opening the unlock screen. Turn the connection off to cancel waiting. A saved off setting is preserved.

## Destinations and file access

**Show in work profile** is ON by default. It adds `SecureFolder` to the internal storage of both the main user (0) and work user (10). Both connect to the same original files and share edits. Quick connect applies to the work profile too. If its storage becomes unavailable, only that side disconnects. It reconnects when available. Without a work profile, only the main side operates and the work-profile setting is disabled.

Each profile's `SecureFolder` is an entry point to the same data, not a duplicate. Symbolic links cannot be opened through shared storage on the tested device, so the bridge uses a connection that ordinary file managers can read and write as a directory.

The default is **read/write**. Creating, editing, moving, and deleting files affects the originals inside Secure Folder directly. Enable **Read only** before connecting if you need to prevent changes.

## Supported scope

- The APK supports only `arm64-v8a`. Both `minSdk` and `targetSdk` are 37.
- The release build reduces APK size with R8 code shrinking, resource shrinking, and locale filtering that keeps only the 12 locales listed above.
- KernelSU with root and access to the global mount namespace is required.
- The current target is a Galaxy whose Secure Folder runs as user 150.
- Physical command-level tests used Galaxy S26 Ultra / Android 17.
- Only shared storage such as photos and Downloads is connected. Private app-internal data is excluded.
- The file manager needs access to its own profile's shared storage. The main profile uses `/storage/emulated/0/SecureFolder` and the work profile uses `/storage/emulated/10/SecureFolder`.
- Read-only mode uses Linux detached-mount APIs. Missing APIs cause a failure, never a silent fallback to read/write.

While connected, apps with shared-storage access in the enabled profiles can see these files. Disconnecting blocks new access through these paths. It does not erase already-open files, thumbnails, or copies saved by other apps. The bridge does not change credentials, screen locks, encryption, original-file ownership, or SELinux policy.

## Verification

Synthetic temporary folders were used to verify reading/writing, creation, rename, deletion, shared edits between profiles, rejection of writes in read-only mode, and disconnection after controller exit. File-manager GUI behavior and physical screen-off/lock operations are separate verification items.

See the [developer documentation](docs/development.md) and [build environment](docs/build-environment.md) for source, build instructions, and verification scope.

## License

The app is distributed under the [MIT License](LICENSE). It bundles the Apache 2.0 license text for Material Components, AndroidX, and Kotlin. See [NOTICE](NOTICE) for details about these dependencies. Signing keys and passwords are excluded from the repository and distributions.

## Support development

If this project helps you, consider supporting my work on [GitHub Sponsors](https://github.com/sponsors/ryuya0124).

[![Support development](https://img.shields.io/badge/Sponsor-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/ryuya0124)
