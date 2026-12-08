package com.burnos.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burnos.app.R
import com.burnos.app.ui.theme.LocalBurnOsPalette

/**
 * Circular profile avatar showing the user's picked image or first-name initial,
 * with an optional pencil edit badge touching the bottom-right edge.
 */
@Composable
fun ProfileAvatarCircle(
    name: String,
    avatarBitmap: Bitmap?,
    size: Dp = 120.dp,
    onEditClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val initial = remember(name) {
        name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "B"
    }
    val imageBitmap = remember(avatarBitmap) { avatarBitmap?.asImageBitmap() }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = if (p.isDark) 0.dp else 6.dp,
                    shape = CircleShape,
                    ambientColor = p.softShadowColor,
                    spotColor = p.softShadowColor,
                ),
            shape = CircleShape,
            color = p.surface,
            border = BorderStroke(1.5.dp, p.border),
        ) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(p.primaryAction, p.primaryAction.copy(alpha = 0.82f)),
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    val fontSize = (size.value * 0.40f).sp
                    Text(
                        text = initial,
                        color = p.onPrimaryAction,
                        fontSize = fontSize,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        if (onEditClick != null) {
            val badgeSize = (size.value * 0.30f).coerceIn(28f, 38f).dp
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-2).dp, y = (-2).dp)
                    .size(badgeSize)
                    .clip(CircleShape)
                    .border(2.dp, p.background, CircleShape)
                    .glassPressScale(onClick = onEditClick)
                    .semantics { contentDescription = "Pick profile image" },
                shape = CircleShape,
                color = p.primaryAction,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = null,
                        tint = p.onPrimaryAction,
                        modifier = Modifier.size(badgeSize * 0.50f),
                    )
                }
            }
        }
    }
}
