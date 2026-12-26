package com.enmedia.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enmedia.app.ui.ENmediaRoot
import com.enmedia.app.ui.MainViewModel
import com.enmedia.app.ui.theme.ENmediaTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val engineReady by ENmediaApp.engineReady.collectAsStateWithLifecycle()
            val engineError by ENmediaApp.engineError.collectAsStateWithLifecycle()

            val cookiesPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    viewModel.importCookies(uri)
                }
            }

            ENmediaTheme {
                ENmediaRoot(
                    state = state,
                    engineReady = engineReady,
                    engineError = engineError,
                    onSelectTab = viewModel::selectTab,
                    onSelectPlatform = viewModel::selectPlatform,
                    onUrlChange = viewModel::updateUrl,
                    onClearUrl = viewModel::clearUrl,
                    onProbe = { viewModel.probeCurrentUrl() },
                    onSelectMode = viewModel::selectMode,
                    onSelectOption = viewModel::selectOption,
                    onStartDownload = viewModel::startDownload,
                    onCancelDownload = viewModel::cancelDownload,
                    onSetHistoryFilter = viewModel::setHistoryFilter,
                    onDeleteHistory = viewModel::deleteHistoryItem,
                    onToggleSponsor = viewModel::toggleSponsorBlock,
                    onToggleSubtitles = viewModel::toggleEmbedSubtitles,
                    onImportCookies = { cookiesPicker.launch(arrayOf("text/*", "*/*")) },
                    onClearCookies = viewModel::clearCookies,
                    onUpdateEngine = viewModel::updateYtDlp,
                    onDismissToast = viewModel::clearToast
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                viewModel.handleIncomingShare(shared)
            }
        }
    }
}
