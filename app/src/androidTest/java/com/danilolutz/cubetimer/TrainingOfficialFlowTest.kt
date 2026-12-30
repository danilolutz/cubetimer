package com.danilolutz.cubetimer

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.danilolutz.cubetimer.domain.solve.*
import com.danilolutz.cubetimer.feature.timer.*
import com.danilolutz.cubetimer.feature.share.SolveImageSharer
import com.danilolutz.cubetimer.model.Scramble
import com.danilolutz.cubetimer.ui.MainScreen
import com.danilolutz.cubetimer.ui.theme.CubeTimerTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TrainingOfficialFlowTest {
    @get:Rule val compose = createComposeRule()
    private var sharedBitmap: Bitmap? = null
    private val scramble = "R U R' U'"
    private class Repository : SolveRepository {
        var solves = emptyList<Solve>()
        override fun load() = solves
        override fun save(solves: List<Solve>) { this.solves = solves }
    }
    private fun open(repository: Repository = Repository()): TimerViewModel {
        val vm = TimerViewModel(repository, object : ScrambleSource {
            override fun generate() = requireNotNull(Scramble.parse(scramble))
        })
        compose.setContent { CubeTimerTheme { MainScreen(vm, object : SolveImageSharer {
            override suspend fun share(bitmap: Bitmap, completedAtMillis: Long) { sharedBitmap = bitmap }
        }) } }
        compose.waitUntil { vm.state.value.scramble != null }
        compose.waitForIdle()
        return vm
    }
    @Test fun trainingUsesFocusScreenAndStopDoesNotStartAnotherSolve() {
        val repo = Repository()
        open(repo)
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Tap to start").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithContentDescription("Attempt timer").assertExists()
        compose.onNodeWithText(scramble).assertDoesNotExist()
        compose.onNodeWithText("Statistics").assertDoesNotExist()
        compose.onNodeWithContentDescription("Attempt timer").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText(scramble).assertExists()
        compose.onNodeWithText("OK").assertDoesNotExist()
        compose.onNodeWithText("Tap to start").assertExists()
        assertEquals(1, repo.solves.size)
        compose.onNodeWithText("+2").assertDoesNotExist()
        compose.onNodeWithText("Edit").assertDoesNotExist()
        compose.onNodeWithText("Statistics").performClick()
        compose.onNodeWithText(scramble).performClick()
        compose.onNodeWithText("Edit").assertExists()
        compose.onNodeWithText("Close").performClick()
    }
    @Test fun helpDoesNotChangeModeOrStartAttempt() {
        val repo = Repository()
        val vm = open(repo)
        compose.onNodeWithContentDescription("About timer modes").performClick()
        compose.onNodeWithText("Training / Official").assertDoesNotExist()
        val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        compose.onNode(hasText("Training") and heading).assertExists()
        compose.onNode(hasText("Official") and heading).assertExists()
        compose.onNodeWithText("Inspection voice alerts").assertDoesNotExist()
        compose.onNodeWithText("Inspection beeps").performScrollTo()
        compose.onNode(hasText("Inspection beeps") and isToggleable()).assertIsOn().performClick().assertIsOff()
        assertFalse(vm.state.value.inspectionBeeps)
        compose.onNodeWithText("Close").performScrollTo().performClick()
        assertEquals(SolveMode.Training, vm.state.value.mode)
        compose.onNodeWithText("Official").performClick()
        compose.onNodeWithContentDescription("About timer modes").performClick()
        compose.onNodeWithText("Close").performScrollTo().performClick()
        assertEquals(SolveMode.Official, vm.state.value.mode)
        assertFalse(vm.state.value.inspectionBeeps)
        compose.onNodeWithContentDescription("Attempt timer").assertDoesNotExist()
        assertTrue(repo.solves.isEmpty())
    }

    @Test fun officialHoldKeepsInspectionCountingAndStartsOnlyOnRelease() {
        val repository = Repository()
        val viewModel = open(repository)
        compose.onNodeWithText("Official").performClick()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Tap to start").performClick()
        compose.mainClock.advanceTimeByFrame()
        val timer = compose.onNodeWithContentDescription("Attempt timer")
        compose.onNodeWithText("Inspection").assertExists()
        compose.onNodeWithText(scramble).assertDoesNotExist()
        timer.performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        assertNotNull(viewModel.state.value.holdPreparation)
        val inspectionBeforeHold = viewModel.elapsedMillis(android.os.SystemClock.elapsedRealtime())
        android.os.SystemClock.sleep(650)
        compose.mainClock.advanceTimeByFrame()
        assertTrue(viewModel.elapsedMillis(android.os.SystemClock.elapsedRealtime()) >= inspectionBeforeHold + 500)
        compose.onNodeWithText("Release to start").assertExists()
        assertTrue(repository.solves.isEmpty())
        timer.performTouchInput { advanceEventTime(650); up() }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Tap to stop").assertExists()
        assertTrue(repository.solves.isEmpty())
        timer.performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.autoAdvance = true
        assertEquals(1, repository.solves.size)
        assertFalse(repository.solves.single().isDnf)
        assertEquals(InspectionPenalty.None, repository.solves.single().automaticPenalty)
    }

    @Test fun officialAdditionalTouchAndCancellationRequireANewHold() {
        val viewModel = open()
        compose.onNodeWithText("Official").performClick()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Tap to start").performClick()
        compose.mainClock.advanceTimeByFrame()
        val timer = compose.onNodeWithContentDescription("Attempt timer")
        timer.performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        assertNotNull(viewModel.state.value.holdPreparation)
        timer.performTouchInput { down(1, center + androidx.compose.ui.geometry.Offset(10f, 0f)) }
        compose.mainClock.advanceTimeByFrame()
        assertNull(viewModel.state.value.holdPreparation)
        timer.performTouchInput { up(1); up() }
        timer.performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        assertNotNull(viewModel.state.value.holdPreparation)
        android.os.SystemClock.sleep(650)
        compose.mainClock.advanceTimeByFrame()
        assertTrue(requireNotNull(viewModel.state.value.holdPreparation).isReady(android.os.SystemClock.elapsedRealtime()))
        timer.performTouchInput { cancel() }
        compose.mainClock.advanceTimeByFrame()
        assertNull(viewModel.state.value.holdPreparation)
        assertTrue(viewModel.state.value.timerState is com.danilolutz.cubetimer.domain.timer.TimerState.Inspecting)
        compose.runOnUiThread { viewModel.abandon(android.os.SystemClock.elapsedRealtime()) }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.autoAdvance = true
    }

    @Test fun inspectionDeadlineClosesAbandonConfirmationAndSavesOnlyOneDnf() {
        val repository = Repository()
        val viewModel = open(repository)
        compose.onNodeWithText("Official").performClick()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Tap to start").performClick()
        compose.mainClock.advanceTimeByFrame()
        val startedAt = (viewModel.state.value.timerState as com.danilolutz.cubetimer.domain.timer.TimerState.Inspecting).startedAtMillis
        androidx.test.espresso.Espresso.pressBack()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Abandon attempt?").assertExists()
        compose.runOnUiThread { viewModel.reconcileInspection(startedAt + 17_000) }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Abandon attempt?").assertDoesNotExist()
        compose.onNodeWithContentDescription("Attempt timer").assertDoesNotExist()
        compose.onNodeWithText("DNF").assertExists()
        compose.runOnUiThread {
            viewModel.releaseHold(startedAt + 17_001)
            viewModel.reconcileInspection(startedAt + 18_000)
        }
        assertEquals(1, repository.solves.size)
        assertNull(repository.solves.single().durationMillis)
        assertEquals(InspectionPenalty.Dnf, repository.solves.single().automaticPenalty)
    }

    @Test fun sharingExportsTheWholePenaltyAwareCardAfterScrolling() {
        val repo = Repository().apply { solves = listOf(Solve(12_340, "R U R' U'", 1, manualPlusTwos = 1)) }
        open(repo)
        compose.onNodeWithText("Statistics").performClick()
        compose.onNodeWithText("R U R' U'").performClick()
        compose.onNodeWithContentDescription("Share solve").performClick()
        compose.waitUntil { sharedBitmap != null }
        val image = requireNotNull(sharedBitmap)
        assertTrue(image.width > 100)
        assertTrue(image.height > 100)
        var preparedShare = false
        kotlinx.coroutines.runBlocking {
            com.danilolutz.cubetimer.data.AndroidSolveImageSharer(
                androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext,
            ) { preparedShare = true }.share(image, 1)
        }
        assertTrue(preparedShare)
        assertEquals(255, android.graphics.Color.alpha(image.copy(Bitmap.Config.ARGB_8888, false).getPixel(0, 0)))
    }

    @Test fun editingPenaltyInHistoryUpdatesResultAndStatistics() {
        val repository = Repository().apply { solves = listOf(Solve(10_000, "U", 1)) }
        open(repository)
        compose.onNodeWithText("Statistics").performClick()
        compose.onNodeWithText("U").performClick()
        compose.onNodeWithText("Edit").performClick()
        compose.onNodeWithContentDescription("Add 2 seconds").performScrollTo().performClick()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertEquals(12_000L, repository.solves.single().finalMillis)
        assertEquals(1, repository.solves.single().manualPlusTwos)
        compose.onNodeWithText("Close").performClick()
        compose.onAllNodesWithText("0:12.00").assertCountEquals(4)
    }

    @Test fun modeFilterChangesBothListAndStatistics() {
        val repo = Repository().apply { solves = listOf(Solve(1000, "U", 1), Solve(2000, "F", 2, mode = SolveMode.Official)) }
        open(repo)
        compose.onNodeWithText("Statistics").performClick()
        compose.onNodeWithText("Official").performClick()
        compose.onNodeWithText("F").assertExists()
        compose.onNodeWithText("U").assertDoesNotExist()
        compose.onAllNodesWithText("0:01.00").assertCountEquals(0)
        compose.onNodeWithText("Training").performClick()
        compose.onNodeWithText("U").assertExists()
        compose.onNodeWithText("F").assertDoesNotExist()
    }
}
