package com.danilolutz.cubetimer.domain.timer

import com.danilolutz.cubetimer.domain.solve.InspectionPenalty
import com.danilolutz.cubetimer.domain.solve.SolveMode

data class AttemptCompletion(
    val durationMillis: Long?,
    val mode: SolveMode,
    val inspectionMillis: Long?,
    val automaticPenalty: InspectionPenalty,
    val abandoned: Boolean = false,
)
