package com.albis.yt2mp.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.albis.yt2mp.BuildConfig
import com.albis.yt2mp.ui.theme.ThemePref
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

/**
 * Where a finished download is filed.
 *
 * The difference is which MediaStore collection the file lands in, and that is
 * what decides whether a music player finds it. [FILES_ONLY] puts it in
 * Downloads, where players rarely look. The other two put audio into the Music
 * collection, which every player scans — MYT is the exception: its own code
 * never scans the folder, so it only ever lists what it downloaded itself, and
 * nothing we do makes our file appear there.
 */
object SaveLocation {
    /** Downloads/yt2mp only. Shows up in Files, not usually in music apps. */
    const val FILES_ONLY = "files"

    /** Audio also into the Music library so players list it; video to Downloads. */
    const val MUSIC_AND_FILES = "music_and_files"

    /**
     * Same as [MUSIC_AND_FILES] plus a plain copy in a top-level Music/yt2mp
     * folder, for players that browse folders directly. Named "players" in the
     * UI, not "MYT", because MYT itself will not list it.
     */
    const val PLAYERS_MUSIC_FILES = "players_music_files"
}

data class Settings(
    val theme: ThemePref = ThemePref.Dark,
    val defaultAudio: String = "m4a",
    val saveLocation: String = SaveLocation.MUSIC_AND_FILES,
    val aiEndpoint: String = BuildConfig.AI_ENDPOINT,
    val videoCodec: String = "h264",
    val keepHistory: Boolean = true,
    val checkOnStart: Boolean = true,
    /** The person's own Groq key. Empty means the shared service is used. */
    val groqKey: String = "",
    /** Epoch millis of each AI search made on the shared service, last 24h. */
    val aiUses: List<Long> = emptyList(),
)

class SettingsStore(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme")
    private val audioKey = stringPreferencesKey("default_audio")
    private val saveLocationKey = stringPreferencesKey("save_location")
    private val endpointKey = stringPreferencesKey("ai_endpoint")
    private val codecKey = stringPreferencesKey("video_codec")
    private val keepHistoryKey = stringPreferencesKey("keep_history")
    private val checkOnStartKey = stringPreferencesKey("check_on_start")
    private val groqKeyKey = stringPreferencesKey("groq_key")
    private val aiUsesKey = stringPreferencesKey("ai_uses")
    private val installKey = stringPreferencesKey("install_id")

    val settings: Flow<Settings> = context.dataStore.data.map { prefs ->
        Settings(
            theme = runCatching { ThemePref.valueOf(prefs[themeKey] ?: "") }
                .getOrDefault(ThemePref.Dark),
            defaultAudio = prefs[audioKey] ?: "m4a",
            saveLocation = prefs[saveLocationKey] ?: SaveLocation.MUSIC_AND_FILES,
            aiEndpoint = prefs[endpointKey] ?: BuildConfig.AI_ENDPOINT,
            videoCodec = prefs[codecKey] ?: "h264",
            keepHistory = prefs[keepHistoryKey] != "false",
            checkOnStart = prefs[checkOnStartKey] != "false",
            groqKey = prefs[groqKeyKey].orEmpty(),
            aiUses = prefs[aiUsesKey].orEmpty().split(',').mapNotNull { it.toLongOrNull() },
        )
    }

    suspend fun setTheme(pref: ThemePref) =
        context.dataStore.edit { it[themeKey] = pref.name }.let { }

    suspend fun setDefaultAudio(id: String) =
        context.dataStore.edit { it[audioKey] = id }.let { }

    suspend fun setSaveLocation(id: String) =
        context.dataStore.edit { it[saveLocationKey] = id }.let { }

    /**
     * The anonymous id the search service counts the daily allowance against.
     * Made once and kept; it identifies the install, never the person.
     */
    suspend fun installId(): String {
        val existing = context.dataStore.data.map { it[installKey] }.first()
        if (existing != null) return existing
        val fresh = java.util.UUID.randomUUID().toString()
        context.dataStore.edit { it[installKey] = fresh }
        return fresh
    }

    suspend fun setKeepHistory(on: Boolean) =
        context.dataStore.edit { it[keepHistoryKey] = on.toString() }.let { }

    suspend fun setCheckOnStart(on: Boolean) =
        context.dataStore.edit { it[checkOnStartKey] = on.toString() }.let { }

    suspend fun setGroqKey(key: String) =
        context.dataStore.edit { it[groqKeyKey] = key.trim() }.let { }

    suspend fun setAiUses(uses: List<Long>) =
        context.dataStore.edit { it[aiUsesKey] = uses.joinToString(",") }.let { }

    suspend fun setVideoCodec(id: String) =
        context.dataStore.edit { it[codecKey] = id }.let { }

    suspend fun setAiEndpoint(url: String) =
        context.dataStore.edit { it[endpointKey] = url.trim() }.let { }
}
