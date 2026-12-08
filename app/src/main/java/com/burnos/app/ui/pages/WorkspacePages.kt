package com.burnos.app.ui.pages

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burnos.app.R
import com.burnos.app.data.db.MiniAppSessionEntity
import com.burnos.app.data.db.ProjectEntity
import com.burnos.app.data.db.ScheduleEventEntity
import com.burnos.app.data.db.TodoEntity
import com.burnos.app.ui.components.GlassBackdrop
import com.burnos.app.ui.components.GlassCardSurface
import com.burnos.app.ui.components.GlassPillSurface
import com.burnos.app.ui.theme.BurnOsLayout
import com.burnos.app.ui.theme.LocalBurnOsPalette
import com.burnos.app.ui.workspace.WorkspaceUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun CronComingSoonScreen(
    onBack: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            PageTopBar(title = "Cron", onBack = onBack)
            HorizontalDivider(color = p.border)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                GlassCardSurface(
                    modifier = Modifier.widthIn(max = 420.dp),
                    elevated = true,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_cron),
                            contentDescription = null,
                            tint = p.ink,
                            modifier = Modifier.size(30.dp),
                        )
                        Surface(
                            color = p.surfaceVariant,
                            shape = RoundedCornerShape(BurnOsLayout.PillRadius),
                            border = BorderStroke(1.dp, p.border),
                        ) {
                            Text(
                                text = "COMING SOON",
                                color = p.mutedInk,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            text = "Scheduled Prompts",
                            color = p.ink,
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Recurring background prompt automations and daily digests are coming soon.",
                            color = p.mutedInk,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TodoPageScreen(
    state: WorkspaceUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onAddTodo: (title: String, dueDateIso: String?) -> Unit,
    onToggleTodo: (String) -> Unit,
    onUpdateTodo: (id: String, title: String, dueDateIso: String?) -> Unit,
    onDeleteTodo: (String) -> Unit,
    onAiPrompt: (String) -> Unit,
) {
    val p = LocalBurnOsPalette.current
    var filter by rememberSaveable { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<TodoEntity?>(null) }

    val filteredTodos = remember(state.todos, filter) {
        when (filter) {
            "ACTIVE" -> state.todos.filter { !it.done }
            "DONE" -> state.todos.filter { it.done }
            else -> state.todos
        }
    }

    PageScaffold(
        title = "To-do",
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onManualAdd = { showAddDialog = true },
        addContentDescription = "Add to-do",
        aiPlaceholder = "Add or plan tasks with AI…",
        isAiBusy = state.isPageAiBusy,
        onSendAi = onAiPrompt,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = BurnOsLayout.MaxReadableWidth),
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = BurnOsLayout.PageHorizontalPadding, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(listOf("ALL" to "All (${state.todos.size})", "ACTIVE" to "Active", "DONE" to "Done")) { (key, label) ->
                    GlassPillSurface(selected = filter == key, onClick = { filter = key }) {
                        Text(
                            text = label,
                            color = if (filter == key) p.onPrimaryAction else p.ink,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = BurnOsLayout.PageHorizontalPadding, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filteredTodos.isEmpty()) {
                    item {
                        EmptyPageCard(
                            title = "No tasks yet",
                            subtitle = "Tap + to add a task manually, or type a prompt below.",
                        )
                    }
                } else {
                    items(filteredTodos, key = { it.id }) { todo ->
                        GlassCardSurface(onClick = { editTarget = todo }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = todo.done,
                                    onCheckedChange = { onToggleTodo(todo.id) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = p.primaryAction,
                                        uncheckedColor = p.mutedInk,
                                        checkmarkColor = p.onPrimaryAction,
                                    ),
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = todo.title,
                                        color = if (todo.done) p.mutedInk else p.ink,
                                        textDecoration = if (todo.done) TextDecoration.LineThrough else TextDecoration.None,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    if (!todo.dueDateIso.isNullOrBlank()) {
                                        Text(
                                            text = "Due ${todo.dueDateIso}",
                                            color = p.mutedInk,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                                TextButton(onClick = { onDeleteTodo(todo.id) }) {
                                    Text("×", color = p.mutedInk, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        TodoEditDialog(
            initialTitle = "",
            initialDue = "",
            dialogTitle = "New To-do",
            onDismiss = { showAddDialog = false },
            onSave = { title, due ->
                onAddTodo(title, due)
                showAddDialog = false
            },
        )
    }

    editTarget?.let { target ->
        TodoEditDialog(
            initialTitle = target.title,
            initialDue = target.dueDateIso.orEmpty(),
            dialogTitle = "Edit To-do",
            onDismiss = { editTarget = null },
            onSave = { title, due ->
                onUpdateTodo(target.id, title, due)
                editTarget = null
            },
        )
    }
}

@Composable
fun SchedulePageScreen(
    state: WorkspaceUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSaveEvent: (id: String?, title: String, dateIso: String, timeHm: String, notes: String, reminderMins: Int) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onAiPrompt: (prompt: String, selectedDateIso: String) -> Unit,
) {
    val p = LocalBurnOsPalette.current
    val today = remember { LocalDate.now() }
    val dayOptions = remember(today) { (0L..6L).map { today.plusDays(it) } }
    var selectedDateIso by rememberSaveable { mutableStateOf(today.toString()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<ScheduleEventEntity?>(null) }

    val dayEvents = remember(state.scheduleEvents, selectedDateIso) {
        state.scheduleEvents.filter { it.dateIso == selectedDateIso }.sortedBy { it.timeHm }
    }

    PageScaffold(
        title = "Schedule",
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onManualAdd = { showAddDialog = true },
        addContentDescription = "Add event",
        aiPlaceholder = "Schedule an event with AI…",
        isAiBusy = state.isPageAiBusy,
        onSendAi = { prompt -> onAiPrompt(prompt, selectedDateIso) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = BurnOsLayout.MaxReadableWidth),
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = BurnOsLayout.PageHorizontalPadding, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(dayOptions, key = { it.toString() }) { date ->
                    val iso = date.toString()
                    val selected = iso == selectedDateIso
                    val label = when (date) {
                        today -> "Today"
                        today.plusDays(1) -> "Tomorrow"
                        else -> date.format(DateTimeFormatter.ofPattern("EEE d"))
                    }
                    GlassPillSurface(selected = selected, onClick = { selectedDateIso = iso }) {
                        Text(
                            text = label,
                            color = if (selected) p.onPrimaryAction else p.ink,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = BurnOsLayout.PageHorizontalPadding, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (dayEvents.isEmpty()) {
                    item {
                        EmptyPageCard(
                            title = "Clear agenda for $selectedDateIso",
                            subtitle = "Tap + to schedule an event with WorkManager reminders, or ask AI below.",
                        )
                    }
                } else {
                    items(dayEvents, key = { it.id }) { ev ->
                        GlassCardSurface(onClick = { editTarget = ev }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(BurnOsLayout.CardPadding),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    color = p.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, p.border),
                                ) {
                                    Text(
                                        text = ev.timeHm,
                                        color = p.ink,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(ev.title, color = p.ink, style = MaterialTheme.typography.titleMedium)
                                    val sub = buildString {
                                        if (ev.notes.isNotBlank()) append(ev.notes).append(" • ")
                                        if (ev.reminderMinutesBefore >= 0) append("${ev.reminderMinutesBefore}m reminder")
                                        else append("No reminder")
                                    }
                                    Text(sub, color = p.mutedInk, style = MaterialTheme.typography.bodySmall)
                                }
                                TextButton(onClick = { onDeleteEvent(ev.id) }) {
                                    Text("×", color = p.mutedInk, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ScheduleEventDialog(
            initialTitle = "",
            initialDate = selectedDateIso,
            initialTime = "10:00",
            initialNotes = "",
            initialReminder = 15,
            dialogTitle = "New Event",
            onDismiss = { showAddDialog = false },
            onSave = { t, d, tm, n, rem ->
                onSaveEvent(null, t, d, tm, n, rem)
                showAddDialog = false
            },
        )
    }

    editTarget?.let { target ->
        ScheduleEventDialog(
            initialTitle = target.title,
            initialDate = target.dateIso,
            initialTime = target.timeHm,
            initialNotes = target.notes,
            initialReminder = target.reminderMinutesBefore,
            dialogTitle = "Edit Event",
            onDismiss = { editTarget = null },
            onSave = { t, d, tm, n, rem ->
                onSaveEvent(target.id, t, d, tm, n, rem)
                editTarget = null
            },
        )
    }
}

@Composable
fun ProjectsPageScreen(
    state: WorkspaceUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSaveProject: (id: String?, name: String, description: String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onLinkItem: (projectId: String, itemType: String, itemId: String) -> Unit,
    onUnlinkItem: (projectId: String, itemType: String, itemId: String) -> Unit,
    onOpenChat: (MiniAppSessionEntity) -> Unit,
    onAiPrompt: (String) -> Unit,
) {
    val p = LocalBurnOsPalette.current
    var selectedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }

    val selectedProject = state.projects.firstOrNull { it.id == selectedProjectId }

    PageScaffold(
        title = selectedProject?.name ?: "Projects",
        snackbarHostState = snackbarHostState,
        onBack = {
            if (selectedProject != null) selectedProjectId = null else onBack()
        },
        onManualAdd = {
            if (selectedProject != null) showLinkDialog = true else showCreateDialog = true
        },
        addContentDescription = if (selectedProject != null) "Link item to project" else "New project",
        aiPlaceholder = "Create a project with AI…",
        isAiBusy = state.isPageAiBusy,
        onSendAi = onAiPrompt,
    ) { padding ->
        if (selectedProject == null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .widthIn(max = BurnOsLayout.MaxReadableWidth),
                contentPadding = PaddingValues(BurnOsLayout.PageHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.projects.isEmpty()) {
                    item {
                        EmptyPageCard(
                            title = "No projects yet",
                            subtitle = "Group chats, to-dos, and notes together. Tap + or ask AI below.",
                        )
                    }
                } else {
                    items(state.projects, key = { it.id }) { proj ->
                        val links = state.projectLinks.filter { it.projectId == proj.id }
                        val chatsCount = links.count { it.itemType == "CHAT" }
                        val todosCount = links.count { it.itemType == "TODO" }
                        val notesCount = links.count { it.itemType == "NOTE" }
                        GlassCardSurface(onClick = { selectedProjectId = proj.id }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(BurnOsLayout.CardPadding),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(proj.name, color = p.ink, style = MaterialTheme.typography.titleMedium)
                                    if (proj.description.isNotBlank()) {
                                        Text(proj.description, color = p.mutedInk, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(
                                        text = "$chatsCount chats • $todosCount to-dos • $notesCount notes",
                                        color = p.mutedInk,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                                TextButton(onClick = { onDeleteProject(proj.id) }) {
                                    Text("×", color = p.mutedInk, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val links = state.projectLinks.filter { it.projectId == selectedProject.id }
            val linkedChats = links.filter { it.itemType == "CHAT" }
                .mapNotNull { l -> state.sessions.firstOrNull { it.id == l.itemId } }
            val linkedTodos = links.filter { it.itemType == "TODO" }
                .mapNotNull { l -> state.todos.firstOrNull { it.id == l.itemId } }
            val linkedNotes = links.filter { it.itemType == "NOTE" }
                .mapNotNull { l -> state.notes.firstOrNull { it.id == l.itemId } }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .widthIn(max = BurnOsLayout.MaxReadableWidth),
                contentPadding = PaddingValues(BurnOsLayout.PageHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (selectedProject.description.isNotBlank()) {
                    item {
                        Text(
                            text = selectedProject.description,
                            color = p.mutedInk,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                if (linkedChats.isEmpty() && linkedTodos.isEmpty() && linkedNotes.isEmpty()) {
                    item {
                        EmptyPageCard(
                            title = "No linked items yet",
                            subtitle = "Tap + above to link mini-app chats, to-dos, or notes to this project.",
                        )
                    }
                }
                if (linkedChats.isNotEmpty()) {
                    item { Text("MINI-APP CHATS", color = p.mutedInk, style = MaterialTheme.typography.labelSmall) }
                    items(linkedChats, key = { "c_${it.id}" }) { chat ->
                        GlassCardSurface(onClick = { onOpenChat(chat) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(chat.title, color = p.ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onUnlinkItem(selectedProject.id, "CHAT", chat.id) }) {
                                    Text("Unlink", color = p.mutedInk, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                if (linkedTodos.isNotEmpty()) {
                    item { Text("TO-DOS", color = p.mutedInk, style = MaterialTheme.typography.labelSmall) }
                    items(linkedTodos, key = { "t_${it.id}" }) { todo ->
                        GlassCardSurface {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = (if (todo.done) "✓ " else "• ") + todo.title,
                                    color = p.ink,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { onUnlinkItem(selectedProject.id, "TODO", todo.id) }) {
                                    Text("Unlink", color = p.mutedInk, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                if (linkedNotes.isNotEmpty()) {
                    item { Text("NOTES", color = p.mutedInk, style = MaterialTheme.typography.labelSmall) }
                    items(linkedNotes, key = { "n_${it.id}" }) { note ->
                        GlassCardSurface {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = note.title.ifBlank { "Untitled Note" },
                                    color = p.ink,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { onUnlinkItem(selectedProject.id, "NOTE", note.id) }) {
                                    Text("Unlink", color = p.mutedInk, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = p.surface,
            title = { Text("New Project", color = p.ink, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (optional)") }, maxLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProject(null, name, desc)
                        showCreateDialog = false
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = p.primaryAction, contentColor = p.onPrimaryAction),
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel", color = p.ink) } },
        )
    }

    if (showLinkDialog && selectedProject != null) {
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            containerColor = p.surface,
            title = { Text("Link item to ${selectedProject.name}", color = p.ink, style = MaterialTheme.typography.titleMedium) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.sessions, key = { "lc_${it.id}" }) { s ->
                        TextButton(onClick = { onLinkItem(selectedProject.id, "CHAT", s.id); showLinkDialog = false }) {
                            Text("Chat: ${s.title}", color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    items(state.todos, key = { "lt_${it.id}" }) { t ->
                        TextButton(onClick = { onLinkItem(selectedProject.id, "TODO", t.id); showLinkDialog = false }) {
                            Text("To-do: ${t.title}", color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    items(state.notes, key = { "ln_${it.id}" }) { n ->
                        TextButton(onClick = { onLinkItem(selectedProject.id, "NOTE", n.id); showLinkDialog = false }) {
                            Text("Note: ${n.title.ifBlank { "Untitled" }}", color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLinkDialog = false }) { Text("Close", color = p.ink) } },
        )
    }
}

@Composable
fun PageScaffold(
    title: String,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onManualAdd: () -> Unit,
    addContentDescription: String,
    aiPlaceholder: String,
    isAiBusy: Boolean,
    onSendAi: (String) -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val p = LocalBurnOsPalette.current
    GlassBackdrop {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    PageTopBar(
                        title = title,
                        onBack = onBack,
                        trailing = {
                            GlassPillSurface(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 38.dp)
                                    .semantics { contentDescription = addContentDescription },
                                selected = true,
                                onClick = onManualAdd,
                            ) {
                                Text(
                                    text = "+ Add",
                                    color = p.onPrimaryAction,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        },
                    )
                    HorizontalDivider(color = p.border)
                }
            },
            bottomBar = {
                PageAiPromptBar(
                    placeholder = aiPlaceholder,
                    isBusy = isAiBusy,
                    onSend = onSendAi,
                )
            },
            content = content,
        )
    }
}

@Composable
fun PageTopBar(
    title: String,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
) {
    val p = LocalBurnOsPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = "Back to workspace" },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = null,
                tint = p.ink,
            )
        }
        Text(
            text = title,
            color = p.ink,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

@Composable
fun PageAiPromptBar(
    placeholder: String,
    isBusy: Boolean,
    onSend: (String) -> Unit,
) {
    val p = LocalBurnOsPalette.current
    var text by rememberSaveable { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.background.copy(alpha = 0.85f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCardSurface(
            modifier = Modifier.widthIn(max = BurnOsLayout.MaxReadableWidth),
            elevated = true,
            radius = 28.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (text.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = p.mutedInk,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        maxLines = 3,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = p.ink),
                        cursorBrush = SolidColor(p.primaryAction),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                val canSend = text.isNotBlank() && !isBusy
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (canSend) p.primaryAction else p.surfaceVariant)
                        .clickable(enabled = canSend) {
                            val payload = text.trim()
                            text = ""
                            onSend(payload)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = p.ink,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_up),
                            contentDescription = "Send to AI",
                            tint = if (canSend) p.onPrimaryAction else p.mutedInk,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyPageCard(
    title: String,
    subtitle: String,
) {
    val p = LocalBurnOsPalette.current
    GlassCardSurface {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, color = p.ink, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = p.mutedInk, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun TodoEditDialog(
    initialTitle: String,
    initialDue: String,
    dialogTitle: String,
    onDismiss: () -> Unit,
    onSave: (title: String, dueDateIso: String?) -> Unit,
) {
    val p = LocalBurnOsPalette.current
    var title by remember { mutableStateOf(initialTitle) }
    var due by remember { mutableStateOf(initialDue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        title = { Text(dialogTitle, color = p.ink, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task") }, singleLine = true)
                OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Due date YYYY-MM-DD (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, due.ifBlank { null }) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = p.primaryAction, contentColor = p.onPrimaryAction),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = p.ink) } },
    )
}

@Composable
private fun ScheduleEventDialog(
    initialTitle: String,
    initialDate: String,
    initialTime: String,
    initialNotes: String,
    initialReminder: Int,
    dialogTitle: String,
    onDismiss: () -> Unit,
    onSave: (title: String, dateIso: String, timeHm: String, notes: String, reminderMins: Int) -> Unit,
) {
    val p = LocalBurnOsPalette.current
    var title by remember { mutableStateOf(initialTitle) }
    var date by remember { mutableStateOf(initialDate) }
    var time by remember { mutableStateOf(initialTime) }
    var notes by remember { mutableStateOf(initialNotes) }
    var reminder by remember { mutableStateOf(initialReminder.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        title = { Text(dialogTitle, color = p.ink, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event title") }, singleLine = true)
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time (HH:mm)") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, maxLines = 2)
                OutlinedTextField(value = reminder, onValueChange = { reminder = it }, label = { Text("Reminder minutes before (-1 = off)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rem = reminder.toIntOrNull() ?: 15
                    onSave(title, date, time, notes, rem)
                },
                enabled = title.isNotBlank() && date.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) && time.matches(Regex("\\d{2}:\\d{2}")),
                colors = ButtonDefaults.buttonColors(containerColor = p.primaryAction, contentColor = p.onPrimaryAction),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = p.ink) } },
    )
}
