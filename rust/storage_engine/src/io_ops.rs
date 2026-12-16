use rayon::prelude::*;
use serde::Serialize;
use std::fs::{self, File};
use std::io::{BufReader, BufWriter, Read, Write};
use std::path::Path;

const IO_BUF_SIZE: usize = 512 * 1024; // 512 KB aligned buffer for ultra-speed read/write

#[derive(Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct DeleteResult {
    pub deleted_count: usize,
    pub freed_bytes: u64,
    pub failed_paths: Vec<String>,
}

fn dir_size_recursive(path: &Path) -> u64 {
    let Ok(meta) = fs::symlink_metadata(path) else {
        return 0;
    };
    if meta.file_type().is_symlink() {
        return 0;
    }
    if meta.is_file() {
        return meta.len();
    }
    if meta.is_dir() {
        let Ok(entries) = fs::read_dir(path) else {
            return 0;
        };
        return entries
            .flatten()
            .map(|e| dir_size_recursive(&e.path()))
            .sum();
    }
    0
}

/// Parallel native deletion of files and directories, returning exact freed bytes.
pub fn fast_delete_paths(paths: &[String]) -> DeleteResult {
    let results: Vec<(bool, u64, Option<String>)> = paths
        .par_iter()
        .map(|p| {
            let path = Path::new(p);
            if !path.exists() {
                return (false, 0, Some(p.clone()));
            }
            let size = dir_size_recursive(path);
            let res = if path.is_dir() {
                fs::remove_dir_all(path)
            } else {
                fs::remove_file(path)
            };
            match res {
                Ok(_) => (true, size, None),
                Err(_) => (false, 0, Some(p.clone())),
            }
        })
        .collect();

    let mut deleted_count = 0usize;
    let mut freed_bytes = 0u64;
    let mut failed_paths = Vec::new();
    for (ok, bytes, fail) in results {
        if ok {
            deleted_count += 1;
            freed_bytes += bytes;
        } else if let Some(f) = fail {
            failed_paths.push(f);
        }
    }

    DeleteResult {
        deleted_count,
        freed_bytes,
        failed_paths,
    }
}

/// Ultra-speed buffered file copy (uses Linux copy_file_range inside std::io::copy on Android).
pub fn fast_copy_file(src: &Path, dst: &Path) -> std::io::Result<u64> {
    if let Some(parent) = dst.parent() {
        if !parent.exists() {
            fs::create_dir_all(parent)?;
        }
    }
    let src_file = File::open(src)?;
    let dst_file = File::create(dst)?;
    let mut reader = BufReader::with_capacity(IO_BUF_SIZE, src_file);
    let mut writer = BufWriter::with_capacity(IO_BUF_SIZE, dst_file);
    let copied = std::io::copy(&mut reader, &mut writer)?;
    writer.flush()?;
    Ok(copied)
}

/// Ultra-speed buffered file move (atomic rename when same filesystem, fast_copy + unlink otherwise).
pub fn fast_move_file(src: &Path, dst: &Path) -> std::io::Result<u64> {
    if let Some(parent) = dst.parent() {
        if !parent.exists() {
            fs::create_dir_all(parent)?;
        }
    }
    let size = fs::metadata(src).map(|m| m.len()).unwrap_or(0);
    if fs::rename(src, dst).is_ok() {
        return Ok(size);
    }
    let copied = fast_copy_file(src, dst)?;
    if src.exists() {
        let _ = fs::remove_file(src);
    }
    Ok(copied)
}

/// Ultra-speed buffered file read.
pub fn fast_read_file(path: &Path) -> std::io::Result<Vec<u8>> {
    let file = File::open(path)?;
    let len = file.metadata().map(|m| m.len() as usize).unwrap_or(0);
    let mut buf = Vec::with_capacity(len);
    let mut reader = BufReader::with_capacity(IO_BUF_SIZE, file);
    reader.read_to_end(&mut buf)?;
    Ok(buf)
}

/// Ultra-speed buffered file write.
pub fn fast_write_file(path: &Path, data: &[u8]) -> std::io::Result<usize> {
    if let Some(parent) = path.parent() {
        if !parent.exists() {
            fs::create_dir_all(parent)?;
        }
    }
    let file = File::create(path)?;
    let mut writer = BufWriter::with_capacity(IO_BUF_SIZE, file);
    writer.write_all(data)?;
    writer.flush()?;
    Ok(data.len())
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::time::{SystemTime, UNIX_EPOCH};

    fn temp_dir(tag: &str) -> std::path::PathBuf {
        let nanos = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .unwrap()
            .as_nanos();
        let dir = std::env::temp_dir().join(format!("fyllo_io_test_{tag}_{nanos}"));
        fs::create_dir_all(&dir).unwrap();
        dir
    }

    #[test]
    fn test_fast_copy_and_parallel_delete() {
        let dir = temp_dir("copy_del");
        let src = dir.join("source_file.bin");
        let dst = dir.join("nested").join("copied_file.bin");
        let payload = vec![0xABu8; 300_000];
        let written = fast_write_file(&src, &payload).unwrap();
        assert_eq!(written, payload.len());

        let copied = fast_copy_file(&src, &dst).unwrap();
        assert_eq!(copied, payload.len() as u64);
        assert_eq!(fast_read_file(&dst).unwrap(), payload);

        let moved = dir.join("nested").join("moved_file.bin");
        let moved_bytes = fast_move_file(&dst, &moved).unwrap();
        assert_eq!(moved_bytes, payload.len() as u64);
        assert!(!dst.exists());
        assert!(moved.exists());

        let res = fast_delete_paths(&[
            src.to_string_lossy().into_owned(),
            dir.join("nested").to_string_lossy().into_owned(),
        ]);
        assert_eq!(res.deleted_count, 2);
        assert_eq!(res.freed_bytes, (payload.len() * 2) as u64);
        assert!(res.failed_paths.is_empty());
        let _ = fs::remove_dir_all(&dir);
    }
}
