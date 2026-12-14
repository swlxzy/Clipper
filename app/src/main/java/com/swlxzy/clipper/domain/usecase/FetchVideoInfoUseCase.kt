package com.swlxzy.clipper.domain.usecase

import com.swlxzy.clipper.data.model.ClipperError
import com.swlxzy.clipper.data.model.ErrorType
import com.swlxzy.clipper.data.model.VideoInfo
import com.swlxzy.clipper.data.repository.ClipperRepository
import com.swlxzy.clipper.engine.ytdlp.VideoInfoParser
import com.swlxzy.clipper.util.UrlValidator

class FetchVideoInfoUseCase(private val repository: ClipperRepository) {

    suspend operator fun invoke(rawUrl: String): VideoInfoParser.ParseResult<VideoInfo> {
        val trimmed = rawUrl.trim()
        if (!UrlValidator.isValidYouTubeUrl(trimmed)) {
            return VideoInfoParser.ParseResult.Failure(
                ClipperError(ErrorType.INVALID_URL)
            )
        }
        return repository.fetchVideoInfo(trimmed)
    }
}
