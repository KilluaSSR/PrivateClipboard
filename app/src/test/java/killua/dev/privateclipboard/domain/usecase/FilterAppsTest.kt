package killua.dev.privateclipboard.domain.usecase

import killua.dev.privateclipboard.domain.model.AppEntry
import killua.dev.privateclipboard.domain.model.AppFilter
import killua.dev.privateclipboard.domain.model.AppScope
import killua.dev.privateclipboard.domain.model.ClipConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterAppsTest {
    @Test fun configuredAppsLeadWithinScopeAndSearchMatchesPackageOrLabel() {
        val a = AppEntry("pkg.one", "Alpha", false)
        val b = AppEntry("pkg.two", "Beta", true, ClipConfig(blockRead = true))
        val c = AppEntry("pkg.three", "Cat", false, ClipConfig(guardWrite = true))
        val apps = listOf(c, a, b)
        val filter = FilterApps()
        assertEquals(listOf(c, a), filter(apps, AppFilter()))
        assertEquals(listOf(b, c, a), filter(apps, AppFilter(AppScope.All, " PKG ")))
        assertEquals(listOf(a), filter(apps, AppFilter(query = "AlP")))
    }
}
