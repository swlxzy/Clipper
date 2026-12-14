package com.swlxzy.clipper.util

import java.util.Locale

object TimeFormatter {

    fun formatSeconds(totalSeconds: Long): String {
        val clamped = totalSeconds.coerceAtLeast(0L)
        val hours = clamped / 3600
        val minutes = (clamped % 3600) / 60
        val seconds = clamped % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatMillis(millis: Long): String {
        return formatSeconds(millis / 1000L)
    }

    fun parseTimeToSeconds(input: String): Long? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val parts = trimmed.split(":")
        return try {
            when (parts.size) {
                1 -> parts[0].toLong().takeIf { it >= 0 }
                2 -> {
                    val m = parts[0].toLong()
                    val s = parts[1].toLong()
                    if (m >= 0 && s in 0..59) m * 60 + s else null
                }
                3 -> {
                    val h = parts[0].toLong()
                    val m = parts[1].toLong()
                    val s = parts[2].toLong()
                    if (h >= 0 && m in 0..59 && s in 0..59) h * 3600 + m * 60 + s else null
                }
                else -> null
            }
        } catch (_: NumberFormatException) {
            null
        }
    }
}
