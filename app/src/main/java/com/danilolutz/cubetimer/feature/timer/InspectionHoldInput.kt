package com.danilolutz.cubetimer.feature.timer

import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.unit.IntSize

@Composable
internal fun Modifier.inspectionHoldInput(
    inspecting: Boolean,
    onStart: (Long) -> Unit,
    onRelease: (Long) -> Unit,
    onCancel: () -> Unit,
): Modifier {
    val start by rememberUpdatedState(onStart)
    val release by rememberUpdatedState(onRelease)
    val cancel by rememberUpdatedState(onCancel)
    if (!inspecting) return this
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            down.consume()
            var released = false
            start(eventElapsedMillis(down.uptimeMillis))
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val pointer = event.holdPointer(down.id, size) ?: break
                    if (!pointer.pressed) {
                        event.changes.forEach { it.consume() }
                        released = true
                        release(eventElapsedMillis(pointer.uptimeMillis))
                        break
                    }
                    event.changes.forEach { it.consume() }
                }
            } finally {
                if (!released) cancel()
            }
        }
    }
}

private fun eventElapsedMillis(uptimeMillis: Long): Long =
    uptimeMillis + SystemClock.elapsedRealtime() - SystemClock.uptimeMillis()

private fun PointerEvent.holdPointer(id: PointerId, bounds: IntSize): PointerInputChange? {
    if (changes.count { it.pressed } > 1) return null
    return changes.find { it.id == id }?.takeUnless { it.isConsumed || it.isOutside(bounds) }
}

private fun PointerInputChange.isOutside(bounds: IntSize): Boolean =
    position.x < 0 || position.x > bounds.width || position.y < 0 || position.y > bounds.height
