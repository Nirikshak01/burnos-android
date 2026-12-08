package com.burnos.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.burnos.app.ui.onboarding.OnboardingScreen
import com.burnos.app.ui.theme.BurnOsTheme
import com.burnos.app.ui.workspace.WorkspaceScreen
import com.burnos.app.ui.workspace.WorkspaceViewModel
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as BurnOsApp

        setContent {
            val vm: WorkspaceViewModel = viewModel(factory = WorkspaceViewModel.Factory(app.container))
            val uiState by vm.uiState.collectAsState()
            val avatarBitmap by vm.avatarBitmap.collectAsState()

            LaunchedEffect(uiState.settings.darkMode) {
                if (uiState.settings.darkMode) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        ),
                    )
                }
            }

            val notifLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) {
                app.container.timerController.refreshPermissions()
            }

            val voiceLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult(),
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    val spoken = result.data
                        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                        ?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        val existing = uiState.promptInput
                        val merged = if (existing.isBlank()) spoken else "$existing $spoken"
                        vm.updatePromptInput(merged)
                    }
                }
            }

            LaunchedEffect(Unit) {
                app.container.timerController.attachPermissionRequester {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            BurnOsTheme(darkMode = uiState.settings.darkMode) {
                if (uiState.settingsLoaded && !uiState.settings.onboardingCompleted) {
                    OnboardingScreen(
                        state = uiState,
                        avatarBitmap = avatarBitmap,
                        onDetectModels = vm::detectProviderAndModels,
                        onSelectModel = vm::selectDetectedModel,
                        onUpdateProfileName = vm::setProfileName,
                        onPickProfileImage = vm::pickProfileImage,
                        onClearProfileImage = vm::clearProfileImage,
                        onFinish = vm::completeOnboarding,
                    )
                } else {
                    WorkspaceScreen(
                        vm = vm,
                        onVoiceInputClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                                )
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your BurnOS prompt")
                            }
                            runCatching { voiceLauncher.launch(intent) }.onFailure {
                                vm.showNotice("Voice input is unavailable on this device.")
                            }
                        },
                        onOpenExternalUrl = { url ->
                            if (url.startsWith("https://", ignoreCase = true)) {
                                runCatching {
                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
