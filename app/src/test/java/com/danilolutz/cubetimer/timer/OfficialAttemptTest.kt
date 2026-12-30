package com.danilolutz.cubetimer.timer

import com.danilolutz.cubetimer.domain.solve.*
import com.danilolutz.cubetimer.domain.timer.*
import com.danilolutz.cubetimer.domain.statistics.*
import org.junit.Assert.*
import org.junit.Test

class OfficialAttemptTest {
    @Test fun warningsUseElapsedInspectionAndCountdownStopsAtZero() {
        assertEquals(InspectionWarning.None, InspectionRules.warningAt(7_999))
        assertEquals(InspectionWarning.Caution, InspectionRules.warningAt(8_000))
        assertEquals(InspectionWarning.Caution, InspectionRules.warningAt(11_999))
        assertEquals(InspectionWarning.Urgent, InspectionRules.warningAt(12_000))
        assertEquals(0L, InspectionRules.remainingMillis(15_000))
        assertEquals(0L, InspectionRules.remainingMillis(25_000))
    }

    @Test fun releaseAt499MillisCancelsOnlyPreparation() {
        val timer = TimerSession()
        timer.toggle(0, SolveMode.Official)
        timer.beginHold(8_000)
        assertEquals(8_499L, timer.elapsedMillis(8_499))
        timer.releaseHold(8_499)
        assertTrue(timer.state is TimerState.Inspecting)
        assertNull(timer.holdPreparation)
        assertEquals(8_599L, timer.elapsedMillis(8_599))
    }

    @Test fun releaseAt500MillisStartsExactlyAtRelease() {
        val timer = TimerSession()
        timer.toggle(0, SolveMode.Official)
        timer.beginHold(12_000)
        assertFalse(requireNotNull(timer.holdPreparation).isReady(12_499))
        assertTrue(requireNotNull(timer.holdPreparation).isReady(12_500))
        timer.releaseHold(12_500)
        assertEquals(TimerState.Running(12_500), timer.state)
        timer.releaseHold(12_600)
        assertEquals(TimerState.Running(12_500), timer.state)
        val completion = requireNotNull(timer.toggle(13_500))
        assertEquals(1_000L, completion.durationMillis)
        assertEquals(12_500L, completion.inspectionMillis)
        assertEquals(InspectionPenalty.None, completion.automaticPenalty)
    }

    @Test fun releaseBoundariesUseActualInspectionIncludingHold() {
        val boundaries = listOf(
            14_999L to InspectionPenalty.None,
            15_000L to InspectionPenalty.PlusTwo,
            16_999L to InspectionPenalty.PlusTwo,
            17_000L to InspectionPenalty.Dnf,
        )
        for ((release, penalty) in boundaries) {
            val timer = TimerSession()
            timer.toggle(0, SolveMode.Official)
            timer.beginHold(release - 500)
            val expiration = timer.releaseHold(release)
            val completion = expiration ?: requireNotNull(timer.toggle(release + 1_000))
            assertEquals(penalty, completion.automaticPenalty)
            assertEquals(release, completion.inspectionMillis)
            assertEquals(if (penalty == InspectionPenalty.Dnf) null else 1_000L, completion.durationMillis)
            assertNull(timer.expireInspection(release + 1_000))
        }
    }

    @Test fun holdingAfterGreenStillExpiresExactlyOnce() {
        val timer = TimerSession()
        timer.toggle(0, SolveMode.Official)
        timer.beginHold(10_000)
        assertTrue(requireNotNull(timer.holdPreparation).isReady(16_999))
        assertEquals(16_999L, timer.elapsedMillis(16_999))
        assertNull(timer.expireInspection(16_999))
        val completion = requireNotNull(timer.expireInspection(17_000))
        assertEquals(InspectionPenalty.Dnf, completion.automaticPenalty)
        assertNull(completion.durationMillis)
        assertFalse(completion.abandoned)
        assertNull(timer.holdPreparation)
        assertNull(timer.releaseHold(17_000))
        assertNull(timer.expireInspection(20_000))
        assertNull(timer.abandon(20_000))
    }

    @Test fun releaseBeforeDeadlinePreventsLaterExpiration() {
        val timer = TimerSession()
        timer.toggle(0, SolveMode.Official)
        timer.beginHold(16_000)
        timer.releaseHold(16_999)
        assertNull(timer.expireInspection(17_000))
        assertEquals(TimerState.Running(16_999), timer.state)
        assertEquals(InspectionPenalty.PlusTwo, timer.toggle(18_000)?.automaticPenalty)
    }

    @Test fun cancellationRequiresANewCompleteHoldWithoutPausingInspection() {
        val timer = TimerSession()
        timer.toggle(0, SolveMode.Official)
        timer.beginHold(1_000)
        timer.cancelHold()
        timer.releaseHold(1_700)
        assertTrue(timer.state is TimerState.Inspecting)
        assertEquals(1_700L, timer.elapsedMillis(1_700))
        timer.beginHold(1_700)
        timer.releaseHold(2_199)
        assertTrue(timer.state is TimerState.Inspecting)
    }

    @Test fun lateCallbacksCannotStartAnExpiredInspection() {
        val timer = TimerSession()
        timer.toggle(0, SolveMode.Official)
        val completion = requireNotNull(timer.beginHold(20_000))
        assertEquals(17_000L, completion.inspectionMillis)
        assertEquals(InspectionPenalty.Dnf, completion.automaticPenalty)
        assertNull(timer.releaseHold(20_500))
        assertEquals(TimerState.Stopped(null), timer.state)
    }

    @Test fun trainingStartsDirectlyAndIgnoresHoldCommands() {
        val timer = TimerSession()
        timer.toggle(100)
        timer.beginHold(200)
        assertNull(timer.holdPreparation)
        timer.releaseHold(700)
        assertEquals(TimerState.Running(100), timer.state)
        assertNull(timer.expireInspection(20_000))
        val completion = requireNotNull(timer.toggle(20_100))
        assertEquals(20_000L, completion.durationMillis)
        assertNull(completion.inspectionMillis)
        assertEquals(InspectionPenalty.None, completion.automaticPenalty)
    }

    @Test fun abandonmentBeforeDeadlineAndExpirationRemainDistinct() {
        val timer = TimerSession()
        timer.toggle(0, SolveMode.Official)
        val abandoned = requireNotNull(timer.abandon(16_000))
        assertNull(abandoned.durationMillis)
        assertTrue(abandoned.abandoned)
        assertEquals(InspectionPenalty.PlusTwo, abandoned.automaticPenalty)
        timer.toggle(20_000, SolveMode.Official)
        val expired = requireNotNull(timer.abandon(37_000))
        assertFalse(expired.abandoned)
        assertEquals(InspectionPenalty.Dnf, expired.automaticPenalty)
    }

    @Test fun zeroDurationTrainingSolveRemainsValid() {
        val timer = TimerSession()
        timer.toggle(100)
        val completion = requireNotNull(timer.toggle(100))
        assertEquals(0L, completion.durationMillis)
        assertFalse(Solve(completion.durationMillis, "U", 1).isDnf)
    }

    @Test fun penaltiesAccumulateAndDnfPreservesThem() {
        val solve = Solve(10_000, "U", 1, automaticPenalty = InspectionPenalty.PlusTwo, manualPlusTwos = 1)
        assertEquals(14_000L, solve.finalMillis)
        val dnf = solve.copy(manualDnf = true)
        assertNull(dnf.finalMillis)
        assertEquals(14_000L, dnf.copy(manualDnf = false).finalMillis)
        val corrected = solve.copy(automaticCorrection = InspectionPenalty.None)
        assertEquals(12_000L, corrected.finalMillis)
        assertEquals(InspectionPenalty.PlusTwo, corrected.automaticPenalty)
        assertEquals(solve.id, corrected.id)
        assertTrue(Solve(null, "U", 2).isDnf)
    }
    @Test fun ao5KeepsDnfsInWindowAndDistinguishesUnavailable() {
        val valid = (1L..5).map { Solve(it * 1_000, "U", it) }
        assertEquals(StatisticResult.Time(3_000), calculateSolveStatistics(valid).ao5)
        val oneDnf = valid.toMutableList().apply { this[4] = this[4].copy(manualDnf = true) }
        assertEquals(StatisticResult.Time(3_000), calculateSolveStatistics(oneDnf).ao5)
        oneDnf[3] = oneDnf[3].copy(manualDnf = true)
        assertEquals(StatisticResult.Dnf, calculateSolveStatistics(oneDnf).ao5)
        assertEquals(StatisticResult.Unavailable, calculateSolveStatistics(oneDnf.take(4)).ao5)
        assertEquals(2_000L, calculateSolveStatistics(oneDnf).averageMillis)
    }
    @Test fun ao12AllowsTwoDiscardedDnfsButNotThree() {
        val solves = (1L..12).map { Solve(it * 1_000, "U", it, manualDnf = it >= 11) }
        assertEquals(StatisticResult.Time(6_500), calculateSolveStatistics(solves).ao12)
        val three = solves.map { if (it.completedAtMillis == 10L) it.copy(manualDnf = true) else it }
        assertEquals(StatisticResult.Dnf, calculateSolveStatistics(three).ao12)
        assertEquals(StatisticResult.Dnf, calculateSolveStatistics(three).bestAo12)
    }
    @Test fun editingPenaltiesRecalculatesBestWindows() {
        val solves = (1L..6).map { Solve(1_000, "U", it) }
        assertEquals(StatisticResult.Time(1_000), calculateSolveStatistics(solves).bestAo5)
        val edited = solves.map { it.copy(manualPlusTwos = 2) }
        assertEquals(StatisticResult.Time(5_000), calculateSolveStatistics(edited).bestAo5)
    }
}
