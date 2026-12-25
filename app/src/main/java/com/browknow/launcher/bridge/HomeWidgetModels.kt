package com.browknow.launcher.bridge

import androidx.compose.runtime.Immutable

enum class HomeWidgetType(
    val title: String,
    val description: String,
    val defaultHalf: Boolean = false
) {
    CLOCK_SEARCH("Reloj y búsqueda", "Hora grande, fecha, API y barra ⌘K"),
    CORE_ENGINE("Núcleo dual", "Anillo de privilegio, motor y botón Iniciar/Detener"),
    STORAGE("Almacenamiento", "Uso real del dispositivo / rootfs", defaultHalf = true),
    BRIDGE_API("Puente y kernel", "API, pageSize 4K/16K y estado W^X", defaultHalf = true),
    QUICK_TOGGLES("Controles rápidos", "Wi-Fi, Bluetooth, Linterna, DND y Ajustes"),
    BATTERY_RAM("Batería y RAM", "Porcentaje real, carga y memoria usada"),
    REAL_NOTIFS("Avisos del teléfono", "Notificaciones reales vía NotificationListener"),
    WALLPAPER_CARD("Fondo rápido", "Cambiar o aplicar fondo del sistema en un toque")
}

@Immutable
data class HomeWidgetConfig(
    val id: String,
    val type: HomeWidgetType,
    val enabled: Boolean = true,
    val halfWidth: Boolean = type.defaultHalf,
    val pageId: String = "page_0"
)

object DefaultWidgets {
    fun list(): List<HomeWidgetConfig> = listOf(
        HomeWidgetConfig("w_clock", HomeWidgetType.CLOCK_SEARCH, enabled = true, halfWidth = false),
        HomeWidgetConfig("w_core", HomeWidgetType.CORE_ENGINE, enabled = true, halfWidth = false),
        HomeWidgetConfig("w_storage", HomeWidgetType.STORAGE, enabled = true, halfWidth = true),
        HomeWidgetConfig("w_bridge", HomeWidgetType.BRIDGE_API, enabled = true, halfWidth = true),
        HomeWidgetConfig("w_quick", HomeWidgetType.QUICK_TOGGLES, enabled = false, halfWidth = false),
        HomeWidgetConfig("w_battery", HomeWidgetType.BATTERY_RAM, enabled = false, halfWidth = false),
        HomeWidgetConfig("w_notifs", HomeWidgetType.REAL_NOTIFS, enabled = false, halfWidth = false),
        HomeWidgetConfig("w_wall", HomeWidgetType.WALLPAPER_CARD, enabled = false, halfWidth = false)
    )
}
