package com.danilolutz.cubetimer.feature.timer

import com.danilolutz.cubetimer.domain.solve.Solve
import com.danilolutz.cubetimer.domain.solve.SolveMode

interface SolveRepository {
    fun load(): List<Solve>
    fun save(solves: List<Solve>)
    fun loadMode(): SolveMode = SolveMode.Training
    fun saveMode(mode: SolveMode) {}
    fun loadInspectionBeeps(): Boolean = true
    fun saveInspectionBeeps(enabled: Boolean) {}
}
