package com.swlxzy.clipper

import com.swlxzy.clipper.data.model.ErrorType
import com.swlxzy.clipper.engine.ytdlp.VideoInfoParser
import com.swlxzy.clipper.security.CookieManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipperParserAndSecurityTest {

    @Test
    fun `cookie validator recognizes netscape format`() {
        val valid = "# Netscape HTTP Cookie File\n.youtube.com\tTRUE\t/\tTRUE\t1800000000\tSID\tabc"
        assertTrue(CookieManager.isValidNetscapeCookies(valid))
        assertFalse(CookieManager.isValidNetscapeCookies("random text without tabs"))
        assertFalse(CookieManager.isValidNetscapeCookies(""))
    }

    @Test
    fun `video info parser parses resolutions and maps errors`() {
        val okJson = """
            {
              "ok": true,
              "id": "dQw4w9WgXcQ",
              "title": "Sample Video",
              "duration": 212,
              "thumbnail": "https://i.ytimg.com/vi/dQw4w9WgXcQ/maxresdefault.jpg",
              "uploader": "Channel",
              "playable_in_embed": true,
              "resolutions": [
                {"height": 2160, "label": "2160p", "vcodec": "vp9", "ext": "webm", "fps": 60, "filesize": 1000},
                {"height": 1080, "label": "1080p", "vcodec": "avc1", "ext": "mp4", "fps": 30, "filesize": 500}
              ]
            }
        """.trimIndent()

        val result = VideoInfoParser.parseVideoInfo(okJson)
        assertTrue(result is VideoInfoParser.ParseResult.Success)
        val info = (result as VideoInfoParser.ParseResult.Success).data
        assertEquals("Sample Video", info.title)
        assertEquals(2, info.resolutions.size)
        assertEquals(2160, info.resolutions[0].height)

        val errJson = """{"ok": false, "error_code": "VIDEO_RESTRICTED", "error_detail": "Sign in"}"""
        val errResult = VideoInfoParser.parseVideoInfo(errJson)
        assertTrue(errResult is VideoInfoParser.ParseResult.Failure)
        assertEquals(ErrorType.VIDEO_RESTRICTED, (errResult as VideoInfoParser.ParseResult.Failure).error.type)
    }
}
