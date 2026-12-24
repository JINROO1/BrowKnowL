package com.browknow.launcher

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StartupSmokeRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `fresh launch renders onboarding without crash`() {
        var uncaught: Throwable? = null
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> uncaught = e }
        try {
            composeRule.waitForIdle()
            composeRule.mainClock.advanceTimeBy(1200L)
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("onboarding_start_btn").assertIsDisplayed()
            assertNull("Unexpected uncaught exception on fresh launch: ${uncaught?.stackTraceToString()}", uncaught)
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(prevHandler)
        }
    }
}
