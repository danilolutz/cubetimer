package com.danilolutz.cubetimer.feature.share

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.danilolutz.cubetimer.domain.solve.InspectionPenalty
import com.danilolutz.cubetimer.domain.solve.Solve
import com.danilolutz.cubetimer.ui.cube.CubeMap
import com.danilolutz.cubetimer.ui.cube.cubeColorsFor
import com.danilolutz.cubetimer.ui.format.formatSolveDateTime
import com.danilolutz.cubetimer.ui.format.formatTime
import com.danilolutz.cubetimer.ui.format.resultText

@Composable
internal fun SolveShareCard(solve: Solve, surface: Color, layer: GraphicsLayer) {
    Column(Modifier.fillMaxWidth().testTag("solve-share-card").drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
    }.background(surface).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(solve.mode.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(solve.resultText(), Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        SolvePenaltySummary(solve)
        Text(formatSolveDateTime(solve.completedAtMillis), Modifier.fillMaxWidth().padding(top = 8.dp),
            textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(solve.scramble, Modifier.padding(top = 12.dp), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall)
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 18.dp), contentAlignment = Alignment.Center) {
            val stickerSize = minOf(20.dp, (maxWidth - 8.dp) / 12f)
            CubeMap(cubeColorsFor(solve.scramble), stickerSize = stickerSize)
        }
    }
}

@Composable
private fun SolvePenaltySummary(solve: Solve) {
    if (solve.addedMillis == 0L && !solve.isDnf) return
    solve.durationMillis?.let {
        Text("Raw " + formatTime(it), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val penalties = buildList {
        when (solve.effectiveAutomatic) {
            InspectionPenalty.PlusTwo -> add("+2 inspection")
            InspectionPenalty.Dnf -> add("DNF inspection")
            InspectionPenalty.None -> Unit
        }
        if (solve.manualPlusTwos > 0) add("+${solve.manualPlusTwos * 2} manual")
        if (solve.manualDnf) add("DNF manual")
        if (solve.durationMillis == null) add("No solve time recorded")
    }
    if (penalties.isNotEmpty()) Text(penalties.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
