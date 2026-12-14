package com.swlxzy.clipper.engine.ytdlp

import com.swlxzy.clipper.data.model.ClipperError
import com.swlxzy.clipper.data.model.ErrorType
import com.swlxzy.clipper.data.model.YtDlpVersions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class YtDlpUpdater(private val manager: YtDlpManager) {

    sealed class UpdateOutcome {
        data class Success(val versions: YtDlpVersions) : UpdateOutcome()
        data class Failure(val error: ClipperError) : UpdateOutcome()
    }

    suspend fun update(): UpdateOutcome = withContext(Dispatchers.IO) {
        try {
            val jsonStr = manager.getEngineModule()
                .callAttr("update_yt_dlp", manager.dynamicRootDir.absolutePath)
                .toString()
            val root = JSONObject(jsonStr)
            if (root.optBoolean("ok", false)) {
                UpdateOutcome.Success(
                    YtDlpVersions(
                        ytDlp = root.optString("yt_dlp", "unknown"),
                        ytDlpEjs = root.optString("yt_dlp_ejs", "unknown"),
                        isDynamic = true
                    )
                )
            } else {
                UpdateOutcome.Failure(
                    ClipperError(
                        ErrorType.YTDLP_UPDATE_FAILED,
                        root.optString("error_detail", "Update failed")
                    )
                )
            }
        } catch (e: Exception) {
            UpdateOutcome.Failure(
                ClipperError(ErrorType.YTDLP_UPDATE_FAILED, e.message)
            )
        }
    }
}
