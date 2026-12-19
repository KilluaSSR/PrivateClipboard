package killua.dev.privateclipboard.data

import android.content.Context
import killua.dev.arsenal.appmanager.auto.NewAppHandler
import killua.dev.arsenal.appmanager.auto.NewAppInfo
import killua.dev.arsenal.data.settings.SettingsStore
import killua.dev.arsenal.spi.annotation.SpiImpl
import killua.dev.privateclipboard.domain.ClipConfigRepository
import javax.inject.Inject

@SpiImpl
class NewAppGuardHandler @Inject constructor(
    private val store: SettingsStore,
    private val configs: ClipConfigRepository,
) : NewAppHandler {
    override suspend fun onNewAppInstalled(context: Context, app: NewAppInfo) {
        if (app.applicationInfo == null || app.isSystemApp) return
        store.awaitLoaded()
        if (!store.get(AppSettings.guardNewApps)) return

        configs.update(app.packageName) { it.copy(guardRead = true, guardWrite = true) }
    }
}
