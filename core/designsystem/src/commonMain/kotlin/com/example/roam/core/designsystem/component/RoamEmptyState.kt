package com.example.roam.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.roam.core.designsystem.theme.RoamTheme

private val MaxTextWidth = 320.dp

/**
 * Invites the first entry where content will later appear. Sized to its content, so it works
 * inside a section as well as centred on a screen.
 *
 * @param illustration optional artwork above the title.
 * @param action optional next step, typically a [RoamButton].
 */
@Composable
fun RoamEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    illustration: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val spacing = RoamTheme.spacing
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = spacing.lg, vertical = spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (illustration != null) {
            illustration()
            Spacer(Modifier.height(spacing.lg))
        }
        Text(
            text = title,
            modifier = Modifier.widthIn(max = MaxTextWidth).semantics { heading() },
            style = RoamTheme.typography.headline.copy(fontStyle = FontStyle.Italic),
            color = RoamTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(spacing.sm))
        Text(
            text = message,
            modifier = Modifier.widthIn(max = MaxTextWidth),
            style = RoamTheme.typography.body,
            color = RoamTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(spacing.lg))
            action()
        }
    }
}
