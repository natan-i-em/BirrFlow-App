package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// One family, used with intent: Bricolage Grotesque (variable font, Google Fonts, OFL license).
// Put the file at res/font/bricolage_grotesque.ttf. Variable axes need API 26+.
// Amharic (Ethiopic) text falls back to the system Noto Sans Ethiopic automatically.

// Plus Jakarta Sans typography
private fun fontPlusJakarta(weight: FontWeight) = Font(
  resId = R.font.plus_jakarta_sans,
  weight = weight
)

val PlusJakartaSansFamily = FontFamily(
  fontPlusJakarta(FontWeight.Normal),
  fontPlusJakarta(FontWeight.Medium),
  fontPlusJakarta(FontWeight.SemiBold),
  fontPlusJakarta(FontWeight.Bold),
  fontPlusJakarta(FontWeight.ExtraBold)
)

val BricolageFamily = PlusJakartaSansFamily

private fun style(
  weight: FontWeight,
  size: Int,
  line: Int,
  tracking: Double = 0.0
) = TextStyle(
  fontFamily = PlusJakartaSansFamily,
  fontWeight = weight,
  fontSize = size.sp,
  lineHeight = line.sp,
  letterSpacing = tracking.sp
)

val AppTypography = Typography(
  displayLarge = style(FontWeight.ExtraBold, 54, 58, -1.6),
  displayMedium = style(FontWeight.ExtraBold, 42, 46, -1.2),
  displaySmall = style(FontWeight.Bold, 34, 38, -0.8),
  headlineLarge = style(FontWeight.Bold, 30, 34, -0.6),
  headlineMedium = style(FontWeight.Bold, 26, 30, -0.4),
  headlineSmall = style(FontWeight.SemiBold, 22, 27, -0.2),
  titleLarge = style(FontWeight.SemiBold, 20, 26, -0.1),
  titleMedium = style(FontWeight.SemiBold, 16, 22),
  titleSmall = style(FontWeight.Medium, 14, 20),
  bodyLarge = style(FontWeight.Normal, 16, 24),
  bodyMedium = style(FontWeight.Normal, 14, 21),
  bodySmall = style(FontWeight.Normal, 12, 17),
  labelLarge = style(FontWeight.Medium, 14, 20),
  labelMedium = style(FontWeight.Medium, 12, 16),
  labelSmall = style(FontWeight.Medium, 11, 15)
)

// Money gets its own styles: tabular figures so digits line up in lists and never jiggle as values change.
val MoneyHero = style(FontWeight.ExtraBold, 48, 52, -1.4).copy(fontFeatureSettings = "tnum")
val MoneyLarge = style(FontWeight.Bold, 30, 34, -0.6).copy(fontFeatureSettings = "tnum")
val MoneyRow = style(FontWeight.SemiBold, 16, 22).copy(fontFeatureSettings = "tnum")