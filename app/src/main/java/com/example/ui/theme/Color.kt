package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Dinar brand palette: ledger ink, archive ivory, coin gold, and restrained status colors.
val LightBackground = Color(0xFFF7F3E8)
val LightSurface = Color(0xFFFCFBF7)
val LightSurfaceVariant = Color(0xFFEEEBDD)
val LightTextPrimary = Color(0xFF102634)
val LightTextSecondary = Color(0xFF52666F)
val LightHairline = Color(0xFFDEDCCF)

val BrandGold = Color(0xFFC9A12B)
val BrandGoldTint = Color(0xFFF3E7BB)
val BrandNavy = Color(0xFF102634)
val BrandNavySurface = Color(0xFF193949)
val BrandGreen = Color(0xFF1D6A50)
val BrandGreenTint = Color(0xFFDFECE4)
val BrandOutflowRed = Color(0xFFA44D45)
val BrandOutflowRedTint = Color(0xFFF3E2DE)

val BrandCharcoal = BrandNavy
val BrandIvory = LightTextPrimary
val BrandLightGray = LightTextSecondary

// Legacy alias mappings for 100% theme consistency
val InflowGreen = BrandGreen
val OutflowRed = BrandOutflowRed
val Marigold = BrandGold
val MarigoldTint = BrandGoldTint
val MarigoldLight = BrandGold
val Pine = BrandGreen
val PineTint = BrandGreenTint
val PineLight = BrandGreen
val Hibiscus = BrandOutflowRed
val HibiscusTint = BrandOutflowRedTint

val PaletteMidnight = LightTextPrimary
val PaletteDeepNavy = LightSurface
val PaletteSteelBlue = LightSurfaceVariant
val PalettePeriwinkle = LightTextSecondary
val PaletteWarmCream = LightTextPrimary

val Cotton = LightBackground
val CottonRaised = LightSurface
val CottonSunk = LightSurfaceVariant
val Ink = LightTextPrimary
val InkSoft = LightTextSecondary
val Line = LightHairline

val Night = LightBackground
val NightRaised = LightSurface
val NightSunk = LightSurfaceVariant
val NightLine = LightHairline
val Chalk = LightTextPrimary
val ChalkSoft = LightTextSecondary

// Heatmap ramps
val HeatGainLight = listOf(Color(0xFFDCFCE7), Color(0xFF86EFAC), Color(0xFF22C55E), Color(0xFF15803D))
val HeatLossLight = listOf(Color(0xFFFEE2E2), Color(0xFFFCA5A5), Color(0xFFEF4444), Color(0xFFB91C1C))
val HeatGainDark = HeatGainLight
val HeatLossDark = HeatLossLight

// Ethiopian bank brand colors (unchanged)
val CbePurple = Color(0xFF68297A)
val TelebirrBlue = Color(0xFF0066CC)
val AwashBlue = Color(0xFF004B87)
val BoaGold = Color(0xFFD97706)
