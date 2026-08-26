package com.albis.yt2mp.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.albis.yt2mp.BuildConfig
import com.albis.yt2mp.ui.theme.ThemePref
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

data class Settings(
    val theme: ThemePref = ThemePref.Dark,
    val defaultAudio: String = "m4a",
    val aiEndpoint: String = BuildConfig.AI_ENDPOINT,
)

class SettingsStore(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme")
    private val audioKey = stringPreferencesKey("default_audio")
    private val endpointKey = stringPreferencesKey("ai_endpoint")

    val settings: Flow<Settings> = context.dataStore.data.map { prefs ->
        Settings(
            theme = runCatching { ThemePref.valueOf(prefs[themeKey] ?: "") }
                .getOrDefault(ThemePref.Dark),
            defaultAudio = prefs[audioKey] ?: "m4a",
            aiEndpoint = prefs[endpointKey] ?: BuildConfig.AI_ENDPOINT,
        )
    }

    suspend fun setTheme(pref: ThemePref) =
        context.dataStore.edit { it[themeKey] = pref.name }.let { }

    suspend fun setDefaultAudio(id: String) =
        context.dataStore.edit { it[audioKey] = id }.let { }

    suspend fun setAiEndpoint(url: String) =
        context.dataStore.edit { it[endpointKey] = url.trim() }.let { }
}
