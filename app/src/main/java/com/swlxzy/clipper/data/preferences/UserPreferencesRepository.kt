package com.swlxzy.clipper.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "clipper_settings")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val OUTPUT_TREE_URI = stringPreferencesKey("output_tree_uri")
        val COOKIES_ENABLED = booleanPreferencesKey("cookies_enabled")
        val DEFAULT_RESOLUTION = intPreferencesKey("default_resolution") // 0 = Auto
        val PRECISE_CUT_DEFAULT = booleanPreferencesKey("precise_cut_default")
        val YTDLP_DYNAMIC_VERSION = stringPreferencesKey("ytdlp_dynamic_version")
    }

    val outputTreeUri: Flow<String?> = context.dataStore.data.map { it[Keys.OUTPUT_TREE_URI] }
    val cookiesEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.COOKIES_ENABLED] ?: false }
    val defaultResolution: Flow<Int> = context.dataStore.data.map { it[Keys.DEFAULT_RESOLUTION] ?: 0 }
    val preciseCutDefault: Flow<Boolean> = context.dataStore.data.map { it[Keys.PRECISE_CUT_DEFAULT] ?: false }
    val ytDlpDynamicVersion: Flow<String?> = context.dataStore.data.map { it[Keys.YTDLP_DYNAMIC_VERSION] }

    suspend fun getOutputTreeUri(): String? = outputTreeUri.first()
    suspend fun isCookiesEnabled(): Boolean = cookiesEnabled.first()

    suspend fun setOutputTreeUri(uriString: String?) {
        context.dataStore.edit { prefs ->
            if (uriString == null) {
                prefs.remove(Keys.OUTPUT_TREE_URI)
            } else {
                prefs[Keys.OUTPUT_TREE_URI] = uriString
            }
        }
    }

    suspend fun setCookiesEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.COOKIES_ENABLED] = enabled
        }
    }

    suspend fun setDefaultResolution(height: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_RESOLUTION] = height
        }
    }

    suspend fun setPreciseCutDefault(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PRECISE_CUT_DEFAULT] = enabled
        }
    }

    suspend fun setYtDlpDynamicVersion(version: String?) {
        context.dataStore.edit { prefs ->
            if (version == null) {
                prefs.remove(Keys.YTDLP_DYNAMIC_VERSION)
            } else {
                prefs[Keys.YTDLP_DYNAMIC_VERSION] = version
            }
        }
    }
}
