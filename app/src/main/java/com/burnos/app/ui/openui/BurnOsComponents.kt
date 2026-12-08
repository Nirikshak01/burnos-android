package com.burnos.app.ui.openui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openui.annotations.OpenUIComponent
import com.openui.annotations.OpenUIName
import com.openui.compose.OpenUIChildren

/** Vertical container for generated mini-app components. */
@OpenUIComponent
@Composable
fun Stack(
    children: OpenUIChildren,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        children.forEach { it.Content() }
    }
}

/** Editorial section header with title and optional subtitle. */
@OpenUIComponent
@Composable
fun Header(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title,
            color = Color(0xFFF2542D),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF444444),
            )
        }
    }
}

/** Body text block. */
@OpenUIName("Text")
@OpenUIComponent
@Composable
fun AppText(
    content: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = content,
        modifier = modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyLarge,
        color = Color(0xFF111111),
    )
}
