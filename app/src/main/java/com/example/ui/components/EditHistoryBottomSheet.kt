package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.history.EditOperationCategory
import com.example.ui.history.HistoryEntrySummary
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TealTransition
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletEffect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditHistoryBottomSheet(
    undoEntries: List<HistoryEntrySummary>,
    redoEntries: List<HistoryEntrySummary>,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onJumpToUndoStep: (Int) -> Unit,
    onJumpToRedoStep: (Int) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hasAnyHistory = undoEntries.isNotEmpty() || redoEntries.isNotEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CyanLaser.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = CyanAccentText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.history_sheet_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Tap any step to revert or reapply",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                if (hasAnyHistory) {
                    OutlinedButton(
                        onClick = onClearHistory,
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("history_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = null,
                            tint = RoseTrim,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.history_clear),
                            style = MaterialTheme.typography.labelMedium,
                            color = RoseTrim
                        )
                    }
                }
            }

            // Quick Undo / Redo Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onUndo,
                    enabled = undoEntries.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue,
                        contentColor = Color.White,
                        disabledContainerColor = StudioCard,
                        disabledContentColor = TextMuted
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("history_sheet_undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Undo",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onRedo,
                    enabled = redoEntries.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("history_sheet_redo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Redo,
                        contentDescription = null,
                        tint = if (redoEntries.isNotEmpty()) CyanAccentText else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Redo",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (redoEntries.isNotEmpty()) TextPrimary else TextMuted,
                        maxLines = 1
                    )
                }
            }

            if (!hasAnyHistory) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioElevated)
                        .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = stringResource(R.string.history_empty_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.history_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (redoEntries.isNotEmpty()) {
                        item(key = "redo_header") {
                            Text(
                                text = stringResource(R.string.history_redo_section),
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccentText,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                            )
                        }
                        // Show future redo steps furthest-first so the next redo sits right above Current State
                        val reversedRedo = redoEntries.asReversed()
                        itemsIndexed(
                            items = reversedRedo,
                            key = { idx, entry -> "redo_${entry.id}_$idx" }
                        ) { idx, entry ->
                            val stepsForward = reversedRedo.size - idx
                            HistoryStepRow(
                                entry = entry,
                                badgeLabel = "Redo $stepsForward",
                                isFuture = true,
                                tag = "history_redo_row_$stepsForward",
                                onClick = { onJumpToRedoStep(stepsForward) }
                            )
                        }
                    }

                    // Current timeline position marker
                    item(key = "current_state_marker") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = EmeraldChroma.copy(alpha = 0.5f)
                            )
                            Text(
                                text = stringResource(R.string.history_current_state),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldChroma,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(EmeraldChroma.copy(alpha = 0.16f))
                                    .border(1.dp, EmeraldChroma.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = EmeraldChroma.copy(alpha = 0.5f)
                            )
                        }
                    }

                    if (undoEntries.isNotEmpty()) {
                        item(key = "undo_header") {
                            Text(
                                text = stringResource(R.string.history_undo_section),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                            )
                        }
                        itemsIndexed(
                            items = undoEntries,
                            key = { idx, entry -> "undo_${entry.id}_$idx" }
                        ) { idx, entry ->
                            val stepsBack = idx + 1
                            HistoryStepRow(
                                entry = entry,
                                badgeLabel = if (stepsBack == 1) "Revert" else "Revert $stepsBack",
                                isFuture = false,
                                tag = "history_undo_row_$stepsBack",
                                onClick = { onJumpToUndoStep(stepsBack) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryStepRow(
    entry: HistoryEntrySummary,
    badgeLabel: String,
    isFuture: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val (icon, accent) = categoryVisuals(entry.category)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isFuture) StudioCard.copy(alpha = 0.55f) else StudioElevated)
            .border(
                width = 1.dp,
                color = if (isFuture) StudioBorder.copy(alpha = 0.6f) else accent.copy(alpha = 0.35f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = if (isFuture) 0.12f else 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = entry.category.label,
                tint = if (isFuture) accent.copy(alpha = 0.65f) else accent,
                modifier = Modifier.size(16.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.actionLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isFuture) TextSecondary else TextPrimary,
                fontWeight = if (isFuture) FontWeight.Normal else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${entry.category.label} • @ ${formatTimecode(entry.playheadMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1
            )
        }

        Text(
            text = badgeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (isFuture) CyanAccentText else accent,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(StudioCard)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun categoryVisuals(category: EditOperationCategory): Pair<ImageVector, Color> = when (category) {
    EditOperationCategory.SPLIT -> Icons.Filled.ContentCut to CyanAccentText
    EditOperationCategory.TRIM -> Icons.Filled.Tune to RoseTrim
    EditOperationCategory.TRANSITION -> Icons.Filled.CompareArrows to TealTransition
    EditOperationCategory.EFFECT -> Icons.Filled.AutoFixHigh to VioletEffect
    EditOperationCategory.AUDIO -> Icons.Filled.MusicNote to Color(0xFFDB2777)
    EditOperationCategory.CLIP -> Icons.Filled.Movie to ElectricBlue
    EditOperationCategory.GENERAL -> Icons.Filled.Edit to AmberSpeed
}
