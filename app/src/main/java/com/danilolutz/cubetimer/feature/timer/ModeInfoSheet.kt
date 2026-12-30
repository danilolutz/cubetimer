package com.danilolutz.cubetimer.feature.timer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeInfoSheet(onDismiss: () -> Unit, inspectionBeeps: Boolean = true, onInspectionBeepsChanged: (Boolean) -> Unit = {}) {
    ModalBottomSheet(onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp)) {
            ModeHelpSection("Training", listOf(
                "Tap the timer to start immediately, without inspection or hold.",
                "Tap again to stop and save the solve.",
                "Edit penalties from history.",
            ))
            Spacer(Modifier.height(20.dp))
            ModeHelpSection("Official", listOf(
                "Tap the timer to start a 15-second inspection.",
                "The radial turns yellow at 8 seconds and red at 12 seconds of inspection.",
                "Hold for 500 ms until green, then release to start the solve.",
                "Inspection keeps counting during the hold. Releasing early cancels only the preparation.",
                "Starting at 15 seconds adds +2. At 17 seconds, the attempt ends automatically as DNF.",
                "Review automatic penalties and apply manual penalties from history.",
                "Official is practice inspired by WCA rules and does not certify official results.",
            ))
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                    .toggleable(value = inspectionBeeps, role = Role.Switch, onValueChange = onInspectionBeepsChanged),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(end = 16.dp)) {
                    Text("Inspection beeps", style = MaterialTheme.typography.bodyLarge)
                    Text("One beep at 8 seconds, two at 12 seconds.", style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = inspectionBeeps, onCheckedChange = null)
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(androidx.compose.ui.Alignment.End)) { Text("Close") }
        }
    }
}

@Composable
private fun ModeHelpSection(title: String, bullets: List<String>) {
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp).semantics { heading() },
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        bullets.forEach { bullet ->
            Row {
                Text("•", modifier = Modifier.padding(end = 8.dp))
                Text(bullet, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
