package com.burnos.app.ui.onboarding

import android.content.Context
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.burnos.app.ui.components.ApiSetupPanel
import com.burnos.app.ui.components.GlassCardSurface
import com.burnos.app.ui.components.ProfileAvatarCircle
import com.burnos.app.ui.theme.BurnOsLayout
import com.burnos.app.ui.theme.LocalBurnOsPalette
import com.burnos.app.ui.workspace.WorkspaceUiState
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OnboardingScreen(
    state: WorkspaceUiState,
    avatarBitmap: Bitmap?,
    onDetectModels: (baseUrl: String, apiKey: String) -> Unit,
    onSelectModel: (baseUrl: String, modelId: String) -> Unit,
    onUpdateProfileName: (String) -> Unit,
    onPickProfileImage: (Uri) -> Unit,
    onClearProfileImage: () -> Unit,
    onFinish: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    var nameDraft by rememberSaveable {
        mutableStateOf(
            state.settings.profileName.takeUnless { it == "Local Profile" }.orEmpty()
        )
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onPickProfileImage(uri)
    }

    var dragTarget by remember { mutableStateOf(Offset.Zero) }
    var sensorTilt by remember { mutableStateOf(Offset.Zero) }

    val context = LocalContext.current
    DisposableEffect(context) {
        val sensorManager = runCatching {
            context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        }.getOrNull()
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = (event.values.getOrNull(0) ?: 0f).coerceIn(-6f, 6f) / 6f
                val y = (event.values.getOrNull(1) ?: 0f).coerceIn(-6f, 6f) / 6f
                sensorTilt = Offset(-x * 28f, y * 28f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) {
            runCatching {
                sensorManager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            }
        }
        onDispose {
            runCatching { sensorManager?.unregisterListener(listener) }
        }
    }

    val smoothParallax by animateOffsetAsState(
        targetValue = dragTarget + sensorTilt,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "onboarding_parallax",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { dragTarget = Offset.Zero },
                    onDragCancel = { dragTarget = Offset.Zero },
                ) { _, dragAmount ->
                    dragTarget = Offset(
                        x = (dragTarget.x + dragAmount.x * 0.45f).coerceIn(-90f, 90f),
                        y = (dragTarget.y + dragAmount.y * 0.45f).coerceIn(-90f, 90f),
                    )
                }
            },
    ) {
        Pseudo3DCanvasBackground(parallax = smoothParallax)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = BurnOsLayout.PageHorizontalPadding, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Step indicator dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(4) { idx ->
                    val active = idx == step
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = if (active) 22.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(if (active) p.primaryAction else p.border),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = BurnOsLayout.MaxReadableWidth),
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (fadeIn(tween(260)) + slideInHorizontally(tween(260)) {
                            if (forward) it / 5 else -it / 5
                        }) togetherWith (fadeOut(tween(180)) + slideOutHorizontally(tween(180)) {
                            if (forward) -it / 5 else it / 5
                        })
                    },
                    label = "onboarding_step",
                ) { currentStep ->
                    when (currentStep) {
                        0 -> WelcomeStep(
                            onGetStarted = { step = 1 },
                        )

                        1 -> ApiSetupStep(
                            state = state,
                            onDetectModels = onDetectModels,
                            onSelectModel = onSelectModel,
                            onContinue = { step = 2 },
                            onSkip = { step = 2 },
                            onBack = { step = 0 },
                        )

                        2 -> ProfileStep(
                            name = nameDraft,
                            avatarBitmap = avatarBitmap,
                            onNameChange = {
                                nameDraft = it
                                onUpdateProfileName(it)
                            },
                            onPickImage = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClearImage = onClearProfileImage,
                            onContinue = {
                                onUpdateProfileName(nameDraft)
                                step = 3
                            },
                            onBack = { step = 1 },
                        )

                        else -> DoneStep(
                            state = state,
                            name = nameDraft.ifBlank { "Local Profile" },
                            avatarBitmap = avatarBitmap,
                            onFinish = onFinish,
                            onBack = { step = 2 },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Pseudo3DCanvasBackground(parallax: Offset) {
    val p = LocalBurnOsPalette.current
    val transition = rememberInfiniteTransition(label = "pseudo_3d_ambient")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ambient_phase",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ambient_pulse",
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val driftX = cos(phase.toDouble()).toFloat() * 24f
        val driftY = sin(phase.toDouble()).toFloat() * 20f

        val farColor = if (p.isDark) Color(0x285B6C8F) else Color(0x40C8D4EA)
        val midColor = if (p.isDark) Color(0x227D8CA8) else Color(0x38D9DCE8)
        val nearHighlight = if (p.isDark) Color(0x22FFFFFF) else Color(0x90FFFFFF)
        val ringColor = if (p.isDark) Color(0x28FFFFFF) else Color(0x30111113)

        // Layer 1 (far depth)
        val c1 = Offset(
            x = w * 0.24f + parallax.x * 0.3f + driftX,
            y = h * 0.24f + parallax.y * 0.3f + driftY,
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(farColor, Color.Transparent), center = c1, radius = w * 0.52f * pulse),
            radius = w * 0.52f * pulse,
            center = c1,
        )

        // Layer 2 (mid depth tilted orbital ellipse)
        val c2 = Offset(
            x = w * 0.78f + parallax.x * 0.65f - driftX * 0.8f,
            y = h * 0.56f + parallax.y * 0.65f - driftY * 0.7f,
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(midColor, Color.Transparent), center = c2, radius = w * 0.46f),
            radius = w * 0.46f,
            center = c2,
        )
        drawOval(
            color = ringColor,
            topLeft = Offset(w * 0.14f + parallax.x * 0.55f, h * 0.28f + parallax.y * 0.55f),
            size = Size(w * 0.72f, w * 0.34f * pulse),
            style = Stroke(width = 1.5f),
        )

        // Layer 3 (near specular glass orb)
        val c3 = Offset(
            x = w * 0.52f + parallax.x * 1.15f + driftX * 0.5f,
            y = h * 0.36f + parallax.y * 1.15f - driftY * 0.5f,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(nearHighlight, farColor.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(c3.x - w * 0.06f, c3.y - w * 0.06f),
                radius = w * 0.26f,
            ),
            radius = w * 0.26f,
            center = c3,
        )
        drawCircle(
            color = ringColor,
            radius = w * 0.26f,
            center = c3,
            style = Stroke(width = 1.2f),
        )
    }
}

@Composable
private fun WelcomeStep(
    onGetStarted: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Spacer(Modifier.height(24.dp))

        GlassCardSurface(elevated = true) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "BURNOS",
                    color = p.mutedInk,
                    style = MaterialTheme.typography.labelSmall,
                )
                Text(
                    text = "Native mini-apps,\ngenerated on demand.",
                    color = p.ink,
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Everything in one place — notes, plans, timers, and schedules rendered as interactive native UI instead of chat bubbles.",
                    color = p.mutedInk,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onGetStarted,
                shape = RoundedCornerShape(BurnOsLayout.PillRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.primaryAction,
                    contentColor = p.onPrimaryAction,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
            ) {
                Text("Get started", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ApiSetupStep(
    state: WorkspaceUiState,
    onDetectModels: (baseUrl: String, apiKey: String) -> Unit,
    onSelectModel: (baseUrl: String, modelId: String) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack) {
                    Text("Back", color = p.mutedInk)
                }
                TextButton(onClick = onSkip) {
                    Text("Skip for now", color = p.ink, style = MaterialTheme.typography.labelLarge)
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Connect an AI model",
                    color = p.ink,
                    style = MaterialTheme.typography.headlineLarge,
                )
                Text(
                    text = "Enter any OpenAI-compatible base URL and API key to detect available models, or skip to explore offline demos.",
                    color = p.mutedInk,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            GlassCardSurface {
                Column(modifier = Modifier.padding(16.dp)) {
                    ApiSetupPanel(
                        baseUrl = state.settings.activeBaseUrl,
                        selectedModel = state.settings.activeModel,
                        hasSavedKey = state.settings.hasActiveKey,
                        detectedModels = state.availableModels,
                        isLoadingModels = state.isLoadingModels,
                        modelsError = state.modelsError,
                        onDetectModels = onDetectModels,
                        onSelectModel = onSelectModel,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(BurnOsLayout.PillRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.primaryAction,
                    contentColor = p.onPrimaryAction,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
            ) {
                Text("Continue", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ProfileStep(
    name: String,
    avatarBitmap: Bitmap?,
    onNameChange: (String) -> Unit,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) {
                Text("Back", color = p.mutedInk)
            }
            TextButton(onClick = onContinue) {
                Text("Skip", color = p.mutedInk)
            }
        }

        Spacer(Modifier.weight(0.75f))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
        ) {
            ProfileAvatarCircle(
                name = name,
                avatarBitmap = avatarBitmap,
                size = 124.dp,
                onEditClick = onPickImage,
            )

            if (avatarBitmap != null) {
                TextButton(onClick = onClearImage) {
                    Text("Remove photo", color = p.mutedInk, style = MaterialTheme.typography.labelMedium)
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Set up your profile",
                    color = p.ink,
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Stored locally on your device only.",
                    color = p.mutedInk,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text("Your name (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.weight(1.1f))

        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(BurnOsLayout.PillRadius),
            colors = ButtonDefaults.buttonColors(
                containerColor = p.primaryAction,
                contentColor = p.onPrimaryAction,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .defaultMinSize(minHeight = 52.dp),
        ) {
            Text("Continue", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun DoneStep(
    state: WorkspaceUiState,
    name: String,
    avatarBitmap: Bitmap?,
    onFinish: () -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
        ) {
            TextButton(onClick = onBack) {
                Text("Back", color = p.mutedInk)
            }
        }

        GlassCardSurface(elevated = true) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ProfileAvatarCircle(
                    name = name,
                    avatarBitmap = avatarBitmap,
                    size = 76.dp,
                )
                Text(
                    text = "You're ready, $name",
                    color = p.ink,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                val modelStatus = if (state.settings.hasActiveKey) {
                    "Model: ${state.settings.activeModel}"
                } else {
                    "API key skipped — offline demos ready, or tap \"Set API key\" on Home anytime."
                }
                Text(
                    text = modelStatus,
                    color = p.mutedInk,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Button(
            onClick = onFinish,
            shape = RoundedCornerShape(BurnOsLayout.PillRadius),
            colors = ButtonDefaults.buttonColors(
                containerColor = p.primaryAction,
                contentColor = p.onPrimaryAction,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .defaultMinSize(minHeight = 52.dp),
        ) {
            Text("Enter BurnOS", style = MaterialTheme.typography.labelLarge)
        }
    }
}
