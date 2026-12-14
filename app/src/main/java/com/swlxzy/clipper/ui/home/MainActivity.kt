package com.swlxzy.clipper.ui.home

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import coil.load
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.swlxzy.clipper.R
import com.swlxzy.clipper.data.model.ClipStage
import com.swlxzy.clipper.data.model.ClipperError
import com.swlxzy.clipper.data.model.ErrorType
import com.swlxzy.clipper.data.model.VideoFormatOption
import com.swlxzy.clipper.databinding.ActivityMainBinding
import com.swlxzy.clipper.ui.settings.SettingsActivity
import com.swlxzy.clipper.util.TimeFormatter
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()

    private var loadedVideoId: String? = null
    private var lastResolutionsKey: String = ""

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional notification permission */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        requestNotificationPermissionIfNeeded()
        setupWebView()
        setupListeners()
        observeState()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        binding.webViewPlayer.apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    loadedVideoId?.let { id ->
                        evaluateJavascript("loadVideo('$id')", null)
                    }
                }
            }
            addJavascriptInterface(YouTubeJsBridge(), "ClipperBridge")
            loadUrl("file:///android_asset/youtube_player.html")
        }
    }

    private fun setupListeners() {
        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        binding.btnFetchInfo.setOnClickListener {
            val url = binding.etUrl.text?.toString().orEmpty()
            viewModel.fetchVideoInfo(url)
        }

        binding.btnSetStart.setOnClickListener {
            val current = viewModel.uiState.value.currentPlayerSeconds
            viewModel.setStartSeconds(current)
            binding.etStartTime.setText(TimeFormatter.formatSeconds(current))
        }

        binding.btnSetEnd.setOnClickListener {
            val current = viewModel.uiState.value.currentPlayerSeconds
            viewModel.setEndSeconds(current)
            binding.etEndTime.setText(TimeFormatter.formatSeconds(current))
        }

        binding.btnPreviewStart.setOnClickListener {
            val sec = TimeFormatter.parseTimeToSeconds(binding.etStartTime.text?.toString().orEmpty())
                ?: viewModel.uiState.value.startSeconds
            binding.webViewPlayer.evaluateJavascript("seekToSeconds($sec)", null)
        }

        binding.btnPreviewEnd.setOnClickListener {
            val sec = TimeFormatter.parseTimeToSeconds(binding.etEndTime.text?.toString().orEmpty())
                ?: viewModel.uiState.value.endSeconds
            val previewSec = (sec - 3L).coerceAtLeast(0L)
            binding.webViewPlayer.evaluateJavascript("seekToSeconds($previewSec)", null)
        }

        binding.switchPreciseCut.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setPreciseCut(isChecked)
        }

        binding.btnCreateClip.setOnClickListener {
            val url = binding.etUrl.text?.toString().orEmpty()
            val startSec = TimeFormatter.parseTimeToSeconds(binding.etStartTime.text?.toString().orEmpty())
            val endSec = TimeFormatter.parseTimeToSeconds(binding.etEndTime.text?.toString().orEmpty())
            if (startSec == null || endSec == null) {
                showErrorDialog(ClipperError(ErrorType.INVALID_TIME_RANGE))
                return@setOnClickListener
            }
            viewModel.startClip(url, startSec, endSec)
        }

        binding.btnCancelClip.setOnClickListener {
            viewModel.cancelClip()
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressFetch.visibility = if (state.isFetchingInfo) View.VISIBLE else View.GONE
                    binding.btnFetchInfo.isEnabled = !state.isFetchingInfo && !state.isClipping

                    val info = state.videoInfo
                    binding.cardVideoInfo.visibility = if (info != null) View.VISIBLE else View.GONE
                    if (info != null) {
                        binding.tvVideoTitle.text = info.title
                        binding.tvVideoMeta.text = getString(
                            R.string.video_meta_format,
                            info.uploader.ifBlank { getString(R.string.unknown_uploader) },
                            TimeFormatter.formatSeconds(info.durationSeconds)
                        )
                        if (info.thumbnailUrl.isNotBlank()) {
                            binding.ivThumbnail.load(info.thumbnailUrl)
                        }

                        if (loadedVideoId != info.id && info.id.isNotBlank()) {
                            loadedVideoId = info.id
                            binding.webViewPlayer.evaluateJavascript("loadVideo('${info.id}')", null)
                            binding.etStartTime.setText(TimeFormatter.formatSeconds(state.startSeconds))
                            binding.etEndTime.setText(TimeFormatter.formatSeconds(state.endSeconds))
                        }

                        renderResolutionChips(info.resolutions, state.selectedMaxHeight)
                    }

                    binding.tvEmbedError.visibility = if (state.embedError) View.VISIBLE else View.GONE

                    binding.tvPlayerTime.text = getString(
                        R.string.player_time_format,
                        TimeFormatter.formatSeconds(state.currentPlayerSeconds)
                    )

                    val progress = state.clipProgress
                    binding.cardProgress.visibility = if (state.isClipping && progress != null) View.VISIBLE else View.GONE
                    if (progress != null) {
                        binding.tvProgressStage.text = stageLabel(progress.stage)
                        binding.progressClip.progress = progress.percent
                        val etaText = if (progress.etaSeconds >= 0) {
                            TimeFormatter.formatSeconds(progress.etaSeconds)
                        } else {
                            getString(R.string.eta_calculating)
                        }
                        val processedText = if (progress.totalTimeMs > 0) {
                            "${TimeFormatter.formatMillis(progress.processedTimeMs)} / ${TimeFormatter.formatMillis(progress.totalTimeMs)}"
                        } else {
                            "${progress.percent}%"
                        }
                        binding.tvProgressDetail.text = getString(
                            R.string.progress_detail_format,
                            progress.percent,
                            processedText,
                            progress.speedText.ifBlank { "-" },
                            etaText
                        )
                    }

                    binding.btnCreateClip.isEnabled = info != null && !state.isClipping

                    val result = state.clipResult
                    binding.cardResult.visibility = if (result != null) View.VISIBLE else View.GONE
                    if (result != null) {
                        binding.tvResultMessage.text = getString(R.string.clip_saved_format, result.outputFilename)
                    }

                    val error = state.error
                    binding.cardError.visibility = if (error != null) View.VISIBLE else View.GONE
                    if (error != null) {
                        binding.tvErrorMessage.text = errorMessage(error)
                        binding.btnErrorDetails.visibility =
                            if (!error.technicalDetail.isNullOrBlank() || !error.recoveredTempPath.isNullOrBlank()) {
                                View.VISIBLE
                            } else {
                                View.GONE
                            }
                        binding.btnErrorDetails.setOnClickListener {
                            showErrorDialog(error)
                        }
                    }
                }
            }
        }
    }

    private fun renderResolutionChips(resolutions: List<VideoFormatOption>, selectedHeight: Int) {
        val key = "${resolutions.joinToString(",") { it.height.toString() }}|$selectedHeight"
        if (key == lastResolutionsKey) return
        lastResolutionsKey = key

        binding.chipGroupResolution.removeAllViews()

        val autoChip = Chip(this).apply {
            text = getString(R.string.resolution_auto)
            isCheckable = true
            isChecked = selectedHeight == 0
            setOnClickListener { viewModel.selectResolution(0) }
        }
        binding.chipGroupResolution.addView(autoChip)

        for (opt in resolutions) {
            val chip = Chip(this).apply {
                text = opt.label
                isCheckable = true
                isChecked = selectedHeight == opt.height
                setOnClickListener { viewModel.selectResolution(opt.height) }
            }
            binding.chipGroupResolution.addView(chip)
        }
    }

    private fun stageLabel(stage: ClipStage): String {
        return when (stage) {
            ClipStage.PREPARING -> getString(R.string.stage_preparing)
            ClipStage.DOWNLOADING -> getString(R.string.stage_downloading)
            ClipStage.CLIPPING -> getString(R.string.stage_clipping)
            ClipStage.EXPORTING -> getString(R.string.stage_exporting)
            ClipStage.COMPLETED -> getString(R.string.stage_completed)
            ClipStage.FAILED -> getString(R.string.stage_failed)
            ClipStage.CANCELLED -> getString(R.string.stage_cancelled)
        }
    }

    private fun errorMessage(error: ClipperError): String {
        return when (error.type) {
            ErrorType.INVALID_URL -> getString(R.string.err_invalid_url)
            ErrorType.INFO_FETCH_FAILED -> getString(R.string.err_info_fetch_failed)
            ErrorType.VIDEO_RESTRICTED -> getString(R.string.err_video_restricted)
            ErrorType.INVALID_COOKIES -> getString(R.string.err_invalid_cookies)
            ErrorType.RESOLUTION_UNAVAILABLE -> getString(R.string.err_resolution_unavailable)
            ErrorType.YTDLP_UPDATE_FAILED -> getString(R.string.err_ytdlp_update_failed)
            ErrorType.FFMPEG_FAILED -> getString(R.string.err_ffmpeg_failed)
            ErrorType.INSUFFICIENT_STORAGE -> getString(R.string.err_insufficient_storage)
            ErrorType.SAF_PERMISSION_LOST -> getString(R.string.err_saf_permission_lost)
            ErrorType.FILE_EXPORT_FAILED -> getString(R.string.err_file_export_failed)
            ErrorType.NETWORK_ERROR -> getString(R.string.err_network)
            ErrorType.EMBED_BLOCKED -> getString(R.string.err_embed_blocked)
            ErrorType.INVALID_TIME_RANGE -> getString(R.string.err_invalid_time_range)
            ErrorType.CANCELLED -> getString(R.string.err_cancelled)
        }
    }

    private fun showErrorDialog(error: ClipperError) {
        val message = buildString {
            append(errorMessage(error))
            if (!error.recoveredTempPath.isNullOrBlank()) {
                append("\n\n")
                append(getString(R.string.recovered_temp_file_format, error.recoveredTempPath))
            }
            if (!error.technicalDetail.isNullOrBlank()) {
                append("\n\n")
                append(error.technicalDetail)
            }
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.error_technical_title)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    inner class YouTubeJsBridge {
        @JavascriptInterface
        fun onTimeUpdate(seconds: Double) {
            runOnUiThread {
                viewModel.updatePlayerPosition(seconds.toLong().coerceAtLeast(0L))
            }
        }

        @JavascriptInterface
        fun onEmbedError(code: Int) {
            runOnUiThread {
                if (code == 101 || code == 150 || code == 153 || code == 5) {
                    viewModel.onEmbedBlocked()
                }
            }
        }
    }
}
