package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ── Direction: white cotton (netela) with pine-green ink and woven-border accents ──
// One quiet base, one strong brand color (pine), marigold for attention, hibiscus for money leaving.

// Light: cotton base
val Cotton = Color(0xFFF5F7F4)          // page background (cool white, not cream)
val CottonRaised = Color(0xFFFFFFFF)    // cards, sheets
val CottonSunk = Color(0xFFE9EEEA)      // inputs, empty heatmap days
val Ink = Color(0xFF14231D)             // primary text (green-black)
val InkSoft = Color(0xFF5B6B63)         // secondary text
val Line = Color(0xFFD9E1DB)            // hairlines

val Pine = Color(0xFF0F4D3A)            // brand / primary actions / money in
val PineTint = Color(0xFFD3E8DD)
val OnPineTint = Color(0xFF082A20)

val Marigold = Color(0xFFE8A317)        // attention, fees, warnings
val MarigoldTint = Color(0xFFFBE9BE)
val OnMarigoldTint = Color(0xFF4A3300)

val Hibiscus = Color(0xFFC2334D)        // money out
val HibiscusTint = Color(0xFFF6D5DB)
val OnHibiscusTint = Color(0xFF4A0E1A)

// Dark: deep green-black, softened accents (no neon)
val Night = Color(0xFF0D1512)
val NightRaised = Color(0xFF16211C)
val NightSunk = Color(0xFF0A100D)
val NightLine = Color(0xFF2B3A33)
val Chalk = Color(0xFFE8F0EA)
val ChalkSoft = Color(0xFF9BAFA4)

val PineLight = Color(0xFF7FD1AA)
val PineDarkTint = Color(0xFF1C3A2E)
val MarigoldLight = Color(0xFFF2BD4A)
val MarigoldDarkTint = Color(0xFF3D2E0A)
val HibiscusLight = Color(0xFFF08497)
val HibiscusDarkTint = Color(0xFF40161F)

// Heatmap ramps (weakest → strongest day)
val HeatGainLight = listOf(Color(0xFFDDEDE4), Color(0xFFA8D2BC), Color(0xFF4F9A78), Color(0xFF0F4D3A))
val HeatLossLight = listOf(Color(0xFFF7DCE1), Color(0xFFEBA5B2), Color(0xFFD8637A), Color(0xFFA5223B))
val HeatGainDark = listOf(Color(0xFF1C3A2E), Color(0xFF2C6A50), Color(0xFF4FA47F), Color(0xFF8FE0B8))
val HeatLossDark = listOf(Color(0xFF40161F), Color(0xFF7A2A3B), Color(0xFFB94A61), Color(0xFFF08497))

// Modern High-Contrast Fintech Palette
val InflowGreen = Color(0xFF10B981)
val OutflowRed = Color(0xFFEF4444)
val PaletteMidnight = Color(0xFF0F172A)
val PaletteDeepNavy = Color(0xFF1E293B)
val PaletteSteelBlue = Color(0xFF334155)
val PalettePeriwinkle = Color(0xFF94A3B8)
val PaletteWarmCream = Color(0xFFF8FAFC)

// Ethiopian bank brand colors (unchanged)
val CbePurple = Color(0xFF68297A)
val TelebirrBlue = Color(0xFF0066CC)
val AwashBlue = Color(0xFF004B87)
val BoaGold = Color(0xFFD97706)