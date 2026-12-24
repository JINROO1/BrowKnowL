use std::ffi::{c_char, c_int, c_long, CString};
use std::fs;

// Android Bionic POSIX ABI constants (arm64-v8a / x86_64)
// _SC_PAGESIZE is 39 on Android Bionic across API 21–36.
const BIONIC_SC_PAGESIZE: c_int = 39;

extern "C" {
    fn sysconf(name: c_int) -> c_long;
    fn getuid() -> u32;
}

/// Real POSIX page size reported by the running Android kernel (4096 or 16384).
#[no_mangle]
pub extern "C" fn browknow_page_size() -> c_int {
    let val = unsafe { sysconf(BIONIC_SC_PAGESIZE) };
    if val > 0 { val as c_int } else { 4096 }
}

/// Real process UID reported by the kernel.
#[no_mangle]
pub extern "C" fn browknow_uid() -> c_int {
    unsafe { getuid() as c_int }
}

/// Probes /proc/sys/kernel/unprivileged_userns_clone:
///  1 = present and enabled
///  0 = absent or disabled
/// -1 = denied by SELinux / permissions
#[no_mangle]
pub extern "C" fn browknow_probe_userns() -> c_int {
    let path = "/proc/sys/kernel/unprivileged_userns_clone";
    match fs::read_to_string(path) {
        Ok(content) => {
            if content.trim() == "1" { 1 } else { 0 }
        }
        Err(err) => {
            if err.kind() == std::io::ErrorKind::NotFound { 0 } else { -1 }
        }
    }
}

/// Returns a JSON summary allocated on the C heap (caller frees via browknow_free_string).
#[no_mangle]
pub extern "C" fn browknow_probe_json() -> *mut c_char {
    let page_size = browknow_page_size();
    let uid = browknow_uid();
    let userns = browknow_probe_userns();
    let body = format!(
        "{{\"pageSize\":{},\"uid\":{},\"userns\":{},\"engine\":\"rust+jni\",\"aligned16k\":true}}",
        page_size, uid, userns
    );
    match CString::new(body) {
        Ok(cs) => cs.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

/// Frees strings allocated by browknow_probe_json.
#[no_mangle]
pub extern "C" fn browknow_free_string(ptr: *mut c_char) {
    if !ptr.is_null() {
        unsafe {
            let _ = CString::from_raw(ptr);
        }
    }
}
