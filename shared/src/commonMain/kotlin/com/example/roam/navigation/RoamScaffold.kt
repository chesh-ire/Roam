package com.example.roam.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.roam.core.designsystem.component.hoverFocusHighlight
import com.example.roam.core.designsystem.component.pointerCursor
import com.example.roam.core.designsystem.theme.LocalWindowSizeClass
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.designsystem.theme.WindowSizeClass

private val SidebarWidth = 220.dp
private val RailWidth = 88.dp
private val MinTouchTarget = 48.dp
private val MarkerThickness = 2.dp

/**
 * Navigation chrome around [content], chosen by window width so every platform shares it:
 * a bottom bar when [WindowSizeClass.Compact], a slim navigation rail when [WindowSizeClass.Medium],
 * and a full sidebar when [WindowSizeClass.Expanded]. Stateless: it knows nothing about the
 * navigation controller. It also publishes the window size class to the content so screens can
 * adapt their own layout from the same measurement.
 */
@Composable
internal fun RoamScaffold(
    selectedPrimary: PrimaryDestination?,
    isSettingsSelected: Boolean,
    canGoBack: Boolean,
    onSelectPrimary: (PrimaryDestination) -> Unit,
    onOpenSettings: () -> Unit,
    onCapture: () -> Unit,
    onBack: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints {
            val sizeClass = WindowSizeClass.fromWidth(maxWidth)
            val compact = sizeClass == WindowSizeClass.Compact
            val expanded = sizeClass == WindowSizeClass.Expanded
            val showSideNav = !compact
            // The side nav carries Settings, so only a back action needs the top bar outside compact.
            val showTopBar = canGoBack || compact
            val showBottomBar = compact && !canGoBack

            // [content] keeps one call site so resizing across a breakpoint does not recreate it.
            CompositionLocalProvider(LocalWindowSizeClass provides sizeClass) {
                Row(Modifier.fillMaxSize()) {
                    if (showSideNav) {
                        if (expanded) {
                            Sidebar(selectedPrimary, isSettingsSelected, onSelectPrimary, onOpenSettings, onCapture)
                        } else {
                            NavigationRail(selectedPrimary, isSettingsSelected, onSelectPrimary, onOpenSettings, onCapture)
                        }
                        VerticalDivider()
                    }
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        if (showTopBar) {
                            TopBar(canGoBack = canGoBack, onBack = onBack, onOpenSettings = onOpenSettings)
                        }
                        // Insets the bars already pad for; screens must not apply them again.
                        var consumed = WindowInsets(0, 0, 0, 0)
                        val insets = WindowInsets.safeDrawing
                        if (showTopBar) consumed = consumed.union(insets.only(WindowInsetsSides.Top))
                        if (showBottomBar) consumed = consumed.union(insets.only(WindowInsetsSides.Bottom))
                        if (showSideNav) consumed = consumed.union(insets.only(WindowInsetsSides.Start))
                        content(Modifier.weight(1f).fillMaxWidth().consumeWindowInsets(consumed))
                        if (showBottomBar) {
                            BottomBar(selectedPrimary, onSelectPrimary, onCapture)
                        }
                    }
                }
            }
        }
    }
}

/** Back on screens opened on top of a primary destination; otherwise the way into Settings. */
@Composable
private fun TopBar(canGoBack: Boolean, onBack: () -> Unit, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = RoamTheme.spacing.sm),
        horizontalArrangement = if (canGoBack) Arrangement.Start else Arrangement.End,
    ) {
        if (canGoBack) {
            TextAction(label = "Back", onClick = onBack)
        } else {
            TextAction(label = "Settings", onClick = onOpenSettings)
        }
    }
}

@Composable
private fun BottomBar(
    selected: PrimaryDestination?,
    onSelect: (PrimaryDestination) -> Unit,
    onCapture: () -> Unit,
) {
    Column {
        HorizontalDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(vertical = RoamTheme.spacing.sm)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val middle = PrimaryDestination.entries.size / 2
            PrimaryDestination.entries.forEachIndexed { index, destination ->
                if (index == middle) CaptureButton(onCapture)
                CompactNavItem(
                    label = destination.label,
                    selected = destination == selected,
                    onClick = { onSelect(destination) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** The slim rail shown on medium windows: compact, centered items with the same hierarchy. */
@Composable
private fun NavigationRail(
    selected: PrimaryDestination?,
    isSettingsSelected: Boolean,
    onSelect: (PrimaryDestination) -> Unit,
    onOpenSettings: () -> Unit,
    onCapture: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .width(RailWidth)
            .verticalScroll(rememberScrollState())
            .padding(vertical = RoamTheme.spacing.md)
            .selectableGroup(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs),
    ) {
        PrimaryDestination.entries.forEach { destination ->
            CompactNavItem(
                label = destination.label,
                selected = destination == selected,
                onClick = { onSelect(destination) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        CompactNavItem(
            label = "Settings",
            selected = isSettingsSelected,
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(Modifier.padding(top = RoamTheme.spacing.sm)) { CaptureButton(onCapture) }
    }
}

/** A centered, stacked item used by both the bottom bar and the rail. */
@Composable
private fun CompactNavItem(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .heightIn(min = MinTouchTarget)
            .pointerCursor()
            .hoverFocusHighlight(interactionSource, shape = RoamTheme.shapes.sm)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = RoamTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = itemColor(selected),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis, // large text on a narrow phone
            textAlign = TextAlign.Center,
        )
        SelectionMarker(selected, Modifier.size(width = RoamTheme.spacing.md, height = MarkerThickness))
    }
}

@Composable
private fun CaptureButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(horizontal = RoamTheme.spacing.sm)
            .size(MinTouchTarget)
            .clip(CircleShape)
            .pointerCursor()
            .background(MaterialTheme.colorScheme.secondary)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Capture" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "+",
            modifier = Modifier.clearAndSetSemantics {},
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSecondary,
        )
    }
}

/** The full sidebar shown on expanded windows: the primary destinations, Settings, then capture. */
@Composable
private fun Sidebar(
    selected: PrimaryDestination?,
    isSettingsSelected: Boolean,
    onSelect: (PrimaryDestination) -> Unit,
    onOpenSettings: () -> Unit,
    onCapture: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .width(SidebarWidth)
            .verticalScroll(rememberScrollState())
            .padding(vertical = RoamTheme.spacing.md, horizontal = RoamTheme.spacing.sm)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs),
    ) {
        PrimaryDestination.entries.forEach { destination ->
            SidebarItem(destination.label, destination == selected) { onSelect(destination) }
        }
        SidebarItem("Settings", isSettingsSelected, onOpenSettings)
        Box(Modifier.padding(start = RoamTheme.spacing.sm, top = RoamTheme.spacing.md)) { CaptureButton(onCapture) }
    }
}

@Composable
private fun SidebarItem(label: String, selected: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .pointerCursor()
            .hoverFocusHighlight(interactionSource, shape = RoamTheme.shapes.md)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = RoamTheme.spacing.md),
        horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SelectionMarker(selected, Modifier.size(width = MarkerThickness, height = RoamTheme.spacing.md))
        Text(text = label, style = MaterialTheme.typography.titleLarge, color = itemColor(selected))
    }
}

@Composable
private fun TextAction(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = MinTouchTarget)
            .pointerCursor()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = RoamTheme.spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

/** Marks the selected item by shape, since the label colors can be close or identical. */
@Composable
private fun SelectionMarker(selected: Boolean, modifier: Modifier) {
    Box(modifier.background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent))
}

@Composable
private fun itemColor(selected: Boolean): Color =
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
