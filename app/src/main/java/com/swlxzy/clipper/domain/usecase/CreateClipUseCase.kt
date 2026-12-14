package com.swlxzy.clipper.domain.usecase

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.swlxzy.clipper.data.model.ClipRequest
import com.swlxzy.clipper.worker.ClipWorker
import java.util.UUID

class CreateClipUseCase(private val context: Context) {

    operator fun invoke(request: ClipRequest): UUID {
        val inputData = Data.Builder()
            .putString(ClipWorker.KEY_URL, request.url)
            .putString(ClipWorker.KEY_TITLE, request.videoTitle)
            .putLong(ClipWorker.KEY_START_SECONDS, request.startSeconds)
            .putLong(ClipWorker.KEY_END_SECONDS, request.endSeconds)
            .putInt(ClipWorker.KEY_MAX_HEIGHT, request.maxHeight)
            .putBoolean(ClipWorker.KEY_PRECISE_CUT, request.preciseCut)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<ClipWorker>()
            .setInputData(inputData)
            .addTag(ClipWorker.WORK_TAG)
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(
                ClipWorker.UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                workRequest
            )

        return workRequest.id
    }
}
