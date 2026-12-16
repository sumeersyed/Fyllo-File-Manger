pub mod io_ops;
pub mod scanner;

use jni::objects::{JByteArray, JClass, JString};
use jni::sys::{jbyteArray, jint, jlong, jstring};
use jni::JNIEnv;
use std::path::Path;

fn to_jstring<'a>(env: &mut JNIEnv<'a>, s: &str) -> jstring {
    env.new_string(s)
        .map(|js| js.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_fyllo_filemanager_core_nativeengine_RustStorageEngine_nativeDeepScan(
    mut env: JNIEnv,
    _class: JClass,
    root_path: JString,
    min_large_bytes: jlong,
    old_cutoff_ms: jlong,
    max_results: jint,
) -> jstring {
    let root: String = match env.get_string(&root_path) {
        Ok(s) => s.into(),
        Err(_) => return to_jstring(&mut env, "{}"),
    };
    let result = scanner::deep_scan(
        &root,
        min_large_bytes.max(0) as u64,
        old_cutoff_ms.max(0) as u64,
        max_results.max(1) as usize,
    );
    let json = serde_json::to_string(&result).unwrap_or_else(|_| "{}".to_string());
    to_jstring(&mut env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_fyllo_filemanager_core_nativeengine_RustStorageEngine_nativeDeletePaths(
    mut env: JNIEnv,
    _class: JClass,
    paths_json: JString,
) -> jstring {
    let raw: String = match env.get_string(&paths_json) {
        Ok(s) => s.into(),
        Err(_) => return to_jstring(&mut env, "{}"),
    };
    let paths: Vec<String> = serde_json::from_str(&raw).unwrap_or_default();
    let result = io_ops::fast_delete_paths(&paths);
    let json = serde_json::to_string(&result).unwrap_or_else(|_| "{}".to_string());
    to_jstring(&mut env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_fyllo_filemanager_core_nativeengine_RustStorageEngine_nativeFastCopy(
    mut env: JNIEnv,
    _class: JClass,
    src_path: JString,
    dst_path: JString,
) -> jlong {
    let src: String = match env.get_string(&src_path) {
        Ok(s) => s.into(),
        Err(_) => return -1,
    };
    let dst: String = match env.get_string(&dst_path) {
        Ok(s) => s.into(),
        Err(_) => return -1,
    };
    match io_ops::fast_copy_file(Path::new(&src), Path::new(&dst)) {
        Ok(bytes) => bytes as jlong,
        Err(_) => -1,
    }
}

#[no_mangle]
pub extern "system" fn Java_com_fyllo_filemanager_core_nativeengine_RustStorageEngine_nativeFastMove(
    mut env: JNIEnv,
    _class: JClass,
    src_path: JString,
    dst_path: JString,
) -> jlong {
    let src: String = match env.get_string(&src_path) {
        Ok(s) => s.into(),
        Err(_) => return -1,
    };
    let dst: String = match env.get_string(&dst_path) {
        Ok(s) => s.into(),
        Err(_) => return -1,
    };
    match io_ops::fast_move_file(Path::new(&src), Path::new(&dst)) {
        Ok(bytes) => bytes as jlong,
        Err(_) => -1,
    }
}

#[no_mangle]
pub extern "system" fn Java_com_fyllo_filemanager_core_nativeengine_RustStorageEngine_nativeFastRead(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
) -> jbyteArray {
    let p: String = match env.get_string(&path) {
        Ok(s) => s.into(),
        Err(_) => return std::ptr::null_mut(),
    };
    match io_ops::fast_read_file(Path::new(&p)) {
        Ok(bytes) => env
            .byte_array_from_slice(&bytes)
            .map(|a| a.into_raw())
            .unwrap_or(std::ptr::null_mut()),
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_fyllo_filemanager_core_nativeengine_RustStorageEngine_nativeFastWrite(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
    data: JByteArray,
) -> jlong {
    let p: String = match env.get_string(&path) {
        Ok(s) => s.into(),
        Err(_) => return -1,
    };
    let bytes = match env.convert_byte_array(&data) {
        Ok(b) => b,
        Err(_) => return -1,
    };
    match io_ops::fast_write_file(Path::new(&p), &bytes) {
        Ok(written) => written as jlong,
        Err(_) => -1,
    }
}
