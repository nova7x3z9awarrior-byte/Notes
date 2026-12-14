package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.model.AppThemeStyle

val SignalOrange = Color(0xFFFF4514)
val SignalOrangePressed = Color(0xFFE83B0C)
val SignalOrangeSoft = Color(0xFFFF6B42)

// Bento Studio Dark mode tokens (Default — 100% solid opaque)
val DarkBg = Color(0xFF0D0D0F)
val DarkCard = Color(0xFF1A1A1D)
val DarkHero = Color(0xFF161618)
val DarkSubtleFill = Color(0xFF252529)
val DarkNavBg = Color(0xFF1C1C1F)
val DarkTextPrimary = Color(0xFFF5F5F7)
val DarkTextSecondary = Color(0xFF9A9AA0)
val DarkBorder = Color(0xFF2C2C2F)

// Bento Studio Light mode tokens (100% solid opaque)
val LightBg = Color(0xFFF4F4F1)
val LightCard = Color(0xFFFFFFFF)
val LightHero = Color(0xFF111111)
val LightSubtleFill = Color(0xFFF4F4F1)
val LightNavBg = Color(0xFF141414)
val LightTextPrimary = Color(0xFF111111)
val LightTextSecondary = Color(0xFF787873)
val LightBorder = Color(0xFFE8E8E3)

// Modular Tech theme tokens (100% solid opaque)
val ModularRed = Color(0xFFE51919)
val ModularRedSoftDark = Color(0xFF381618)
val ModularRedSoftLight = Color(0xFFFBE2E2)

// Mobile Bento theme tokens (Default — 100% solid opaque, zero dots)
val VioletPrimary = Color(0xFF7C3AED)
val VioletSoft = Color(0xFF8B5CF6)
val VioletDeep = Color(0xFF6D28D9)
val EmeraldAccent = Color(0xFF10B981)
val RoseAccent = Color(0xFFF43F5E)
val RoseDeep = Color(0xFFE11D48)

@Immutable
data class BentoColors(
  val isDark: Boolean,
  val background: Color,
  val cardSurface: Color,
  val heroSurface: Color,
  val subtleFill: Color,
  val floatingNavBg: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val borderSubtle: Color,
  val heroBorder: Color,
  val accent: Color,
  val dotMatrix: Color,
  val dotMatrixDarkCard: Color,
  val toggleTrackOff: Color,
  val mutedDot: Color,
  val activeDot: Color,
  val speedDialItemBg: Color,
  val navActivePillBg: Color,
  val navInactiveContent: Color,
  val navBorder: Color,
  val heroBadgeBg: Color,
  val heroBadgeBorder: Color,
  val heroPillBg: Color,
)

@Immutable
data class ModularTechColors(
  val isDark: Boolean,
  val background: Color,
  val card: Color,
  val cardElevated: Color,
  val cardHover: Color,
  val pillBg: Color,
  val pillActiveBg: Color,
  val pillActiveText: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val borderSubtle: Color,
  val borderStrong: Color,
  val accentRed: Color,
  val accentRedSoft: Color,
  val pinnedBorder: Color,
  val navBg: Color,
  val sheetBg: Color,
  val dotPattern: Color,
)

@Immutable
data class MobileBentoColors(
  val isDark: Boolean,
  val bgApp: Color,
  val bgCard: Color,
  val bgCardHover: Color,
  val bgElevated: Color,
  val borderSubtle: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val footerBg: Color,
  val footerBorder: Color,
  val toggleTrackOff: Color,
  val heroBorder: Color,
  val heroPillBg: Color,
  val heroDivider: Color,
  val heroLime: Color,
  val violetSoftBg: Color,
  val violetText: Color,
  val skySoftBg: Color,
  val skyText: Color,
  val emeraldSoftBg: Color,
  val emeraldText: Color,
  val amberSoftBg: Color,
  val amberText: Color,
  val roseSoftBg: Color,
  val roseText: Color,
  val pinkSoftBg: Color,
  val pinkText: Color,
)

val DarkBentoColors = BentoColors(
  isDark = true,
  background = DarkBg,
  cardSurface = DarkCard,
  heroSurface = DarkHero,
  subtleFill = DarkSubtleFill,
  floatingNavBg = DarkNavBg,
  textPrimary = DarkTextPrimary,
  textSecondary = DarkTextSecondary,
  borderSubtle = DarkBorder,
  heroBorder = Color(0xFF2B2B2E),
  accent = SignalOrange,
  dotMatrix = Color(0xFF28282C),
  dotMatrixDarkCard = Color(0xFF2B2B2F),
  toggleTrackOff = Color(0xFF2C2C2E),
  mutedDot = Color(0xFF343438),
  activeDot = SignalOrange,
  speedDialItemBg = Color(0xFF232327),
  navActivePillBg = Color(0xFF3A3A3D),
  navInactiveContent = Color(0xFF8A8A8E),
  navBorder = Color(0xFF333337),
  heroBadgeBg = Color(0xFF391D18),
  heroBadgeBorder = Color(0xFF6B2A1B),
  heroPillBg = Color(0xFF2D2D30),
)

val LightBentoColors = BentoColors(
  isDark = false,
  background = LightBg,
  cardSurface = LightCard,
  heroSurface = LightHero,
  subtleFill = LightSubtleFill,
  floatingNavBg = LightNavBg,
  textPrimary = LightTextPrimary,
  textSecondary = LightTextSecondary,
  borderSubtle = LightBorder,
  heroBorder = Color(0xFF111111),
  accent = SignalOrange,
  dotMatrix = Color(0xFFDFDFD9),
  dotMatrixDarkCard = Color(0xFF303030),
  toggleTrackOff = Color(0xFF2C2C2E),
  mutedDot = Color(0xFFDFDFDA),
  activeDot = Color(0xFF111111),
  speedDialItemBg = Color(0xFF141414),
  navActivePillBg = Color(0xFF333333),
  navInactiveContent = Color(0xFF8A8A8E),
  navBorder = Color(0xFF292929),
  heroBadgeBg = Color(0xFF341812),
  heroBadgeBorder = Color(0xFF662717),
  heroPillBg = Color(0xFF292929),
)

val DarkModularTechColors = ModularTechColors(
  isDark = true,
  background = Color(0xFF0A0A0C),
  card = Color(0xFF151518),
  cardElevated = Color(0xFF1D1D21),
  cardHover = Color(0xFF232328),
  pillBg = Color(0xFF1C1C20),
  pillActiveBg = Color(0xFFF5F5F7),
  pillActiveText = Color(0xFF0A0A0C),
  textPrimary = Color(0xFFF5F5F7),
  textSecondary = Color(0xFF9898A0),
  textMuted = Color(0xFF5E5E66),
  borderSubtle = Color(0xFF27272B),
  borderStrong = Color(0xFF39393F),
  accentRed = ModularRed,
  accentRedSoft = ModularRedSoftDark,
  pinnedBorder = Color(0xFF661617),
  navBg = Color(0xFF16161A),
  sheetBg = Color(0xFF121215),
  dotPattern = Color(0xFF26262A),
)

val LightModularTechColors = ModularTechColors(
  isDark = false,
  background = Color(0xFFECEEF2),
  card = Color(0xFFFFFFFF),
  cardElevated = Color(0xFFF7F8FA),
  cardHover = Color(0xFFF0F2F5),
  pillBg = Color(0xFFE2E5EB),
  pillActiveBg = Color(0xFF141416),
  pillActiveText = Color(0xFFFFFFFF),
  textPrimary = Color(0xFF141416),
  textSecondary = Color(0xFF5C606A),
  textMuted = Color(0xFF8C929E),
  borderSubtle = Color(0xFFE3E5EA),
  borderStrong = Color(0xFFCFD3DC),
  accentRed = ModularRed,
  accentRedSoft = ModularRedSoftLight,
  pinnedBorder = Color(0xFFF2AEAE),
  navBg = Color(0xFFFFFFFF),
  sheetBg = Color(0xFFFFFFFF),
  dotPattern = Color(0xFFE0E2E8),
)

val DarkMobileBentoColors = MobileBentoColors(
  isDark = true,
  bgApp = Color(0xFF09090B),
  bgCard = Color(0xFF16161A),
  bgCardHover = Color(0xFF1D1D22),
  bgElevated = Color(0xFF222228),
  borderSubtle = Color(0xFF28282E),
  textPrimary = Color(0xFFF4F4F5),
  textSecondary = Color(0xFFA1A1AA),
  textMuted = Color(0xFF71717A),
  footerBg = Color(0xFF18181D),
  footerBorder = Color(0xFF2E2E35),
  toggleTrackOff = Color(0xFF3F3F46),
  heroBorder = Color(0xFF945DF0),
  heroPillBg = Color(0xFF8F5FF6),
  heroDivider = Color(0xFF915AF0),
  heroLime = Color(0xFFBEF264),
  violetSoftBg = Color(0xFF261C3D),
  violetText = Color(0xFFA78BFA),
  skySoftBg = Color(0xFF17273B),
  skyText = Color(0xFF38BDF8),
  emeraldSoftBg = Color(0xFF152C26),
  emeraldText = Color(0xFF34D399),
  amberSoftBg = Color(0xFF2E2416),
  amberText = Color(0xFFFBBF24),
  roseSoftBg = Color(0xFF2C1A21),
  roseText = Color(0xFFFB7185),
  pinkSoftBg = Color(0xFF33192B),
  pinkText = Color(0xFFF472B6),
)

val LightMobileBentoColors = MobileBentoColors(
  isDark = false,
  bgApp = Color(0xFFF4F4F7),
  bgCard = Color(0xFFFFFFFF),
  bgCardHover = Color(0xFFF9F9FB),
  bgElevated = Color(0xFFECEEF2),
  borderSubtle = Color(0xFFEAEAEF),
  textPrimary = Color(0xFF111114),
  textSecondary = Color(0xFF52525B),
  textMuted = Color(0xFF71717A),
  footerBg = Color(0xFFFFFFFF),
  footerBorder = Color(0xFFE4E4EA),
  toggleTrackOff = Color(0xFFD4D4D8),
  heroBorder = Color(0xFF945DF0),
  heroPillBg = Color(0xFF8F5FF6),
  heroDivider = Color(0xFF915AF0),
  heroLime = Color(0xFFBEF264),
  violetSoftBg = Color(0xFFEFE9FE),
  violetText = Color(0xFF7C3AED),
  skySoftBg = Color(0xFFE3F2FD),
  skyText = Color(0xFF0284C7),
  emeraldSoftBg = Color(0xFFE2F7EE),
  emeraldText = Color(0xFF059669),
  amberSoftBg = Color(0xFFFEF3DC),
  amberText = Color(0xFFD97706),
  roseSoftBg = Color(0xFFFFE7EC),
  roseText = Color(0xFFE11D48),
  pinkSoftBg = Color(0xFFFCE7F3),
  pinkText = Color(0xFFDB2777),
)

val LocalBentoColors = staticCompositionLocalOf { DarkBentoColors }
val LocalModularColors = staticCompositionLocalOf { DarkModularTechColors }
val LocalMobileBentoColors = staticCompositionLocalOf { DarkMobileBentoColors }
val LocalAppThemeStyle = staticCompositionLocalOf { AppThemeStyle.MOBILE_BENTO }
