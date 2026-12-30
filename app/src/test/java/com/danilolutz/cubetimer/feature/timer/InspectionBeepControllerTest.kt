package com.danilolutz.cubetimer.feature.timer

import com.danilolutz.cubetimer.domain.timer.TimerState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InspectionBeepControllerTest {
    @Test fun eachMilestonePlaysOnceWithoutFramesAndHoldUpdatesDoNotRestartIt() = runTest {
        val player = Player()
        val controller = InspectionBeepController(backgroundScope, player) { testScheduler.currentTime }
        controller.update(TimerState.Inspecting(0), true, true)
        testScheduler.advanceTimeBy(7_999)
        testScheduler.runCurrent()
        assertTrue(player.played.isEmpty())
        testScheduler.advanceTimeBy(1)
        testScheduler.runCurrent()
        assertEquals(listOf(InspectionBeep.EightSeconds), player.played)
        controller.update(TimerState.Inspecting(0), true, true)
        testScheduler.advanceTimeBy(3_999)
        testScheduler.runCurrent()
        assertEquals(1, player.played.size)
        testScheduler.advanceTimeBy(1)
        testScheduler.runCurrent()
        assertEquals(InspectionBeep.entries, player.played)
        testScheduler.advanceTimeBy(5_000)
        testScheduler.runCurrent()
        assertEquals(2, player.played.size)
        controller.close()
    }

    @Test fun startingSolveOrAbandoningCancelsPendingAndCurrentSounds() = runTest {
        val player = Player()
        val controller = InspectionBeepController(backgroundScope, player) { testScheduler.currentTime }
        controller.update(TimerState.Inspecting(0), true, true)
        testScheduler.advanceTimeBy(7_999)
        controller.update(null, true, true)
        testScheduler.advanceTimeBy(20_000)
        testScheduler.runCurrent()
        assertTrue(player.played.isEmpty())
        assertTrue(player.stopped > 0)
        controller.close()
    }

    @Test fun disabledAndTrainingStaySilentAndNewAttemptsResetMilestones() = runTest {
        val player = Player()
        val controller = InspectionBeepController(backgroundScope, player) { testScheduler.currentTime }
        controller.update(null, true, true)
        controller.update(TimerState.Inspecting(0), false, true)
        testScheduler.advanceTimeBy(9_000)
        controller.update(TimerState.Inspecting(0), true, true)
        testScheduler.advanceTimeBy(3_000)
        testScheduler.runCurrent()
        assertEquals(listOf(InspectionBeep.TwelveSeconds), player.played)
        controller.update(null, true, true)
        controller.update(TimerState.Inspecting(12_000), true, true)
        testScheduler.advanceTimeBy(12_000)
        testScheduler.runCurrent()
        assertEquals(listOf(InspectionBeep.TwelveSeconds, InspectionBeep.EightSeconds, InspectionBeep.TwelveSeconds), player.played)
        controller.close()
    }

    @Test fun backgroundSkipsPassedMilestonesEvenWithinLatenessAllowance() = runTest {
        val player = Player()
        val controller = InspectionBeepController(backgroundScope, player) { testScheduler.currentTime }
        controller.update(TimerState.Inspecting(0), true, true)
        testScheduler.advanceTimeBy(7_900)
        controller.update(TimerState.Inspecting(0), true, false)
        testScheduler.advanceTimeBy(200)
        controller.update(TimerState.Inspecting(0), true, true)
        testScheduler.advanceTimeBy(3_800)
        controller.update(TimerState.Inspecting(0), true, false)
        testScheduler.advanceTimeBy(200)
        controller.update(TimerState.Inspecting(0), true, true)
        testScheduler.advanceTimeBy(1_000)
        testScheduler.runCurrent()
        assertTrue(player.played.isEmpty())
        controller.close()
    }

    @Test fun callbacksAt250MillisLatePlayAndAt251AreDiscarded() = runTest {
        for (lateness in listOf(250L, 251L)) {
            var offset = 0L
            val player = Player()
            val start = testScheduler.currentTime
            val controller = InspectionBeepController(backgroundScope, player) { testScheduler.currentTime + offset }
            controller.update(TimerState.Inspecting(start), true, true)
            testScheduler.runCurrent()
            offset = lateness
            testScheduler.advanceTimeBy(8_000)
            testScheduler.runCurrent()
            assertEquals(if (lateness == 250L) listOf(InspectionBeep.EightSeconds) else emptyList<InspectionBeep>(), player.played)
            controller.close()
        }
    }

    @Test fun unavailableSampleIsNotRetriedAfterItLoads() = runTest {
        val player = Player().apply { available = false }
        val controller = InspectionBeepController(backgroundScope, player) { testScheduler.currentTime }
        controller.update(TimerState.Inspecting(0), true, true)
        testScheduler.advanceTimeBy(8_000)
        testScheduler.runCurrent()
        player.available = true
        controller.update(TimerState.Inspecting(0), true, true)
        testScheduler.advanceTimeBy(1_000)
        testScheduler.runCurrent()
        assertTrue(player.played.isEmpty())
        assertEquals(listOf(InspectionBeep.EightSeconds), player.attempted)
        controller.close()
    }

    @Test fun recreationDiscardsOldMilestonesAndReleasesOldPlayer() = runTest {
        val oldPlayer = Player()
        val old = InspectionBeepController(backgroundScope, oldPlayer) { testScheduler.currentTime }
        old.update(TimerState.Inspecting(0), true, true)
        testScheduler.advanceTimeBy(9_000)
        testScheduler.runCurrent()
        old.close()
        val newPlayer = Player()
        val recreated = InspectionBeepController(backgroundScope, newPlayer) { testScheduler.currentTime }
        recreated.update(TimerState.Inspecting(0), true, true)
        testScheduler.advanceTimeBy(3_000)
        testScheduler.runCurrent()
        assertTrue(oldPlayer.closed)
        assertEquals(listOf(InspectionBeep.EightSeconds), oldPlayer.played)
        assertEquals(listOf(InspectionBeep.TwelveSeconds), newPlayer.played)
        recreated.close()
    }

    private class Player : InspectionBeepPlayer {
        val played = mutableListOf<InspectionBeep>()
        val attempted = mutableListOf<InspectionBeep>()
        var available = true
        var stopped = 0
        var closed = false
        override fun play(beep: InspectionBeep) {
            attempted.add(beep)
            if (available) played.add(beep)
        }
        override fun stop() { stopped++ }
        override fun close() { closed = true }
    }
}
