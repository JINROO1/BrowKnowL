package com.browknow.launcher

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.platform.BrowKnowQuickWidgetProvider
import com.browknow.launcher.platform.IconShapeStyle
import com.browknow.launcher.platform.LauncherExpansionStore
import com.browknow.launcher.platform.LauncherProStore
import com.browknow.launcher.platform.PerformanceProfile
import com.browknow.launcher.platform.QrCodeMatrix
import com.browknow.launcher.platform.SshKeyManager
import com.browknow.launcher.platform.TerminalColorTheme
import com.browknow.launcher.platform.WorkspaceManager
import com.browknow.launcher.platform.WorkspaceProfile
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HighImpactFeaturesUnitTest {

    @Test
    fun qrCodeMatrixEncodesVersionsDeterministicallyWithFinderPatterns() {
        val shortUrl = "http://10.0.0.2:8888/"
        val v2 = QrCodeMatrix.encode(shortUrl)
        assertNotNull(v2)
        val m = v2!!
        assertEquals(25, m.size)
        assertTrue(m.all { it.size == m.size })

        // Verify top-left, top-right, bottom-left finder pattern dark corners
        assertTrue(m[0][0])
        assertTrue(m[0][6])
        assertTrue(m[6][0])
        assertTrue(m[3][3])
        assertTrue(m[0][m.size - 1])
        assertTrue(m[0][m.size - 7])
        assertTrue(m[m.size - 1][0])
        assertTrue(m[m.size - 7][0])

        // Deterministic output
        val repeat = QrCodeMatrix.encode(shortUrl)!!
        for (y in m.indices) assertArrayEquals(m[y], repeat[y])

        // Version 1 for tiny text
        val v1 = QrCodeMatrix.encode("HI")
        assertNotNull(v1)
        assertEquals(21, v1!!.size)

        // Version 3 for longer text
        val v3 = QrCodeMatrix.encode("http://192.168.100.250:8888/documents/project/")
        assertNotNull(v3)
        assertEquals(29, v3!!.size)

        // Oversized payload rejected gracefully
        assertNull(QrCodeMatrix.encode("x".repeat(200)))
    }

    @Test
    fun workspaceManagerAppliesPresetsAndRoundTripsCustomJson() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val presets = WorkspaceManager.defaultPresets()
        assertTrue(presets.size >= 3)

        val desktopWs = presets.first { it.id == "ws_desktop" }
        WorkspaceManager.applyWorkspace(ctx, desktopWs)
        assertEquals("ws_desktop", WorkspaceManager.loadActiveId(ctx))
        assertEquals(IconShapeStyle.CIRCLE, LauncherProStore.loadIconShape(ctx))
        assertEquals(6, LauncherProStore.loadDockMaxIcons(ctx))
        assertEquals(TerminalColorTheme.NORD, LauncherProStore.loadTerminalTheme(ctx))
        assertEquals(PerformanceProfile.PERFORMANCE, LauncherExpansionStore.loadPerformanceProfile(ctx))
        assertTrue(LauncherExpansionStore.loadLinuxAudioEnabled(ctx))

        // Custom JSON round-trip + bounds coercion
        val custom = listOf(
            WorkspaceProfile(
                id = "ws_custom_1",
                name = "Viaje",
                iconShape = IconShapeStyle.TEARDROP,
                dockMaxIcons = 99,
                gridColumns = 1,
                terminalTheme = TerminalColorTheme.MATRIX,
                performanceProfile = PerformanceProfile.ECO,
                linuxAudioEnabled = false
            )
        )
        val parsed = WorkspaceManager.parseJson(WorkspaceManager.toJson(custom))
        assertEquals(1, parsed.size)
        assertEquals("Viaje", parsed[0].name)
        assertEquals(6, parsed[0].dockMaxIcons) // coerced max
        assertEquals(3, parsed[0].gridColumns) // coerced min
        assertEquals(IconShapeStyle.TEARDROP, parsed[0].iconShape)
        assertEquals(TerminalColorTheme.MATRIX, parsed[0].terminalTheme)
    }

    @Test
    fun sshKeyManagerGeneratesValidPublicKeyAndDeletesCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        SshKeyManager.deleteKeyPair(ctx)
        assertNull(SshKeyManager.loadPublicKeyInfo(ctx))

        val generated = SshKeyManager.generateKeyPair(ctx, "test@browknow").getOrThrow()
        assertTrue(generated.algorithm == "ssh-ed25519" || generated.algorithm == "ssh-rsa")
        assertTrue(generated.publicKeyLine.startsWith(generated.algorithm + " "))
        assertTrue(generated.publicKeyLine.endsWith("test@browknow"))
        assertTrue(generated.fingerprintSha256.startsWith("SHA256:"))
        assertFalse(generated.publicKeyLine.contains("PRIVATE KEY"))

        val reloaded = SshKeyManager.loadPublicKeyInfo(ctx)
        assertNotNull(reloaded)
        assertEquals(generated.fingerprintSha256, reloaded!!.fingerprintSha256)

        SshKeyManager.deleteKeyPair(ctx)
        assertNull(SshKeyManager.loadPublicKeyInfo(ctx))
    }

    @Test
    fun widgetDeepLinkRequestAndConsumeFlowWorks() {
        assertEquals("com.browknow.launcher.EXTRA_OPEN_APP", BrowKnowQuickWidgetProvider.EXTRA_OPEN_APP)
        LauncherExpansionStore.requestOpenApp(AppId.TERMINAL)
        assertEquals(AppId.TERMINAL, LauncherExpansionStore.consumeRequestedOpenApp())
        assertNull(LauncherExpansionStore.consumeRequestedOpenApp())
    }
}
