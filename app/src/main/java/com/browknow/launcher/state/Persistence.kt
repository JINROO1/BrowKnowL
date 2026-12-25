package com.browknow.launcher.state

import android.content.Context
import com.browknow.launcher.bridge.AccentPreset
import com.browknow.launcher.bridge.ApiLevel
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.AspectPreviewPreset
import com.browknow.launcher.bridge.DeviceCaps
import com.browknow.launcher.bridge.Engine
import com.browknow.launcher.bridge.LauncherConfig
import com.browknow.launcher.bridge.NoteItem
import com.browknow.launcher.bridge.SavedPkgView
import com.browknow.launcher.bridge.SelinuxMode
import com.browknow.launcher.bridge.ShizukuMode
import com.browknow.launcher.bridge.ShizukuPermission
import com.browknow.launcher.bridge.UserNsProbe
import com.browknow.launcher.bridge.WallpaperPreset
import org.json.JSONArray
import org.json.JSONObject

class LauncherPersistence(context: Context) {
    private val prefs = context.getSharedPreferences("browknow_v3_store", Context.MODE_PRIVATE)

    fun saveConfig(cfg: LauncherConfig) {
        runCatching {
            val obj = JSONObject().apply {
                put("darkTheme", cfg.darkTheme)
                put("wallpaper", cfg.wallpaper.name)
                put("useCustomWallpaper", cfg.useCustomWallpaper)
                put("wallpaperDim", cfg.wallpaperDim.toDouble())
                put("accent", cfg.accent.name)
                put("iconScale", cfg.iconScale.toDouble())
                put("compactDensity", cfg.compactDensity)
                put("glassOpacity", cfg.glassOpacity.toDouble())
                put("particlesEnabled", cfg.particlesEnabled)
                put("animationsEnabled", cfg.animationsEnabled)
                put("soundEnabled", cfg.soundEnabled)
                put("hapticsEnabled", cfg.hapticsEnabled)
                put("navThreeButtons", cfg.navThreeButtons)
                put("realShellMode", cfg.realShellMode)
                put("previewPreset", cfg.previewPreset.name)
                put("aptMirror", cfg.aptMirror)
            }
            prefs.edit().putString("bk3.cfg", obj.toString()).apply()
        }
    }

    fun loadConfig(): LauncherConfig {
        return runCatching {
            val raw = prefs.getString("bk3.cfg", null) ?: return LauncherConfig()
            val obj = JSONObject(raw)
            LauncherConfig(
                darkTheme = obj.optBoolean("darkTheme", true),
                wallpaper = runCatching { WallpaperPreset.valueOf(obj.optString("wallpaper")) }.getOrDefault(WallpaperPreset.OCASO),
                useCustomWallpaper = obj.optBoolean("useCustomWallpaper", false),
                wallpaperDim = obj.optDouble("wallpaperDim", 0.28).toFloat().coerceIn(0f, 0.8f),
                accent = runCatching { AccentPreset.valueOf(obj.optString("accent")) }.getOrDefault(AccentPreset.CYAN),
                iconScale = obj.optDouble("iconScale", 1.0).toFloat().coerceIn(0.8f, 1.25f),
                compactDensity = obj.optBoolean("compactDensity", false),
                glassOpacity = obj.optDouble("glassOpacity", 0.78).toFloat().coerceIn(0.45f, 0.95f),
                particlesEnabled = obj.optBoolean("particlesEnabled", true),
                animationsEnabled = obj.optBoolean("animationsEnabled", true),
                soundEnabled = obj.optBoolean("soundEnabled", true),
                hapticsEnabled = obj.optBoolean("hapticsEnabled", true),
                navThreeButtons = obj.optBoolean("navThreeButtons", false),
                realShellMode = obj.optBoolean("realShellMode", true),
                previewPreset = runCatching { AspectPreviewPreset.valueOf(obj.optString("previewPreset")) }.getOrDefault(AspectPreviewPreset.REAL),
                aptMirror = obj.optString("aptMirror", "https://deb.debian.org/debian")
            )
        }.getOrDefault(LauncherConfig())
    }

    fun saveDeviceCaps(caps: DeviceCaps, engine: Engine) {
        runCatching {
            val obj = JSONObject().apply {
                put("api", caps.api.name)
                put("rootPresent", caps.rootPresent)
                put("rootGranted", caps.rootGranted)
                put("shizukuInstalled", caps.shizukuInstalled)
                put("shizukuRunning", caps.shizukuRunning)
                put("shizukuMode", caps.shizukuMode.name)
                put("shizukuPermission", caps.shizukuPermission.name)
                put("shizukuBound", caps.shizukuBound)
                put("userns", caps.userns)
                put("usernsProbe", caps.usernsProbe.name)
                put("selinux", caps.selinux.name)
                put("execFromDataAllowed", caps.execFromDataAllowed)
                put("pageSize", caps.pageSize)
                put("libsAligned16k", caps.libsAligned16k)
                put("advancedProtection", caps.advancedProtection)
                put("engine", engine.name)
            }
            prefs.edit().putString("bk3.device", obj.toString()).apply()
        }
    }

    fun loadDeviceCaps(): Pair<DeviceCaps, Engine> {
        return runCatching {
            val raw = prefs.getString("bk3.device", null) ?: return DeviceCaps() to Engine.PROOT
            val o = JSONObject(raw)
            val caps = DeviceCaps(
                api = runCatching { ApiLevel.valueOf(o.optString("api")) }.getOrDefault(ApiLevel.API_36),
                rootPresent = o.optBoolean("rootPresent", false),
                rootGranted = o.optBoolean("rootGranted", false),
                shizukuInstalled = o.optBoolean("shizukuInstalled", true),
                shizukuRunning = o.optBoolean("shizukuRunning", false),
                shizukuMode = runCatching { ShizukuMode.valueOf(o.optString("shizukuMode")) }.getOrDefault(ShizukuMode.ADB),
                shizukuPermission = runCatching { ShizukuPermission.valueOf(o.optString("shizukuPermission")) }.getOrDefault(ShizukuPermission.NONE),
                shizukuBound = o.optBoolean("shizukuBound", false),
                userns = o.optBoolean("userns", false),
                usernsProbe = runCatching { UserNsProbe.valueOf(o.optString("usernsProbe")) }.getOrDefault(UserNsProbe.ABSENT),
                selinux = runCatching { SelinuxMode.valueOf(o.optString("selinux")) }.getOrDefault(SelinuxMode.ENFORCING),
                execFromDataAllowed = o.optBoolean("execFromDataAllowed", true),
                pageSize = o.optInt("pageSize", 16384),
                libsAligned16k = o.optBoolean("libsAligned16k", true),
                advancedProtection = o.optBoolean("advancedProtection", false)
            )
            val eng = runCatching { Engine.valueOf(o.optString("engine")) }.getOrDefault(Engine.PROOT)
            caps to eng
        }.getOrDefault(DeviceCaps() to Engine.PROOT)
    }

    fun saveInstalledPackages(names: Set<String>) {
        runCatching {
            val arr = JSONArray()
            names.forEach { arr.put(it) }
            prefs.edit().putString("bk3.pkgs", arr.toString()).apply()
        }
    }

    fun loadInstalledPackages(): Set<String>? {
        return runCatching {
            val raw = prefs.getString("bk3.pkgs", null) ?: return null
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        }.getOrNull()
    }

    fun saveNotes(notes: List<NoteItem>) {
        runCatching {
            val arr = JSONArray()
            notes.forEach {
                arr.put(JSONObject().apply {
                    put("id", it.id)
                    put("title", it.title)
                    put("body", it.body)
                    put("updatedAt", it.updatedAt)
                })
            }
            prefs.edit().putString("bk3.notes", arr.toString()).apply()
        }
    }

    fun loadNotes(): List<NoteItem>? {
        return runCatching {
            val raw = prefs.getString("bk3.notes", null) ?: return null
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                NoteItem(o.getString("id"), o.getString("title"), o.getString("body"), o.optString("updatedAt", "Hoy"))
            }
        }.getOrNull()
    }

    fun saveDock(dock: List<AppId>) {
        runCatching {
            val arr = JSONArray()
            dock.forEach { arr.put(it.name) }
            prefs.edit().putString("bk3.dock", arr.toString()).apply()
        }
    }

    fun loadDock(): List<AppId>? {
        return runCatching {
            val raw = prefs.getString("bk3.dock", null) ?: return null
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i -> runCatching { AppId.valueOf(arr.getString(i)) }.getOrNull() }
        }.getOrNull()
    }

    fun saveViews(views: List<SavedPkgView>) {
        runCatching {
            val arr = JSONArray()
            views.forEach {
                arr.put(JSONObject().apply {
                    put("id", it.id)
                    put("name", it.name)
                    put("query", it.query)
                    put("filter", it.filter)
                    put("needFilter", it.needFilter)
                })
            }
            prefs.edit().putString("bk3.views", arr.toString()).apply()
        }
    }

    fun loadViews(): List<SavedPkgView>? {
        return runCatching {
            val raw = prefs.getString("bk3.views", null) ?: return null
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SavedPkgView(o.getString("id"), o.getString("name"), o.optString("query"), o.optString("filter", "Todas"), o.optInt("needFilter", -1))
            }
        }.getOrNull()
    }

    fun saveWidgets(widgets: List<com.browknow.launcher.bridge.HomeWidgetConfig>) {
        runCatching {
            val arr = JSONArray()
            widgets.forEach {
                arr.put(JSONObject().apply {
                    put("id", it.id)
                    put("type", it.type.name)
                    put("enabled", it.enabled)
                    put("halfWidth", it.halfWidth)
                    put("pageId", it.pageId)
                })
            }
            prefs.edit().putString("bk3.widgets", arr.toString()).apply()
        }
    }

    fun loadWidgets(): List<com.browknow.launcher.bridge.HomeWidgetConfig>? {
        return runCatching {
            val raw = prefs.getString("bk3.widgets", null) ?: return null
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val type = runCatching { com.browknow.launcher.bridge.HomeWidgetType.valueOf(o.getString("type")) }.getOrNull() ?: return@mapNotNull null
                com.browknow.launcher.bridge.HomeWidgetConfig(
                    id = o.getString("id"),
                    type = type,
                    enabled = o.optBoolean("enabled", true),
                    halfWidth = o.optBoolean("halfWidth", type.defaultHalf),
                    pageId = o.optString("pageId").ifBlank { "page_0" }
                )
            }.ifEmpty { null }
        }.getOrNull()
    }

    fun saveOnboardingCompleted(done: Boolean) {
        runCatching { prefs.edit().putBoolean("bk3.onboarding_done", done).apply() }
    }

    fun loadOnboardingCompleted(): Boolean =
        runCatching { prefs.getBoolean("bk3.onboarding_done", false) }.getOrDefault(false)

    fun savePinnedDeviceApps(pkgs: List<String>) {
        runCatching {
            val arr = JSONArray()
            pkgs.forEach { arr.put(it) }
            prefs.edit().putString("bk3.pinned_device_apps", arr.toString()).apply()
        }
    }

    fun loadPinnedDeviceApps(): List<String> = runCatching {
        val raw = prefs.getString("bk3.pinned_device_apps", null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).map { arr.getString(it) }
    }.getOrDefault(emptyList())

    fun saveHiddenDeviceApps(pkgs: Set<String>) {
        runCatching {
            val arr = JSONArray()
            pkgs.forEach { arr.put(it) }
            prefs.edit().putString("bk3.hidden_device_apps", arr.toString()).apply()
        }
    }

    fun loadHiddenDeviceApps(): Set<String> = runCatching {
        val raw = prefs.getString("bk3.hidden_device_apps", null) ?: return emptySet()
        val arr = JSONArray(raw)
        (0 until arr.length()).map { arr.getString(it) }.toSet()
    }.getOrDefault(emptySet())

    fun saveHiddenInternalApps(apps: Set<AppId>) {
        runCatching {
            val arr = JSONArray()
            apps.forEach { arr.put(it.name) }
            prefs.edit().putString("bk3.hidden_internal_apps", arr.toString()).apply()
        }
    }

    fun loadHiddenInternalApps(): Set<AppId> = runCatching {
        val raw = prefs.getString("bk3.hidden_internal_apps", null) ?: return emptySet()
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { runCatching { AppId.valueOf(arr.getString(it)) }.getOrNull() }.toSet()
    }.getOrDefault(emptySet())

    fun saveFolders(folders: List<com.browknow.launcher.bridge.HomeFolder>) {
        runCatching {
            val arr = JSONArray()
            folders.forEach { f ->
                arr.put(JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("internalApps", JSONArray().apply { f.internalApps.forEach { put(it.name) } })
                    put("deviceApps", JSONArray().apply { f.deviceApps.forEach { put(it) } })
                })
            }
            prefs.edit().putString("bk3.folders", arr.toString()).apply()
        }
    }

    fun loadFolders(): List<com.browknow.launcher.bridge.HomeFolder> = runCatching {
        val raw = prefs.getString("bk3.folders", null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val intArr = o.optJSONArray("internalApps")
            val devArr = o.optJSONArray("deviceApps")
            val internals = if (intArr != null) {
                (0 until intArr.length()).mapNotNull { j -> runCatching { AppId.valueOf(intArr.getString(j)) }.getOrNull() }
            } else emptyList()
            val devices = if (devArr != null) {
                (0 until devArr.length()).map { j -> devArr.getString(j) }
            } else emptyList()
            com.browknow.launcher.bridge.HomeFolder(
                id = o.getString("id"),
                name = o.getString("name"),
                internalApps = internals,
                deviceApps = devices
            )
        }
    }.getOrDefault(emptyList())

    fun saveBiometricConfig(unlockEnabled: Boolean, lockedApps: Set<AppId>) {
        runCatching {
            val arr = JSONArray()
            lockedApps.forEach { arr.put(it.name) }
            prefs.edit()
                .putBoolean("bk3.bio_unlock", unlockEnabled)
                .putString("bk3.bio_apps", arr.toString())
                .apply()
        }
    }

    fun loadBiometricUnlockEnabled(): Boolean =
        runCatching { prefs.getBoolean("bk3.bio_unlock", false) }.getOrDefault(false)

    fun loadBiometricLockedApps(): Set<AppId> = runCatching {
        val raw = prefs.getString("bk3.bio_apps", null) ?: return emptySet()
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { runCatching { AppId.valueOf(arr.getString(it)) }.getOrNull() }.toSet()
    }.getOrDefault(emptySet())

    fun clearAll() {
        runCatching { prefs.edit().clear().apply() }
    }
}

