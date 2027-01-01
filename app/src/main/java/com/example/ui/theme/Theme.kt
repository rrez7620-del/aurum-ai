package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AurumExtendedColors(
    val voidBg: Color = ObsidianVoid,
    val cardBg: Color = ObsidianCard,
    val cardTranslucent: Color = ObsidianCardTranslucent,
    val elevatedBg: Color = ObsidianElevated,
    val border: Color = HairlineBorder,
    val gridLine: Color = SubtleGrid,
    val gold: Color = GoldPrimary,
    val goldBright: Color = GoldBright,
    val goldMutedBg: Color = GoldMutedBg,
    val cyan: Color = CyanAccent,
    val cyanBright: Color = CyanBright,
    val cyanDeep: Color = CyanDeep,
    val cyanMutedBg: Color = CyanMutedBg,
    val bull: Color = BullEmerald,
    val bullBright: Color = BullBright,
    val bullMutedBg: Color = BullMutedBg,
    val bear: Color = BearCrimson,
    val bearBright: Color = BearBright,
    val bearMutedBg: Color = BearMutedBg,
    val neutral: Color = NeutralAmber,
    val neutralMutedBg: Color = NeutralMutedBg,
    val textPrimary: Color = TextPrimary,
    val textSecondary: Color = TextSecondary,
    val textMuted: Color = TextMuted
)

val LocalAurumColors = staticCompositionLocalOf { AurumExtendedColors() }

private val AurumDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = TextOnGold,
    primaryContainer = GoldDeep,
    onPrimaryContainer = GoldBright,
    secondary = CyanAccent,
    onSecondary = TextOnCyan,
    secondaryContainer = CyanDeep,
    onSecondaryContainer = CyanBright,
    tertiary = BullEmerald,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    outline = HairlineBorder,
    outlineVariant = SubtleGrid,
    error = BearCrimson,
    onError = TextPrimary,
    errorContainer = BearMutedBg,
    onErrorContainer = BearBright
)

val AurumShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AurumTheme(content: @Composable () -> Unit) {
    val extendedColors = AurumExtendedColors()
    CompositionLocalProvider(LocalAurumColors provides extendedColors) {
        MaterialTheme(
            colorScheme = AurumDarkColorScheme,
            typography = AurumTypography,
            shapes = AurumShapes,
            content = content
        )
    }
}

object AurumTokens {
    val colors: AurumExtendedColors
        @Composable get() = LocalAurumColors.current
}
