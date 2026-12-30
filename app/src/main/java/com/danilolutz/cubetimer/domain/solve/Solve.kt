package com.danilolutz.cubetimer.domain.solve

import java.util.UUID

enum class SolveMode(val label: String) { Training("Training"), Official("Official") }
enum class InspectionPenalty { None, PlusTwo, Dnf }

data class Solve(
    val durationMillis: Long?,
    val scramble: String,
    val completedAtMillis: Long,
    val id: String = UUID.nameUUIDFromBytes("$completedAtMillis|$scramble|$durationMillis".toByteArray()).toString(),
    val mode: SolveMode = SolveMode.Training,
    val inspectionMillis: Long? = null,
    val automaticPenalty: InspectionPenalty = InspectionPenalty.None,
    val automaticCorrection: InspectionPenalty? = null,
    val manualPlusTwos: Int = 0,
    val manualDnf: Boolean = false,
) {
    init {
        require(durationMillis == null || durationMillis >= 0)
        require(inspectionMillis == null || inspectionMillis >= 0)
        require(manualPlusTwos in 0..100)
    }
    val effectiveAutomatic: InspectionPenalty get() = automaticCorrection ?: automaticPenalty
    val isDnf: Boolean get() = durationMillis == null || manualDnf || effectiveAutomatic == InspectionPenalty.Dnf
    val addedMillis: Long get() = manualPlusTwos * 2_000L + if (effectiveAutomatic == InspectionPenalty.PlusTwo) 2_000L else 0L
    val finalMillis: Long? get() = if (isDnf) null else durationMillis?.plus(addedMillis)
}
