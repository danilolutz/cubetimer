package com.danilolutz.cubetimer.feature.timer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR
import com.danilolutz.cubetimer.domain.solve.SolveMode
@Composable
internal fun ModeSelector(
    mode: SolveMode,
    onModeChanged: (SolveMode) -> Unit,
    onHelp: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val visualHeight = with(LocalDensity.current) { 32.dp.toPx() }
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier.weight(1f).fillMaxHeight().selectableGroup().testTag("mode-selector")
                .drawBehind {
                    val height = 32.dp.toPx()
                    val top = (size.height - height) / 2
                    val half = size.width / 2
                    val radius = CornerRadius(height / 2)
                    drawRoundRect(colors.surfaceVariant.copy(alpha = 0.35f), Offset(0f, top), Size(size.width, height), radius)
                    val outline = Path().apply {
                        addRoundRect(RoundRect(Rect(0f, top, size.width, top + height), radius))
                    }
                    clipPath(outline) {
                        drawRect(colors.secondaryContainer,
                            Offset(if (mode == SolveMode.Training) 0f else half, top), Size(half, height))
                    }
                    drawRoundRect(colors.outlineVariant, Offset(0f, top), Size(size.width, height), radius,
                        style = Stroke(1.dp.toPx()))
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SolveMode.entries.forEach { item ->
                val interactions = remember { MutableInteractionSource() }
                val feedbackShape = remember(item, visualHeight) {
                    GenericShape { size, _ ->
                        val top = (size.height - visualHeight) / 2
                        val round = CornerRadius(visualHeight / 2)
                        val square = CornerRadius.Zero
                        addRoundRect(RoundRect(0f, top, size.width, top + visualHeight,
                            topLeftCornerRadius = if (item == SolveMode.Training) round else square,
                            bottomLeftCornerRadius = if (item == SolveMode.Training) round else square,
                            topRightCornerRadius = if (item == SolveMode.Official) round else square,
                            bottomRightCornerRadius = if (item == SolveMode.Official) round else square))
                    }
                }
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .selectable(selected = mode == item, role = Role.RadioButton,
                            interactionSource = interactions, indication = null,
                            onClick = { onModeChanged(item) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.matchParentSize().clip(feedbackShape).indication(interactions, ripple()))
                    Box(Modifier.padding(horizontal = 12.dp)) {
                        ModeLabel(item.label, selected = mode == item)
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        IconButton(onClick = onHelp, modifier = Modifier.size(48.dp)) {
            Icon(painterResource(LucideR.drawable.lucide_ic_info),
                contentDescription = "About timer modes",
                modifier = Modifier.size(16.dp), tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun ModeLabel(text: String, selected: Boolean) {
    Text(text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium,
        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1)
}
