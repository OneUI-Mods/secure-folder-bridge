# Secure Folder Bridge

Installation requires Android 17 (API 37) or later.

[日本語](README.md) · English

A rooted Galaxy app that exposes Secure Folder's shared files as ordinary folders in main-profile and work-profile file managers. It connects **Internal storage / SecureFolder** to the original shared storage without copying files.

## Interface and settings

Material 3 components and colors follow the device's light/dark theme. The top card shows connection state and read/write mode. Each profile's destination card can copy its path. While connected, the destination, access mode and lock settings are fixed. Errors appear in a separate card. Licenses are in the top-right menu.

The app supports nine languages: Japanese, English, Simplified/Traditional Chinese, Korean, German, French, Spanish, and Brazilian Portuguese. Choose **Language** from the top-right menu to change only this app's language. The default follows the device.

## Usage

1. Install the app and grant root in KernelSU.
2. Enable **Connect folder**. If Secure Folder needs to be unlocked, the bridge waits without opening the unlock screen by default. Tap the waiting notification or open Secure Folder directly. The bridge connects as soon as you unlock it.
3. Open **Internal storage / SecureFolder** in Samsung My Files or another file manager.

Add **Folder Bridge** from the Quick Settings editor. Tap to connect, then tap again to disconnect or cancel a pending connection. By default, the panel stays open even while the bridge waits for you to unlock Secure Folder.

## Lock behavior and automatic startup

**By default, apps with shared-storage access can still open the original files after the screen turns off or the phone or Secure Folder locks again.** Disconnect to stop sharing.

- **Quick connect (on by default)** lets you reconnect immediately after the first Secure Folder unlock following a restart, as long as storage stays decrypted. Turn it off to disconnect when Secure Folder locks and require an unlock to reconnect.
- **Stay connected with screen off (on by default)** keeps sharing when the screen turns off or the phone locks. Turn off both this option and Quick connect to restore the previous strict behavior.
- **Confirm before connecting (off by default)** adds a confirmation dialog in the app. The tile always connects with one tap.
- **Open unlock screen automatically (off by default)** opens the Secure Folder unlock screen only when needed and only for connections you start from the app or the Quick Settings tile.
- **Connect after startup (on by default)** tries to connect once after the first phone unlock. If necessary, it waits with a notification without opening the unlock screen. Turn the connection off to cancel waiting. A saved off setting is preserved.

## Destinations and file access

**Show in work profile** is ON by default. It adds `SecureFolder` to the internal storage of both the main user (0) and work user (10). Both connect to the same original files and share edits. Quick connect applies to the work profile too. If its storage becomes unavailable, only that side disconnects. It reconnects when available. Without a work profile, only the main side operates and the work-profile setting is disabled.

Each profile's `SecureFolder` is an entry point to the same data, not a duplicate. Symbolic links cannot be opened through shared storage on the tested device, so the bridge uses a connection that ordinary file managers can read and write as a directory.

The default is **read/write**. Creating, editing, moving, and deleting files affects the originals inside Secure Folder directly. Enable **Read only** before connecting if you need to prevent changes.

## Supported scope

- KernelSU with root and access to the global mount namespace is required.
- The current target is a Galaxy whose Secure Folder runs as user 150.
- Physical command-level tests used Galaxy S26 Ultra / Android 17.
- Only shared storage such as photos and Downloads is connected. Private app-internal data is excluded.
- The file manager needs access to its own profile's shared storage. Paths are `/storage/emulated/0/SecureFolder` and `/storage/emulated/10/SecureFolder`.
- Read-only mode uses Linux detached-mount APIs. Missing APIs cause a failure, never a silent fallback to read/write.

While connected, apps with shared-storage access in the enabled profiles can see these files. Disconnecting closes new pathname access; it does not erase already-open files, thumbnails, or copies saved by other apps. The bridge does not change credentials, screen locks, encryption, original-file ownership, or SELinux policy.

## Verification

Synthetic temporary folders were used to verify reading/writing, creation, rename, deletion, shared edits between profiles, rejection of writes in read-only mode, and disconnection after controller exit. File-manager GUI behavior and physical screen-off/lock operations are separate verification items.

See the [developer documentation](docs/development.md) for source, build instructions, and verification scope.

## License

The app uses the MIT License. Material Components, AndroidX, and Kotlin Apache 2.0 texts are bundled in the app. Signing keys and passwords are excluded from source and distributions.

[Build environment / ビルド環境](docs/build-environment.md)
