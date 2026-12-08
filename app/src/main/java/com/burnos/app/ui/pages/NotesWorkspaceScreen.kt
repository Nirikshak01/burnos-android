package com.burnos.app.ui.pages

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burnos.app.domain.note.BlockType
import com.burnos.app.domain.note.NoteBlock
import com.burnos.app.domain.note.NoteDocument
import com.burnos.app.domain.note.NoteHistoryManager
import com.burnos.app.domain.note.NoteMarkdownCodec
import com.burnos.app.domain.note.NoteTagColor
import com.burnos.app.domain.note.NoteType
import com.burnos.app.ui.components.GlassBackdrop
import com.burnos.app.ui.components.GlassCardSurface
import com.burnos.app.ui.components.GlassPillSurface
import com.burnos.app.ui.theme.BurnOsLayout
import com.burnos.app.ui.theme.LocalBurnOsPalette
import com.burnos.app.ui.workspace.WorkspaceUiState
import java.util.UUID
import kotlinx.coroutines.launch

/**
 * Notes workspace ported from Nirikshak01/Ekagra (Grid + Block Editor + Undo/Redo + Markdown),
 * adapted to BurnOS Room storage, Glass surfaces, manual '+' create, and bottom AI prompt bar.
 */
@Composable
fun NotesWorkspaceScreen(
    state: WorkspaceUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onCreateNote: suspend (NoteType) -> NoteDocument,
    onSaveNote: (NoteDocument) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onAiCreateNote: (String, (NoteDocument) -> Unit) -> Unit,
    onShowNotice: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var activeNoteId by rememberSaveable { mutableStateOf<String?>(null) }
    val activeDoc = state.notes.firstOrNull { it.id == activeNoteId }

    if (activeDoc != null) {
        NoteBlockEditorScreen(
            doc = activeDoc,
            snackbarHostState = snackbarHostState,
            onBack = { activeNoteId = null },
            onSave = onSaveNote,
            onTogglePin = { onTogglePin(activeDoc.id) },
            onDelete = {
                onDeleteNote(activeDoc.id)
                activeNoteId = null
            },
            onShowNotice = onShowNotice,
        )
    } else {
        NotesGridListScreen(
            state = state,
            snackbarHostState = snackbarHostState,
            onBack = onBack,
            onOpenNote = { activeNoteId = it.id },
            onCreateManual = { type ->
                scope.launch {
                    val created = onCreateNote(type)
                    activeNoteId = created.id
                }
            },
            onTogglePin = onTogglePin,
            onDeleteNote = onDeleteNote,
            onAiCreateNote = { prompt ->
                onAiCreateNote(prompt) { created -> activeNoteId = created.id }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotesGridListScreen(
    state: WorkspaceUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onOpenNote: (NoteDocument) -> Unit,
    onCreateManual: (NoteType) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onAiCreateNote: (String) -> Unit,
) {
    val p = LocalBurnOsPalette.current
    var search by rememberSaveable { mutableStateOf("") }
    var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
    var showTypePicker by remember { mutableStateOf(false) }

    val allTags = remember(state.notes) {
        state.notes.flatMap { it.tags }.distinct().sorted()
    }
    val visibleNotes = remember(state.notes, search, selectedTag) {
        state.notes.filter { note ->
            val tagOk = selectedTag == null || note.tags.any { it.equals(selectedTag, ignoreCase = true) }
            val q = search.trim()
            val qOk = q.isEmpty() ||
                note.title.contains(q, ignoreCase = true) ||
                note.blocks.any { it.text.contains(q, ignoreCase = true) }
            tagOk && qOk
        }
    }

    PageScaffold(
        title = "Notes",
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onManualAdd = { showTypePicker = true },
        addContentDescription = "New note",
        aiPlaceholder = "Draft a note or checklist with AI…",
        isAiBusy = state.isPageAiBusy,
        onSendAi = onAiCreateNote,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = BurnOsLayout.MaxReadableWidth),
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search notes…") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BurnOsLayout.PageHorizontalPadding, vertical = 8.dp),
            )

            if (allTags.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = BurnOsLayout.PageHorizontalPadding, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassPillSurface(selected = selectedTag == null, onClick = { selectedTag = null }) {
                        Text(
                            text = "All",
                            color = if (selectedTag == null) p.onPrimaryAction else p.ink,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    allTags.forEach { tag ->
                        val active = selectedTag == tag
                        GlassPillSurface(selected = active, onClick = { selectedTag = if (active) null else tag }) {
                            Text(
                                text = tag,
                                color = if (active) p.onPrimaryAction else p.ink,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            if (visibleNotes.isEmpty()) {
                Box(modifier = Modifier.padding(BurnOsLayout.PageHorizontalPadding)) {
                    EmptyPageCard(
                        title = "No notes yet",
                        subtitle = "Tap + Add for a rich block note/checklist, or ask AI below.",
                    )
                }
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(BurnOsLayout.PageHorizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalItemSpacing = 10.dp,
                ) {
                    items(visibleNotes, key = { it.id }) { note ->
                        GlassCardSurface(onClick = { onOpenNote(note) }) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (note.pinned) "PINNED • ${note.type.name}" else note.type.name,
                                        color = p.mutedInk,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                    Text(
                                        text = "×",
                                        color = p.mutedInk,
                                        modifier = Modifier.clickable { onDeleteNote(note.id) },
                                    )
                                }
                                Text(
                                    text = note.title.ifBlank { "Untitled" },
                                    color = p.ink,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val preview = remember(note.blocks) { NoteMarkdownCodec.buildPreview(note.blocks) }
                                if (preview.isNotBlank()) {
                                    Text(
                                        text = preview,
                                        color = p.mutedInk,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 5,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (note.tags.isNotEmpty()) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        note.tags.take(3).forEach { tag ->
                                            val tagColor = NoteTagColor.colorForTag(tag)
                                            Surface(
                                                color = Color(tagColor.backgroundArgb),
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(1.dp, Color(tagColor.borderArgb)),
                                            ) {
                                                Text(
                                                    text = tag,
                                                    color = Color(NoteTagColor.TEXT_ARGB),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTypePicker) {
        AlertDialog(
            onDismissRequest = { showTypePicker = false },
            containerColor = p.surface,
            title = { Text("Create note", color = p.ink, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoteType.entries.forEach { t ->
                        GlassCardSurface(
                            onClick = {
                                showTypePicker = false
                                onCreateManual(t)
                            },
                        ) {
                            Text(
                                text = when (t) {
                                    NoteType.NOTE -> "Blank Note (blocks & Markdown)"
                                    NoteType.CHECKLIST -> "Checklist (interactive tasks)"
                                    NoteType.JOURNAL -> "Journal Entry"
                                },
                                color = p.ink,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTypePicker = false }) { Text("Cancel", color = p.ink) } },
        )
    }
}

@Composable
private fun NoteBlockEditorScreen(
    doc: NoteDocument,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSave: (NoteDocument) -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onShowNotice: (String) -> Unit,
) {
    val p = LocalBurnOsPalette.current
    val context = LocalContext.current
    val history = remember(doc.id) { NoteHistoryManager() }

    var title by remember(doc.id) { mutableStateOf(doc.title) }
    var blocks by remember(doc.id) {
        mutableStateOf(
            doc.blocks.ifEmpty { listOf(NoteBlock(id = UUID.randomUUID().toString(), type = BlockType.PARAGRAPH)) }
        )
    }
    var tagsText by remember(doc.id) { mutableStateOf(doc.tags.joinToString(", ")) }
    var showPasteDialog by remember { mutableStateOf(false) }

    fun persist(newTitle: String = title, newBlocks: List<NoteBlock> = blocks, newTags: String = tagsText) {
        val parsedTags = newTags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        onSave(doc.copy(title = newTitle, blocks = newBlocks, tags = parsedTags))
    }

    fun updateBlocks(next: List<NoteBlock>, coalesceKey: String? = null) {
        history.record(beforeBlocks = blocks, afterBlocks = next, coalesceKey = coalesceKey)
        blocks = next
        persist(newBlocks = next)
    }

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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(onClick = onBack) { Text("← Notes", color = p.ink) }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(
                                onClick = {
                                    history.undo(blocks)?.let {
                                        blocks = it.blocks
                                        persist(newBlocks = it.blocks)
                                    }
                                },
                                enabled = history.canUndo,
                            ) { Text("Undo", color = if (history.canUndo) p.ink else p.mutedInk) }
                            TextButton(
                                onClick = {
                                    history.redo(blocks)?.let {
                                        blocks = it.blocks
                                        persist(newBlocks = it.blocks)
                                    }
                                },
                                enabled = history.canRedo,
                            ) { Text("Redo", color = if (history.canRedo) p.ink else p.mutedInk) }
                            TextButton(onClick = onTogglePin) {
                                Text(if (doc.pinned) "Unpin" else "Pin", color = p.ink)
                            }
                            TextButton(onClick = { showPasteDialog = true }) {
                                Text("MD", color = p.ink)
                            }
                            TextButton(onClick = {
                                val md = NoteMarkdownCodec.exportMarkdown(title, blocks)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Markdown Note", md))
                                onShowNotice("Copied Markdown.")
                            }) { Text("Copy", color = p.ink) }
                        }
                    }
                    HorizontalDivider(color = p.border)
                }
            },
            bottomBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(p.background.copy(alpha = 0.9f))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "Text" to BlockType.PARAGRAPH,
                        "H1" to BlockType.H1,
                        "H2" to BlockType.H2,
                        "To-do" to BlockType.TODO,
                        "Bullet" to BlockType.BULLET,
                        "Quote" to BlockType.QUOTE,
                        "Code" to BlockType.CODE,
                        "Rule" to BlockType.DIVIDER,
                    ).forEach { (label, type) ->
                        GlassPillSurface(
                            onClick = {
                                updateBlocks(blocks + NoteBlock(id = UUID.randomUUID().toString(), type = type))
                            },
                        ) {
                            Text(
                                text = "+ $label",
                                color = p.ink,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .widthIn(max = BurnOsLayout.MaxReadableWidth),
                contentPadding = PaddingValues(BurnOsLayout.PageHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    BasicTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            persist(newTitle = it)
                        },
                        textStyle = MaterialTheme.typography.headlineLarge.copy(color = p.ink),
                        cursorBrush = SolidColor(p.primaryAction),
                        decorationBox = { inner ->
                            if (title.isEmpty()) Text("Untitled Note", color = p.mutedInk, style = MaterialTheme.typography.headlineLarge)
                            inner()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = tagsText,
                        onValueChange = {
                            tagsText = it
                            persist(newTags = it)
                        },
                        label = { Text("Tags (comma separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                items(blocks, key = { it.id }) { block ->
                    NoteBlockRow(
                        block = block,
                        onTextChange = { newText ->
                            val next = blocks.map { if (it.id == block.id) it.copy(text = newText) else it }
                            updateBlocks(next, coalesceKey = "edit_${block.id}")
                        },
                        onToggleTodo = {
                            val next = blocks.map { if (it.id == block.id) it.copy(checked = !it.checked) else it }
                            updateBlocks(next)
                        },
                        onDelete = {
                            if (blocks.size > 1) {
                                updateBlocks(blocks.filterNot { it.id == block.id })
                            }
                        },
                    )
                }

                item {
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onDelete) {
                        Text("Delete note", color = p.error)
                    }
                }
            }
        }
    }

    if (showPasteDialog) {
        var mdDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            containerColor = p.surface,
            title = { Text("Import Markdown", color = p.ink, style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = mdDraft,
                    onValueChange = { mdDraft = it },
                    label = { Text("Paste CommonMark / GFM") },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val imported = NoteMarkdownCodec.importMarkdown(mdDraft)
                        updateBlocks(blocks + imported)
                        showPasteDialog = false
                    },
                    enabled = mdDraft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = p.primaryAction, contentColor = p.onPrimaryAction),
                ) { Text("Insert Blocks") }
            },
            dismissButton = { TextButton(onClick = { showPasteDialog = false }) { Text("Cancel", color = p.ink) } },
        )
    }
}

@Composable
private fun NoteBlockRow(
    block: NoteBlock,
    onTextChange: (String) -> Unit,
    onToggleTodo: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    if (block.type == BlockType.DIVIDER) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HorizontalDivider(color = p.border, modifier = Modifier.weight(1f))
            TextButton(onClick = onDelete) { Text("×", color = p.mutedInk) }
        }
        return
    }

    val textStyle = when (block.type) {
        BlockType.H1 -> MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium, color = p.ink)
        BlockType.H2 -> MaterialTheme.typography.titleLarge.copy(color = p.ink)
        BlockType.H3 -> MaterialTheme.typography.titleMedium.copy(color = p.ink)
        BlockType.CODE -> MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = p.codeInk)
        BlockType.QUOTE -> MaterialTheme.typography.bodyMedium.copy(color = p.mutedInk)
        BlockType.TODO -> MaterialTheme.typography.bodyMedium.copy(
            color = if (block.checked) p.mutedInk else p.ink,
            textDecoration = if (block.checked) TextDecoration.LineThrough else TextDecoration.None,
        )
        else -> MaterialTheme.typography.bodyMedium.copy(color = p.ink)
    }

    val containerBg = if (block.type == BlockType.CODE) p.codeBackground else Color.Transparent
    Surface(
        color = containerBg,
        shape = RoundedCornerShape(BurnOsLayout.InnerRadius),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (block.type == BlockType.CODE) 12.dp else 2.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (block.type) {
                BlockType.TODO -> Checkbox(
                    checked = block.checked,
                    onCheckedChange = { onToggleTodo() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = p.primaryAction,
                        uncheckedColor = p.mutedInk,
                        checkmarkColor = p.onPrimaryAction,
                    ),
                )
                BlockType.BULLET -> Text("•  ", color = p.ink, style = MaterialTheme.typography.titleMedium)
                BlockType.NUMBERED -> Text("1. ", color = p.mutedInk, style = MaterialTheme.typography.bodyMedium)
                BlockType.QUOTE -> Box(
                    modifier = Modifier
                        .size(width = 3.dp, height = 24.dp)
                        .background(p.border)
                        .padding(end = 8.dp),
                )
                else -> Unit
            }

            BasicTextField(
                value = block.text,
                onValueChange = onTextChange,
                textStyle = textStyle,
                cursorBrush = SolidColor(if (block.type == BlockType.CODE) p.codeInk else p.primaryAction),
                decorationBox = { inner ->
                    if (block.text.isEmpty()) {
                        Text(
                            text = when (block.type) {
                                BlockType.H1 -> "Heading 1"
                                BlockType.H2 -> "Heading 2"
                                BlockType.CODE -> "// code"
                                BlockType.TODO -> "To-do item"
                                else -> "Write…"
                            },
                            color = p.mutedInk,
                            style = textStyle,
                        )
                    }
                    inner()
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
            )

            TextButton(
                onClick = onDelete,
                modifier = Modifier.defaultMinSize(minWidth = 36.dp, minHeight = 36.dp),
            ) {
                Text("×", color = p.mutedInk, fontSize = 16.sp)
            }
        }
    }
}
