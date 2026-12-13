package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** Finance-specific colors that Material's scheme has no slot for. Use via MaterialTheme.fin */
@Immutable
data class FinColors(
  val inflow: Color,
  val outflow: Color,
  val warning: Color,
  val inflowContainer: Color,
  val outflowContainer: Color,
  val warningContainer: Color,
  val heatGain: List<Color>,   // 4 steps, weakest → strongest
  val heatLoss: List<Color>,   // 4 steps, weakest → strongest
  val heatEmpty: Color
)

private val DinarLightFin = FinColors(
  inflow = BrandGreen, outflow = BrandOutflowRed, warning = BrandGold,
  inflowContainer = BrandGreenTint, outflowContainer = BrandOutflowRedTint, warningContainer = BrandGoldTint,
  heatGain = HeatGainLight, heatLoss = HeatLossLight, heatEmpty = LightSurfaceVariant
)

private val DinarDarkFin = FinColors(
  inflow = Color(0xFF75C9A3), outflow = Color(0xFFE08B82), warning = Color(0xFFE1C46A),
  inflowContainer = Color(0xFF214A3B), outflowContainer = Color(0xFF552F2C), warningContainer = Color(0xFF514622),
  heatGain = HeatGainDark, heatLoss = HeatLossDark, heatEmpty = Color(0xFF243943)
)

val LocalFinColors = staticCompositionLocalOf { DinarLightFin }

val MaterialTheme.fin: FinColors
  @Composable @ReadOnlyComposable get() = LocalFinColors.current

private val DinarLightColorScheme = lightColorScheme(
  primary = BrandGold,
  onPrimary = BrandNavy,
  primaryContainer = BrandGoldTint,
  onPrimaryContainer = LightTextPrimary,
  secondary = BrandNavy,
  onSecondary = Color.White,
  secondaryContainer = LightSurfaceVariant,
  onSecondaryContainer = LightTextPrimary,
  tertiary = BrandGreen,
  onTertiary = Color.White,
  tertiaryContainer = BrandGreenTint,
  onTertiaryContainer = BrandGreen,
  background = LightBackground,
  onBackground = LightTextPrimary,
  surface = LightSurface,
  onSurface = LightTextPrimary,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightTextSecondary,
  outline = LightHairline,
  outlineVariant = LightHairline,
  error = BrandOutflowRed,
  onError = Color.White,
  surfaceContainerLowest = LightSurface,
  surfaceContainerLow = LightSurface,
  surfaceContainer = LightSurface,
  surfaceContainerHigh = LightSurfaceVariant,
  surfaceContainerHighest = LightSurfaceVariant
)

private val DinarDarkColorScheme = darkColorScheme(
  primary = Color(0xFFE1C46A),
  onPrimary = Color(0xFF30270B),
  primaryContainer = Color(0xFF514622),
  onPrimaryContainer = Color(0xFFF6E7AD),
  secondary = Color(0xFF87B7A2),
  onSecondary = Color(0xFF0B3326),
  secondaryContainer = Color(0xFF214A3B),
  onSecondaryContainer = Color(0xFFD2E9DD),
  tertiary = Color(0xFF75C9A3),
  onTertiary = Color(0xFF093222),
  tertiaryContainer = Color(0xFF214A3B),
  onTertiaryContainer = Color(0xFFB4E5CE),
  background = Color(0xFF101D24),
  onBackground = Color(0xFFE5E9E3),
  surface = Color(0xFF17272F),
  onSurface = Color(0xFFE5E9E3),
  surfaceVariant = Color(0xFF243943),
  onSurfaceVariant = Color(0xFFB6C4C5),
  outline = Color(0xFF53656A),
  outlineVariant = Color(0xFF354950),
  error = Color(0xFFE08B82),
  onError = Color(0xFF3B1110),
  surfaceContainerLowest = Color(0xFF0C171D),
  surfaceContainerLow = Color(0xFF14232A),
  surfaceContainer = Color(0xFF17272F),
  surfaceContainerHigh = Color(0xFF1D3038),
  surfaceContainerHighest = Color(0xFF243943)
)

private val AppShapes = Shapes(
  extraSmall = RoundedCornerShape(4.dp),
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(18.dp),
  extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun FinCfoTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit
) {
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
      }
    }
  }

  CompositionLocalProvider(LocalFinColors provides if (darkTheme) DinarDarkFin else DinarLightFin) {
    MaterialTheme(
      colorScheme = if (darkTheme) DinarDarkColorScheme else DinarLightColorScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content
    )
  }
}
