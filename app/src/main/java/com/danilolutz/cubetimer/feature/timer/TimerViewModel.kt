package com.danilolutz.cubetimer.feature.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danilolutz.cubetimer.domain.solve.Solve
import com.danilolutz.cubetimer.domain.timer.TimerSession
import com.danilolutz.cubetimer.domain.timer.TimerState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.danilolutz.cubetimer.domain.timer.InspectionRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.danilolutz.cubetimer.domain.solve.SolveMode
import com.danilolutz.cubetimer.domain.timer.AttemptCompletion
import java.util.UUID
import com.danilolutz.cubetimer.domain.timer.isActive
import kotlinx.coroutines.withContext

class TimerViewModel(
    private val repository: SolveRepository,
    private val scrambleSource: ScrambleSource,
    private val session: TimerSession = TimerSession(),
    private val clock: () -> Long = System::currentTimeMillis,
    private val scrambleDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val monotonicClock: () -> Long = { android.os.SystemClock.elapsedRealtime() },
) : ViewModel() {
    private val mutableState = MutableStateFlow(TimerUiState(solves = repository.load(), mode = repository.loadMode(),
        inspectionBeeps = repository.loadInspectionBeeps()))
    val state: StateFlow<TimerUiState> = mutableState.asStateFlow()

    private var inspectionJob: Job? = null

    init {
        generateScramble()
    }

    fun generateScramble() {
        if (state.value.isGeneratingScramble || session.state.isActive) {
            return
        }
        session.reset()
        mutableState.value = state.value.copy(
            isGeneratingScramble = true,
            timerState = session.state,
            errorMessage = null,
        )
        viewModelScope.launch {
            runCatching {
                withContext(scrambleDispatcher) {
                    scrambleSource.generate().notation
                }
            }.onSuccess { notation ->
                mutableState.value = state.value.copy(
                    scramble = notation,
                    isGeneratingScramble = false,
                )
            }.onFailure {
                mutableState.value = state.value.copy(
                    isGeneratingScramble = false,
                    errorMessage = SCRAMBLE_ERROR_MESSAGE,
                )
            }
        }
    }

    fun toggleTimer(nowMillis: Long, expectedState: TimerState? = null) {
        if (expectedState != null && expectedState != session.state) return
        if (state.value.scramble == null || state.value.isGeneratingScramble) return
        val wasActive = session.state.isActive
        if (!wasActive) mutableState.value = state.value.copy(lastSolveId = null)
        session.toggle(nowMillis, state.value.mode)?.let(::saveCompletedSolve)
        publishTimerState()
    }

    fun beginHold(nowMillis: Long = monotonicClock()) {
        session.beginHold(nowMillis)?.let(::saveCompletedSolve)
        publishTimerState()
    }

    fun releaseHold(nowMillis: Long = monotonicClock()) {
        session.releaseHold(nowMillis)?.let(::saveCompletedSolve)
        publishTimerState()
    }

    fun cancelHold(nowMillis: Long = monotonicClock()) {
        session.cancelHold()
        session.expireInspection(nowMillis)?.let(::saveCompletedSolve)
        publishTimerState()
    }

    fun reconcileInspection(nowMillis: Long = monotonicClock()) {
        session.expireInspection(nowMillis)?.let(::saveCompletedSolve)
        publishTimerState()
    }

    fun elapsedMillis(nowMillis: Long): Long = session.elapsedMillis(nowMillis)

    fun deleteSolve(solve: Solve) {
        updateSolves(state.value.solves.filterNot { it.id == solve.id })
    }

    fun restoreSolve(solve: Solve) {
        updateSolves((state.value.solves.filterNot { it.id == solve.id } + solve).sortedByDescending(Solve::completedAtMillis))
    }

    fun clearHistory() {
        updateSolves(emptyList())
    }

    fun openSolveDetails(solve: Solve) {
        mutableState.value = state.value.copy(selectedSolve = solve)
    }

    fun closeSolveDetails() {
        mutableState.value = state.value.copy(selectedSolve = null, isShareRequested = false)
    }

    fun requestShare() {
        mutableState.value = state.value.copy(isShareRequested = true)
    }

    fun finishShare(errorMessage: String? = null) {
        mutableState.value = state.value.copy(
            isShareRequested = false,
            errorMessage = errorMessage,
        )
    }

    fun dismissError() {
        mutableState.value = state.value.copy(errorMessage = null)
    }

    fun abandon(nowMillis: Long) {
        session.abandon(nowMillis)?.let(::saveCompletedSolve)
        publishTimerState()
    }

    private fun publishTimerState() {
        mutableState.value = state.value.copy(timerState = session.state, holdPreparation = session.holdPreparation)
        scheduleInspectionDeadline()
    }

    private fun scheduleInspectionDeadline() {
        val inspecting = session.state as? TimerState.Inspecting
        if (inspecting == null) {
            inspectionJob?.cancel()
            inspectionJob = null
            return
        }
        if (inspectionJob?.isActive == true) return
        inspectionJob = viewModelScope.launch {
            val deadline = inspecting.startedAtMillis + InspectionRules.DNF_AT_MILLIS
            while (session.state == inspecting) {
                val remaining = deadline - monotonicClock()
                if (remaining <= 0) {
                    reconcileInspection()
                    return@launch
                }
                delay(remaining)
            }
        }
    }

    fun setMode(mode: SolveMode) {
        if (session.state.isActive) return
        repository.saveMode(mode)
        mutableState.value = state.value.copy(mode = mode)
    }

    fun setInspectionBeeps(enabled: Boolean) {
        repository.saveInspectionBeeps(enabled)
        mutableState.value = state.value.copy(inspectionBeeps = enabled)
    }

    fun editSolve(solve: Solve) {
        updateSolves(state.value.solves.map { if (it.id == solve.id) solve else it })
        val selected = state.value.selectedSolve
        if (selected?.id == solve.id) mutableState.value = state.value.copy(selectedSolve = solve, isShareRequested = false)
    }

    private fun saveCompletedSolve(completion: AttemptCompletion) {
        val scramble = state.value.scramble ?: return
        val solve = Solve(
            durationMillis = completion.durationMillis,
            scramble = scramble,
            completedAtMillis = clock(),
            id = UUID.randomUUID().toString(),
            mode = completion.mode,
            inspectionMillis = completion.inspectionMillis,
            automaticPenalty = completion.automaticPenalty,
            manualDnf = completion.abandoned,
        )
        updateSolves(listOf(solve) + state.value.solves)
        mutableState.value = state.value.copy(lastSolveId = solve.id)
    }

    private fun updateSolves(solves: List<Solve>) {
        repository.save(solves)
        mutableState.value = state.value.copy(solves = solves.take(MAX_SOLVES))
    }

    private companion object {
        const val MAX_SOLVES = 200
        const val SCRAMBLE_ERROR_MESSAGE = "Could not generate a scramble. Try again."
    }
}
