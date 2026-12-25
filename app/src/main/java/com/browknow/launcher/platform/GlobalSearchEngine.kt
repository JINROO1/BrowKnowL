package com.browknow.launcher.platform

import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.DebianPkg

enum class GlobalSearchKind(val badge: String) {
    ANDROID_APP("Android"),
    INTERNAL_APP("BrowKnow"),
    LINUX_PKG("Debian"),
    VNC_PROFILE("VNC"),
    SHORTCUT("Atajo"),
    SNIPPET("Comando"),
    HOME_PAGE("Página")
}

data class GlobalSearchItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: GlobalSearchKind,
    val target: String
)

/**
 * Pure, instant unified search engine across Android apps, internal launcher apps,
 * installed Debian packages, VNC profiles, Linux shortcuts, terminal snippets, and Home pages.
 */
object GlobalSearchEngine {
    fun search(
        query: String,
        deviceApps: List<InstalledAndroidApp>,
        hiddenDeviceApps: Set<String>,
        hiddenInternalApps: Set<AppId>,
        packages: List<DebianPkg>,
        vncProfiles: List<VncProfile>,
        shortcuts: List<LinuxShortcut>,
        snippets: List<TerminalSnippet>,
        pages: List<HomePage>,
        limit: Int = 40
    ): List<GlobalSearchItem> {
        val q = query.trim().lowercase()
        val results = mutableListOf<GlobalSearchItem>()

        fun matches(vararg fields: String): Boolean {
            if (q.isEmpty()) return true
            return fields.any { it.lowercase().contains(q) }
        }

        AppId.entries
            .filterNot { it in hiddenInternalApps }
            .filter { matches(it.title, it.shortTitle, it.description) }
            .forEach { app ->
                results += GlobalSearchItem(
                    id = "int_${app.name}",
                    title = app.title,
                    subtitle = app.description,
                    kind = GlobalSearchKind.INTERNAL_APP,
                    target = app.name
                )
            }

        deviceApps
            .filterNot { it.packageName in hiddenDeviceApps }
            .filter { matches(it.label, it.packageName) }
            .take(if (q.isEmpty()) 8 else 24)
            .forEach { app ->
                results += GlobalSearchItem(
                    id = "dev_${app.packageName}",
                    title = app.label,
                    subtitle = app.packageName,
                    kind = GlobalSearchKind.ANDROID_APP,
                    target = app.packageName
                )
            }

        vncProfiles
            .filter { matches(it.label, it.host, it.port.toString()) }
            .forEach { prof ->
                results += GlobalSearchItem(
                    id = "vnc_${prof.id}",
                    title = prof.label,
                    subtitle = "${prof.host}:${prof.port} · ${prof.resolution}",
                    kind = GlobalSearchKind.VNC_PROFILE,
                    target = prof.id
                )
            }

        shortcuts
            .filter { matches(it.label, it.target) }
            .forEach { sc ->
                results += GlobalSearchItem(
                    id = "sc_${sc.id}",
                    title = sc.label,
                    subtitle = "${sc.kind.label} · ${sc.target}",
                    kind = GlobalSearchKind.SHORTCUT,
                    target = sc.id
                )
            }

        snippets
            .filter { matches(it.label, it.command) }
            .forEach { sn ->
                results += GlobalSearchItem(
                    id = "sn_${sn.id}",
                    title = sn.label,
                    subtitle = sn.command,
                    kind = GlobalSearchKind.SNIPPET,
                    target = sn.command
                )
            }

        packages
            .filter { it.installed || q.isNotEmpty() }
            .filter { matches(it.name, it.desc, it.cat) }
            .take(if (q.isEmpty()) 4 else 14)
            .forEach { pkg ->
                results += GlobalSearchItem(
                    id = "pkg_${pkg.name}",
                    title = pkg.name,
                    subtitle = "${if (pkg.installed) "Instalado" else "Disponible"} · ${pkg.desc}",
                    kind = GlobalSearchKind.LINUX_PKG,
                    target = pkg.name
                )
            }

        pages
            .filter { matches(it.title, it.id) }
            .forEach { page ->
                results += GlobalSearchItem(
                    id = "pg_${page.id}",
                    title = page.title,
                    subtitle = "Ir a pantalla del inicio",
                    kind = GlobalSearchKind.HOME_PAGE,
                    target = page.id
                )
            }

        return results.sortedBy { item ->
            val t = item.title.lowercase()
            when {
                q.isNotEmpty() && t == q -> 0
                q.isNotEmpty() && t.startsWith(q) -> 1
                else -> 2 + item.kind.ordinal
            }
        }.take(limit)
    }
}
