package com.danilolutz.cubetimer

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.material3.MaterialTheme
import org.junit.Assert.assertTrue
import com.danilolutz.cubetimer.feature.timer.radialPalette
import com.danilolutz.cubetimer.feature.timer.attemptRadialTone
import com.danilolutz.cubetimer.ui.format.formatTime
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.danilolutz.cubetimer.domain.timer.*
import com.danilolutz.cubetimer.feature.timer.AttemptScreen
import com.danilolutz.cubetimer.ui.theme.CubeTimerTheme
import java.io.File
import org.junit.Rule
import org.junit.Test

class AttemptRadialVisualTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @Test fun exclusiveTimerColorsInLightTheme() = captureStates(false)
    @Test fun exclusiveTimerColorsInDarkTheme() = captureStates(true)

    private data class Preview(val name: String, val state: TimerState, val elapsed: Long, val hold: HoldPreparation? = null, val now: Long = elapsed, val height: Int = 700)

    private fun captureStates(dark: Boolean) {
        val previews = listOf(
            Preview("solve-neutral", TimerState.Running(0), 12_340),
            Preview("inspection-neutral", TimerState.Inspecting(0), 7_999),
            Preview("inspection-yellow", TimerState.Inspecting(0), 8_000),
            Preview("inspection-red", TimerState.Inspecting(0), 12_000),
            Preview("hold-red", TimerState.Inspecting(0), 8_000, HoldPreparation(8_000), 8_499),
            Preview("hold-green", TimerState.Inspecting(0), 8_000, HoldPreparation(8_000), 8_500),
            Preview("inspection-penalty", TimerState.Inspecting(0), 15_000),
            Preview("penalty-hold-green", TimerState.Inspecting(0), 16_000, HoldPreparation(15_000), 16_000),
            Preview("landscape-neutral", TimerState.Running(0), 12_340, height = 240),
        )
        val selected = mutableStateOf(previews.first())
        var expectedForeground = Color.Unspecified
        compose.setContent {
            CubeTimerTheme(darkTheme = dark, dynamicColor = false) {
                val preview = selected.value
                val colors = MaterialTheme.colorScheme
                val tone = attemptRadialTone(preview.state, preview.elapsed, preview.hold, preview.now)
                SideEffect { expectedForeground = radialPalette(tone, colors.background, colors.primary, colors.onSurface).foreground }
                Box(Modifier.width(320.dp).height(preview.height.dp)) {
                    AttemptScreen(preview.state, preview.elapsed, preview.now, preview.hold, {}, {}, {}, {})
                }
            }
        }
        for (preview in previews) {
            compose.runOnIdle { selected.value = preview }
            compose.waitForIdle()
            android.os.SystemClock.sleep(250)
            compose.onNodeWithContentDescription("Attempt timer").assertExists()
            if (preview.name == "hold-green") compose.onNodeWithText("Release to start").assertExists()
            if (preview.elapsed >= 15_000) compose.onNodeWithText("Inspection penalty").assertExists()
            val value = if (preview.state is TimerState.Inspecting && preview.elapsed >= 15_000) "+2"
                else formatTime(if (preview.state is TimerState.Inspecting) InspectionRules.remainingMillis(preview.elapsed) else preview.elapsed)
            val digits = compose.onNodeWithText(value, useUnmergedTree = true).captureToImage()
                .asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
            assertTrue("Rendered text must retain the accessible palette color for " + preview.name + " expected=" + expectedForeground.toArgb(),
                containsForeground(digits, expectedForeground.toArgb()))
            val output = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir("training-qa"),
                "exclusive-" + preview.name + "-" + (if (dark) "dark" else "light") + ".png")
            val radial = compose.onNodeWithContentDescription("Attempt timer").captureToImage()
                .asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
            assertCircularGradient(radial)
            output.outputStream().use {
                radial.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }
    private fun assertCircularGradient(bitmap: Bitmap) {
        val centerX = bitmap.width / 2
        val centerY = bitmap.height / 2
        val distance = (minOf(bitmap.width, bitmap.height) * 0.45f).toInt()
        val horizontal = bitmap.getPixel(centerX + distance, centerY)
        val vertical = bitmap.getPixel(centerX, centerY - distance)
        for (shift in listOf(0, 8, 16)) {
            val difference = kotlin.math.abs(((horizontal shr shift) and 255) - ((vertical shr shift) and 255))
            assertTrue("Radial must have equal colors at equal distances on both axes", difference <= 3)
        }
    }

    private fun containsForeground(bitmap: Bitmap, expected: Int): Boolean {
        for (y in 0 until bitmap.height step 2) {
            for (x in 0 until bitmap.width step 2) {
                val pixel = bitmap.getPixel(x, y)
                val difference = listOf(0, 8, 16).sumOf { shift ->
                    kotlin.math.abs(((pixel shr shift) and 255) - ((expected shr shift) and 255))
                }
                if (difference <= 6) return true
            }
        }
        return false
    }

}
