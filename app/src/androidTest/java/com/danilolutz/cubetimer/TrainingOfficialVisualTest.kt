package com.danilolutz.cubetimer

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.danilolutz.cubetimer.domain.solve.*
import com.danilolutz.cubetimer.domain.timer.TimerState
import com.danilolutz.cubetimer.feature.timer.TimerScreen
import com.danilolutz.cubetimer.feature.timer.ModeInfoSheet
import com.danilolutz.cubetimer.ui.theme.CubeTimerTheme
import java.io.File
import org.junit.Rule
import org.junit.Test

class TrainingOfficialVisualTest {
    @get:Rule val compose = createComposeRule()
    @Test fun lightPreparationFitsAndExportsScreenshot() = render(false, 1f, "expanded-selector-light-result", true)
    @Test fun lightBeforeSolve() = render(false, 1f, "expanded-selector-light-ready", false)
    @Test fun darkBeforeSolveWithLargeFont() = render(true, 1.5f, "expanded-selector-dark-ready", false)
    @Test fun compactDarkWithLargeFontRemainsScrollable() = render(true, 1.5f, "expanded-selector-dark-result", true)

    @Test fun tallLightTimerFillsRemainingHeight() = render(false, 1f, "expanded-tall-light", true, 720, true)
    @Test fun tallDarkTimerFadesAtEveryEdge() = render(true, 1f, "expanded-tall-dark", false, 720, true)

    @Test fun lightModeHelpKeepsSectionsReadable() = renderHelp(false, 1f, "mode-help-light")
    @Test fun darkModeHelpWithLargeFontRemainsScrollable() = renderHelp(true, 1.5f, "mode-help-dark-large")

    private fun renderHelp(dark: Boolean, fontScale: Float, name: String) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                CubeTimerTheme(darkTheme = dark, dynamicColor = false) {
                    ModeInfoSheet(onDismiss = {})
                }
            }
        }
        compose.onNodeWithText("Training / Official").assertDoesNotExist()
        compose.onNodeWithText("Training").assertIsDisplayed()
        capture(name + "-top", sheet = true)
        compose.onNodeWithText("Official").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Close").performScrollTo().assertIsDisplayed()
        capture(name + "-bottom", sheet = true)
    }

    private fun render(dark: Boolean, fontScale: Float, name: String, completed: Boolean, height: Int = 600, checkFill: Boolean = false) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                CubeTimerTheme(darkTheme = dark, dynamicColor = false) {
                    Surface(Modifier.width(320.dp).height(height.dp), color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground) {
                        TimerScreen("R U R' U' F2 D2 L B2 R2 U F D' R2 U2 F2 L2 B' U2 L2 F'",
                            if (completed) 12_340 else 0, if (completed) TimerState.Stopped(12_340) else TimerState.Ready, true, {},
                            lastSolve = if (!completed) null else Solve(12_340, "U", 1, mode = SolveMode.Official,
                                automaticPenalty = InspectionPenalty.PlusTwo, manualPlusTwos = 1))
                    }
                }
            }
        }
        compose.onNodeWithText("Edit").assertDoesNotExist()
        compose.onNodeWithText("OK").assertDoesNotExist()
        compose.onNodeWithText("+2").assertDoesNotExist()
        val selector = compose.onNodeWithTag("mode-selector").fetchSemanticsNode().boundsInRoot
        val help = compose.onNodeWithContentDescription("About timer modes").fetchSemanticsNode().boundsInRoot
        assertTrue(help.left >= selector.right)
        val training = compose.onNodeWithText("Training").fetchSemanticsNode().boundsInRoot
        val official = compose.onNodeWithText("Official").fetchSemanticsNode().boundsInRoot
        assertEquals(training.width, official.width, 1f)
        if (checkFill) {
            val screen = compose.onNodeWithTag("timer-screen").fetchSemanticsNode().boundsInRoot
            val timer = compose.onNodeWithTag("timer-area").fetchSemanticsNode().boundsInRoot
            assertEquals(screen.bottom, timer.bottom, 1f)
            assertTrue(timer.height > screen.height * 0.4f)
            val bitmap = compose.onNodeWithTag("timer-area").captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
            val reference = bitmap.getPixel(0, 0)
            for ((x, y) in listOf(bitmap.width / 2 to 0, 0 to bitmap.height / 2,
                bitmap.width - 1 to bitmap.height / 2, bitmap.width / 2 to bitmap.height - 1)) {
                val pixel = bitmap.getPixel(x, y)
                for (shift in listOf(0, 8, 16)) {
                    assertTrue(kotlin.math.abs(((reference shr shift) and 255) - ((pixel shr shift) and 255)) <= 3)
                }
            }
        }
        capture(name + "-top")
        compose.onNodeWithText("Tap to start").performScrollTo().assertIsDisplayed()
        capture(name + "-timer")
    }

    private fun capture(name: String, sheet: Boolean = false) {
        val output = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir("training-qa"), name + ".png")
        val bitmap = if (sheet) {
            compose.waitForIdle()
            android.os.SystemClock.sleep(200)
            InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        } else compose.onRoot().captureToImage().asAndroidBitmap()
        output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
