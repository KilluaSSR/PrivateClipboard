package killua.dev.privateclipboard.domain.usecase

import javax.inject.Inject
import killua.dev.arsenal.appmanager.AppQuery
import killua.dev.arsenal.appmanager.AppSort
import killua.dev.arsenal.appmanager.appLabelComparator
import killua.dev.arsenal.appmanager.appTextMatches
import killua.dev.arsenal.appmanager.applyAppQuery
import killua.dev.privateclipboard.domain.model.AppEntry
import killua.dev.privateclipboard.domain.model.AppFilter
import killua.dev.privateclipboard.domain.model.AppScope

class FilterApps @Inject constructor() {

    operator fun invoke(apps: List<AppEntry>, filter: AppFilter): List<AppEntry> {
        val query = AppQuery<AppEntry>(
            text = filter.query,
            predicates = listOf({ app -> filter.scope == AppScope.All || !app.isSystemApp }),
            comparator = AppSort.PriorityFirst.comparator(appLabelComparator<AppEntry> { it.label }) {
                it.config.isConfigured
            },
        )
        return apps.applyAppQuery(query) { app, text ->
            appTextMatches(text, app.label, app.packageName)
        }
    }
}
