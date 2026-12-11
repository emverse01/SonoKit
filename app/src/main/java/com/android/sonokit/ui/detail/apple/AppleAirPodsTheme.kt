package com.android.sonokit.ui.detail.apple

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AppleColors(
    val isDark: Boolean,
    val background: Color,
    val cardSurface: Color,
    val secondarySurface: Color,
    val selectedSegment: Color,
    val onSelectedSegment: Color,
    val capsuleBackground: Color,
    val accentBlue: Color,
    val accentGreen: Color,
    val accentRed: Color,
    val iconContainer: Color,
    val onIconContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val sectionHeader: Color,
    val divider: Color,
    val switchOffTrack: Color,
    val batteryTrack: Color
)

private val FallbackM3Colors = AppleColors(
    isDark = false,
    background = Color(0xFFFAF8FF),
    cardSurface = Color(0xFFEFEDF4),
    secondarySurface = Color(0xFFE9E7EF),
    selectedSegment = Color(0xFFDAE2FF),
    onSelectedSegment = Color(0xFF001848),
    capsuleBackground = Color(0xFFE3E2E9),
    accentBlue = Color(0xFF3E5AA9),
    accentGreen = Color(0xFF2B6B46),
    accentRed = Color(0xFFBA1A1A),
    iconContainer = Color(0xFFDCE2F9),
    onIconContainer = Color(0xFF151B2C),
    textPrimary = Color(0xFF1A1B21),
    textSecondary = Color(0xFF45464F),
    sectionHeader = Color(0xFF3E5AA9),
    divider = Color(0xFFFAF8FF),
    switchOffTrack = Color(0xFFE3E2E9),
    batteryTrack = Color(0xFFE3E2E9)
)

val LocalAppleColors = staticCompositionLocalOf { FallbackM3Colors }

/**
 * Provides Material 3 / Material You color tokens to the AirPods settings hierarchy
 * so the layout preserves Apple's complete feature set with native Google Expressive styling.
 */
@Composable
fun ProvideAppleAirPodsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val resolvedDark = darkTheme || scheme.surface.luminance() < 0.35f
    val colors = AppleColors(
        isDark = resolvedDark,
        background = scheme.surface,
        cardSurface = scheme.surfaceContainer,
        secondarySurface = scheme.surfaceContainerHigh,
        selectedSegment = scheme.primaryContainer,
        onSelectedSegment = scheme.onPrimaryContainer,
        capsuleBackground = scheme.surfaceContainerHighest,
        accentBlue = scheme.primary,
        accentGreen = if (resolvedDark) Color(0xFF7DD89A) else Color(0xFF1E7E45),
        accentRed = scheme.error,
        iconContainer = scheme.secondaryContainer,
        onIconContainer = scheme.onSecondaryContainer,
        textPrimary = scheme.onSurface,
        textSecondary = scheme.onSurfaceVariant,
        sectionHeader = scheme.primary,
        divider = scheme.surface,
        switchOffTrack = scheme.surfaceContainerHighest,
        batteryTrack = scheme.surfaceContainerHighest
    )
    CompositionLocalProvider(LocalAppleColors provides colors) {
        content()
    }
}

/**
 * Clean Material 3-shaded vector representation of Left + Right stemmed AirPods earbuds.
 */
@Composable
fun AppleEarbudPairArtwork(
    hasLeft: Boolean,
    hasRight: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp
) {
    val colors = LocalAppleColors.current
    val bodyTop = if (colors.isDark) Color(0xFFF0F0F5) else Color(0xFFFFFFFF)
    val bodyBottom = if (colors.isDark) Color(0xFFCACAD4) else Color(0xFFE2E2EA)
    val strokeColor = MaterialTheme.colorScheme.outlineVariant
    val ventColor = MaterialTheme.colorScheme.onSurfaceVariant

    Canvas(modifier = modifier.size(width = size * 1.25f, height = size)) {
        val w = this.size.width
        val h = this.size.height
        val budBrush = Brush.verticalGradient(listOf(bodyTop, bodyBottom))

        // Left bud
        val leftAlpha = if (hasLeft) 1f else 0.35f
        val leftCenterX = w * 0.30f
        drawRoundRect(
            brush = budBrush,
            topLeft = Offset(leftCenterX - w * 0.055f, h * 0.34f),
            size = Size(w * 0.11f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.055f, w * 0.055f),
            alpha = leftAlpha
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(leftCenterX - w * 0.055f, h * 0.34f),
            size = Size(w * 0.11f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.055f, w * 0.055f),
            style = Stroke(width = 1.dp.toPx()),
            alpha = leftAlpha
        )
        drawOval(
            brush = budBrush,
            topLeft = Offset(leftCenterX - w * 0.16f, h * 0.12f),
            size = Size(w * 0.28f, h * 0.32f),
            alpha = leftAlpha
        )
        drawOval(
            color = strokeColor,
            topLeft = Offset(leftCenterX - w * 0.16f, h * 0.12f),
            size = Size(w * 0.28f, h * 0.32f),
            style = Stroke(width = 1.dp.toPx()),
            alpha = leftAlpha
        )
        drawRoundRect(
            color = ventColor,
            topLeft = Offset(leftCenterX - w * 0.02f, h * 0.21f),
            size = Size(w * 0.035f, h * 0.10f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            alpha = leftAlpha
        )

        // Right bud
        val rightAlpha = if (hasRight) 1f else 0.35f
        val rightCenterX = w * 0.70f
        drawRoundRect(
            brush = budBrush,
            topLeft = Offset(rightCenterX - w * 0.055f, h * 0.34f),
            size = Size(w * 0.11f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.055f, w * 0.055f),
            alpha = rightAlpha
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(rightCenterX - w * 0.055f, h * 0.34f),
            size = Size(w * 0.11f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.055f, w * 0.055f),
            style = Stroke(width = 1.dp.toPx()),
            alpha = rightAlpha
        )
        drawOval(
            brush = budBrush,
            topLeft = Offset(rightCenterX - w * 0.12f, h * 0.12f),
            size = Size(w * 0.28f, h * 0.32f),
            alpha = rightAlpha
        )
        drawOval(
            color = strokeColor,
            topLeft = Offset(rightCenterX - w * 0.12f, h * 0.12f),
            size = Size(w * 0.28f, h * 0.32f),
            style = Stroke(width = 1.dp.toPx()),
            alpha = rightAlpha
        )
        drawRoundRect(
            color = ventColor,
            topLeft = Offset(rightCenterX - w * 0.015f, h * 0.21f),
            size = Size(w * 0.035f, h * 0.10f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            alpha = rightAlpha
        )
    }
}

/**
 * Clean Material 3-shaded vector representation of AirPods Charging Case.
 */
@Composable
fun AppleChargingCaseArtwork(
    isCharging: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp
) {
    val colors = LocalAppleColors.current
    val bodyTop = if (colors.isDark) Color(0xFFF0F0F5) else Color(0xFFFFFFFF)
    val bodyBottom = if (colors.isDark) Color(0xFFCACAD4) else Color(0xFFE2E2EA)
    val strokeColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val caseW = w * 0.84f
        val caseH = h * 0.72f
        val left = (w - caseW) / 2f
        val top = (h - caseH) / 2f

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(bodyTop, bodyBottom)),
            topLeft = Offset(left, top),
            size = Size(caseW, caseH),
            cornerRadius = CornerRadius(caseH * 0.34f, caseH * 0.34f)
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(left, top),
            size = Size(caseW, caseH),
            cornerRadius = CornerRadius(caseH * 0.34f, caseH * 0.34f),
            style = Stroke(width = 1.2.dp.toPx())
        )
        val seamY = top + caseH * 0.33f
        drawLine(
            color = strokeColor.copy(alpha = 0.8f),
            start = Offset(left + 2.dp.toPx(), seamY),
            end = Offset(left + caseW - 2.dp.toPx(), seamY),
            strokeWidth = 1.dp.toPx()
        )
        drawCircle(
            color = if (isCharging) colors.accentGreen else colors.accentBlue.copy(alpha = 0.55f),
            radius = 2.5.dp.toPx(),
            center = Offset(w / 2f, top + caseH * 0.52f)
        )
    }
}

/**
 * Clean Material 3-shaded vector representation of AirPods Max over-ear headphones.
 */
@Composable
fun AppleAirPodsMaxArtwork(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val isDark = LocalAppleColors.current.isDark
    val cupTop = if (isDark) Color(0xFFE5E5ED) else Color(0xFFF6F6FA)
    val cupBottom = if (isDark) Color(0xFFB5B5C2) else Color(0xFFD5D5E0)
    val bandColor = MaterialTheme.colorScheme.onSurfaceVariant

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val arch = Path().apply {
            moveTo(w * 0.18f, h * 0.56f)
            cubicTo(w * 0.18f, h * 0.12f, w * 0.82f, h * 0.12f, w * 0.82f, h * 0.56f)
        }
        drawPath(
            path = arch,
            color = bandColor,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(cupTop, cupBottom)),
            topLeft = Offset(w * 0.10f, h * 0.46f),
            size = Size(w * 0.22f, h * 0.36f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(cupTop, cupBottom)),
            topLeft = Offset(w * 0.68f, h * 0.46f),
            size = Size(w * 0.22f, h * 0.36f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
    }
}
