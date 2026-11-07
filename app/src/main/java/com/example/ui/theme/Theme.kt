package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val VeritasDarkColorScheme = darkColorScheme(
  primary = CryptCyan,
  onPrimary = Color(0xFF002026),
  primaryContainer = CryptCyanContainer,
  onPrimaryContainer = CryptCyan,
  secondary = InvestigativeGold,
  onSecondary = Color(0xFF261900),
  secondaryContainer = Color(0xFF4D3800),
  onSecondaryContainer = InvestigativeGold,
  tertiary = ShieldGreen,
  onTertiary = Color(0xFF002114),
  tertiaryContainer = ShieldGreenContainer,
  onTertiaryContainer = ShieldGreen,
  background = NoirBackground,
  onBackground = NoirTextPrimary,
  surface = NoirSurface,
  onSurface = NoirTextPrimary,
  surfaceVariant = NoirSurfaceElevated,
  onSurfaceVariant = NoirTextSecondary,
  outline = NoirBorder,
  error = BurnRed,
  onError = Color.White,
  errorContainer = BurnRedContainer,
  onErrorContainer = BurnRed
)

@Composable
fun VeritasTheme(
  content: @Composable () -> Unit
) {
  MaterialTheme(
    colorScheme = VeritasDarkColorScheme,
    typography = Typography,
    content = content
  )
}
