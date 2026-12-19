package killua.dev.privateclipboard.data

import android.content.Context
import com.highcapable.yukihookapi.hook.factory.prefs
import killua.dev.arsenal.appmanager.auto.NewAppHandler
import killua.dev.arsenal.appmanager.auto.NewAppInfo
import killua.dev.arsenal.appmanager.auto.NewAppPolicy
import killua.dev.arsenal.appmanager.auto.SkipReason
import killua.dev.arsenal.appmanager.auto.skipNewApp
import killua.dev.arsenal.data.settings.SettingsStore
import killua.dev.arsenal.spi.annotation.SpiImpl
import killua.dev.privateclipboard.domain.ClipConfigRepository
import javax.inject.Inject

@SpiImpl
class NewAppGuardHandler @Inject constructor(
    private val store: SettingsStore,
    private val configs: ClipConfigRepository,
) : NewAppHandler {
    override val policy = NewAppPolicy(
        includeSystemApps = false,
        enabled = store.loadedGate(AppSettings.guardNewApps),
    )

    override suspend fun onNewAppInstalled(context: Context, app: NewAppInfo) {
        configs.update(app.packageName) {
            // Check under the repository write lock. Explicit all-off edits also persist keys.
            if (it.isConfigured || context.prefs(app.packageName).all().isNotEmpty()) {
                skipNewApp(SkipReason.ALREADY_CONFIGURED)
            }
            it.copy(guardRead = true, guardWrite = true)
        }
    }
}
