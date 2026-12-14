package com.swlxzy.clipper.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.swlxzy.clipper.data.model.ClipProgress
import com.swlxzy.clipper.data.model.ClipRequest
import com.swlxzy.clipper.data.model.ClipResult
import com.swlxzy.clipper.data.model.ClipStage
import com.swlxzy.clipper.data.model.ClipperError
import com.swlxzy.clipper.data.model.ErrorType
import com.swlxzy.clipper.data.model.VideoInfo
import com.swlxzy.clipper.data.repository.ClipperRepository
import com.swlxzy.clipper.domain.usecase.CreateClipUseCase
import com.swlxzy.clipper.domain.usecase.FetchVideoInfoUseCase
import com.swlxzy.clipper.engine.ytdlp.VideoInfoParser
import com.swlxzy.clipper.storage.OutputDirectoryManager
import com.swlxzy.clipper.worker.ClipWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val isFetchingInfo: Boolean = false,
    val videoInfo: VideoInfo? = null,
    val selectedMaxHeight: Int = 0, // 0 = Auto (<=2160p)
    val startSeconds: Long = 0L,
    val endSeconds: Long = 0L,
    val currentPlayerSeconds: Long = 0L,
    val preciseCut: Boolean = false,
    val isClipping: Boolean = false,
    val clipProgress: ClipProgress? = null,
    val clipResult: ClipResult? = null,
    val error: ClipperError? = null,
    val embedError: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ClipperRepository(application)
    private val fetchVideoInfoUseCase = FetchVideoInfoUseCase(repository)
    private val createClipUseCase = CreateClipUseCase(application)
    private val outputDirectoryManager = OutputDirectoryManager(application)
    private val workManager = WorkManager.getInstance(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        observeWork()
    }

    fun fetchVideoInfo(url: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isFetchingInfo = true,
                    error = null,
                    clipResult = null,
                    embedError = false
                )
            }
            when (val result = fetchVideoInfoUseCase(url)) {
                is VideoInfoParser.ParseResult.Success -> {
                    val info = result.data
                    _uiState.update {
                        it.copy(
                            isFetchingInfo = false,
                            videoInfo = info,
                            selectedMaxHeight = 0,
                            startSeconds = 0L,
                            endSeconds = info.durationSeconds,
                            embedError = !info.playableInEmbed
                        )
                    }
                }
                is VideoInfoParser.ParseResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isFetchingInfo = false,
                            error = result.error
                        )
                    }
                }
            }
        }
    }

    fun selectResolution(height: Int) {
        _uiState.update { it.copy(selectedMaxHeight = height) }
    }

    fun setPreciseCut(enabled: Boolean) {
        _uiState.update { it.copy(preciseCut = enabled) }
    }

    fun updatePlayerPosition(seconds: Long) {
        _uiState.update { it.copy(currentPlayerSeconds = seconds) }
    }

    fun setStartSeconds(seconds: Long) {
        _uiState.update { it.copy(startSeconds = seconds.coerceAtLeast(0L)) }
    }

    fun setEndSeconds(seconds: Long) {
        _uiState.update { it.copy(endSeconds = seconds.coerceAtLeast(0L)) }
    }

    fun onEmbedBlocked() {
        _uiState.update { it.copy(embedError = true) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun startClip(url: String, startSec: Long, endSec: Long) {
        viewModelScope.launch {
            val info = _uiState.value.videoInfo ?: return@launch
            if (endSec <= startSec || endSec > info.durationSeconds) {
                _uiState.update {
                    it.copy(error = ClipperError(ErrorType.INVALID_TIME_RANGE))
                }
                return@launch
            }

            val selectedHeight = _uiState.value.selectedMaxHeight
            if (selectedHeight > 0 && info.resolutions.none { it.height == selectedHeight }) {
                _uiState.update {
                    it.copy(error = ClipperError(ErrorType.RESOLUTION_UNAVAILABLE))
                }
                return@launch
            }

            val treeUri = repository.preferences.getOutputTreeUri()
            if (!outputDirectoryManager.hasValidPermission(treeUri)) {
                _uiState.update {
                    it.copy(error = ClipperError(ErrorType.SAF_PERMISSION_LOST))
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    isClipping = true,
                    error = null,
                    clipResult = null,
                    clipProgress = ClipProgress(ClipStage.PREPARING, 0)
                )
            }

            createClipUseCase(
                ClipRequest(
                    url = url.trim(),
                    videoTitle = info.title,
                    startSeconds = startSec,
                    endSeconds = endSec,
                    maxHeight = selectedHeight,
                    preciseCut = _uiState.value.preciseCut
                )
            )
        }
    }

    fun cancelClip() {
        workManager.cancelUniqueWork(ClipWorker.UNIQUE_WORK_NAME)
    }

    private fun observeWork() {
        viewModelScope.launch {
            workManager.getWorkInfosForUniqueWorkFlow(ClipWorker.UNIQUE_WORK_NAME)
                .collect { infos ->
                    val workInfo = infos.firstOrNull() ?: return@collect
                    when (workInfo.state) {
                        WorkInfo.State.ENQUEUED,
                        WorkInfo.State.RUNNING -> {
                            val stageStr = workInfo.progress.getString(ClipWorker.KEY_STAGE)
                            val stage = stageStr?.let {
                                runCatching { ClipStage.valueOf(it) }.getOrNull()
                            } ?: ClipStage.PREPARING
                            val progress = ClipProgress(
                                stage = stage,
                                percent = workInfo.progress.getInt(ClipWorker.KEY_PERCENT, 0),
                                processedTimeMs = workInfo.progress.getLong(ClipWorker.KEY_PROCESSED_MS, 0L),
                                totalTimeMs = workInfo.progress.getLong(ClipWorker.KEY_TOTAL_MS, 0L),
                                speedText = workInfo.progress.getString(ClipWorker.KEY_SPEED) ?: "",
                                etaSeconds = workInfo.progress.getLong(ClipWorker.KEY_ETA_SECONDS, -1L)
                            )
                            _uiState.update {
                                it.copy(isClipping = true, clipProgress = progress)
                            }
                        }
                        WorkInfo.State.SUCCEEDED -> {
                            val filename = workInfo.outputData.getString(ClipWorker.KEY_OUTPUT_FILENAME) ?: ""
                            val uri = workInfo.outputData.getString(ClipWorker.KEY_OUTPUT_URI) ?: ""
                            _uiState.update {
                                it.copy(
                                    isClipping = false,
                                    clipProgress = null,
                                    clipResult = if (filename.isNotBlank()) ClipResult(filename, uri) else null
                                )
                            }
                        }
                        WorkInfo.State.FAILED -> {
                            val errStr = workInfo.outputData.getString(ClipWorker.KEY_ERROR_TYPE)
                            val errType = errStr?.let {
                                runCatching { ErrorType.valueOf(it) }.getOrNull()
                            } ?: ErrorType.FFMPEG_FAILED
                            val detail = workInfo.outputData.getString(ClipWorker.KEY_ERROR_DETAIL)
                            val recovered = workInfo.outputData.getString(ClipWorker.KEY_RECOVERED_TEMP_PATH)
                            _uiState.update {
                                it.copy(
                                    isClipping = false,
                                    clipProgress = null,
                                    error = ClipperError(errType, detail, recovered)
                                )
                            }
                        }
                        WorkInfo.State.CANCELLED -> {
                            _uiState.update {
                                it.copy(
                                    isClipping = false,
                                    clipProgress = null,
                                    error = ClipperError(ErrorType.CANCELLED)
                                )
                            }
                        }
                        else -> Unit
                    }
                }
        }
    }
}
