package com.browknow.launcher.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.TerminalEngine
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun TerminalApp(
    state: LauncherUiState,
    onSubmit: (String) -> Unit,
    onClear: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    var input by remember { mutableStateOf("") }
    var histIdx by remember { mutableIntStateOf(-1) }
    val listState = rememberLazyListState()
    val cwdShort = state.terminalCwd.substringAfterLast('/').ifEmpty { "/" }
    val prompt = if (state.caps.rootGranted && state.caps.rootPresent) "root@device:$cwdShort#" else "shell@device:$cwdShort$"

    LaunchedEffect(state.terminalLines.size) {
        if (state.terminalLines.isNotEmpty()) listState.animateScrollToItem(state.terminalLines.lastIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050A0E))
            .imePadding()
    ) {
        // Output buffer
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items(state.terminalLines, key = { it.id }) { line ->
                val color = when (line.kind) {
                    "prompt" -> BkAndroid
                    "info" -> BkCyan
                    "ok" -> BkAndroid
                    "warn" -> BkAmber
                    "err" -> BkRed
                    else -> Color(0xFFD5E6E3)
                }
                Text(
                    text = line.text,
                    color = color,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (line.kind == "prompt") FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }

        // Quick chips (real shell by default + built-ins)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val chips = listOf("proot --version", "proot:uname -a", "uname -a", "id", "ls -la", "df -h", "getenforce", "ps", "priv status", "diag")
            chips.forEach { cmd ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = c.s2,
                    modifier = Modifier.clickable {
                        onSubmit(cmd)
                        histIdx = -1
                    }
                ) {
                    Text(
                        text = cmd,
                        color = BkCyan,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Adaptive extra keys bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TermKey("TAB") { input = TerminalEngine.autocomplete(input, state) }
            TermKey("↑") {
                if (state.terminalHistory.isNotEmpty()) {
                    val next = if (histIdx < 0) state.terminalHistory.lastIndex else (histIdx - 1).coerceAtLeast(0)
                    histIdx = next
                    input = state.terminalHistory[next]
                }
            }
            TermKey("↓") {
                if (histIdx >= 0 && histIdx < state.terminalHistory.lastIndex) {
                    histIdx++
                    input = state.terminalHistory[histIdx]
                } else {
                    histIdx = -1
                    input = ""
                }
            }
            TermKey("Ctrl+L") { onClear() }
            TermKey("/") { input += "/" }
            TermKey("|") { input += " | " }
            TermKey("-") { input += "-" }
        }

        // Prompt input row (IME-safe)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.s1)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = prompt,
                color = if (state.privilege.uid == 0) BkDebian else BkAndroid,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("orden...", style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, color = Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    onSubmit(input)
                    input = ""
                    histIdx = -1
                }),
                modifier = Modifier.weight(1f).testTag("terminal_input")
            )
            IconButton(
                onClick = {
                    onSubmit(input)
                    input = ""
                    histIdx = -1
                },
                modifier = Modifier.testTag("terminal_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Ejecutar orden", tint = BkAndroid)
            }
        }
    }
}

@Composable
private fun TermKey(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF162730),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = Color(0xFFEDF7F4),
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}
