package killua.dev.privateclipboard.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource
import killua.dev.arsenal.material.colors.ArsenalTheme
import killua.dev.arsenal.material.colors.ArsenalThemeMode
import killua.dev.privateclipboard.R
import killua.dev.privateclipboard.data.ThemeMode

@Composable
fun PrivateClipboardTheme(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    transparentBackground: Boolean = false,
    content: @Composable () -> Unit,
) {
    ArsenalTheme(
        seed = colorResource(R.color.brand_seed),
        themeMode = when (themeMode) {
            ThemeMode.System -> ArsenalThemeMode.System
            ThemeMode.Light -> ArsenalThemeMode.Light
            ThemeMode.Dark -> ArsenalThemeMode.Dark
        },
        dynamicColor = dynamicColor,
        transparentBackground = transparentBackground,
        content = content,
    )
}
