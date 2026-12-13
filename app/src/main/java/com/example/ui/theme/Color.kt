package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ────────────── Official BirrFlow Light Theme Brand Tokens ──────────────
val LightBackground = Color(0xFFF8FAFC)     // Crisp Off-White Page Background
val LightSurface = Color(0xFFFFFFFF)        // Pure White Surface Cards
val LightSurfaceVariant = Color(0xFFF1F5F9) // Light Slate Input Container
val LightTextPrimary = Color(0xFF0F172A)    // Deep Charcoal Primary Text
val LightTextSecondary = Color(0xFF475569)  // Slate Secondary Copy
val LightHairline = Color(0xFFE2E8F0)       // Subtle Hairline Borders

val BrandGold = Color(0xFFD4AF37)          // Premium Gold Primary Accent
val BrandGoldTint = Color(0xFFFEF08A)      // Soft Gold Container
val BrandNavy = Color(0xFF163B65)          // Trust Navy Header & Cards
val BrandNavySurface = Color(0xFF1E293B)   // Dark Slate Secondary
val BrandGreen = Color(0xFF16845B)         // Success Green Inflow
val BrandGreenTint = Color(0xFFDCFCE7)     // Soft Green Container
val BrandOutflowRed = Color(0xFFDC2626)    // Outflow & Alert Red
val BrandOutflowRedTint = Color(0xFFFEE2E2)

val BrandCharcoal = Color(0xFF0B0F14)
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
