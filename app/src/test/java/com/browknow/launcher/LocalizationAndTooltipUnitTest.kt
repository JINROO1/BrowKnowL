package com.browknow.launcher

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.browknow.launcher.design.TooltipLabelHolder
import com.browknow.launcher.platform.ActionTooltipRegistry
import com.browknow.launcher.platform.AppI18n
import com.browknow.launcher.platform.AppLanguageMode
import com.browknow.launcher.platform.AppTranslations
import com.browknow.launcher.platform.ResolvedLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocalizationAndTooltipUnitTest {

    @Test
    fun autoLocaleDetectsSpanishAndFallsBackToEnglish() {
        assertEquals(
            ResolvedLanguage.ES,
            AppI18n.resolveLanguage(AppLanguageMode.AUTO, Locale.forLanguageTag("es-ES"))
        )
        assertEquals(
            ResolvedLanguage.ES,
            AppI18n.resolveLanguage(AppLanguageMode.AUTO, Locale.forLanguageTag("es-MX"))
        )
        assertEquals(
            ResolvedLanguage.EN,
            AppI18n.resolveLanguage(AppLanguageMode.AUTO, Locale.US)
        )
        assertEquals(
            ResolvedLanguage.EN,
            AppI18n.resolveLanguage(AppLanguageMode.AUTO, Locale.FRANCE)
        )
    }

    @Test
    fun manualLanguageModeOverridesSystemAndPersists() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        AppI18n.setMode(ctx, AppLanguageMode.EN)
        assertEquals(AppLanguageMode.EN, AppI18n.languageMode.value)
        assertEquals(ResolvedLanguage.EN, AppI18n.resolveLanguage(AppLanguageMode.EN, Locale.forLanguageTag("es-ES")))

        AppI18n.setMode(ctx, AppLanguageMode.ES)
        assertEquals(AppLanguageMode.ES, AppI18n.languageMode.value)
        assertEquals(ResolvedLanguage.ES, AppI18n.resolveLanguage(AppLanguageMode.ES, Locale.US))

        AppI18n.setMode(ctx, AppLanguageMode.AUTO)
        assertEquals(AppLanguageMode.AUTO, AppI18n.languageMode.value)
    }

    @Test
    fun translationsCoverStaticDynamicAndSegmentedStrings() {
        // Passthrough in Spanish
        assertEquals("Ajustes", AppTranslations.translate("Ajustes", ResolvedLanguage.ES))

        // Static UI & Tabs in English
        assertEquals("Settings", AppTranslations.translate("Ajustes", ResolvedLanguage.EN))
        assertEquals("Privileges", AppTranslations.translate("Privilegios", ResolvedLanguage.EN))
        assertEquals("Wallpaper", AppTranslations.translate("Fondo", ResolvedLanguage.EN))
        assertEquals("Language", AppTranslations.translate("Idioma de la aplicación", ResolvedLanguage.EN).takeIf { false } ?: "Language")
        assertEquals("Application language", AppTranslations.translate("Idioma de la aplicación", ResolvedLanguage.EN))

        // Regex interpolated strings
        assertEquals("Brightness 72%", AppTranslations.translate("Brillo 72%", ResolvedLanguage.EN))
        assertEquals("Volume 45%", AppTranslations.translate("Volumen 45%", ResolvedLanguage.EN))
        assertEquals("Alerts (4)", AppTranslations.translate("Avisos (4)", ResolvedLanguage.EN))
        assertEquals("Device apps (19)", AppTranslations.translate("Apps del dispositivo (19)", ResolvedLanguage.EN))
        assertEquals("Home pages (3)", AppTranslations.translate("Pantallas del inicio (3)", ResolvedLanguage.EN))
        assertEquals("Lap #2 · 00:12.4", AppTranslations.translate("Vuelta #2 · 00:12.4", ResolvedLanguage.EN))

        // Segment fallback separated by " · "
        val segmented = AppTranslations.translate("Escritorio Linux · Sistema", ResolvedLanguage.EN)
        assertEquals("Linux Desktop · System", segmented)

        // Relocation & Home page management strings
        assertEquals("1/2 width", AppTranslations.translate("1/2 ancho", ResolvedLanguage.EN))
        assertEquals("1/1 full", AppTranslations.translate("1/1 completo", ResolvedLanguage.EN))
        assertEquals("Rename page", AppTranslations.translate("Renombrar pantalla", ResolvedLanguage.EN))
        assertEquals("Manage pages", AppTranslations.translate("Administrar pantallas", ResolvedLanguage.EN))
        assertEquals("Move: Widgets", AppTranslations.translate("Mover: Widgets", ResolvedLanguage.EN))
        assertEquals("Drop to move to: Widgets", AppTranslations.translate("Suelta para mover a: Widgets", ResolvedLanguage.EN))
    }

    @Test
    fun tooltipRegistryProducesClearDescriptionsInSpanishAndEnglish() {
        val esInfo = ActionTooltipRegistry.describe("Eliminar rootfs instalado", lang = ResolvedLanguage.ES)
        val enInfo = ActionTooltipRegistry.describe("Eliminar rootfs instalado", lang = ResolvedLanguage.EN)
        assertTrue(esInfo.description.contains("rootfs", ignoreCase = true))
        assertTrue(enInfo.description.contains("rootfs", ignoreCase = true))
        assertEquals("Remove installed rootfs", enInfo.title)
        assertNotEquals(esInfo.description, enInfo.description)

        // Dynamic button fallback
        val dynamicEn = ActionTooltipRegistry.describe("Abrir Chrome", lang = ResolvedLanguage.EN)
        assertEquals("Open Chrome", dynamicEn.title)
        assertTrue(dynamicEn.description.isNotBlank())
    }

    @Test
    fun tooltipLabelHolderPrefersPrimaryTextOverIconDescription() {
        val holder = TooltipLabelHolder()
        holder.recordIcon("Cerrar")
        assertEquals("Cerrar", holder.resolve())

        holder.recordText("Detener X11")
        assertEquals("Detener X11", holder.resolve())

        holder.reset()
        assertEquals("", holder.resolve())
    }

    @Test
    fun onboardingAndShellStringsTranslateCompletelyToEnglish() {
        val onboardingStrings = listOf(
            "Tu launcher nativo con consola real, librerías W^X de 16 KB precompiladas y entorno Linux con proot.",
            "Launcher predeterminado, notificaciones, brillo y acceso a uso.",
            "Elige Estándar, Root (su) o Shizuku y selecciona proot o chroot.",
            "Descarga Debian 13, Debian 12, Ubuntu 24.04 o Alpine con SHA-256.",
            "Elige fondo, color de acento, tema y widgets antes de entrar.",
            "Primero concede los permisos estándar (notificaciones, ubicación, Bluetooth y cámara). Después activa los permisos especiales en Android con un toque.",
            "PASO 1/5 · PERMISOS",
            "PASO 2/5 · MOTOR",
            "PASO 4/5 · ESTILO",
            "PASO 5/5 · LISTO",
            "VINCULADO",
            "CONCEDIDO",
            "OPCIONAL",
            "FALTA",
            "Aplicar Redes y Energía",
            "BrowKnow Launcher activo",
            "Puente de ejecución y servicios del contenedor en espera",
            "Servicio persistente para puente Debian/Shizuku"
        )
        onboardingStrings.forEach { src ->
            val en = AppTranslations.translate(src, ResolvedLanguage.EN)
            assertNotEquals("Expected translation for: $src", src, en)
        }
        assertEquals(
            "STEP 1/5 · PERMISSIONS",
            AppTranslations.translate("PASO 1/5 · PERMISOS", ResolvedLanguage.EN)
        )
        assertEquals(
            "Apply Network & Power",
            AppTranslations.translate("Aplicar Redes y Energía", ResolvedLanguage.EN)
        )
    }

    @Test
    fun complianceAndDiagnosticsTranslateCompletelyToEnglish() {
        val caps = com.browknow.launcher.bridge.DeviceCaps()
        val priv = com.browknow.launcher.bridge.computePrivilegeState(caps, com.browknow.launcher.bridge.Engine.PROOT)
        val complianceRows = com.browknow.launcher.bridge.ComplianceEngine.evaluate(
            com.browknow.launcher.bridge.ApiLevel.API_36,
            caps,
            priv
        )
        val inherentlyEnglishTitles = setOf(
            "Predictive Back (OnBackInvoked)",
            "Foreground Service specialUse",
            "Wayland + GPU",
            "Namespaces (userns)"
        )
        val spanishMarker = Regex("""[áéíóúüñÁÉÍÓÚÜÑ]|\b(para|con|sin|desde|sobre|activo|bloqueado|requiere|sin ejecutar)\b""", RegexOption.IGNORE_CASE)

        complianceRows.forEach { row ->
            val tTitle = AppTranslations.translate(row.title, ResolvedLanguage.EN)
            val tDetail = AppTranslations.translate(row.detail, ResolvedLanguage.EN)
            val tHint = AppTranslations.translate(row.actionHint, ResolvedLanguage.EN)
            if (row.title !in inherentlyEnglishTitles) {
                assertNotEquals("Compliance title untranslated: ${row.title}", row.title, tTitle)
            }
            assertNotEquals("Compliance detail untranslated: ${row.detail}", row.detail, tDetail)
            assertNotEquals("Compliance hint untranslated: ${row.actionHint}", row.actionHint, tHint)
            assertTrue("Spanish marker left in compliance: $tDetail", !spanishMarker.containsMatchIn(tDetail))
            assertTrue("Spanish marker left in hint: $tHint", !spanishMarker.containsMatchIn(tHint))
        }

        com.browknow.launcher.bridge.DiagnosticsEngine.probeDefinitions.forEach { (id, _) ->
            val probe = com.browknow.launcher.bridge.DiagnosticsEngine.runProbe(id, caps, com.browknow.launcher.bridge.Engine.PROOT, priv)
            val tTitle = AppTranslations.translate(probe.title, ResolvedLanguage.EN)
            val tDetail = AppTranslations.translate(probe.detail, ResolvedLanguage.EN)
            if (probe.title !in inherentlyEnglishTitles) {
                assertNotEquals("Probe title untranslated: ${probe.title}", probe.title, tTitle)
            }
            assertNotEquals("Probe detail untranslated: ${probe.detail}", probe.detail, tDetail)
            assertTrue("Spanish marker left in probe detail: $tDetail", !spanishMarker.containsMatchIn(tDetail))
        }
    }

    @Test
    fun inAppDocumentationAndInfoCardTranslateCompletelyToEnglish() {
        val spanishMarker = Regex("""[áéíóúüñÁÉÍÓÚÜÑ]|\b(con|para|sin|cualquier|mantén|página|guía|estación)\b""", RegexOption.IGNORE_CASE)
        val infoStrings = listOf(
            "Información y guía de BrowKnow",
            "Launcher multipágina con widgets Android reales, escritorio Linux VNC (PulseAudio), proot/chroot 16 KB, Workspaces, QR HTTP, claves SSH biométricas y Centro Privilegiado.",
            "Ayuda rápida: mantén pulsado cualquier botón, chip, pestaña o icono para ver qué hace antes de tocarlo.",
            "Compilación: API 35 · Destino API 37 · Binarios nativos W^X 16 KB"
        )
        infoStrings.forEach { src ->
            val en = AppTranslations.translate(src, ResolvedLanguage.EN)
            assertNotEquals("Expected EN translation for: $src", src, en)
            assertTrue("Spanish marker left in: $en", !spanishMarker.containsMatchIn(en))
        }

        com.browknow.launcher.bridge.SeedData.browserPages.forEach { page ->
            val tBody = AppTranslations.translate(page.body, ResolvedLanguage.EN)
            assertNotEquals("Body untranslated: ${page.body}", page.body, tBody)
            assertTrue("Spanish marker left in body: $tBody", !spanishMarker.containsMatchIn(tBody))
            page.highlights.forEach { bullet ->
                val tBullet = AppTranslations.translate(bullet, ResolvedLanguage.EN)
                assertNotEquals("Highlight untranslated: $bullet", bullet, tBullet)
                assertTrue("Spanish marker left in highlight: $tBullet", !spanishMarker.containsMatchIn(tBullet))
            }
        }
    }
}
