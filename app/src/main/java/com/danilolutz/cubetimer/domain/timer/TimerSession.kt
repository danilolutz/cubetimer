package com.danilolutz.cubetimer.domain.timer

import com.danilolutz.cubetimer.domain.solve.InspectionPenalty
import com.danilolutz.cubetimer.domain.solve.SolveMode

class TimerSession {
    var state: TimerState = TimerState.Ready
        private set
    var holdPreparation: HoldPreparation? = null
        private set
    private var inspectionMillis: Long? = null
    private var mode = SolveMode.Training

    fun toggle(nowMillis: Long, nextMode: SolveMode = SolveMode.Training): AttemptCompletion? = when (state) {
        TimerState.Ready, is TimerState.Stopped -> {
            beginAttempt(nowMillis, nextMode)
            null
        }
        is TimerState.Inspecting -> expireInspection(nowMillis)
        is TimerState.Running -> complete(elapsedMillis(nowMillis))
    }

    fun beginHold(nowMillis: Long): AttemptCompletion? {
        expireInspection(nowMillis)?.let { return it }
        if (state !is TimerState.Inspecting || holdPreparation != null) return null
        holdPreparation = HoldPreparation(nowMillis)
        return null
    }

    fun releaseHold(nowMillis: Long): AttemptCompletion? {
        expireInspection(nowMillis)?.let { return it }
        val preparation = holdPreparation ?: return null
        if (!preparation.isReady(nowMillis)) {
            cancelHold()
            return null
        }
        inspectionMillis = elapsedMillis(nowMillis)
        holdPreparation = null
        state = TimerState.Running(nowMillis)
        return null
    }

    fun cancelHold() {
        holdPreparation = null
    }

    fun expireInspection(nowMillis: Long): AttemptCompletion? {
        if (state !is TimerState.Inspecting) return null
        if (elapsedMillis(nowMillis) < InspectionRules.DNF_AT_MILLIS) return null
        inspectionMillis = InspectionRules.DNF_AT_MILLIS
        holdPreparation = null
        return complete(null)
    }

    fun abandon(nowMillis: Long): AttemptCompletion? {
        expireInspection(nowMillis)?.let { return it }
        if (!state.isActive) return null
        val duration = if (state is TimerState.Running) elapsedMillis(nowMillis) else null
        if (state is TimerState.Inspecting) inspectionMillis = elapsedMillis(nowMillis)
        holdPreparation = null
        return complete(duration, abandoned = true)
    }

    fun reset() {
        state = TimerState.Ready
        holdPreparation = null
        inspectionMillis = null
    }

    fun elapsedMillis(nowMillis: Long): Long = when (val current = state) {
        TimerState.Ready -> 0
        is TimerState.Inspecting -> (nowMillis - current.startedAtMillis).coerceAtLeast(0)
        is TimerState.Running -> (nowMillis - current.startedAtMillis).coerceAtLeast(0)
        is TimerState.Stopped -> current.durationMillis ?: 0
    }

    private fun beginAttempt(nowMillis: Long, nextMode: SolveMode) {
        reset()
        mode = nextMode
        state = if (mode == SolveMode.Official) TimerState.Inspecting(nowMillis) else TimerState.Running(nowMillis)
    }

    private fun complete(durationMillis: Long?, abandoned: Boolean = false): AttemptCompletion {
        state = TimerState.Stopped(durationMillis)
        val penalty = inspectionMillis?.let(InspectionRules::penaltyAt) ?: InspectionPenalty.None
        return AttemptCompletion(durationMillis, mode, inspectionMillis, penalty, abandoned)
    }
}
