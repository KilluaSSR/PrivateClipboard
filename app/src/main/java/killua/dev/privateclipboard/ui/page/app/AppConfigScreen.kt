package killua.dev.privateclipboard.ui.page.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import killua.dev.arsenal.core.overlay.SimpleMenuItem
import killua.dev.arsenal.core.overlay.SimpleMenuMode
import killua.dev.arsenal.material.ArsenalTokens
import killua.dev.arsenal.material.components.application.AppHeader
import killua.dev.arsenal.material.components.application.AppPill
import killua.dev.arsenal.material.components.menu.rememberSimpleMenuLauncher
import killua.dev.arsenal.material.templates.basics.ArsenalGroupHeader
import killua.dev.arsenal.material.templates.scaffolds.ArsenalAppDetailScaffold
import killua.dev.arsenal.material.templates.scaffolds.plus
import killua.dev.arsenal.material.templates.settings.groupedItemShape
import killua.dev.arsenal.material.templates.settings.itemPosition
import killua.dev.arsenal.navigation.annotation.NavDestination
import killua.dev.privateclipboard.R
import killua.dev.privateclipboard.domain.model.AccessEvent
import killua.dev.privateclipboard.domain.model.UsageCounts
import killua.dev.privateclipboard.shared.ClipShared.Category
import killua.dev.privateclipboard.ui.components.ClipConfigEditor
import killua.dev.privateclipboard.ui.components.ConfigPill
import killua.dev.privateclipboard.ui.components.formatDateTime
import killua.dev.privateclipboard.ui.components.labelRes

@NavDestination(route = "app_config/{packageName}")
@Composable
fun AppConfigScreen(backStackEntry: NavBackStackEntry) {
    val viewModel: AppConfigViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ArsenalAppDetailScaffold(
        onBack = { viewModel.dispatch(AppConfigIntent.Back) },
        actions = { OverflowMenu(viewModel::dispatch) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding + PaddingValues(start = ArsenalTokens.spacing.md, end = ArsenalTokens.spacing.md, bottom = ArsenalTokens.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(ArsenalTokens.spacing.xs),
        ) {
            item(key = "header") {
                AppHeader(
                    packageName = state.packageName,
                    label = state.label ?: state.packageName,
                    sharedTransitionId = state.packageName,
                ) {
                    AppPill(
                        text = stringResource(R.string.usage_denied_count, state.usage.denied),
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    ConfigPill(state.config)
                }
            }
            item(key = "editor") {
                ClipConfigEditor(
                    config = state.config,
                    onChange = { key, value -> viewModel.dispatch(AppConfigIntent.SetKey(key, value)) },
                )
            }
            item(key = "usage_header") { ArsenalGroupHeader(title = stringResource(R.string.usage_title)) }
            item(key = "usage_chips") {
                CategoryChips(state.usage, state.category) { viewModel.dispatch(AppConfigIntent.SelectCategory(it)) }
            }
            val events = state.visibleEvents
            when {
                events == null -> Unit
                events.isEmpty() -> item(key = "events_empty") {
                    Text(
                        stringResource(R.string.usage_events_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(ArsenalTokens.spacing.md),
                    )
                }
                else -> itemsIndexed(events, key = { _, event -> event.id }) { index, event ->
                    EventRow(event, groupedItemShape(itemPosition(index, events.size)))
                }
            }
        }
    }
}

@Composable
private fun CategoryChips(usage: UsageCounts, selected: Category, onSelect: (Category) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(ArsenalTokens.spacing.sm),
    ) {
        Category.entries.forEach { category ->
            val isSelected = category == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(category) },
                label = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ArsenalTokens.spacing.sm),
                    ) {
                        Text(stringResource(category.labelRes()))
                    }
                },
            )
        }
    }
}

@Composable
private fun EventRow(event: AccessEvent, shape: Shape) {
    val context = LocalContext.current
    val isDenied = event.outcome.isDenied

    Surface(shape = shape, color = ArsenalTokens.colors.surfaceBright, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .heightIn(min = 64.dp)
                .padding(horizontal = ArsenalTokens.spacing.lg, vertical = ArsenalTokens.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ArsenalTokens.spacing.md),
        ) {
            Icon(
                imageVector = if (isDenied) Icons.Outlined.Block else Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = if (isDenied) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = event.content.ifEmpty { stringResource(R.string.usage_content_empty) },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (event.content.isEmpty()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = context.formatDateTime(event.occurredAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDenied) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun OverflowMenu(onIntent: (AppConfigIntent) -> Unit) {
    val launcher = rememberSimpleMenuLauncher()
    var anchor by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val actions = listOf(
        Triple("apply_template", stringResource(R.string.config_menu_apply_template), AppConfigIntent.PickTemplate),
        Triple("reset", stringResource(R.string.config_menu_reset), AppConfigIntent.Reset),
    )
    IconButton(
        onClick = {
            anchor?.let { coordinates ->
                launcher.show(
                    items = actions.map { (id, label, _) -> SimpleMenuItem(id = id, label = label) },
                    anchor = coordinates,
                    mode = SimpleMenuMode.Navigation,
                    onItemClick = { id ->
                        actions.firstOrNull { it.first == id }?.let { onIntent(it.third) }
                    },
                )
            }
        },
        modifier = Modifier.onGloballyPositioned { anchor = it },
    ) {
        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.action_more))
    }
}
