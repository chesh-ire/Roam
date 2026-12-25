package com.example.roam.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import coil3.compose.SubcomposeAsyncImage
import com.example.roam.core.designsystem.theme.RoamTheme

/**
 * A photograph loaded from an absolute file [path], with quiet loading and missing-file states.
 * Thumbnails should be given a bounded size so the loader can downscale rather than decode full size.
 *
 * @param path an absolute filesystem path, or null when there is nothing to show.
 */
@Composable
fun RoamImage(
    path: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (path == null) {
        MissingImage(modifier)
        return
    }
    SubcomposeAsyncImage(
        model = "file://$path",
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        loading = { Placeholder(Modifier.fillMaxSize()) },
        error = { MissingImage(Modifier.fillMaxSize()) },
    )
}

@Composable
private fun Placeholder(modifier: Modifier) {
    Box(modifier.imageSurface())
}

@Composable
private fun MissingImage(modifier: Modifier) {
    Box(modifier.imageSurface(), contentAlignment = Alignment.Center) {
        Text("Photo unavailable", style = RoamTheme.typography.caption, color = RoamTheme.colors.textDisabled)
    }
}

@Composable
private fun Modifier.imageSurface(): Modifier = background(RoamTheme.colors.border)

/** A convenience for callers that already hold a [Painter] (for previews and tests). */
@Composable
fun RoamImage(painter: Painter, contentDescription: String?, modifier: Modifier = Modifier) {
    Image(painter, contentDescription, modifier, contentScale = ContentScale.Crop)
}
