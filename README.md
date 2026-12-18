# FileMaster Ultra — Android project

**Version:** 1.0.0 source starter  
**Package:** `com.filemaster.ultra`  
**Language:** Kotlin  
**UI:** Jetpack Compose / Material 3  
**Minimum Android:** 8.0 (API 26)  
**Target / Compile SDK:** 35  

## What is implemented in this source baseline

- Android Storage Access Framework folder picker and persisted folder permission.
- Browse the selected folder, navigate into child folders, filter by filename, sort folders/files.
- Create folders, open files with compatible Android apps, delete files.
- Text/code editor for common text formats (TXT, MD, JSON, HTML, CSS, JS, XML, KT, JAVA, LOG, YAML).
- Storage overview for the currently opened directory.
- Local file-type categorization helper.
- SHA-256 helper and AES-256-GCM encryption/decryption utility (PBKDF2-HMAC-SHA256 key derivation).
- Safe terminal command parser (does not execute arbitrary shell commands).
- GitHub REST API repository-listing client (token is passed by caller; no token UI/storage yet).
- Plugin interface/registry foundation.
- LAN HTTP server foundation restricted to a user-selected folder and access code.
- 300+ feature catalog entries, with explicit `Đã có module` vs `Kế hoạch` status. Catalog entries are not claims that every feature is already implemented.

## Build APK

1. Open this folder in Android Studio (Hedgehog or newer).
2. Install Android SDK Platform 35 and Android SDK Build Tools 35.x.
3. Use JDK 17.
4. Sync Gradle, then choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

Or from a machine with Android SDK and Gradle installed:

```bash
gradle assembleDebug
```

This archive intentionally contains source code, not a prebuilt APK. The current execution environment did not have a configured Android SDK/Gradle build toolchain, so an APK could not be compiled or device-tested here.

## Android storage model

The app uses the Storage Access Framework. The user explicitly chooses a folder and grants read/write access. Android restricts access to some system/private app folders; root/Shizuku support is not enabled in this baseline. Root is not required for normal operation.

## Security notes

- Do not run arbitrary terminal commands as root. The provided terminal helper is intentionally allow-listed and does not launch a shell.
- AES-GCM is authenticated encryption. Keep the password safe; losing it means the encrypted file cannot be recovered.
- The GitHub API helper accepts a token from its caller. Before shipping, add Android Keystore-backed encrypted token storage and a user-controlled revoke/delete flow.
- The LAN server is a module foundation. Before enabling it in a release UI, add lifecycle controls, a random access code, upload limits, path traversal tests, and explicit network consent.
- Cloud providers, AI inference, APK installation/inspection, archive extraction, automation scheduling, and full plugin installation are roadmap integrations, not yet complete end-user workflows.

## Project layout

- `app/src/main/java/com/filemaster/ultra/MainActivity.kt` — Compose UI and SAF file browser.
- `core/FileTools.kt` — file metadata helpers.
- `core/SecureVault.kt` — AES-GCM utility.
- `core/ExtraModules.kt` — local assistant, LAN server foundation, safe terminal, GitHub client, plugin API.
- `features/FeatureCatalog.kt` — feature roadmap and implementation status.

## Next milestones

1. Add robust rename, copy, move, multi-select and recycle-bin operations.
2. Add archive create/extract with streaming and password support.
3. Complete APK metadata inspector and installer handoff.
4. Add Keystore-backed GitHub token UI and file upload/download.
5. Complete LAN transfer UI and secure upload endpoint.
6. Add WebDAV/SFTP/cloud provider adapters.
7. Add WorkManager automation rules and background task history.
8. Add plugin permission model and signed plugin packages.
9. Add Shizuku integration as a separate opt-in module, with root-only actions clearly identified.
10. Add instrumented tests and verify on Android 8–16 devices.
