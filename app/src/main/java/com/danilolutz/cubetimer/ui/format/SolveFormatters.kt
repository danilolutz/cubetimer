package com.danilolutz.cubetimer.ui.format

import com.danilolutz.cubetimer.domain.solve.Solve
import com.danilolutz.cubetimer.domain.solve.InspectionPenalty

fun Solve.resultText(): String = finalMillis?.let(::formatTime) ?: "DNF"
fun Solve.detailText(): String = buildList {
    add(mode.label)
    durationMillis?.let { add("Raw "+formatTime(it)) }
    when (effectiveAutomatic) {
        InspectionPenalty.PlusTwo -> add("+2 inspection")
        InspectionPenalty.Dnf -> add("DNF inspection")
        InspectionPenalty.None -> Unit
    }
    if (manualPlusTwos > 0) add("+"+(manualPlusTwos * 2)+" manual")
    if (manualDnf) add("DNF manual")
    if (automaticCorrection != null) add("Inspection corrected")
}.joinToString(" · ")
