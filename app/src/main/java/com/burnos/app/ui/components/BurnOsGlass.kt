package com.burnos.app.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burnos.app.ui.theme.BurnOsLayout
import com.burnos.app.ui.theme.LocalBurnOsPalette

/**
 * Tactile spring press scale modifier for interactive glass pills, buttons, and rows.
 */
fun Modifier.glassPressScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "glass_press",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
}

/**
 * Translucent glass pill with soft hairline border, top specular highlight, and spring press feedback.
 */
@Composable
fun GlassPillSurface(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    val shape = RoundedCornerShape(BurnOsLayout.PillRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "glass_pill_scale",
    )
    val fillBrush = if (selected) {
        Brush.verticalGradient(listOf(p.primaryAction, p.primaryAction))
    } else {
        Brush.verticalGradient(listOf(p.glassSurfaceElevated, p.surfaceVariant))
    }
    val borderColor = if (selected) p.primaryAction else p.border

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (p.isDark) 0.dp else 2.dp,
                shape = shape,
                ambientColor = p.softShadowColor,
                spotColor = p.softShadowColor,
            )
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            ),
        color = Color.Transparent,
        shape = shape,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Box(modifier = Modifier.background(fillBrush)) {
            content()
        }
    }
}

/**
 * Ambient neutral glass backdrop with soft radial orbs blurred via RenderEffect on Android 12+
 * and clean translucent gradients on API 26-30.
 */
@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = LocalBurnOsPalette.current
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
            renderEffect = AndroidRenderEffect
                .createBlurEffect(96f, 96f, Shader.TileMode.CLAMP)
                .asComposeRenderEffect()
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.background),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier),
        ) {
            val topOrb = if (p.isDark) Color(0x1E7B88A8) else Color(0x28D4DAE8)
            val bottomOrb = if (p.isDark) Color(0x186E7A8C) else Color(0x24DCE3EE)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(topOrb, Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.14f),
                    radius = size.maxDimension * 0.45f,
                ),
                radius = size.maxDimension * 0.45f,
                center = Offset(size.width * 0.85f, size.height * 0.14f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(bottomOrb, Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.82f),
                    radius = size.maxDimension * 0.48f,
                ),
                radius = size.maxDimension * 0.48f,
                center = Offset(size.width * 0.15f, size.height * 0.82f),
            )
        }
        content()
    }
}

/**
 * Full-width translucent glass card with crisp hairline border, subtle top highlight gradient,
 * soft elevation, and optional spring press feedback when clickable.
 */
@Composable
fun GlassCardSurface(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    radius: Dp = BurnOsLayout.CardRadius,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    val shape: Shape = RoundedCornerShape(radius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "glass_press_scale",
    )

    val fillBrush = Brush.verticalGradient(
        colors = if (elevated) {
            listOf(p.glassSurfaceElevated, p.surfaceVariant)
        } else {
            listOf(p.glassSurface, p.surface)
        },
    )
    val borderBrush = Brush.verticalGradient(
        colors = listOf(p.glassHighlight, p.border),
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (p.isDark) 0.dp else if (elevated) 6.dp else 3.dp,
                shape = shape,
                ambientColor = p.softShadowColor,
                spotColor = p.softShadowColor,
            )
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            ),
        color = Color.Transparent,
        shape = shape,
        border = BorderStroke(p.borderWidth, borderBrush),
    ) {
        Box(modifier = Modifier.background(fillBrush)) {
            content()
        }
    }
}

/**
 * Compact quiet header pill displaying the user's submitted prompt above the generated mini-app
 * (no chat-bubble look).
 */
@Composable
fun PromptHeaderPill(
    prompt: String,
    isOfflineDemo: Boolean,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    if (prompt.isBlank()) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = p.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(p.borderWidth, p.border),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isOfflineDemo) "OFFLINE SAMPLE PROMPT" else "PROMPT",
                    color = p.mutedInk,
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                )
            }
            Text(
                text = prompt,
                color = p.ink,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Animated shimmer skeleton stack shown while the model streams initial tokens so the UI
 * never jumps with raw text.
 */
@Composable
fun StreamingShimmerSkeleton(
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val transition = rememberInfiniteTransition(label = "burnos_shimmer")
    val shift by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_shift",
    )

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(p.shimmerBase, p.shimmerHighlight, p.shimmerBase),
        start = Offset(shift * 600f, 0f),
        end = Offset(shift * 600f + 360f, 240f),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BurnOsLayout.SectionSpacing),
    ) {
        if (!compact) {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(min = 84.dp)
                        .height(20.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(shimmerBrush),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(shimmerBrush),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.46f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerBrush),
                )
            }
        }

        GlassCardSurface {
            Column(
                modifier = Modifier.padding(BurnOsLayout.CardPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.48f)
                        .height(18.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerBrush),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerBrush),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerBrush),
                )
            }
        }

        if (!compact) {
            GlassCardSurface {
                Column(
                    modifier = Modifier.padding(BurnOsLayout.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    repeat(3) { idx ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(shimmerBrush),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (idx == 1) 0.65f else 0.85f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(shimmerBrush),
                            )
                        }
                    }
                }
            }
        }
    }
}
