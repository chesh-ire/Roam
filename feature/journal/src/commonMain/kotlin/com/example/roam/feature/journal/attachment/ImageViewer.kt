package com.example.roam.feature.journal.attachment

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.roam.core.designsystem.component.RoamIconButton
import com.example.roam.core.designsystem.component.RoamImage
import com.example.roam.core.designsystem.theme.RoamTheme

/** A single photograph shown large on a dark field, with its caption and a close action. */
@Composable
internal fun ImageViewer(path: String, caption: String?, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    // The button takes the surrounding content color, which in a light theme is near black.
                    CompositionLocalProvider(LocalContentColor provides Color.White) {
                        RoamIconButton(CloseIcon, "Close", onClose)
                    }
                }
                RoamImage(
                    path = path,
                    contentDescription = caption ?: "Photograph",
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentScale = ContentScale.Fit,
                )
                if (caption != null) {
                    Text(
                        text = caption,
                        modifier = Modifier.fillMaxWidth().padding(RoamTheme.spacing.lg),
                        style = RoamTheme.typography.body,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Box(Modifier.padding(RoamTheme.spacing.lg))
                }
            }
        }
    }
}
