package com.swlxzy.clipper.data.repository

import android.content.Context
import com.swlxzy.clipper.data.model.VideoInfo
import com.swlxzy.clipper.data.model.YtDlpVersions
import com.swlxzy.clipper.data.preferences.UserPreferencesRepository
import com.swlxzy.clipper.engine.ytdlp.VideoInfoParser
import com.swlxzy.clipper.engine.ytdlp.YtDlpExecutor
import com.swlxzy.clipper.engine.ytdlp.YtDlpManager
import com.swlxzy.clipper.engine.ytdlp.YtDlpUpdater
import com.swlxzy.clipper.security.CookieManager

class ClipperRepository(context: Context) {

    private val appContext = context.applicationContext
    val preferences = UserPreferencesRepository(appContext)
    val cookieManager = CookieManager(appContext)
    val ytDlpManager = YtDlpManager(appContext)
    val ytDlpExecutor = YtDlpExecutor(ytDlpManager, cookieManager)
    val ytDlpUpdater = YtDlpUpdater(ytDlpManager)

    suspend fun fetchVideoInfo(url: String): VideoInfoParser.ParseResult<VideoInfo> {
        val useCookies = preferences.isCookiesEnabled() && cookieManager.hasCookies()
        return ytDlpExecutor.fetchVideoInfo(url, useCookies)
    }

    suspend fun getYtDlpVersions(): YtDlpVersions {
        return ytDlpExecutor.getVersions()
    }

    suspend fun updateYtDlp(): YtDlpUpdater.UpdateOutcome {
        val result = ytDlpUpdater.update()
        if (result is YtDlpUpdater.UpdateOutcome.Success) {
            preferences.setYtDlpDynamicVersion(result.versions.ytDlp)
        }
        return result
    }
}
