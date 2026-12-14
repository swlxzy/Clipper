package com.swlxzy.clipper.engine.ffmpeg

import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegSession
import com.arthenica.ffmpegkit.ReturnCode
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

class FFmpegExecutor(
    private val manager: FFmpegManager = FFmpegManager()
) {

    sealed class ClipOutcome {
        data class Success(val outputFile: File) : ClipOutcome()
        data class Failure(val errorDetail: String) : ClipOutcome()
        data object Cancelled : ClipOutcome()
    }

    suspend fun clip(
        videoPath: String,
        audioPath: String?,
        outputFile: File,
        startSeconds: Long,
        durationSeconds: Long,
        preciseReencode: Boolean,
        onProgress: (FFmpegProgress) -> Unit
    ): ClipOutcome {
        val totalDurationMs = durationSeconds * 1000L

        if (!preciseReencode) {
            val copyCmd = buildStreamCopyArgs(videoPath, audioPath, outputFile, startSeconds, durationSeconds)
            val copyResult = runSession(copyCmd, totalDurationMs, onProgress)
            if (copyResult is ClipOutcome.Success || copyResult is ClipOutcome.Cancelled) {
                return copyResult
            }
            // If stream copy fails due to incompatible container/codec, fallback to re-encode
            outputFile.delete()
        }

        // Re-encode path: try hardware MediaCodec first, fallback to software LGPL mpeg4
        if (manager.isHardwareH264EncoderAvailable()) {
            val hwCmd = buildReencodeArgs(
                videoPath, audioPath, outputFile, startSeconds, durationSeconds, useHardware = true
            )
            val hwResult = runSession(hwCmd, totalDurationMs, onProgress)
            if (hwResult is ClipOutcome.Success || hwResult is ClipOutcome.Cancelled) {
                return hwResult
            }
            outputFile.delete()
        }

        val swCmd = buildReencodeArgs(
            videoPath, audioPath, outputFile, startSeconds, durationSeconds, useHardware = false
        )
        return runSession(swCmd, totalDurationMs, onProgress)
    }

    private fun buildStreamCopyArgs(
        videoPath: String,
        audioPath: String?,
        outputFile: File,
        startSeconds: Long,
        durationSeconds: Long
    ): Array<String> {
        val args = mutableListOf(
            "-y",
            "-ss", startSeconds.toString(),
            "-i", videoPath
        )
        if (!audioPath.isNullOrBlank()) {
            args.addAll(listOf("-ss", startSeconds.toString(), "-i", audioPath))
            args.addAll(listOf("-map", "0:v:0", "-map", "1:a:0"))
        }
        args.addAll(
            listOf(
                "-t", durationSeconds.toString(),
                "-c", "copy",
                "-movflags", "+faststart",
                outputFile.absolutePath
            )
        )
        return args.toTypedArray()
    }

    private fun buildReencodeArgs(
        videoPath: String,
        audioPath: String?,
        outputFile: File,
        startSeconds: Long,
        durationSeconds: Long,
        useHardware: Boolean
    ): Array<String> {
        val args = mutableListOf(
            "-y",
            "-ss", startSeconds.toString(),
            "-i", videoPath
        )
        if (!audioPath.isNullOrBlank()) {
            args.addAll(listOf("-ss", startSeconds.toString(), "-i", audioPath))
            args.addAll(listOf("-map", "0:v:0", "-map", "1:a:0"))
        }
        args.addAll(listOf("-t", durationSeconds.toString()))

        if (useHardware) {
            args.addAll(
                listOf(
                    "-c:v", "h264_mediacodec",
                    "-b:v", "8M"
                )
            )
        } else {
            args.addAll(
                listOf(
                    "-c:v", "mpeg4",
                    "-q:v", "4"
                )
            )
        }

        args.addAll(
            listOf(
                "-c:a", "aac",
                "-b:a", "192k",
                "-movflags", "+faststart",
                outputFile.absolutePath
            )
        )
        return args.toTypedArray()
    }

    private suspend fun runSession(
        args: Array<String>,
        totalDurationMs: Long,
        onProgress: (FFmpegProgress) -> Unit
    ): ClipOutcome = suspendCancellableCoroutine { cont ->
        var session: FFmpegSession? = null
        session = FFmpegKit.executeWithArgumentsAsync(
            args,
            { completedSession ->
                val rc = completedSession.returnCode
                val outcome = when {
                    ReturnCode.isCancel(rc) -> ClipOutcome.Cancelled
                    ReturnCode.isSuccess(rc) -> {
                        val outPath = args.last()
                        val outFile = File(outPath)
                        if (outFile.isFile && outFile.length() > 0L) {
                            ClipOutcome.Success(outFile)
                        } else {
                            ClipOutcome.Failure("Output file is empty")
                        }
                    }
                    else -> {
                        val logs = completedSession.allLogsAsString ?: "FFmpeg error (${rc?.value})"
                        ClipOutcome.Failure(logs.takeLast(800))
                    }
                }
                if (cont.isActive) {
                    cont.resume(outcome)
                }
            },
            { /* log callback intentionally quiet */ },
            { statistics ->
                val progress = FFmpegProgress.fromStatistics(statistics, totalDurationMs)
                onProgress(progress)
            }
        )

        cont.invokeOnCancellation {
            session?.sessionId?.let { id ->
                FFmpegKit.cancel(id)
            }
        }
    }

    companion object {
        fun formatSpeed(speed: Double): String {
            return if (speed > 0.0) String.format(Locale.US, "%.1fx", speed) else ""
        }
    }
}
