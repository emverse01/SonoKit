package com.android.sonokit.ui.detail.apple

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NoiseControlOff
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.android.sonokit.driver.AirPodsCustomEqState
import com.android.sonokit.driver.AirPodsHardwareInfo
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.AppleModelSpec
import com.android.sonokit.dsp.SpatialAudioMode
import com.android.sonokit.ui.SonoKitUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class AppleSubSheet {
    RENAME,
    PRESS_HOLD_LEFT,
    PRESS_HOLD_RIGHT,
    STEM_CUSTOM_ACTIONS,
    CALL_CONTROLS,
    DIGITAL_CROWN,
    CONVERSATION_AWARENESS,
    ADAPTIVE_STRENGTH,
    EQUALIZER,
    SPATIAL_AUDIO,
    CONNECT_TO_DEVICE,
    MICROPHONE,
    HEAD_GESTURES,
    ACCESSIBILITY,
    FIND_MY,
    VERSION_INFO
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleAirPodsSubSheetHost(
    sheet: AppleSubSheet,
    deviceName: String,
    modelSpec: AppleModelSpec,
    uiState: SonoKitUiState,
    onDismiss: () -> Unit,
    onRenameDevice: (String) -> Unit,
    onAncModeChange: (AncMode) -> Unit,
    onStemPressHoldActionsChange: (String, String) -> Unit,
    onListeningModeCycleChange: (Set<AncMode>) -> Unit,
    onStemCustomActionsChange: (String, String, String, String, String, String) -> Unit,
    onCallControlFlippedChange: (Boolean) -> Unit,
    onDigitalCrownRotationChange: (String) -> Unit,
    onConversationAwarenessToggle: (Boolean) -> Unit,
    onConversationAwarenessDuckConfigChange: (Int, Boolean, Boolean) -> Unit,
    onAdaptiveAudioSliderChange: (Float) -> Unit,
    onCustomEqChange: (Boolean, Int, Int, Int) -> Unit,
    onOpenSystemDsp: () -> Unit,
    onSpatialAudioToggle: (Boolean) -> Unit,
    onHeadTrackingToggle: (Boolean) -> Unit,
    onBalanceChange: (Float) -> Unit,
    onResetBalance: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onConnectAutomaticallyChange: (Boolean) -> Unit,
    onMicrophoneSelectionChange: (String) -> Unit,
    onHeadGesturesToggle: (Boolean) -> Unit,
    onStartHeadGestureTest: ((Boolean) -> Unit) -> Unit,
    onStopHeadGestureTest: () -> Unit,
    onRecheckHeadGesturePermissions: () -> Unit,
    onPressHoldSpeedChange: (String) -> Unit,
    onPressHoldDurationChange: (String) -> Unit,
    onOneBudAncToggle: (Boolean) -> Unit,
    onToneVolumeChange: (Int) -> Unit,
    onVolumeSwipeToggle: (Boolean) -> Unit,
    onVolumeSwipeDurationChange: (String) -> Unit,
    onCaseChargingSoundsToggle: (Boolean) -> Unit,
    onAnnounceCallsToggle: (Boolean) -> Unit = {},
    onToggleCallMicMute: () -> Unit = {},
    onOpenAccessibilitySettings: () -> Unit,
    onPlayFindMySound: () -> Unit,
    onRefreshFindMyLocation: () -> Unit,
    onOpenFindMyMap: () -> Unit,
    onSelectSpatialAudioMode: (SpatialAudioMode) -> Unit = {},
    onRecenterSpatialAudio: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = {
            if (sheet == AppleSubSheet.HEAD_GESTURES && uiState.airPodsHeadGestureTesting) {
                onStopHeadGestureTest()
            }
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (sheet) {
                AppleSubSheet.RENAME -> RenameSheetContent(
                    currentName = deviceName,
                    onCancel = onDismiss,
                    onSave = { newName ->
                        onRenameDevice(newName)
                        onDismiss()
                    }
                )

                AppleSubSheet.PRESS_HOLD_LEFT, AppleSubSheet.PRESS_HOLD_RIGHT -> PressAndHoldSheetContent(
                    isLeft = sheet == AppleSubSheet.PRESS_HOLD_LEFT,
                    modelSpec = modelSpec,
                    uiState = uiState,
                    onDismiss = onDismiss,
                    onActionSelected = { action ->
                        val left = if (sheet == AppleSubSheet.PRESS_HOLD_LEFT) action else uiState.airPodsLeftStemAction
                        val right = if (sheet == AppleSubSheet.PRESS_HOLD_RIGHT) action else uiState.airPodsRightStemAction
                        onStemPressHoldActionsChange(left, right)
                    },
                    onListeningModeCycleChange = { modes ->
                        onListeningModeCycleChange(modes)
                        if (!modes.contains(uiState.ancMode)) {
                            modes.firstOrNull()?.let(onAncModeChange)
                        }
                    }
                )

                AppleSubSheet.STEM_CUSTOM_ACTIONS -> StemCustomActionsSheetContent(
                    uiState = uiState,
                    onDismiss = onDismiss,
                    onSave = onStemCustomActionsChange
                )

                AppleSubSheet.CALL_CONTROLS -> CallControlsSheetContent(
                    flipped = uiState.airPodsCallControlFlipped,
                    announceCalls = uiState.airPodsAnnounceCalls,
                    callMicMuted = uiState.airPodsCallMicMuted,
                    onFlippedChange = onCallControlFlippedChange,
                    onAnnounceCallsToggle = onAnnounceCallsToggle,
                    onToggleCallMicMute = onToggleCallMicMute,
                    onRecheckPermissions = onRecheckHeadGesturePermissions,
                    onDismiss = onDismiss
                )

                AppleSubSheet.DIGITAL_CROWN -> DigitalCrownSheetContent(
                    currentRotation = uiState.airPodsDigitalCrownRotation,
                    onRotationChange = onDigitalCrownRotationChange,
                    onDismiss = onDismiss
                )

                AppleSubSheet.CONVERSATION_AWARENESS -> ConversationAwarenessSheetContent(
                    uiState = uiState,
                    onToggle = onConversationAwarenessToggle,
                    onDuckConfigChange = onConversationAwarenessDuckConfigChange,
                    onDismiss = onDismiss
                )

                AppleSubSheet.ADAPTIVE_STRENGTH -> AdaptiveStrengthSheetContent(
                    sliderValue = uiState.airPodsAdaptiveAudioSlider,
                    onSliderCommit = onAdaptiveAudioSliderChange,
                    onDismiss = onDismiss
                )

                AppleSubSheet.EQUALIZER -> EqualizerSheetContent(
                    customEq = uiState.airPodsCustomEq,
                    supportsCustomEq = modelSpec.supportsCustomEq,
                    onCustomEqChange = onCustomEqChange,
                    onOpenSystemDsp = {
                        onDismiss()
                        onOpenSystemDsp()
                    },
                    onDismiss = onDismiss
                )

                AppleSubSheet.SPATIAL_AUDIO -> SpatialAudioSheetContent(
                    modelSpec = modelSpec,
                    uiState = uiState,
                    onSelectSpatialMode = onSelectSpatialAudioMode,
                    onRecenterSpatialAudio = onRecenterSpatialAudio,
                    onSpatialAudioToggle = onSpatialAudioToggle,
                    onHeadTrackingToggle = onHeadTrackingToggle,
                    onBalanceChange = onBalanceChange,
                    onResetBalance = onResetBalance,
                    onOpenSoundSettings = onOpenSoundSettings,
                    onDismiss = onDismiss
                )

                AppleSubSheet.CONNECT_TO_DEVICE -> ConnectToDeviceSheetContent(
                    connectAutomatically = uiState.airPodsConnectAutomatically,
                    onSelect = { auto ->
                        onConnectAutomaticallyChange(auto)
                        onDismiss()
                    },
                    onDismiss = onDismiss
                )

                AppleSubSheet.MICROPHONE -> MicrophoneSheetContent(
                    selected = uiState.airPodsMicrophoneSelection,
                    onSelect = { mic ->
                        onMicrophoneSelectionChange(mic)
                        onDismiss()
                    },
                    onDismiss = onDismiss
                )

                AppleSubSheet.HEAD_GESTURES -> HeadGesturesSheetContent(
                    uiState = uiState,
                    onToggle = onHeadGesturesToggle,
                    onStartTest = onStartHeadGestureTest,
                    onStopTest = onStopHeadGestureTest,
                    onRecheckPermissions = onRecheckHeadGesturePermissions,
                    onDismiss = {
                        if (uiState.airPodsHeadGestureTesting) onStopHeadGestureTest()
                        onDismiss()
                    }
                )

                AppleSubSheet.ACCESSIBILITY -> AccessibilitySheetContent(
                    modelSpec = modelSpec,
                    uiState = uiState,
                    onPressHoldSpeedChange = onPressHoldSpeedChange,
                    onPressHoldDurationChange = onPressHoldDurationChange,
                    onOneBudAncToggle = onOneBudAncToggle,
                    onToneVolumeChange = onToneVolumeChange,
                    onVolumeSwipeToggle = onVolumeSwipeToggle,
                    onVolumeSwipeDurationChange = onVolumeSwipeDurationChange,
                    onCaseChargingSoundsToggle = onCaseChargingSoundsToggle,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onDismiss = onDismiss
                )

                AppleSubSheet.FIND_MY -> FindMySheetContent(
                    deviceName = deviceName,
                    uiState = uiState,
                    onPlaySound = onPlayFindMySound,
                    onRefreshLocation = onRefreshFindMyLocation,
                    onOpenMap = onOpenFindMyMap,
                    onDismiss = onDismiss
                )

                AppleSubSheet.VERSION_INFO -> VersionInfoSheetContent(
                    modelSpec = modelSpec,
                    info = uiState.airPodsHardwareInfo,
                    fallbackSerial = uiState.airPodsHardwareSerial,
                    fallbackFirmware = uiState.airPodsHardwareFirmware,
                    fallbackModelNo = uiState.airPodsHardwareModelNumber,
                    onDismiss = onDismiss
                )
            }
        }
    }
}

@Composable
private fun AppleSheetHeader(
    title: String,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
        IconButton(onClick = onDismiss) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RenameSheetContent(
    currentName: String,
    onCancel: () -> Unit,
    onSave: (String) -> Unit
) {
    var draftName by remember(currentName) { mutableStateOf(currentName) }

    AppleSheetHeader(title = "Name", onDismiss = onCancel)

    AppleGroupedSection(
        footer = "Renaming updates the AirPods hardware label over AAP and your Android Bluetooth alias."
    ) {
        OutlinedTextField(
            value = draftName,
            onValueChange = { if (it.length <= 32) draftName = it },
            singleLine = true,
            placeholder = { Text("AirPods Name") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        )
    }

    Button(
        onClick = { onSave(draftName) },
        enabled = draftName.trim().isNotEmpty(),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Text("Done", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PressAndHoldSheetContent(
    isLeft: Boolean,
    modelSpec: AppleModelSpec,
    uiState: SonoKitUiState,
    onDismiss: () -> Unit,
    onActionSelected: (String) -> Unit,
    onListeningModeCycleChange: (Set<AncMode>) -> Unit
) {
    val colors = LocalAppleColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var canDrawOverlays by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canDrawOverlays = Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val sideTitle = if (isLeft) "Left" else "Right"
    val selectedAction = if (isLeft) uiState.airPodsLeftStemAction else uiState.airPodsRightStemAction

    AppleSheetHeader(title = "Press & Hold $sideTitle", onDismiss = onDismiss)

    AppleGroupedSection {
        AppleNavigationRow(
            title = "Noise Control",
            selected = selectedAction != "Voice Assistant",
            onClick = { onActionSelected("Listening Modes") }
        )
        AppleRowDivider()
        AppleNavigationRow(
            title = "Voice Assistant",
            selected = selectedAction == "Voice Assistant",
            onClick = { onActionSelected("Voice Assistant") }
        )
    }

    if (selectedAction == "Voice Assistant" && !canDrawOverlays) {
        AppleGroupedSection(
            title = "Background Voice Assistant",
            footer = "Grant 'Display over other apps' so pressing and holding the AirPods stem can launch your Voice Assistant even when SonoKit is in the background."
        ) {
            AppleNavigationRow(
                title = "Allow Background Assistant Launch",
                leadingBadgeColor = colors.accentBlue,
                leadingIcon = Icons.Rounded.AutoAwesome,
                onClick = {
                    try {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        ).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Throwable) {
                    }
                }
            )
        }
    }

    if (selectedAction != "Voice Assistant" && modelSpec.supportsAnc) {
        val currentCycle = uiState.airPodsListeningModeCycle
        fun toggleMode(mode: AncMode) {
            val next = if (currentCycle.contains(mode)) {
                if (currentCycle.size > 1) currentCycle - mode else currentCycle
            } else {
                currentCycle + mode
            }
            onListeningModeCycleChange(next)
        }

        AppleGroupedSection(
            title = "Noise Control Modes",
            footer = "Press and hold the stem to cycle through the selected listening modes."
        ) {
            AppleNavigationRow(
                title = "Off",
                subtitle = "Noise Cancellation and Transparency are off",
                leadingIcon = Icons.Rounded.NoiseControlOff,
                selected = currentCycle.contains(AncMode.OFF),
                isMultiSelect = true,
                onClick = { toggleMode(AncMode.OFF) }
            )
            AppleRowDivider()
            AppleNavigationRow(
                title = "Transparency",
                subtitle = "Lets outside sound in",
                leadingIcon = Icons.Rounded.Hearing,
                selected = currentCycle.contains(AncMode.TRANSPARENCY),
                isMultiSelect = true,
                onClick = { toggleMode(AncMode.TRANSPARENCY) }
            )
            if (modelSpec.supportsAdaptive) {
                AppleRowDivider()
                AppleNavigationRow(
                    title = "Adaptive",
                    subtitle = "Automatically adapts to your environment",
                    leadingIcon = Icons.Rounded.AutoAwesome,
                    selected = currentCycle.contains(AncMode.ADAPTIVE),
                    isMultiSelect = true,
                    onClick = { toggleMode(AncMode.ADAPTIVE) }
                )
            }
            AppleRowDivider()
            AppleNavigationRow(
                title = "Noise Cancellation",
                subtitle = "Blocks out external sounds",
                leadingIcon = Icons.Rounded.Person,
                selected = currentCycle.contains(AncMode.ANC),
                isMultiSelect = true,
                onClick = { toggleMode(AncMode.ANC) }
            )
        }
    }
}

private enum class StemActionTarget(val title: String) {
    SINGLE_LEFT("Single Press · Left"),
    SINGLE_RIGHT("Single Press · Right"),
    DOUBLE_LEFT("Double Press · Left"),
    DOUBLE_RIGHT("Double Press · Right"),
    TRIPLE_LEFT("Triple Press · Left"),
    TRIPLE_RIGHT("Triple Press · Right")
}

@Composable
private fun StemCustomActionsSheetContent(
    uiState: SonoKitUiState,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    val colors = LocalAppleColors.current
    val options = listOf(
        "Default",
        "Play/Pause",
        "Next Track",
        "Previous Track",
        "Cycle Noise Control",
        "Voice Assistant"
    )
    var singleL by remember(uiState.airPodsStemSingleLeft) { mutableStateOf(uiState.airPodsStemSingleLeft) }
    var singleR by remember(uiState.airPodsStemSingleRight) { mutableStateOf(uiState.airPodsStemSingleRight) }
    var doubleL by remember(uiState.airPodsStemDoubleLeft) { mutableStateOf(uiState.airPodsStemDoubleLeft) }
    var doubleR by remember(uiState.airPodsStemDoubleRight) { mutableStateOf(uiState.airPodsStemDoubleRight) }
    var tripleL by remember(uiState.airPodsStemTripleLeft) { mutableStateOf(uiState.airPodsStemTripleLeft) }
    var tripleR by remember(uiState.airPodsStemTripleRight) { mutableStateOf(uiState.airPodsStemTripleRight) }
    var editingTarget by remember { mutableStateOf<StemActionTarget?>(null) }

    val target = editingTarget
    if (target != null) {
        val currentVal = when (target) {
            StemActionTarget.SINGLE_LEFT -> singleL
            StemActionTarget.SINGLE_RIGHT -> singleR
            StemActionTarget.DOUBLE_LEFT -> doubleL
            StemActionTarget.DOUBLE_RIGHT -> doubleR
            StemActionTarget.TRIPLE_LEFT -> tripleL
            StemActionTarget.TRIPLE_RIGHT -> tripleR
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { editingTarget = null }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.accentBlue
                    )
                }
                Text(
                    text = target.title,
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = colors.textSecondary
                )
            }
        }

        AppleGroupedSection(
            footer = "Choose the Android action triggered by ${target.title.lowercase()}."
        ) {
            options.forEachIndexed { idx, option ->
                if (idx > 0) AppleRowDivider()
                AppleNavigationRow(
                    title = option,
                    subtitle = if (option == "Default") "Leave native AirPods behavior unchanged" else null,
                    selected = currentVal == option,
                    onClick = {
                        when (target) {
                            StemActionTarget.SINGLE_LEFT -> singleL = option
                            StemActionTarget.SINGLE_RIGHT -> singleR = option
                            StemActionTarget.DOUBLE_LEFT -> doubleL = option
                            StemActionTarget.DOUBLE_RIGHT -> doubleR = option
                            StemActionTarget.TRIPLE_LEFT -> tripleL = option
                            StemActionTarget.TRIPLE_RIGHT -> tripleR = option
                        }
                        onSave(singleL, singleR, doubleL, doubleR, tripleL, tripleR)
                        editingTarget = null
                    }
                )
            }
        }
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var canDrawOverlays by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canDrawOverlays = Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val hasVoiceAssistCustomTap = listOf(singleL, singleR, doubleL, doubleR, tripleL, tripleR)
        .any { it == "Voice Assistant" }

    AppleSheetHeader(title = "Stem Press Actions", onDismiss = onDismiss)

    AppleGroupedSection(
        title = "Single Press",
        footer = "Tap any row to choose a custom Android stem action (Default keeps native AirPods behavior)."
    ) {
        AppleNavigationRow("Left", value = singleL, onClick = { editingTarget = StemActionTarget.SINGLE_LEFT })
        AppleRowDivider()
        AppleNavigationRow("Right", value = singleR, onClick = { editingTarget = StemActionTarget.SINGLE_RIGHT })
    }

    AppleGroupedSection(title = "Double Press") {
        AppleNavigationRow("Left", value = doubleL, onClick = { editingTarget = StemActionTarget.DOUBLE_LEFT })
        AppleRowDivider()
        AppleNavigationRow("Right", value = doubleR, onClick = { editingTarget = StemActionTarget.DOUBLE_RIGHT })
    }

    AppleGroupedSection(title = "Triple Press") {
        AppleNavigationRow("Left", value = tripleL, onClick = { editingTarget = StemActionTarget.TRIPLE_LEFT })
        AppleRowDivider()
        AppleNavigationRow("Right", value = tripleR, onClick = { editingTarget = StemActionTarget.TRIPLE_RIGHT })
    }

    if (hasVoiceAssistCustomTap && !canDrawOverlays) {
        AppleGroupedSection(
            title = "Background Voice Assistant",
            footer = "Grant 'Display over other apps' if you want Single, Double, or Triple stem taps assigned to Voice Assistant to launch while SonoKit is in the background."
        ) {
            AppleNavigationRow(
                title = "Allow Background Assistant Launch",
                leadingBadgeColor = colors.accentBlue,
                leadingIcon = Icons.Rounded.AutoAwesome,
                onClick = {
                    try {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        ).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Throwable) {
                    }
                }
            )
        }
    }

    TextButton(
        onClick = {
            singleL = "Default"; singleR = "Default"
            doubleL = "Default"; doubleR = "Default"
            tripleL = "Default"; tripleR = "Default"
            onSave(singleL, singleR, doubleL, doubleR, tripleL, tripleR)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Reset Stem Actions to Default", color = colors.accentBlue)
    }
}

@Composable
private fun CallControlsSheetContent(
    flipped: Boolean,
    announceCalls: Boolean,
    callMicMuted: Boolean,
    onFlippedChange: (Boolean) -> Unit,
    onAnnounceCallsToggle: (Boolean) -> Unit,
    onToggleCallMicMute: () -> Unit,
    onRecheckPermissions: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppleColors.current
    val context = LocalContext.current

    fun hasCallerAnnouncePerms(): Boolean {
        val readPhone = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        val readCallLog = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
        val readContacts = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        val answerCalls = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ANSWER_PHONE_CALLS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        return readPhone && readCallLog && readContacts && answerCalls
    }

    fun checkRingSuppressionAccess(): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        return nm?.isNotificationPolicyAccessGranted == true
    }

    var hasCallPerms by remember { mutableStateOf(hasCallerAnnouncePerms()) }
    var hasRingPolicyAccess by remember { mutableStateOf(checkRingSuppressionAccess()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCallPerms = hasCallerAnnouncePerms()
                hasRingPolicyAccess = checkRingSuppressionAccess()
                onRecheckPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasCallPerms = hasCallerAnnouncePerms()
        onRecheckPermissions()
    }

    AppleSheetHeader(title = "Call Controls", onDismiss = onDismiss)

    AppleGroupedSection(
        title = "Answer Call",
        footer = "Pressing once during an incoming call always answers."
    ) {
        AppleNavigationRow(
            title = "Answer Call",
            value = "Press Once",
            enabled = false,
            showChevron = false
        )
    }

    AppleGroupedSection(
        title = "Active Call Gesture Layout",
        footer = "Choose whether pressing once mutes/unmutes the call microphone or ends the call."
    ) {
        AppleNavigationRow(
            title = "Mute & Unmute: Press Once",
            subtitle = "End Call: Press Twice (Default)",
            selected = !flipped,
            onClick = { onFlippedChange(false) }
        )
        AppleRowDivider()
        AppleNavigationRow(
            title = "End Call: Press Once",
            subtitle = "Mute & Unmute: Press Twice",
            selected = flipped,
            onClick = { onFlippedChange(true) }
        )
        AppleRowDivider()
        AppleNavigationRow(
            title = "Call Microphone State",
            subtitle = "Tap to toggle Android call microphone mute",
            value = if (callMicMuted) "Muted" else "Active",
            onClick = onToggleCallMicMute
        )
    }

    AppleGroupedSection(
        title = "Incoming Caller Announcement",
        footer = "Temporarily silences the ringtone while speaking the caller's name through your AirPods."
    ) {
        AppleToggleRow(
            title = "Announce Calls",
            checked = announceCalls,
            onCheckedChange = onAnnounceCallsToggle
        )
    }

    if (announceCalls && !hasRingPolicyAccess) {
        AppleGroupedSection(
            title = "Silence Ringtone During Announcement",
            footer = "Allow Notification Policy access so SonoKit can temporarily mute the incoming ringtone while speaking the caller's name, then restore it automatically."
        ) {
            AppleNavigationRow(
                title = "Allow Ringtone Suppression",
                leadingBadgeColor = colors.accentBlue,
                leadingIcon = Icons.Rounded.NotificationsOff,
                onClick = {
                    try {
                        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Throwable) {
                    }
                }
            )
        }
    }

    if (!hasCallPerms) {
        AppleGroupedSection(
            title = "Caller ID & Call Control Permissions",
            footer = "Allow Phone State, Call Log, Contacts, and Answer Calls permissions to announce the caller's name and answer/end calls."
        ) {
            AppleNavigationRow(
                title = "Grant Call & Caller ID Permissions",
                leadingBadgeColor = colors.accentGreen,
                leadingIcon = Icons.Rounded.Phone,
                onClick = {
                    val perms = buildList {
                        add(Manifest.permission.READ_PHONE_STATE)
                        add(Manifest.permission.READ_CALL_LOG)
                        add(Manifest.permission.READ_CONTACTS)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            add(Manifest.permission.ANSWER_PHONE_CALLS)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }.toTypedArray()
                    permissionLauncher.launch(perms)
                }
            )
        }
    }
}

@Composable
private fun DigitalCrownSheetContent(
    currentRotation: String,
    onRotationChange: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AppleSheetHeader(title = "Digital Crown", onDismiss = onDismiss)

    AppleGroupedSection(
        title = "Volume Turn Direction",
        footer = "Choose which direction you turn the Digital Crown to increase volume on AirPods Max."
    ) {
        AppleNavigationRow(
            title = "Back to Front (Clockwise Up)",
            selected = currentRotation == "Clockwise Up",
            onClick = { onRotationChange("Clockwise Up") }
        )
        AppleRowDivider()
        AppleNavigationRow(
            title = "Front to Back (Clockwise Down)",
            selected = currentRotation == "Clockwise Down",
            onClick = { onRotationChange("Clockwise Down") }
        )
    }
}

@Composable
private fun ConversationAwarenessSheetContent(
    uiState: SonoKitUiState,
    onToggle: (Boolean) -> Unit,
    onDuckConfigChange: (Int, Boolean, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var duckPercent by remember(uiState.airPodsCaDuckTargetPercent) {
        mutableFloatStateOf(uiState.airPodsCaDuckTargetPercent.toFloat())
    }

    AppleSheetHeader(title = "Conversation Awareness", onDismiss = onDismiss)

    AppleGroupedSection(
        footer = "Automatically lowers media volume and reduces background noise when you start speaking."
    ) {
        AppleToggleRow(
            title = "Conversation Awareness",
            subtitle = if (uiState.airPodsConversationDucking) "Active now: Voice detected, media ducked" else null,
            checked = uiState.airPodsConversationAwareness,
            onCheckedChange = onToggle
        )
    }

    if (uiState.airPodsConversationAwareness) {
        AppleSliderCard(
            title = "Duck Media Volume To",
            valueText = "${duckPercent.roundToInt()}%",
            value = duckPercent,
            onValueChange = { duckPercent = it },
            onValueChangeFinished = {
                onDuckConfigChange(
                    duckPercent.roundToInt(),
                    uiState.airPodsCaRelativeVolume,
                    uiState.airPodsCaPauseMedia
                )
            },
            valueRange = 10f..85f,
            startLabel = "10% (Quiet)",
            endLabel = "85% (Subtle)"
        )

        AppleGroupedSection(
            title = "Ducking Behavior",
            footer = "Relative mode scales down relative to your current volume instead of snapping to a fixed level."
        ) {
            AppleToggleRow(
                title = "Relative Volume Ducking",
                checked = uiState.airPodsCaRelativeVolume,
                onCheckedChange = { rel ->
                    onDuckConfigChange(duckPercent.roundToInt(), rel, uiState.airPodsCaPauseMedia)
                }
            )
            AppleRowDivider()
            AppleToggleRow(
                title = "Pause Media While Speaking",
                subtitle = "Pauses active playback instead of only lowering volume",
                checked = uiState.airPodsCaPauseMedia,
                onCheckedChange = { pause ->
                    onDuckConfigChange(duckPercent.roundToInt(), uiState.airPodsCaRelativeVolume, pause)
                }
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (uiState.airPodsConversationDucking) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = if (uiState.airPodsConversationDucking) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = if (uiState.airPodsConversationDucking) {
                    "Speech detected (AAP 0x4B) — media ducking is active"
                } else {
                    "Listening for speech via AirPods beamformers"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (uiState.airPodsConversationDucking) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AdaptiveStrengthSheetContent(
    sliderValue: Float,
    onSliderCommit: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var localValue by remember(sliderValue) { mutableFloatStateOf(sliderValue) }

    AppleSheetHeader(title = "Adaptive Audio", onDismiss = onDismiss)

    val labelText = when {
        localValue < 33f -> "Less Noise (${localValue.roundToInt()}%)"
        localValue > 67f -> "More Noise (${localValue.roundToInt()}%)"
        else -> "Default (${localValue.roundToInt()}%)"
    }

    AppleSliderCard(
        title = "Customize Adaptive Audio",
        valueText = labelText,
        value = localValue,
        onValueChange = { localValue = it },
        onValueChangeFinished = { onSliderCommit(localValue) },
        valueRange = 0f..100f,
        startLabel = "Less Noise",
        endLabel = "More Noise",
        footer = "Adaptive Audio dynamically blends Noise Cancellation and Transparency. Adjust how much environmental noise is allowed through."
    )
}

@Composable
private fun EqualizerSheetContent(
    customEq: AirPodsCustomEqState,
    supportsCustomEq: Boolean,
    onCustomEqChange: (Boolean, Int, Int, Int) -> Unit,
    onOpenSystemDsp: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppleColors.current
    val density = LocalDensity.current
    val height = 190.dp
    val maxOffset = with(density) { height.toPx() } / 2f

    var eqEnabled by remember(customEq.enabled) { mutableStateOf(customEq.enabled) }
    val lowOffset = remember(customEq.low) { mutableFloatStateOf(lerp(maxOffset, -maxOffset, customEq.low / 100f)) }
    val midOffset = remember(customEq.mid) { mutableFloatStateOf(lerp(maxOffset, -maxOffset, customEq.mid / 100f)) }
    val highOffset = remember(customEq.high) { mutableFloatStateOf(lerp(maxOffset, -maxOffset, customEq.high / 100f)) }

    fun offsetToPercent(offset: Float): Int =
        (100f - ((offset / (2f * maxOffset) + 0.5f) * 100f)).roundToInt().coerceIn(0, 100)

    fun commitEq(enabled: Boolean = eqEnabled) {
        onCustomEqChange(
            enabled,
            offsetToPercent(lowOffset.floatValue),
            offsetToPercent(midOffset.floatValue),
            offsetToPercent(highOffset.floatValue)
        )
    }

    AppleSheetHeader(title = "Equalizer", onDismiss = onDismiss)

    if (supportsCustomEq) {
        AppleGroupedSection(
            footer = "Hardware 3-band EQ writes directly to H2 AirPods over AAP (0x63) and stays active across devices."
        ) {
            AppleNavigationRow(
                title = "Recommended (Balanced)",
                selected = !eqEnabled,
                onClick = {
                    eqEnabled = false
                    commitEq(false)
                }
            )
            AppleRowDivider()
            AppleNavigationRow(
                title = "Custom Hardware EQ",
                selected = eqEnabled,
                onClick = {
                    eqEnabled = true
                    commitEq(true)
                }
            )
        }

        AnimatedVisibility(visible = eqEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(top = 24.dp, bottom = 16.dp)) {
                        val m3Primary = MaterialTheme.colorScheme.primary
                        val m3Secondary = MaterialTheme.colorScheme.secondary
                        val m3Tertiary = MaterialTheme.colorScheme.tertiary
                        fun colorFromY(y: Float): Color {
                            val f = ((y + maxOffset) / (2f * maxOffset)).coerceIn(0f, 1f)
                            val stops = listOf(
                                0.0f to m3Tertiary,
                                0.5f to m3Primary,
                                1.0f to m3Secondary
                            )
                            val pair = stops.zipWithNext().firstOrNull { f <= it.second.first } ?: stops.zipWithNext().last()
                            val c = (f - pair.first.first) / (pair.second.first - pair.first.first)
                            return lerp(pair.first.second, pair.second.second, c)
                        }

                        fun pathBrush(startY: Float, endY: Float): Brush {
                            val stops = (0..16).map { i ->
                                val t = i / 16f
                                t to colorFromY(lerp(startY, endY, t))
                            }
                            return Brush.linearGradient(colorStops = stops.toTypedArray())
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(height)
                                .padding(horizontal = 20.dp)
                        ) {
                            // Vertical dashed guides
                            Row(modifier = Modifier.fillMaxSize()) {
                                val dashCount = 18
                                repeat(3) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .weight(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxHeight(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            for (i in 1..dashCount) {
                                                val t = i.toFloat() / dashCount
                                                val alpha = (1f - abs(0.5f - t) * 2f).coerceIn(0.15f, 0.7f)
                                                Box(
                                                    modifier = Modifier
                                                        .height(7.dp)
                                                        .width(1.dp)
                                                        .background(colors.textSecondary.copy(alpha = alpha * 0.5f))
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val yL = lowOffset.floatValue + maxOffset
                                val yM = midOffset.floatValue + maxOffset
                                val yH = highOffset.floatValue + maxOffset
                                val curveCtrl = 40.dp.toPx()

                                drawLine(
                                    color = colorFromY(lowOffset.floatValue),
                                    start = Offset(0f, yL),
                                    end = Offset(w / 6f, yL),
                                    strokeWidth = 4.dp.toPx(),
                                    cap = StrokeCap.Round
                                )

                                val lowToMid = Path().apply {
                                    moveTo(w / 6f, yL)
                                    cubicTo(w / 6f + curveCtrl, yL, w * 0.5f - curveCtrl, yM, w * 0.5f, yM)
                                }
                                drawPath(
                                    path = lowToMid,
                                    brush = pathBrush(lowOffset.floatValue, midOffset.floatValue),
                                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                )

                                val midToHigh = Path().apply {
                                    moveTo(w * 0.5f, yM)
                                    cubicTo(w * 0.5f + curveCtrl, yM, w * 5f / 6f - curveCtrl, yH, w * 5f / 6f, yH)
                                }
                                drawPath(
                                    path = midToHigh,
                                    brush = pathBrush(midOffset.floatValue, highOffset.floatValue),
                                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                )

                                drawLine(
                                    color = colorFromY(highOffset.floatValue),
                                    start = Offset(w * 5f / 6f, yH),
                                    end = Offset(w, yH),
                                    strokeWidth = 4.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val bandOffsets = listOf(lowOffset, midOffset, highOffset)
                                bandOffsets.forEach { offsetState ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .offset { IntOffset(0, offsetState.floatValue.roundToInt()) }
                                                .size(22.dp)
                                                .background(colorFromY(offsetState.floatValue), CircleShape)
                                                .border(2.5.dp, colors.cardSurface, CircleShape)
                                                .draggable(
                                                    orientation = Orientation.Vertical,
                                                    state = rememberDraggableState { delta ->
                                                        offsetState.floatValue = (offsetState.floatValue + delta)
                                                            .coerceIn(-maxOffset, maxOffset)
                                                    },
                                                    onDragStopped = { commitEq(true) }
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            listOf(
                                "LOW (${offsetToPercent(lowOffset.floatValue)})",
                                "MID (${offsetToPercent(midOffset.floatValue)})",
                                "HIGH (${offsetToPercent(highOffset.floatValue)})"
                            ).forEach { label ->
                                Text(
                                    text = label,
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        lowOffset.floatValue = 0f
                        midOffset.floatValue = 0f
                        highOffset.floatValue = 0f
                        commitEq(true)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset Curve to Flat", color = colors.accentBlue)
                }
            }
        }
    }

    AppleGroupedSection(
        title = "SonoKit Android DSP",
        footer = "Open the full 31-band parametric equalizer, L/R channel balance, and master limiter."
    ) {
        AppleNavigationRow(
            title = "Open 31-Band System DSP & EQ",
            leadingBadgeColor = colors.accentBlue,
            leadingIcon = Icons.Rounded.GraphicEq,
            onClick = onOpenSystemDsp
        )
    }
}

@Composable
private fun SpatialAudioSheetContent(
    modelSpec: AppleModelSpec,
    uiState: SonoKitUiState,
    onSelectSpatialMode: (SpatialAudioMode) -> Unit,
    onRecenterSpatialAudio: () -> Unit,
    onSpatialAudioToggle: (Boolean) -> Unit,
    onHeadTrackingToggle: (Boolean) -> Unit,
    onBalanceChange: (Float) -> Unit,
    onResetBalance: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppleColors.current
    val orientation = uiState.airPodsHeadOrientation
    val dspSessionCount = uiState.dspAttachedSessionIds.size
    val activeMode = when {
        !uiState.spatialAudioEnabled -> SpatialAudioMode.OFF
        modelSpec.supportsHeadTracking && uiState.airPodsHeadTracking -> SpatialAudioMode.HEAD_TRACKED
        else -> SpatialAudioMode.FIXED
    }

    AppleSheetHeader(title = "Spatial Audio", onDismiss = onDismiss)

    val spatialFooter = buildString {
        append("SonoKit DSP Spatial: ")
        append(
            when (uiState.dspSpatialAudioMode) {
                SpatialAudioMode.OFF -> "Off"
                SpatialAudioMode.FIXED -> "Fixed Soundstage Active"
                SpatialAudioMode.HEAD_TRACKED -> "Head Tracked Active (Yaw ${orientation.yawDegrees.roundToInt()}° · Pitch ${orientation.pitchDegrees.roundToInt()}°)"
            }
        )
        append("\nSystem Spatializer: ${uiState.airPodsSpatializerStatus}")
    }

    AppleGroupedSection(
        title = "Spatial Audio Mode",
        footer = spatialFooter
    ) {
        AppleNavigationRow(
            title = "Off",
            subtitle = "Standard stereo playback without spatial processing",
            selected = activeMode == SpatialAudioMode.OFF,
            onClick = {
                onSelectSpatialMode(SpatialAudioMode.OFF)
                onSpatialAudioToggle(false)
            }
        )
        AppleRowDivider()
        AppleNavigationRow(
            title = "Fixed",
            subtitle = "Externalized 3D soundstage fixed to your headphones",
            selected = activeMode == SpatialAudioMode.FIXED,
            onClick = {
                onSelectSpatialMode(SpatialAudioMode.FIXED)
                onSpatialAudioToggle(true)
                if (modelSpec.supportsHeadTracking) onHeadTrackingToggle(false)
            }
        )
        if (modelSpec.supportsHeadTracking) {
            AppleRowDivider()
            val htSubtitle = if (activeMode == SpatialAudioMode.HEAD_TRACKED) {
                "Anchors soundstage in space as you turn your head (${uiState.airPodsHeadTrackingStatus})"
            } else {
                "Keeps soundstage fixed in space using AirPods head tracking"
            }
            AppleNavigationRow(
                title = "Head Tracked",
                subtitle = htSubtitle,
                selected = activeMode == SpatialAudioMode.HEAD_TRACKED,
                onClick = {
                    onSelectSpatialMode(SpatialAudioMode.HEAD_TRACKED)
                    onHeadTrackingToggle(true)
                    onSpatialAudioToggle(true)
                }
            )
        }
    }

    if (activeMode == SpatialAudioMode.HEAD_TRACKED) {
        OutlinedButton(
            onClick = onRecenterSpatialAudio,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.CenterFocusStrong,
                contentDescription = null,
                tint = colors.accentBlue,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Re-center Soundstage", color = colors.accentBlue, fontWeight = FontWeight.SemiBold)
        }
    }

    AppleGroupedSection {
        AppleNavigationRow(
            title = "Open Android Sound Settings",
            subtitle = "Enable system Spatial Audio under Bluetooth device or Sound settings",
            leadingBadgeColor = colors.accentBlue,
            leadingIcon = Icons.Rounded.Settings,
            onClick = onOpenSoundSettings
        )
    }

    AppleSliderCard(
        title = "Left / Right Balance",
        valueText = when {
            abs(uiState.audioBalance) < 0.02f -> "Center"
            uiState.audioBalance < 0f -> "L ${(-uiState.audioBalance * 100).roundToInt()}%"
            else -> "R ${(uiState.audioBalance * 100).roundToInt()}%"
        },
        value = uiState.audioBalance,
        onValueChange = onBalanceChange,
        valueRange = -1f..1f,
        startLabel = "Left",
        endLabel = "Right",
        footer = if (dspSessionCount > 0) {
            "DSP Balance Active ($dspSessionCount active audio session${if (dspSessionCount == 1) "" else "s"})."
        } else {
            "Start media playback to attach Android DynamicsProcessing channel gain balance."
        }
    )

    if (abs(uiState.audioBalance) >= 0.02f) {
        TextButton(onClick = onResetBalance, modifier = Modifier.fillMaxWidth()) {
            Text("Center Balance", color = colors.accentBlue)
        }
    }
}

@Composable
private fun ConnectToDeviceSheetContent(
    connectAutomatically: Boolean,
    onSelect: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AppleSheetHeader(title = "Connect to This Device", onDismiss = onDismiss)

    AppleGroupedSection(
        footer = "Choose whether your AirPods switch audio here automatically or only when they were last connected to this device."
    ) {
        AppleNavigationRow(
            title = "Automatically",
            selected = connectAutomatically,
            onClick = { onSelect(true) }
        )
        AppleRowDivider()
        AppleNavigationRow(
            title = "When Last Connected to This Device",
            selected = !connectAutomatically,
            onClick = { onSelect(false) }
        )
    }
}

@Composable
private fun MicrophoneSheetContent(
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AppleSheetHeader(title = "Microphone", onDismiss = onDismiss)

    AppleGroupedSection(
        footer = "Automatic lets either AirPod act as the active microphone when needed."
    ) {
        listOf("Automatic", "Always Left AirPod" to "Always Left", "Always Right AirPod" to "Always Right")
            .forEachIndexed { idx, entry ->
                val (label, key) = if (entry is Pair<*, *>) {
                    entry.first as String to entry.second as String
                } else {
                    (entry as String) to entry
                }
                if (idx > 0) AppleRowDivider()
                AppleNavigationRow(
                    title = label,
                    selected = selected == key,
                    onClick = { onSelect(key) }
                )
            }
    }
}

@Composable
private fun HeadGesturesSheetContent(
    uiState: SonoKitUiState,
    onToggle: (Boolean) -> Unit,
    onStartTest: ((Boolean) -> Unit) -> Unit,
    onStopTest: () -> Unit,
    onRecheckPermissions: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppleColors.current
    val context = LocalContext.current
    val orientation = uiState.airPodsHeadOrientation

    fun checkPhonePerms(): Boolean {
        val hasRead = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        val hasCallLog = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
        val hasContacts = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        val hasAnswer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ANSWER_PHONE_CALLS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        return hasRead && hasAnswer && hasCallLog && hasContacts
    }

    var hasPhonePerms by remember { mutableStateOf(checkPhonePerms()) }
    var hasRingPolicyAccess by remember {
        mutableStateOf(
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
                ?.isNotificationPolicyAccessGranted == true
        )
    }
    var testResultText by remember { mutableStateOf<String?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPhonePerms = checkPhonePerms()
                hasRingPolicyAccess = (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
                    ?.isNotificationPolicyAccessGranted == true
                onRecheckPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPhonePerms = checkPhonePerms()
        onRecheckPermissions()
    }

    AppleSheetHeader(title = "Head Gestures", onDismiss = onDismiss)

    AppleGroupedSection(
        footer = "Nod your head up and down to answer incoming calls, or shake left and right to decline."
    ) {
        AppleToggleRow(
            title = "Head Gestures",
            checked = uiState.airPodsHeadGestures,
            onCheckedChange = onToggle
        )
        AppleRowDivider()
        AppleNavigationRow(
            title = "Accept / Reply",
            value = "Nod (Yes)",
            enabled = false,
            showChevron = false
        )
        AppleRowDivider()
        AppleNavigationRow(
            title = "Decline / Dismiss",
            value = "Shake (No)",
            enabled = false,
            showChevron = false
        )
    }

    if (!hasRingPolicyAccess) {
        AppleGroupedSection(
            title = "Ringtone Suppression Access",
            footer = "Allow Notification Policy access so SonoKit can silence the phone ringtone while announcing callers and listening for your head gesture."
        ) {
            AppleNavigationRow(
                title = "Allow Ringtone Suppression",
                leadingBadgeColor = colors.accentBlue,
                leadingIcon = Icons.Rounded.NotificationsOff,
                onClick = {
                    try {
                        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Throwable) {
                    }
                }
            )
        }
    }

    if (!hasPhonePerms) {
        AppleGroupedSection(
            title = "Call Control & Caller ID Permissions",
            footer = "Grant Phone State, Answer Calls, Call Log, and Contacts permissions so head gestures can answer/decline calls and announce callers."
        ) {
            AppleNavigationRow(
                title = "Allow Call Control & Caller ID",
                leadingBadgeColor = colors.accentGreen,
                leadingIcon = Icons.Rounded.Phone,
                onClick = {
                    val perms = buildList {
                        add(Manifest.permission.READ_PHONE_STATE)
                        add(Manifest.permission.READ_CALL_LOG)
                        add(Manifest.permission.READ_CONTACTS)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            add(Manifest.permission.ANSWER_PHONE_CALLS)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }.toTypedArray()
                    permissionLauncher.launch(perms)
                }
            )
        }
    }

    val imuReadout = String.format(
        Locale.US,
        "Pitch %.0f° · Yaw %.0f° | H %.1f · V %.1f",
        orientation.pitchDegrees,
        orientation.yawDegrees,
        orientation.horizontalAccel,
        orientation.verticalAccel
    )

    AppleGroupedSection(
        title = "Gesture Calibration & Test",
        footer = (testResultText ?: "Live IMU: ${uiState.airPodsLastHeadGesture ?: uiState.airPodsHeadTrackingStatus}") +
            "\n$imuReadout"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sensors,
                    contentDescription = null,
                    tint = if (uiState.airPodsHeadGestureTesting) colors.accentGreen else colors.accentBlue
                )
                Column {
                    Text(
                        text = if (uiState.airPodsHeadGestureTesting) "Listening for Nod or Shake…" else "Test Head Gestures",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (uiState.airPodsHeadGestureTesting) "Nod or shake while wearing both AirPods" else "Verify real-time 0x17 IMU detection",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Button(
                onClick = {
                    if (uiState.airPodsHeadGestureTesting) {
                        onStopTest()
                    } else {
                        testResultText = "Waiting for nod (Yes) or shake (No)…"
                        onStartTest { accepted ->
                            testResultText = if (accepted) "Result: Nod (Yes) detected!" else "Result: Shake (No) detected!"
                        }
                    }
                },
                colors = if (uiState.airPodsHeadGestureTesting) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (uiState.airPodsHeadGestureTesting) "Stop" else "Start Test")
            }
        }
    }
}

@Composable
private fun AccessibilitySheetContent(
    modelSpec: AppleModelSpec,
    uiState: SonoKitUiState,
    onPressHoldSpeedChange: (String) -> Unit,
    onPressHoldDurationChange: (String) -> Unit,
    onOneBudAncToggle: (Boolean) -> Unit,
    onToneVolumeChange: (Int) -> Unit,
    onVolumeSwipeToggle: (Boolean) -> Unit,
    onVolumeSwipeDurationChange: (String) -> Unit,
    onCaseChargingSoundsToggle: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppleColors.current
    var localToneVolume by remember(uiState.airPodsToneVolume) {
        mutableIntStateOf(uiState.airPodsToneVolume)
    }

    AppleSheetHeader(title = "Accessibility", onDismiss = onDismiss)

    if (modelSpec.supportsStemControls) {
        AppleGroupedSection(
            title = "Press Speed",
            footer = "Adjust the speed required to press two or three times on your AirPods."
        ) {
            listOf("Default", "Slower", "Slowest").forEachIndexed { idx, opt ->
                if (idx > 0) AppleRowDivider()
                AppleNavigationRow(
                    title = opt,
                    selected = uiState.airPodsPressHoldSpeed == opt,
                    onClick = { onPressHoldSpeedChange(opt) }
                )
            }
        }

        AppleGroupedSection(
            title = "Press and Hold Duration",
            footer = "Adjust the duration required to press and hold on your AirPods."
        ) {
            listOf("Default", "Shorter", "Shortest").forEachIndexed { idx, opt ->
                if (idx > 0) AppleRowDivider()
                AppleNavigationRow(
                    title = opt,
                    selected = uiState.airPodsPressHoldDuration == opt,
                    onClick = { onPressHoldDurationChange(opt) }
                )
            }
        }
    }

    if (modelSpec.supportsOneBudAnc) {
        AppleGroupedSection(
            title = "Noise Control",
            footer = "Allow Noise Cancellation when only one AirPod is in your ear."
        ) {
            AppleToggleRow(
                title = "Noise Cancellation with One AirPod",
                checked = uiState.airPodsOneBudAnc,
                onCheckedChange = onOneBudAncToggle
            )
        }
    }

    if (modelSpec.supportsToneVolume) {
        AppleSliderCard(
            title = "Tone Volume",
            valueText = "$localToneVolume%",
            value = localToneVolume.toFloat(),
            onValueChange = { localToneVolume = it.roundToInt() },
            onValueChangeFinished = { onToneVolumeChange(localToneVolume) },
            valueRange = 15f..100f,
            startLabel = "15%",
            endLabel = "100%",
            footer = "Adjust the volume of sound effects played by your AirPods (15%–100%)."
        )
    }

    if (modelSpec.supportsVolumeSwipe) {
        AppleGroupedSection(
            title = "Volume Control",
            footer = "Swipe up or down on the AirPods stem to adjust media volume."
        ) {
            AppleToggleRow(
                title = "Volume Swipe",
                checked = uiState.airPodsVolumeSwipe,
                onCheckedChange = onVolumeSwipeToggle
            )
        }

        if (uiState.airPodsVolumeSwipe) {
            AppleGroupedSection(
                title = "Volume Swipe Duration",
                footer = "Adjust how long you wait between swipes on the stem."
            ) {
                listOf("Default", "Longer", "Longest").forEachIndexed { idx, opt ->
                    if (idx > 0) AppleRowDivider()
                    AppleNavigationRow(
                        title = opt,
                        selected = uiState.airPodsVolumeSwipeDuration == opt,
                        onClick = { onVolumeSwipeDurationChange(opt) }
                    )
                }
            }
        }
    }

    if (modelSpec.supportsCaseChargingSounds) {
        AppleGroupedSection(
            footer = "Plays chimes from the charging case speaker when placed on a charger or battery is low."
        ) {
            AppleToggleRow(
                title = "Enable Charging Case Sounds",
                checked = uiState.airPodsCaseChargingSounds,
                onCheckedChange = onCaseChargingSoundsToggle
            )
        }
    }

    AppleGroupedSection {
        AppleNavigationRow(
            title = "Android System Accessibility Settings",
            value = "",
            onClick = onOpenAccessibilitySettings
        )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = "Changes are written directly over Apple AAP (0x09).",
        color = colors.textSecondary,
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun VersionInfoSheetContent(
    modelSpec: AppleModelSpec,
    info: AirPodsHardwareInfo,
    fallbackSerial: String?,
    fallbackFirmware: String?,
    fallbackModelNo: String?,
    onDismiss: () -> Unit
) {
    AppleSheetHeader(title = "About AirPods", onDismiss = onDismiss)

    val modelNumber = info.modelNumber.ifBlank { fallbackModelNo.orEmpty() }.ifBlank { "—" }
    val serial = info.serialNumber.ifBlank { fallbackSerial.orEmpty() }.ifBlank { "—" }
    val fw1 = info.version1.ifBlank { fallbackFirmware.orEmpty() }.ifBlank { "—" }

    AppleGroupedSection(title = "Hardware") {
        AppleNavigationRow("Model Name", value = modelSpec.name, enabled = false, showChevron = false)
        AppleRowDivider()
        AppleNavigationRow("Model Number", value = modelNumber, enabled = false, showChevron = false)
        AppleRowDivider()
        AppleNavigationRow("Chipset", value = modelSpec.chipset, enabled = false, showChevron = false)
        AppleRowDivider()
        AppleNavigationRow("Manufacturer", value = info.manufacturer.ifBlank { "Apple Inc." }, enabled = false, showChevron = false)
    }

    AppleGroupedSection(title = "Serial Numbers") {
        AppleNavigationRow("Case / System", value = serial, enabled = false, showChevron = false)
        if (info.leftSerialNumber.isNotBlank()) {
            AppleRowDivider()
            AppleNavigationRow("Left AirPod", value = info.leftSerialNumber, enabled = false, showChevron = false)
        }
        if (info.rightSerialNumber.isNotBlank()) {
            AppleRowDivider()
            AppleNavigationRow("Right AirPod", value = info.rightSerialNumber, enabled = false, showChevron = false)
        }
    }

    AppleGroupedSection(title = "Firmware & Revisions") {
        AppleNavigationRow("Version", value = fw1, enabled = false, showChevron = false)
        if (info.version2.isNotBlank()) {
            AppleRowDivider()
            AppleNavigationRow("Audio DSP Build", value = info.version2, enabled = false, showChevron = false)
        }
        if (info.version3.isNotBlank()) {
            AppleRowDivider()
            AppleNavigationRow("Case Firmware", value = info.version3, enabled = false, showChevron = false)
        }
        if (info.hardwareRevision.isNotBlank()) {
            AppleRowDivider()
            AppleNavigationRow("Hardware Revision", value = info.hardwareRevision, enabled = false, showChevron = false)
        }
        if (info.updaterIdentifier.isNotBlank()) {
            AppleRowDivider()
            AppleNavigationRow("Updater Identifier", value = info.updaterIdentifier, enabled = false, showChevron = false)
        }
    }
}

@Composable
private fun FindMySheetContent(
    deviceName: String,
    uiState: SonoKitUiState,
    onPlaySound: () -> Unit,
    onRefreshLocation: () -> Unit,
    onOpenMap: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppleColors.current
    val context = LocalContext.current

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    var hasLocPerm by remember { mutableStateOf(hasLocationPermission()) }
    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasLocPerm = hasLocationPermission()
        if (hasLocPerm) {
            onRefreshLocation()
        }
    }

    val battery = uiState.airPodsBatteryStatus ?: uiState.batteryState
    val rssi = uiState.airPodsBleRssi ?: uiState.rssi
    val proximityLabel = when {
        rssi == null -> "Waiting for BLE Beacon"
        rssi >= -55 -> "Right Here (< 1m)"
        rssi >= -72 -> "Nearby (1–4m)"
        else -> "Far (> 4m)"
    }
    val lastSeenLabel = uiState.airPodsCaseLastSeenMs?.let { ts ->
        SimpleDateFormat("h:mm:ss a", Locale.getDefault()).format(Date(ts))
    } ?: "Not yet seen"

    AppleSheetHeader(title = "Find My · $deviceName", onDismiss = onDismiss)

    AppleGroupedSection(
        title = "Charging Case Telemetry",
        footer = "Case battery & lid state are read over AAP (0x04) and Continuity BLE (0x004C)."
    ) {
        AppleNavigationRow(
            title = "Case Battery",
            value = battery.case?.let { "$it%${if (battery.isCaseCharging) " · Charging" else ""}" } ?: "—",
            leadingBadgeColor = if (battery.isCaseCharging) colors.accentGreen else Color(0xFF8E8E93),
            leadingIcon = if (battery.isCaseCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
            enabled = false,
            showChevron = false
        )
        AppleRowDivider(58)
        AppleNavigationRow(
            title = "Case Lid State",
            value = when (uiState.airPodsCaseLidOpen) {
                true -> "Open"
                false -> "Closed"
                null -> "Unknown"
            },
            enabled = false,
            showChevron = false
        )
        AppleRowDivider(58)
        AppleNavigationRow(
            title = "Apple Proximity Keys (IRK / AES)",
            value = if (uiState.airPodsHasProximityKeys) "Synced" else "Pending",
            leadingBadgeColor = if (uiState.airPodsHasProximityKeys) colors.accentGreen else Color(0xFFFF9500),
            leadingIcon = Icons.Rounded.VerifiedUser,
            enabled = false,
            showChevron = false
        )
    }

    AppleGroupedSection(
        title = "BLE Proximity Signal",
        footer = "Signal strength updates live whenever your AirPods or Case broadcast Continuity advertisements."
    ) {
        AppleNavigationRow(
            title = "Proximity",
            value = proximityLabel,
            enabled = false,
            showChevron = false
        )
        AppleRowDivider()
        AppleNavigationRow(
            title = "BLE Signal Strength",
            value = rssi?.let { "$it dBm" } ?: "—",
            enabled = false,
            showChevron = false
        )
        AppleRowDivider()
        AppleNavigationRow(
            title = "Last Beacon Seen",
            value = lastSeenLabel,
            enabled = false,
            showChevron = false
        )
    }

    AppleGroupedSection(
        title = "Last Known Location",
        footer = "Records your phone's last known GPS/Network coordinates whenever your AirPods connect or broadcast."
    ) {
        AppleNavigationRow(
            title = "Location Snapshot",
            subtitle = uiState.airPodsLastLocationLabel ?: if (hasLocPerm) "Tap Refresh Location below" else "Grant location access to record coordinates",
            leadingBadgeColor = colors.accentBlue,
            leadingIcon = Icons.Rounded.LocationOn,
            enabled = false,
            showChevron = false
        )
        AppleRowDivider(58)
        if (!hasLocPerm) {
            AppleNavigationRow(
                title = "Grant Location Access",
                leadingBadgeColor = colors.accentGreen,
                leadingIcon = Icons.Rounded.MyLocation,
                onClick = {
                    locationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            )
        } else {
            AppleNavigationRow(
                title = "Refresh Location Snapshot",
                leadingBadgeColor = colors.accentBlue,
                leadingIcon = Icons.Rounded.MyLocation,
                onClick = onRefreshLocation
            )
        }
        if (uiState.airPodsLastLocationCoords != null) {
            AppleRowDivider(58)
            AppleNavigationRow(
                title = "Open in Maps",
                onClick = onOpenMap
            )
        }
    }

    Button(
        onClick = onPlaySound,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Play Sound on AirPods", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

