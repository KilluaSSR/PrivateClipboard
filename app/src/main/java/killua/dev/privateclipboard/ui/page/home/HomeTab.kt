package killua.dev.privateclipboard.ui.page.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import killua.dev.arsenal.material.ArsenalTokens
import killua.dev.arsenal.material.components.application.AppRowContent
import killua.dev.arsenal.material.components.application.ArsenalSearchBar
import killua.dev.arsenal.material.components.application.ArsenalSelectionToolbar
import killua.dev.arsenal.material.components.application.SearchExpansionMode
import killua.dev.arsenal.material.components.application.SelectionBackHandler
import killua.dev.arsenal.material.templates.basics.EmptyView
import killua.dev.arsenal.material.templates.basics.LoadingView
import killua.dev.arsenal.material.templates.basics.stateItem
import killua.dev.arsenal.material.templates.scaffolds.ArsenalTabScaffold
import killua.dev.arsenal.material.templates.settings.groupedItemShape
import killua.dev.arsenal.material.templates.settings.itemPosition
import killua.dev.privateclipboard.R
import killua.dev.privateclipboard.domain.model.AppEntry
import killua.dev.privateclipboard.domain.model.AppScope
import killua.dev.privateclipboard.ui.components.ConfigPill

@Composable
fun HomeTab() {
    val viewModel: HomeTabViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selecting = state.selection.active

    SelectionBackHandler(state.selection.count) { viewModel.dispatch(HomeIntent.ClearSelection) }

    ArsenalTabScaffold(title = stringResource(R.string.app_name)) { padding ->
        Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            Column(Modifier.fillMaxSize()) {
                SearchField(onQueryChange = { viewModel.dispatch(HomeIntent.Search(it)) })
                ScopeChips(state.filter.scope) { viewModel.dispatch(HomeIntent.SetScope(it)) }
                val apps = state.appList?.visibleApps
                if (apps == null) {
                    LoadingView()
                } else {
                    AppList(
                        apps = apps,
                        selected = state.selection.snapshot(),
                        onClick = { pkg ->
                            viewModel.dispatch(if (selecting) HomeIntent.ToggleSelect(pkg) else HomeIntent.Open(pkg))
                        },
                        onLongClick = { viewModel.dispatch(HomeIntent.ToggleSelect(it)) },
                    )
                }
            }

            ArsenalSelectionToolbar(
                selectedCount = state.selection.count,
                allSelected = state.allSelected,
                countLabel = { stringResource(R.string.selected_count, it) },
                exitLabel = stringResource(R.string.action_deselect),
                selectAllLabel = stringResource(R.string.action_select_all),
                actionLabel = stringResource(R.string.batch_title),
                onExit = { viewModel.dispatch(HomeIntent.ClearSelection) },
                onToggleSelectAll = { viewModel.dispatch(HomeIntent.ToggleSelectAll) },
                onAction = { viewModel.dispatch(HomeIntent.OpenBatch) },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun SearchField(
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textFieldState = rememberTextFieldState()

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .collect { onQueryChange(it) }
    }

    ArsenalSearchBar(
        textFieldState = textFieldState,
        modifier = modifier,
        expansionMode = SearchExpansionMode.Inline,
        placeholder = stringResource(R.string.apps_search_hint),
        clearContentDescription = stringResource(R.string.action_clear_search),
        inlineContainerColor = ArsenalTokens.colors.surfaceBright,
    )
}

@Composable
private fun ScopeChips(scope: AppScope, onSelect: (AppScope) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = ArsenalTokens.spacing.md, vertical = ArsenalTokens.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(ArsenalTokens.spacing.sm),
    ) {
        FilterChip(
            selected = scope == AppScope.UserOnly,
            onClick = { onSelect(AppScope.UserOnly) },
            label = { Text(stringResource(R.string.apps_scope_user)) },
        )
        FilterChip(
            selected = scope == AppScope.All,
            onClick = { onSelect(AppScope.All) },
            label = { Text(stringResource(R.string.apps_scope_all)) },
        )
    }
}

@Composable
private fun AppList(
    apps: List<AppEntry>,
    selected: Set<String>,
    onClick: (String) -> Unit,
    onLongClick: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ArsenalTokens.spacing.md, end = ArsenalTokens.spacing.md, bottom = LIST_BOTTOM_CLEARANCE),
        verticalArrangement = Arrangement.spacedBy(ArsenalTokens.spacing.xs),
    ) {
        if (apps.isEmpty()) {
            stateItem { fill ->
                EmptyView(
                    icon = Icons.Rounded.Apps,
                    title = stringResource(R.string.apps_empty_title),
                    message = stringResource(R.string.apps_empty_message),
                    modifier = fill.animateItem(),
                )
            }
        }
        itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
            val isSelected = app.packageName in selected
            val color by animateColorAsState(
                if (isSelected) MaterialTheme.colorScheme.secondaryContainer else ArsenalTokens.colors.surfaceBright,
                label = "rowColor",
            )
            Surface(
                shape = groupedItemShape(itemPosition(index, apps.size)),
                color = color,
                modifier = Modifier.animateItem(),
            ) {
                AppRowContent(
                    packageName = app.packageName,
                    label = app.label,
                    selected = isSelected,
                    onClick = { onClick(app.packageName) },
                    onLongClick = { onLongClick(app.packageName) },
                    sharedTransitionId = app.packageName,
                    trailing = {
                        if (app.config.isConfigured) {
                            ConfigPill(app.config)
                        }
                    },
                )
            }
        }
    }
}

private val LIST_BOTTOM_CLEARANCE = 112.dp
