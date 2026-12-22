package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.LocalAntiLagMode
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVioletLight

/**
 * Official AK STUDIO CREATORS brand asset variants extracted directly from the reference artwork.
 * Aspect ratios match the exact source pixel dimensions to guarantee zero stretching or distortion.
 */
enum class AkLogoVariant(
    val drawableRes: Int,
    val intrinsicAspectRatio: Float,
) {
    MONOGRAM(
        drawableRes = R.drawable.ak_logo_mark,
        intrinsicAspectRatio = 888f / 379f,
    ),
    FULL_WORDMARK(
        drawableRes = R.drawable.ak_studio_creators_logo,
        intrinsicAspectRatio = 1440f / 484f,
    ),
}

private val NeonPurpleGlow = Color(0xFFB54DFF)
private val NeonVioletCore = Color(0xFFE0B0FF)

/**
 * Reusable official AK brand logo.
 *
 * When [isProcessing] is true, displays:
 *  - A soft luminous neon-purple pulse halo strictly behind the logo.
 *  - A smooth slanted violet/silver shimmer sweeping across the exact letter silhouette
 *    using offscreen compositing + BlendMode.SrcAtop (never overflowing onto the background).
 *
 * When [isProcessing] becomes false, transitions smoothly back to idle and disposes the
 * infinite animation so GPU/CPU work stops cleanly.
 */
@Composable
fun AkBrandLogo(
    variant: AkLogoVariant,
    modifier: Modifier = Modifier,
    isProcessing: Boolean = false,
    contentDescription: String? = stringResource(R.string.app_name),
) {
    val antiLag = LocalAntiLagMode.current
    val effectiveProcessing = isProcessing && !antiLag
    val activeFactor by animateFloatAsState(
        targetValue = if (effectiveProcessing) 1f else 0f,
        animationSpec = tween(durationMillis = if (antiLag) 0 else 360, easing = FastOutSlowInEasing),
        label = "ak_logo_active_factor",
    )

    Box(
        modifier = modifier.aspectRatio(variant.intrinsicAspectRatio),
        contentAlignment = Alignment.Center,
    ) {
        if (!antiLag && (effectiveProcessing || activeFactor > 0.01f)) {
            AnimatedAkLogoLayer(
                variant = variant,
                activeFactor = activeFactor,
                contentDescription = contentDescription,
            )
        } else {
            Image(
                painter = painterResource(variant.drawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun AnimatedAkLogoLayer(
    variant: AkLogoVariant,
    activeFactor: Float,
    contentDescription: String?,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ak_logo_ai_transition")

    val sweepProgress by infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1550, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ak_purple_sweep",
    )

    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.68f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ak_purple_pulse",
    )

    val effectivePulse = pulseAlpha * activeFactor

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        // Soft neon-purple ambient pulse aura behind the letters (no harsh rectangular edges)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = effectivePulse }
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            NeonPurpleGlow.copy(alpha = 0.58f),
                            StudioViolet.copy(alpha = 0.24f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        // Exact logo with slanted neon-purple shimmer strictly masked to the letter alpha
        Image(
            painter = painterResource(variant.drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    val scaleBoost = 1f + (effectivePulse * 0.032f)
                    scaleX = scaleBoost
                    scaleY = scaleBoost
                }
                .drawWithContent {
                    drawContent()
                    if (activeFactor > 0.01f) {
                        val bandWidth = size.width * 0.36f
                        val startX = sweepProgress * size.width - bandWidth * 0.5f
                        val sweepBrush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                NeonPurpleGlow.copy(alpha = 0.55f * activeFactor),
                                NeonVioletCore.copy(alpha = 0.85f * activeFactor),
                                StudioViolet.copy(alpha = 0.45f * activeFactor),
                                Color.Transparent,
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(startX + bandWidth, size.height * 0.65f),
                        )
                        drawRect(
                            brush = sweepBrush,
                            blendMode = BlendMode.SrcAtop,
                        )
                    }
                },
        )
    }
}

/**
 * Compact horizontal processing banner displaying the animated AK monogram whenever AI
 * generation, voice synthesis, transcription, or audio processing is active.
 */
@Composable
fun AkProcessingBanner(
    visible: Boolean,
    label: String,
    modifier: Modifier = Modifier,
    logoHeight: Dp = 26.dp,
) {
    val antiLag = LocalAntiLagMode.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(if (antiLag) 0 else 240)),
        exit = fadeOut(tween(if (antiLag) 0 else 300)),
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GraphiteSurface,
            border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                StudioViolet.copy(alpha = 0.20f),
                                NeonPurpleGlow.copy(alpha = 0.06f),
                            ),
                        ),
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AkBrandLogo(
                    variant = AkLogoVariant.MONOGRAM,
                    isProcessing = visible,
                    contentDescription = null,
                    modifier = Modifier.height(logoHeight),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = StudioVioletLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
