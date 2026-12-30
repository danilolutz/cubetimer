package com.danilolutz.cubetimer.timer

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.danilolutz.cubetimer.domain.timer.*
import com.danilolutz.cubetimer.feature.timer.*
import org.junit.Assert.*
import org.junit.Test

class RadialPresentationTest {
    @Test fun holdColorsOverrideInspectionWarningsAndSolveUsesNeutral() {
        val inspecting = TimerState.Inspecting(0)
        assertEquals(RadialTone.Neutral, attemptRadialTone(inspecting, 7_999, null, 7_999))
        assertEquals(RadialTone.Yellow, attemptRadialTone(inspecting, 8_000, null, 8_000))
        assertEquals(RadialTone.Red, attemptRadialTone(inspecting, 12_000, null, 12_000))
        val hold = HoldPreparation(8_000)
        assertEquals(RadialTone.Red, attemptRadialTone(inspecting, 8_000, hold, 8_499))
        assertEquals(RadialTone.Green, attemptRadialTone(inspecting, 8_000, hold, 8_500))
        assertEquals(RadialTone.Neutral, attemptRadialTone(TimerState.Running(0), 20_000, hold, 20_000))
    }

    @Test fun coloredTextHasAtLeastFourPointFiveContrastThroughoutRadial() {
        for (background in listOf(Color(0xFFE8E8EE), Color(0xFF1C1B1F))) {
            for (tone in listOf(RadialTone.Yellow, RadialTone.Red, RadialTone.Green)) {
                val palette = radialPalette(tone, background, Color(0xFF6650A4), Color.Black)
                for (surface in listOf(palette.center, palette.middle, background)) {
                    val first = palette.foreground.luminance() + 0.05f
                    val second = surface.luminance() + 0.05f
                    assertTrue("Contrast for $tone", maxOf(first, second) / minOf(first, second) >= 4.5f)
                }
            }
        }
    }
}
