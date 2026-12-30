package com.danilolutz.cubetimer

import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.danilolutz.cubetimer.domain.solve.*
import com.danilolutz.cubetimer.feature.share.*
import com.danilolutz.cubetimer.ui.theme.CubeTimerTheme
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SolveDetailSheetTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var saved: MutableState<Solve>
    private val visible = mutableStateOf(true)
    private var shared: Bitmap? = null
    private var surface = 0
    private val dnfSwitch = hasText("DNF") and isToggleable()

    private fun open(solve: Solve, dark: Boolean = false) {
        saved = mutableStateOf(solve)
        compose.setContent {
            var sharing by remember { mutableStateOf(false) }
            CubeTimerTheme(darkTheme = dark, dynamicColor = false) {
                val sheetSurface = MaterialTheme.colorScheme.surfaceContainerLow
                SideEffect { surface = sheetSurface.toArgb() }
                if (visible.value) SolveDetailSheet(saved.value, object : SolveImageSharer {
                    override suspend fun share(bitmap: Bitmap, completedAtMillis: Long) { shared = bitmap.copy(Bitmap.Config.ARGB_8888, false) }
                }, sharing, { sharing = true }, { assertNull(it); sharing = false },
                    { visible.value = false }, { saved.value = it })
            }
        }
        compose.onNodeWithText("Edit").assertIsDisplayed()
    }

    @Test fun manualEditsPreviewSaveCancelAndShareFromConsultation() {
        open(Solve(10_000, "R U R' U'", 1))
        compose.onNodeWithText("Additional time").assertDoesNotExist()
        compose.onNodeWithText("Save").assertDoesNotExist()
        compose.onNodeWithText("Raw 0:10.00").assertDoesNotExist()
        compose.onNodeWithText("Edit").performClick()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Remove 2 seconds").performScrollTo().assertIsNotEnabled()
        repeat(2) { compose.onNodeWithContentDescription("Add 2 seconds").performClick() }
        compose.onNodeWithText("0:14.00").assertExists()
        compose.onNode(dnfSwitch).performScrollTo().performClick().assertIsOn()
        compose.onNodeWithText("Save").performClick()
        assertTrue(saved.value.manualDnf)
        assertEquals(2, saved.value.manualPlusTwos)
        compose.onNodeWithText("Edit").performClick()
        compose.onNode(dnfSwitch).performScrollTo().performClick()
        compose.onNodeWithText("Save").performClick()
        assertEquals(14_000L, saved.value.finalMillis)
        compose.onNodeWithText("Edit").performClick()
        compose.onNodeWithContentDescription("Remove 2 seconds").performScrollTo().performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(2, saved.value.manualPlusTwos)
        compose.onNodeWithText("Additional time").assertDoesNotExist()
        shareAndCheckOpaqueCard()
        compose.onNodeWithText("Edit").performClick()
        compose.onNodeWithContentDescription("Add 2 seconds").performScrollTo().performClick()
        androidx.test.espresso.Espresso.pressBack()
        compose.waitUntil { !visible.value }
        assertEquals(2, saved.value.manualPlusTwos)
    }

    @Test fun automaticCorrectionIsExplicitAndOriginalCanBeRestored() {
        open(Solve(10_000, "U", 1, mode = SolveMode.Official, inspectionMillis = 15_100,
            automaticPenalty = InspectionPenalty.PlusTwo))
        compose.onNodeWithText("Correct").assertDoesNotExist()
        compose.onNodeWithText("Edit").performClick()
        compose.onNodeWithContentDescription("Add 2 seconds").performScrollTo().performClick()
        compose.onNodeWithText("0:14.00").assertExists()
        compose.onNodeWithText("Correct").performScrollTo().performClick()
        compose.onNodeWithText("OK").performScrollTo().performClick()
        compose.onNodeWithText("0:12.00").assertExists()
        compose.onNodeWithText("Restore original").performScrollTo().performClick()
        compose.onNodeWithText("0:14.00").assertExists()
        compose.onNodeWithText("OK").performScrollTo().performClick()
        compose.onNodeWithText("Save").performClick()
        assertEquals(InspectionPenalty.PlusTwo, saved.value.automaticPenalty)
        assertEquals(InspectionPenalty.None, saved.value.automaticCorrection)
        assertEquals(12_000L, saved.value.finalMillis)
        shareAndCheckOpaqueCard()
    }

    @Test fun inspectionDnfMustBeCorrectedBeforeManualDnfCanBeChanged() {
        open(Solve(10_000, "U", 1, mode = SolveMode.Official, inspectionMillis = 17_000,
            automaticPenalty = InspectionPenalty.Dnf))
        compose.onNodeWithText("Edit").performClick()
        compose.onNode(dnfSwitch).performScrollTo().assertIsOn().assertIsNotEnabled()
        compose.onNodeWithText("Correct").performScrollTo().performClick()
        compose.onNodeWithText("OK").performScrollTo().performClick()
        compose.onNode(dnfSwitch).assertIsOff().assertIsEnabled()
        compose.onNodeWithText("Save").performClick()
        assertEquals(10_000L, saved.value.finalMillis)
        assertEquals(InspectionPenalty.Dnf, saved.value.automaticPenalty)
    }

    @Test fun noRawTimeCannotBecomeValidAndFooterRemainsAvailable() {
        open(Solve(null, "F", 1, mode = SolveMode.Official, inspectionMillis = 17_000,
            automaticPenalty = InspectionPenalty.Dnf))
        compose.onNodeWithText("Edit").performClick()
        compose.onNode(dnfSwitch).performScrollTo().assertIsOn().assertIsNotEnabled()
        compose.onNodeWithText("Correct").performScrollTo().performClick()
        compose.onNodeWithText("OK").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("+2").assertIsNotEnabled()
        compose.onNodeWithText("Save").assertIsDisplayed().assertIsNotEnabled()
        compose.onNodeWithContentDescription("Add 2 seconds").performScrollTo().performClick()
        compose.onNodeWithText("Save").assertIsDisplayed().performClick()
        assertTrue(saved.value.isDnf)
        assertNull(saved.value.durationMillis)
        assertEquals(1, saved.value.manualPlusTwos)
    }

    @Test fun lightConsultationAndEditExportScreenshots() = captureStates(false)
    @Test fun darkConsultationAndEditExportScreenshots() = captureStates(true)

    private fun captureStates(dark: Boolean) {
        open(Solve(12_340, "R U R' U' F2 D2 L B2 R2 U F D' R2 U2 F2 L2 B' U2 L2 F'", 1,
            mode = SolveMode.Official, inspectionMillis = 15_100, automaticPenalty = InspectionPenalty.PlusTwo), dark)
        capture("consultation", dark)
        shareAndCheckOpaqueCard()
        compose.onNodeWithText("Edit").performClick()
        compose.onNodeWithText("Correct").performScrollTo().performClick()
        compose.onNodeWithText("Save").assertIsDisplayed()
        capture("editing", dark)
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Close").assertIsDisplayed()
    }

    private fun shareAndCheckOpaqueCard() {
        val expectedSize = compose.onNodeWithTag("solve-share-card").fetchSemanticsNode().size
        compose.onNodeWithContentDescription("Share solve").assertIsDisplayed().performClick()
        compose.waitUntil { shared != null }
        val bitmap = requireNotNull(shared)
        assertEquals(expectedSize.width, bitmap.width)
        assertEquals(expectedSize.height, bitmap.height)
        assertEquals(surface, bitmap.getPixel(0, 0))
        assertEquals(surface, bitmap.getPixel(bitmap.width - 1, bitmap.height - 1))
        assertEquals(255, android.graphics.Color.alpha(bitmap.getPixel(0, 0)))
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir("training-qa"),
            "solve-sheet-shared-" + surface + ".png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        shared = null
    }

    private fun capture(state: String, dark: Boolean) {
        compose.waitForIdle()
        android.os.SystemClock.sleep(200)
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir("training-qa"),
            "solve-sheet-" + state + "-" + (if (dark) "dark" else "light") + ".png")
        file.outputStream().use {
            InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
