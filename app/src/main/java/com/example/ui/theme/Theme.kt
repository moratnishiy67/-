package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DrunskyDarkColorScheme = darkColorScheme(
    primary = DrunskyAmber,
    onPrimary = DrunskyOnAmber,
    primaryContainer = DrunskyAmberContainer,
    onPrimaryContainer = DrunskyAmberBright,
    secondary = DrunskyMint,
    onSecondary = DrunskyOnMint,
    secondaryContainer = DrunskyMintContainer,
    onSecondaryContainer = DrunskyMint,
    tertiary = DrunskyCoral,
    onTertiary = DrunskyText,
    tertiaryContainer = DrunskyCoralContainer,
    onTertiaryContainer = DrunskyCoral,
    background = DrunskyBgDeep,
    onBackground = DrunskyText,
    surface = DrunskyBg,
    onSurface = DrunskyText,
    surfaceVariant = DrunskyCard,
    onSurfaceVariant = DrunskyTextMuted,
    surfaceContainerLowest = DrunskyBgDeep,
    surfaceContainerLow = DrunskyBg,
    surfaceContainer = DrunskyCard,
    surfaceContainerHigh = DrunskyCardHigh,
    surfaceContainerHighest = DrunskyCardElevated,
    outline = DrunskyOutline,
    outlineVariant = DrunskyOutlineSubtle,
    error = DrunskyCoral,
    onError = DrunskyBgDeep,
    errorContainer = DrunskyCoralContainer,
    onErrorContainer = DrunskyCoral,
)

private val DrunskyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DrunskyTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DrunskyDarkColorScheme,
        typography = Typography,
        shapes = DrunskyShapes,
        content = content,
    )
}
