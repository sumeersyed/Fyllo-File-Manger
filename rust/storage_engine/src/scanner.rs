use jwalk::WalkDir;
use memmap2::Mmap;
use rayon::prelude::*;
use serde::Serialize;
use std::collections::{HashMap, HashSet};
use std::fs::{self, File};
use std::io::{BufReader, Read, Seek, SeekFrom};
use std::path::{Path, PathBuf};
use std::time::{Instant, UNIX_EPOCH};

const HASH_CHUNK_SIZE: usize = 256 * 1024; // 256 KB buffered hash reads
const PARTIAL_HASH_BYTES: usize = 8192; // 8 KB head + 8 KB tail pre-filter
const MMAP_THRESHOLD: u64 = 128 * 1024; // Use mmap for files >= 128 KB

#[derive(Debug, Clone, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct ScannedFile {
    pub path: String,
    pub name: String,
    pub size_bytes: u64,
    pub modified_ms: u64,
    pub extension: String,
}

#[derive(Debug, Clone, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct DuplicateGroup {
    pub id: String,
    pub name: String,
    pub size_bytes: u64,
    pub is_folder: bool,
    pub item_count: usize,
    pub items: Vec<ScannedFile>,
}

#[derive(Debug, Clone, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct JunkItem {
    pub path: String,
    pub name: String,
    pub size_bytes: u64,
    pub is_folder: bool,
    pub category: String,
}

#[derive(Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct DeepScanResult {
    pub large_files: Vec<ScannedFile>,
    pub old_files: Vec<ScannedFile>,
    pub duplicate_groups: Vec<DuplicateGroup>,
    pub junk_items: Vec<JunkItem>,
    pub total_files_scanned: usize,
    pub scan_duration_ms: u64,
}

fn file_dev_ino(_meta: &fs::Metadata, _path: &Path) -> (u64, u64) {
    #[cfg(unix)]
    {
        use std::os::unix::fs::MetadataExt;
        (_meta.dev(), _meta.ino())
    }
    #[cfg(not(unix))]
    {
        use std::hash::{Hash, Hasher};
        let mut h = std::collections::hash_map::DefaultHasher::new();
        _path.hash(&mut h);
        (0, h.finish())
    }
}

fn modified_millis(meta: &fs::Metadata) -> u64 {
    meta.modified()
        .ok()
        .and_then(|t| t.duration_since(UNIX_EPOCH).ok())
        .map(|d| d.as_millis() as u64)
        .unwrap_or(0)
}

fn is_excluded_path(path: &Path, root: &Path) -> bool {
    let Ok(rel) = path.strip_prefix(root) else {
        return false;
    };
    let rel_str = rel.to_string_lossy();
    let norm = rel_str.replace('\\', "/");
    norm == "Android/obb"
        || norm.starts_with("Android/obb/")
        || norm == "Android/data"
        || norm.starts_with("Android/data/")
        || norm == ".Trash"
        || norm.starts_with(".Trash/")
        || norm == ".thumbnails"
        || norm.ends_with("/.thumbnails")
}

/// Fast 8KB head + 8KB tail BLAKE3 fingerprint for large candidate filtering.
fn quick_partial_hash(path: &Path, size: u64) -> Option<[u8; 32]> {
    let mut file = File::open(path).ok()?;
    let mut hasher = blake3::Hasher::new();
    let mut buf = [0u8; PARTIAL_HASH_BYTES];

    let n1 = file.read(&mut buf).ok()?;
    hasher.update(&buf[..n1]);

    if size > (PARTIAL_HASH_BYTES as u64) * 2 {
        file.seek(SeekFrom::End(-(PARTIAL_HASH_BYTES as i64))).ok()?;
        let n2 = file.read(&mut buf).ok()?;
        hasher.update(&buf[..n2]);
    }
    hasher.update(&size.to_le_bytes());
    Some(*hasher.finalize().as_bytes())
}

/// Full-file BLAKE3 hash using mmap for >=128KB files and 256KB buffered read otherwise.
fn full_blake3_hash(path: &Path, size: u64) -> Option<String> {
    let file = File::open(path).ok()?;
    if size >= MMAP_THRESHOLD {
        if let Ok(mmap) = unsafe { Mmap::map(&file) } {
            let mut hasher = blake3::Hasher::new();
            hasher.update(&mmap);
            return Some(hasher.finalize().to_hex().to_string());
        }
    }
    let mut reader = BufReader::with_capacity(HASH_CHUNK_SIZE, file);
    let mut hasher = blake3::Hasher::new();
    let mut buf = vec![0u8; HASH_CHUNK_SIZE];
    loop {
        let n = reader.read(&mut buf).ok()?;
        if n == 0 {
            break;
        }
        hasher.update(&buf[..n]);
    }
    Some(hasher.finalize().to_hex().to_string())
}

fn compute_dir_size_and_empty(path: &Path) -> (u64, bool) {
    let mut total = 0u64;
    let mut has_any = false;
    for entry in WalkDir::new(path).skip_hidden(false).follow_links(false).into_iter().flatten() {
        let p = entry.path();
        if p == path {
            continue;
        }
        has_any = true;
        if let Ok(meta) = fs::symlink_metadata(&p) {
            if meta.is_file() {
                total += meta.len();
            }
        }
    }
    (total, !has_any)
}

fn collect_special_junk(root: &Path, mut junk: Vec<JunkItem>) -> Vec<JunkItem> {
    let mut seen_paths: HashSet<PathBuf> = junk.iter().map(|j| PathBuf::from(&j.path)).collect();

    // 1. App cache directories: Android/data/*/cache
    let android_data = root.join("Android").join("data");
    if android_data.is_dir() {
        if let Ok(apps) = fs::read_dir(&android_data) {
            let app_caches: Vec<PathBuf> = apps
                .flatten()
                .map(|e| e.path().join("cache"))
                .filter(|p| p.is_dir())
                .collect();

            let cache_items: Vec<JunkItem> = app_caches
                .par_iter()
                .filter_map(|cache_dir| {
                    let (size, empty) = compute_dir_size_and_empty(cache_dir);
                    if empty || size == 0 {
                        return None;
                    }
                    let app_name = cache_dir
                        .parent()
                        .and_then(|p| p.file_name())
                        .map(|n| n.to_string_lossy().into_owned())
                        .unwrap_or_else(|| "App".to_string());
                    Some(JunkItem {
                        path: cache_dir.to_string_lossy().into_owned(),
                        name: format!("{app_name} cache"),
                        size_bytes: size,
                        is_folder: true,
                        category: "App Cache".to_string(),
                    })
                })
                .collect();
            for item in cache_items {
                if seen_paths.insert(PathBuf::from(&item.path)) {
                    junk.push(item);
                }
            }
        }
    }

    // 2. Thumbnail caches
    for rel in [
        "DCIM/.thumbnails",
        "Pictures/.thumbnails",
        "Download/.thumbnails",
        ".thumbnails",
    ] {
        let dir = root.join(rel);
        if dir.is_dir() && seen_paths.insert(dir.clone()) {
            let (size, empty) = compute_dir_size_and_empty(&dir);
            if !empty && size > 0 {
                junk.push(JunkItem {
                    path: dir.to_string_lossy().into_owned(),
                    name: rel.to_string(),
                    size_bytes: size,
                    is_folder: true,
                    category: "Thumbnails".to_string(),
                });
            }
        }
    }

    junk.sort_by(|a, b| b.size_bytes.cmp(&a.size_bytes));
    junk
}

/// Single-pass parallel deep scan computing Large, Old, Duplicate, and Junk items with 100% exact names & byte sizes.
pub fn deep_scan(
    root_path: &str,
    min_large_bytes: u64,
    old_cutoff_ms: u64,
    max_results: usize,
) -> DeepScanResult {
    let start = Instant::now();
    let root = Path::new(root_path);
    if !root.exists() {
        return DeepScanResult {
            large_files: Vec::new(),
            old_files: Vec::new(),
            duplicate_groups: Vec::new(),
            junk_items: Vec::new(),
            total_files_scanned: 0,
            scan_duration_ms: 0,
        };
    }

    let mut seen_inodes = HashSet::<(u64, u64)>::new();
    let mut all_files = Vec::<ScannedFile>::new();
    let mut all_dirs = Vec::<PathBuf>::new();
    let mut single_pass_junk = Vec::<JunkItem>::new();

    let root_owned = root.to_path_buf();
    for entry in WalkDir::new(root)
        .skip_hidden(false)
        .follow_links(false)
        .process_read_dir(move |_depth, _path, _state, children| {
            children.retain(|res| {
                if let Ok(dir_entry) = res {
                    let p = dir_entry.path();
                    !is_excluded_path(&p, &root_owned)
                } else {
                    false
                }
            });
        })
        .into_iter()
        .flatten()
    {
        let p = entry.path();
        if p == root || is_excluded_path(&p, root) {
            continue;
        }
        let Ok(meta) = fs::symlink_metadata(&p) else {
            continue;
        };
        if meta.file_type().is_symlink() {
            continue;
        }
        if meta.is_file() {
            let dev_ino = file_dev_ino(&meta, &p);
            if !seen_inodes.insert(dev_ino) {
                continue;
            }
            let size_bytes = meta.len();
            let modified_ms = modified_millis(&meta);
            let name = p
                .file_name()
                .map(|n| n.to_string_lossy().into_owned())
                .unwrap_or_default();
            let extension = p
                .extension()
                .map(|e| e.to_string_lossy().into_owned())
                .unwrap_or_default();
            let lower_ext = extension.to_lowercase();
            if lower_ext == "tmp" || lower_ext == "log" || lower_ext == "bak" || lower_ext == "chk" || lower_ext == "temp" {
                single_pass_junk.push(JunkItem {
                    path: p.to_string_lossy().into_owned(),
                    name: name.clone(),
                    size_bytes,
                    is_folder: false,
                    category: "Temp / Log".to_string(),
                });
            }
            all_files.push(ScannedFile {
                path: p.to_string_lossy().into_owned(),
                name,
                size_bytes,
                modified_ms,
                extension,
            });
        } else if meta.is_dir() {
            if let Ok(mut rd) = fs::read_dir(&p) {
                if rd.next().is_none() {
                    let rel_norm = p.strip_prefix(root)
                        .map(|r| r.to_string_lossy().replace('\\', "/"))
                        .unwrap_or_default();
                    if !rel_norm.starts_with('.') && rel_norm != "Android" {
                        let name = p.file_name().map(|n| n.to_string_lossy().into_owned()).unwrap_or_default();
                        single_pass_junk.push(JunkItem {
                            path: p.to_string_lossy().into_owned(),
                            name,
                            size_bytes: 0,
                            is_folder: true,
                            category: "Empty Folder".to_string(),
                        });
                    }
                }
            }
            all_dirs.push(p);
        }
    }

    let total_files_scanned = all_files.len();

    // 1. Large files (exact st_size >= min_large_bytes, sorted DESC)
    let mut large_files: Vec<ScannedFile> = all_files
        .iter()
        .filter(|f| f.size_bytes >= min_large_bytes)
        .cloned()
        .collect();
    large_files.sort_by(|a, b| b.size_bytes.cmp(&a.size_bytes));
    large_files.truncate(max_results);

    // 2. Old files (exact modified_ms <= old_cutoff_ms, sorted oldest ASC)
    let mut old_files: Vec<ScannedFile> = all_files
        .iter()
        .filter(|f| f.size_bytes > 0 && f.modified_ms > 0 && f.modified_ms <= old_cutoff_ms)
        .cloned()
        .collect();
    old_files.sort_by(|a, b| a.modified_ms.cmp(&b.modified_ms));
    old_files.truncate(max_results);

    // 3. Exact Duplicate Files (Size -> 8KB head+tail -> Full BLAKE3)
    let mut by_size: HashMap<u64, Vec<&ScannedFile>> = HashMap::new();
    for f in &all_files {
        if f.size_bytes > 0 {
            by_size.entry(f.size_bytes).or_default().push(f);
        }
    }

    let size_candidates: Vec<(u64, Vec<&ScannedFile>)> = by_size
        .into_iter()
        .filter(|(_, list)| list.len() >= 2)
        .collect();

    // Parallel partial hash for files > 8KB
    let full_hash_candidates: Vec<&ScannedFile> = size_candidates
        .par_iter()
        .flat_map(|(size, list)| {
            if *size > (PARTIAL_HASH_BYTES as u64) * 2 {
                let mut by_partial: HashMap<[u8; 32], Vec<&ScannedFile>> = HashMap::new();
                for f in list {
                    if let Some(ph) = quick_partial_hash(Path::new(&f.path), *size) {
                        by_partial.entry(ph).or_default().push(*f);
                    }
                }
                by_partial
                    .into_values()
                    .filter(|v| v.len() >= 2)
                    .flatten()
                    .collect::<Vec<_>>()
            } else {
                list.clone()
            }
        })
        .collect();

    // Parallel full BLAKE3 hash
    let hashed_files: Vec<(String, &ScannedFile)> = full_hash_candidates
        .par_iter()
        .filter_map(|f| {
            full_blake3_hash(Path::new(&f.path), f.size_bytes).map(|h| (h, *f))
        })
        .collect();

    let mut path_to_hash: HashMap<&str, &str> = HashMap::with_capacity(hashed_files.len());
    let mut by_blake3: HashMap<&str, Vec<&ScannedFile>> = HashMap::new();
    for (hash, f) in &hashed_files {
        path_to_hash.insert(f.path.as_str(), hash.as_str());
        by_blake3.entry(hash.as_str()).or_default().push(*f);
    }

    let mut duplicate_groups = Vec::<DuplicateGroup>::new();
    for (hash, mut dupes) in by_blake3 {
        if dupes.len() >= 2 {
            dupes.sort_by(|a, b| a.path.cmp(&b.path));
            let size_bytes = dupes[0].size_bytes;
            let name = dupes[0].name.clone();
            let item_count = dupes.len();
            duplicate_groups.push(DuplicateGroup {
                id: format!("file_{hash}"),
                name,
                size_bytes,
                is_folder: false,
                item_count,
                items: dupes.into_iter().cloned().collect(),
            });
        }
    }

    // 4. Exact Duplicate Folders (bottom-up Merkle hash of immediate children + sizes)
    // Only consider directories that contain files and aren't empty
    all_dirs.sort_by(|a, b| b.components().count().cmp(&a.components().count()));
    let mut dir_merkle: HashMap<PathBuf, (String, u64, usize)> = HashMap::new();
    for dir in &all_dirs {
        let Ok(rd) = fs::read_dir(dir) else {
            continue;
        };
        let mut child_sigs = Vec::<(String, String, u64)>::new();
        let mut total_size = 0u64;
        let mut total_items = 0usize;
        let mut valid = true;

        for entry in rd.flatten() {
            let cp = entry.path();
            let cname = entry.file_name().to_string_lossy().into_owned();
            let Ok(meta) = fs::symlink_metadata(&cp) else {
                valid = false;
                break;
            };
            if meta.is_file() {
                let sz = meta.len();
                let cp_str = cp.to_string_lossy();
                let sig = path_to_hash
                    .get(cp_str.as_ref())
                    .map(|s| (*s).to_string())
                    .unwrap_or_else(|| format!("sz:{sz}"));
                child_sigs.push((cname, sig, sz));
                total_size += sz;
                total_items += 1;
            } else if meta.is_dir() {
                if let Some((sub_hash, sub_sz, sub_cnt)) = dir_merkle.get(&cp) {
                    child_sigs.push((cname, sub_hash.clone(), *sub_sz));
                    total_size += *sub_sz;
                    total_items += *sub_cnt;
                } else {
                    valid = false;
                    break;
                }
            }
        }
        if valid && total_size > 0 && !child_sigs.is_empty() {
            child_sigs.sort_by(|a, b| a.0.cmp(&b.0));
            let mut hasher = blake3::Hasher::new();
            for (cname, sig, sz) in &child_sigs {
                hasher.update(cname.as_bytes());
                hasher.update(b"|");
                hasher.update(sig.as_bytes());
                hasher.update(&sz.to_le_bytes());
            }
            let h = hasher.finalize().to_hex().to_string();
            dir_merkle.insert(dir.clone(), (h, total_size, total_items));
        }
    }

    let mut dirs_by_merkle: HashMap<String, Vec<(PathBuf, u64, usize)>> = HashMap::new();
    for (dir, (h, sz, cnt)) in dir_merkle {
        dirs_by_merkle.entry(h).or_default().push((dir, sz, cnt));
    }
    for (h, mut list) in dirs_by_merkle {
        if list.len() >= 2 {
            list.sort_by(|a, b| a.0.cmp(&b.0));
            let size_bytes = list[0].1;
            let item_count = list[0].2;
            let name = list[0]
                .0
                .file_name()
                .map(|n| n.to_string_lossy().into_owned())
                .unwrap_or_default();
            let items = list
                .into_iter()
                .map(|(p, sz, _)| {
                    let mod_ms = fs::symlink_metadata(&p)
                        .map(|m| modified_millis(&m))
                        .unwrap_or(0);
                    let fname = p
                        .file_name()
                        .map(|n| n.to_string_lossy().into_owned())
                        .unwrap_or_default();
                    ScannedFile {
                        path: p.to_string_lossy().into_owned(),
                        name: fname,
                        size_bytes: sz,
                        modified_ms: mod_ms,
                        extension: String::new(),
                    }
                })
                .collect();
            duplicate_groups.push(DuplicateGroup {
                id: format!("dir_{h}"),
                name,
                size_bytes,
                is_folder: true,
                item_count,
                items,
            });
        }
    }

    duplicate_groups.sort_by(|a, b| {
        let waste_a = a.size_bytes.saturating_mul(a.items.len().saturating_sub(1) as u64);
        let waste_b = b.size_bytes.saturating_mul(b.items.len().saturating_sub(1) as u64);
        waste_b.cmp(&waste_a)
    });

    // 5. Junk files & folders with exact recursive byte sizes (merged with single-pass results)
    let junk_items = collect_special_junk(root, single_pass_junk);

    DeepScanResult {
        large_files,
        old_files,
        duplicate_groups,
        junk_items,
        total_files_scanned,
        scan_duration_ms: start.elapsed().as_millis() as u64,
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::io::Write;
    use std::time::SystemTime;

    fn make_temp_root(tag: &str) -> PathBuf {
        let nanos = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .unwrap()
            .as_nanos();
        let dir = std::env::temp_dir().join(format!("fyllo_scan_test_{tag}_{nanos}"));
        fs::create_dir_all(&dir).unwrap();
        dir
    }

    #[test]
    fn test_exact_size_names_duplicates_and_junk() {
        let root = make_temp_root("full");
        let dcim = root.join("DCIM");
        let downloads = root.join("Download");
        let cache = root.join("Android").join("data").join("com.test.app").join("cache");
        fs::create_dir_all(&dcim).unwrap();
        fs::create_dir_all(&downloads).unwrap();
        fs::create_dir_all(&cache).unwrap();

        // Exact large file + duplicate with exact UTF-8 name
        let data = vec![0x42u8; 20_000];
        let f1 = dcim.join("Vacation Photo 日本語.jpg");
        let f2 = downloads.join("Vacation Photo 日本語 (copy).jpg");
        let f3 = downloads.join("Different Same Size.jpg");
        File::create(&f1).unwrap().write_all(&data).unwrap();
        File::create(&f2).unwrap().write_all(&data).unwrap();
        let mut diff_data = data.clone();
        diff_data[10_000] = 0x99; // differs in middle
        File::create(&f3).unwrap().write_all(&diff_data).unwrap();

        // Junk cache file
        let junk_file = cache.join("temp_cache.bin");
        File::create(&junk_file).unwrap().write_all(&[1u8; 1234]).unwrap();

        // Temp log file
        let log_file = downloads.join("crash.log");
        File::create(&log_file).unwrap().write_all(&[2u8; 456]).unwrap();

        let result = deep_scan(&root.to_string_lossy(), 10_000, u64::MAX, 50);
        assert_eq!(result.large_files.len(), 3);
        assert_eq!(result.large_files[0].size_bytes, 20_000);
        assert!(result
            .large_files
            .iter()
            .any(|f| f.name == "Vacation Photo 日本語.jpg"));

        // Only f1 and f2 are duplicates; f3 has same size but different middle byte
        assert_eq!(result.duplicate_groups.len(), 1);
        assert_eq!(result.duplicate_groups[0].items.len(), 2);
        assert_eq!(result.duplicate_groups[0].size_bytes, 20_000);

        // Junk has exact recursive byte sizes (1234 for app cache, 456 for crash.log)
        let app_cache = result
            .junk_items
            .iter()
            .find(|j| j.category == "App Cache")
            .unwrap();
        assert_eq!(app_cache.size_bytes, 1234);
        assert!(app_cache.is_folder);

        let temp_log = result
            .junk_items
            .iter()
            .find(|j| j.name == "crash.log")
            .unwrap();
        assert_eq!(temp_log.size_bytes, 456);

        let _ = fs::remove_dir_all(&root);
    }
}
