package com.danilolutz.cubetimer

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.danilolutz.cubetimer.domain.solve.SolveMode
import com.danilolutz.cubetimer.domain.timer.TimerState
import com.danilolutz.cubetimer.feature.timer.TimerScreen
import com.danilolutz.cubetimer.ui.theme.CubeTimerTheme
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class TimerFeedbackTest {
    @get:Rule val compose = createComposeRule()
    @Test fun heldTimerIsCircularInLightTheme() = verifyHeldFeedback(false)
    @Test fun heldTimerIsCircularInDarkTheme() = verifyHeldFeedback(true)
    @Test fun selectedSegmentsMeetWithStraightEdgesInLightTheme() = verifySegments(false)
    @Test fun selectedSegmentsMeetWithStraightEdgesInDarkTheme() = verifySegments(true)

    @Test fun heldModeFeedbackStaysInsideLightPill() = verifyHeldSegments(false)
    @Test fun heldModeFeedbackStaysInsideDarkPill() = verifyHeldSegments(true)

    private fun verifyHeldSegments(dark: Boolean) {
        val selection = content(dark)
        val selector = compose.onNodeWithTag("mode-selector")
        for (mode in SolveMode.entries) {
            val previous = if (mode == SolveMode.Training) SolveMode.Official else SolveMode.Training
            compose.runOnIdle { selection.value = previous }
            android.os.SystemClock.sleep(350)
            val before = pixels(selector)
            compose.mainClock.autoAdvance = false
            val target = compose.onNodeWithText(mode.label)
            target.performTouchInput { down(center) }
            compose.mainClock.advanceTimeBy(1_000)
            val held = pixels(selector)
            assertEquals("Holding must not change the selected mode", previous, selection.value)
            val top = held.height / 6
            for (y in listOf(2, top - 2, held.height - top + 2, held.height - 3)) {
                for (x in 0 until held.width) {
                    assertEquals("Feedback must remain within the 32 dp painted pill", before.getPixel(x, y), held.getPixel(x, y))
                }
            }
            val otherHalf = held.width / 2 + if (mode == SolveMode.Training) 3 else -3
            assertEquals("Feedback must not cross the straight central junction",
                before.getPixel(otherHalf, top + 3), held.getPixel(otherHalf, top + 3))
            val outerX = if (mode == SolveMode.Training) 2 else held.width - 3
            assertEquals("Feedback must respect the rounded outside corner",
                before.getPixel(outerX, top + 2), held.getPixel(outerX, top + 2))
            val insideX = if (mode == SolveMode.Training) held.width / 4 else held.width * 3 / 4
            assertNotEquals("Feedback must remain visible inside the pressed segment",
                before.getPixel(insideX, top + 3), held.getPixel(insideX, top + 3))
            save("selector-held-" + mode.name + "-" + if (dark) "dark" else "light", held)
            target.performTouchInput { up() }
            compose.mainClock.advanceTimeBy(1_000)
            compose.mainClock.autoAdvance = true
            compose.waitForIdle()
            assertEquals(mode, selection.value)
            compose.runOnIdle { selection.value = previous }
            target.performTouchInput { click(Offset(center.x, 1f)) }
            compose.waitForIdle()
            assertEquals("The full 48 dp touch target must remain available", mode, selection.value)
            compose.mainClock.advanceTimeBy(1_000)
        }
    }

    private fun content(dark: Boolean, onTap: () -> Unit = {}): MutableState<SolveMode> {
        val mode = mutableStateOf(SolveMode.Training)
        compose.setContent {
            CubeTimerTheme(darkTheme = dark, dynamicColor = false) {
                Surface(Modifier.width(320.dp).height(720.dp), color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground) {
                    TimerScreen("R U R' U' F2 D2 L B2 R2 U F D' R2 U2 F2 L2 B' U2 L2 F'",
                        0, TimerState.Ready, true, onTap, mode = mode.value, onModeChanged = { mode.value = it })
                }
            }
        }
        return mode
    }

    private fun verifyHeldFeedback(dark: Boolean) {
        var taps = 0
        content(dark) { taps++ }
        val timer = compose.onNodeWithTag("timer-area")
        val before = pixels(timer)
        compose.mainClock.autoAdvance = false
        timer.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(1_000)
        val held = pixels(timer)
        assertEquals("Holding must not start the timer", 0, taps)
        for ((x, y) in listOf(2 to 2, held.width - 3 to 2,
            2 to held.height - 3, held.width - 3 to held.height - 3)) {
            assertEquals("Feedback must not paint rectangular corners", before.getPixel(x, y), held.getPixel(x, y))
        }
        assertNotEquals("Feedback must be visible inside the circular area",
            before.getPixel(held.width / 2, held.height / 4), held.getPixel(held.width / 2, held.height / 4))
        save("timer-held-" + if (dark) "dark" else "light", compose.onRoot().captureToImage().asAndroidBitmap())
        timer.performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals("Release must start exactly once", 1, taps)
        timer.performTouchInput { click(Offset(2f, 2f)) }
        compose.waitForIdle()
        assertEquals("The rectangular hit target must retain its corners", 2, taps)
    }

    private fun verifySegments(dark: Boolean) {
        val selection = content(dark)
        val selector = compose.onNodeWithTag("mode-selector")
        for (mode in SolveMode.entries) {
            compose.runOnIdle { selection.value = mode }
            val bitmap = pixels(selector)
            val y = bitmap.height * 11 / 48
            val referenceX = bitmap.width * if (mode == SolveMode.Training) 1 / 4f else 3 / 4f
            val boundaryX = bitmap.width / 2 + if (mode == SolveMode.Training) -3 else 3
            assertEquals("Selected color must reach a straight central edge",
                bitmap.getPixel(referenceX.toInt(), y), bitmap.getPixel(boundaryX, y))
            save("selector-straight-" + mode.name + "-" + if (dark) "dark" else "light", bitmap)
        }
    }

    private fun pixels(node: SemanticsNodeInteraction): Bitmap =
        node.captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)

    private fun save(name: String, bitmap: Bitmap) {
        val output = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir("training-qa"), name + ".png")
        output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
