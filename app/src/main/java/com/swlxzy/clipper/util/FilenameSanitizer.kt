package com.swlxzy.clipper.util

object FilenameSanitizer {

    private val INVALID_CHARS = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]+")
    private val WHITESPACE = Regex("\\s+")
    private val MULTI_UNDERSCORE = Regex("_+")

    fun sanitizeTitle(title: String, maxLength: Int = 60): String {
        val cleaned = title
            .replace(INVALID_CHARS, "_")
            .replace(WHITESPACE, "_")
            .replace(MULTI_UNDERSCORE, "_")
            .trim('_')
            .take(maxLength)
            .trim('_')
        return cleaned.ifBlank { "Video" }
    }

    fun buildClipFilename(title: String, index: Int): String {
        val base = sanitizeTitle(title)
        val num = index.toString().padStart(3, '0')
        return "${base}_Clip_${num}.mp4"
    }
}
