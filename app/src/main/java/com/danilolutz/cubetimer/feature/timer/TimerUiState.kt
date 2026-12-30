package com.danilolutz.cubetimer.feature.timer

import com.danilolutz.cubetimer.domain.solve.Solve
import com.danilolutz.cubetimer.domain.solve.SolveMode
import com.danilolutz.cubetimer.domain.timer.TimerState
import com.danilolutz.cubetimer.domain.timer.HoldPreparation

data class TimerUiState(
    val mode: SolveMode = SolveMode.Training,
    val inspectionBeeps: Boolean = true,
    val lastSolveId: String? = null,
    val scramble: String? = null,
    val isGeneratingScramble: Boolean = false,
    val timerState: TimerState = TimerState.Ready,
    val holdPreparation: HoldPreparation? = null,
    val solves: List<Solve> = emptyList(),
    val selectedSolve: Solve? = null,
    val isShareRequested: Boolean = false,
    val errorMessage: String? = null,
)
