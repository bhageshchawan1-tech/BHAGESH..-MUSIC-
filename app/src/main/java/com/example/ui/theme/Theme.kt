package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val BhageshDarkColorScheme =
  darkColorScheme(
    primary = NeonViolet,
    onPrimary = Color(0xFF140524),
    primaryContainer = ElectricPurple,
    onPrimaryContainer = BrightLavender,
    secondary = RadiantOrchid,
    onSecondary = Color(0xFF1B0422),
    secondaryContainer = ElevatedCard,
    onSecondaryContainer = SoftViolet,
    tertiary = NeonCyan,
    onTertiary = Color(0xFF021A20),
    background = ObsidianVoid,
    onBackground = PureMist,
    surface = DeepSpaceSurface,
    onSurface = PureMist,
    surfaceVariant = MidnightCard,
    onSurfaceVariant = MutedPlum,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = DeepSpaceSurface,
    surfaceContainer = MidnightCard,
    surfaceContainerHigh = ElevatedCard,
    surfaceContainerHighest = Color(0xFF2B1F4E),
    outline = GlassBorder,
    outlineVariant = SubtlePlum.copy(alpha = 0.45f),
    error = CoralError,
    onError = Color(0xFF2B0610),
    errorContainer = DarkErrorContainer,
    onErrorContainer = Color(0xFFFFD9E0),
  )

private val BhageshShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun BhageshMusicTheme(content: @Composable () -> Unit) {
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        val insetsController = WindowCompat.getInsetsController(window, view)
        insetsController.isAppearanceLightStatusBars = false
        insetsController.isAppearanceLightNavigationBars = false
      }
    }
  }

  MaterialTheme(
    colorScheme = BhageshDarkColorScheme,
    typography = BhageshTypography,
    shapes = BhageshShapes,
    content = content,
  )
}
