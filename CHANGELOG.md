# Changelog

## Latest Update — Rust Storage Engine, ImageFolder UI & Internal Storage Enhancements

### 1. Rust-Powered Storage Clean Engine (`rust/storage_engine/` & `RustStorageEngine.kt`)
- **Single-Pass Parallel Deep Scan**: Replaced slow Kotlin/MediaStore scans with a multi-threaded Rust native engine (`libfyllo_storage_engine.so` for `arm64-v8a`, `armeabi-v7a`, and `x86_64`) using `jwalk` and `rayon`.
- **100% Exact File Names & Byte Sizes**: Reads exact `lstat` file sizes (`st_size`), modification timestamps, and UTF-8 filenames directly from disk—including exact recursive byte sizes for Junk folders (`Android/data/*/cache`, `.thumbnails`, `.tmp`/`.log`/`.bak`/`.chk`, and empty directories).
- **Zero-False-Positive Duplicate Detection**: 3-stage pipeline (exact byte size → 8 KB head+tail pre-hash → full-file **BLAKE3** hash via `memmap2` / 256 KB buffered reads), plus bottom-up Merkle folder hashing for identical folders.
- **Ultra-Speed Native Read/Write/Delete**: Exposed `fastCopy`, `fastMove`, `fastReadBytes`, `fastWriteBytes`, and parallel `deletePaths` across `StorageCleanupViewModel`, `ManageViewModel`, `FileRepositoryImpl`, `JunkCleanWorker`, and `AutoCleanWorker`.
- **Cleanup UI Enhancements**: Added configurable threshold filter chips (`10 MB+`, `50 MB+`, `100 MB+` for Large files; `30d+`, `90d+`, `180d+`, `1y+` for Old files), individual checkbox selection in the Junk tab, and exact byte formatting.

### 2. Translucent Tab-Shaped `ImageFolder` UI (`ImageFolder.kt`)
- Added a Jetpack Compose `ImageFolder` card (and compact `ImageFolderIcon` for list views) across `FilesScreen`, `SearchScreen`, `SafeFolderScreen`, `TrashScreen`, and `StorageCleanupScreen`.
- Features custom Bezier tab shapes, frosted translucent front flap with spring-animated `rotationX` tilt, and sliding image/video preview cards loaded from each folder.

### 3. Internal Storage Filter, Folder Info & Delete Dialog Polish
- **Filter Files Sheet (`FilterFilesBottomSheet.kt`)**: Filter internal storage by **Category** (`All files`, `Folders`, `Images`, `Videos`, `Audio`, `Docs`, `Apps`, `Archives`), **Alphabetical Name** (`A–F`, `G–L`, `M–R`, `S–Z`, `0–9 & Symbols`), **File Size**, and **Date Modified**, with **Reset all** and **Apply**.
- **Folder Info Sheet (`FolderInfoBottomSheet.kt`)**: Added an `'i'` info button on folders in Internal Storage that opens a detailed sheet with quick actions (`Share`, `Rename`, `Lock`, `Hide`, `Delete`), metadata (`Type`, `Size`, `Items`, `Modified`, `Owner`), and `Location`.
- **Delete Confirmation Dialog (`Material3WaveComponents.kt`)**: Polished spacing and removed `(skip Trash)` from the `"Delete permanently"` option.
