package marcinlowercase.w.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import marcinlowercase.w.model.KeyboardThemeMode

enum class SystemFontStyle(val key: String, val label: String) {
    MONOSPACE("monospace", "monospace"),
    SANS("sans", "sans"),
    SERIF("serif", "serif")
}

val Context.dataStore by preferencesDataStore(name = "keyboard_preferences")

class KeyboardPreferences(private val context: Context) {

    companion object {
        val KEY_BOTTOM_PADDING = intPreferencesKey("bottom_chin_padding")
        val KEY_LAYOUT_CONFIG_JSON = stringPreferencesKey("layout_config_json")
        val KEY_HIGHLIGHT_COLOR = androidx.datastore.preferences.core.longPreferencesKey("highlight_color_long")
        val KEY_CUSTOM_FONT_PATH = stringPreferencesKey("custom_font_path")
        val KEY_CUSTOM_FONT_NAME = stringPreferencesKey("custom_font_name")
        val KEY_SYSTEM_FONT_STYLE = stringPreferencesKey("system_font_style")
        val KEY_SOUND_ENABLED = androidx.datastore.preferences.core.booleanPreferencesKey("sound_on_keypress")
        val KEY_OUTSYNC_ENABLED = androidx.datastore.preferences.core.booleanPreferencesKey("outsync_enabled")
        val KEY_ROUND_CORNER_ENABLED = androidx.datastore.preferences.core.booleanPreferencesKey("round_corner_enabled")
        val KEY_THEME_MODE = stringPreferencesKey("keyboard_theme_mode")
        val KEY_SETTINGS_SHORTCUT = stringPreferencesKey("settings_shortcut")
        val KEY_LANGUAGE_SWITCH_SHORTCUT = stringPreferencesKey("language_switch_shortcut")
        val KEY_PORTRAIT_KEY_HEIGHT = intPreferencesKey("portrait_key_height_dp")
        val KEY_LANDSCAPE_KEY_HEIGHT = intPreferencesKey("landscape_key_height_dp")
        val KEY_ONBOARDING_COMPLETED = androidx.datastore.preferences.core.booleanPreferencesKey("onboarding_completed")
    }

    val bottomPaddingDp: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[KEY_BOTTOM_PADDING] ?: 32
    }

    suspend fun setBottomPaddingDp(paddingDp: Int) {
        context.dataStore.edit { preferences ->
            preferences[KEY_BOTTOM_PADDING] = paddingDp
        }
    }

    val portraitKeyHeightDp: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[KEY_PORTRAIT_KEY_HEIGHT] ?: 53
    }

    suspend fun setPortraitKeyHeightDp(heightDp: Int) {
        context.dataStore.edit { preferences ->
            preferences[KEY_PORTRAIT_KEY_HEIGHT] = heightDp
        }
    }

    val landscapeKeyHeightDp: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[KEY_LANDSCAPE_KEY_HEIGHT] ?: 38
    }

    suspend fun setLandscapeKeyHeightDp(heightDp: Int) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LANDSCAPE_KEY_HEIGHT] = heightDp
        }
    }

    val highlightColorLong: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[KEY_HIGHLIGHT_COLOR] ?: 0xFF001FFFL
    }

    suspend fun setHighlightColorLong(colorValue: Long) {
        context.dataStore.edit { preferences ->
            preferences[KEY_HIGHLIGHT_COLOR] = colorValue
        }
    }

    val customFontPath: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_CUSTOM_FONT_PATH]
    }

    val customFontName: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_CUSTOM_FONT_NAME]
    }

    suspend fun setCustomFont(path: String?, name: String?) {
        context.dataStore.edit { preferences ->
            if (path == null) {
                preferences.remove(KEY_CUSTOM_FONT_PATH)
                preferences.remove(KEY_CUSTOM_FONT_NAME)
            } else {
                preferences[KEY_CUSTOM_FONT_PATH] = path
                preferences[KEY_CUSTOM_FONT_NAME] = name ?: "custom font"
            }
        }
    }

    val systemFontStyle: Flow<SystemFontStyle> = context.dataStore.data.map { preferences ->
        val stored = preferences[KEY_SYSTEM_FONT_STYLE]
        SystemFontStyle.entries.find { it.key == stored } ?: SystemFontStyle.MONOSPACE
    }

    suspend fun setSystemFontStyle(style: SystemFontStyle) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SYSTEM_FONT_STYLE] = style.key
            preferences.remove(KEY_CUSTOM_FONT_PATH)
            preferences.remove(KEY_CUSTOM_FONT_NAME)
        }
    }

    val soundEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_SOUND_ENABLED] ?: true
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SOUND_ENABLED] = enabled
        }
    }

    val outsyncEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_OUTSYNC_ENABLED] ?: true
    }

    suspend fun setOutsyncEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_OUTSYNC_ENABLED] = enabled
        }
    }

    val roundCornerEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ROUND_CORNER_ENABLED] ?: false
    }

    suspend fun setRoundCornerEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ROUND_CORNER_ENABLED] = enabled
        }
    }

    val themeMode: Flow<KeyboardThemeMode> = context.dataStore.data.map { preferences ->
        val stored = preferences[KEY_THEME_MODE]
        KeyboardThemeMode.entries.find { it.key == stored } ?: KeyboardThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: KeyboardThemeMode) {
        context.dataStore.edit { preferences ->
            preferences[KEY_THEME_MODE] = mode.key
        }
    }

    val settingsShortcut: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_SETTINGS_SHORTCUT] ?: "Ctrl+Alt+Shift+,"
    }

    suspend fun setSettingsShortcut(shortcut: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SETTINGS_SHORTCUT] = shortcut
        }
    }

    val languageSwitchShortcut: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_LANGUAGE_SWITCH_SHORTCUT] ?: "Ctrl+Shift+q"
    }

    suspend fun setLanguageSwitchShortcut(shortcut: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LANGUAGE_SWITCH_SHORTCUT] = shortcut
        }
    }


    val layoutConfigJson: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_LAYOUT_CONFIG_JSON]
    }

    suspend fun setLayoutConfigJson(json: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LAYOUT_CONFIG_JSON] = json
        }
    }

    suspend fun clearLayoutConfigJson() {
        context.dataStore.edit { preferences ->
            preferences.remove(KEY_LAYOUT_CONFIG_JSON)
        }
    }

    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ONBOARDING_COMPLETED] ?: false
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_COMPLETED] = completed
        }
    }
}