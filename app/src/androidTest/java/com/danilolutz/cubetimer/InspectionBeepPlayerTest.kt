package com.danilolutz.cubetimer

import android.media.AudioManager
import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.danilolutz.cubetimer.data.AndroidInspectionBeepPlayer
import com.danilolutz.cubetimer.feature.timer.InspectionBeep
import org.junit.Assert.*
import org.junit.Test

class InspectionBeepPlayerTest {
    @Test fun bundledBeepsLoadAndPlayWithoutChangingMediaVolume() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val originalVolume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        lateinit var player: AndroidInspectionBeepPlayer
        instrumentation.runOnMainSync { player = AndroidInspectionBeepPlayer(context) }
        try {
            val deadline = android.os.SystemClock.elapsedRealtime() + 5_000
            var ready = false
            while (!ready && android.os.SystemClock.elapsedRealtime() < deadline) {
                instrumentation.runOnMainSync { ready = player.isReady }
                android.os.SystemClock.sleep(20)
            }
            assertTrue("Both bundled WAVs must load", ready)
            instrumentation.runOnMainSync { player.play(InspectionBeep.EightSeconds) }
            android.os.SystemClock.sleep(500)
            instrumentation.runOnMainSync { player.play(InspectionBeep.TwelveSeconds) }
            android.os.SystemClock.sleep(500)
            assertEquals(originalVolume, audio.getStreamVolume(AudioManager.STREAM_MUSIC))
        } finally {
            instrumentation.runOnMainSync { player.close() }
        }
        assertFalse(player.isReady)
    }
}
