package chat.stoat.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.Font
import chat.stoat.core.model.settings.UserInterfaceFont

actual fun systemSupportsDynamicColors(): Boolean = false

actual fun getDefaultFont(): UserInterfaceFont = UserInterfaceFont.Default

@Composable
actual fun dynamicColorScheme(dark: Boolean): ColorScheme =
    error("Dynamic colour is not available on desktop")

@Composable
internal actual fun SystemBarAppearance(isDark: Boolean) = Unit

internal actual val monospaceFallbackFonts: List<Font> = emptyList()
