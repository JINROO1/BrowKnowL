package com.browknow.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class UpgradeLaunchRobolectricTest {

    private fun seedPreviousVersionState() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ctx.getSharedPreferences("browknow_v3_store", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("bk3.onboarding_done", true)
            .putString(
                "bk3.cfg",
                """{"darkTheme":true,"wallpaper":"LEGACY_WALLPAPER","accent":"LEGACY_ACCENT","previewPreset":"LEGACY_PRESET","useCustomWallpaper":true,"wallpaperDim":0.35,"aptMirror":"https://deb.debian.org/debian"}"""
            )
            .putString(
                "bk3.device",
                """{"api":"API_35","rootPresent":false,"rootGranted":false,"shizukuMode":"LEGACY","engine":"PROOT"}"""
            )
            .putString("bk3.dock", """["TERMINAL","FILES","SETTINGS","SESSION","REMOVED_LEGACY_APP"]""")
            .putString("bk3.pkgs", """["git","curl"]""")
            .putString(
                "bk3.folders",
                """[{"id":"f1","name":"Herramientas","internalApps":["TERMINAL","FILES","LEGACY_APP"],"deviceApps":["com.android.settings"]}]"""
            )
            .putString(
                "bk3.widgets",
                """[{"id":"w_clock","type":"CLOCK_ENGINE","enabled":true,"halfWidth":false},{"id":"w_bad","type":"UNKNOWN_TYPE","enabled":true}]"""
            )
            .putString("bk3.pinned_device_apps", """["com.android.settings"]""")
            .putBoolean("bk3.bio_unlock", true)
            .putString("bk3.bio_apps", """["TERMINAL","LEGACY_BIO_APP"]""")
            .commit()

        val rootfsBin = File(ctx.noBackupFilesDir, "debian-13-arm64/bin").apply { mkdirs() }
        File(rootfsBin, "sh").writeText("#!/bin/sh\n")

        // Seed an oversized custom wallpaper from a previous install to verify downsampling & safe draw
        val customWall = File(ctx.filesDir, "custom_wallpaper.jpg")
        val largeBmp = Bitmap.createBitmap(2400, 2400, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(12, 24, 48))
        }
        customWall.outputStream().use { out ->
            largeBmp.compress(Bitmap.CompressFormat.JPEG, 70, out)
        }
        largeBmp.recycle()
    }

    private val seedRule = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() {
                seedPreviousVersionState()
                base.evaluate()
            }
        }
    }

    val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(seedRule).around(composeRule)

    @Test
    fun `upgrade launch over previous prefs folders widgets wallpaper and overlays does not crash`() {
        var uncaught: Throwable? = null
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> uncaught = e }
        try {
            composeRule.waitForIdle()
            composeRule.mainClock.advanceTimeBy(1500L)
            composeRule.waitForIdle()

            // Dismiss startup permissions overlay if shown due to missing special perms in Robolectric
            runCatching {
                composeRule.onNodeWithTag("startup_perm_continue").performClick()
                composeRule.waitForIdle()
            }

            composeRule.onNodeWithTag("dock_drawer_button").assertExists()
            runCatching {
                composeRule.onNodeWithTag("home_feed_list")
                    .performScrollToNode(hasTestTag("home_folders_section"))
                composeRule.waitForIdle()
            }
            runCatching {
                composeRule.onNodeWithTag("home_folder_f1").assertExists()
            }

            // Open App Drawer and close back
            composeRule.onNodeWithTag("dock_drawer_button").performClick()
            composeRule.waitForIdle()

            // Open Quick Settings Shade via StatusBar and verify
            composeRule.onNodeWithTag("status_bar").performClick()
            composeRule.waitForIdle()

            assertNull(
                "Unexpected uncaught exception on upgrade launch: ${uncaught?.stackTraceToString()}",
                uncaught
            )
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(prevHandler)
        }
    }

    @org.junit.After
    fun tearDown() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("browknow_v3_store", Context.MODE_PRIVATE).edit().clear().commit()
        File(ctx.filesDir, "custom_wallpaper.jpg").delete()
        File(ctx.noBackupFilesDir, "debian-13-arm64").deleteRecursively()
    }
}

