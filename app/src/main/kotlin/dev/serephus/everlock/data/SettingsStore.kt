package dev.serephus.everlock.data

import android.content.Context
import androidx.core.content.edit

enum class ThemeMode {
    System,
    Light,
    Dark,
}

interface SettingsStore {
    fun themeMode(): ThemeMode
    fun setThemeMode(mode: ThemeMode)

    fun confirmUnlock(): Boolean
    fun setConfirmUnlock(value: Boolean)

    fun hapticOnSuccess(): Boolean
    fun setHapticOnSuccess(value: Boolean)
}

class PrefsSettingsStore(context: Context) : SettingsStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun themeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME, null) ?: return ThemeMode.System
        return runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.System)
    }

    override fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME, mode.name) }
    }

    override fun confirmUnlock(): Boolean = prefs.getBoolean(KEY_CONFIRM_UNLOCK, false)

    override fun setConfirmUnlock(value: Boolean) {
        prefs.edit { putBoolean(KEY_CONFIRM_UNLOCK, value) }
    }

    override fun hapticOnSuccess(): Boolean = prefs.getBoolean(KEY_HAPTIC, true)

    override fun setHapticOnSuccess(value: Boolean) {
        prefs.edit { putBoolean(KEY_HAPTIC, value) }
    }

    private companion object {
        const val PREFS_NAME = "everlock_settings"
        const val KEY_THEME = "theme_mode"
        const val KEY_CONFIRM_UNLOCK = "confirm_unlock"
        const val KEY_HAPTIC = "haptic_on_success"
    }
}
