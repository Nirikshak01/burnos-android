package com.burnos.app

import android.app.Application
import com.burnos.app.data.db.BurnOsDatabase
import com.burnos.app.data.db.SessionRepository
import com.burnos.app.data.llm.OpenAiSseClient
import com.burnos.app.data.llm.SystemPromptLoader
import com.burnos.app.data.prefs.SettingsRepository
import com.burnos.app.data.showcase.ShowcaseRepository
import com.burnos.app.data.storage.AvatarStorage
import com.burnos.app.data.storage.StorageManager
import com.burnos.app.data.timer.FocusTimerController
import com.burnos.app.ui.renderer.OfficialOpenUiRenderer
import com.burnos.app.ui.renderer.UiRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(app: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val database = BurnOsDatabase.build(app)
    val sessionRepository = SessionRepository(database)
    val settingsRepository = SettingsRepository(app)
    val sseClient = OpenAiSseClient(app)
    val promptLoader = SystemPromptLoader(app)
    val showcaseRepository = ShowcaseRepository(app)
    val avatarStorage = AvatarStorage(app)
    val storageManager = StorageManager(app, sseClient, sessionRepository)
    val timerController = FocusTimerController(app, appScope)
    val uiRenderer: UiRenderer = OfficialOpenUiRenderer()
}

class BurnOsApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
