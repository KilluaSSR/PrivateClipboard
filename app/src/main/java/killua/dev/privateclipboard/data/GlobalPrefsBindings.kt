package killua.dev.privateclipboard.data

import android.content.Context
import com.highcapable.yukihookapi.hook.factory.prefs
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import killua.dev.arsenal.core.coroutine.DispatcherProvider
import killua.dev.arsenal.data.settings.SettingBinding
import killua.dev.arsenal.data.settings.SettingWriter
import killua.dev.privateclipboard.shared.ClipShared

@Module
@InstallIn(SingletonComponent::class)
object GlobalPrefsBindings {

    @Provides
    @IntoSet
    fun askTimeout(
        @ApplicationContext context: Context,
        dispatchers: DispatcherProvider,
    ): SettingBinding<*> = SettingWriter<Int>(dispatchers) { key, seconds ->
        context.prefs(ClipShared.GLOBAL_PREFS).edit { putInt(key, seconds) }
    }.bind(AppSettings.askTimeout, ClipShared.GLOBAL_ASK_TIMEOUT_SEC) { it.seconds }
}
