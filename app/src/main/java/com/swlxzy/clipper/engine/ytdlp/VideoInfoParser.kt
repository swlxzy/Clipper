package com.swlxzy.clipper.engine.ytdlp

import com.swlxzy.clipper.data.model.ClipperError
import com.swlxzy.clipper.data.model.ErrorType
import com.swlxzy.clipper.data.model.VideoFormatOption
import com.swlxzy.clipper.data.model.VideoInfo
import com.swlxzy.clipper.data.model.YtDlpVersions
import org.json.JSONObject

object VideoInfoParser {

    sealed class ParseResult<out T> {
        data class Success<T>(val data: T) : ParseResult<T>()
        data class Failure(val error: ClipperError) : ParseResult<Nothing>()
    }

    fun parseVideoInfo(jsonStr: String): ParseResult<VideoInfo> {
        return try {
            val root = JSONObject(jsonStr)
            if (!root.optBoolean("ok", false)) {
                val code = root.optString("error_code", "INFO_FETCH_FAILED")
                val detail = root.optString("error_detail", "")
                return ParseResult.Failure(ClipperError(mapErrorType(code), detail))
            }

            val resArray = root.optJSONArray("resolutions")
            val resolutions = mutableListOf<VideoFormatOption>()
            if (resArray != null) {
                for (i in 0 until resArray.length()) {
                    val obj = resArray.getJSONObject(i)
                    resolutions.add(
                        VideoFormatOption(
                            height = obj.getInt("height"),
                            label = obj.getString("label"),
                            vcodec = obj.optString("vcodec", ""),
                            ext = obj.optString("ext", "mp4"),
                            fps = obj.optInt("fps", 0),
                            filesize = obj.optLong("filesize", 0L)
                        )
                    )
                }
            }

            ParseResult.Success(
                VideoInfo(
                    id = root.optString("id", ""),
                    title = root.optString("title", "YouTube Video"),
                    durationSeconds = root.optLong("duration", 0L),
                    thumbnailUrl = root.optString("thumbnail", ""),
                    uploader = root.optString("uploader", ""),
                    playableInEmbed = root.optBoolean("playable_in_embed", true),
                    resolutions = resolutions
                )
            )
        } catch (e: Exception) {
            ParseResult.Failure(ClipperError(ErrorType.INFO_FETCH_FAILED, e.message))
        }
    }

    fun parseVersions(jsonStr: String): YtDlpVersions {
        return try {
            val root = JSONObject(jsonStr)
            YtDlpVersions(
                ytDlp = root.optString("yt_dlp", "unknown"),
                ytDlpEjs = root.optString("yt_dlp_ejs", "unknown"),
                isDynamic = root.optBoolean("is_dynamic", false)
            )
        } catch (_: Exception) {
            YtDlpVersions("unknown", "unknown", false)
        }
    }

    fun mapErrorType(code: String): ErrorType {
        return when (code) {
            "VIDEO_RESTRICTED" -> ErrorType.VIDEO_RESTRICTED
            "INVALID_COOKIES" -> ErrorType.INVALID_COOKIES
            "NETWORK_ERROR" -> ErrorType.NETWORK_ERROR
            "YTDLP_UPDATE_FAILED" -> ErrorType.YTDLP_UPDATE_FAILED
            "CANCELLED" -> ErrorType.CANCELLED
            else -> ErrorType.INFO_FETCH_FAILED
        }
    }
}
