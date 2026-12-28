package com.northfield.vectorquote

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.northfield.vectorquote.ui.ActiveModalSheet
import com.northfield.vectorquote.ui.VectorQuoteViewModel
import com.northfield.vectorquote.ui.screens.VectorWorkbenchScreen
import com.northfield.vectorquote.ui.theme.VectorQuoteTheme

class MainActivity : ComponentActivity() {
    private val viewModel: VectorQuoteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        setContent {
            val state by viewModel.uiState.collectAsState()
            VectorQuoteTheme(
                themeMode = state.preferences.themeMode,
                dynamicColor = state.preferences.dynamicColorEnabled,
            ) {
                VectorWorkbenchScreen(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            "com.northfield.vectorquote.ACTION_IMPORT" -> viewModel.openModal(ActiveModalSheet.IMPORT)
            "com.northfield.vectorquote.ACTION_AI_SKETCH" -> viewModel.openModal(ActiveModalSheet.AI_SKETCH)
            Intent.ACTION_VIEW -> intent.data?.let { viewModel.importVectorFromUri(it) }
            Intent.ACTION_SEND -> {
                val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (streamUri != null) {
                    viewModel.importVectorFromUri(streamUri)
                } else {
                    intent.getStringExtra(Intent.EXTRA_TEXT)?.let { raw ->
                        viewModel.parsePastedMarkup(raw)
                    }
                }
            }
        }
    }
}
