package com.vidsave.downloader.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vidsave.downloader.ui.theme.LocalGlassPalette

/**
 * Ambient Glassmorphism canvas with slow-drifting metallic chrome orbs behind frosted UI cards.
 */
@Composable
fun GlassBackgroundCanvas(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val transition = rememberInfiniteTransition(label = "glass_ambient")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasBackground)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-right metallic chrome orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orbHighlight, palette.orbPrimary, Color.Transparent),
                    center = Offset(w * (0.86f - drift * 0.06f), h * (0.14f + drift * 0.04f)),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(w * (0.86f - drift * 0.06f), h * (0.14f + drift * 0.04f))
            )

            // Bottom-left frosted metallic orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orbPrimary, palette.orbSecondary, Color.Transparent),
                    center = Offset(w * (0.16f + drift * 0.08f), h * (0.78f - drift * 0.05f)),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(w * (0.16f + drift * 0.08f), h * (0.78f - drift * 0.05f))
            )

            // Subtle mid-right accent sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orbHighlight, Color.Transparent),
                    center = Offset(w * 0.92f, h * (0.55f + drift * 0.03f)),
                    radius = w * 0.28f
                ),
                radius = w * 0.28f,
                center = Offset(w * 0.92f, h * (0.55f + drift * 0.03f))
            )
        }
        content()
    }
}

/**
 * Frosted glass container with a diagonal translucent hairline border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val fill = if (elevated) palette.glassSurfaceElevated else palette.glassSurface
    val borderBrush = Brush.linearGradient(
        colors = listOf(palette.glassBorderStart, palette.glassBorderEnd)
    )

    val cardModifier = modifier
        .clip(shape)
        .background(fill, shape)
        .border(BorderStroke(1.dp, borderBrush), shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(contentPadding)

    Box(modifier = cardModifier, content = content)
}

/**
 * Crisp outlined badge styled after the "4K" / "PSD" badges in the glassmorphism reference.
 */
@Composable
fun GlassBadge(
    text: String,
    modifier: Modifier = Modifier,
    accentColor: Color? = null
) {
    val palette = LocalGlassPalette.current
    val textColor = accentColor ?: palette.textPrimary
    val borderColor = accentColor?.copy(alpha = 0.55f) ?: palette.glassBorderStart

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = (accentColor ?: palette.textPrimary).copy(alpha = 0.08f),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

/**
 * Minimalist glass chip for filter/sort/quality selection.
 */
@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingText: String? = null
) {
    val palette = LocalGlassPalette.current
    val shape = RoundedCornerShape(12.dp)
    val bg = if (selected) palette.accent else palette.glassSurface
    val fg = if (selected) palette.accentOn else palette.textPrimary
    val border = if (selected) palette.accent else palette.glassBorderStart

    Row(
        modifier = modifier
            .clip(shape)
            .background(bg, shape)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg
        )
        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodySmall,
                color = fg.copy(alpha = 0.72f)
            )
        }
    }
}
