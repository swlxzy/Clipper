package com.swlxzy.clipper.util

import android.net.Uri

object UrlValidator {

    private val YOUTUBE_HOSTS = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        "youtu.be",
        "www.youtu.be",
        "youtube-nocookie.com",
        "www.youtube-nocookie.com"
    )

    private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")

    fun isValidYouTubeUrl(rawUrl: String): Boolean {
        return extractVideoId(rawUrl) != null
    }

    fun extractVideoId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null

        val uri = try {
            Uri.parse(trimmed)
        } catch (_: Exception) {
            return null
        }

        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null

        val host = uri.host?.lowercase() ?: return null
        if (host !in YOUTUBE_HOSTS) return null

        if (host.endsWith("youtu.be")) {
            val seg = uri.pathSegments.firstOrNull() ?: return null
            return seg.takeIf { VIDEO_ID_REGEX.matches(it) }
        }

        val vParam = uri.getQueryParameter("v")
        if (!vParam.isNullOrBlank() && VIDEO_ID_REGEX.matches(vParam)) {
            return vParam
        }

        val segments = uri.pathSegments
        if (segments.size >= 2 && (segments[0] == "shorts" || segments[0] == "live" || segments[0] == "embed" || segments[0] == "v")) {
            val candidate = segments[1]
            if (VIDEO_ID_REGEX.matches(candidate)) {
                return candidate
            }
        }

        return null
    }
}
