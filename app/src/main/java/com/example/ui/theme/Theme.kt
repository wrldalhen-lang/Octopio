package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KrakenColorScheme = darkColorScheme(
  primary = BioCyan,
  onPrimary = AbyssVoid,
  primaryContainer = AbyssSurfaceElevated,
  onPrimaryContainer = BioCyan,
  secondary = BrassGold,
  onSecondary = AbyssVoid,
  secondaryContainer = ColorTokens.BrassContainer,
  onSecondaryContainer = BrassGold,
  tertiary = CoralStrike,
  onTertiary = AbyssVoid,
  background = AbyssVoid,
  onBackground = PearlWhite,
  surface = AbyssSurface,
  onSurface = PearlWhite,
  surfaceVariant = AbyssSurfaceElevated,
  onSurfaceVariant = MistText,
  outline = AbyssOutline,
  outlineVariant = ColorTokens.SubtleBorder,
  error = CoralStrike,
  onError = PearlWhite,
)

private object ColorTokens {
  val BrassContainer = androidx.compose.ui.graphics.Color(0xFF3A2A10)
  val SubtleBorder = androidx.compose.ui.graphics.Color(0x443EF2FF)
}

val KrakenShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
)

@Composable
fun KrakenStrikeTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = KrakenColorScheme,
    typography = KrakenTypography,
    shapes = KrakenShapes,
    content = content,
  )
}
