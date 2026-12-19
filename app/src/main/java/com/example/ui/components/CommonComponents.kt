package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.StickerItem
import com.example.ui.theme.ChatThemeSpec
import com.example.ui.theme.LumiOnlineGreen
import com.example.ui.theme.parseHexColor
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AvatarCircle(
    name: String,
    colorHex: String,
    size: Dp = 48.dp,
    photoUrl: String? = null,
    showOnline: Boolean = false,
    online: Boolean = false
) {
    val bgColor = parseHexColor(colorHex)
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "L" }

    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(bgColor, bgColor.copy(alpha = 0.72f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "$name avatar",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (size.value * 0.36f).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
        if (showOnline && online) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.28f).coerceAtLeast(11f).dp)
                    .clip(CircleShape)
                    .background(LumiOnlineGreen)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

@Composable
fun AnimatedStickerBadge(
    sticker: StickerItem,
    fontSizeSp: Float = 42f,
    modifier: Modifier = Modifier
) {
    if (sticker.animated) {
        val transition = rememberInfiniteTransition(label = "sticker_${sticker.id}")
        val scale by transition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(850, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "stickerScale"
        )
        val rotation by transition.animateFloat(
            initialValue = -6f,
            targetValue = 6f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "stickerRotation"
        )
        Text(
            text = sticker.emoji,
            fontSize = fontSizeSp.sp,
            modifier = modifier
                .scale(scale)
                .graphicsLayer { rotationZ = rotation }
        )
    } else {
        Text(
            text = sticker.emoji,
            fontSize = fontSizeSp.sp,
            modifier = modifier
        )
    }
}

@Composable
fun ChatWallpaperBackground(
    theme: ChatThemeSpec,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                listOf(theme.bgStart, theme.bgMid, theme.bgEnd)
            )
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dotColor = theme.accent.copy(alpha = if (theme.isDark) 0.10f else 0.08f)
            when (theme.patternStyle) {
                "orbs" -> {
                    drawCircle(
                        color = theme.accent.copy(alpha = 0.14f),
                        radius = size.minDimension * 0.42f,
                        center = Offset(size.width * 0.15f, size.height * 0.22f)
                    )
                    drawCircle(
                        color = theme.outgoingEnd.copy(alpha = 0.12f),
                        radius = size.minDimension * 0.36f,
                        center = Offset(size.width * 0.85f, size.height * 0.72f)
                    )
                }
                "stars" -> {
                    val positions = listOf(
                        0.12f to 0.10f, 0.78f to 0.14f, 0.32f to 0.26f, 0.88f to 0.36f,
                        0.18f to 0.52f, 0.65f to 0.48f, 0.42f to 0.72f, 0.84f to 0.82f,
                        0.22f to 0.88f, 0.55f to 0.18f
                    )
                    positions.forEachIndexed { idx, (fx, fy) ->
                        drawCircle(
                            color = Color.White.copy(alpha = if (idx % 2 == 0) 0.24f else 0.12f),
                            radius = if (idx % 3 == 0) 4.dp.toPx() else 2.dp.toPx(),
                            center = Offset(size.width * fx, size.height * fy)
                        )
                    }
                }
                "dots", "petals", "leaves" -> {
                    val step = 52.dp.toPx()
                    var y = 24.dp.toPx()
                    while (y < size.height) {
                        var x = 24.dp.toPx()
                        while (x < size.width) {
                            drawCircle(color = dotColor, radius = 2.5.dp.toPx(), center = Offset(x, y))
                            x += step
                        }
                        y += step
                    }
                }
                "grid" -> {
                    val step = 48.dp.toPx()
                    var x = 0f
                    while (x < size.width) {
                        drawLine(
                            color = theme.accent.copy(alpha = 0.08f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                        x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            color = theme.accent.copy(alpha = 0.08f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                        y += step
                    }
                }
                "waves" -> {
                    drawCircle(
                        color = theme.accent.copy(alpha = 0.08f),
                        radius = size.maxDimension * 0.55f,
                        center = Offset(size.width * 0.5f, size.height * 1.15f)
                    )
                    drawCircle(
                        color = theme.outgoingStart.copy(alpha = 0.09f),
                        radius = size.maxDimension * 0.4f,
                        center = Offset(size.width * 0.05f, size.height * 0.08f)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateIllustration(
    title: String,
    body: String,
    drawableRes: Int? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (drawableRes != null) {
            Image(
                painter = painterResource(drawableRes),
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(170.dp)
                    .clip(RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun GlassInfoBanner(
    icon: @Composable () -> Unit,
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            icon()
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

fun formatTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    return fmt.format(timestamp.toDate())
}

fun formatFileSize(bytes: Long?): String {
    if (bytes == null || bytes <= 0L) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
        else -> "$bytes B"
    }
}
