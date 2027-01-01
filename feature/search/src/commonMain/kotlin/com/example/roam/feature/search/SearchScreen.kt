package com.example.roam.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.roam.core.common.LoadState
import com.example.roam.core.designsystem.component.RoamButton
import com.example.roam.core.designsystem.component.RoamButtonStyle
import com.example.roam.core.designsystem.component.RoamDivider
import com.example.roam.core.designsystem.component.RoamEntryItem
import com.example.roam.core.designsystem.component.RoamSectionHeader
import com.example.roam.core.designsystem.component.RoamTag
import com.example.roam.core.designsystem.component.RoamTextField
import com.example.roam.core.designsystem.component.pointerCursor
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.label
import com.example.roam.core.domain.usecase.SearchSort
import org.koin.compose.viewmodel.koinViewModel

private val ReadableWidth = 720.dp

@Composable
fun SearchScreen(
    onOpenEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showFilters by rememberSaveable { mutableStateOf(false) }

    Box(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = ReadableWidth).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = RoamTheme.spacing.lg, vertical = RoamTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.md),
        ) {
            item("input") {
                SearchInput(
                    query = uiState.query,
                    onQueryChange = viewModel::onQueryChange,
                    onSubmit = viewModel::onSubmit,
                    onClear = viewModel::clearQuery,
                    filtersActive = uiState.criteria.hasFilters,
                    filtersShown = showFilters,
                    onToggleFilters = { showFilters = !showFilters },
                )
            }
            if (showFilters) {
                item("filters") {
                    Filters(uiState, viewModel)
                }
            }
            searchBody(uiState, viewModel, onOpenEntry)
        }
    }
}

@Composable
private fun SearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    filtersActive: Boolean,
    filtersShown: Boolean,
    onToggleFilters: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
        Text("Search", Modifier.semantics { heading() }, style = RoamTheme.typography.display, color = RoamTheme.colors.textPrimary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
            Box(Modifier.weight(1f)) {
                RoamTextField(
                    value = query,
                    onValueChange = { onQueryChange(it.replace("\n", "")) },
                    placeholder = "Search your journal",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                )
            }
            if (query.isNotEmpty()) RoamButton("Clear", onClick = onClear, style = RoamButtonStyle.Quiet)
            RoamButton(
                text = if (filtersActive) "Filters •" else "Filters",
                onClick = onToggleFilters,
                modifier = Modifier.semantics {
                    contentDescription = if (filtersActive) "Filters, in use" else "Filters"
                    stateDescription = if (filtersShown) "Shown" else "Hidden"
                },
                style = RoamButtonStyle.Quiet,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Filters(uiState: SearchUiState, viewModel: SearchViewModel) {
    val criteria = uiState.criteria
    val spacing = RoamTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        FilterGroup("Type") {
            EntryType.entries.forEach { type ->
                RoamTag(label = type.label, selected = type in criteria.types, onClick = { viewModel.toggleType(type) })
            }
        }
        if (uiState.collections.isNotEmpty()) {
            FilterGroup("Collection") {
                uiState.collections.forEach { collection ->
                    RoamTag(
                        label = collection.name,
                        selected = collection.id == criteria.collectionId,
                        onClick = { viewModel.setCollection(if (collection.id == criteria.collectionId) null else collection.id) },
                    )
                }
            }
        }
        if (uiState.tags.isNotEmpty()) {
            FilterGroup("Tags") {
                uiState.tags.forEach { tag ->
                    RoamTag(label = tag.name, selected = tag.id in criteria.tagIds, onClick = { viewModel.toggleTag(tag.id) })
                }
            }
        }
        FilterGroup("Show") {
            RoamTag(label = "Pinned only", selected = criteria.pinnedOnly, onClick = { viewModel.setPinnedOnly(!criteria.pinnedOnly) })
        }
        FilterGroup("Sort") {
            SearchSort.entries.forEach { sort ->
                RoamTag(label = sort.display, selected = sort == criteria.sort, onClick = { viewModel.setSort(sort) })
            }
        }
        if (criteria.hasFilters) {
            RoamButton("Clear all filters", onClick = viewModel::clearFilters, style = RoamButtonStyle.Quiet)
        }
        RoamDivider()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs)) {
        Text(title, style = RoamTheme.typography.label, color = RoamTheme.colors.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
            content()
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.searchBody(
    uiState: SearchUiState,
    viewModel: SearchViewModel,
    onOpenEntry: (String) -> Unit,
) {
    when (val results = uiState.results) {
        LoadState.Loading -> Unit
        LoadState.Failed -> item("error") { Message("Search couldn't run", "Your entries are safe. Change a word or a filter to try again.") }
        is LoadState.Ready -> when {
            uiState.isResting -> restingState(uiState, viewModel)
            results.value.isEmpty() -> item("none") {
                Message("Nothing found", "Nothing found. Try another word or adjust your filters.")
            }
            else -> items(results.value, key = { it.id }) { result ->
                RoamEntryItem(
                    title = result.title,
                    onClick = { onOpenEntry(result.id) },
                    preview = result.excerpt,
                    meta = result.meta,
                    pinned = result.pinned,
                    imagePath = result.coverPath,
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.restingState(uiState: SearchUiState, viewModel: SearchViewModel) {
    if (uiState.recents.isEmpty()) {
        item("initial") {
            Message("Rediscover anything", "Search titles, notes, facts, tags and collections across your whole journal.")
        }
    } else {
        item("recents-header") {
            RoamSectionHeader("Recent searches", action = {
                RoamButton("Clear", onClick = viewModel::clearHistory, style = RoamButtonStyle.Quiet)
            })
        }
        // Prefixed: a search for "input" would otherwise share its key with the search field above.
        items(uiState.recents, key = { "recent:$it" }) { recent ->
            Text(
                text = recent,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).pointerCursor()
                    .clickable(role = Role.Button) { viewModel.applyRecent(recent) }
                    .wrapContentHeight().padding(vertical = RoamTheme.spacing.sm),
                style = RoamTheme.typography.body,
                color = RoamTheme.colors.textPrimary,
            )
        }
    }
}

@Composable
private fun Message(title: String, body: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = RoamTheme.spacing.xl).semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
        Text(title, style = RoamTheme.typography.headline, color = RoamTheme.colors.textPrimary)
        Text(body, style = RoamTheme.typography.body, color = RoamTheme.colors.textSecondary)
    }
}

private val SearchSort.display: String
    get() = when (this) {
        SearchSort.Recent -> "Newest"
        SearchSort.Oldest -> "Oldest"
        SearchSort.Updated -> "Updated"
    }
