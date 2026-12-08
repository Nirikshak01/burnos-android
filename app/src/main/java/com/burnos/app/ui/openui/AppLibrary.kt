package com.burnos.app.ui.openui

import com.openui.compose.OpenUIGroup
import com.openui.compose.OpenUILibrary

val AppLibrary = OpenUILibrary(
    root = StackComponent,
    components = listOf(
        StackComponent,
        AppRowComponent,
        CardComponent,
        HeaderComponent,
        AppTextComponent,
        ChipComponent,
        AppButtonComponent,
        ChecklistComponent,
        NoteCardComponent,
        TimerComponent,
        PosterCarouselComponent,
        DetailSheetComponent,
        BudgetBarComponent,
        WeatherChipComponent,
        HotelCardComponent,
        TabItemComponent,
        TabsComponent,
        StepsComponent,
        QuizComponent,
        ChecklistItemModel,
        StepItemModel,
        PosterItemModel,
    ),
    componentGroups = listOf(
        OpenUIGroup(
            name = "Layout & Typography",
            components = listOf(
                StackComponent,
                AppRowComponent,
                CardComponent,
                HeaderComponent,
                AppTextComponent,
                ChipComponent,
                AppButtonComponent,
            ),
            notes = listOf(
                "Always start with root = Stack([...]). Put Header first so the screen shape streams immediately.",
                "Use AppRow (written Row(...)) only for compact chips or buttons.",
            ),
        ),
        OpenUIGroup(
            name = "Productivity & Focus",
            components = listOf(
                ChecklistComponent,
                NoteCardComponent,
                TimerComponent,
                ChecklistItemModel,
            ),
            notes = listOf(
                "Give each Checklist and NoteCard a short stable string id such as \"os_checklist\" or \"note_1\".",
                "For study or Pomodoro timers, pass durationSeconds in seconds (e.g. 1500 for 25 minutes).",
            ),
        ),
        OpenUIGroup(
            name = "Discovery, Travel & Explainers",
            components = listOf(
                PosterCarouselComponent,
                DetailSheetComponent,
                BudgetBarComponent,
                WeatherChipComponent,
                HotelCardComponent,
                TabItemComponent,
                TabsComponent,
                StepsComponent,
                QuizComponent,
                StepItemModel,
                PosterItemModel,
            ),
            notes = listOf(
                "Put TabItem(...) children inside Tabs([...]).",
                "Mark estimated hotel prices with isEstimate = true.",
            ),
        ),
    ),
    actions = listOf(
        SaveMiniAppAction,
        StartTimerAction,
        ToggleStateAction,
    ),
)
