package com.browknow.launcher.bridge

object ComplianceEngine {
    /**
     * Evaluates live compliance for API 34 / 35 / 36 based on DeviceCaps (§4.4).
     */
    fun evaluate(api: ApiLevel, caps: DeviceCaps, priv: PrivilegeState): List<ComplianceRow> {
        val is35Plus = api.code >= 35
        val is36 = api.code == 36

        val edgeState = CheckState.PASS
        val resizeState = CheckState.PASS
        val backState = CheckState.PASS
        val page16kState = when {
            caps.pageSize == 16384 && !caps.libsAligned16k -> CheckState.FAIL
            is36 && !caps.libsAligned16k -> CheckState.FAIL
            is35Plus && !caps.libsAligned16k -> CheckState.WARN
            caps.pageSize == 16384 -> CheckState.PASS
            else -> CheckState.PASS
        }
        val fgsState = if (is36) CheckState.WARN else CheckState.PASS
        val wxState = if (caps.execFromDataAllowed) CheckState.PASS else CheckState.FAIL
        val advProtState = if (caps.advancedProtection) CheckState.WARN else CheckState.PASS
        val usernsState = when {
            priv.uid == 0 -> CheckState.PASS
            caps.userns -> CheckState.WARN
            else -> CheckState.WARN
        }
        val notifProgressState = if (is36) CheckState.PASS else CheckState.PASS

        return listOf(
            ComplianceRow(
                id = "edge_to_edge",
                title = "Edge-to-edge e insets manuales",
                apiNote = when (api) {
                    ApiLevel.API_34 -> "Opcional en API 34"
                    ApiLevel.API_35 -> "Obligatorio en target 35"
                    ApiLevel.API_36 -> "Sin opt-out en API 36"
                },
                state = edgeState,
                detail = "enableEdgeToEdge() activo; barras transparentes y padding seguro en status, dock, cutout e IME.",
                actionHint = "Mantener insets derivados de WindowInsets."
            ),
            ComplianceRow(
                id = "no_fixed_orientation",
                title = "Sin orientación fija ni aspect ratio",
                apiNote = if (is36) "Ignorado en ≥ 600 dp" else "Respetado si se declara",
                state = resizeState,
                detail = "Sin screenOrientation ni maxAspectRatio en AndroidManifest.xml.",
                actionHint = "Layout 100 % fluido por BoxWithConstraints."
            ),
            ComplianceRow(
                id = "resizability",
                title = "Multi-ventana y redimensionamiento",
                apiNote = "resizeableActivity=true",
                state = CheckState.PASS,
                detail = "Soporta split horizontal/vertical, freeform, plegables y modo escritorio.",
                actionHint = "Probar con presets 1:1, 16:10 y Free."
            ),
            ComplianceRow(
                id = "predictive_back",
                title = "Predictive Back (OnBackInvoked)",
                apiNote = if (is36) "onBackPressed desactivado" else "Opt-in / recomendado",
                state = backState,
                detail = "android:enableOnBackInvokedCallback=true y BackHandler activo en cada capa y subpantalla.",
                actionHint = "Gesto de borde devuelve al paso anterior."
            ),
            ComplianceRow(
                id = "fgs_special_use",
                title = "Foreground Service specialUse",
                apiNote = if (is36) "Cuotas más estrictas" else "Tipo obligatorio",
                state = fgsState,
                detail = if (is36) "API 36 aplica cuotas estrictas: usar specialUse con PROPERTY_SPECIAL_USE_FGS_SUBTYPE justificado y arranque tras desbloqueo."
                else "Declarar tipo explícito y llamar startForeground en < 10 s.",
                actionHint = "No usar alarmas exactas para keepalive."
            ),
            ComplianceRow(
                id = "receivers_exported",
                title = "Receivers dinámicos explícitos",
                apiNote = "RECEIVER_EXPORTED/NOT_EXPORTED",
                state = CheckState.PASS,
                detail = "Todo registerReceiver futuro debe especificar flag explícito.",
                actionHint = "Preferir NOT_EXPORTED para buses internos."
            ),
            ComplianceRow(
                id = "pending_intent",
                title = "PendingIntent inmutable",
                apiNote = if (is36) "Redirección endurecida" else "FLAG_IMMUTABLE",
                state = CheckState.PASS,
                detail = "Intents explícitos e inmutables; sin implicit intents a componentes propios.",
                actionHint = "Validar getIntent() al recibir acciones."
            ),
            ComplianceRow(
                id = "media_projection",
                title = "Consentimiento de captura por sesión",
                apiNote = "MediaProjection 14–16",
                state = CheckState.PASS,
                detail = "La captura de pantalla siempre solicita consentimiento nuevo por sesión y no reutiliza tokens.",
                actionHint = "Registrar Callback.onStop para limpiar."
            ),
            ComplianceRow(
                id = "notification_progress",
                title = "Progreso de notificación / Live Updates",
                apiNote = if (is36) "Notification.ProgressStyle" else "Fallback setProgress",
                state = notifProgressState,
                detail = if (is36) "Descargas y montaje de rootfs usan ProgressStyle con degradación limpia."
                else "Usa Notification.Builder.setProgress estándar.",
                actionHint = "Solicitar POST_NOTIFICATIONS en contexto."
            ),
            ComplianceRow(
                id = "pages_16kb",
                title = "Alineación de páginas de 16 KB",
                apiNote = "pageSize=${caps.pageSize / 1024} KB · ${if (caps.libsAligned16k) "alineado" else "NO alineado"}",
                state = page16kState,
                detail = when (page16kState) {
                    CheckState.FAIL -> "Riesgo crítico: binarios .so sin alineación de 16 KB en entorno ${caps.pageSize / 1024} KB / API ${api.code}."
                    CheckState.WARN -> "Advertencia: conviene recompilar con NDK r27+ y -Wl,-z,max-page-size=16384."
                    CheckState.PASS -> "Librerías nativas alineadas para dispositivos de 4 KB y 16 KB."
                },
                actionHint = "Enlazar Rust/C con -Wl,-z,max-page-size=16384."
            ),
            ComplianceRow(
                id = "wx_selinux",
                title = "Ejecución nativa W^X / SELinux",
                apiNote = "SELinux: ${caps.selinux.label}",
                state = wxState,
                detail = if (caps.execFromDataAllowed) "Mitigación activa: binarios en nativeLibraryDir (lib*.so); rootfs solo datos."
                else "SELinux deniega execute_no_trans sobre app_data_file. La migración a chroot fallará hasta reempaquetar como lib*.so.",
                actionHint = "Usar extractNativeLibs=true y nativeLibraryDir."
            ),
            ComplianceRow(
                id = "media_privacy",
                title = "Privacidad de medios y almacenamiento",
                apiNote = "Photo Picker / SAF",
                state = CheckState.PASS,
                detail = "Sin permisos amplios de almacenamiento (READ_MEDIA_IMAGES/MANAGE_EXTERNAL_STORAGE). Compatible con Creator Program.",
                actionHint = "Rootfs en getNoBackupFilesDir()."
            ),
            ComplianceRow(
                id = "degradation",
                title = "Degradación segura y Advanced Protection",
                apiNote = if (caps.advancedProtection) "Protección activa" else "Estándar",
                state = advProtState,
                detail = if (caps.advancedProtection) "Advanced Protection bloquea sideloading/depuración USB; el launcher degrada a proot con aviso."
                else if (usernsState == CheckState.WARN) "Sin root, la vía userns es experimental y depende del kernel."
                else "Privilegios verificados con reversión automática a proot.",
                actionHint = "Mantener reversión automática habilitada."
            )
        )
    }

    fun exportJson(api: ApiLevel, caps: DeviceCaps, priv: PrivilegeState, rows: List<ComplianceRow>): String {
        val items = rows.joinToString(",\n") { row ->
            """    {
      "id": "${row.id}",
      "title": "${row.title}",
      "state": "${row.state.label}",
      "apiNote": "${row.apiNote}",
      "detail": "${row.detail.replace("\"", "\\\"")}",
      "action": "${row.actionHint.replace("\"", "\\\"")}"
    }"""
        }
        return """{
  "app": "BrowKnow Launcher",
  "mode": "SIMULATION",
  "apiLevel": ${api.code},
  "androidName": "${api.androidName}",
  "privilegeTier": "${priv.tier.name}",
  "uid": ${priv.uid},
  "engineLabel": "${priv.engineLabel.text}",
  "pageSize": ${caps.pageSize},
  "libsAligned16k": ${caps.libsAligned16k},
  "execFromDataAllowed": ${caps.execFromDataAllowed},
  "advancedProtection": ${caps.advancedProtection},
  "checks": [
$items
  ]
}"""
    }
}
