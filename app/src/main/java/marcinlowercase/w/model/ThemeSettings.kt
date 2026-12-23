package marcinlowercase.w.model

import kotlinx.serialization.Serializable

@Serializable
data class ThemeSettings(
    val themeModeKey: String = KeyboardThemeMode.SYSTEM.key,
    val highlightColorLong: Long = 0xFF001FFFL,
    val roundCornerEnabled: Boolean = false
) {
    val themeMode: KeyboardThemeMode
        get() = KeyboardThemeMode.entries.find { it.key == themeModeKey } ?: KeyboardThemeMode.SYSTEM
}
