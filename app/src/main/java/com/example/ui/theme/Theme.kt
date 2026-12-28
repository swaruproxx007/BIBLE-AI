package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val SanctuaryDarkScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = ObsidianBg,
    primaryContainer = GoldContainer,
    onPrimaryContainer = GoldBright,
    secondary = GoldBright,
    onSecondary = ObsidianBg,
    secondaryContainer = GraphiteElevated,
    onSecondaryContainer = ParchmentWhite,
    tertiary = InfoSapphire,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = ParchmentWhite,
    surface = CharcoalSurface,
    onSurface = ParchmentWhite,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = SoftGrey,
    outline = SubtleBorder,
    outlineVariant = Color(0xFF22262E),
    error = ErrorCrimson,
    onError = Color.White,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = GraphiteCard,
    surfaceContainerHigh = GraphiteElevated,
    surfaceContainerHighest = Color(0xFF2E333D)
)

private val ParchmentLightScheme = lightColorScheme(
    primary = BronzePrimary,
    onPrimary = ParchmentCard,
    primaryContainer = BronzeContainer,
    onPrimaryContainer = InkPrimary,
    secondary = GoldMuted,
    onSecondary = ParchmentCard,
    secondaryContainer = ParchmentSurface,
    onSecondaryContainer = InkPrimary,
    tertiary = InfoSapphire,
    onTertiary = Color.White,
    background = ParchmentBg,
    onBackground = InkPrimary,
    surface = ParchmentSurface,
    onSurface = InkPrimary,
    surfaceVariant = ParchmentCard,
    onSurfaceVariant = InkSecondary,
    outline = ParchmentBorder,
    outlineVariant = Color(0xFFE5DEC9),
    error = ErrorCrimson,
    onError = Color.White,
    surfaceContainerLowest = ParchmentCard,
    surfaceContainerLow = ParchmentBg,
    surfaceContainer = ParchmentSurface,
    surfaceContainerHigh = Color(0xFFE7DFCF),
    surfaceContainerHighest = Color(0xFFDFD5C2)
)

private val BibleAiShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun BibleAiTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SanctuaryDarkScheme else ParchmentLightScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BibleAiTypography,
        shapes = BibleAiShapes,
        content = content
    )
}
