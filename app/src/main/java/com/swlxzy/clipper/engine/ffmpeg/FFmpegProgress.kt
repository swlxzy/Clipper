package com.swlxzy.clipper.engine.ffmpeg

import com.arthenica.ffmpegkit.Statistics
import kotlin.math.roundToInt

data class FFmpegProgress(
    val processedTimeMs: Long,
    val totalTimeMs: Long,
    val percent: Int,
    val speed: Double,
    val etaSeconds: Long
) {
    companion object {
        fun fromStatistics(statistics: Statistics, totalDurationMs: Long): FFmpegProgress {
            val processedMs = statistics.time.toLong().coerceAtLeast(0L)
            val total = totalDurationMs.coerceAtLeast(1L)
            val pct = ((processedMs * 100.0) / total).roundToInt().coerceIn(0, 100)
            val speed = statistics.speed
            val remainingMs = (total - processedMs).coerceAtLeast(0L)
            val eta = if (speed > 0.05) {
                ((remainingMs / 1000.0) / speed).roundToLongSafe()
            } else {
                -1L
            }
            return FFmpegProgress(
                processedTimeMs = processedMs,
                totalTimeMs = total,
                percent = pct,
                speed = speed,
                etaSeconds = eta
            )
        }

        private fun Double.roundToLongSafe(): Long {
            return if (isNaN() || isInfinite()) -1L else kotlin.math.round(this).toLong().coerceAtLeast(0L)
        }
    }
}
