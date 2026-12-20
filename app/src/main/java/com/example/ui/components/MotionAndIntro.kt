package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class FloatingMote(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val phase: Float,
    val color: Color
)

@Composable
fun Lumi3DIntroOverlay(
    onFinished: () -> Unit
) {
    val density = LocalDensity.current.density
    val logoScale = remember { Animatable(0.55f) }
    val logoRotY = remember { Animatable(-38f) }
    val logoRotX = remember { Animatable(18f) }
    val logoAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(32f) }
    val shimmerProgress = remember { Animatable(0f) }

    val infinite = rememberInfiniteTransition(label = "introOrbit")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "orbitAngle"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glowPulse"
    )
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
        label = "moteDrift"
    )

    val motes = remember {
        listOf(
            FloatingMote(0.14f, 0.22f, 4f, 1.1f, 0.2f, Color(0xFF38BDF8)),
            FloatingMote(0.84f, 0.18f, 3.5f, 0.9f, 1.3f, Color(0xFF8B5CF6)),
            FloatingMote(0.24f, 0.72f, 5f, 1.2f, 2.4f, Color(0xFF2563EB)),
            FloatingMote(0.76f, 0.68f, 4f, 0.8f, 3.1f, Color(0xFF38BDF8)),
            FloatingMote(0.50f, 0.14f, 3f, 1.4f, 4.0f, Color(0xFFA78BFA)),
            FloatingMote(0.12f, 0.50f, 2.8f, 1.0f, 4.8f, Color(0xFF60A5FA)),
            FloatingMote(0.89f, 0.48f, 3.2f, 1.3f, 5.5f, Color(0xFF38BDF8)),
            FloatingMote(0.62f, 0.82f, 3.8f, 0.95f, 0.9f, Color(0xFF818CF8))
        )
    }

    LaunchedEffect(Unit) {
        launch { logoAlpha.animateTo(1f, tween(420)) }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        launch {
            logoRotY.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
        }
        launch {
            logoRotX.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow))
        }
        delay(260)
        launch { textAlpha.animateTo(1f, tween(450)) }
        launch { textOffsetY.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)) }
        launch { shimmerProgress.animateTo(1f, tween(1750, easing = FastOutSlowInEasing)) }
        delay(2150)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0E234E), Color(0xFF07112B), Color(0xFF040814)),
                    radius = 1200f
                )
            )
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onFinished() },
        contentAlignment = Alignment.Center
    ) {
        // Animated cosmic particles & 3D orbital rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.44f)
            val baseR = size.minDimension * 0.37f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.24f), Color.Transparent),
                    center = center,
                    radius = baseR * 1.45f * glowPulse
                ),
                center = center,
                radius = baseR * 1.45f * glowPulse
            )

            // Outer glowing rings
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = 0.16f),
                radius = baseR * (1.08f + 0.05f * sin(drift)),
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = Color(0xFF8B5CF6).copy(alpha = 0.14f),
                radius = baseR * (1.28f + 0.04f * cos(drift)),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Orbiting beacon dots
            val rad1 = Math.toRadians(orbitAngle.toDouble())
            val rad2 = Math.toRadians((orbitAngle * -0.75f + 120f).toDouble())
            drawCircle(
                color = Color(0xFF38BDF8),
                radius = 5.dp.toPx(),
                center = Offset(
                    center.x + (cos(rad1) * baseR * 1.08f).toFloat(),
                    center.y + (sin(rad1) * baseR * 0.56f).toFloat()
                )
            )
            drawCircle(
                color = Color(0xFFA78BFA),
                radius = 4.dp.toPx(),
                center = Offset(
                    center.x + (cos(rad2) * baseR * 1.24f).toFloat(),
                    center.y + (sin(rad2) * baseR * 0.42f).toFloat()
                )
            )

            // Floating motes
            motes.forEach { m ->
                val yOffset = sin(drift * m.speedFactor + m.phase) * 24f
                val xOffset = cos(drift * 0.7f + m.phase) * 14f
                drawCircle(
                    color = m.color.copy(alpha = 0.45f + 0.3f * sin(drift + m.phase)),
                    radius = m.radiusDp.dp.toPx(),
                    center = Offset(size.width * m.xFrac + xOffset, size.height * m.yFrac + yOffset)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 28.dp)
        ) {
            // 3D tilted sculpted logo emblem
            Box(
                modifier = Modifier
                    .size(216.dp)
                    .graphicsLayer {
                        cameraDistance = 16f * density
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        alpha = logoAlpha.value
                        rotationY = logoRotY.value + (sin(drift) * 7f)
                        rotationX = logoRotX.value + (cos(drift * 0.85f) * 5f)
                    }
                    .clip(RoundedCornerShape(48.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.img_3d_intro_logo),
                    contentDescription = "LumiChat 3D emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value
                }
            ) {
                Text(
                    text = "LumiChat",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 40.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp
                    ),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF2563EB).copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "GLOBAL 3D SOCIAL MESSAGING",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFE0F2FE)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
                // Shimmering progress bar
                Box(
                    modifier = Modifier
                        .width(160.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(shimmerProgress.value.coerceIn(0.05f, 1f))
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF2563EB), Color(0xFF38BDF8), Color(0xFFA78BFA))
                                )
                            )
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Tap anywhere to skip",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.45f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun FloatingPopupToast(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(message) {
        if (message != null) {
            delay(2600)
            onDismiss()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 12.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter = slideInVertically(
                initialOffsetY = { -it * 2 },
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            ) + scaleIn(initialScale = 0.85f) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + scaleOut(targetScale = 0.9f) + fadeOut()
        ) {
            val text = message.orEmpty()
            val isError = text.contains("PERMISSION_DENIED", ignoreCase = true) ||
                text.contains("failed", ignoreCase = true) ||
                text.contains("error", ignoreCase = true) ||
                text.contains("could not", ignoreCase = true) ||
                text.contains("couldn't", ignoreCase = true)
            val accent = if (isError) Color(0xFFEF4444) else Color(0xFF38BDF8)
            val bg = if (isError) Color(0xFF2D0D14).copy(alpha = 0.96f) else Color(0xFF0E1B36).copy(alpha = 0.95f)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = bg,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                shadowElevation = 12.dp,
                modifier = Modifier.clickable { onDismiss() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedEntranceItem(
    index: Int = 0,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index.coerceAtMost(8) * 38L))
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)) + slideInVertically(
            initialOffsetY = { it / 4 },
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
        ) + scaleIn(initialScale = 0.94f)
    ) {
        content()
    }
}

@Composable
fun EmojiReactionBurstOverlay(
    emoji: String?,
    burstKey: Int,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (emoji == null) return
    val progress = remember(burstKey) { Animatable(0f) }

    LaunchedEffect(burstKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        onDone()
    }

    val p = progress.value
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        listOf(-58f, -18f, 16f, 52f, 0f).forEachIndexed { i, xSpread ->
            val lift = (p * (260f + i * 38f)).dp
            val alpha = (1f - p).coerceIn(0f, 1f)
            val scale = (0.7f + p * 0.9f)
            Text(
                text = emoji,
                fontSize = (28 + (i % 3) * 8).sp,
                modifier = Modifier
                    .offset(x = (xSpread * p).dp, y = -lift)
                    .scale(scale)
                    .alpha(alpha)
            )
        }
    }
}

@Composable
fun LiveAudioWaveform(
    color: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val bars = listOf(0.35f, 0.75f, 1f, 0.65f, 0.9f, 0.5f, 0.8f)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        bars.forEachIndexed { idx, peak ->
            val animatedHeight by transition.animateFloat(
                initialValue = 0.2f,
                targetValue = peak,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 360 + idx * 75, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar_$idx"
            )
            val h = if (isActive) (8f + animatedHeight * 26f) else 6f
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(h.dp)
                    .clip(CircleShape)
                    .background(if (isActive) color else color.copy(alpha = 0.35f))
            )
        }
    }
}

fun Modifier.bouncePressScale(pressedScale: Float = 0.95f): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "bounceScale"
    )
    this.scale(scale)
}
