package com.browknow.launcher

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.browknow.launcher.platform.AptPackageManager
import com.browknow.launcher.platform.DesktopEnvironment
import com.browknow.launcher.platform.RfbVncClient
import com.browknow.launcher.platform.VncLaunchScriptBuilder
import com.browknow.launcher.platform.VncProfile
import com.browknow.launcher.platform.VncProfilesStore
import com.browknow.launcher.platform.VncResolutionHelper
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VncClientUnitTest {

    @Test
    fun codePointToKeySymHandlesAsciiLatin1AndUnicode() {
        assertEquals(RfbVncClient.KEY_RETURN, RfbVncClient.codePointToKeySym('\n'.code))
        assertEquals(RfbVncClient.KEY_RETURN, RfbVncClient.codePointToKeySym('\r'.code))
        assertEquals(RfbVncClient.KEY_TAB, RfbVncClient.codePointToKeySym('\t'.code))
        assertEquals(RfbVncClient.KEY_BACKSPACE, RfbVncClient.codePointToKeySym('\b'.code))
        assertEquals('A'.code, RfbVncClient.codePointToKeySym('A'.code))
        assertEquals('~'.code, RfbVncClient.codePointToKeySym('~'.code))
        // Spanish Latin-1 maps 1:1 to X11 keysyms
        assertEquals('ñ'.code, RfbVncClient.codePointToKeySym('ñ'.code))
        assertEquals('á'.code, RfbVncClient.codePointToKeySym('á'.code))
        assertEquals('¿'.code, RfbVncClient.codePointToKeySym('¿'.code))
        // Unicode > 0xFF uses 0x01000000 | codepoint
        assertEquals(0x010020AC, RfbVncClient.codePointToKeySym('€'.code))
        // Control chars outside mapped keys return 0
        assertEquals(0, RfbVncClient.codePointToKeySym(0x07))
    }

    @Test
    fun fKeySymMapsAndClampsBounds() {
        assertEquals(0xFFBE, RfbVncClient.fKeySym(1))
        assertEquals(0xFFC1, RfbVncClient.fKeySym(4))
        assertEquals(0xFFC9, RfbVncClient.fKeySym(12))
        assertEquals(0xFFBE, RfbVncClient.fKeySym(0))
        assertEquals(0xFFC9, RfbVncClient.fKeySym(99))
    }

    @Test
    fun isValidHostAndPortValidatesInputs() {
        assertTrue(RfbVncClient.isValidHostAndPort("127.0.0.1", 5901))
        assertTrue(RfbVncClient.isValidHostAndPort("my-box.local", 5900))
        assertTrue(RfbVncClient.isValidHostAndPort("192.168.1.42", 65535))
        assertFalse(RfbVncClient.isValidHostAndPort("", 5901))
        assertFalse(RfbVncClient.isValidHostAndPort("   ", 5901))
        assertFalse(RfbVncClient.isValidHostAndPort("127.0.0.1;ls", 5901))
        assertFalse(RfbVncClient.isValidHostAndPort("http://host", 5901))
        assertFalse(RfbVncClient.isValidHostAndPort("host name", 5901))
        assertFalse(RfbVncClient.isValidHostAndPort("127.0.0.1", 0))
        assertFalse(RfbVncClient.isValidHostAndPort("127.0.0.1", -1))
        assertFalse(RfbVncClient.isValidHostAndPort("127.0.0.1", 65536))
    }

    @Test
    fun reverseBitsMatchesExpectedMirror() {
        assertEquals(0x00.toByte(), RfbVncClient.reverseBits(0x00))
        assertEquals(0xFF.toByte(), RfbVncClient.reverseBits(0xFF))
        assertEquals(0x80.toByte(), RfbVncClient.reverseBits(0x01))
        assertEquals(0x01.toByte(), RfbVncClient.reverseBits(0x80))
        assertEquals(0b01001101.toByte(), RfbVncClient.reverseBits(0b10110010))
    }

    @Test
    fun encryptVncChallengeIsDeterministicAndSixteenBytes() {
        val challenge = ByteArray(16) { (it * 13 + 7).toByte() }
        val enc1 = RfbVncClient.encryptVncChallengeBytes(challenge, "secret12")
        val enc2 = RfbVncClient.encryptVncChallengeBytes(challenge, "secret12")
        val encOther = RfbVncClient.encryptVncChallengeBytes(challenge, "otherpwd")

        assertEquals(16, enc1.size)
        assertArrayEquals(enc1, enc2)
        assertNotEquals(enc1.toList(), encOther.toList())
    }

    @Test
    fun vncProfilesRoundTripFiltersInvalidEntriesAndNeverStoresPasswords() {
        val profiles = listOf(
            VncProfile("local_debian", "Debian Local :5901", "127.0.0.1", 5901, "1280x720", isLocal = true),
            VncProfile("lan_pc", "PC Oficina", "192.168.1.50", 5902, "1920x1080", isLocal = false)
        )
        val json = VncProfilesStore.toJson(profiles)
        assertFalse(json.contains("password", ignoreCase = true))

        val parsed = VncProfilesStore.parseJson(json)
        assertEquals(profiles, parsed)

        val corrupted = """
            [
              {"id":"ok","label":"Valid","host":"10.0.0.5","port":5900,"resolution":"1600x900","isLocal":false},
              {"id":"bad_host","label":"Bad","host":"bad;cmd","port":5901},
              {"id":"bad_port","label":"BadPort","host":"10.0.0.6","port":99999}
            ]
        """.trimIndent()
        val filtered = VncProfilesStore.parseJson(corrupted)
        assertEquals(1, filtered.size)
        assertEquals("10.0.0.5", filtered[0].host)
        assertEquals(5900, filtered[0].port)

        val ctx = ApplicationProvider.getApplicationContext<Context>()
        VncProfilesStore.save(ctx, profiles)
        assertEquals(profiles, VncProfilesStore.load(ctx))
    }

    @Test
    fun desktopEnvironmentsDefineInstallAndStartupCommands() {
        assertTrue(DesktopEnvironment.entries.size >= 4)
        DesktopEnvironment.entries.forEach { env ->
            assertTrue(env.aptPackages.contains("tigervnc-standalone-server"))
            assertTrue(env.checkBinary.startsWith("usr/bin/"))
            assertTrue(env.startupLine.isNotBlank())
        }
    }

    @Test
    fun dpkgLockDetectorRecognizesEnglishAndSpanishErrors() {
        assertTrue(AptPackageManager.isDpkgLockOrInterruptedLine("E: Could not get lock /var/lib/dpkg/lock-frontend. It is held by process 1234"))
        assertTrue(AptPackageManager.isDpkgLockOrInterruptedLine("E: Unable to lock the administration directory (/var/lib/dpkg/), is another process using it?"))
        assertTrue(AptPackageManager.isDpkgLockOrInterruptedLine("Waiting for cache lock: Could not get lock /var/lib/dpkg/lock-frontend"))
        assertTrue(AptPackageManager.isDpkgLockOrInterruptedLine("E: dpkg was interrupted, you must manually run 'dpkg --configure -a' to correct the problem."))
        assertTrue(AptPackageManager.isDpkgLockOrInterruptedLine("E: No se pudo bloquear el directorio de administración (/var/lib/dpkg/)"))
        assertTrue(AptPackageManager.isDpkgLockOrInterruptedLine("E: dpkg se interrumpió, debe ejecutar 'dpkg --configure -a' manualmente"))
        assertFalse(AptPackageManager.isDpkgLockOrInterruptedLine("Setting up fluxbox (1.3.7-1) ..."))
        assertFalse(AptPackageManager.isDpkgLockOrInterruptedLine("Unpacking tigervnc-standalone-server ..."))
        assertFalse(AptPackageManager.isDpkgLockOrInterruptedLine(""))
    }

    @Test
    fun dpkgRepairScriptCoversAllLockFilesAndFixFlags() {
        val script = AptPackageManager.buildDpkgLockCheckAndRepairScript(forceRepair = true)
        AptPackageManager.DPKG_LOCK_FILES.forEach { lock ->
            assertTrue("Missing lock file $lock", script.contains(lock))
        }
        assertTrue(script.contains("dpkg --configure -a"))
        assertTrue(script.contains("apt-get -o DPkg::Lock::Timeout=5 install -f -y"))
        assertTrue(script.contains("DPkg::Lock::Timeout \"5\""))
        assertFalse("Must never use pkill -f", script.contains("pkill -f"))
    }

    @Test
    fun vncLaunchScriptDetectsXtigervncCleansLocksAndAvoidsSelfKill() {
        assertEquals("1280x720", VncLaunchScriptBuilder.sanitizeResolution("bad;rm -rf /"))
        assertEquals("1600x900", VncLaunchScriptBuilder.sanitizeResolution("1600x900"))

        val script = VncLaunchScriptBuilder.buildStartScript(DesktopEnvironment.FLUXBOX, "1280x720")
        assertTrue(script.contains("Xtigervnc"))
        assertTrue(script.contains("Xvnc"))
        assertTrue(script.contains("pkill -x Xtigervnc"))
        assertFalse("Must never use pkill -f which kills its own shell", script.contains("pkill -f"))
        assertTrue(script.contains("rm -f /tmp/.X1-lock /tmp/.X11-unix/X1"))
        assertTrue(script.contains("-localhost yes"))
        assertTrue(script.contains("--I-KNOW-THIS-IS-INSECURE"))
        assertTrue(script.contains("wait \"\$XVNC_PID\""))

        val stop = VncLaunchScriptBuilder.buildStopCommand()
        assertFalse(stop.contains("pkill -f"))
        assertTrue(stop.contains("pkill -x Xtigervnc"))
    }

    @Test
    fun resolutionHelperPreservesOrientationAndEvenAlignment() {
        val portrait = VncResolutionHelper.computeDesktopResolution(1081, 2401, scaleFactor = 1f)
        assertEquals(1080 to 2400, portrait)
        assertEquals(0, portrait.first % 2)
        assertEquals(0, portrait.second % 2)

        val landscape = VncResolutionHelper.computeDesktopResolution(2400, 1080, scaleFactor = 1f)
        assertEquals(2400 to 1080, landscape)

        val scaled = VncResolutionHelper.computeDesktopResolution(1080, 2400, scaleFactor = 0.75f)
        assertEquals(810 to 1800, scaled)

        assertTrue(VncResolutionHelper.shouldResize(1080, 2400, 2400, 1080))
        assertFalse(VncResolutionHelper.shouldResize(1080, 2400, 1088, 2392))
        assertFalse(VncResolutionHelper.shouldResize(0, 0, 1080, 2400))

        val resizeCmd = VncLaunchScriptBuilder.buildResizeCommand(2400, 1080)
        assertTrue(resizeCmd.contains("xrandr"))
        assertTrue(resizeCmd.contains("2400x1080"))
        assertTrue(resizeCmd.contains("DISPLAY=:1"))
    }
}
