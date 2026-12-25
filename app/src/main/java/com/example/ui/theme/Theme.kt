package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = PineEmerald,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E8E1),
    onPrimaryContainer = PineEmeraldDark,
    secondary = CranberryVelvet,
    onSecondary = Color.White,
    secondaryContainer = CranberrySoft,
    onSecondaryContainer = Color(0xFF5A1112),
    tertiary = ChampagneGold,
    onTertiary = Color(0xFF281E05),
    tertiaryContainer = Color(0xFFF6E9C7),
    onTertiaryContainer = Color(0xFF3E2E07),
    background = WarmIvory,
    onBackground = EspressoInk,
    surface = PaperCream,
    onSurface = EspressoInk,
    surfaceVariant = SoftLinen,
    onSurfaceVariant = MutedPineInk,
    outline = PaperEdge,
    outlineVariant = Color(0xFFEDE2D3),
)

private val DarkColorScheme = darkColorScheme(
    primary = ChampagneGoldLight,
    onPrimary = Color(0xFF261D04),
    primaryContainer = PineEmeraldLight,
    onPrimaryContainer = Color(0xFFDDF1E9),
    secondary = CranberryLight,
    onSecondary = Color(0xFF3B090A),
    secondaryContainer = Color(0xFF5E1B1C),
    onSecondaryContainer = Color(0xFFFFDAD9),
    tertiary = ChampagneGold,
    onTertiary = Color(0xFF261D04),
    tertiaryContainer = Color(0xFF4A3912),
    onTertiaryContainer = Color(0xFFF7E4B0),
    background = NightPineBg,
    onBackground = SnowWhiteText,
    surface = NightPineSurface,
    onSurface = SnowWhiteText,
    surfaceVariant = NightPineContainer,
    onSurfaceVariant = FrostMutedText,
    outline = Color(0xFF35544B),
    outlineVariant = Color(0xFF213C35),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ZimniyBloknotTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
