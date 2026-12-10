package com.burnos.app.ui.workspace

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.burnos.app.AppContainer
import com.burnos.app.data.db.MiniAppSessionEntity
import com.burnos.app.data.db.ProjectEntity
import com.burnos.app.data.db.ProjectLinkEntity
import com.burnos.app.data.db.ScheduleEventEntity
import com.burnos.app.data.db.TodoEntity
import com.burnos.app.data.db.UserStateCodec
import com.burnos.app.data.llm.OpenAiRequestPlanner
import com.burnos.app.data.llm.PromptAssetUnavailableException
import com.burnos.app.data.llm.SseEvent
import com.burnos.app.data.prefs.AppSettings
import com.burnos.app.data.prefs.ProviderType
import com.burnos.app.data.showcase.ShowcaseSpec
import com.burnos.app.data.storage.StorageStats
import com.burnos.app.domain.note.NoteDocument
import com.burnos.app.domain.note.NoteMarkdownCodec
import com.burnos.app.domain.note.NoteType
import com.burnos.app.ui.openui.MiniAppInteractionBridge
import com.burnos.app.ui.openui.MiniAppUserState
import com.burnos.app.ui.openui.PersistedChecklistItem
import com.burnos.app.ui.openui.PersistedNote
import com.burnos.app.ui.renderer.UiAction
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DrawerDestination(val label: String) {
    HOME("New chat"),
    PROJECTS("Projects"),
    CRON("Cron"),
    NOTES("Notes"),
    TODO("To-do"),
    SCHEDULE("Schedule"),
    SETTINGS("Settings"),
}

data class WorkspaceUiState(
    val destination: DrawerDestination = DrawerDestination.HOME,
    val activeSessionId: String? = null,
    val title: String = "BurnOS",
    val activePrompt: String = "",
    val openUiSource: String = "",
    val openUiStateJson: String? = null,
    val userState: MiniAppUserState = MiniAppUserState(),
    val isSaved: Boolean = false,
    val isOfflineDemo: Boolean = false,
    val isStreaming: Boolean = false,
    val showRaw: Boolean = false,
    val errorBanner: String? = null,
    val missingKeyBanner: Boolean = false,
    val statusNotice: String? = null,
    val promptInput: String = "",
    val sessions: List<MiniAppSessionEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val settingsLoaded: Boolean = false,
    val showApiKeyModal: Boolean = false,
    val availableModels: List<String> = emptyList(),
    val isLoadingModels: Boolean = false,
    val modelsError: String? = null,
    val storageStats: StorageStats? = null,
    val pendingOpenUrl: String? = null,
    val todos: List<TodoEntity> = emptyList(),
    val scheduleEvents: List<ScheduleEventEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val projectLinks: List<ProjectLinkEntity> = emptyList(),
    val notes: List<NoteDocument> = emptyList(),
    val isPageAiBusy: Boolean = false,
)

class WorkspaceViewModel(private val container: AppContainer) : ViewModel(), MiniAppInteractionBridge {
    private val _uiState = MutableStateFlow(WorkspaceUiState())
    val uiState: StateFlow<WorkspaceUiState> = _uiState.asStateFlow()
    val avatarBitmap: StateFlow<Bitmap?> = container.avatarStorage.avatarBitmap

    val showcaseDemos: List<ShowcaseSpec> = container.showcaseRepository.demos
    val timerController = container.timerController
    val renderer = container.uiRenderer

    private var streamJob: Job? = null
    private var lastSubmittedPrompt: String = ""

    override val userState: MiniAppUserState
        get() = _uiState.value.userState

    init {
        viewModelScope.launch {
            container.sessionRepository.observeSessions().collect { list ->
                _uiState.update { it.copy(sessions = list) }
            }
        }
        viewModelScope.launch {
            container.settingsRepository.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings, settingsLoaded = true) }
            }
        }
        viewModelScope.launch {
            container.avatarStorage.loadInitial()
        }
        viewModelScope.launch {
            container.todoRepository.observeAll().collect { list ->
                _uiState.update { it.copy(todos = list) }
            }
        }
        viewModelScope.launch {
            container.scheduleRepository.observeAll().collect { list ->
                _uiState.update { it.copy(scheduleEvents = list) }
            }
        }
        viewModelScope.launch {
            container.projectRepository.observeProjects().collect { list ->
                _uiState.update { it.copy(projects = list) }
            }
        }
        viewModelScope.launch {
            container.projectRepository.observeLinks().collect { list ->
                _uiState.update { it.copy(projectLinks = list) }
            }
        }
        viewModelScope.launch {
            container.noteRepository.observeAll().collect { list ->
                _uiState.update { it.copy(notes = list) }
            }
        }
        viewModelScope.launch {
            val initialSettings = container.settingsRepository.settingsFlow.first()
            val savedId = initialSettings.activeSessionId
            if (!savedId.isNullOrBlank()) {
                val entity = container.sessionRepository.getById(savedId)
                if (entity != null) {
                    applyLoadedSession(entity)
                }
            }
        }
        refreshStorageStats()
    }

    fun navigateTo(destination: DrawerDestination) {
        if (destination == DrawerDestination.SETTINGS) {
            refreshStorageStats()
        }
        _uiState.update { it.copy(destination = destination) }
    }

    fun updatePromptInput(text: String) {
        _uiState.update { it.copy(promptInput = text) }
    }

    fun toggleRawView() {
        _uiState.update { it.copy(showRaw = !it.showRaw) }
    }

    fun toggleDarkMode() {
        val next = !_uiState.value.settings.darkMode
        viewModelScope.launch {
            container.settingsRepository.setDarkMode(next)
        }
    }

    fun setProfileName(name: String) {
        viewModelScope.launch {
            container.settingsRepository.setProfileName(name)
        }
    }

    fun pickProfileImage(uri: Uri) {
        viewModelScope.launch {
            val saved = container.avatarStorage.saveFromPickerUri(uri)
            if (saved == null) {
                showNotice("Could not load selected image.")
            }
        }
    }

    fun clearProfileImage() {
        viewModelScope.launch {
            container.avatarStorage.deleteAvatar()
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            container.settingsRepository.setOnboardingCompleted(true)
        }
    }

    fun openApiKeyModal() {
        _uiState.update { it.copy(showApiKeyModal = true, modelsError = null) }
    }

    fun dismissApiKeyModal() {
        _uiState.update { it.copy(showApiKeyModal = false) }
    }

    fun detectProviderAndModels(baseUrl: String, rawKey: String) {
        viewModelScope.launch {
            val cleanBase = OpenAiRequestPlanner.normalizeBaseUrl(baseUrl).getOrElse { error ->
                _uiState.update { it.copy(modelsError = error.message ?: "Enter a valid base URL.") }
                return@launch
            }
            val providerType = if (cleanBase.equals(ProviderType.OPENUI_GATEWAY.defaultBaseUrl, ignoreCase = true)) {
                ProviderType.OPENUI_GATEWAY
            } else {
                ProviderType.CUSTOM_OPENAI
            }
            container.settingsRepository.setProviderType(providerType)
            if (providerType == ProviderType.CUSTOM_OPENAI) {
                val currentModel = container.settingsRepository.settingsFlow.first().customModel
                container.settingsRepository.setCustomProvider(cleanBase, currentModel)
            }
            val cleanKey = rawKey.trim()
            if (cleanKey.isNotEmpty()) {
                container.settingsRepository.saveApiKey(providerType, cleanKey)
            }
            val effectiveKey = cleanKey.ifEmpty {
                container.settingsRepository.getDecryptedApiKey(providerType)
            }
            if (effectiveKey.isBlank()) {
                _uiState.update { it.copy(modelsError = "Enter an API key to query /models.") }
                return@launch
            }
            _uiState.update { it.copy(isLoadingModels = true, modelsError = null, missingKeyBanner = false) }
            val result = container.sseClient.fetchModels(cleanBase, effectiveKey)
            result.onSuccess { models ->
                _uiState.update {
                    it.copy(
                        isLoadingModels = false,
                        availableModels = models,
                        modelsError = if (models.isEmpty()) "No models returned by /models." else null,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingModels = false,
                        modelsError = err.message ?: "Failed to detect models.",
                    )
                }
            }
        }
    }

    fun selectDetectedModel(baseUrl: String, modelId: String) {
        viewModelScope.launch {
            val cleanBase = OpenAiRequestPlanner.normalizeBaseUrl(baseUrl).getOrElse { error ->
                showNotice(error.message ?: "Enter a valid provider base URL.")
                return@launch
            }
            val cleanModel = modelId.trim()
            if (cleanBase.equals(ProviderType.OPENUI_GATEWAY.defaultBaseUrl, ignoreCase = true)) {
                container.settingsRepository.setProviderType(ProviderType.OPENUI_GATEWAY)
                container.settingsRepository.setGatewayModel(cleanModel)
            } else {
                container.settingsRepository.setProviderType(ProviderType.CUSTOM_OPENAI)
                container.settingsRepository.setCustomProvider(cleanBase, cleanModel)
            }
            _uiState.update { it.copy(statusNotice = "Model set to $cleanModel", showApiKeyModal = false) }
        }
    }

    fun newWorkspace() {
        streamJob?.cancel()
        _uiState.update {
            it.copy(
                destination = DrawerDestination.HOME,
                activeSessionId = null,
                title = "BurnOS",
                activePrompt = "",
                openUiSource = "",
                openUiStateJson = null,
                userState = MiniAppUserState(),
                isSaved = false,
                isOfflineDemo = false,
                isStreaming = false,
                showRaw = false,
                errorBanner = null,
                missingKeyBanner = false,
                statusNotice = null,
            )
        }
        viewModelScope.launch {
            container.settingsRepository.setActiveSessionId(null)
        }
    }

    fun submitPrompt(overridePrompt: String? = null) {
        val raw = (overridePrompt ?: _uiState.value.promptInput).trim()
        if (raw.isEmpty()) return
        if (overridePrompt == null) {
            _uiState.update { it.copy(promptInput = "") }
        }
        lastSubmittedPrompt = raw
        val previousSource = _uiState.value.openUiSource.takeIf { it.isNotBlank() && !_uiState.value.isOfflineDemo }
        val previousPrompt = if (previousSource != null) _uiState.value.activePrompt else null
        launchLiveStream(prompt = raw, previousSource = previousSource, previousPrompt = previousPrompt)
    }

    fun retryLastPrompt() {
        val prompt = lastSubmittedPrompt.ifBlank { _uiState.value.activePrompt }
        if (prompt.isBlank()) return
        launchLiveStream(prompt = prompt, previousSource = null)
    }

    fun stopStreaming() {
        streamJob?.cancel()
        val hasContent = _uiState.value.openUiSource.isNotBlank()
        _uiState.update {
            it.copy(
                isStreaming = false,
                activeSessionId = if (hasContent) it.activeSessionId else null,
                statusNotice = if (hasContent) "Generation stopped." else "Cancelled.",
            )
        }
        if (hasContent) {
            persistActiveSession()
        }
    }

    fun launchShowcase(spec: ShowcaseSpec) {
        streamJob?.cancel()
        // Deterministic ID prevents duplicate history entries when reopening a demo.
        val sessionId = "showcase_${spec.id}"
        streamJob = viewModelScope.launch {
            val existing = container.sessionRepository.getById(sessionId)
            val restoredUserState = UserStateCodec.decode(existing?.userStateJson)
            _uiState.update {
                it.copy(
                    destination = DrawerDestination.HOME,
                    activeSessionId = sessionId,
                    title = existing?.title ?: spec.title,
                    activePrompt = spec.prompt,
                    openUiSource = "",
                    openUiStateJson = existing?.openUiStateJson,
                    userState = restoredUserState,
                    isSaved = existing?.isSaved ?: false,
                    isOfflineDemo = true,
                    isStreaming = true,
                    showRaw = false,
                    errorBanner = null,
                    missingKeyBanner = false,
                    statusNotice = null,
                )
            }
            container.settingsRepository.setActiveSessionId(sessionId)
            container.showcaseRepository.streamSimulated(spec).collect { partial ->
                _uiState.update { it.copy(openUiSource = partial) }
            }
            _uiState.update { it.copy(isStreaming = false) }
            persistActiveSessionNow(providerLabel = "Offline demo")
        }
    }

    fun openSession(entity: MiniAppSessionEntity) {
        streamJob?.cancel()
        applyLoadedSession(entity)
        viewModelScope.launch {
            container.settingsRepository.setActiveSessionId(entity.id)
        }
    }

    fun renameSession(id: String, newTitle: String) {
        val cleaned = newTitle.trim()
        if (cleaned.isEmpty()) return
        if (_uiState.value.activeSessionId == id) {
            _uiState.update { it.copy(title = cleaned) }
        }
        viewModelScope.launch {
            container.sessionRepository.renameSession(id, cleaned)
        }
    }

    fun toggleSavedCurrent() {
        val id = _uiState.value.activeSessionId ?: return
        val next = !_uiState.value.isSaved
        _uiState.update {
            it.copy(
                isSaved = next,
                statusNotice = if (next) "Saved mini-app." else "Removed from saved.",
            )
        }
        viewModelScope.launch {
            persistActiveSessionNow()
            container.sessionRepository.setSaved(id, next)
        }
    }

    fun deleteSession(id: String) {
        viewModelScope.launch {
            container.sessionRepository.deleteSession(id)
            if (_uiState.value.activeSessionId == id) {
                newWorkspace()
            }
            refreshStorageStats()
        }
    }

    fun handleUiAction(action: UiAction) {
        when (action) {
            is UiAction.Save -> {
                val id = _uiState.value.activeSessionId ?: return
                val nextTitle = action.title?.takeIf { it.isNotBlank() } ?: _uiState.value.title
                _uiState.update {
                    it.copy(
                        title = nextTitle,
                        isSaved = true,
                        statusNotice = "Saved \"$nextTitle\" offline.",
                    )
                }
                viewModelScope.launch {
                    persistActiveSessionNow()
                    container.sessionRepository.setSaved(id, true)
                }
            }
            is UiAction.StartTimer -> {
                timerController.startOrResume(
                    timerId = "action_${action.label.hashCode()}",
                    label = action.label,
                    durationSeconds = action.seconds.coerceAtLeast(1L),
                )
            }
            is UiAction.Toggle -> {
                val nextMap = _uiState.value.userState.toggles.toMutableMap().apply {
                    put(action.key, action.value)
                }
                updateUserState { it.copy(toggles = nextMap) }
            }
            is UiAction.OpenUrl -> {
                val trimmed = action.url.trim()
                if (trimmed.startsWith("https://", ignoreCase = true)) {
                    _uiState.update { it.copy(pendingOpenUrl = trimmed) }
                } else {
                    _uiState.update { it.copy(statusNotice = "Blocked non-HTTPS link.") }
                }
            }
            is UiAction.Refine -> {
                submitPrompt(action.prompt)
            }
        }
    }

    fun dismissOpenUrl() {
        _uiState.update { it.copy(pendingOpenUrl = null) }
    }

    fun showNotice(message: String) {
        _uiState.update { it.copy(statusNotice = message) }
    }

    fun clearStatusNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }

    fun onOpenUiStateChanged(json: String) {
        val sessionId = _uiState.value.activeSessionId ?: return
        _uiState.update { it.copy(openUiStateJson = json) }
        viewModelScope.launch {
            container.sessionRepository.updateOpenUiState(sessionId, json)
        }
    }

    // ---- Workspace Pages (To-do, Schedule, Projects, Notes) ----

    fun addTodo(title: String, dueDateIso: String?) {
        if (title.isBlank()) return
        viewModelScope.launch { container.todoRepository.addTodo(title, dueDateIso) }
    }

    fun toggleTodo(id: String) {
        viewModelScope.launch { container.todoRepository.toggleTodo(id) }
    }

    fun updateTodo(id: String, title: String, dueDateIso: String?) {
        if (title.isBlank()) return
        viewModelScope.launch { container.todoRepository.updateTodo(id, title, dueDateIso) }
    }

    fun deleteTodo(id: String) {
        viewModelScope.launch { container.todoRepository.deleteTodo(id) }
    }

    fun aiCreateTodos(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPageAiBusy = true) }
            container.aiAssistant.generateTodos(clean)
                .onSuccess { items ->
                    items.forEach { container.todoRepository.addTodo(it.title, it.dueDateIso) }
                    showNotice("Added ${items.size} to-do item(s).")
                }
                .onFailure { showNotice(it.message ?: "AI to-do request failed.") }
            _uiState.update { it.copy(isPageAiBusy = false) }
        }
    }

    fun saveScheduleEvent(
        id: String? = null,
        title: String,
        dateIso: String,
        timeHm: String,
        notes: String = "",
        reminderMinutesBefore: Int = 15,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            container.scheduleRepository.upsertEvent(id, title, dateIso, timeHm, notes, reminderMinutesBefore)
        }
    }

    fun deleteScheduleEvent(id: String) {
        viewModelScope.launch { container.scheduleRepository.deleteEvent(id) }
    }

    fun aiCreateScheduleEvents(prompt: String, selectedDateIso: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPageAiBusy = true) }
            container.aiAssistant.generateScheduleEvents(clean, selectedDateIso)
                .onSuccess { events ->
                    events.forEach {
                        container.scheduleRepository.upsertEvent(null, it.title, it.dateIso, it.timeHm, it.notes, 15)
                    }
                    showNotice("Scheduled ${events.size} event(s).")
                }
                .onFailure { showNotice(it.message ?: "AI schedule request failed.") }
            _uiState.update { it.copy(isPageAiBusy = false) }
        }
    }

    fun saveProject(id: String? = null, name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch { container.projectRepository.saveProject(id, name, description) }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch { container.projectRepository.deleteProject(id) }
    }

    fun linkItemToProject(projectId: String, itemType: String, itemId: String) {
        viewModelScope.launch { container.projectRepository.linkItem(projectId, itemType, itemId) }
    }

    fun unlinkItemFromProject(projectId: String, itemType: String, itemId: String) {
        viewModelScope.launch { container.projectRepository.unlinkItem(projectId, itemType, itemId) }
    }

    fun aiCreateProject(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPageAiBusy = true) }
            container.aiAssistant.generateProject(clean)
                .onSuccess { draft ->
                    container.projectRepository.saveProject(null, draft.name, draft.description)
                    showNotice("Created project \"${draft.name}\".")
                }
                .onFailure { showNotice(it.message ?: "AI project request failed.") }
            _uiState.update { it.copy(isPageAiBusy = false) }
        }
    }

    suspend fun createNoteAndOpen(type: NoteType = NoteType.NOTE): NoteDocument =
        container.noteRepository.createNote(type = type)

    fun saveNote(doc: NoteDocument) {
        viewModelScope.launch { container.noteRepository.saveNote(doc) }
    }

    fun togglePinNote(id: String) {
        viewModelScope.launch { container.noteRepository.togglePin(id) }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch { container.noteRepository.deleteNote(id) }
    }

    fun aiCreateNote(prompt: String, onCreated: (NoteDocument) -> Unit = {}) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPageAiBusy = true) }
            container.aiAssistant.generateNote(clean)
                .onSuccess { draft ->
                    val type = runCatching { NoteType.valueOf(draft.type) }.getOrDefault(NoteType.NOTE)
                    val blocks = NoteMarkdownCodec.importMarkdown(draft.markdown)
                    val doc = container.noteRepository.createNote(
                        title = draft.title,
                        type = type,
                        tags = draft.tags,
                        blocks = blocks,
                    )
                    showNotice("Created note \"${doc.title}\".")
                    onCreated(doc)
                }
                .onFailure { showNotice(it.message ?: "AI note request failed.") }
            _uiState.update { it.copy(isPageAiBusy = false) }
        }
    }

    // ---- MiniAppInteractionBridge ----

    override fun toggleChecklistItem(
        checklistId: String,
        itemId: String,
        defaults: List<PersistedChecklistItem>,
    ) {
        updateUserState { state ->
            val current = state.checklists[checklistId] ?: defaults
            val updated = current.map { item ->
                if (item.id == itemId) item.copy(done = !item.done) else item
            }
            state.copy(checklists = state.checklists + (checklistId to updated))
        }
    }

    override fun editChecklistItem(
        checklistId: String,
        itemId: String,
        newLabel: String,
        defaults: List<PersistedChecklistItem>,
    ) {
        updateUserState { state ->
            val current = state.checklists[checklistId] ?: defaults
            val updated = current.map { item ->
                if (item.id == itemId) item.copy(label = newLabel) else item
            }
            state.copy(checklists = state.checklists + (checklistId to updated))
        }
    }

    override fun addChecklistItem(
        checklistId: String,
        label: String,
        defaults: List<PersistedChecklistItem>,
    ) {
        updateUserState { state ->
            val current = state.checklists[checklistId] ?: defaults
            val added = current + PersistedChecklistItem(
                id = UUID.randomUUID().toString().take(8),
                label = label,
                done = false,
            )
            state.copy(checklists = state.checklists + (checklistId to added))
        }
    }

    override fun deleteChecklistItem(
        checklistId: String,
        itemId: String,
        defaults: List<PersistedChecklistItem>,
    ) {
        updateUserState { state ->
            val current = state.checklists[checklistId] ?: defaults
            val updated = current.filterNot { it.id == itemId }
            state.copy(checklists = state.checklists + (checklistId to updated))
        }
    }

    override fun saveNoteEdit(noteId: String, title: String, body: String) {
        updateUserState { state ->
            val note = PersistedNote(id = noteId, title = title, body = body)
            state.copy(notes = state.notes + (noteId to note))
        }
    }

    private fun updateUserState(transform: (MiniAppUserState) -> MiniAppUserState) {
        val next = transform(_uiState.value.userState)
        _uiState.update { it.copy(userState = next) }
        val sessionId = _uiState.value.activeSessionId ?: return
        viewModelScope.launch {
            persistActiveSessionNow()
            container.sessionRepository.updateUserState(sessionId, UserStateCodec.encode(next))
        }
    }

    // ---- Settings & Storage ----

    fun setProviderType(type: ProviderType) {
        viewModelScope.launch {
            container.settingsRepository.setProviderType(type)
            _uiState.update { it.copy(availableModels = emptyList(), modelsError = null) }
        }
    }

    fun updateGatewayModel(model: String) {
        viewModelScope.launch { container.settingsRepository.setGatewayModel(model) }
    }

    fun updateCustomProvider(baseUrl: String, model: String) {
        viewModelScope.launch { container.settingsRepository.setCustomProvider(baseUrl, model) }
    }

    fun saveApiKey(providerType: ProviderType, rawKey: String) {
        viewModelScope.launch {
            container.settingsRepository.saveApiKey(providerType, rawKey)
            _uiState.update {
                it.copy(
                    missingKeyBanner = false,
                    errorBanner = null,
                    statusNotice = if (rawKey.isBlank()) "API key cleared." else "API key encrypted & saved locally.",
                )
            }
        }
    }

    fun refreshModels() {
        viewModelScope.launch {
            val settings = container.settingsRepository.settingsFlow.first()
            val apiKey = container.settingsRepository.getDecryptedApiKey(settings.providerType)
            if (apiKey.isBlank()) {
                _uiState.update { it.copy(modelsError = "Paste an API key first to query /models.") }
                return@launch
            }
            _uiState.update { it.copy(isLoadingModels = true, modelsError = null) }
            val result = container.sseClient.fetchModels(settings.activeBaseUrl, apiKey)
            result.onSuccess { models ->
                _uiState.update {
                    it.copy(
                        isLoadingModels = false,
                        availableModels = models,
                        modelsError = if (models.isEmpty()) "No models returned." else null,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isLoadingModels = false, modelsError = err.message ?: "Failed to load models.")
                }
            }
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val stats = container.storageManager.measure()
            _uiState.update { it.copy(storageStats = stats) }
        }
    }

    fun clearCacheKeepSaved() {
        viewModelScope.launch {
            val stats = container.storageManager.clearCacheKeepSaved()
            _uiState.update {
                it.copy(
                    storageStats = stats,
                    statusNotice = "Cleared cache and unsaved history.",
                )
            }
        }
    }

    private fun launchLiveStream(prompt: String, previousSource: String?, previousPrompt: String? = null) {
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            val settings = container.settingsRepository.settingsFlow.first()
            val apiKey = container.settingsRepository.getDecryptedApiKey(settings.providerType)
            if (apiKey.isBlank()) {
                _uiState.update {
                    it.copy(
                        destination = DrawerDestination.HOME,
                        errorBanner = "Add your ${settings.providerType.label} API key in Settings to run live prompts.",
                        missingKeyBanner = true,
                        isStreaming = false,
                    )
                }
                return@launch
            }

            val sessionId = if (previousSource != null && _uiState.value.activeSessionId != null) {
                _uiState.value.activeSessionId!!
            } else {
                "live_${UUID.randomUUID().toString().take(10)}"
            }
            val title = deriveTitle(prompt)
            val systemPrompt = try {
                container.promptLoader.loadForProvider(settings.providerType)
            } catch (error: PromptAssetUnavailableException) {
                _uiState.update {
                    it.copy(
                        destination = DrawerDestination.HOME,
                        errorBanner = error.message
                            ?: "OpenUI prompt assets are unavailable. Reinstall the latest build.",
                        missingKeyBanner = false,
                        isStreaming = false,
                        statusNotice = null,
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    destination = DrawerDestination.HOME,
                    activeSessionId = sessionId,
                    title = title,
                    activePrompt = prompt,
                    openUiSource = "",
                    openUiStateJson = if (previousSource != null) it.openUiStateJson else null,
                    userState = if (previousSource != null) it.userState else MiniAppUserState(),
                    isOfflineDemo = false,
                    isStreaming = true,
                    errorBanner = null,
                    missingKeyBanner = false,
                    statusNotice = null,
                )
            }
            container.settingsRepository.setActiveSessionId(sessionId)

            val buffer = StringBuilder()
            var failureMessage: String? = null
            container.sseClient.streamCompletion(
                baseUrl = settings.activeBaseUrl,
                apiKey = apiKey,
                model = settings.activeModel,
                systemPrompt = systemPrompt,
                userPrompt = prompt,
                previousPrompt = previousPrompt,
                previousOpenUiSource = previousSource,
            ).collect { event ->
                when (event) {
                    is SseEvent.Delta -> {
                        buffer.append(event.text)
                        _uiState.update { it.copy(openUiSource = buffer.toString()) }
                    }
                    is SseEvent.Done -> Unit
                    is SseEvent.Failure -> {
                        failureMessage = event.message
                    }
                    SseEvent.Ignore -> Unit
                }
            }

            _uiState.update {
                it.copy(
                    isStreaming = false,
                    errorBanner = failureMessage,
                )
            }
            if (buffer.isNotEmpty()) {
                persistActiveSessionNow(providerLabel = settings.providerType.label)
            }
            refreshStorageStats()
        }
    }

    private fun applyLoadedSession(entity: MiniAppSessionEntity) {
        _uiState.update {
            it.copy(
                destination = DrawerDestination.HOME,
                activeSessionId = entity.id,
                title = entity.title,
                activePrompt = entity.prompt,
                openUiSource = entity.openUiSource,
                openUiStateJson = entity.openUiStateJson,
                userState = UserStateCodec.decode(entity.userStateJson),
                isSaved = entity.isSaved,
                isOfflineDemo = entity.isOfflineDemo,
                isStreaming = false,
                errorBanner = null,
                missingKeyBanner = false,
            )
        }
    }

    private fun persistActiveSession(providerLabel: String? = null) {
        viewModelScope.launch {
            persistActiveSessionNow(providerLabel)
        }
    }

    private suspend fun persistActiveSessionNow(providerLabel: String? = null) {
        val s = _uiState.value
        val id = s.activeSessionId ?: return
        if (s.openUiSource.isBlank()) return
        val existing = container.sessionRepository.getById(id)
        val now = System.currentTimeMillis()
        val entity = MiniAppSessionEntity(
            id = id,
            title = s.title,
            prompt = s.activePrompt,
            openUiSource = s.openUiSource,
            openUiStateJson = s.openUiStateJson,
            userStateJson = UserStateCodec.encode(s.userState),
            isSaved = s.isSaved,
            isOfflineDemo = s.isOfflineDemo,
            providerLabel = providerLabel ?: existing?.providerLabel ?: s.settings.providerType.label,
            createdAtMs = existing?.createdAtMs ?: now,
            updatedAtMs = now,
        )
        container.sessionRepository.saveSession(entity)
    }

    private fun deriveTitle(prompt: String): String {
        val clean = prompt.trim().replace(Regex("\\s+"), " ")
        return if (clean.length <= 36) clean else clean.take(33) + "…"
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WorkspaceViewModel(container) as T
        }
    }
}
