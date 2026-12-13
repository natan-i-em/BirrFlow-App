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

private val BirrFlowFin = FinColors(
  inflow = BrandGreen, outflow = BrandOutflowRed, warning = BrandGold,
  inflowContainer = BrandGreenTint, outflowContainer = BrandOutflowRedTint, warningContainer = BrandGoldTint,
  heatGain = HeatGainLight, heatLoss = HeatLossLight, heatEmpty = LightSurfaceVariant
)

val LocalFinColors = staticCompositionLocalOf { BirrFlowFin }

val MaterialTheme.fin: FinColors
  @Composable @ReadOnlyComposable get() = LocalFinColors.current

private val BirrFlowLightColorScheme = lightColorScheme(
  primary = BrandGold,
  onPrimary = Color.White,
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

private val AppShapes = Shapes(
  extraSmall = RoundedCornerShape(4.dp),   // tags, heatmap cells
  small = RoundedCornerShape(8.dp),        // chips, inputs
  medium = RoundedCornerShape(12.dp),      // list groups, standard cards
  large = RoundedCornerShape(24.dp),       // hero balance card
  extraLarge = RoundedCornerShape(32.dp)   // bottom sheets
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
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
      }
    }
  }

  CompositionLocalProvider(LocalFinColors provides BirrFlowFin) {
    MaterialTheme(
      colorScheme = BirrFlowLightColorScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content
    )
  }
}
