package com.swlxzy.clipper.engine.ffmpeg

import android.media.MediaCodecList

class FFmpegManager {

    fun isHardwareH264EncoderAvailable(): Boolean {
        return try {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            list.codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals("video/avc", ignoreCase = true) }
            }
        } catch (_: Exception) {
            false
        }
    }
}
