# Fyllo-File-Manger

[![iOS Build](https://github.com/sumeersyed/Fyllo-File-Manger/actions/workflows/ios-build.yml/badge.svg)](https://github.com/sumeersyed/Fyllo-File-Manger/actions/workflows/ios-build.yml)
[![Platform](https://img.shields.io/badge/Platform-iOS%2014.0%2B%20%7C%20Android-blue.svg)](https://github.com/sumeersyed/Fyllo-File-Manger)
[![Swift](https://img.shields.io/badge/Swift-5.9%2B-orange.svg)](https://swift.org)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose-purple.svg)](https://kotlinlang.org)

A modern, fast, and feature-rich File Manager with cross-platform support (Native Swift/SwiftUI for iOS and Jetpack Compose for Android).

## ✨ Features

- 📂 **Full File Management**: Hierarchical file & folder browser, breadcrumbs, search, multi-selection, and ZIP compression.
- 🎨 **Rich Neon Aesthetics**: Dynamic dark/light themes (Neon Purple, Cyan, Green, Pink, Ocean Blue, Forest Green, AMOLED Black, E-Ink).
- 🔒 **Safe Vault**: AES-256 military-grade encrypted storage protected by Face ID, Touch ID, and device biometric authentication.
- 🎵 **Audio Player Engine**: Background lock screen playback controls (`MPNowPlayingInfoCenter` / `AVAudioSession`), queue playlists, shuffle & repeat.
- 🖼️ **Media Gallery & Photo Editor**: Fullscreen zoomable photo & video player with CoreImage filters and rotations.
- 📄 **Built-in Document Viewers**: Native PDFKit reader and monospace code/text viewer.
- 🧹 **Storage Cleanup (Rust Native Engine)**: Multi-threaded Rust scanner (`jwalk` + `rayon` + `BLAKE3`) for single-pass Large, Old, Duplicate (files & folders), and Junk cleanup with 100% exact filenames, exact recursive byte sizes, and ultra-fast native read/write/delete.
- 📁 **Translucent Tab-Shaped Folders (`ImageFolder`)**: Frosted tab-shaped folder cards with spring-animated sliding media previews across Files, Search, Vault, Trash, and Cleanup.
- 🔍 **Advanced File Filters & Folder Info**: Filter Internal Storage by Category, Alphabetical Name (`A–F`, `G–L`, `M–R`, `S–Z`, `0–9 & Symbols`), File Size, and Date Modified; tap the `'i'` icon on any folder for full metadata and quick actions.

## 📦 Download Android APK

- **[Download APK (Latest Release)](https://github.com/sumeersyed/Fyllo-File-Manger/releases/latest)** — Official GitHub Release page.
- **[Direct Download `File Manger.apk`](https://github.com/sumeersyed/Fyllo-File-Manger/raw/main/apk/File%20Manger.apk)** — Prebuilt Android Debug APK (includes `arm64-v8a`, `armeabi-v7a`, and `x86_64` Rust native libraries).
- See [CHANGELOG.md](CHANGELOG.md) for a complete breakdown of all recent changes.

## 🚀 Building the iOS App

### Method 1: Cloud Build via GitHub Actions (Free, No Mac needed)
1. Go to the **Actions** tab in this GitHub repository.
2. Select the **Build iOS App** workflow.
3. Click **Run workflow** — GitHub will automatically compile the Swift/SwiftUI application on macOS runners and upload the `.app` bundle.

### Method 2: Local Mac Build
1. Open `ios/FylloFileManager.xcodeproj` in **Xcode 15+**.
2. Select your device / simulator and press `Cmd + R` to run.
