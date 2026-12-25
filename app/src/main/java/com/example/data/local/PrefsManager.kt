package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.FitMode
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.streamXPrefs: DataStore<Preferences> by preferencesDataStore(name = "streamx_prefs")

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val autoplay: Boolean = true,
    val resumePlayback: Boolean = true,
    val autoRefreshOnLaunch: Boolean = false,
    val lockLandscape: Boolean = true,
    val tvListView: Boolean = false,
    val fitMode: FitMode = FitMode.FIT,
    val showXtreamInNav: Boolean = true,
    val tmdbApiKey: String = "",
    val lastPlayingId: String = "",
    val lastPlayingTitle: String = "",
    val lastPlayingLogo: String = "",
    val lastPlayingUrl: String = "",
    val lastPlayingKind: String = "",
)

class PrefsManager(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val AUTOPLAY = booleanPreferencesKey("autoplay")
        val RESUME = booleanPreferencesKey("resume_playback")
        val AUTO_REFRESH = booleanPreferencesKey("auto_refresh")
        val LOCK_LANDSCAPE = booleanPreferencesKey("lock_landscape")
        val TV_LIST_VIEW = booleanPreferencesKey("tv_list_view")
        val FIT_MODE = stringPreferencesKey("fit_mode")
        val SHOW_XTREAM_NAV = booleanPreferencesKey("show_xtream_nav")
        val TMDB_KEY = stringPreferencesKey("tmdb_api_key")
        val NP_ID = stringPreferencesKey("np_id")
        val NP_TITLE = stringPreferencesKey("np_title")
        val NP_LOGO = stringPreferencesKey("np_logo")
        val NP_URL = stringPreferencesKey("np_url")
        val NP_KIND = stringPreferencesKey("np_kind")
    }

    val prefsFlow: Flow<UserPreferences> = context.streamXPrefs.data.map { p ->
        UserPreferences(
            themeMode = AppThemeMode.fromId(p[Keys.THEME]),
            autoplay = p[Keys.AUTOPLAY] ?: true,
            resumePlayback = p[Keys.RESUME] ?: true,
            autoRefreshOnLaunch = p[Keys.AUTO_REFRESH] ?: false,
            lockLandscape = p[Keys.LOCK_LANDSCAPE] ?: true,
            tvListView = p[Keys.TV_LIST_VIEW] ?: false,
            fitMode = FitMode.fromId(p[Keys.FIT_MODE]),
            showXtreamInNav = p[Keys.SHOW_XTREAM_NAV] ?: true,
            tmdbApiKey = p[Keys.TMDB_KEY].orEmpty(),
            lastPlayingId = p[Keys.NP_ID].orEmpty(),
            lastPlayingTitle = p[Keys.NP_TITLE].orEmpty(),
            lastPlayingLogo = p[Keys.NP_LOGO].orEmpty(),
            lastPlayingUrl = p[Keys.NP_URL].orEmpty(),
            lastPlayingKind = p[Keys.NP_KIND].orEmpty(),
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) = context.streamXPrefs.edit { it[Keys.THEME] = mode.id }
    suspend fun setAutoplay(enabled: Boolean) = context.streamXPrefs.edit { it[Keys.AUTOPLAY] = enabled }
    suspend fun setResumePlayback(enabled: Boolean) = context.streamXPrefs.edit { it[Keys.RESUME] = enabled }
    suspend fun setAutoRefresh(enabled: Boolean) = context.streamXPrefs.edit { it[Keys.AUTO_REFRESH] = enabled }
    suspend fun setLockLandscape(enabled: Boolean) = context.streamXPrefs.edit { it[Keys.LOCK_LANDSCAPE] = enabled }
    suspend fun setTvListView(enabled: Boolean) = context.streamXPrefs.edit { it[Keys.TV_LIST_VIEW] = enabled }
    suspend fun setFitMode(mode: FitMode) = context.streamXPrefs.edit { it[Keys.FIT_MODE] = mode.id }
    suspend fun setShowXtreamInNav(show: Boolean) = context.streamXPrefs.edit { it[Keys.SHOW_XTREAM_NAV] = show }
    suspend fun setTmdbApiKey(key: String) = context.streamXPrefs.edit { it[Keys.TMDB_KEY] = key.trim() }

    suspend fun setNowPlaying(id: String, title: String, logo: String, url: String, kind: String) {
        context.streamXPrefs.edit {
            it[Keys.NP_ID] = id
            it[Keys.NP_TITLE] = title
            it[Keys.NP_LOGO] = logo
            it[Keys.NP_URL] = url
            it[Keys.NP_KIND] = kind
        }
    }

    suspend fun clearAll() {
        context.streamXPrefs.edit { it.clear() }
    }
}
