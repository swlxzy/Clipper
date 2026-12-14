package com.swlxzy.clipper.engine.ytdlp

import com.swlxzy.clipper.data.model.ClipperError
import com.swlxzy.clipper.data.model.ErrorType
import com.swlxzy.clipper.data.model.VideoInfo
import com.swlxzy.clipper.data.model.YtDlpVersions
import com.swlxzy.clipper.security.CookieManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

class YtDlpExecutor(
    private val manager: YtDlpManager,
    private val cookieManager: CookieManager
) {

    data class DownloadedStreams(
        val videoPath: String,
        val audioPath: String?,
        val title: String,
        val height: Int
    )

    sealed class DownloadOutcome {
        data class Success(val streams: DownloadedStreams) : DownloadOutcome()
        data class Failure(val error: ClipperError) : DownloadOutcome()
    }

    suspend fun getVersions(): YtDlpVersions = withContext(Dispatchers.IO) {
        val jsonStr = manager.getEngineModule()
            .callAttr("get_versions", manager.dynamicRootDir.absolutePath)
            .toString()
        VideoInfoParser.parseVersions(jsonStr)
    }

    suspend fun fetchVideoInfo(
        url: String,
        useCookies: Boolean
    ): VideoInfoParser.ParseResult<VideoInfo> = withContext(Dispatchers.IO) {
        val tempCookie = if (useCookies) cookieManager.createTempDecryptedFile() else null
        try {
            val jsonStr = manager.getEngineModule().callAttr(
                "fetch_video_info",
                url,
                tempCookie?.absolutePath,
                manager.getQuickJsPath(),
                manager.dynamicRootDir.absolutePath
            ).toString()
            VideoInfoParser.parseVideoInfo(jsonStr)
        } catch (e: Exception) {
            VideoInfoParser.ParseResult.Failure(
                ClipperError(ErrorType.INFO_FETCH_FAILED, e.message)
            )
        } finally {
            tempCookie?.delete()
        }
    }

    suspend fun downloadForClip(
        url: String,
        maxHeight: Int,
        outputDir: File,
        useCookies: Boolean,
        onProgress: (percent: Int, speedText: String) -> Unit,
        isCancelled: () -> Boolean
    ): DownloadOutcome = withContext(Dispatchers.IO) {
        val tempCookie = if (useCookies) cookieManager.createTempDecryptedFile() else null
        try {
            val progressCb = { pct: Double, speed: String ->
                onProgress(pct.toInt().coerceIn(0, 100), speed)
            }
            val cancelCb = { isCancelled() }

            val jsonStr = manager.getEngineModule().callAttr(
                "download_for_clip",
                url,
                maxHeight,
                outputDir.absolutePath,
                tempCookie?.absolutePath,
                manager.getQuickJsPath(),
                manager.dynamicRootDir.absolutePath,
                progressCb,
                cancelCb
            ).toString()

            val root = JSONObject(jsonStr)
            if (!root.optBoolean("ok", false)) {
                val code = root.optString("error_code", "INFO_FETCH_FAILED")
                val detail = root.optString("error_detail", "")
                return@withContext DownloadOutcome.Failure(
                    ClipperError(VideoInfoParser.mapErrorType(code), detail)
                )
            }

            val videoPath = root.getString("video_path")
            val audioPath = if (root.isNull("audio_path")) {
                null
            } else {
                root.optString("audio_path", "").takeIf { it.isNotBlank() }
            }
            val title = root.optString("title", "Clip")
            val height = root.optInt("height", maxHeight)

            DownloadOutcome.Success(
                DownloadedStreams(
                    videoPath = videoPath,
                    audioPath = audioPath,
                    title = title,
                    height = height
                )
            )
        } catch (e: Exception) {
            DownloadOutcome.Failure(
                ClipperError(ErrorType.INFO_FETCH_FAILED, e.message)
            )
        } finally {
            tempCookie?.delete()
        }
    }
}
