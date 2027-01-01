package com.example.roam.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.roam.core.designsystem.theme.RoamTheme

private val PinDotSize = 6.dp

/**
 * One entry set like an item on a contents page: a quiet meta line, a serif title and a short
 * preview, closed with a ruled line. Reused by the home feed and the journal timeline. Presentation
 * only: callers pass already-formatted strings.
 *
 * @param meta a short line above the title, such as the type and date.
 * @param pinned shows a small mark before the meta line.
 * @param prominent sets the title in the larger display face, for a featured entry.
 */
@Composable
fun RoamEntryItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: String? = null,
    meta: String? = null,
    pinned: Boolean = false,
    prominent: Boolean = false,
    showDivider: Boolean = true,
    imagePath: String? = null,
) {
    Column(modifier.fillMaxWidth().pointerCursor().clickable(role = Role.Button, onClick = onClick)) {
        Row(
            modifier = Modifier.padding(vertical = RoamTheme.spacing.md),
            horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.md),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs),
            ) {
                if (pinned || meta != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (pinned) {
                            val isSaid = meta == null || "Pinned" in meta
                            Box(
                                Modifier.size(PinDotSize).clip(CircleShape).background(RoamTheme.colors.secondary)
                                    .semantics { if (!isSaid) contentDescription = "Pinned" },
                            )
                        }
                        Text(
                            text = meta ?: "Pinned",
                            style = RoamTheme.typography.caption,
                            color = RoamTheme.colors.textSecondary,
                        )
                    }
                }
                Text(
                    text = title,
                    style = if (prominent) RoamTheme.typography.headline else RoamTheme.typography.title,
                    color = RoamTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (preview != null) {
                    Text(
                        text = preview,
                        style = RoamTheme.typography.body,
                        color = RoamTheme.colors.textSecondary,
                        maxLines = if (prominent) 3 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (imagePath != null) {
                val size = if (prominent) ThumbnailLarge else ThumbnailSmall
                RoamImage(
                    path = imagePath,
                    contentDescription = null,
                    modifier = Modifier.size(size).clip(RoamTheme.shapes.md),
                )
            }
        }
        if (showDivider) RoamDivider()
    }
}

private val ThumbnailSmall = 64.dp
private val ThumbnailLarge = 88.dp
