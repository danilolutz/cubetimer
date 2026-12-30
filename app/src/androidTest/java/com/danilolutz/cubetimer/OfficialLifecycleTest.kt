package com.danilolutz.cubetimer

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.danilolutz.cubetimer.domain.solve.Solve
import com.danilolutz.cubetimer.domain.timer.TimerState
import com.danilolutz.cubetimer.feature.share.SolveImageSharer
import com.danilolutz.cubetimer.feature.timer.*
import com.danilolutz.cubetimer.model.Scramble
import com.danilolutz.cubetimer.ui.MainScreen
import com.danilolutz.cubetimer.ui.theme.CubeTimerTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class OfficialLifecycleTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun backgroundCancelsPreparationAndOldReleaseCannotStartSolve() {
        val repository = object : SolveRepository {
            var solves = emptyList<Solve>()
            override fun load() = solves
            override fun save(solves: List<Solve>) { this.solves = solves }
        }
        val viewModel = TimerViewModel(repository, object : ScrambleSource {
            override fun generate() = requireNotNull(Scramble.parse("R U R' U'"))
        })
        compose.setContent { CubeTimerTheme { MainScreen(viewModel, object : SolveImageSharer {
            override suspend fun share(bitmap: Bitmap, completedAtMillis: Long) = Unit
        }) } }
        compose.waitUntil { viewModel.state.value.scramble != null }
        compose.onNodeWithText("Official").performClick()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Tap to start").performClick()
        compose.mainClock.advanceTimeByFrame()
        val timer = compose.onNodeWithContentDescription("Attempt timer")
        timer.performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        assertNotNull(viewModel.state.value.holdPreparation)
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        assertNull(viewModel.state.value.holdPreparation)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.mainClock.advanceTimeByFrame()
        timer.performTouchInput { cancel() }
        compose.runOnUiThread { viewModel.releaseHold(SystemClock.elapsedRealtime()) }
        assertTrue(viewModel.state.value.timerState is TimerState.Inspecting)
        assertTrue(repository.solves.isEmpty())
        compose.runOnUiThread { viewModel.abandon(SystemClock.elapsedRealtime()) }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.autoAdvance = true
    }
    @Test fun returningFromBackgroundReconcilesInspectionDeadline() {
        val repository = object : SolveRepository {
            var solves = emptyList<Solve>()
            override fun load() = solves
            override fun save(solves: List<Solve>) { this.solves = solves }
        }
        var now = SystemClock.elapsedRealtime()
        val viewModel = TimerViewModel(repository, object : ScrambleSource {
            override fun generate() = requireNotNull(Scramble.parse("R U R' U'"))
        }, monotonicClock = { now })
        compose.setContent { CubeTimerTheme { MainScreen(viewModel, object : SolveImageSharer {
            override suspend fun share(bitmap: Bitmap, completedAtMillis: Long) = Unit
        }) } }
        compose.waitUntil { viewModel.state.value.scramble != null }
        compose.onNodeWithText("Official").performClick()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Tap to start").performClick()
        compose.mainClock.advanceTimeByFrame()
        val startedAt = (viewModel.state.value.timerState as TimerState.Inspecting).startedAtMillis
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        now = startedAt + 20_000
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.autoAdvance = true
        compose.onNodeWithContentDescription("Attempt timer").assertDoesNotExist()
        compose.onNodeWithText("DNF").assertExists()
        assertEquals(1, repository.solves.size)
        assertEquals(17_000L, repository.solves.single().inspectionMillis)
    }

}
