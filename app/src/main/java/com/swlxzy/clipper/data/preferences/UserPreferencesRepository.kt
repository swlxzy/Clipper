package com.swlxzy.clipper.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.swlxzy.clipper.data.model.QualityMode
import com.swlxzy.clipper.data.model.RecentClipItem
import com.swlxzy.clipper.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "clipper_settings")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val OUTPUT_TREE_URI = stringPreferencesKey("output_tree_uri")
        val COOKIES_ENABLED = booleanPreferencesKey("cookies_enabled")
        val QUALITY_MODE = intPreferencesKey("quality_mode")
        val DEFAULT_MANUAL_HEIGHT = intPreferencesKey("default_manual_height")
        val THEME_MODE = intPreferencesKey("theme_mode")
        val PRECISE_CUT_DEFAULT = booleanPreferencesKey("precise_cut_default")
        val YTDLP_DYNAMIC_VERSION = stringPreferencesKey("ytdlp_dynamic_version")
        val RECENT_CLIPS_JSON = stringPreferencesKey("recent_clips_json")
    }

    val outputTreeUri: Flow<String?> = context.dataStore.data.map { it[Keys.OUTPUT_TREE_URI] }
    val cookiesEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.COOKIES_ENABLED] ?: false }
    val qualityMode: Flow<QualityMode> = context.dataStore.data.map {
        QualityMode.fromCode(it[Keys.QUALITY_MODE] ?: QualityMode.AUTO_BEST.code)
    }
    val defaultManualHeight: Flow<Int> = context.dataStore.data.map { it[Keys.DEFAULT_MANUAL_HEIGHT] ?: 1080 }
    val themeMode: Flow<ThemeMode> = context.dataStore.data.map {
        ThemeMode.fromCode(it[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.code)
    }
    val preciseCutDefault: Flow<Boolean> = context.dataStore.data.map { it[Keys.PRECISE_CUT_DEFAULT] ?: false }
    val ytDlpDynamicVersion: Flow<String?> = context.dataStore.data.map { it[Keys.YTDLP_DYNAMIC_VERSION] }
    val recentClips: Flow<List<RecentClipItem>> = context.dataStore.data.map { prefs ->
        parseRecentClips(prefs[Keys.RECENT_CLIPS_JSON])
    }

    suspend fun getOutputTreeUri(): String? = outputTreeUri.first()
    suspend fun isCookiesEnabled(): Boolean = cookiesEnabled.first()
    suspend fun getQualityMode(): QualityMode = qualityMode.first()
    suspend fun getDefaultManualHeight(): Int = defaultManualHeight.first()
    suspend fun getThemeMode(): ThemeMode = themeMode.first()

    suspend fun setOutputTreeUri(uriString: String?) {
        context.dataStore.edit { prefs ->
            if (uriString == null) prefs.remove(Keys.OUTPUT_TREE_URI)
            else prefs[Keys.OUTPUT_TREE_URI] = uriString
        }
    }

    suspend fun setCookiesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COOKIES_ENABLED] = enabled }
    }

    suspend fun setQualityMode(mode: QualityMode) {
        context.dataStore.edit { it[Keys.QUALITY_MODE] = mode.code }
    }

    suspend fun setDefaultManualHeight(height: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_MANUAL_HEIGHT] = height }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.code }
    }

    suspend fun setPreciseCutDefault(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRECISE_CUT_DEFAULT] = enabled }
    }

    suspend fun setYtDlpDynamicVersion(version: String?) {
        context.dataStore.edit { prefs ->
            if (version == null) prefs.remove(Keys.YTDLP_DYNAMIC_VERSION)
            else prefs[Keys.YTDLP_DYNAMIC_VERSION] = version
        }
    }

    suspend fun addRecentClip(item: RecentClipItem) {
        context.dataStore.edit { prefs ->
            val current = parseRecentClips(prefs[Keys.RECENT_CLIPS_JSON]).toMutableList()
            current.removeAll { it.filename == item.filename }
            current.add(0, item)
            val trimmed = current.take(8)
            val arr = JSONArray()
            for (clip in trimmed) {
                arr.put(
                    JSONObject().apply {
                        put("url", clip.url)
                        put("title", clip.title)
                        put("filename", clip.filename)
                        put("rangeText", clip.rangeText)
                        put("timestampMs", clip.timestampMs)
                    }
                )
            }
            prefs[Keys.RECENT_CLIPS_JSON] = arr.toString()
        }
    }

    suspend fun clearRecentClips() {
        context.dataStore.edit { it.remove(Keys.RECENT_CLIPS_JSON) }
    }

    private fun parseRecentClips(raw: String?): List<RecentClipItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        RecentClipItem(
                            url = o.optString("url", ""),
                            title = o.optString("title", ""),
                            filename = o.optString("filename", ""),
                            rangeText = o.optString("rangeText", ""),
                            timestampMs = o.optLong("timestampMs", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
