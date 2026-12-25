package com.browknow.launcher.bridge

import androidx.compose.runtime.Immutable

enum class PrivTier(val label: String, val shortLabel: String) {
    NONE("Sin privilegios", "app"),
    SHIZUKU_ADB("Shizuku ADB", "adb"),
    SHIZUKU_ROOT("Shizuku root", "shz·0"),
    ROOT("Root (su)", "root")
}

enum class Engine(val label: String) {
    PROOT("proot"),
    CHROOT("chroot")
}

enum class EngineLabel(val text: String) {
    PROOT("proot"),
    CHROOT("chroot"),
    CHROOT_USERNS("chroot·userns")
}

enum class CapStatus(val symbol: String) {
    YES("✓"),
    PARTIAL("~"),
    NO("✕")
}

enum class ApiLevel(val code: Int, val androidName: String) {
    API_34(34, "Android 14"),
    API_35(35, "Android 15"),
    API_36(36, "Android 16")
}

enum class ShizukuMode(val label: String) {
    ADB("ADB inalámbrico"),
    ROOT("Root (su)")
}

enum class ShizukuPermission { NONE, GRANTED, DENIED }
enum class UserNsProbe(val label: String) { PRESENT("present"), ABSENT("absent"), DENIED("denied") }
enum class SelinuxMode(val label: String) { ENFORCING("enforcing"), PERMISSIVE("permissive"), UNKNOWN("unknown") }
enum class EnginePhase { IDLE, CHECKING, MIGRATING, RUNNING, REVERTED, BLOCKED }

@Immutable
data class DeviceCaps(
    val api: ApiLevel = ApiLevel.API_36,
    val rootPresent: Boolean = false,
    val rootGranted: Boolean = false,
    val shizukuInstalled: Boolean = true,
    val shizukuRunning: Boolean = false,
    val shizukuMode: ShizukuMode = ShizukuMode.ADB,
    val shizukuApi: Int = 13,
    val shizukuPermission: ShizukuPermission = ShizukuPermission.NONE,
    val shizukuBound: Boolean = false,
    val userns: Boolean = true,
    val usernsProbe: UserNsProbe = UserNsProbe.PRESENT,
    val selinux: SelinuxMode = SelinuxMode.ENFORCING,
    val execFromDataAllowed: Boolean = true,
    val pageSize: Int = 16384,
    val libsAligned16k: Boolean = true,
    val advancedProtection: Boolean = false,
    val abi: String = "arm64-v8a"
)

@Immutable
data class PrivilegeState(
    val tier: PrivTier,
    val uid: Int,
    val canChroot: Boolean,
    val engineLabel: EngineLabel,
    val blockReason: String?
)

/**
 * Deterministic privilege tree from §6 — single source of truth.
 */
fun computePrivilegeState(caps: DeviceCaps, engine: Engine): PrivilegeState {
    val tier = when {
        caps.rootPresent && caps.rootGranted -> PrivTier.ROOT
        caps.shizukuInstalled && caps.shizukuRunning && caps.shizukuBound ->
            if (caps.shizukuMode == ShizukuMode.ROOT) PrivTier.SHIZUKU_ROOT else PrivTier.SHIZUKU_ADB
        else -> PrivTier.NONE
    }
    val uid = when (tier) {
        PrivTier.ROOT, PrivTier.SHIZUKU_ROOT -> 0
        PrivTier.SHIZUKU_ADB -> 2000
        PrivTier.NONE -> 10241
    }
    val canChroot = when {
        caps.advancedProtection -> false
        uid == 0 -> true
        tier == PrivTier.SHIZUKU_ADB && caps.userns -> true
        else -> false
    }
    val engineLabel = if (engine == Engine.CHROOT) {
        if (uid == 0) EngineLabel.CHROOT else EngineLabel.CHROOT_USERNS
    } else {
        EngineLabel.PROOT
    }
    val blockReason = when {
        caps.advancedProtection -> "Advanced Protection activo: bloquea depuración USB y chroot; degradado a proot."
        tier == PrivTier.NONE && !caps.rootPresent && !caps.shizukuInstalled ->
            "Sin root ni Shizuku instalados. Instala Shizuku o concede su."
        tier == PrivTier.NONE && caps.shizukuInstalled && !caps.shizukuRunning ->
            "Shizuku instalado pero detenido. Inícialo por ADB o con root."
        tier == PrivTier.NONE && caps.shizukuRunning && caps.shizukuPermission != ShizukuPermission.GRANTED ->
            "Shizuku activo sin permiso concedido a BrowKnow Launcher."
        tier == PrivTier.NONE && caps.rootPresent && !caps.rootGranted ->
            "Binario su presente, pero el acceso root no fue concedido."
        tier == PrivTier.SHIZUKU_ADB && !caps.userns ->
            "uid 2000 carece de CAP_SYS_CHROOT y el kernel no expone unprivileged_userns_clone."
        else -> null
    }
    return PrivilegeState(tier, uid, canChroot, engineLabel, blockReason)
}

@Immutable
data class MigrateStep(
    val index: Int,
    val total: Int,
    val label: String,
    val done: Boolean = false,
    val active: Boolean = false
)

enum class AppWorld(val label: String) {
    ANDROID("Android"),
    LINUX("Linux"),
    SYSTEM("Sistema")
}

enum class AppId(
    val title: String,
    val shortTitle: String,
    val world: AppWorld,
    val description: String
) {
    ENGINE("Motor y privilegios", "Motor", AppWorld.SYSTEM, "proot/chroot, Shizuku, root, matriz y sondas"),
    TERMINAL("Terminal", "Terminal", AppWorld.LINUX, "Consola PTY nativa con sesiones reales y colores ANSI"),
    DESKTOP("Escritorio Linux", "X11/VNC", AppWorld.LINUX, "Cliente VNC integrado y entorno gráfico X11/XFCE"),
    PACKAGES("Paquetes", "APT", AppWorld.LINUX, "Gestor Debian APT/dpkg real sobre el rootfs"),
    FILES("Archivos", "Archivos", AppWorld.LINUX, "Explorador completo del almacenamiento y rootfs"),
    MONITOR("Monitor", "Monitor", AppWorld.LINUX, "Gráficas CPU, RAM, red, procesos y servicios reales"),
    SESSION("Sesión Debian", "Sesión", AppWorld.LINUX, "Control del contenedor, rootfs y réplica APT"),
    SETTINGS("Ajustes", "Ajustes", AppWorld.SYSTEM, "Pantalla, radios, SystemUI, bloqueos y Compatibilidad"),
    SHIZUKU("Shizuku", "Shizuku", AppWorld.SYSTEM, "SDK Shizuku real, permisos binder y privilegios"),
    CALC("Calculadora", "Calc", AppWorld.ANDROID, "Calculadora rápida con historial"),
    NOTES("Notas", "Notas", AppWorld.ANDROID, "Notas con autoguardado en Documents/BrowKnow"),
    CAMERA("Cámara", "Cámara", AppWorld.ANDROID, "CameraX en vivo: foto HD en DCIM y video en Movies"),
    GALLERY("Galería", "Galería", AppWorld.ANDROID, "Fotos, capturas y reproductor Media3 integrado"),
    MUSIC("Música", "Música", AppWorld.ANDROID, "Reproductor de audio real del dispositivo"),
    MESSAGES("Mensajes", "Mensajes", AppWorld.ANDROID, "Hilos y notas rápidas de sesión"),
    BROWSER("Navegador", "Web", AppWorld.ANDROID, "Documentación local y acceso web"),
    CLOCK("Reloj", "Reloj", AppWorld.ANDROID, "Hora viva y cronómetro con vueltas")
}

@Immutable
data class DebianPkg(
    val name: String,
    val ver: String,
    val sizeMb: Float,
    val cat: String,
    val desc: String,
    val deps: Int,
    val installed: Boolean,
    val newVer: String? = null,
    val need: Int = 0, // 0=always, 1=chroot, 2=chroot+uid0
    val pop: Int = 50,
    val progress: Float? = null
)

@Immutable
data class FsNode(
    val path: String,
    val name: String,
    val isDir: Boolean,
    val sizeLabel: String,
    val perm: String,
    val content: String = ""
)

@Immutable
data class SysProcess(
    val pid: Int,
    val name: String,
    val user: String,
    val cpu: Float,
    val memMb: Float,
    val state: String = "S"
)

@Immutable
data class SysService(
    val id: String,
    val name: String,
    val port: String,
    val running: Boolean,
    val description: String
)

@Immutable
data class TelemetrySample(
    val cpuCores: List<Float>, // 4 cores 0..100
    val ramUsedMb: Float,
    val ramCacheMb: Float,
    val ramTotalMb: Float = 8192f,
    val netDownKbps: Float,
    val netUpKbps: Float,
    val tempC: Float
)

enum class CheckState(val label: String) {
    PASS("pasa"),
    WARN("aviso"),
    FAIL("falla")
}

@Immutable
data class ComplianceRow(
    val id: String,
    val title: String,
    val apiNote: String,
    val state: CheckState,
    val detail: String,
    val actionHint: String
)

@Immutable
data class DiagProbe(
    val id: String,
    val title: String,
    val status: CapStatus?,
    val detail: String,
    val running: Boolean = false
)

@Immutable
data class CapabilityRow(
    val name: String,
    val proot: CapStatus,
    val chrootRoot: CapStatus,
    val chrootUserns: CapStatus,
    val note: String
)

@Immutable
data class NotificationItem(
    val id: String,
    val appId: AppId,
    val title: String,
    val body: String,
    val timeLabel: String
)

@Immutable
data class NoteItem(
    val id: String,
    val title: String,
    val body: String,
    val updatedAt: String
)

@Immutable
data class PhotoItem(
    val id: String,
    val title: String,
    val sceneIndex: Int,
    val timestamp: String
)

@Immutable
data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val durationSec: Int,
    val accentIndex: Int
)

@Immutable
data class ChatMessage(
    val id: String,
    val fromMe: Boolean,
    val text: String,
    val time: String
)

@Immutable
data class MessageThread(
    val id: String,
    val sender: String,
    val subtitle: String,
    val unread: Int,
    val messages: List<ChatMessage>
)

@Immutable
data class BrowserPage(
    val url: String,
    val title: String,
    val heading: String,
    val body: String,
    val highlights: List<String>
)

@Immutable
data class TerminalLine(
    val id: Long,
    val text: String,
    val kind: String = "out" // "prompt", "out", "ok", "warn", "err", "info"
)

@Immutable
data class ToastItem(
    val id: Long,
    val message: String,
    val kind: String = "info", // "info", "ok", "warn", "err"
    val undoLabel: String? = null,
    val onUndo: (() -> Unit)? = null
)

@Immutable
data class PhoneState(
    val brightness: Float = 0.72f,
    val volume: Float = 0.65f,
    val rotationMode: String = "auto", // auto, portrait, landscape
    val timeoutSec: Int = 60,
    val wifi: Boolean = true,
    val bt: Boolean = false,
    val data: Boolean = true,
    val airplane: Boolean = false,
    val hotspot: Boolean = false,
    val dnd: Boolean = false,
    val torch: Boolean = false,
    val location: Boolean = true,
    val saver: Boolean = false,
    val batteryLevel: Int = 84,
    val charging: Boolean = false
)

enum class WallpaperPreset(val title: String) {
    OCASO("Ocaso petróleo"),
    CINTAS("Cintas dual"),
    CIRCUITO("Circuito Debian"),
    AMBAR("Ámbar cálido"),
    INDIGO("Índigo Shizuku")
}

enum class AccentPreset(val title: String) {
    CYAN("Cian"),
    ANDROID("Android"),
    DEBIAN("Debian"),
    SHIZUKU("Shizuku"),
    AMBER("Ámbar"),
    VIOLET("Violeta")
}

enum class AspectPreviewPreset(val label: String, val ratio: Float?) {
    REAL("Viewport real", null),
    FREE("Libre", null),
    R_9_195("9:19.5", 9f / 19.5f),
    R_9_16("9:16", 9f / 16f),
    R_3_4("3:4", 3f / 4f),
    R_1_1("1:1", 1f),
    R_16_10("16:10", 16f / 10f),
    R_16_9("16:9", 16f / 9f)
}

@Immutable
data class LauncherConfig(
    val darkTheme: Boolean = true,
    val wallpaper: WallpaperPreset = WallpaperPreset.OCASO,
    val useCustomWallpaper: Boolean = false,
    val wallpaperDim: Float = 0.28f,
    val accent: AccentPreset = AccentPreset.CYAN,
    val iconScale: Float = 1f,
    val compactDensity: Boolean = false,
    val glassOpacity: Float = 0.78f,
    val particlesEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val navThreeButtons: Boolean = false,
    val realShellMode: Boolean = true,
    val previewPreset: AspectPreviewPreset = AspectPreviewPreset.REAL,
    val aptMirror: String = "https://deb.debian.org/debian"
)

@Immutable
data class SavedPkgView(
    val id: String,
    val name: String,
    val query: String,
    val filter: String,
    val needFilter: Int // -1 all, 0, 1, 2
)

@Immutable
data class HomeFolder(
    val id: String,
    val name: String,
    val internalApps: List<AppId> = emptyList(),
    val deviceApps: List<String> = emptyList()
)

