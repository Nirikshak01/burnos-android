package com.burnos.app.ui.openui

import com.openui.compose.OpenUILibrary

val AppLibrary = OpenUILibrary(
    root = StackComponent,
    components = listOf(
        StackComponent,
        HeaderComponent,
        AppTextComponent,
    ),
)
