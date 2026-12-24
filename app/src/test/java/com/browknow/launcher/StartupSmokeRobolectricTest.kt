package com.browknow.launcher

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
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
class StartupSmokeRobolectricTest {

    private val clearRule = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() {
                val ctx = ApplicationProvider.getApplicationContext<Context>()
                ctx.getSharedPreferences("browknow_v3_store", Context.MODE_PRIVATE).edit().clear().commit()
                File(ctx.filesDir, "custom_wallpaper.jpg").delete()
                File(ctx.noBackupFilesDir, "debian-13-arm64").deleteRecursively()
                base.evaluate()
            }
        }
    }

    val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(clearRule).around(composeRule)

    @Test
    fun `fresh launch renders onboarding without crash`() {
        var uncaught: Throwable? = null
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> uncaught = e }
        try {
            composeRule.waitForIdle()
            composeRule.mainClock.advanceTimeBy(1200L)
            composeRule.waitForIdle()
            val startBtn = composeRule.onNodeWithTag("onboarding_start_btn")
            startBtn.assertExists()
            startBtn.assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            composeRule.mainClock.advanceTimeBy(600L)
            composeRule.waitForIdle()

            // Step 1 (Permisos): must render cleanly and allow interactive runtime perm request
            composeRule.onNodeWithTag("onboard_req_runtime").assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            composeRule.mainClock.advanceTimeBy(300L)
            composeRule.waitForIdle()

            // Advance to Step 2 (Motor) and verify interactive device probe button
            composeRule.onNodeWithTag("onboarding_next_btn").assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            composeRule.mainClock.advanceTimeBy(500L)
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("onboard_probe_device").assertIsDisplayed()

            // Advance through Linux -> Estilo -> Resumen -> Entrar
            repeat(3) {
                composeRule.onNodeWithTag("onboarding_next_btn").assertIsDisplayed().performClick()
                composeRule.waitForIdle()
                composeRule.mainClock.advanceTimeBy(500L)
                composeRule.waitForIdle()
            }
            composeRule.onNodeWithTag("onboarding_finish_btn").assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            composeRule.mainClock.advanceTimeBy(800L)
            composeRule.waitForIdle()

            runCatching {
                composeRule.onNodeWithTag("startup_perm_continue").performClick()
                composeRule.waitForIdle()
            }

            composeRule.onNodeWithTag("dock_drawer_button").assertExists()
            assertNull("Unexpected uncaught exception during onboarding flow: ${uncaught?.stackTraceToString()}", uncaught)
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
