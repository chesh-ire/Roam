package com.example.roam.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.roam.core.common.LoadState
import com.example.roam.core.designsystem.component.MessageScreen
import com.example.roam.core.designsystem.component.RoamListItem
import com.example.roam.core.designsystem.component.RoamSectionHeader
import com.example.roam.core.designsystem.theme.RoamTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onOpenEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(uiState = uiState, onOpenEntry = onOpenEntry, modifier = modifier)
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val recent = (uiState.recent as? LoadState.Ready)?.value.orEmpty()
    if (recent.isEmpty()) {
        MessageScreen(
            title = uiState.title,
            message = if (uiState.recent == LoadState.Failed) "Your journal couldn't be opened." else uiState.tagline,
            modifier = modifier,
        )
        return
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = RoamTheme.spacing.lg, vertical = RoamTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xl),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(uiState.title, style = RoamTheme.typography.display, color = RoamTheme.colors.textPrimary)
            Text(uiState.tagline, style = RoamTheme.typography.body, color = RoamTheme.colors.textSecondary)
        }
        Column {
            RoamSectionHeader("Recent")
            recent.forEach { entry ->
                RoamListItem(title = entry.title, caption = entry.date, onClick = { onOpenEntry(entry.id) })
            }
        }
    }
}
