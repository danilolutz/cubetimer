package com.danilolutz.cubetimer

import android.graphics.Bitmap
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import android.os.Build
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.danilolutz.cubetimer.domain.solve.InspectionPenalty
import com.danilolutz.cubetimer.domain.solve.Solve
import com.danilolutz.cubetimer.domain.solve.SolveMode
import com.danilolutz.cubetimer.feature.history.HistoryScreen
import com.danilolutz.cubetimer.ui.theme.CubeTimerTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class StatisticsAppearanceTest {
    @get:Rule val compose = createComposeRule()
    @Test fun statisticsAndRowsMatchOriginalLightLayout() = verifyAppearance(false)
    @Test fun statisticsAndRowsMatchOriginalDarkLayout() = verifyAppearance(true)

    private fun verifyAppearance(dark: Boolean) {
        val solves = listOf(
            Solve(12_340, "R U R' U'", 3, manualPlusTwos = 1),
            Solve(20_000, "F R U R' U' F'", 2, mode = SolveMode.Official),
            Solve(null, "U2 R2 F2", 1, mode = SolveMode.Official, automaticPenalty = InspectionPenalty.Dnf),
        )
        var opened: Solve? = null
        compose.setContent {
            val hostView = LocalView.current.rootView
            SideEffect {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) hostView.isForceDarkAllowed = false
            }
            CubeTimerTheme(darkTheme = dark, dynamicColor = false) {
                Surface(Modifier.width(360.dp).height(700.dp), color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground) {
                    HistoryScreen(solves, { opened = it }, {}, {})
                }
            }
        }
        listOf("Best", "Worst", "Mean", "ao5", "ao12", "Solves", "Best ao5", "Best ao12").forEach {
            compose.onNodeWithText(it).assertExists()
        }
        compose.onNodeWithText("DNFs:", substring = true).assertDoesNotExist()
        compose.onNodeWithText("training statistic", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Best valid").assertDoesNotExist()
        compose.onNodeWithText("Raw", substring = true).assertDoesNotExist()
        compose.onAllNodesWithText("0:14.34").assertCountEquals(2)
        compose.onNodeWithText("DNF").assertExists()
        compose.onNodeWithTag("statistics-card").assertHeightIsEqualTo(180.dp)
        solves.forEach { solve ->
            compose.onNodeWithText(solve.scramble).assertHeightIsEqualTo(50.dp)
            compose.onNodeWithText(solve.mode.label + " · " + solve.scramble).assertDoesNotExist()
        }
        val output = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir("training-qa"),
            "statistics-restored-" + (if (dark) "dark" else "light") + ".png")
        output.outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        compose.onNodeWithText(solves.first().scramble).performClick()
        assertEquals(solves.first().id, opened?.id)
    }
}
