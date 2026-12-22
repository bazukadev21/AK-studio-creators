package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AkBrandLogo
import com.example.ui.components.AkLogoVariant
import com.example.ui.components.OFFICIAL_TIKTOK_HANDLE
import com.example.ui.components.openOfficialTikTok
import com.example.ui.theme.LocalAntiLagMode
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVioletLight
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private data class AmbientDust(
    val x: Float,
    val y: Float,
    val speed: Float,
    val sizeDp: Float,
    val phase: Float,
)

private val calmAmbientDust = listOf(
    AmbientDust(0.14f, 0.22f, 0.50f, 1.4f, 0.4f),
    AmbientDust(0.82f, 0.28f, 0.42f, 1.6f, 1.7f),
    AmbientDust(0.28f, 0.72f, 0.58f, 1.3f, 2.9f),
    AmbientDust(0.71f, 0.65f, 0.46f, 1.7f, 4.1f),
    AmbientDust(0.49f, 0.14f, 0.38f, 1.2f, 5.2f),
    AmbientDust(0.90f, 0.80f, 0.52f, 1.4f, 0.9f),
    AmbientDust(0.10f, 0.56f, 0.48f, 1.5f, 3.4f),
    AmbientDust(0.60f, 0.88f, 0.44f, 1.3f, 2.2f),
)

/**
 * Minimalist luxury first-launch welcome screen (shown once via SettingsDataStore).
 * Pure black canvas, soft breathing violet halo, official animated AK logo, calm concise copy,
 * subtle TikTok pill, and a single shimmering CTA button.
 */
@Composable
fun AkWelcomeScreen(
    onEnterStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val antiLag = LocalAntiLagMode.current
    var showLogo by remember { mutableStateOf(antiLag) }
    var showText by remember { mutableStateOf(antiLag) }
    var showBottom by remember { mutableStateOf(antiLag) }

    LaunchedEffect(antiLag) {
        if (antiLag) {
            showLogo = true
            showText = true
            showBottom = true
        } else {
            showLogo = true
            delay(180L)
            showText = true
            delay(180L)
            showBottom = true
        }
    }

    val pulse: Float
    val drift: Float
    val sheen: Float
    if (antiLag) {
        pulse = 0.35f
        drift = 0f
        sheen = -1f
    } else {
        val ambient = rememberInfiniteTransition(label = "welcome_minimal")
        pulse = ambient.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3_800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "welcome_halo_pulse",
        ).value
        drift = ambient.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "welcome_dust_drift",
        ).value
        sheen = ambient.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "welcome_button_sheen",
        ).value
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF000000)),
        contentAlignment = Alignment.Center,
    ) {
        if (!antiLag) {
            // Minimal atmospheric violet halo + whisper-light drifting dust
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val center = Offset(w * 0.5f, h * 0.40f)
                val radius = w * (0.68f + 0.10f * pulse)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            StudioViolet.copy(alpha = 0.24f + 0.12f * pulse),
                            Color(0xFF3B1272).copy(alpha = 0.08f + 0.05f * pulse),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )

                calmAmbientDust.forEach { d ->
                    val yNorm = (d.y - drift * d.speed + 2f) % 1f
                    val twinkle = sin(drift * 2 * PI + d.phase).toFloat() * 0.5f + 0.5f
                    val alpha = (0.14f + 0.38f * twinkle) * sin(yNorm * PI).toFloat().coerceIn(0f, 1f)
                    drawCircle(
                        color = Color(0xFFE9D5FF).copy(alpha = alpha),
                        radius = d.sizeDp.dp.toPx(),
                        center = Offset(d.x * w, yNorm * h),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 460.dp)
                .padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(16.dp))

            // Center hero focal point: untouched official AK logo + minimal copy
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                AnimatedVisibility(
                    visible = showLogo,
                    enter = fadeIn(tween(520, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.90f, animationSpec = tween(560, easing = FastOutSlowInEasing)),
                ) {
                    AkBrandLogo(
                        variant = AkLogoVariant.FULL_WORDMARK,
                        isProcessing = true,
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .fillMaxWidth(0.90f)
                            .height(104.dp),
                    )
                }

                AnimatedVisibility(
                    visible = showText,
                    enter = fadeIn(tween(460, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(460, easing = FastOutSlowInEasing)) { it / 5 },
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.welcome_minimal_title),
                            style = TextStyle(
                                fontFamily = OrbitronFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                letterSpacing = 3.2.sp,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFFFFFFF),
                                        Color(0xFFE9D5FF),
                                        Color(0xFFFFFFFF),
                                    ),
                                ),
                            ),
                            textAlign = TextAlign.Center,
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.28f)
                                .height(1.5.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            StudioVioletLight.copy(alpha = 0.85f),
                                            Color.Transparent,
                                        ),
                                    ),
                                ),
                        )

                        Text(
                            text = stringResource(R.string.welcome_minimal_subtitle),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp,
                                lineHeight = 23.sp,
                            ),
                            color = Color(0xFFA1A1AA),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Clean minimal bottom block: subtle TikTok pill + signature CTA
            AnimatedVisibility(
                visible = showBottom,
                enter = fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it / 3 },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.welcome_minimal_note),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.sp,
                            ),
                            color = Color(0xFF71717A),
                            textAlign = TextAlign.Center,
                        )

                        Surface(
                            onClick = { openOfficialTikTok(context) },
                            shape = CircleShape,
                            color = Color(0xFF141416),
                            border = BorderStroke(1.dp, Color(0xFF2C2C30)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("welcome_tiktok_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = StudioVioletLight,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = OFFICIAL_TIKTOK_HANDLE,
                                    style = TextStyle(
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                    ),
                                    color = Color(0xFFF4F4F5),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF7C3AED),
                                        StudioViolet,
                                        Color(0xFF6D28D9),
                                    ),
                                ),
                            )
                            .border(
                                width = 1.dp,
                                color = Color(0xFFD8B4FE).copy(alpha = 0.45f),
                                shape = RoundedCornerShape(16.dp),
                            )
                            .then(
                                if (antiLag) {
                                    Modifier
                                } else {
                                    Modifier
                                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                        .drawWithContent {
                                            drawContent()
                                            val bandW = size.width * 0.28f
                                            val startX = sheen * size.width - bandW * 0.5f
                                            drawRect(
                                                brush = Brush.linearGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        Color.White.copy(alpha = 0.22f),
                                                        Color.Transparent,
                                                    ),
                                                    start = Offset(startX, 0f),
                                                    end = Offset(startX + bandW, size.height),
                                                ),
                                                blendMode = BlendMode.SrcAtop,
                                            )
                                        }
                                },
                            )
                            .clickable(onClick = onEnterStudio)
                            .testTag("welcome_enter_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.welcome_enter_button),
                                style = TextStyle(
                                    fontFamily = OrbitronFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    letterSpacing = 1.3.sp,
                                ),
                                color = Color.White,
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
