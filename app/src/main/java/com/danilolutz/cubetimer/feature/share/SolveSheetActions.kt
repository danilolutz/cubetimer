package com.danilolutz.cubetimer.feature.share

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun SolveSheetActions(
    editing: Boolean,
    busy: Boolean,
    changed: Boolean,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onClose: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) {
        if (editing) {
            TextButton(onClick = onCancel) { Text("Cancel") }
            Button(onClick = onSave, enabled = changed) { Text("Save") }
        } else {
            TextButton(onClick = onShare, enabled = !busy,
                modifier = Modifier.weight(1f).semantics { contentDescription = "Share solve" }) {
                Text("Share")
            }
            TextButton(onClick = onEdit, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Edit") }
            TextButton(onClick = onClose, modifier = Modifier.weight(1f)) { Text("Close") }
        }
    }
}
