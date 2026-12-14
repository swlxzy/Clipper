package com.swlxzy.clipper.ui.settings

import android.app.Application
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.swlxzy.clipper.ClipperApp
import com.swlxzy.clipper.data.model.ClipperError
import com.swlxzy.clipper.data.model.QualityMode
import com.swlxzy.clipper.data.model.ThemeMode
import com.swlxzy.clipper.data.model.YtDlpVersions
import com.swlxzy.clipper.data.repository.ClipperRepository
import com.swlxzy.clipper.domain.usecase.UpdateYtDlpUseCase
import com.swlxzy.clipper.engine.ffmpeg.FFmpegManager
import com.swlxzy.clipper.engine.ytdlp.YtDlpUpdater
import com.swlxzy.clipper.storage.OutputDirectoryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val qualityMode: QualityMode = QualityMode.AUTO_BEST,
    val defaultManualHeight: Int = 1080,
    val outputFolderName: String? = null,
    val hasOutputPermission: Boolean = false,
    val hasCookiesFile: Boolean = false,
    val cookiesEnabled: Boolean = false,
    val versions: YtDlpVersions? = null,
    val isUpdatingYtDlp: Boolean = false,
    val updateSuccess: Boolean = false,
    val hasQuickJs: Boolean = false,
    val hasHardwareEncoder: Boolean = false,
    val error: ClipperError? = null,
    val cookieImportSuccess: Boolean = false,
    val cookieImportError: Boolean = false
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ClipperRepository(application)
    private val updateYtDlpUseCase = UpdateYtDlpUseCase(repository)
    private val dirManager = OutputDirectoryManager(application)
    private val ffmpegManager = FFmpegManager()

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refreshState()
    }

    fun refreshState() {
        viewModelScope.launch {
            val theme = repository.preferences.getThemeMode()
            val qualityMode = repository.preferences.getQualityMode()
            val manualHeight = repository.preferences.getDefaultManualHeight()
            val treeUri = repository.preferences.getOutputTreeUri()
            val hasPerm = dirManager.hasValidPermission(treeUri)
            val folderName = if (hasPerm) dirManager.getDisplayName(treeUri) else null
            val hasCookies = repository.cookieManager.hasCookies()
            val cookiesEnabled = repository.preferences.isCookiesEnabled()
            val versions = runCatching { repository.getYtDlpVersions() }.getOrNull()
            val hasQjs = repository.ytDlpManager.getQuickJsPath() != null
            val hasHw = ffmpegManager.isHardwareH264EncoderAvailable()

            _uiState.update {
                it.copy(
                    themeMode = theme,
                    qualityMode = qualityMode,
                    defaultManualHeight = manualHeight,
                    outputFolderName = folderName,
                    hasOutputPermission = hasPerm,
                    hasCookiesFile = hasCookies,
                    cookiesEnabled = cookiesEnabled && hasCookies,
                    versions = versions,
                    hasQuickJs = hasQjs,
                    hasHardwareEncoder = hasHw
                )
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.preferences.setThemeMode(mode)
            ClipperApp.applyThemeMode(mode)
            _uiState.update { it.copy(themeMode = mode) }
        }
    }

    fun setLanguageTag(tag: String?) {
        val locales = if (tag.isNullOrBlank()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(tag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }

    fun setQualityMode(mode: QualityMode) {
        viewModelScope.launch {
            repository.preferences.setQualityMode(mode)
            _uiState.update { it.copy(qualityMode = mode) }
        }
    }

    fun setDefaultManualHeight(height: Int) {
        viewModelScope.launch {
            repository.preferences.setDefaultManualHeight(height)
            _uiState.update { it.copy(defaultManualHeight = height) }
        }
    }

    fun setOutputFolder(uri: Uri) {
        viewModelScope.launch {
            dirManager.takePersistablePermission(uri)
            repository.preferences.setOutputTreeUri(uri.toString())
            refreshState()
        }
    }

    fun importCookies(uri: Uri) {
        viewModelScope.launch {
            val result = repository.cookieManager.importFromUri(uri)
            if (result.isSuccess) {
                repository.preferences.setCookiesEnabled(true)
                _uiState.update { it.copy(cookieImportSuccess = true, cookieImportError = false) }
            } else {
                _uiState.update { it.copy(cookieImportSuccess = false, cookieImportError = true) }
            }
            refreshState()
        }
    }

    fun setCookiesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setCookiesEnabled(enabled)
            refreshState()
        }
    }

    fun deleteCookies() {
        viewModelScope.launch {
            repository.cookieManager.deleteCookies()
            repository.preferences.setCookiesEnabled(false)
            refreshState()
        }
    }

    fun updateYtDlp() {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingYtDlp = true, updateSuccess = false, error = null) }
            when (val outcome = updateYtDlpUseCase()) {
                is YtDlpUpdater.UpdateOutcome.Success -> {
                    _uiState.update {
                        it.copy(
                            isUpdatingYtDlp = false,
                            versions = outcome.versions,
                            updateSuccess = true
                        )
                    }
                }
                is YtDlpUpdater.UpdateOutcome.Failure -> {
                    _uiState.update {
                        it.copy(
                            isUpdatingYtDlp = false,
                            error = outcome.error
                        )
                    }
                }
            }
        }
    }

    fun clearStatusFlags() {
        _uiState.update {
            it.copy(
                updateSuccess = false,
                cookieImportSuccess = false,
                cookieImportError = false,
                error = null
            )
        }
    }
}
