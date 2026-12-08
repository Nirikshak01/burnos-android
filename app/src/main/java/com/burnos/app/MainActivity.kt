package com.burnos.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.burnos.app.ui.renderer.OfficialOpenUiRenderer
import com.burnos.app.ui.renderer.UiRenderer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BurnOsPipelineShell()
        }
    }
}

private const val PIPELINE_PROGRAM = """
root = Stack([hdr, body])
hdr = Header("BurnOS", "OpenUI Compose SDK v1.3.0")
body = Text("Every prompt builds a live, native mini-app.")
"""

@Composable
private fun BurnOsPipelineShell() {
    val renderer: UiRenderer = remember { OfficialOpenUiRenderer() }
    val background = Color(0xFFFAF6EE)
    val ink = Color(0xFF111111)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, ink),
        ) {
            renderer.Render(
                program = PIPELINE_PROGRAM.trimIndent(),
                isStreaming = false,
                modifier = Modifier.padding(20.dp),
                onAction = {},
            )
        }
    }
}
