package com.danilolutz.cubetimer.feature.timer

import com.danilolutz.cubetimer.domain.timer.InspectionRules
import com.danilolutz.cubetimer.domain.timer.TimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class InspectionBeep(val elapsedMillis: Long) {
    EightSeconds(InspectionRules.YELLOW_AT_MILLIS),
    TwelveSeconds(InspectionRules.RED_AT_MILLIS),
}

interface InspectionBeepPlayer : AutoCloseable {
    fun play(beep: InspectionBeep)
    fun stop()
}

class InspectionBeepController(
    private val scope: CoroutineScope,
    private val player: InspectionBeepPlayer,
    private val monotonicClock: () -> Long,
) : AutoCloseable {
    private var inspectionStart: Long? = null
    private var enabledInForeground = false
    private var job: Job? = null
    private val consumed = mutableSetOf<InspectionBeep>()

    fun update(inspection: TimerState.Inspecting?, enabled: Boolean, foreground: Boolean) {
        val start = inspection?.startedAtMillis
        val active = inspection != null && enabled && foreground
        if (start == inspectionStart && active == enabledInForeground) return
        job?.cancel()
        player.stop()
        if (start != inspectionStart) consumed.clear()
        inspectionStart = start
        enabledInForeground = active
        if (!active || start == null) return
        consumed.addAll(InspectionBeep.entries.filter { start + it.elapsedMillis <= monotonicClock() })
        job = scope.launch {
            for (beep in InspectionBeep.entries.filterNot { it in consumed }) {
                val deadline = start + beep.elapsedMillis
                awaitDeadline(deadline)
                consumed.add(beep)
                if (monotonicClock() - deadline <= MAX_LATENESS_MILLIS) player.play(beep)
            }
        }
    }

    private suspend fun awaitDeadline(deadline: Long) {
        while (true) {
            val remaining = deadline - monotonicClock()
            if (remaining <= 0) return
            delay(remaining)
        }
    }

    override fun close() {
        job?.cancel()
        player.stop()
        player.close()
    }

    private companion object {
        const val MAX_LATENESS_MILLIS = 250L
    }
}
