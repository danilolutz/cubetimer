package com.danilolutz.cubetimer.data

import android.content.SharedPreferences
import androidx.core.content.edit
import com.danilolutz.cubetimer.domain.solve.Solve
import com.danilolutz.cubetimer.domain.solve.SolveMode
import com.danilolutz.cubetimer.domain.solve.InspectionPenalty
import com.danilolutz.cubetimer.feature.timer.SolveRepository
import org.json.JSONObject

class SharedPreferencesSolveRepository(private val preferences: SharedPreferences) : SolveRepository {
    init {
        if (preferences.contains("inspection_sound")) {
            preferences.edit { remove("inspection_sound") }
        }
        if (!preferences.contains(KEY)) {
            val legacyEntries = preferences.getStringSet("solve_history_v2", null)
                ?: preferences.getStringSet("solves", emptySet()).orEmpty()
            val solves = legacyEntries.mapNotNull(::decodeLegacy).sortedByDescending(Solve::completedAtMillis)
            save(solves)
        }
    }
    override fun load(): List<Solve> = preferences.getStringSet(KEY, emptySet()).orEmpty()
        .mapNotNull { runCatching { decode(JSONObject(it)) }.getOrNull() }
        .sortedByDescending(Solve::completedAtMillis).take(MAX_SOLVES)

    override fun save(solves: List<Solve>) {
        preferences.edit { putStringSet(KEY, solves.take(MAX_SOLVES).map(::encode).toSet()) }
    }
    override fun loadMode(): SolveMode = runCatching {
        SolveMode.valueOf(preferences.getString(MODE_KEY, SolveMode.Training.name).orEmpty())
    }.getOrDefault(SolveMode.Training)
    override fun saveMode(mode: SolveMode) {
        preferences.edit { putString(MODE_KEY, mode.name) }
    }

    override fun loadInspectionBeeps(): Boolean = preferences.getBoolean(BEEPS_KEY, true)

    override fun saveInspectionBeeps(enabled: Boolean) {
        preferences.edit { putBoolean(BEEPS_KEY, enabled) }
    }

    private fun encode(solve: Solve): String = JSONObject().apply {
        put("id", solve.id)
        put("duration", solve.durationMillis ?: JSONObject.NULL)
        put("scramble", solve.scramble)
        put("completed", solve.completedAtMillis)
        put("mode", solve.mode.name)
        put("inspection", solve.inspectionMillis ?: JSONObject.NULL)
        put("automatic", solve.automaticPenalty.name)
        put("correction", solve.automaticCorrection?.name ?: JSONObject.NULL)
        put("plusTwos", solve.manualPlusTwos)
        put("dnf", solve.manualDnf)
    }.toString()
    private fun decode(record: JSONObject) = Solve(
        durationMillis = if (record.isNull("duration")) null else record.getLong("duration"),
        scramble = record.getString("scramble"),
        completedAtMillis = record.getLong("completed"),
        id = record.getString("id"),
        mode = SolveMode.valueOf(record.getString("mode")),
        inspectionMillis = if (record.isNull("inspection")) null else record.getLong("inspection"),
        automaticPenalty = InspectionPenalty.valueOf(record.getString("automatic")),
        automaticCorrection = if (record.isNull("correction")) null else InspectionPenalty.valueOf(record.getString("correction")),
        manualPlusTwos = record.getInt("plusTwos"),
        manualDnf = record.getBoolean("dnf"),
    )
    private fun decodeLegacy(value: String): Solve? = runCatching {
        val parts = value.split('|', limit = 3)
        Solve(parts[0].toLong(), parts[2], parts[1].toLong())
    }.getOrNull()
    private companion object {
        const val KEY = "solve_history_v3"
        const val BEEPS_KEY = "inspection_beeps"
        const val MODE_KEY = "timer_mode"
        const val MAX_SOLVES = 200
    }
}
