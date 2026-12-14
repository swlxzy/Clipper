package com.swlxzy.clipper

import com.swlxzy.clipper.util.FilenameSanitizer
import com.swlxzy.clipper.util.TimeFormatter
import com.swlxzy.clipper.util.UrlValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipperUtilTest {

    @Test
    fun `url validator accepts standard youtube links`() {
        assertTrue(UrlValidator.isValidYouTubeUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(UrlValidator.isValidYouTubeUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertTrue(UrlValidator.isValidYouTubeUrl("https://youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", UrlValidator.extractVideoId("https://m.youtube.com/watch?v=dQw4w9WgXcQ&t=42"))
    }

    @Test
    fun `url validator rejects non-youtube or malformed links`() {
        assertFalse(UrlValidator.isValidYouTubeUrl(""))
        assertFalse(UrlValidator.isValidYouTubeUrl("https://vimeo.com/123456"))
        assertFalse(UrlValidator.isValidYouTubeUrl("ftp://youtube.com/watch?v=dQw4w9WgXcQ"))
        assertNull(UrlValidator.extractVideoId("https://youtube.com/watch?v=short"))
    }

    @Test
    fun `time formatter formats and parses correctly`() {
        assertEquals("00:45", TimeFormatter.formatSeconds(45))
        assertEquals("01:05:09", TimeFormatter.formatSeconds(3909))
        assertEquals(65L, TimeFormatter.parseTimeToSeconds("01:05"))
        assertEquals(3909L, TimeFormatter.parseTimeToSeconds("01:05:09"))
        assertNull(TimeFormatter.parseTimeToSeconds("01:99"))
        assertNull(TimeFormatter.parseTimeToSeconds("abc"))
    }

    @Test
    fun `filename sanitizer removes illegal characters`() {
        assertEquals("Test_Video_Clip_001.mp4", FilenameSanitizer.buildClipFilename("Test: Video/\\*?", 1))
        assertEquals("Video_Clip_012.mp4", FilenameSanitizer.buildClipFilename("   ", 12))
    }
}
