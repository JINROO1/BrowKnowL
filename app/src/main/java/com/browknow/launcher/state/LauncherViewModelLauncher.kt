package com.browknow.launcher.state

import androidx.lifecycle.viewModelScope
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.HomeFolder
import com.browknow.launcher.platform.AndroidSystemBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---- Desktop Launcher Expansion: Folders, Pinning, Hiding, APK Export, Biometrics, Web Search ----

fun LauncherViewModel.togglePinDeviceApp(packageName: String) {
    _uiState.update { st ->
        val next = if (packageName in st.pinnedDeviceApps) {
            st.pinnedDeviceApps - packageName
        } else {
            (st.pinnedDeviceApps + packageName).take(16)
        }
        persistence.savePinnedDeviceApps(next)
        st.copy(pinnedDeviceApps = next)
    }
    val pinned = packageName in _uiState.value.pinnedDeviceApps
    showToast(if (pinned) "Anclada al Inicio" else "Quitada del Inicio", "ok")
}

fun LauncherViewModel.toggleHideDeviceApp(packageName: String) {
    _uiState.update { st ->
        val next = if (packageName in st.hiddenDeviceApps) {
            st.hiddenDeviceApps - packageName
        } else {
            st.hiddenDeviceApps + packageName
        }
        persistence.saveHiddenDeviceApps(next)
        st.copy(hiddenDeviceApps = next)
    }
    val hidden = packageName in _uiState.value.hiddenDeviceApps
    showToast(if (hidden) "App oculta del cajón" else "App visible en cajón", "info")
}

fun LauncherViewModel.toggleHideInternalApp(app: AppId) {
    if (app == AppId.SETTINGS) {
        showToast("Ajustes no se puede ocultar por seguridad.", "warn")
        return
    }
    _uiState.update { st ->
        val next = if (app in st.hiddenInternalApps) st.hiddenInternalApps - app else st.hiddenInternalApps + app
        persistence.saveHiddenInternalApps(next)
        st.copy(hiddenInternalApps = next, contextMenuApp = null)
    }
}

fun LauncherViewModel.openHomeFolder(folderId: String?) {
    _uiState.update { it.copy(openFolderId = folderId) }
}

fun LauncherViewModel.createHomeFolder(name: String, initialApps: List<AppId> = emptyList()) {
    val clean = name.trim().take(24)
    if (clean.isEmpty()) return
    val folder = HomeFolder(id = "fld_${genId()}", name = clean, internalApps = initialApps)
    _uiState.update { st ->
        val next = st.folders + folder
        persistence.saveFolders(next)
        st.copy(folders = next, openFolderId = folder.id)
    }
    playSound("ok")
    showToast("Carpeta '$clean' creada", "ok")
}

fun LauncherViewModel.renameHomeFolder(folderId: String, newName: String) {
    val clean = newName.trim().take(24)
    if (clean.isEmpty()) return
    _uiState.update { st ->
        val next = st.folders.map { if (it.id == folderId) it.copy(name = clean) else it }
        persistence.saveFolders(next)
        st.copy(folders = next)
    }
}

fun LauncherViewModel.deleteHomeFolder(folderId: String) {
    _uiState.update { st ->
        val next = st.folders.filterNot { it.id == folderId }
        persistence.saveFolders(next)
        st.copy(folders = next, openFolderId = if (st.openFolderId == folderId) null else st.openFolderId)
    }
    showToast("Carpeta eliminada", "info")
}

fun LauncherViewModel.toggleInternalAppInFolder(folderId: String, app: AppId) {
    _uiState.update { st ->
        val next = st.folders.map { f ->
            if (f.id == folderId) {
                val updated = if (app in f.internalApps) f.internalApps - app else f.internalApps + app
                f.copy(internalApps = updated)
            } else f
        }
        persistence.saveFolders(next)
        st.copy(folders = next)
    }
}

fun LauncherViewModel.toggleDeviceAppInFolder(folderId: String, packageName: String) {
    _uiState.update { st ->
        val next = st.folders.map { f ->
            if (f.id == folderId) {
                val updated = if (packageName in f.deviceApps) f.deviceApps - packageName else f.deviceApps + packageName
                f.copy(deviceApps = updated)
            } else f
        }
        persistence.saveFolders(next)
        st.copy(folders = next)
    }
}

fun LauncherViewModel.exportDeviceAppApk(packageName: String, label: String) {
    val ctx = getApplication<android.app.Application>()
    viewModelScope.launch(Dispatchers.IO + bgExceptionHandler) {
        val res = runCatching { AndroidSystemBridge(ctx).exportAppApkToDownloads(packageName, label) }
            .getOrElse { com.browknow.launcher.platform.SavedMediaResult(null, "", false, it.message) }
        withContext(Dispatchers.Main) {
            if (res.ok) {
                playSound("ok")
                showToast("APK exportado: ${res.displayPath}", "ok")
            } else {
                showToast(res.error ?: "Error exportando APK", "err")
            }
        }
    }
}

fun LauncherViewModel.uninstallDeviceApp(packageName: String) {
    val ok = AndroidSystemBridge(getApplication()).uninstallApp(packageName)
    if (!ok) showToast("No se pudo lanzar desinstalación de $packageName", "err")
}

fun LauncherViewModel.openWebSearch(queryOrUrl: String) {
    val ok = AndroidSystemBridge(getApplication()).openWebUrl(queryOrUrl)
    if (!ok) showToast("No se encontró navegador del sistema.", "warn")
}

fun LauncherViewModel.toggleBiometricUnlock(enabled: Boolean) {
    _uiState.update { st ->
        persistence.saveBiometricConfig(enabled, st.biometricLockedApps)
        st.copy(biometricUnlockEnabled = enabled)
    }
}

fun LauncherViewModel.toggleBiometricLockedApp(app: AppId) {
    _uiState.update { st ->
        val next = if (app in st.biometricLockedApps) st.biometricLockedApps - app else st.biometricLockedApps + app
        persistence.saveBiometricConfig(st.biometricUnlockEnabled, next)
        st.copy(biometricLockedApps = next)
    }
}
