package com.danilolutz.cubetimer.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.danilolutz.cubetimer.domain.solve.Solve
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class SharedPreferencesSolveRepositoryTest {
    private val preferences by lazy {
        InstrumentationRegistry.getInstrumentation().targetContext.getSharedPreferences(
            "repository-test-${UUID.randomUUID()}",
            Context.MODE_PRIVATE,
        )
    }

    @Before
    fun setUp() {
        preferences.edit().clear().commit()
    }

    @After
    fun tearDown() {
        preferences.edit().clear().commit()
    }

    @Test
    fun firstUsePreservesLegacyHistory() {
        preferences.edit().putStringSet("solves", setOf("1234|1|R U R' U'")).commit()

        val repository = SharedPreferencesSolveRepository(preferences)

        assertEquals(listOf(Solve(1234, "R U R' U'", 1)), repository.load())
        assertEquals(repository.load(), SharedPreferencesSolveRepository(preferences).load())
    }

    @Test fun migratesV2WithoutLosingTimesOrIdentifiers() {
        preferences.edit().putStringSet("solve_history_v2", setOf("12340|99|R U", "2000|100|F")).commit()
        val repository = SharedPreferencesSolveRepository(preferences)
        val first = repository.load()
        assertEquals(2, first.size)
        assertEquals(2000L, first.first().durationMillis)
        assertEquals(first, SharedPreferencesSolveRepository(preferences).load())
    }

    @Test fun penaltiesAndModeSurviveRemovalOfLegacyVoicePreference() {
        val repository = SharedPreferencesSolveRepository(preferences)
        val corrected = Solve(1000, "U", 1,
            mode = com.danilolutz.cubetimer.domain.solve.SolveMode.Official,
            inspectionMillis = 15_100,
            automaticPenalty = com.danilolutz.cubetimer.domain.solve.InspectionPenalty.PlusTwo,
            automaticCorrection = com.danilolutz.cubetimer.domain.solve.InspectionPenalty.None,
            manualPlusTwos = 2, manualDnf = true)
        val noTime = Solve(null, "F", 2,
            mode = com.danilolutz.cubetimer.domain.solve.SolveMode.Official,
            inspectionMillis = 17_000,
            automaticPenalty = com.danilolutz.cubetimer.domain.solve.InspectionPenalty.Dnf)
        repository.save(listOf(noTime, corrected))
        repository.saveMode(com.danilolutz.cubetimer.domain.solve.SolveMode.Official)
        preferences.edit().putBoolean("inspection_sound", true).commit()
        val reloaded = SharedPreferencesSolveRepository(preferences)
        assertEquals(listOf(noTime, corrected), reloaded.load())
        assertEquals(com.danilolutz.cubetimer.domain.solve.SolveMode.Official, reloaded.loadMode())
        assertFalse(preferences.contains("inspection_sound"))
    }

    @Test fun beepPreferenceUsesNewKeyAndPreservesHistoryAndMode() {
        val repository = SharedPreferencesSolveRepository(preferences)
        val solve = Solve(1234, "U", 1)
        repository.save(listOf(solve))
        repository.saveMode(com.danilolutz.cubetimer.domain.solve.SolveMode.Official)
        org.junit.Assert.assertTrue(repository.loadInspectionBeeps())
        repository.saveInspectionBeeps(false)
        preferences.edit().putBoolean("inspection_sound", true).commit()
        val restored = SharedPreferencesSolveRepository(preferences)
        assertFalse(restored.loadInspectionBeeps())
        assertFalse(preferences.contains("inspection_sound"))
        assertEquals(listOf(solve), restored.load())
        assertEquals(com.danilolutz.cubetimer.domain.solve.SolveMode.Official, restored.loadMode())
        restored.saveInspectionBeeps(true)
        org.junit.Assert.assertTrue(SharedPreferencesSolveRepository(preferences).loadInspectionBeeps())
    }

    @Test
    fun keepsOnlyTheMostRecentTwoHundredSolves() {
        val repository = SharedPreferencesSolveRepository(preferences)
        val solves = (1L..201L).map { Solve(it, "U", it) }

        repository.save(solves)

        assertEquals(200, repository.load().size)
        assertEquals(200L, repository.load().first().completedAtMillis)
    }
}
