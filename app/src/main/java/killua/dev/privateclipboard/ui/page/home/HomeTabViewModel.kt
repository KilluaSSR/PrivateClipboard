package killua.dev.privateclipboard.ui.page.home

import android.content.Context
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import killua.dev.arsenal.appmanager.AppListState
import killua.dev.arsenal.appmanager.SelectionState
import killua.dev.arsenal.core.coroutine.DispatcherProvider
import killua.dev.arsenal.core.mvvm.BaseViewModel
import killua.dev.arsenal.core.mvvm.UiEffect
import killua.dev.arsenal.core.mvvm.UiIntent
import killua.dev.arsenal.core.mvvm.UiState
import killua.dev.arsenal.core.overlay.OverlayController
import killua.dev.arsenal.navigation.Navigator
import killua.dev.arsenal.navigation.generated.GeneratedRoutes
import killua.dev.arsenal.utils.packages.AppCatalog
import killua.dev.privateclipboard.R
import killua.dev.privateclipboard.domain.ClipConfigRepository
import killua.dev.privateclipboard.domain.TemplateRepository
import killua.dev.privateclipboard.domain.model.AppEntry
import killua.dev.privateclipboard.domain.model.AppFilter
import killua.dev.privateclipboard.domain.model.AppScope
import killua.dev.privateclipboard.domain.model.ClipConfig
import killua.dev.privateclipboard.domain.model.ClipTemplate
import killua.dev.privateclipboard.domain.usecase.FilterApps
import killua.dev.privateclipboard.ui.components.BatchActionsSheet
import killua.dev.privateclipboard.ui.components.TemplatePickerSheet
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

data class HomeState(
    val appList: AppListState<AppEntry>? = null,
    val filter: AppFilter = AppFilter(),
    val selection: SelectionState<String> = SelectionState(),
    val templates: List<ClipTemplate> = emptyList(),
) : UiState {
    val visiblePackages get() = appList?.visibleApps.orEmpty().map { it.packageName }
    val allSelected get() = selection.active && selection.allVisibleSelected(visiblePackages)

    internal fun withResults(query: AppFilter, list: AppListState<AppEntry>): HomeState {
        if (filter != query) return this
        return copy(
            appList = list,
            selection = if (selection.active) {
                selection.retainAvailable(list.visibleApps.mapTo(hashSetOf()) { it.packageName })
            } else selection,
        )
    }
}

sealed interface HomeIntent : UiIntent {
    data class Search(val query: String) : HomeIntent
    data class SetScope(val scope: AppScope) : HomeIntent
    data class Open(val packageName: String) : HomeIntent
    data class ToggleSelect(val packageName: String) : HomeIntent
    data object ToggleSelectAll : HomeIntent
    data object ClearSelection : HomeIntent
    data object OpenBatch : HomeIntent
    data class BatchSet(val key: String, val value: Boolean) : HomeIntent
    data object BatchPickTemplate : HomeIntent
    data class BatchApplyTemplate(val template: ClipTemplate, val targets: Set<String>) : HomeIntent
    data object BatchReset : HomeIntent
    data class ConfirmBatchReset(val targets: Set<String>) : HomeIntent
    data object ManageTemplates : HomeIntent
}

sealed interface HomeEffect : UiEffect

@HiltViewModel
class HomeTabViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    catalog: AppCatalog<AppEntry>,
    private val configs: ClipConfigRepository,
    private val templates: TemplateRepository,
    private val navigator: Navigator,
    private val overlay: OverlayController,
    filterApps: FilterApps,
    dispatchers: DispatcherProvider,
) : BaseViewModel<HomeState, HomeIntent, HomeEffect>(HomeState()) {

    init {
        templates.observeAll().launchInScope { setState { copy(templates = it) } }
        combine(catalog.apps, uiState.map { it.filter }.distinctUntilChanged()) { apps, filter ->
            filter to AppListState(apps, filterApps(apps, filter))
        }.flowOn(dispatchers.default).launchInScope { (filter, list) ->
            setState { withResults(filter, list) }
        }
    }

    override suspend fun handleIntent(intent: HomeIntent) {
        when (intent) {
            is HomeIntent.Search -> setState { copy(filter = filter.copy(query = intent.query)) }
            is HomeIntent.SetScope -> setState { copy(filter = filter.copy(scope = intent.scope)) }
            is HomeIntent.Open -> navigator.navigate(GeneratedRoutes.appConfigScreen(intent.packageName))
            is HomeIntent.ToggleSelect -> setState {
                copy(selection = selection.toggle(intent.packageName))
            }
            HomeIntent.ToggleSelectAll -> setState {
                copy(selection = selection.toggleAllVisible(visiblePackages))
            }
            HomeIntent.ClearSelection -> setState { copy(selection = selection.clear()) }
            HomeIntent.OpenBatch -> openBatchSheet()
            is HomeIntent.BatchSet -> {
                val targets = currentState.selection.snapshot()
                setState { copy(selection = selection.clear()) }
                configs.setKey(targets, intent.key, intent.value)
                overlay.snackbar(context.getString(R.string.batch_done, targets.size))
            }
            HomeIntent.BatchPickTemplate -> {
                val targets = currentState.selection.snapshot()
                overlay.bottomSheet { dismiss ->
                    TemplatePickerSheet(
                        templates = currentState.templates,
                        onPick = {
                            dismiss()
                            dispatch(HomeIntent.BatchApplyTemplate(it, targets))
                        },
                        onManage = {
                            dismiss()
                            dispatch(HomeIntent.ManageTemplates)
                        },
                    )
                }
            }
            is HomeIntent.BatchApplyTemplate -> {
                configs.apply(intent.targets, intent.template.config)
                setState { copy(selection = selection.clear()) }
                overlay.snackbar(context.getString(R.string.template_applied_many, intent.template.name, intent.targets.size))
            }
            HomeIntent.BatchReset -> {
                val targets = currentState.selection.snapshot()
                overlay.dialog(
                    title = context.getString(R.string.batch_reset_title),
                    message = context.getString(R.string.batch_reset_message, targets.size),
                    confirmLabel = context.getString(R.string.action_confirm),
                    dismissLabel = context.getString(R.string.action_cancel),
                    onConfirm = { dispatch(HomeIntent.ConfirmBatchReset(targets)) },
                )
            }
            is HomeIntent.ConfirmBatchReset -> {
                configs.apply(intent.targets, ClipConfig.Default)
                setState { copy(selection = selection.clear()) }
            }
            HomeIntent.ManageTemplates -> navigator.navigate(GeneratedRoutes.TEMPLATES_SCREEN)
        }
    }

    private fun openBatchSheet() {
        val count = currentState.selection.count
        if (count == 0) return
        overlay.bottomSheet { dismiss ->
            BatchActionsSheet(
                selectedCount = count,
                onSet = { key, value ->
                    dismiss()
                    dispatch(HomeIntent.BatchSet(key, value))
                },
                // Swap the content in place: dismissing first would let the hide animation clear the picker.
                onApplyTemplate = { dispatch(HomeIntent.BatchPickTemplate) },
                onReset = {
                    dismiss()
                    dispatch(HomeIntent.BatchReset)
                },
            )
        }
    }
}
