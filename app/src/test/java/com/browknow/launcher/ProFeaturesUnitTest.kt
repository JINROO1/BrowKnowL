package com.browknow.launcher

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.browknow.launcher.platform.DesktopEnvironment
import com.browknow.launcher.platform.IconShapeStyle
import com.browknow.launcher.platform.LauncherProStore
import com.browknow.launcher.platform.LocalNetworkTools
import com.browknow.launcher.platform.RfbVncClient
import com.browknow.launcher.platform.SshTunnelProfile
import com.browknow.launcher.platform.StartupScript
import com.browknow.launcher.platform.StartupScriptTrigger
import com.browknow.launcher.platform.TerminalAutocomplete
import com.browknow.launcher.platform.TerminalColorTheme
import com.browknow.launcher.platform.TerminalSnippet
import com.browknow.launcher.platform.VncLaunchScriptBuilder
import com.browknow.launcher.platform.VncMacro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProFeaturesUnitTest {

    @Test
    fun proStorePersistsCustomizationMacrosScriptsAndTunnels() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()

        LauncherProStore.saveIconShape(ctx, IconShapeStyle.TEARDROP)
        LauncherProStore.saveDockMaxIcons(ctx, 6)
        LauncherProStore.saveTerminalTheme(ctx, TerminalColorTheme.DRACULA)
        LauncherProStore.saveVncSensitivity(ctx, 2.1f)
        LauncherProStore.appendTerminalHistory(ctx, "apt-get update")
        LauncherProStore.appendTerminalHistory(ctx, "ls -la")
        LauncherProStore.appendTerminalHistory(ctx, "apt-get update") // deduped & moved to end

        val macros = listOf(VncMacro("m1", "Ctrl+W", listOf(RfbVncClient.KEY_CTRL_L), 'w'.code))
        val scripts = listOf(StartupScript("s1", "Start SSH", "service ssh start", StartupScriptTrigger.ON_DESKTOP_START, true))
        val tunnels = listOf(SshTunnelProfile("t1", "Lab Web", "pi", "192.168.1.50", 22, 8080, "127.0.0.1", 80))

        LauncherProStore.saveVncMacros(ctx, macros)
        LauncherProStore.saveStartupScripts(ctx, scripts)
        LauncherProStore.saveSshTunnels(ctx, tunnels)
        LauncherProStore.saveHomeAppOrder(ctx, listOf("SETTINGS", "TERMINAL", "DESKTOP"))
        LauncherProStore.saveDockAppOrder(ctx, listOf("DESKTOP", "TERMINAL"))

        assertEquals(IconShapeStyle.TEARDROP, LauncherProStore.loadIconShape(ctx))
        assertEquals(6, LauncherProStore.loadDockMaxIcons(ctx))
        assertEquals(TerminalColorTheme.DRACULA, LauncherProStore.loadTerminalTheme(ctx))
        assertEquals(2.1f, LauncherProStore.loadVncSensitivity(ctx), 0.01f)
        assertEquals(listOf("ls -la", "apt-get update"), LauncherProStore.loadTerminalHistory(ctx))
        assertEquals(macros, LauncherProStore.loadVncMacros(ctx))
        assertEquals(scripts, LauncherProStore.loadStartupScripts(ctx))
        assertEquals(tunnels, LauncherProStore.loadSshTunnels(ctx))
        assertEquals(listOf("SETTINGS", "TERMINAL", "DESKTOP"), LauncherProStore.loadHomeAppOrder(ctx))
        assertEquals(listOf("DESKTOP", "TERMINAL"), LauncherProStore.loadDockAppOrder(ctx))

        // Verify order helpers
        val reordered = LauncherProStore.applySavedOrder(listOf("A", "TERMINAL", "SETTINGS", "DESKTOP"), listOf("SETTINGS", "TERMINAL")) { it }
        assertEquals("SETTINGS", reordered[0])
        assertEquals("TERMINAL", reordered[1])
        assertEquals(listOf("B", "A", "C"), LauncherProStore.moveItem(listOf("A", "B", "C"), 0, 1))
    }

    @Test
    fun sshTunnelBuildsSafeCommandWithoutPasswords() {
        val t = SshTunnelProfile("1", "Dev", "ubuntu", "example.org", sshPort = 2222, localPort = 9000, remoteHost = "127.0.0.1", remotePort = 3000)
        assertEquals("ssh -N -L 9000:127.0.0.1:3000 -p 2222 ubuntu@example.org", t.buildSshCommand())
        val json = LauncherProStore.sshTunnelsToJson(listOf(t))
        assertFalse(json.contains("password"))
    }

    @Test
    fun terminalAutocompletePrefersPrefixMatchesFromHistoryAndSnippets() {
        val history = listOf("grep foo bar", "apt-get upgrade", "apt-get update")
        val snippets = listOf(TerminalSnippet("1", "Cache", "apt-cache search x"))
        val sug = TerminalAutocomplete.suggest("apt", history, snippets)
        assertEquals(listOf("apt-get update", "apt-get upgrade", "apt-cache search x"), sug)
        assertTrue(TerminalAutocomplete.suggest("", history, snippets).isEmpty())
    }

    @Test
    fun procNetTcpParserFindsListeningPortsAndDecodesLoopbackIp() {
        val sample = """
              sl  local_address rem_address   st tx_queue rx_queue tr tm->when retrnsmt   uid  timeout inode
               0: 0100007F:170D 00000000:0000 0A 00000000:00000000 00:00000000 00000000  1000        0 12345
               1: 00000000:0016 00000000:0000 0A 00000000:00000000 00:00000000 00000000     0        0 12346
               2: 0100007F:9999 0100007F:170D 01 00000000:00000000 00:00000000 00000000  1000        0 12347
        """.trimIndent()
        val parsed = LocalNetworkTools.parseProcNetTcp(sample)
        assertEquals(2, parsed.size)
        assertEquals(22, parsed[0].port)
        assertEquals("SSH", parsed[0].label)
        assertEquals("0.0.0.0", parsed[0].address)
        assertEquals(5901, parsed[1].port)
        assertEquals("VNC :1", parsed[1].label)
        assertEquals("127.0.0.1", parsed[1].address)
    }

    @Test
    fun httpServerPathResolutionBlocksDirectoryTraversal() {
        val root = createTempDirectory("bk_share_test").toFile()
        try {
            val safeFile = File(root, "hello.txt").apply { writeText("ok") }
            val resolved = LocalNetworkTools.resolveSafePath(root, "/hello.txt")
            assertNotNull(resolved)
            assertEquals(safeFile.canonicalPath, resolved!!.canonicalPath)

            assertNull(LocalNetworkTools.resolveSafePath(root, "/../../etc/passwd"))
            assertNull(LocalNetworkTools.resolveSafePath(root, "/%2e%2e/%2e%2e/etc/passwd"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun vncStartScriptInjectsEnabledStartupScripts() {
        val script = VncLaunchScriptBuilder.buildStartScript(
            env = DesktopEnvironment.FLUXBOX,
            resolution = "1280x720",
            startupScripts = listOf("xterm -e htop", "echo ready")
        )
        assertTrue(script.contains("( xterm -e htop ) >/tmp/startup_script.log 2>&1 &"))
        assertTrue(script.contains("( echo ready ) >/tmp/startup_script.log 2>&1 &"))
    }
}
