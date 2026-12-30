package com.danilolutz.cubetimer.feature.share

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.danilolutz.cubetimer.domain.solve.InspectionPenalty
import com.danilolutz.cubetimer.domain.solve.Solve
import com.danilolutz.cubetimer.ui.format.formatSolveDialogTime

@Composable
internal fun ManualPenaltiesEditor(solve: Solve, onChange: (Solve) -> Unit) {
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Additional time", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            TextButton(enabled = solve.manualPlusTwos > 0,
                modifier = Modifier.semantics { contentDescription = "Remove 2 seconds" },
                onClick = { onChange(solve.copy(manualPlusTwos = solve.manualPlusTwos - 1)) }) { Text("−") }
            Text("${solve.manualPlusTwos * 2} s", style = MaterialTheme.typography.titleMedium)
            TextButton(enabled = solve.manualPlusTwos < 100,
                modifier = Modifier.semantics { contentDescription = "Add 2 seconds" },
                onClick = { onChange(solve.copy(manualPlusTwos = solve.manualPlusTwos + 1)) }) { Text("+") }
        }
        val canToggleDnf = solve.durationMillis != null && solve.effectiveAutomatic != InspectionPenalty.Dnf
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = solve.isDnf, enabled = canToggleDnf, role = Role.Switch,
                onValueChange = { onChange(solve.copy(manualDnf = it)) }),
            verticalAlignment = Alignment.CenterVertically) {
            Text("DNF", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = solve.isDnf, enabled = canToggleDnf, onCheckedChange = null)
        }
        when {
            solve.durationMillis == null -> Text("No solve time was recorded. This attempt remains DNF.",
                style = MaterialTheme.typography.bodySmall)
            !canToggleDnf -> Text("DNF comes from inspection. Use Correct to change it.",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun InspectionPenaltySection(solve: Solve, editing: Boolean, onChange: (Solve) -> Unit) {
    val inspection = solve.inspectionMillis ?: return
    var expanded by remember(solve.id, editing) { mutableStateOf(false) }
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Inspection · " + formatSolveDialogTime(inspection) + " s", style = MaterialTheme.typography.bodyMedium)
                val corrected = if (solve.automaticCorrection != null) " · corrected" else ""
                Text(solve.effectiveAutomatic.label() + corrected, style = MaterialTheme.typography.labelLarge)
            }
            if (editing) TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Done" else "Correct") }
        }
        if (editing && expanded) InspectionCorrectionOptions(solve, onChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InspectionCorrectionOptions(solve: Solve, onChange: (Solve) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        InspectionPenalty.entries.forEach { penalty ->
            FilterChip(selected = solve.effectiveAutomatic == penalty,
                enabled = solve.durationMillis != null || penalty == InspectionPenalty.Dnf,
                onClick = { onChange(solve.copy(automaticCorrection = penalty.takeUnless { it == solve.automaticPenalty })) },
                label = { Text(penalty.label()) })
        }
    }
    Text("Original: " + solve.automaticPenalty.label(), style = MaterialTheme.typography.bodySmall)
    if (solve.automaticCorrection != null) {
        TextButton(enabled = solve.durationMillis != null || solve.automaticPenalty == InspectionPenalty.Dnf,
            onClick = { onChange(solve.copy(automaticCorrection = null)) }) { Text("Restore original") }
    }
}

internal fun InspectionPenalty.label(): String = when (this) {
    InspectionPenalty.None -> "OK"
    InspectionPenalty.PlusTwo -> "+2"
    InspectionPenalty.Dnf -> "DNF"
}
