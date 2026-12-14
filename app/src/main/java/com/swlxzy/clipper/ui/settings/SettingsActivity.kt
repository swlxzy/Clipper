package com.swlxzy.clipper.ui.settings

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.swlxzy.clipper.R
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

        setupListeners()
        observeState()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun setupListeners() {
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
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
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
