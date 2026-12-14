package com.swlxzy.clipper.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.swlxzy.clipper.BuildConfig
import com.swlxzy.clipper.R
import com.swlxzy.clipper.data.model.QualityMode
import com.swlxzy.clipper.data.model.ThemeMode
import com.swlxzy.clipper.databinding.ActivitySettingsBinding
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val viewModel: SettingsViewModel by viewModels()

    private val folderPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.setOutputFolder(uri)
        }
    }

    private val cookiesPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importCookies(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarSettings)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        binding.tvAboutVersion.text = getString(R.string.about_version_format, BuildConfig.VERSION_NAME)

        setupListeners()
        observeState()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun setupListeners() {
        binding.chipThemeSystem.setOnClickListener { viewModel.setThemeMode(ThemeMode.SYSTEM) }
        binding.chipThemeLight.setOnClickListener { viewModel.setThemeMode(ThemeMode.LIGHT) }
        binding.chipThemeDark.setOnClickListener { viewModel.setThemeMode(ThemeMode.DARK) }

        binding.chipLangSystem.setOnClickListener { viewModel.setLanguageTag(null) }
        binding.chipLangTr.setOnClickListener { viewModel.setLanguageTag("tr") }
        binding.chipLangEn.setOnClickListener { viewModel.setLanguageTag("en") }

        binding.chipQualityBest.setOnClickListener { viewModel.setQualityMode(QualityMode.AUTO_BEST) }
        binding.chipQualityLowest.setOnClickListener { viewModel.setQualityMode(QualityMode.AUTO_LOWEST) }
        binding.chipQualityManual.setOnClickListener { viewModel.setQualityMode(QualityMode.MANUAL) }

        binding.chipHeight2160.setOnClickListener { viewModel.setDefaultManualHeight(2160) }
        binding.chipHeight1440.setOnClickListener { viewModel.setDefaultManualHeight(1440) }
        binding.chipHeight1080.setOnClickListener { viewModel.setDefaultManualHeight(1080) }
        binding.chipHeight720.setOnClickListener { viewModel.setDefaultManualHeight(720) }
        binding.chipHeight480.setOnClickListener { viewModel.setDefaultManualHeight(480) }
        binding.chipHeight360.setOnClickListener { viewModel.setDefaultManualHeight(360) }

        binding.btnSelectOutputFolder.setOnClickListener {
            folderPickerLauncher.launch(null)
        }

        binding.btnImportCookies.setOnClickListener {
            cookiesPickerLauncher.launch(arrayOf("text/plain", "text/*", "*/*"))
        }

        binding.switchCookiesEnabled.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setCookiesEnabled(isChecked)
        }

        binding.btnDeleteCookies.setOnClickListener {
            viewModel.deleteCookies()
        }

        binding.btnUpdateYtDlp.setOnClickListener {
            viewModel.updateYtDlp()
        }

        binding.btnOpenGithub.setOnClickListener {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.github_repo_url)))
            startActivity(intent)
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.chipThemeSystem.isChecked = state.themeMode == ThemeMode.SYSTEM
                    binding.chipThemeLight.isChecked = state.themeMode == ThemeMode.LIGHT
                    binding.chipThemeDark.isChecked = state.themeMode == ThemeMode.DARK

                    val currentLang = AppCompatDelegate.getApplicationLocales().toLanguageTags()
                    binding.chipLangSystem.isChecked = currentLang.isBlank()
                    binding.chipLangTr.isChecked = currentLang.startsWith("tr")
                    binding.chipLangEn.isChecked = currentLang.startsWith("en")

                    binding.chipQualityBest.isChecked = state.qualityMode == QualityMode.AUTO_BEST
                    binding.chipQualityLowest.isChecked = state.qualityMode == QualityMode.AUTO_LOWEST
                    binding.chipQualityManual.isChecked = state.qualityMode == QualityMode.MANUAL

                    val showManual = state.qualityMode == QualityMode.MANUAL
                    binding.llManualHeightSection.visibility = if (showManual) View.VISIBLE else View.GONE
                    binding.chipHeight2160.isChecked = state.defaultManualHeight == 2160
                    binding.chipHeight1440.isChecked = state.defaultManualHeight == 1440
                    binding.chipHeight1080.isChecked = state.defaultManualHeight == 1080
                    binding.chipHeight720.isChecked = state.defaultManualHeight == 720
                    binding.chipHeight480.isChecked = state.defaultManualHeight == 480
                    binding.chipHeight360.isChecked = state.defaultManualHeight == 360

                    binding.tvOutputFolderStatus.text = if (state.hasOutputPermission && !state.outputFolderName.isNullOrBlank()) {
                        getString(R.string.output_folder_selected_format, state.outputFolderName)
                    } else {
                        getString(R.string.output_folder_not_selected)
                    }

                    binding.tvCookiesStatus.text = if (state.hasCookiesFile) {
                        getString(R.string.cookies_status_present)
                    } else {
                        getString(R.string.cookies_status_absent)
                    }
                    binding.switchCookiesEnabled.isEnabled = state.hasCookiesFile
                    binding.switchCookiesEnabled.isChecked = state.cookiesEnabled
                    binding.btnDeleteCookies.isEnabled = state.hasCookiesFile

                    val versions = state.versions
                    binding.tvYtDlpVersion.text = if (versions != null) {
                        getString(
                            R.string.ytdlp_version_format,
                            versions.ytDlp,
                            versions.ytDlpEjs
                        )
                    } else {
                        getString(R.string.ytdlp_version_loading)
                    }

                    binding.progressUpdateYtDlp.visibility = if (state.isUpdatingYtDlp) View.VISIBLE else View.GONE
                    binding.btnUpdateYtDlp.isEnabled = !state.isUpdatingYtDlp

                    binding.tvRuntimeDiagnostics.text = getString(
                        R.string.runtime_diagnostics_format,
                        if (state.hasQuickJs) getString(R.string.status_active) else getString(R.string.status_missing),
                        if (state.hasHardwareEncoder) getString(R.string.status_active) else getString(R.string.status_fallback)
                    )

                    if (state.updateSuccess) {
                        Toast.makeText(this@SettingsActivity, R.string.ytdlp_update_success, Toast.LENGTH_SHORT).show()
                        viewModel.clearStatusFlags()
                    }
                    if (state.cookieImportSuccess) {
                        Toast.makeText(this@SettingsActivity, R.string.cookies_import_success, Toast.LENGTH_SHORT).show()
                        viewModel.clearStatusFlags()
                    }
                    if (state.cookieImportError) {
                        Toast.makeText(this@SettingsActivity, R.string.err_invalid_cookies, Toast.LENGTH_LONG).show()
                        viewModel.clearStatusFlags()
                    }
                    if (state.error != null) {
                        Toast.makeText(this@SettingsActivity, R.string.err_ytdlp_update_failed, Toast.LENGTH_LONG).show()
                        viewModel.clearStatusFlags()
                    }
                }
            }
        }
    }
}
