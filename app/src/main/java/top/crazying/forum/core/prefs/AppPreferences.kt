package top.crazying.forum.core.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import top.crazying.forum.core.ui.theme.YjThemeMode

private val Context.dataStore by preferencesDataStore(name = "yj_prefs")

class AppPreferences(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme_mode")
    private val termsKey = stringPreferencesKey("terms_accepted_version")

    val themeMode: Flow<YjThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[themeKey]) {
            "light" -> YjThemeMode.Light
            "dark" -> YjThemeMode.Dark
            else -> YjThemeMode.System
        }
    }

    val termsVersion: Flow<String?> = context.dataStore.data.map { it[termsKey] }

    suspend fun setThemeMode(mode: YjThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[themeKey] = when (mode) {
                YjThemeMode.Light -> "light"
                YjThemeMode.Dark -> "dark"
                YjThemeMode.System -> "system"
            }
        }
    }

    suspend fun acceptTerms(version: String) {
        context.dataStore.edit { it[termsKey] = version }
    }

    companion object {
        const val TERMS_VERSION = "2026-11-07"
    }
}
