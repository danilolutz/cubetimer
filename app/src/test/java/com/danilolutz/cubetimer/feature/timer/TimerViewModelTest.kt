package com.danilolutz.cubetimer.feature.timer

import com.danilolutz.cubetimer.domain.solve.Solve
import com.danilolutz.cubetimer.domain.timer.TimerSession
import com.danilolutz.cubetimer.domain.timer.TimerState
import com.danilolutz.cubetimer.model.Scramble
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `generates a scramble and saves a completed solve`() {
        val repository = FakeSolveRepository()
        val viewModel = viewModel(repository)

        dispatcher.scheduler.runCurrent()
        assertEquals("R U R' U'", viewModel.state.value.scramble)
        assertFalse(viewModel.state.value.isGeneratingScramble)

        viewModel.toggleTimer(100)
        viewModel.toggleTimer(1_234)

        assertEquals(TimerState.Stopped(1_134), viewModel.state.value.timerState)
        assertEquals(Solve(1_134, "R U R' U'", 9_000, id = repository.solves.single().id), repository.solves.single())
    }

    @Test
    fun `deletes and restores a solve`() {
        val solve = Solve(1_000, "U", 1)
        val repository = FakeSolveRepository(listOf(solve))
        val viewModel = viewModel(repository)

        viewModel.deleteSolve(solve)
        assertTrue(repository.solves.isEmpty())

        viewModel.restoreSolve(solve)
        assertEquals(listOf(solve), repository.solves)
    }

    @Test
    fun `reports a scramble generation error`() {
        val viewModel = TimerViewModel(
            repository = FakeSolveRepository(),
            scrambleSource = FailingScrambleSource,
            scrambleDispatcher = dispatcher,
        )

        dispatcher.scheduler.runCurrent()

        assertEquals("Could not generate a scramble. Try again.", viewModel.state.value.errorMessage)
        assertFalse(viewModel.state.value.isGeneratingScramble)
        assertNull(viewModel.state.value.scramble)
    }

    @Test fun officialWaitsForHoldAndRejectsStaleInspectionTaps() {
        val repository = FakeSolveRepository()
        val viewModel = viewModel(repository)
        dispatcher.scheduler.runCurrent()
        viewModel.setMode(com.danilolutz.cubetimer.domain.solve.SolveMode.Official)
        viewModel.toggleTimer(0)
        val inspection = viewModel.state.value.timerState
        viewModel.toggleTimer(12_000, inspection)
        assertTrue(repository.solves.isEmpty())
        viewModel.beginHold(12_000)
        viewModel.releaseHold(12_500)
        viewModel.toggleTimer(12_501, inspection)
        assertTrue(repository.solves.isEmpty())
        viewModel.toggleTimer(13_500)
        val solve = repository.solves.single()
        assertEquals(1_000L, solve.durationMillis)
        assertEquals(12_500L, solve.inspectionMillis)
        assertEquals(com.danilolutz.cubetimer.domain.solve.InspectionPenalty.None, solve.automaticPenalty)
    }

    @Test fun scheduledDeadlineExpiresOnceDuringHoldWithoutUiFrames() {
        val repository = FakeSolveRepository()
        val viewModel = viewModel(repository)
        dispatcher.scheduler.runCurrent()
        viewModel.setMode(com.danilolutz.cubetimer.domain.solve.SolveMode.Official)
        viewModel.toggleTimer(0)
        dispatcher.scheduler.runCurrent()
        dispatcher.scheduler.advanceTimeBy(16_000)
        viewModel.beginHold(16_000)
        dispatcher.scheduler.advanceTimeBy(999)
        assertTrue(repository.solves.isEmpty())
        dispatcher.scheduler.advanceTimeBy(1)
        dispatcher.scheduler.runCurrent()
        val solve = repository.solves.single()
        assertNull(solve.durationMillis)
        assertEquals(17_000L, solve.inspectionMillis)
        assertEquals(com.danilolutz.cubetimer.domain.solve.InspectionPenalty.Dnf, solve.automaticPenalty)
        viewModel.releaseHold(17_000)
        viewModel.reconcileInspection(20_000)
        viewModel.abandon(20_000)
        assertEquals(1, repository.solves.size)
    }

    @Test fun reconciliationHandlesOverdueInspectionAndPreservesLastResult() {
        val repository = FakeSolveRepository()
        val viewModel = viewModel(repository)
        dispatcher.scheduler.runCurrent()
        viewModel.setMode(com.danilolutz.cubetimer.domain.solve.SolveMode.Official)
        viewModel.toggleTimer(0)
        viewModel.beginHold(16_000)
        viewModel.cancelHold(20_000)
        viewModel.reconcileInspection(20_001)
        assertEquals(1, repository.solves.size)
        assertEquals(repository.solves.single().id, viewModel.state.value.lastSolveId)
        assertNull(viewModel.state.value.holdPreparation)
        assertFalse(viewModel.state.value.isGeneratingScramble)
    }

    @Test fun editingHistoryUpdatesSameSolveAndPreservesInspection() {
        val original = Solve(10_000, "U", 1,
            mode = com.danilolutz.cubetimer.domain.solve.SolveMode.Official,
            inspectionMillis = 15_000,
            automaticPenalty = com.danilolutz.cubetimer.domain.solve.InspectionPenalty.PlusTwo)
        val repository = FakeSolveRepository(listOf(original))
        val viewModel = viewModel(repository)
        dispatcher.scheduler.runCurrent()
        viewModel.openSolveDetails(original)
        viewModel.editSolve(original.copy(manualPlusTwos = 1))
        val penalized = repository.solves.single()
        assertEquals(14_000L, penalized.finalMillis)
        assertEquals(original.id, penalized.id)
        assertEquals(original.automaticPenalty, penalized.automaticPenalty)
        assertEquals(penalized, viewModel.state.value.selectedSolve)
        viewModel.editSolve(penalized.copy(manualDnf = true))
        assertTrue(repository.solves.single().isDnf)
        viewModel.editSolve(original)
        assertEquals(12_000L, repository.solves.single().finalMillis)
        assertEquals(1, repository.solves.size)
    }

    @Test fun inspectionBeepsPreferenceIsSavedAndLoaded() {
        val repository = FakeSolveRepository()
        val viewModel = viewModel(repository)
        assertTrue(viewModel.state.value.inspectionBeeps)
        viewModel.setInspectionBeeps(false)
        assertFalse(repository.inspectionBeeps)
        assertFalse(viewModel(repository).state.value.inspectionBeeps)
        viewModel.setInspectionBeeps(true)
        assertTrue(viewModel(repository).state.value.inspectionBeeps)
    }

    private fun viewModel(repository: FakeSolveRepository): TimerViewModel = TimerViewModel(
        repository = repository,
        scrambleSource = FixedScrambleSource,
        session = TimerSession(),
        clock = { 9_000 },
        scrambleDispatcher = dispatcher,
        monotonicClock = { dispatcher.scheduler.currentTime },
    )
}

private class FakeSolveRepository(initialSolves: List<Solve> = emptyList()) : SolveRepository {
    var solves: List<Solve> = initialSolves

    var inspectionBeeps = true
    override fun loadInspectionBeeps() = inspectionBeeps
    override fun saveInspectionBeeps(enabled: Boolean) { inspectionBeeps = enabled }
    override fun load(): List<Solve> = solves

    override fun save(solves: List<Solve>) {
        this.solves = solves
    }
}

private object FixedScrambleSource : ScrambleSource {
    override fun generate(): Scramble = requireNotNull(Scramble.parse("R U R' U'"))
}

private object FailingScrambleSource : ScrambleSource {
    override fun generate(): Scramble = error("TNoodle unavailable")
}
