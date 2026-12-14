package com.swlxzy.clipper.util

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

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
            URI(trimmed)
        } catch (_: Exception) {
            return null
        }

        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null

        val host = uri.host?.lowercase() ?: return null
        if (host !in YOUTUBE_HOSTS) return null

        val pathSegments = (uri.rawPath ?: "")
            .split("/")
            .filter { it.isNotEmpty() }

        if (host.endsWith("youtu.be")) {
            val seg = pathSegments.firstOrNull() ?: return null
            return seg.takeIf { VIDEO_ID_REGEX.matches(it) }
        }

        val query = uri.rawQuery ?: ""
        for (pair in query.split("&")) {
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8.name())
                if (key == "v") {
                    val value = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8.name())
                    if (VIDEO_ID_REGEX.matches(value)) {
                        return value
                    }
                }
            }
        }

        if (pathSegments.size >= 2 && (pathSegments[0] == "shorts" || pathSegments[0] == "live" || pathSegments[0] == "embed" || pathSegments[0] == "v")) {
            val candidate = pathSegments[1]
            if (VIDEO_ID_REGEX.matches(candidate)) {
                return candidate
            }
        }

        return null
    }
}
