package com.danilolutz.cubetimer.feature.timer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danilolutz.cubetimer.domain.timer.TimerState
import com.danilolutz.cubetimer.domain.solve.Solve
import com.danilolutz.cubetimer.domain.solve.SolveMode
import com.danilolutz.cubetimer.ui.format.resultText
import com.danilolutz.cubetimer.ui.cube.CubeMap
import com.danilolutz.cubetimer.ui.cube.cubeColorsFor

@Composable
fun TimerScreen(
    scramble: String,
    elapsedMillis: Long,
    timerState: TimerState,
    isReady: Boolean,
    onToggleTimer: () -> Unit,
    modifier: Modifier = Modifier,
    mode: SolveMode = SolveMode.Training,
    onModeChanged: (SolveMode) -> Unit = {},
    onHelp: () -> Unit = {},
    lastSolve: Solve? = null,
) {
    val cubeColors = remember(scramble) { cubeColorsFor(scramble) }
    BoxWithConstraints(modifier.fillMaxSize().testTag("timer-screen")) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewportHeight)
                .height(IntrinsicSize.Min)
                .padding(horizontal = SCREEN_PADDING),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(SCREEN_PADDING))
            ModeSelector(mode, onModeChanged, onHelp)
            Spacer(Modifier.height(16.dp))
            Text(
                text = scramble,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
                minLines = SCRAMBLE_LINES,
            )
            CubeMap(cubeColors, Modifier.padding(vertical = CUBE_VERTICAL_PADDING))
            TimerReadout(
                elapsedMillis = elapsedMillis,
                result = lastSolve?.resultText(),
                isRunning = timerState is TimerState.Running,
                enabled = isReady,
                onToggleTimer = onToggleTimer,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 160.dp)
                    .testTag("timer-area"),
            )
        }
    }
}

@Composable
private fun TimerReadout(
    result: String? = null,
    elapsedMillis: Long,
    isRunning: Boolean,
    enabled: Boolean,
    onToggleTimer: () -> Unit,
    modifier: Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    TimerRadial(
        modifier = modifier.clickable(interactionSource = interactionSource, indication = null,
            enabled = enabled, onClick = onToggleTimer),
    ) {
        Box(Modifier.matchParentSize().clip(CircleShape).indication(interactionSource, ripple()))
        Column(
            modifier = Modifier.padding(horizontal = 30.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (result == null) TimerDigits(elapsedMillis) else Text(result, style = MaterialTheme.typography.displayLarge)
            Text(
                text = if (isRunning) "Tap to stop" else "Tap to start",
                modifier = Modifier.padding(top = 14.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TimerDigits(elapsedMillis: Long) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = "%d:".format(elapsedMillis / MILLIS_PER_MINUTE),
            fontSize = 56.sp,
            fontWeight = FontWeight.Light,
        )
        Text(
            text = "%02d".format((elapsedMillis / MILLIS_PER_SECOND) % SECONDS_PER_MINUTE),
            fontSize = 56.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = ".%02d".format((elapsedMillis % MILLIS_PER_SECOND) / MILLIS_PER_CENTISECOND),
            fontSize = 24.sp,
            modifier = Modifier.padding(bottom = 7.dp),
        )
    }
}

private const val SCRAMBLE_LINES = 2
private const val MILLIS_PER_CENTISECOND = 10
private const val MILLIS_PER_SECOND = 1_000
private const val SECONDS_PER_MINUTE = 60
private const val MILLIS_PER_MINUTE = MILLIS_PER_SECOND * SECONDS_PER_MINUTE
private val SCREEN_PADDING = 20.dp
private val CUBE_VERTICAL_PADDING = 22.dp
