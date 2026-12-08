package com.android.sonokit.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

import com.android.sonokit.data.db.EqPresetEntity
import com.android.sonokit.dsp.EqFrequencies
import kotlin.math.roundToInt

@Composable
fun Peq31BandView(
    bandGains: List<Float>,
    allPresets: List<EqPresetEntity>,
    activePreset: EqPresetEntity?,
    onBandGainChange: (Int, Float) -> Unit,
    onApplyPreset: (EqPresetEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var isDropdownExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Row: Title & Preset Selector Dropdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "31-Band Parametric EQ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ISO 1/3 Octave Frequencies (20Hz - 20kHz)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        OutlinedButton(
                            onClick = { isDropdownExpanded = true },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = activePreset?.name ?: "Presets",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        DropdownMenu(
                            expanded = isDropdownExpanded,
                            onDismissRequest = { isDropdownExpanded = false }
                        ) {
                            allPresets.forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(preset.name) },
                                    onClick = {
                                        onApplyPreset(preset)
                                        isDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = {
                            val flatGains = List(31) { 0.0f }
                            flatGains.forEachIndexed { idx, gain -> onBandGainChange(idx, gain) }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset EQ",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 31 Vertical Band Sliders
            val safeGains = if (bandGains.size >= 31) bandGains else bandGains + List(31 - bandGains.size) { 0.0f }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(EqFrequencies.BANDS_31) { index, freqHz ->
                    val gain = safeGains.getOrElse(index) { 0.0f }
                    BandGainColumn(
                        bandIndex = index,
                        frequencyHz = freqHz,
                        gainDb = gain,
                        onGainChange = { newGain -> onBandGainChange(index, newGain) }
                    )
                }
            }
        }
    }
}

@Composable
fun BandGainColumn(
    bandIndex: Int,
    frequencyHz: Float,
    gainDb: Float,
    onGainChange: (Float) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(42.dp)
    ) {
        // Gain Text Display
        Text(
            text = if (gainDb > 0) "+%.1f".format(gainDb) else "%.1f".format(gainDb),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (gainDb != 0f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Vertical Slider Control
        InteractiveVerticalSlider(
            value = gainDb,
            onValueChange = onGainChange,
            valueRange = -12.0f..12.0f,
            modifier = Modifier.height(180.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Frequency Label
        Text(
            text = formatFreq(frequencyHz),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun InteractiveVerticalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier
) {
    var componentHeightPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }

    val rangeLength = valueRange.endInclusive - valueRange.start
    val normalizedFraction = ((value - valueRange.start) / rangeLength).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .width(36.dp)
            .onGloballyPositioned { coordinates ->
                if (coordinates.size.height > 0) {
                    componentHeightPx = coordinates.size.height.toFloat()
                }
            }
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val fraction = (1f - (offset.y / componentHeightPx)).coerceIn(0f, 1f)
                    val newValue = valueRange.start + (fraction * rangeLength)
                    onValueChange((newValue * 10).roundToInt() / 10f)
                }
            }
            .pointerInput(valueRange) {
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onDrag = { change, _ ->
                        change.consume()
                        val fraction = (1f - (change.position.y / componentHeightPx)).coerceIn(0f, 1f)
                        val newValue = valueRange.start + (fraction * rangeLength)
                        onValueChange((newValue * 10).roundToInt() / 10f)
                    }
                )
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        // Track background
        Box(
            modifier = Modifier
                .width(6.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        )

        // Center 0 dB marker
        val centerFraction = ((0f - valueRange.start) / rangeLength).coerceIn(0f, 1f)
        val centerOffsetY = componentHeightPx * (1f - centerFraction)
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(2.dp)
                .offset { IntOffset(0, -centerOffsetY.roundToInt()) }
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
        )

        // Filled active track
        val activeHeight = componentHeightPx * normalizedFraction
        Box(
            modifier = Modifier
                .width(6.dp)
                .height((activeHeight / (componentHeightPx / 180f)).dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
        )

        // Slider Thumb
        val thumbOffsetY = componentHeightPx * (1f - normalizedFraction)
        Box(
            modifier = Modifier
                .offset { IntOffset(0, -thumbOffsetY.roundToInt() + 10) }
                .size(20.dp)
                .clip(CircleShape)
                .background(if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        )
    }
}

private fun formatFreq(freqHz: Float): String {
    return if (freqHz >= 1000f) {
        val k = freqHz / 1000f
        if (k % 1f == 0f) "${k.toInt()}k" else "${k}k"
    } else {
        if (freqHz % 1f == 0f) "${freqHz.toInt()}" else "$freqHz"
    }
}
