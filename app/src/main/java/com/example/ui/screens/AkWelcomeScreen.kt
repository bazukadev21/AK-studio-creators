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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Subtitles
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AkBrandLogo
import com.example.ui.components.AkLogoVariant
import com.example.ui.components.openOfficialTikTok
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVioletLight
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class WelcomeParticle(
    val xFraction: Float,
    val yOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val isCyan: Boolean,
    val phase: Float,
)

private val welcomeParticles = listOf(
    WelcomeParticle(0.08f, 0.12f, 0.85f, 1.8f, false, 0.2f),
    WelcomeParticle(0.18f, 0.64f, 0.60f, 2.2f, true, 1.4f),
    WelcomeParticle(0.26f, 0.30f, 1.10f, 1.5f, false, 2.8f),
    WelcomeParticle(0.35f, 0.82f, 0.72f, 2.4f, false, 0.7f),
    WelcomeParticle(0.47f, 0.45f, 0.95f, 1.6f, true, 3.6f),
    WelcomeParticle(0.56f, 0.18f, 0.68f, 2.0f, false, 4.9f),
    WelcomeParticle(0.65f, 0.73f, 1.05f, 1.9f, true, 2.1f),
    WelcomeParticle(0.74f, 0.36f, 0.78f, 2.5f, false, 5.4f),
    WelcomeParticle(0.83f, 0.88f, 0.92f, 1.7f, false, 1.1f),
    WelcomeParticle(0.91f, 0.25f, 0.65f, 2.1f, true, 3.2f),
    WelcomeParticle(0.14f, 0.48f, 0.82f, 1.4f, true, 4.2f),
    WelcomeParticle(0.88f, 0.58f, 1.15f, 1.5f, false, 0.9f),
    WelcomeParticle(0.42f, 0.09f, 0.75f, 2.0f, false, 2.6f),
    WelcomeParticle(0.69f, 0.52f, 0.88f, 1.6f, false, 5.8f),
)

/**
 * Epic, atmospheric first-launch Welcome screen (shown once via SettingsDataStore).
 * Keeps the official unmodified AK STUDIO CREATORS logo while adding animated aurora glow,
 * subtle cyber grid, floating luminous sparks, orbital energy rings, custom Orbitron +
 * Plus Jakarta Sans typography, animated neon card border, and shimmering CTA button.
 */
@Composable
fun AkWelcomeScreen(
    onEnterStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showKicker by remember { mutableStateOf(false) }
    var showLogo by remember { mutableStateOf(false) }
    var showChips by remember { mutableStateOf(false) }
    var showCard by remember { mutableStateOf(false) }
    var showCta by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        showKicker = true
        delay(90L)
        showLogo = true
        delay(150L)
        showChips = true
        delay(110L)
        showCard = true
        delay(130L)
        showCta = true
    }

    val infiniteTransition = rememberInfiniteTransition(label = "welcome_ambient")

    val particleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "welcome_particles",
    )

    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "welcome_aura",
    )

    val borderPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "welcome_border_phase",
    )

    val sheenProgress by infiniteTransition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "welcome_cta_sheen",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentAlignment = Alignment.Center,
    ) {
        // Animated cinematic background canvas: dual aurora orbs + subtle cyber grid + rising sparks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-center neon violet breathing aurora behind official AK logo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        StudioViolet.copy(alpha = 0.28f + 0.14f * auraPulse),
                        Color(0xFF4C1D95).copy(alpha = 0.14f + 0.08f * auraPulse),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.5f, h * (0.21f + 0.02f * auraPulse)),
                    radius = w * (0.78f + 0.12f * auraPulse),
                ),
                radius = w * (0.78f + 0.12f * auraPulse),
                center = Offset(w * 0.5f, h * (0.21f + 0.02f * auraPulse)),
            )

            // Secondary bottom-right electric cyan subtle rim glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        StudioCyan.copy(alpha = 0.13f + 0.06f * (1f - auraPulse)),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.85f, h * 0.78f),
                    radius = w * 0.62f,
                ),
                radius = w * 0.62f,
                center = Offset(w * 0.85f, h * 0.78f),
            )

            // Secondary bottom-left deep magenta-violet glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFC026D3).copy(alpha = 0.11f + 0.06f * auraPulse),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.12f, h * 0.68f),
                    radius = w * 0.55f,
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.12f, h * 0.68f),
            )

            // Subtle futuristic studio grid lines fading out softly
            val step = 38.dp.toPx()
            val gridAlpha = 0.045f + 0.015f * auraPulse
            var gx = step
            while (gx < w) {
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            StudioVioletLight.copy(alpha = gridAlpha),
                            Color.Transparent,
                        ),
                    ),
                    start = Offset(gx, 0f),
                    end = Offset(gx, h),
                    strokeWidth = 1f,
                )
                gx += step
            }
            var gy = step
            while (gy < h) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            StudioViolet.copy(alpha = gridAlpha),
                            Color.Transparent,
                        ),
                    ),
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 1f,
                )
                gy += step
            }

            // Concentric orbital rings framing the logo stage
            val ringCenter = Offset(w * 0.5f, h * 0.21f)
            val baseR = (w.coerceAtMost(h) * 0.31f)
            drawCircle(
                color = StudioViolet.copy(alpha = 0.16f + 0.10f * auraPulse),
                radius = baseR + 10.dp.toPx() * auraPulse,
                center = ringCenter,
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawCircle(
                color = StudioCyan.copy(alpha = 0.10f + 0.06f * (1f - auraPulse)),
                radius = baseR * 1.28f,
                center = ringCenter,
                style = Stroke(width = 0.9.dp.toPx()),
            )

            // Floating luminous sparks drifting gently upward
            welcomeParticles.forEach { p ->
                val yNorm = (p.yOffset - particleProgress * p.speed + 2f) % 1f
                val twinkle = (sin(borderPhase * 1.5f + p.phase) * 0.5f + 0.5f)
                val alpha = (0.18f + 0.62f * twinkle) * sin(yNorm * PI).toFloat().coerceIn(0f, 1f)
                val px = p.xFraction * w + sin(borderPhase + p.phase) * 8.dp.toPx()
                val py = yNorm * h
                val sparkColor = if (p.isCyan) StudioCyan else Color(0xFFD8B4FE)
                drawCircle(
                    color = sparkColor.copy(alpha = alpha * 0.35f),
                    radius = p.radiusDp.dp.toPx() * 2.6f,
                    center = Offset(px, py),
                )
                drawCircle(
                    color = Color.White.copy(alpha = alpha * 0.85f),
                    radius = p.radiusDp.dp.toPx() * 0.85f,
                    center = Offset(px, py),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // 1. Live futuristic kicker badge
            AnimatedVisibility(
                visible = showKicker,
                enter = fadeIn(tween(340)) + slideInVertically(tween(340)) { -it / 2 },
            ) {
                Surface(
                    shape = CircleShape,
                    color = StudioViolet.copy(alpha = 0.16f),
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                StudioVioletLight.copy(alpha = 0.65f),
                                StudioCyan.copy(alpha = 0.50f),
                            ),
                        ),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (auraPulse > 0.5f) StudioCyan else Color(0xFFE879F9),
                                ),
                        )
                        Text(
                            text = stringResource(R.string.welcome_kicker_badge),
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                letterSpacing = 1.4.sp,
                            ),
                            color = Color(0xFFE9D5FF),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 2. Official unmodified AK STUDIO CREATORS logo framed with luminous aura
            AnimatedVisibility(
                visible = showLogo,
                enter = fadeIn(tween(480, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.88f, animationSpec = tween(520, easing = FastOutSlowInEasing)),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(96.dp)
                                .graphicsLayer {
                                    alpha = 0.45f + 0.35f * auraPulse
                                    scaleX = 1.0f + 0.08f * auraPulse
                                    scaleY = 1.0f + 0.10f * auraPulse
                                }
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            StudioViolet.copy(alpha = 0.55f),
                                            Color(0xFFA855F7).copy(alpha = 0.18f),
                                            Color.Transparent,
                                        ),
                                    ),
                                ),
                        )
                        AkBrandLogo(
                            variant = AkLogoVariant.FULL_WORDMARK,
                            isProcessing = true,
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .height(96.dp),
                        )
                    }

                    // Epic Orbitron metallic gradient headline
                    Text(
                        text = stringResource(R.string.welcome_title),
                        style = TextStyle(
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            lineHeight = 26.sp,
                            letterSpacing = 1.1.sp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFFF8FAFC),
                                    Color(0xFFD8B4FE),
                                    Color(0xFF67E8F9),
                                    Color(0xFFF8FAFC),
                                ),
                            ),
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 3. Three sleek capability badges to give visual richness and balance
            AnimatedVisibility(
                visible = showChips,
                enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 3 },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WelcomeFeatureChip(
                        icon = Icons.Rounded.Mic,
                        label = stringResource(R.string.welcome_chip_voice),
                        accent = StudioVioletLight,
                        modifier = Modifier.weight(1f),
                    )
                    WelcomeFeatureChip(
                        icon = Icons.Rounded.AutoAwesome,
                        label = stringResource(R.string.welcome_chip_scripts),
                        accent = Color(0xFFFF965B),
                        modifier = Modifier.weight(1f),
                    )
                    WelcomeFeatureChip(
                        icon = Icons.Rounded.Subtitles,
                        label = stringResource(R.string.welcome_chip_subs),
                        accent = StudioCyan,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 4. Glassmorphic message card with animated rotating neon border
            val animatedBorderBrush = Brush.linearGradient(
                colors = listOf(
                    StudioViolet,
                    Color(0xFFE879F9).copy(alpha = 0.85f),
                    StudioCyan.copy(alpha = 0.78f),
                    StudioVioletLight.copy(alpha = 0.55f),
                ),
                start = Offset(cos(borderPhase) * 260f + 260f, sin(borderPhase) * 160f + 80f),
                end = Offset(cos(borderPhase + PI.toFloat()) * 260f + 260f, sin(borderPhase + PI.toFloat()) * 160f + 260f),
            )

            AnimatedVisibility(
                visible = showCard,
                enter = fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it / 6 },
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = GraphiteSurface.copy(alpha = 0.82f),
                    border = BorderStroke(1.4.dp, animatedBorderBrush),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF1B1035).copy(alpha = 0.65f),
                                        ObsidianBackground.copy(alpha = 0.88f),
                                    ),
                                ),
                            )
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.welcome_thanks),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                lineHeight = 21.sp,
                                letterSpacing = 0.2.sp,
                            ),
                            color = Color(0xFFE9D5FF),
                            textAlign = TextAlign.Center,
                        )

                        // Glowing hairline accent bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            StudioVioletLight,
                                            StudioCyan,
                                            Color.Transparent,
                                        ),
                                    ),
                                ),
                        )

                        Text(
                            text = stringResource(R.string.welcome_body_dev),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                            ),
                            color = Color.White.copy(alpha = 0.90f),
                            textAlign = TextAlign.Center,
                        )

                        Text(
                            text = stringResource(R.string.welcome_body_feedback),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                            ),
                            color = Color.White.copy(alpha = 0.82f),
                            textAlign = TextAlign.Center,
                        )

                        // Highlighted interactive official TikTok pill (48.dp touch target)
                        Surface(
                            onClick = { openOfficialTikTok(context) },
                            shape = CircleShape,
                            color = Color(0xFF1D1238),
                            border = BorderStroke(
                                width = 1.2.dp,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFE879F9).copy(alpha = 0.85f),
                                        StudioCyan.copy(alpha = 0.85f),
                                    ),
                                ),
                            ),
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
                                    tint = StudioCyan,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.welcome_tiktok_label),
                                    style = TextStyle(
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        letterSpacing = 0.3.sp,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.welcome_body_opinion),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                letterSpacing = 0.2.sp,
                            ),
                            color = StudioCyan,
                            textAlign = TextAlign.Center,
                        )

                        Text(
                            text = stringResource(R.string.welcome_body_patience),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        Text(
                            text = stringResource(R.string.welcome_closing),
                            style = TextStyle(
                                fontFamily = OrbitronFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                letterSpacing = 0.6.sp,
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // 5. Epic shimmering Orbitron CTA button
            AnimatedVisibility(
                visible = showCta,
                enter = fadeIn(tween(380, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(380, easing = FastOutSlowInEasing)) { it / 2 },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFFA855F7),
                                    StudioViolet,
                                    Color(0xFF4F46E5),
                                    Color(0xFF0891B2),
                                ),
                            ),
                        )
                        .border(
                            width = 1.2.dp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFFF5D0FE).copy(alpha = 0.75f),
                                    StudioCyan.copy(alpha = 0.75f),
                                ),
                            ),
                            shape = RoundedCornerShape(18.dp),
                        )
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val bandW = size.width * 0.30f
                            val startX = sheenProgress * size.width - bandW * 0.5f
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.28f),
                                        Color.Transparent,
                                    ),
                                    start = Offset(startX, 0f),
                                    end = Offset(startX + bandW, size.height),
                                ),
                                blendMode = BlendMode.SrcAtop,
                            )
                        }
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
                                fontSize = 14.sp,
                                letterSpacing = 1.2.sp,
                            ),
                            color = Color.White,
                            maxLines = 1,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun WelcomeFeatureChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = GraphiteSurface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.2.sp,
                ),
                color = Color.White.copy(alpha = 0.90f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
