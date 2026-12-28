package com.alisalah.player.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadFromPrefs())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val current: AppSettings get() = _settings.value

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        saveToPrefs(next)
    }

    fun exportJson(): String = _settings.value.toJson()

    fun importJson(json: String): Result<AppSettings> = runCatching {
        val parsed = AppSettings.fromJson(json)
        _settings.value = parsed
        saveToPrefs(parsed)
        parsed
    }

    fun reset() {
        val defaults = AppSettings()
        _settings.value = defaults
        saveToPrefs(defaults)
    }

    private fun loadFromPrefs(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS_JSON, null) ?: return AppSettings()
        return runCatching { AppSettings.fromJson(raw) }.getOrDefault(AppSettings())
    }

    private fun saveToPrefs(settings: AppSettings) {
        prefs.edit().putString(KEY_SETTINGS_JSON, settings.toJson()).apply()
    }

    companion object {
        private const val PREFS_NAME = "alisalah_player_settings"
        private const val KEY_SETTINGS_JSON = "settings_json"
    }
}
