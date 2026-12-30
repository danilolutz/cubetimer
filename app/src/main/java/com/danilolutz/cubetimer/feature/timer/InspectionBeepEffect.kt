package com.danilolutz.cubetimer.feature.timer

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.danilolutz.cubetimer.data.AndroidInspectionBeepPlayer
import com.danilolutz.cubetimer.domain.timer.TimerState

@Composable
fun InspectionBeepEffect(viewModel: TimerViewModel) {
    val context = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val controller = remember(lifecycleOwner, scope) {
        InspectionBeepController(scope, AndroidInspectionBeepPlayer(context), SystemClock::elapsedRealtime)
    }
    DisposableEffect(controller, lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, _ ->
            val state = viewModel.state.value
            controller.update(state.timerState as? TimerState.Inspecting, state.inspectionBeeps,
                lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.close()
        }
    }
    LaunchedEffect(controller, viewModel) {
        viewModel.state.collect { state ->
            controller.update(state.timerState as? TimerState.Inspecting, state.inspectionBeeps,
                lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        }
    }
}
