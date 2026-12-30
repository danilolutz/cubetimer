package com.danilolutz.cubetimer.feature.timer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

enum class RadialTone { Neutral, Yellow, Red, Green }

data class RadialPalette(val center: Color, val middle: Color, val foreground: Color)

fun radialPalette(tone: RadialTone, background: Color, primary: Color, foreground: Color): RadialPalette =
    if (background.luminance() < 0.5f) darkPalette(tone, background, foreground)
    else lightPalette(tone, background, primary, foreground)

private fun lightPalette(tone: RadialTone, background: Color, primary: Color, foreground: Color): RadialPalette = when (tone) {
    RadialTone.Neutral -> RadialPalette(primary.copy(alpha = 0.30f), primary.copy(alpha = 0.14f), foreground)
    RadialTone.Yellow -> accentPalette(Color(0xFFF3E8BF), Color(0xFF665000), background)
    RadialTone.Red -> accentPalette(Color(0xFFF3DADA), Color(0xFF8F1D22), background)
    RadialTone.Green -> accentPalette(Color(0xFFD8EBDD), Color(0xFF145B2B), background)
}

private fun darkPalette(tone: RadialTone, background: Color, foreground: Color): RadialPalette = when (tone) {
    RadialTone.Neutral -> RadialPalette(Color(0xFF393448), Color(0xFF292632), foreground)
    RadialTone.Yellow -> accentPalette(Color(0xFF342F1C), Color(0xFFF7D774), background)
    RadialTone.Red -> accentPalette(Color(0xFF3B2428), Color(0xFFFFB4AB), background)
    RadialTone.Green -> accentPalette(Color(0xFF1E3529), Color(0xFFA5D6AD), background)
}

private fun accentPalette(center: Color, foreground: Color, background: Color): RadialPalette =
    RadialPalette(center, lerp(center, background, 0.6f), foreground)

@Composable
fun TimerRadial(modifier: Modifier = Modifier, tone: RadialTone = RadialTone.Neutral, circular: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val palette = radialPalette(tone, colors.background, colors.primary, colors.onSurface)
    CompositionLocalProvider(LocalContentColor provides palette.foreground) {
        Box(modifier.drawBehind {
            drawRect(colors.background)
            val diameter = minOf(size.width, size.height)
            if (diameter > 0f) {
                val center = Offset(size.width / 2, size.height / 2)
                val horizontalScale = if (circular) 1f else size.width / diameter
                val verticalScale = if (circular) 1f else size.height / diameter
                scale(horizontalScale, verticalScale, pivot = center) {
                    drawCircle(Brush.radialGradient(listOf(palette.center, palette.middle, colors.background), center, diameter / 2),
                        radius = diameter / 2, center = center)
                }
            }
        }, contentAlignment = Alignment.Center, content = content)
    }
}
