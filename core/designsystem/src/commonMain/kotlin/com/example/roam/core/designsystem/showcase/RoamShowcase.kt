package com.example.roam.core.designsystem.showcase

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.roam.core.designsystem.component.RoamButton
import com.example.roam.core.designsystem.component.RoamButtonStyle
import com.example.roam.core.designsystem.component.RoamDivider
import com.example.roam.core.designsystem.component.RoamDividerStyle
import com.example.roam.core.designsystem.component.RoamEmptyState
import com.example.roam.core.designsystem.component.RoamIconButton
import com.example.roam.core.designsystem.component.RoamSectionHeader
import com.example.roam.core.designsystem.component.RoamSurface
import com.example.roam.core.designsystem.component.RoamTextField
import com.example.roam.core.designsystem.theme.RoamTheme

/**
 * Every token and component on one page, for visual verification. Not part of the app's
 * navigation; `RoamShowcaseTest` renders it to an image.
 */
@Composable
fun RoamShowcase(modifier: Modifier = Modifier) {
    Surface(modifier, color = RoamTheme.colors.background, contentColor = RoamTheme.colors.textPrimary) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(RoamTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xl),
        ) {
            Text("Roam design system", style = RoamTheme.typography.display)
            ColorSection()
            TypographySection()
            ButtonSection()
            TextFieldSection()
            SurfaceSection()
            EmptyStateSection()
        }
    }
}

@Composable
private fun Section(title: String, supportingText: String? = null, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.md)) {
        RoamSectionHeader(title, supportingText = supportingText)
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSection() = Section("Color") {
    val colors = RoamTheme.colors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.md),
    ) {
        Swatch("Background", colors.background)
        Swatch("Surface", colors.surface)
        Swatch("Primary", colors.primary)
        Swatch("Secondary", colors.secondary)
        Swatch("Tertiary", colors.tertiary)
        Swatch("Text primary", colors.textPrimary)
        Swatch("Text secondary", colors.textSecondary)
        Swatch("Text disabled", colors.textDisabled)
        Swatch("Border", colors.border)
        Swatch("Border strong", colors.borderStrong)
        Swatch("Error", colors.error)
        Swatch("Success", colors.success)
    }
}

@Composable
private fun Swatch(name: String, color: Color) {
    Column(Modifier.width(96.dp), verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(color, RoamTheme.shapes.sm)
                .border(RoamTheme.borders.hairline, RoamTheme.colors.border, RoamTheme.shapes.sm),
        )
        Text(name, style = RoamTheme.typography.caption, color = RoamTheme.colors.textSecondary)
    }
}

@Composable
private fun TypographySection() = Section("Typography", "Lora for headings, Inter for reading and controls") {
    val type = RoamTheme.typography
    Text("Display: the long way round", style = type.display)
    Text("Headline: a night train north", style = type.headline)
    Text("Headline italic: notes on the tide", style = type.headline.copy(fontStyle = FontStyle.Italic))
    Text("Title: what the ferryman said", style = type.title)
    Text(
        "Body: The harbour smelled of diesel and oranges. I wrote this on the back of a ticket, " +
            "waiting for the rain to make up its mind.",
        style = type.body,
    )
    Text("Label: Add photograph", style = type.label)
    Text("Caption: Lisbon, 14 March", style = type.caption, color = RoamTheme.colors.textSecondary)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonSection() = Section("Buttons") {
    for (enabled in listOf(true, false)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm),
        ) {
            RoamButton("New entry", onClick = {}, enabled = enabled, leadingIcon = PlusIcon)
            RoamButton("Import", onClick = {}, style = RoamButtonStyle.Secondary, enabled = enabled)
            RoamButton("See all", onClick = {}, style = RoamButtonStyle.Quiet, enabled = enabled)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
            RoamButtonStyle.entries.forEach { style ->
                RoamIconButton(PlusIcon, "Add, $style", onClick = {}, style = style, enabled = enabled)
            }
        }
    }
}

@Composable
private fun TextFieldSection() = Section("Text fields") {
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("Low tide at six. The sand holds the shape of the water.") }
    var place by remember { mutableStateOf("Somewhere") }
    RoamTextField(
        value = title,
        onValueChange = { title = it },
        placeholder = "Untitled entry",
        textStyle = RoamTheme.typography.headline,
    )
    RoamTextField(
        value = note,
        onValueChange = { note = it },
        label = "Field note",
        supportingText = "Saved on this device",
        singleLine = false,
        minLines = 3,
    )
    RoamTextField(
        value = place,
        onValueChange = { place = it },
        label = "Place",
        supportingText = "Choose a place on the map",
        isError = true,
    )
    RoamTextField(value = "Read only for now", onValueChange = {}, label = "Collection", enabled = false)
}

@Composable
private fun SurfaceSection() = Section("Surfaces and dividers") {
    RoamSurface(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
            Text("Default surface", style = RoamTheme.typography.title)
            RoamDivider(style = RoamDividerStyle.Stitched)
            Text("Flat, with a hairline border.", style = RoamTheme.typography.body)
        }
    }
    RoamSurface(
        modifier = Modifier.fillMaxWidth(),
        onClick = {},
        border = null,
        elevation = RoamTheme.elevation.raised,
    ) {
        Text("Raised and clickable", style = RoamTheme.typography.title)
    }
    RoamSurface(
        modifier = Modifier.fillMaxWidth(),
        color = RoamTheme.colors.tertiary,
        contentColor = RoamTheme.colors.onTertiary,
        border = BorderStroke(RoamTheme.borders.hairline, RoamTheme.colors.tertiary),
    ) {
        Text("Tinted with the tertiary color", style = RoamTheme.typography.title)
    }
}

@Composable
private fun EmptyStateSection() = Section("Empty state") {
    RoamEmptyState(
        title = "Nothing pressed here yet",
        message = "Keep a photograph, a fact or a passing thought, and it will find its place on this page.",
        action = { RoamButton("Start an entry", onClick = {}) },
    )
}

private val PlusIcon: ImageVector = ImageVector.Builder(
    name = "Plus",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round) {
    moveTo(12f, 5f)
    verticalLineTo(19f)
    moveTo(5f, 12f)
    horizontalLineTo(19f)
}.build()
