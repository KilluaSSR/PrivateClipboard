package killua.dev.privateclipboard

import killua.dev.arsenal.appmanager.AppListState
import killua.dev.arsenal.appmanager.SelectionState
import killua.dev.privateclipboard.data.repository.mergeConfigs
import killua.dev.privateclipboard.domain.model.AppEntry
import killua.dev.privateclipboard.domain.model.AppFilter
import killua.dev.privateclipboard.domain.model.ClipConfig
import killua.dev.privateclipboard.ui.page.home.HomeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class BatchSelectionTest {
    @Test fun filteringDropsHiddenKeysAndIgnoresLateResults() {
        val apps = listOf(AppEntry("a", "A", false), AppEntry("b", "B", false))
        val state = HomeState(
            appList = AppListState(apps),
            filter = AppFilter(query = "a"),
            selection = SelectionState(listOf("a", "b")),
        )
        val filtered = state.withResults(state.filter, AppListState(apps, apps.take(1)))
        assertEquals(setOf("a"), filtered.selection.snapshot())
        assertSame(filtered, filtered.withResults(AppFilter(), AppListState(apps)))
        assertEquals(emptySet<String>(), filtered.withResults(state.filter, AppListState(apps, emptyList())).selection.snapshot())
    }

    @Test fun resetRemovesOnlyResetKeysAndKeepsOldSnapshotIntact() {
        val before = mapOf("a" to ClipConfig.GuardAll, "b" to ClipConfig.GuardAll)
        val after = before.mergeConfigs(mapOf("a" to ClipConfig.Default, "c" to ClipConfig(blockRead = true)))
        assertEquals(mapOf("b" to ClipConfig.GuardAll, "c" to ClipConfig(blockRead = true)), after)
        assertEquals(setOf("a", "b"), before.keys)
    }
}
