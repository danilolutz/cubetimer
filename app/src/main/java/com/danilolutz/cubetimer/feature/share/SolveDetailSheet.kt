package com.danilolutz.cubetimer.feature.share

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.dp
import com.danilolutz.cubetimer.domain.solve.Solve

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolveDetailSheet(
    solve: Solve,
    sharer: SolveImageSharer,
    isShareRequested: Boolean,
    onShareRequested: () -> Unit,
    onShareFinished: (String?) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Solve) -> Unit = {},
) {
    var draft by remember(solve) { mutableStateOf(solve) }
    var editing by remember(solve.id) { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cardLayer = rememberGraphicsLayer()
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    ShareSolveImageEffect(isShareRequested && !editing, cardLayer, solve, sharer, onShareFinished)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
                SolveShareCard(if (editing) draft else solve, surface, cardLayer)
                if (editing) {
                    ManualPenaltiesEditor(draft) { draft = it }
                    InspectionPenaltySection(draft, editing = true) { draft = it }
                } else {
                    InspectionPenaltySection(solve, editing = false, onChange = {})
                }
                Spacer(Modifier.height(16.dp))
            }
            SolveSheetActions(
                editing = editing,
                busy = isShareRequested,
                changed = draft != solve,
                onShare = onShareRequested,
                onEdit = {
                    draft = solve
                    editing = true
                },
                onClose = onDismiss,
                onCancel = {
                    draft = solve
                    editing = false
                },
                onSave = {
                    onSave(draft)
                    editing = false
                },
            )
        }
    }
}
