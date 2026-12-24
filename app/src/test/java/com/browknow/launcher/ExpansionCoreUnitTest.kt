package com.browknow.launcher

import androidx.compose.ui.graphics.Color
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.HomeFolder
import com.browknow.launcher.platform.AnsiTerminalParser
import com.browknow.launcher.platform.AptPackageManager
import com.browknow.launcher.state.LauncherUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpansionCoreUnitTest {
    @Test
    fun ansiParser_stripsAndStylesSgrSequences() {
        val raw = "\u001B[1;32mOK\u001B[0m \u001B[38;5;196mERR\u001B[0m \u001B[38;2;10;20;30mRGB\u001B[0m"
        assertTrue(AnsiTerminalParser.containsAnsi(raw))
        val parsed = AnsiTerminalParser.parseToAnnotatedString(raw, Color.White)
        assertEquals("OK ERR RGB", parsed.text)
        assertTrue(parsed.spanStyles.isNotEmpty())
        assertEquals("TitleLine", AnsiTerminalParser.stripAnsi("\u001B]0;xterm\u0007TitleLine"))
    }

    @Test
    fun aptPackageNameValidation_blocksInjection() {
        assertTrue(AptPackageManager.isSafePkgName("htop"))
        assertTrue(AptPackageManager.isSafePkgName("tigervnc-standalone-server"))
        assertTrue(AptPackageManager.isSafePkgName("g++"))
        assertTrue(AptPackageManager.isSafePkgName("python3.12"))
        assertFalse(AptPackageManager.isSafePkgName(""))
        assertFalse(AptPackageManager.isSafePkgName("htop; rm -rf /"))
        assertFalse(AptPackageManager.isSafePkgName("$(whoami)"))
        assertFalse(AptPackageManager.isSafePkgName("pkg name"))
    }

    @Test
    fun launcherStateAndDesktopAppId_areConfigured() {
        assertTrue(AppId.entries.contains(AppId.DESKTOP))
        val folder = HomeFolder(id = "f1", name = "Linux", internalApps = listOf(AppId.TERMINAL, AppId.DESKTOP), deviceApps = listOf("com.termux"))
        val state = LauncherUiState(folders = listOf(folder))
        assertEquals(1, state.folders.size)
        assertTrue(state.folders.first().internalApps.contains(AppId.DESKTOP))
    }
}
