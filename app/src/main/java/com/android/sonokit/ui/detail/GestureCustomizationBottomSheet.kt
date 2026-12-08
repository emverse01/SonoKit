package com.android.sonokit.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Gesture Customization Bottom Sheet.
 * Allows action assignment for Single Tap, Double Tap, Triple Tap, and Press-and-Hold gestures
 * for Left and Right earbuds.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GestureCustomizationBottomSheet(
    onDismissRequest: () -> Unit,
    onGestureActionChanged: (earbudSide: String, gestureType: String, action: String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedEarbud by remember { mutableStateOf("Left Earbud") }

    var singleTapAction by remember { mutableStateOf("Play / Pause") }
    var doubleTapAction by remember { mutableStateOf("Next Track") }
    var tripleTapAction by remember { mutableStateOf("Previous Track") }
    var pressHoldAction by remember { mutableStateOf("ANC Toggle") }

    val tapActions = listOf("Play / Pause", "Next Track", "Previous Track", "Voice Assistant", "ANC Toggle", "Volume Up", "Volume Down", "None")
    val holdActions = listOf("ANC Toggle", "Voice Assistant", "Volume Trim", "Off")

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Gesture Customization",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismissRequest) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Earbud Selection Filter Chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Left Earbud", "Right Earbud").forEach { side ->
                    val isSelected = selectedEarbud == side
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedEarbud = side },
                        label = { Text(side, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Single Tap Gesture
            GesturePickerSection(
                title = "Single Tap Action",
                selectedAction = singleTapAction,
                options = tapActions,
                onActionSelected = {
                    singleTapAction = it
                    onGestureActionChanged(selectedEarbud, "Single Tap", it)
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Double Tap Gesture
            GesturePickerSection(
                title = "Double Tap Action",
                selectedAction = doubleTapAction,
                options = tapActions,
                onActionSelected = {
                    doubleTapAction = it
                    onGestureActionChanged(selectedEarbud, "Double Tap", it)
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Triple Tap Gesture
            GesturePickerSection(
                title = "Triple Tap Action",
                selectedAction = tripleTapAction,
                options = tapActions,
                onActionSelected = {
                    tripleTapAction = it
                    onGestureActionChanged(selectedEarbud, "Triple Tap", it)
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Press & Hold Gesture
            GesturePickerSection(
                title = "Press & Hold Action",
                selectedAction = pressHoldAction,
                options = holdActions,
                onActionSelected = {
                    pressHoldAction = it
                    onGestureActionChanged(selectedEarbud, "Press & Hold", it)
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Gesture Config", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GesturePickerSection(
    title: String,
    selectedAction: String,
    options: List<String>,
    onActionSelected: (String) -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { action ->
                val isSelected = selectedAction == action
                FilterChip(
                    selected = isSelected,
                    onClick = { onActionSelected(action) },
                    label = { Text(action, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}
