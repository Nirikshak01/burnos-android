package com.burnos.app

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burnos.app.data.db.MiniAppSessionEntity
import com.burnos.app.data.db.ScheduleEventEntity
import com.burnos.app.data.db.TodoEntity
import com.burnos.app.data.prefs.AppSettings
import com.burnos.app.data.showcase.ShowcaseSpec
import com.burnos.app.data.storage.StorageStats
import com.burnos.app.domain.note.BlockType
import com.burnos.app.domain.note.NoteBlock
import com.burnos.app.domain.note.NoteDocument
import com.burnos.app.domain.note.NoteType
import com.burnos.app.ui.onboarding.OnboardingScreen
import com.burnos.app.ui.pages.NotesWorkspaceScreen
import com.burnos.app.ui.pages.SchedulePageScreen
import com.burnos.app.ui.pages.TodoPageScreen
import com.burnos.app.ui.renderer.OfficialOpenUiRenderer
import com.burnos.app.ui.settings.SettingsScreen
import com.burnos.app.ui.theme.BurnOsTheme
import com.burnos.app.ui.workspace.BurnOsDrawerSheet
import com.burnos.app.ui.workspace.DrawerDestination
import com.burnos.app.ui.workspace.WorkspaceHomeContent
import com.burnos.app.ui.workspace.WorkspaceUiState
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTests {
    @get:Rule
    val rule = createComposeRule()

    private val demoSpecs = listOf(
        ShowcaseSpec("travel", "Weekend in Goa", "Goa trip under ₹10k", "Plan Goa", "showcase/travel.openui"),
        ShowcaseSpec("anime", "Trending Anime", "Trending anime", "Trending anime", "showcase/anime.openui"),
        ShowcaseSpec("study", "OS Exam + Focus Timer", "OS notes + 25m timer", "OS notes", "showcase/study.openui"),
        ShowcaseSpec("research", "Research Paper Explainer", "Explain Transformers", "Transformers", "showcase/research.openui"),
    )

    @Test
    fun homeLightMatchesMinimalReference() {
        val state = WorkspaceUiState(
            settings = AppSettings(darkMode = false, profileName = "Jasmin"),
        )
        rule.setContent {
            BurnOsTheme(darkMode = false) {
                WorkspaceHomeContent(
                    state = state,
                    showcaseDemos = demoSpecs,
                    renderer = OfficialOpenUiRenderer(),
                )
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/home_light.png")
    }

    @Test
    fun homeDarkMatchesNeutralDark() {
        val state = WorkspaceUiState(
            settings = AppSettings(darkMode = true, profileName = "Jasmin"),
        )
        rule.setContent {
            BurnOsTheme(darkMode = true) {
                WorkspaceHomeContent(
                    state = state,
                    showcaseDemos = demoSpecs,
                    renderer = OfficialOpenUiRenderer(),
                )
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/home_dark.png")
    }

    @Test
    fun sidebarGroupedHistoryAndFixedFooter() {
        captureSidebar(darkMode = false, outputName = "sidebar_light.png")
    }

    @Test
    fun sidebarDark() {
        captureSidebar(darkMode = true, outputName = "sidebar_dark.png")
    }

    private fun captureSidebar(darkMode: Boolean, outputName: String) {
        val now = System.currentTimeMillis()
        val sessions = listOf(
            MiniAppSessionEntity(
                id = "showcase_travel",
                title = "Weekend in Goa",
                prompt = "Goa",
                openUiSource = "",
                openUiStateJson = null,
                userStateJson = "{}",
                isSaved = true,
                isOfflineDemo = true,
                providerLabel = "Offline demo",
                createdAtMs = now,
                updatedAtMs = now - 60_000L,
            ),
            MiniAppSessionEntity(
                id = "live_1",
                title = "OS Exam Revision Plan",
                prompt = "OS exam",
                openUiSource = "",
                openUiStateJson = null,
                userStateJson = "{}",
                isSaved = false,
                isOfflineDemo = false,
                providerLabel = "OpenUI Gateway",
                createdAtMs = now,
                updatedAtMs = now - TimeUnit.DAYS.toMillis(1),
            ),
            MiniAppSessionEntity(
                id = "live_2",
                title = "Attention Is All You Need",
                prompt = "Transformers",
                openUiSource = "",
                openUiStateJson = null,
                userStateJson = "{}",
                isSaved = false,
                isOfflineDemo = false,
                providerLabel = "OpenUI Gateway",
                createdAtMs = now,
                updatedAtMs = now - TimeUnit.DAYS.toMillis(4),
            ),
        )
        val state = WorkspaceUiState(
            destination = DrawerDestination.HOME,
            activeSessionId = "showcase_travel",
            sessions = sessions,
            settings = AppSettings(darkMode = darkMode, profileName = "Jasmin"),
        )
        rule.setContent {
            BurnOsTheme(darkMode = darkMode) {
                BurnOsDrawerSheet(
                    state = state,
                    onSelectDestination = {},
                    onOpenSession = {},
                    onLongPressSession = {},
                    onOpenSettings = {},
                )
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/$outputName")
    }

    @Test
    fun travelMiniAppLight() {
        captureShowcaseMiniApp("showcase/travel.openui", "Weekend in Goa", "Plan a Goa trip under 10k", false, "travel_miniapp_light.png")
    }

    @Test
    fun travelMiniAppDark() {
        captureShowcaseMiniApp("showcase/travel.openui", "Weekend in Goa", "Plan a Goa trip under 10k", true, "travel_miniapp_dark.png")
    }

    @Test
    fun studyMiniAppLight() {
        captureShowcaseMiniApp("showcase/study.openui", "OS Exam + Focus Timer", "Make me a study schedule for OS exam", false, "study_miniapp_light.png")
    }

    @Test
    fun studyMiniAppDark() {
        captureShowcaseMiniApp("showcase/study.openui", "OS Exam + Focus Timer", "Make me a study schedule for OS exam", true, "study_miniapp_dark.png")
    }

    @Test
    fun animeMiniAppLight() {
        captureShowcaseMiniApp("showcase/anime.openui", "Popular Anime Picks", "Top popular anime this year", false, "anime_miniapp_light.png")
    }

    @Test
    fun animeMiniAppDark() {
        captureShowcaseMiniApp("showcase/anime.openui", "Popular Anime Picks", "Top popular anime this year", true, "anime_miniapp_dark.png")
    }

    @Test
    fun noteMiniAppLight() {
        captureShowcaseMiniApp("showcase/note.openui", "Sprint Architecture Note", "Create a note for sprint architecture", false, "note_miniapp_light.png")
    }

    @Test
    fun noteMiniAppDark() {
        captureShowcaseMiniApp("showcase/note.openui", "Sprint Architecture Note", "Create a note for sprint architecture", true, "note_miniapp_dark.png")
    }

    private fun captureShowcaseMiniApp(
        assetPath: String,
        title: String,
        prompt: String,
        darkMode: Boolean,
        outputName: String,
    ) {
        val source = listOf(
            File("src/main/assets/$assetPath"),
            File("app/src/main/assets/$assetPath"),
        ).first { it.exists() }.readText()

        val state = WorkspaceUiState(
            activeSessionId = "showcase_${outputName}",
            title = title,
            activePrompt = prompt,
            openUiSource = source,
            isOfflineDemo = true,
            isStreaming = false,
            settings = AppSettings(darkMode = darkMode),
        )
        rule.setContent {
            BurnOsTheme(darkMode = darkMode) {
                WorkspaceHomeContent(
                    state = state,
                    showcaseDemos = demoSpecs,
                    renderer = OfficialOpenUiRenderer(),
                )
            }
        }
        rule.mainClock.advanceTimeBy(500L)
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/$outputName")
    }

    @Test
    fun fullScreenSettingsLight() {
        captureSettings(darkMode = false, outputName = "settings_light.png")
    }

    @Test
    fun fullScreenSettingsDark() {
        captureSettings(darkMode = true, outputName = "settings_dark.png")
    }

    private fun captureSettings(darkMode: Boolean, outputName: String) {
        val state = WorkspaceUiState(
            destination = DrawerDestination.SETTINGS,
            settings = AppSettings(darkMode = darkMode, profileName = "Jasmin", hasGatewayKey = true),
            storageStats = StorageStats(httpCacheBytes = 120_000L, databaseBytes = 64_000L, datastoreBytes = 12_000L),
        )
        rule.setContent {
            BurnOsTheme(darkMode = darkMode) {
                SettingsScreen(
                    state = state,
                    onBack = {},
                    onUpdateProfileName = {},
                    onToggleDarkMode = {},
                    onClearCache = {},
                )
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/$outputName")
    }

    @Test
    fun onboardingWelcomeLight() {
        val state = WorkspaceUiState(settings = AppSettings(darkMode = false))
        rule.mainClock.autoAdvance = false
        rule.setContent {
            BurnOsTheme(darkMode = false) {
                OnboardingScreen(
                    state = state,
                    avatarBitmap = null,
                    onDetectModels = { _, _ -> },
                    onSelectModel = { _, _ -> },
                    onUpdateProfileName = {},
                    onPickProfileImage = {},
                    onClearProfileImage = {},
                    onFinish = {},
                )
            }
        }
        rule.mainClock.advanceTimeBy(120L)
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/onboarding_welcome_light.png")
    }

    @Test
    fun todoAndNotesPagesLight() {
        val now = 1_765_000_000_000L
        val todoState = WorkspaceUiState(
            settings = AppSettings(darkMode = false),
            todos = listOf(
                TodoEntity("t1", "Verify apksigner on v0.4.0", false, "2026-12-09", now, now),
                TodoEntity("t2", "Port Ekagra Notes grid & block editor", true, null, now, now),
            ),
        )
        rule.setContent {
            BurnOsTheme(darkMode = false) {
                TodoPageScreen(
                    state = todoState,
                    snackbarHostState = SnackbarHostState(),
                    onBack = {},
                    onAddTodo = { _, _ -> },
                    onToggleTodo = {},
                    onUpdateTodo = { _, _, _ -> },
                    onDeleteTodo = {},
                    onAiPrompt = {},
                )
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/todo_page_light.png")
    }

    @Test
    fun notesPageLight() {
        val now = 1_765_000_000_000L
        val notesState = WorkspaceUiState(
            settings = AppSettings(darkMode = false),
            notes = listOf(
                NoteDocument(
                    id = "n1",
                    title = "BurnOS Launch Prep",
                    type = NoteType.CHECKLIST,
                    tags = listOf("Launch", "Android"),
                    pinned = true,
                    blocks = listOf(
                        NoteBlock("b1", BlockType.TODO, "Record 75s demo video", false),
                        NoteBlock("b2", BlockType.TODO, "Verify < 30 MB APK", true),
                    ),
                    createdAtMs = now,
                    updatedAtMs = now,
                ),
                NoteDocument(
                    id = "n2",
                    title = "OpenUI Notes",
                    type = NoteType.NOTE,
                    tags = listOf("Design"),
                    pinned = false,
                    blocks = listOf(
                        NoteBlock("b3", BlockType.PARAGRAPH, "Glass surfaces, RenderEffect blur on Android 12+, clear narrative vs card rhythm."),
                    ),
                    createdAtMs = now,
                    updatedAtMs = now,
                ),
            ),
        )
        rule.setContent {
            BurnOsTheme(darkMode = false) {
                NotesWorkspaceScreen(
                    state = notesState,
                    snackbarHostState = SnackbarHostState(),
                    onBack = {},
                    onCreateNote = { notesState.notes.first() },
                    onSaveNote = {},
                    onTogglePin = {},
                    onDeleteNote = {},
                    onAiCreateNote = { _, _ -> },
                    onShowNotice = {},
                )
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/notes_page_light.png")
    }
}
