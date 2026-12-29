package com.example.roam.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.example.roam.core.designsystem.theme.RoamTheme

/** A row in a list of readable things, set like a contents page and closed with a ruled line. */
@Composable
fun RoamListItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    caption: String? = null,
) {
    Column(modifier.fillMaxWidth().pointerCursor().clickable(role = Role.Button, onClick = onClick)) {
        Column(
            modifier = Modifier.padding(vertical = RoamTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs),
        ) {
            if (caption != null) {
                Text(caption, style = RoamTheme.typography.caption, color = RoamTheme.colors.textSecondary)
            }
            Text(
                text = title,
                style = RoamTheme.typography.title,
                color = RoamTheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (supportingText != null) {
                Text(
                    text = supportingText,
                    style = RoamTheme.typography.body,
                    color = RoamTheme.colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        RoamDivider()
    }
}
