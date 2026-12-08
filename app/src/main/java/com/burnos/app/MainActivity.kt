package com.burnos.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.burnos.app.ui.theme.BurnOsTheme
import com.burnos.app.ui.workspace.WorkspaceScreen
import com.burnos.app.ui.workspace.WorkspaceViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as BurnOsApp

        setContent {
            val vm: WorkspaceViewModel = viewModel(factory = WorkspaceViewModel.Factory(app.container))
            val uiState by vm.uiState.collectAsState()

            val notifLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) {
                app.container.timerController.refreshPermissions()
            }

            LaunchedEffect(Unit) {
                app.container.timerController.attachPermissionRequester {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            BurnOsTheme(darkMode = uiState.settings.darkMode) {
                WorkspaceScreen(
                    vm = vm,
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
