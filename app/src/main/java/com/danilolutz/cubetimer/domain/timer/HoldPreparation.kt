package com.danilolutz.cubetimer.domain.timer

data class HoldPreparation(val startedAtMillis: Long) {
    fun isReady(nowMillis: Long): Boolean = nowMillis - startedAtMillis >= REQUIRED_HOLD_MILLIS

    companion object {
        const val REQUIRED_HOLD_MILLIS = 500L
    }
}
