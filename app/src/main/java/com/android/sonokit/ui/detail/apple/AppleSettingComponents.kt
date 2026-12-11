package com.android.sonokit.ui.detail.apple

import android.annotation.SuppressLint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.NoiseControlOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.android.sonokit.driver.AirPodPlacementState
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.BatteryState
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun AppleSectionHeader(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(horizontal = 8.dp, vertical = 6.dp)
    )
}

@Composable
fun AppleSectionFooter(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 8.dp, vertical = 6.dp)
    )
}

@Composable
fun AppleGroupedSection(
    title: String? = null,
    footer: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (title != null) {
            AppleSectionHeader(title)
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
        if (footer != null) {
            AppleSectionFooter(footer)
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun AppleRowDivider(startPaddingDp: Int = 16) {
    HorizontalDivider(
        thickness = 2.dp,
        color = MaterialTheme.colorScheme.surface
    )
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun AppleNavigationRow(
    title: String,
    value: String? = null,
    subtitle: String? = null,
    leadingBadgeColor: Color? = null,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    showChevron: Boolean = true,
    selected: Boolean? = null,
    isMultiSelect: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalAppleColors.current
    val haptics = LocalHapticFeedback.current
    val rowBg = if (selected == true) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(rowBg)
            .then(
                if (onClick != null && enabled) {
                    Modifier.clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = colors.onIconContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (value != null && value.isNotEmpty()) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (selected != null) {
            Spacer(modifier = Modifier.width(8.dp))
            if (isMultiSelect) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = null
                )
            } else {
                RadioButton(
                    selected = selected,
                    onClick = null
                )
            }
        } else if (showChevron && onClick != null) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun AppleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    Switch(
        checked = checked,
        onCheckedChange = { newState ->
            haptics.performHapticFeedback(
                if (newState) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
            )
            onCheckedChange(newState)
        },
        enabled = enabled,
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            }
        } else null
    )
}

@Composable
fun AppleToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled) {
                haptics.performHapticFeedback(
                    if (!checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                )
                onCheckedChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        AppleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
fun AppleBatteryRing(
    percentage: Int?,
    label: String,
    isCharging: Boolean,
    isOptimizedCharging: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppleColors.current
    val pct = percentage?.coerceIn(0, 100)
    val fillColor = when {
        pct == null -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        pct <= 20 -> MaterialTheme.colorScheme.error
        isCharging || isOptimizedCharging -> colors.accentGreen
        else -> MaterialTheme.colorScheme.primary
    }
    val scaleAnim = remember { Animatable(if (isCharging || isOptimizedCharging) 1f else 0f) }
    LaunchedEffect(isCharging, isOptimizedCharging) {
        scaleAnim.animateTo(
            targetValue = if (isCharging || isOptimizedCharging) 1f else 0f,
            animationSpec = tween(250)
        )
    }

    val density = LocalDensity.current
    val strokeWidthPx = with(density) { 4.dp.toPx() }
    val gapFromCenterPx = with(density) { 8.dp.toPx() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(36.dp)) {
                val startAngle = -90f
                val stroke = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                val progress = (pct ?: 0) / 100f
                val radius = size.minDimension / 2f

                if (isOptimizedCharging) {
                    val optimizedLimit = 0.8f
                    drawArc(
                        color = colors.batteryTrack,
                        startAngle = startAngle,
                        sweepAngle = 360f * optimizedLimit,
                        useCenter = false,
                        style = stroke
                    )
                    drawArc(
                        color = fillColor,
                        startAngle = startAngle,
                        sweepAngle = 360f * min(progress, optimizedLimit),
                        useCenter = false,
                        style = stroke
                    )
                    val angleDeg = startAngle + 360f * optimizedLimit
                    val angleRad = Math.toRadians(angleDeg.toDouble())
                    val arcRadius = radius - strokeWidthPx
                    val outerX = center.x + arcRadius * cos(angleRad).toFloat()
                    val outerY = center.y + arcRadius * sin(angleRad).toFloat()
                    val dirX = center.x - outerX
                    val dirY = center.y - outerY
                    val length = sqrt(dirX * dirX + dirY * dirY).coerceAtLeast(1f)
                    val normX = dirX / length
                    val normY = dirY / length
                    drawLine(
                        color = if ((pct ?: 0) >= 80) fillColor else colors.batteryTrack,
                        start = Offset(outerX - normX * strokeWidthPx / 2f, outerY - normY * strokeWidthPx / 2f),
                        end = Offset(center.x - normX * gapFromCenterPx, center.y - normY * gapFromCenterPx),
                        strokeWidth = strokeWidthPx,
                        cap = StrokeCap.Round
                    )
                } else {
                    drawArc(
                        color = colors.batteryTrack,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    if (pct != null) {
                        drawArc(
                            color = fillColor,
                            startAngle = startAngle,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = stroke
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = "Charging",
                tint = fillColor,
                modifier = Modifier
                    .size(16.dp)
                    .scale(scaleAnim.value)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (pct != null) "$label $pct%" else "$label —",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppleBatteryHeroCard(
    isOverEar: Boolean,
    battery: BatteryState,
    earDetectionStatus: Pair<Boolean, Boolean>,
    supportsInEar: Boolean,
    caseLidOpen: Boolean? = null,
    budPlacementStatus: Pair<AirPodPlacementState, AirPodPlacementState> =
        (if (earDetectionStatus.first) AirPodPlacementState.IN_EAR else AirPodPlacementState.OUT_OF_EAR) to
            (if (earDetectionStatus.second) AirPodPlacementState.IN_EAR else AirPodPlacementState.OUT_OF_EAR),
    modifier: Modifier = Modifier
) {
    val colors = LocalAppleColors.current
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isOverEar) {
                AppleAirPodsMaxArtwork(size = 84.dp)
                Spacer(modifier = Modifier.height(10.dp))
                AppleBatteryRing(
                    percentage = battery.singleBattery ?: battery.leftEarbud,
                    label = "Headphones",
                    isCharging = battery.isLeftCharging || battery.isRightCharging,
                    isOptimizedCharging = battery.isLeftOptimizedCharging || battery.isRightOptimizedCharging
                )
            } else {
                val hasLeft = battery.leftEarbud != null
                val hasRight = battery.rightEarbud != null

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AppleEarbudPairArtwork(hasLeft = hasLeft, hasRight = hasRight, size = 56.dp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            AppleBatteryRing(
                                percentage = battery.leftEarbud,
                                label = "L",
                                isCharging = battery.isLeftCharging,
                                isOptimizedCharging = battery.isLeftOptimizedCharging
                            )
                            AppleBatteryRing(
                                percentage = battery.rightEarbud,
                                label = "R",
                                isCharging = battery.isRightCharging,
                                isOptimizedCharging = battery.isRightOptimizedCharging
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AppleChargingCaseArtwork(isCharging = battery.isCaseCharging, size = 56.dp)
                        Spacer(modifier = Modifier.height(10.dp))
                        AppleBatteryRing(
                            percentage = battery.case,
                            label = "Case",
                            isCharging = battery.isCaseCharging,
                            isOptimizedCharging = battery.isCaseOptimizedCharging
                        )
                    }
                }
            }

            if (supportsInEar || !isOverEar || caseLidOpen == true) {
                Spacer(modifier = Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (supportsInEar) {
                        AppleEarStatusPill(
                            label = "Left",
                            placement = budPlacementStatus.first,
                            isCharging = battery.isLeftCharging,
                            accentGreen = colors.accentGreen
                        )
                        AppleEarStatusPill(
                            label = "Right",
                            placement = budPlacementStatus.second,
                            isCharging = battery.isRightCharging,
                            accentGreen = colors.accentGreen
                        )
                    }
                    if (!isOverEar || caseLidOpen == true) {
                        AppleCaseStatusPill(
                            isCharging = battery.isCaseCharging,
                            caseLidOpen = caseLidOpen,
                            accentGreen = colors.accentGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleEarStatusPill(
    label: String,
    placement: AirPodPlacementState,
    isCharging: Boolean,
    accentGreen: Color
) {
    val isInEar = placement == AirPodPlacementState.IN_EAR
    val isInCaseOrCharging = !isInEar && (placement == AirPodPlacementState.IN_CASE || isCharging)
    val stateLabel = when {
        isInEar -> "In Ear"
        isInCaseOrCharging -> "Charging"
        else -> "Out"
    }
    val containerColor = when {
        isInEar -> MaterialTheme.colorScheme.primaryContainer
        isInCaseOrCharging -> accentGreen.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val dotColor = when {
        isInEar -> MaterialTheme.colorScheme.primary
        isInCaseOrCharging -> accentGreen
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }
    val textColor = when {
        isInEar -> MaterialTheme.colorScheme.onPrimaryContainer
        isInCaseOrCharging -> accentGreen
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = "$label: $stateLabel",
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                fontWeight = if (isInEar || isInCaseOrCharging) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AppleCaseStatusPill(
    isCharging: Boolean,
    caseLidOpen: Boolean?,
    accentGreen: Color
) {
    val isOpen = caseLidOpen == true
    val statusText = when {
        isOpen && isCharging -> "Open · Charging"
        isCharging -> "Charging"
        isOpen -> "Open"
        else -> "Closed"
    }
    val containerColor = when {
        isCharging -> accentGreen.copy(alpha = 0.14f)
        isOpen -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val dotColor = when {
        isCharging -> accentGreen
        isOpen -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }
    val textColor = when {
        isCharging -> accentGreen
        isOpen -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = "Case: $statusText",
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                fontWeight = if (isCharging || isOpen) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun AppleNoiseControlCapsule(
    showOffMode: Boolean,
    supportsAdaptive: Boolean,
    selectedMode: AncMode,
    onModeSelected: (AncMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    val modes = remember(showOffMode, supportsAdaptive, selectedMode) {
        buildList {
            if (showOffMode || selectedMode == AncMode.OFF) add(AncMode.OFF)
            add(AncMode.TRANSPARENCY)
            if (supportsAdaptive || selectedMode == AncMode.ADAPTIVE) add(AncMode.ADAPTIVE)
            add(AncMode.ANC)
        }
    }

    val selectedIndex = modes.indexOf(selectedMode).coerceAtLeast(0)

    Column(modifier = modifier.fillMaxWidth()) {
        AppleSectionHeader("Noise Control")

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val density = LocalDensity.current
                    val count = modes.size
                    val slotWidth = maxWidth / count
                    val slotWidthPx = with(density) { slotWidth.toPx() }
                    var isDragging by remember { mutableStateOf(false) }
                    var dragOffsetPx by remember(count) {
                        mutableFloatStateOf(selectedIndex * slotWidthPx)
                    }

                    val targetOffsetPx = selectedIndex * slotWidthPx
                    val animatedOffsetPx by animateFloatAsState(
                        targetValue = if (isDragging) dragOffsetPx else targetOffsetPx,
                        animationSpec = SpringSpec(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "m3NoiseThumb"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    ) {
                        // Expressive Material 3 sliding tonal pill
                        Box(
                            modifier = Modifier
                                .width(slotWidth)
                                .fillMaxHeight()
                                .offset { IntOffset(animatedOffsetPx.roundToInt(), 0) }
                                .zIndex(0f)
                                .draggable(
                                    orientation = Orientation.Horizontal,
                                    state = rememberDraggableState { delta ->
                                        dragOffsetPx = (dragOffsetPx + delta).coerceIn(
                                            0f,
                                            slotWidthPx * (count - 1).coerceAtLeast(0)
                                        )
                                    },
                                    onDragStarted = {
                                        dragOffsetPx = targetOffsetPx
                                        isDragging = true
                                    },
                                    onDragStopped = {
                                        isDragging = false
                                        val newIdx = (dragOffsetPx / slotWidthPx)
                                            .roundToInt()
                                            .coerceIn(0, modes.lastIndex)
                                        val target = modes[newIdx]
                                        if (target != selectedMode) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onModeSelected(target)
                                        }
                                    }
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(22.dp)
                                    )
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            modes.forEachIndexed { idx, mode ->
                                val isSelected = idx == selectedIndex
                                val iconTint = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            if (mode != selectedMode) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onModeSelected(mode)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val icon = when (mode) {
                                        AncMode.OFF -> Icons.Rounded.NoiseControlOff
                                        AncMode.TRANSPARENCY -> Icons.Rounded.Hearing
                                        AncMode.ADAPTIVE -> Icons.Rounded.AutoAwesome
                                        AncMode.ANC -> Icons.Rounded.Person
                                    }
                                    val desc = when (mode) {
                                        AncMode.OFF -> "Off"
                                        AncMode.TRANSPARENCY -> "Transparency"
                                        AncMode.ADAPTIVE -> "Adaptive"
                                        AncMode.ANC -> "Noise Cancellation"
                                    }
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = desc,
                                        tint = iconTint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { idx, mode ->
                        val isSelected = idx == selectedIndex
                        val label = when (mode) {
                            AncMode.OFF -> "Off"
                            AncMode.TRANSPARENCY -> "Transparency"
                            AncMode.ADAPTIVE -> "Adaptive"
                            AncMode.ANC -> "Noise\nCancellation"
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        val modeFooter = when (selectedMode) {
            AncMode.OFF -> "Noise Cancellation and Transparency are turned off."
            AncMode.TRANSPARENCY -> "Lets outside sound in, so you can hear what's going on around you."
            AncMode.ADAPTIVE -> "Dynamically blends Transparency and Noise Cancellation based on your environment."
            AncMode.ANC -> "Blocks out external sounds."
        }
        AppleSectionFooter(modeFooter)
    }
}

@Composable
fun AppleSliderCard(
    title: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
    startLabel: String? = null,
    endLabel: String? = null,
    footer: String? = null
) {
    AppleGroupedSection(footer = footer) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Slider(
                value = value,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            )
            if (startLabel != null || endLabel != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = startLabel.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = endLabel.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
