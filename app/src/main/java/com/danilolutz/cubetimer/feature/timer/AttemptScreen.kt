package com.danilolutz.cubetimer.feature.timer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.danilolutz.cubetimer.domain.timer.*
import com.danilolutz.cubetimer.ui.format.formatTime

fun attemptRadialTone(state: TimerState, elapsedMillis: Long, hold: HoldPreparation?, nowMillis: Long): RadialTone {
    if (state !is TimerState.Inspecting) return RadialTone.Neutral
    if (hold != null) return if (hold.isReady(nowMillis)) RadialTone.Green else RadialTone.Red
    return when (InspectionRules.warningAt(elapsedMillis)) {
        InspectionWarning.None -> RadialTone.Neutral
        InspectionWarning.Caution -> RadialTone.Yellow
        InspectionWarning.Urgent -> RadialTone.Red
    }
}

@Composable
fun AttemptScreen(
    state: TimerState,
    elapsedMillis: Long,
    nowMillis: Long,
    holdPreparation: HoldPreparation?,
    onTap: () -> Unit,
    onHoldStart: (Long) -> Unit,
    onHoldRelease: (Long) -> Unit,
    onHoldCancel: () -> Unit,
) {
    val inspecting = state is TimerState.Inspecting
    val tone = attemptRadialTone(state, elapsedMillis, holdPreparation, nowMillis)
    val interactions = remember { MutableInteractionSource() }
    val gesture = Modifier.inspectionHoldInput(inspecting, onHoldStart, onHoldRelease, onHoldCancel)
    val action = if (inspecting) gesture else Modifier.clickable(
        interactionSource = interactions, indication = null, onClick = onTap)
    Surface(Modifier.fillMaxSize().safeDrawingPadding(), color = MaterialTheme.colorScheme.background) {
        TimerRadial(
            modifier = Modifier.fillMaxSize()
                .semantics { contentDescription = "Attempt timer" }
                .then(action),
            tone = tone,
            circular = true,
        ) {
            Box(Modifier.matchParentSize().clip(CircleShape).indication(interactions, ripple()))
            AttemptReadout(state, elapsedMillis, nowMillis, holdPreparation)
        }
    }
}

@Composable
private fun AttemptReadout(state: TimerState, elapsedMillis: Long, nowMillis: Long, hold: HoldPreparation?) {
    val inspecting = state is TimerState.Inspecting
    val penalized = inspecting && elapsedMillis >= InspectionRules.INSPECTION_LIMIT_MILLIS
    val textColor = LocalContentColor.current
    val time = when {
        penalized -> "+2"
        inspecting -> formatTime(InspectionRules.remainingMillis(elapsedMillis))
        else -> formatTime(elapsedMillis)
    }
    val instruction = when {
        !inspecting -> "Tap to stop"
        hold == null -> "Hold to prepare"
        hold.isReady(nowMillis) -> "Release to start"
        else -> "Keep holding"
    }
    Layout(modifier = Modifier.fillMaxSize().padding(24.dp), content = {
        Text(if (inspecting) "Inspection" else "Solve", style = MaterialTheme.typography.titleLarge, color = textColor)
        Text(time, style = MaterialTheme.typography.displayLarge, textAlign = TextAlign.Center, color = textColor)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(instruction, color = textColor, textAlign = TextAlign.Center)
            if (penalized) {
                Text("Inspection penalty", color = textColor, textAlign = TextAlign.Center)
                Text("DNF in " + formatTime(InspectionRules.remainingUntilDnfMillis(elapsedMillis)), color = textColor)
            }
        }
    }) { measurables, constraints ->
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val title = measurables[0].measure(childConstraints)
        val digits = measurables[1].measure(childConstraints)
        val instructions = measurables[2].measure(childConstraints)
        val gap = 16.dp.roundToPx()
        layout(constraints.maxWidth, constraints.maxHeight) {
            val digitTop = (constraints.maxHeight - digits.height) / 2
            title.placeRelative((constraints.maxWidth - title.width) / 2, digitTop - gap - title.height)
            digits.placeRelative((constraints.maxWidth - digits.width) / 2, digitTop)
            instructions.placeRelative((constraints.maxWidth - instructions.width) / 2, digitTop + digits.height + gap)
        }
    }
}
