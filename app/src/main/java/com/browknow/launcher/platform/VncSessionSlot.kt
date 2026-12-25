package com.browknow.launcher.platform

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

/**
 * Represents a live VNC session slot so the user can keep up to 3 desktops
 * open simultaneously and switch between them without disconnecting.
 */
@Immutable
data class VncSessionSlot(
    val id: String,
    val label: String,
    val host: String,
    val port: Int,
    val client: RfbVncClient,
    val connected: Boolean = false,
    val frameBitmap: ImageBitmap? = null,
    val stats: VncSessionStats = VncSessionStats(width = 1280, height = 720),
    val lastRemoteClip: String = "",
    val statusMsg: String = "Desconectado"
)
