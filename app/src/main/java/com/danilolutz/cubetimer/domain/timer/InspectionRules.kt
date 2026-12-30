package com.danilolutz.cubetimer.domain.timer

import com.danilolutz.cubetimer.domain.solve.InspectionPenalty

enum class InspectionWarning { None, Caution, Urgent }

object InspectionRules {
    const val INSPECTION_LIMIT_MILLIS = 15_000L
    const val DNF_AT_MILLIS = 17_000L
    const val YELLOW_AT_MILLIS = 8_000L
    const val RED_AT_MILLIS = 12_000L

    fun warningAt(elapsedMillis: Long): InspectionWarning = when {
        elapsedMillis >= RED_AT_MILLIS -> InspectionWarning.Urgent
        elapsedMillis >= YELLOW_AT_MILLIS -> InspectionWarning.Caution
        else -> InspectionWarning.None
    }

    fun penaltyAt(elapsedMillis: Long): InspectionPenalty = when {
        elapsedMillis >= DNF_AT_MILLIS -> InspectionPenalty.Dnf
        elapsedMillis >= INSPECTION_LIMIT_MILLIS -> InspectionPenalty.PlusTwo
        else -> InspectionPenalty.None
    }

    fun remainingUntilDnfMillis(elapsedMillis: Long): Long =
        (DNF_AT_MILLIS - elapsedMillis).coerceAtLeast(0)

    fun remainingMillis(elapsedMillis: Long): Long =
        (INSPECTION_LIMIT_MILLIS - elapsedMillis).coerceAtLeast(0)
}
