package com.example.roam.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.roam.core.designsystem.theme.RoamTheme

/**
 * Titles a section and closes with a ruled line. The title is exposed as a heading to
 * assistive tech.
 *
 * @param action trailing slot, typically a [RoamButtonStyle.Quiet] button or an icon button.
 */
@Composable
fun RoamSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    showDivider: Boolean = true,
    action: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    modifier = Modifier.semantics { heading() },
                    style = RoamTheme.typography.title,
                    color = RoamTheme.colors.textPrimary,
                )
                if (supportingText != null) {
                    Text(supportingText, style = RoamTheme.typography.caption, color = RoamTheme.colors.textSecondary)
                }
            }
            action?.invoke()
        }
        if (showDivider) RoamDivider()
    }
}
