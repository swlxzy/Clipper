package com.swlxzy.clipper.domain.usecase

import com.swlxzy.clipper.data.repository.ClipperRepository
import com.swlxzy.clipper.engine.ytdlp.YtDlpUpdater

class UpdateYtDlpUseCase(private val repository: ClipperRepository) {

    suspend operator fun invoke(): YtDlpUpdater.UpdateOutcome {
        return repository.updateYtDlp()
    }
}
