package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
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

private val LightFin = FinColors(
  inflow = Pine, outflow = Hibiscus, warning = Marigold,
  inflowContainer = PineTint, outflowContainer = HibiscusTint, warningContainer = MarigoldTint,
  heatGain = HeatGainLight, heatLoss = HeatLossLight, heatEmpty = CottonSunk
)

private val DarkFin = FinColors(
  inflow = PineLight, outflow = HibiscusLight, warning = MarigoldLight,
  inflowContainer = PineDarkTint, outflowContainer = HibiscusDarkTint, warningContainer = MarigoldDarkTint,
  heatGain = HeatGainDark, heatLoss = HeatLossDark, heatEmpty = NightSunk
)

val LocalFinColors = staticCompositionLocalOf { LightFin }

val MaterialTheme.fin: FinColors
  @Composable @ReadOnlyComposable get() = LocalFinColors.current

private val LightColorScheme = lightColorScheme(
  primary = Pine,
  onPrimary = Color.White,
  primaryContainer = PineTint,
  onPrimaryContainer = OnPineTint,
  secondary = Marigold,
  onSecondary = Ink,
  secondaryContainer = MarigoldTint,
  onSecondaryContainer = OnMarigoldTint,
  tertiary = Hibiscus,
  onTertiary = Color.White,
  tertiaryContainer = HibiscusTint,
  onTertiaryContainer = OnHibiscusTint,
  background = Cotton,
  onBackground = Ink,
  surface = CottonRaised,
  onSurface = Ink,
  surfaceVariant = CottonSunk,
  onSurfaceVariant = InkSoft,
  outline = Color(0xFFCBD5E1),
  outlineVariant = Line,
  error = Hibiscus,
  onError = Color.White,
  // Requires Material3 1.2+. Delete these five lines if your version doesn't have them.
  surfaceContainerLowest = CottonRaised,
  surfaceContainerLow = CottonRaised,
  surfaceContainer = CottonRaised,
  surfaceContainerHigh = CottonRaised,
  surfaceContainerHighest = CottonRaised
)

private val DarkColorScheme = darkColorScheme(
  primary = PineLight,
  onPrimary = Color(0xFF06241A),
  primaryContainer = PineDarkTint,
  onPrimaryContainer = Color(0xFFC8F0DC),
  secondary = MarigoldLight,
  onSecondary = Color(0xFF2E2000),
  secondaryContainer = MarigoldDarkTint,
  onSecondaryContainer = Color(0xFFFBE2A6),
  tertiary = HibiscusLight,
  onTertiary = Color(0xFF3B0A15),
  tertiaryContainer = HibiscusDarkTint,
  onTertiaryContainer = Color(0xFFFBCBD3),
  background = Night,
  onBackground = Chalk,
  surface = Night,
  onSurface = Chalk,
  surfaceVariant = NightRaised,
  onSurfaceVariant = ChalkSoft,
  outline = Color(0xFF5E7268),
  outlineVariant = NightLine,
  error = HibiscusLight,
  onError = Color(0xFF3B0A15),
  surfaceContainerLowest = NightSunk,
  surfaceContainerLow = NightRaised,
  surfaceContainer = NightRaised,
  surfaceContainerHigh = NightRaised,
  surfaceContainerHighest = NightRaised
)

// Radii follow hierarchy instead of one radius everywhere:
// small controls are tight, the hero balance card is generous, sheets are the roundest.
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
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val fin = if (darkTheme) DarkFin else LightFin

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
      }
    }
  }

  CompositionLocalProvider(LocalFinColors provides fin) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content
    )
  }
}