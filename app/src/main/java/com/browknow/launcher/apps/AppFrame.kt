package com.browknow.launcher.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Splitscreen
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.design.appIconGradient
import com.browknow.launcher.design.appIconVector
import com.browknow.launcher.layout.LocalAdaptiveMetrics
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun AppWindowFrame(
    app: AppId,
    subtitle: String? = null,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onRequestSplit: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    Surface(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = if (m.ultraCompact) 4.dp else 8.dp, vertical = 4.dp),
        shape = RoundedCornerShape(m.cornerRadius),
        color = c.s0.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, c.line)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.s1.copy(alpha = 0.92f))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("app_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Atrás", tint = c.tx, modifier = Modifier.size(20.dp))
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.linearGradient(appIconGradient(app))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(appIconVector(app), contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.title,
                        color = c.tx,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = c.tx3,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onRequestSplit != null && !m.ultraCompact) {
                    IconButton(onClick = onRequestSplit, modifier = Modifier.testTag("app_split_button")) {
                        Icon(Icons.Rounded.Splitscreen, contentDescription = "Pantalla dividida", tint = c.tx2, modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("app_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar app", tint = c.tx2, modifier = Modifier.size(18.dp))
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                content()
            }
        }
    }
}
