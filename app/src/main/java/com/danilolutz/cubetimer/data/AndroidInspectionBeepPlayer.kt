package com.danilolutz.cubetimer.data

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.danilolutz.cubetimer.R
import com.danilolutz.cubetimer.feature.timer.InspectionBeep
import com.danilolutz.cubetimer.feature.timer.InspectionBeepPlayer

class AndroidInspectionBeepPlayer(context: Context) : InspectionBeepPlayer {
    private val pool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build())
        .build()
    private val loadedSamples = mutableSetOf<Int>()
    private var stream = 0
    private var closed = false
    private val samples: Map<InspectionBeep, Int>

    init {
        pool.setOnLoadCompleteListener { _, sample, status ->
            if (!closed && status == 0) loadedSamples.add(sample)
        }
        samples = mapOf(
            InspectionBeep.EightSeconds to pool.load(context, R.raw.inspection_eight, 1),
            InspectionBeep.TwelveSeconds to pool.load(context, R.raw.inspection_twelve, 1),
        )
    }

    val isReady: Boolean get() = !closed && samples.values.all { it in loadedSamples }

    override fun play(beep: InspectionBeep) {
        if (closed) return
        val sample = samples[beep] ?: return
        if (sample !in loadedSamples) return
        stream = pool.play(sample, 1f, 1f, 1, 0, 1f)
    }

    override fun stop() {
        if (!closed && stream != 0) pool.stop(stream)
        stream = 0
    }

    override fun close() {
        if (closed) return
        stop()
        closed = true
        pool.setOnLoadCompleteListener(null)
        pool.release()
        loadedSamples.clear()
    }
}
