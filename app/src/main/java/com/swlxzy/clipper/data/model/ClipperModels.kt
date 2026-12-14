package com.swlxzy.clipper.data.model

data class VideoFormatOption(
    val height: Int,
    val label: String,
    val vcodec: String,
    val ext: String,
    val fps: Int,
    val filesize: Long
)

data class VideoInfo(
    val id: String,
    val title: String,
    val durationSeconds: Long,
    val thumbnailUrl: String,
    val uploader: String,
    val playableInEmbed: Boolean,
    val resolutions: List<VideoFormatOption>
)

data class ClipRequest(
    val url: String,
    val videoTitle: String,
    val startSeconds: Long,
    val endSeconds: Long,
    val maxHeight: Int, // 0 = Auto (<= 2160p)
    val preciseCut: Boolean
)

enum class ClipStage {
    PREPARING,
    DOWNLOADING,
    CLIPPING,
    EXPORTING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class ClipProgress(
    val stage: ClipStage,
    val percent: Int = 0,
    val processedTimeMs: Long = 0L,
    val totalTimeMs: Long = 0L,
    val speedText: String = "",
    val etaSeconds: Long = -1L
)

data class ClipResult(
    val outputFilename: String,
    val outputUriString: String
)

data class YtDlpVersions(
    val ytDlp: String,
    val ytDlpEjs: String,
    val isDynamic: Boolean
)

enum class ErrorType {
    INVALID_URL,
    INFO_FETCH_FAILED,
    VIDEO_RESTRICTED,
    INVALID_COOKIES,
    RESOLUTION_UNAVAILABLE,
    YTDLP_UPDATE_FAILED,
    FFMPEG_FAILED,
    INSUFFICIENT_STORAGE,
    SAF_PERMISSION_LOST,
    FILE_EXPORT_FAILED,
    NETWORK_ERROR,
    EMBED_BLOCKED,
    INVALID_TIME_RANGE,
    CANCELLED
}

data class ClipperError(
    val type: ErrorType,
    val technicalDetail: String? = null,
    val recoveredTempPath: String? = null
)
