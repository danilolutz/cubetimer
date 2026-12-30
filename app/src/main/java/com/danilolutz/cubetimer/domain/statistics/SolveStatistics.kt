package com.danilolutz.cubetimer.domain.statistics

import com.danilolutz.cubetimer.domain.solve.Solve

sealed interface StatisticResult {
    data class Time(val millis: Long) : StatisticResult
    data object Dnf : StatisticResult
    data object Unavailable : StatisticResult
}

data class SolveStatistics(
    val count: Int,
    val bestMillis: Long?,
    val averageMillis: Long?,
    val worstMillis: Long?,
    val ao5: StatisticResult,
    val ao12: StatisticResult,
    val bestAo5: StatisticResult,
    val bestAo12: StatisticResult,
) {
    val ao5Millis get() = (ao5 as? StatisticResult.Time)?.millis
    val ao12Millis get() = (ao12 as? StatisticResult.Time)?.millis
    val bestAo5Millis get() = (bestAo5 as? StatisticResult.Time)?.millis
    val bestAo12Millis get() = (bestAo12 as? StatisticResult.Time)?.millis
}

fun calculateSolveStatistics(solves: List<Solve>): SolveStatistics {
    val valid = solves.mapNotNull(Solve::finalMillis)
    return SolveStatistics(
        count = solves.size,
        bestMillis = valid.minOrNull(),
        averageMillis = valid.meanMillis(),
        worstMillis = valid.maxOrNull(),
        ao5 = latest(solves, 5, 1),
        ao12 = latest(solves, 12, 2),
        bestAo5 = best(solves, 5, 1),
        bestAo12 = best(solves, 12, 2),
    )
}

private fun latest(solves: List<Solve>, size: Int, trim: Int): StatisticResult =
    if (solves.size < size) StatisticResult.Unavailable else average(solves.take(size), trim)

private fun best(solves: List<Solve>, size: Int, trim: Int): StatisticResult {
    val windows = solves.windowed(size).map { average(it, trim) }
    return windows.filterIsInstance<StatisticResult.Time>().minByOrNull { it.millis }
        ?: if (windows.isEmpty()) StatisticResult.Unavailable else StatisticResult.Dnf
}

private fun average(solves: List<Solve>, trim: Int): StatisticResult {
    val dnfs = solves.count(Solve::isDnf)
    if (dnfs > trim) return StatisticResult.Dnf
    val times = solves.mapNotNull(Solve::finalMillis).sorted().drop(trim).dropLast(trim - dnfs)
    return times.meanMillis()?.let(StatisticResult::Time) ?: StatisticResult.Unavailable
}
private fun List<Long>.meanMillis(): Long? = if (isEmpty()) null else sum() / size
