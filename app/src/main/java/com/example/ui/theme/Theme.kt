package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.example.data.model.AppThemeStyle

private val AppDarkColorScheme = darkColorScheme(
  primary = SignalOrange,
  onPrimary = Color.White,
  secondary = DarkTextSecondary,
  onSecondary = Color.White,
  background = DarkBg,
  onBackground = DarkTextPrimary,
  surface = DarkCard,
  onSurface = DarkTextPrimary,
  surfaceVariant = DarkSubtleFill,
  onSurfaceVariant = DarkTextSecondary,
  outline = DarkBorder,
)

private val AppLightColorScheme = lightColorScheme(
  primary = SignalOrange,
  onPrimary = Color.White,
  secondary = LightTextSecondary,
  onSecondary = Color.White,
  background = LightBg,
  onBackground = LightTextPrimary,
  surface = LightCard,
  onSurface = LightTextPrimary,
  surfaceVariant = LightSubtleFill,
  onSurfaceVariant = LightTextSecondary,
  outline = LightBorder,
)

private val ModularDarkColorScheme = darkColorScheme(
  primary = ModularRed,
  onPrimary = Color.White,
  secondary = DarkModularTechColors.textSecondary,
  onSecondary = Color.White,
  background = DarkModularTechColors.background,
  onBackground = DarkModularTechColors.textPrimary,
  surface = DarkModularTechColors.card,
  onSurface = DarkModularTechColors.textPrimary,
  surfaceVariant = DarkModularTechColors.cardElevated,
  onSurfaceVariant = DarkModularTechColors.textSecondary,
  outline = DarkModularTechColors.borderSubtle,
)

private val ModularLightColorScheme = lightColorScheme(
  primary = ModularRed,
  onPrimary = Color.White,
  secondary = LightModularTechColors.textSecondary,
  onSecondary = Color.White,
  background = LightModularTechColors.background,
  onBackground = LightModularTechColors.textPrimary,
  surface = LightModularTechColors.card,
  onSurface = LightModularTechColors.textPrimary,
  surfaceVariant = LightModularTechColors.cardElevated,
  onSurfaceVariant = LightModularTechColors.textSecondary,
  outline = LightModularTechColors.borderSubtle,
)

private val MobileDarkColorScheme = darkColorScheme(
  primary = VioletPrimary,
  onPrimary = Color.White,
  secondary = DarkMobileBentoColors.textSecondary,
  onSecondary = Color.White,
  background = DarkMobileBentoColors.bgApp,
  onBackground = DarkMobileBentoColors.textPrimary,
  surface = DarkMobileBentoColors.bgCard,
  onSurface = DarkMobileBentoColors.textPrimary,
  surfaceVariant = DarkMobileBentoColors.bgElevated,
  onSurfaceVariant = DarkMobileBentoColors.textSecondary,
  outline = DarkMobileBentoColors.borderSubtle,
)

private val MobileLightColorScheme = lightColorScheme(
  primary = VioletPrimary,
  onPrimary = Color.White,
  secondary = LightMobileBentoColors.textSecondary,
  onSecondary = Color.White,
  background = LightMobileBentoColors.bgApp,
  onBackground = LightMobileBentoColors.textPrimary,
  surface = LightMobileBentoColors.bgCard,
  onSurface = LightMobileBentoColors.textPrimary,
  surfaceVariant = LightMobileBentoColors.bgElevated,
  onSurfaceVariant = LightMobileBentoColors.textSecondary,
  outline = LightMobileBentoColors.borderSubtle,
)

@Composable
fun MyNotesTheme(
  darkTheme: Boolean = true,
  themeStyle: AppThemeStyle = AppThemeStyle.MOBILE_BENTO,
  content: @Composable () -> Unit,
) {
  val modularColors = if (darkTheme) DarkModularTechColors else LightModularTechColors
  val mobileColors = if (darkTheme) DarkMobileBentoColors else LightMobileBentoColors
  val baseBento = if (darkTheme) DarkBentoColors else LightBentoColors
  val bentoColors = when (themeStyle) {
    AppThemeStyle.MOBILE_BENTO -> baseBento.copy(
      background = mobileColors.bgApp,
      cardSurface = mobileColors.bgCard,
      heroSurface = VioletDeep,
      subtleFill = mobileColors.bgElevated,
      floatingNavBg = mobileColors.footerBg,
      textPrimary = mobileColors.textPrimary,
      textSecondary = mobileColors.textSecondary,
      borderSubtle = mobileColors.borderSubtle,
      heroBorder = mobileColors.heroBorder,
      accent = VioletPrimary,
      toggleTrackOff = mobileColors.toggleTrackOff,
      activeDot = VioletPrimary,
      speedDialItemBg = mobileColors.bgCard,
      navActivePillBg = VioletPrimary,
      navInactiveContent = mobileColors.textSecondary,
      navBorder = mobileColors.footerBorder,
      heroBadgeBg = mobileColors.violetSoftBg,
      heroBadgeBorder = VioletPrimary,
      heroPillBg = mobileColors.heroPillBg,
    )
    AppThemeStyle.MODULAR_TECH -> baseBento.copy(
      background = modularColors.background,
      cardSurface = modularColors.card,
      heroSurface = if (darkTheme) modularColors.card else Color(0xFF141416),
      subtleFill = modularColors.cardElevated,
      floatingNavBg = modularColors.navBg,
      textPrimary = modularColors.textPrimary,
      textSecondary = modularColors.textSecondary,
      borderSubtle = modularColors.borderSubtle,
      heroBorder = modularColors.borderStrong,
      accent = modularColors.accentRed,
      dotMatrix = modularColors.dotPattern,
      toggleTrackOff = modularColors.pillBg,
      activeDot = modularColors.accentRed,
      heroBadgeBg = modularColors.accentRedSoft,
      heroBadgeBorder = modularColors.accentRed,
    )
    AppThemeStyle.BENTO_STUDIO -> baseBento
  }

  val colorScheme = when (themeStyle) {
    AppThemeStyle.MOBILE_BENTO -> if (darkTheme) MobileDarkColorScheme else MobileLightColorScheme
    AppThemeStyle.BENTO_STUDIO -> if (darkTheme) AppDarkColorScheme else AppLightColorScheme
    AppThemeStyle.MODULAR_TECH -> if (darkTheme) ModularDarkColorScheme else ModularLightColorScheme
  }

  CompositionLocalProvider(
    LocalBentoColors provides bentoColors,
    LocalModularColors provides modularColors,
    LocalMobileBentoColors provides mobileColors,
    LocalAppThemeStyle provides themeStyle,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      content = content,
    )
  }
}
