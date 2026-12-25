package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Primary brand palette — Heirloom Velvet & Ivory Holiday Stationery
val PineEmerald = Color(0xFF0F3A2F)
val PineEmeraldLight = Color(0xFF1B5A49)
val PineEmeraldDark = Color(0xFF09231C)

val CranberryVelvet = Color(0xFF9E2A2B)
val CranberrySoft = Color(0xFFF6E3E3)
val CranberryLight = Color(0xFFD96B6C)

val ChampagneGold = Color(0xFFC9A24B)
val ChampagneGoldLight = Color(0xFFE8CE8A)
val ChampagneGoldMuted = Color(0xFF8E6E24)

val WarmIvory = Color(0xFFFDF8F0)
val SoftLinen = Color(0xFFF5ECE0)
val PaperCream = Color(0xFFFFFDF9)
val PaperEdge = Color(0xFFE6D9C6)

val EspressoInk = Color(0xFF1C2A24)
val MutedPineInk = Color(0xFF5A6B63)

// Dark mode palette — Velvet Winter Night
val NightPineBg = Color(0xFF0B1F1A)
val NightPineSurface = Color(0xFF122C25)
val NightPineContainer = Color(0xFF1A3A31)
val SnowWhiteText = Color(0xFFF4F6F4)
val FrostMutedText = Color(0xFFB5C7C0)

// Festive sheet paper palettes
data class SheetPalette(
    val paperBg: Color,
    val headerBg: Color,
    val accent: Color,
    val gold: Color,
    val ink: Color,
    val secondaryInk: Color,
    val border: Color,
    val lineColor: Color,
    val chipBg: Color,
    val chipText: Color,
)

val EmeraldGoldPalette = SheetPalette(
    paperBg = Color(0xFFFBF7EE),
    headerBg = Color(0xFF0F3A2F),
    accent = Color(0xFF0F3A2F),
    gold = Color(0xFFC9A24B),
    ink = Color(0xFF1B2B24),
    secondaryInk = Color(0xFF51665C),
    border = Color(0xFFD7C28D),
    lineColor = Color(0xFFE7DEC9),
    chipBg = Color(0xFFE5EFEA),
    chipText = Color(0xFF0F3A2F),
)

val WinterForestPalette = SheetPalette(
    paperBg = Color(0xFFF5F8FC),
    headerBg = Color(0xFF28435E),
    accent = Color(0xFF2F5275),
    gold = Color(0xFFA9BBD1),
    ink = Color(0xFF1E2D3D),
    secondaryInk = Color(0xFF536980),
    border = Color(0xFFC7D5E5),
    lineColor = Color(0xFFE0E8F2),
    chipBg = Color(0xFFE3ECF6),
    chipText = Color(0xFF28435E),
)

val CranberryHollyPalette = SheetPalette(
    paperBg = Color(0xFFFDF5F3),
    headerBg = Color(0xFF7D2224),
    accent = Color(0xFF9E2A2B),
    gold = Color(0xFFCBA052),
    ink = Color(0xFF2E1E1E),
    secondaryInk = Color(0xFF6E5050),
    border = Color(0xFFE4C5BE),
    lineColor = Color(0xFFF0DDD8),
    chipBg = Color(0xFFF5E1DF),
    chipText = Color(0xFF8C2425),
)

val CreamGoldPalette = SheetPalette(
    paperBg = Color(0xFFFFFCF3),
    headerBg = Color(0xFF8A6826),
    accent = Color(0xFFA47A29),
    gold = Color(0xFFD2AE5E),
    ink = Color(0xFF2E2618),
    secondaryInk = Color(0xFF6E5F44),
    border = Color(0xFFE5D2A5),
    lineColor = Color(0xFFF1E6C8),
    chipBg = Color(0xFFF6ECD1),
    chipText = Color(0xFF7A5A1B),
)

val StarryNightPalette = SheetPalette(
    paperBg = Color(0xFF142238),
    headerBg = Color(0xFF0D1727),
    accent = Color(0xFFE6C875),
    gold = Color(0xFFE6C875),
    ink = Color(0xFFF4F1E8),
    secondaryInk = Color(0xFFB7C3D6),
    border = Color(0xFF3A4F70),
    lineColor = Color(0xFF223552),
    chipBg = Color(0xFF213452),
    chipText = Color(0xFFF0D894),
)

val FrostBluePalette = SheetPalette(
    paperBg = Color(0xFFF2F9F9),
    headerBg = Color(0xFF235C63),
    accent = Color(0xFF2B717A),
    gold = Color(0xFF9AC5C9),
    ink = Color(0xFF183135),
    secondaryInk = Color(0xFF4B6D72),
    border = Color(0xFFBED8DA),
    lineColor = Color(0xFFDCEBEC),
    chipBg = Color(0xFFDFEFF0),
    chipText = Color(0xFF20585F),
)
