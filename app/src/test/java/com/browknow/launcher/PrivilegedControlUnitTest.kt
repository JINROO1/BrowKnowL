package com.browknow.launcher

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.browknow.launcher.platform.PrivilegedDeviceController
import com.browknow.launcher.platform.PrivilegedProfileSnapshot
import com.browknow.launcher.platform.PrivilegedProfilesStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrivilegedControlUnitTest {

    @Test
    fun validatorsRejectInjectionAndAcceptValidInputs() {
        assertTrue(PrivilegedDeviceController.isValidPackageName("com.example.myapp"))
        assertFalse(PrivilegedDeviceController.isValidPackageName("com.bad; rm -rf /"))
        assertFalse(PrivilegedDeviceController.isValidPackageName("badpkg"))

        assertTrue(PrivilegedDeviceController.isValidDnsHostname("dns.adguard-dns.com"))
        assertTrue(PrivilegedDeviceController.isValidDnsHostname("1dot1dot1dot1.cloudflare-dns.com"))
        assertFalse(PrivilegedDeviceController.isValidDnsHostname("dns.com; reboot"))
        assertFalse(PrivilegedDeviceController.isValidDnsHostname("not a host"))

        assertTrue(PrivilegedDeviceController.isValidModuleId("browknow_systemui_rro"))
        assertFalse(PrivilegedDeviceController.isValidModuleId("../etc"))
        assertFalse(PrivilegedDeviceController.isValidModuleId("mod;id"))

        assertTrue(PrivilegedDeviceController.isValidPermissionName("android.permission.WRITE_SECURE_SETTINGS"))
        assertFalse(PrivilegedDeviceController.isValidPermissionName("WRITE_SECURE_SETTINGS;id"))
    }

    @Test
    fun immersivePolicyAndBatteryDumpParserWorkCorrectly() {
        assertEquals("", PrivilegedDeviceController.buildImmersivePolicy("none"))
        assertEquals("immersive.status=*", PrivilegedDeviceController.buildImmersivePolicy("status"))
        assertEquals("immersive.navigation=*", PrivilegedDeviceController.buildImmersivePolicy("navigation"))
        assertEquals("immersive.full=*", PrivilegedDeviceController.buildImmersivePolicy("full"))

        val dump = """
            Current Battery Service state:
              AC powered: true
              USB powered: false
              Wireless powered: false
              status: 2
              health: 2
              level: 84
              voltage: 4210
              temperature: 335
              technology: Li-poly
        """.trimIndent()
        val info = PrivilegedDeviceController.parseBatteryDump(dump)
        assertEquals(84, info.level)
        assertEquals("Cargando", info.status)
        assertEquals("Buena", info.health)
        assertEquals("Cargador AC", info.powered)
        assertEquals(33.5f, info.temperatureC, 0.01f)
        assertEquals(4210, info.voltageMv)
        assertEquals("Li-poly", info.technology)
    }

    @Test
    fun modulePropParserExtractsMetadataSafely() {
        val prop = """
            # comment line
            id=browknow_rro
            name=BrowKnow SystemUI RRO
            version=v1.2
            author=BrowKnow
            description=Overlay visual para SystemUI
        """.trimIndent()
        val mod = PrivilegedDeviceController.parseModuleProp("browknow_rro", prop, enabled = true)
        assertEquals("BrowKnow SystemUI RRO", mod.name)
        assertEquals("v1.2", mod.version)
        assertEquals("BrowKnow", mod.author)
        assertEquals("Overlay visual para SystemUI", mod.description)
        assertTrue(mod.enabled)
    }

    @Test
    fun privilegedProfilesStoreRoundTripsAndCoercesInvalidValues() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val presets = PrivilegedProfilesStore.defaultPresets()
        assertTrue(presets.size >= 4)

        val custom = listOf(
            PrivilegedProfileSnapshot(
                id = "priv_custom_test",
                name = "Test",
                description = "Bounds check",
                animationScale = 9.0f,
                fontScale = 0.2f,
                refreshRateHz = 240,
                displayDpi = 100,
                immersiveMode = "invalid_mode",
                dnsMode = "hostname",
                dnsHostname = "bad;host"
            )
        )
        val parsed = PrivilegedProfilesStore.parseJson(PrivilegedProfilesStore.toJson(custom))
        assertEquals(1, parsed.size)
        val p = parsed[0]
        assertEquals(2.0f, p.animationScale, 0.01f)
        assertEquals(0.8f, p.fontScale, 0.01f)
        assertEquals(144, p.refreshRateHz)
        assertEquals(280, p.displayDpi)
        assertEquals("none", p.immersiveMode)
        assertEquals("opportunistic", p.dnsMode)
        assertEquals("", p.dnsHostname)

        PrivilegedProfilesStore.saveCustom(ctx, listOf(p))
        assertTrue(PrivilegedProfilesStore.loadAll(ctx).any { it.id == "priv_custom_test" })
        PrivilegedProfilesStore.saveCustom(ctx, emptyList())
    }
}
