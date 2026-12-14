package com.swlxzy.clipper.worker

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.StatFs
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.swlxzy.clipper.ClipperApp
import com.swlxzy.clipper.R
import com.swlxzy.clipper.data.model.ClipStage
import com.swlxzy.clipper.data.model.ErrorType
import com.swlxzy.clipper.data.model.RecentClipItem
import com.swlxzy.clipper.data.preferences.UserPreferencesRepository
import com.swlxzy.clipper.engine.ffmpeg.FFmpegExecutor
import com.swlxzy.clipper.engine.ytdlp.YtDlpExecutor
import com.swlxzy.clipper.engine.ytdlp.YtDlpManager
import com.swlxzy.clipper.security.CookieManager
import com.swlxzy.clipper.storage.FileExporter
import com.swlxzy.clipper.storage.OutputDirectoryManager
import com.swlxzy.clipper.util.TimeFormatter
import java.io.File
import java.util.UUID

class ClipWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val url = inputData.getString(KEY_URL) ?: return failureResult(ErrorType.INVALID_URL)
        val title = inputData.getString(KEY_TITLE) ?: "Clip"
        val startSeconds = inputData.getLong(KEY_START_SECONDS, 0L)
        val endSeconds = inputData.getLong(KEY_END_SECONDS, 0L)
        val maxHeight = inputData.getInt(KEY_MAX_HEIGHT, 0)
        val preciseCut = inputData.getBoolean(KEY_PRECISE_CUT, false)

        if (endSeconds <= startSeconds) {
            return failureResult(ErrorType.INVALID_TIME_RANGE)
        }

        setForeground(createForegroundInfo(applicationContext.getString(R.string.stage_preparing), 0))
        updateProgress(ClipStage.PREPARING, 0)

        val prefs = UserPreferencesRepository(applicationContext)
        val treeUri = prefs.getOutputTreeUri()
        val dirManager = OutputDirectoryManager(applicationContext)
        if (!dirManager.hasValidPermission(treeUri) || treeUri == null) {
            return failureResult(ErrorType.SAF_PERMISSION_LOST)
        }

        val availableBytes = StatFs(applicationContext.cacheDir.absolutePath).availableBytes
        if (availableBytes < MIN_REQUIRED_BYTES) {
            return failureResult(ErrorType.INSUFFICIENT_STORAGE, "Available: $availableBytes bytes")
        }

        val workDir = File(applicationContext.cacheDir, "clip_work_${UUID.randomUUID()}").apply { mkdirs() }
        val tempClipDir = File(applicationContext.filesDir, "clip_recovery").apply { mkdirs() }
        val tempClipFile = File(tempClipDir, "clip_${System.currentTimeMillis()}.mp4")

        val ytDlpManager = YtDlpManager(applicationContext)
        val cookieManager = CookieManager(applicationContext)
        val ytDlpExecutor = YtDlpExecutor(ytDlpManager, cookieManager)
        val ffmpegExecutor = FFmpegExecutor()
        val exporter = FileExporter(applicationContext)

        var exportFailedPreservedPath: String? = null

        try {
            val useCookies = prefs.isCookiesEnabled() && cookieManager.hasCookies()

            setForeground(createForegroundInfo(applicationContext.getString(R.string.stage_downloading), 0))
            updateProgress(ClipStage.DOWNLOADING, 0)

            val downloadResult = ytDlpExecutor.downloadForClip(
                url = url,
                maxHeight = maxHeight,
                outputDir = workDir,
                useCookies = useCookies,
                onProgress = { pct, speed ->
                    setProgressAsync(
                        Data.Builder()
                            .putString(KEY_STAGE, ClipStage.DOWNLOADING.name)
                            .putInt(KEY_PERCENT, pct)
                            .putString(KEY_SPEED, speed)
                            .build()
                    )
                },
                isCancelled = { isStopped }
            )

            val streams = when (downloadResult) {
                is YtDlpExecutor.DownloadOutcome.Success -> downloadResult.streams
                is YtDlpExecutor.DownloadOutcome.Failure -> {
                    return failureResult(downloadResult.error.type, downloadResult.error.technicalDetail)
                }
            }

            if (isStopped) {
                return failureResult(ErrorType.CANCELLED)
            }

            setForeground(createForegroundInfo(applicationContext.getString(R.string.stage_clipping), 0))
            val durationSeconds = endSeconds - startSeconds
            updateProgress(ClipStage.CLIPPING, 0, totalMs = durationSeconds * 1000L)

            val clipOutcome = ffmpegExecutor.clip(
                videoPath = streams.videoPath,
                audioPath = streams.audioPath,
                outputFile = tempClipFile,
                startSeconds = startSeconds,
                durationSeconds = durationSeconds,
                preciseReencode = preciseCut,
                onProgress = { fp ->
                    val speedStr = FFmpegExecutor.formatSpeed(fp.speed)
                    setProgressAsync(
                        Data.Builder()
                            .putString(KEY_STAGE, ClipStage.CLIPPING.name)
                            .putInt(KEY_PERCENT, fp.percent)
                            .putLong(KEY_PROCESSED_MS, fp.processedTimeMs)
                            .putLong(KEY_TOTAL_MS, fp.totalTimeMs)
                            .putString(KEY_SPEED, speedStr)
                            .putLong(KEY_ETA_SECONDS, fp.etaSeconds)
                            .build()
                    )
                }
            )

            when (clipOutcome) {
                is FFmpegExecutor.ClipOutcome.Cancelled -> return failureResult(ErrorType.CANCELLED)
                is FFmpegExecutor.ClipOutcome.Failure -> {
                    tempClipFile.delete()
                    return failureResult(ErrorType.FFMPEG_FAILED, clipOutcome.errorDetail)
                }
                is FFmpegExecutor.ClipOutcome.Success -> Unit
            }

            if (isStopped) {
                tempClipFile.delete()
                return failureResult(ErrorType.CANCELLED)
            }

            setForeground(createForegroundInfo(applicationContext.getString(R.string.stage_exporting), 95))
            updateProgress(ClipStage.EXPORTING, 95)

            return when (val exportOutcome = exporter.exportToSafDirectory(tempClipFile, treeUri, title)) {
                is FileExporter.ExportOutcome.Success -> {
                    val rangeText = "${TimeFormatter.formatSeconds(startSeconds)} - ${TimeFormatter.formatSeconds(endSeconds)}"
                    prefs.addRecentClip(
                        RecentClipItem(
                            url = url,
                            title = title,
                            filename = exportOutcome.result.outputFilename,
                            rangeText = rangeText,
                            timestampMs = System.currentTimeMillis()
                        )
                    )
                    Result.success(
                        Data.Builder()
                            .putString(KEY_OUTPUT_FILENAME, exportOutcome.result.outputFilename)
                            .putString(KEY_OUTPUT_URI, exportOutcome.result.outputUriString)
                            .build()
                    )
                }
                is FileExporter.ExportOutcome.Failure -> {
                    exportFailedPreservedPath = exportOutcome.preservedTempPath
                    failureResult(
                        ErrorType.FILE_EXPORT_FAILED,
                        exportOutcome.errorMessage,
                        exportFailedPreservedPath
                    )
                }
            }
        } finally {
            workDir.deleteRecursively()
            if (exportFailedPreservedPath == null && isStopped) {
                tempClipFile.delete()
            }
        }
    }

    private suspend fun updateProgress(
        stage: ClipStage,
        percent: Int,
        processedMs: Long = 0L,
        totalMs: Long = 0L,
        speed: String = "",
        etaSeconds: Long = -1L
    ) {
        setProgress(
            Data.Builder()
                .putString(KEY_STAGE, stage.name)
                .putInt(KEY_PERCENT, percent)
                .putLong(KEY_PROCESSED_MS, processedMs)
                .putLong(KEY_TOTAL_MS, totalMs)
                .putString(KEY_SPEED, speed)
                .putLong(KEY_ETA_SECONDS, etaSeconds)
                .build()
        )
    }

    private fun failureResult(
        errorType: ErrorType,
        detail: String? = null,
        preservedTempPath: String? = null
    ): Result {
        val builder = Data.Builder()
            .putString(KEY_ERROR_TYPE, errorType.name)
        if (!detail.isNullOrBlank()) {
            builder.putString(KEY_ERROR_DETAIL, detail.take(1000))
        }
        if (!preservedTempPath.isNullOrBlank()) {
            builder.putString(KEY_RECOVERED_TEMP_PATH, preservedTempPath)
        }
        return Result.failure(builder.build())
    }

    private fun createForegroundInfo(contentText: String, progress: Int): ForegroundInfo {
        val notification = NotificationCompat.Builder(applicationContext, ClipperApp.CLIP_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_clip)
            .setContentTitle(applicationContext.getString(R.string.app_name))
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progress, progress == 0)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val WORK_TAG = "clipper_clip_work"
        const val UNIQUE_WORK_NAME = "clipper_active_clip"
        private const val NOTIFICATION_ID = 1001
        private const val MIN_REQUIRED_BYTES = 150L * 1024L * 1024L

        const val KEY_URL = "url"
        const val KEY_TITLE = "title"
        const val KEY_START_SECONDS = "start_seconds"
        const val KEY_END_SECONDS = "end_seconds"
        const val KEY_MAX_HEIGHT = "max_height"
        const val KEY_PRECISE_CUT = "precise_cut"

        const val KEY_STAGE = "stage"
        const val KEY_PERCENT = "percent"
        const val KEY_PROCESSED_MS = "processed_ms"
        const val KEY_TOTAL_MS = "total_ms"
        const val KEY_SPEED = "speed"
        const val KEY_ETA_SECONDS = "eta_seconds"

        const val KEY_OUTPUT_FILENAME = "output_filename"
        const val KEY_OUTPUT_URI = "output_uri"
        const val KEY_ERROR_TYPE = "error_type"
        const val KEY_ERROR_DETAIL = "error_detail"
        const val KEY_RECOVERED_TEMP_PATH = "recovered_temp_path"
    }
}
