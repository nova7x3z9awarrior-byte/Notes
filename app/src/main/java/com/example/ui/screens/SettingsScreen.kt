package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenshotMonitor
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppThemeStyle
import com.example.data.model.EditorTextSize
import com.example.data.model.NoteCardSize
import com.example.security.BiometricHelper
import com.example.ui.MyNotesUiState
import com.example.ui.components.MobileBentoToggleSwitch
import com.example.ui.components.ModularToggleSwitch
import com.example.ui.components.PillToggleSwitch
import com.example.ui.components.stretchOverscroll
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppThemeStyle
import com.example.ui.theme.LocalBentoColors
import com.example.ui.theme.LocalMobileBentoColors
import com.example.ui.theme.LocalModularColors
import com.example.ui.theme.ModularRed
import com.example.ui.theme.SignalOrange
import com.example.ui.theme.SpaceMonoFontFamily
import com.example.ui.theme.VioletPrimary
import java.io.File

@Composable
fun SettingsScreen(
  uiState: MyNotesUiState,
  onToggleDarkMode: () -> Unit,
  onSelectThemeStyle: (AppThemeStyle) -> Unit,
  onToggleWordCount: () -> Unit,
  onSelectCardSize: (NoteCardSize) -> Unit,
  onSelectTextSize: (EditorTextSize) -> Unit,
  onEditProfilePhoto: () -> Unit,
  onRemoveProfilePhoto: () -> Unit,
  onSetupPin: (String) -> Unit,
  onDisablePin: () -> Unit,
  onToggleBiometric: (Boolean) -> Unit,
  onToggleLockOnBackground: (Boolean) -> Unit,
  onToggleScreenShield: (Boolean) -> Unit,
  onRequestExport: (password: String?) -> Unit,
  onRequestImport: () -> Unit,
  onResetSampleNotes: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalBentoColors.current
  val modColors = LocalModularColors.current
  val mbColors = LocalMobileBentoColors.current
  val themeStyle = LocalAppThemeStyle.current
  val isMobileBento = themeStyle == AppThemeStyle.MOBILE_BENTO
  val isModular = themeStyle == AppThemeStyle.MODULAR_TECH
  val accentColor = colors.accent

  val context = LocalContext.current
  val biometricAvailable = remember(context) { BiometricHelper.isBiometricAvailable(context) }

  var showPinDialog by remember { mutableStateOf(false) }
  var showDisablePinConfirm by remember { mutableStateOf(false) }
  var showExportOptionsDialog by remember { mutableStateOf(false) }
  var showResetConfirm by remember { mutableStateOf(false) }

  val profileFile = remember(uiState.preferences.profileImagePath) {
    uiState.preferences.profileImagePath?.let { File(it) }?.takeIf { it.exists() }
  }

  val screenBg = when (themeStyle) {
    AppThemeStyle.MOBILE_BENTO -> mbColors.bgApp
    AppThemeStyle.MODULAR_TECH -> modColors.background
    AppThemeStyle.BENTO_STUDIO -> colors.background
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(screenBg)
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .widthIn(max = 640.dp)
        .align(Alignment.TopCenter)
        .stretchOverscroll(),
      contentPadding = PaddingValues(
        start = if (isModular) 18.dp else if (isMobileBento) 16.dp else 20.dp,
        end = if (isModular) 18.dp else if (isMobileBento) 16.dp else 20.dp,
        top = 12.dp,
        bottom = 180.dp
      ),
      verticalArrangement = Arrangement.spacedBy(if (isMobileBento) 12.dp else if (isModular) 11.dp else 14.dp)
    ) {
      item(key = "settings_header") {
        when (themeStyle) {
          AppThemeStyle.MOBILE_BENTO -> Surface(
            shape = RoundedCornerShape(22.dp),
            color = mbColors.bgCard,
            border = BorderStroke(1.dp, mbColors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = "Settings",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = mbColors.textPrimary
              )
              Text(
                text = "Customize appearance & card density",
                fontSize = 12.sp,
                color = mbColors.textMuted
              )
            }
          }

          AppThemeStyle.MODULAR_TECH -> Row(
            modifier = Modifier.padding(top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .shadow(8.dp, CircleShape, ambientColor = modColors.accentRed, spotColor = modColors.accentRed)
                .clip(CircleShape)
                .background(modColors.accentRed)
            )
            Text(
              text = "Settings",
              fontSize = 22.sp,
              fontWeight = FontWeight.Bold,
              color = modColors.textPrimary
            )
          }

          AppThemeStyle.BENTO_STUDIO -> Column(modifier = Modifier.padding(top = 4.dp)) {
            Text(
              text = "Preferences",
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              color = colors.textSecondary
            )
            Text(
              text = buildAnnotatedString {
                append("App ")
                withStyle(SpanStyle(color = colors.textSecondary, fontWeight = FontWeight.Normal)) {
                  append("Settings")
                }
              },
              fontSize = 24.sp,
              fontWeight = FontWeight.SemiBold,
              color = colors.textPrimary,
              letterSpacing = (-0.5).sp
            )
          }
        }
      }

      // Editable Profile & Brand Card
      item(key = "brand_profile_card") {
        val cardBg = when (themeStyle) {
          AppThemeStyle.MOBILE_BENTO -> mbColors.bgCard
          AppThemeStyle.MODULAR_TECH -> modColors.card
          AppThemeStyle.BENTO_STUDIO -> colors.heroSurface
        }
        val titleColor = if (themeStyle == AppThemeStyle.BENTO_STUDIO) Color.White else colors.textPrimary
        val subColor = if (themeStyle == AppThemeStyle.BENTO_STUDIO) Color(0xFFA0A0A5) else colors.textSecondary
        Surface(
          shape = RoundedCornerShape(if (isMobileBento) 22.dp else if (isModular) 24.dp else 26.dp),
          color = cardBg,
          border = when (themeStyle) {
            AppThemeStyle.MOBILE_BENTO -> BorderStroke(1.dp, mbColors.borderSubtle)
            AppThemeStyle.MODULAR_TECH -> BorderStroke(1.dp, modColors.borderSubtle)
            AppThemeStyle.BENTO_STUDIO -> if (colors.isDark) BorderStroke(1.dp, colors.heroBorder) else null
          },
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(52.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .clickable(onClick = onEditProfilePhoto)
                  .testTag("settings_profile_photo_button")
              ) {
                if (profileFile != null) {
                  AsyncImage(
                    model = profileFile,
                    contentDescription = "Profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .fillMaxSize()
                      .clip(RoundedCornerShape(16.dp))
                      .border(1.5.dp, accentColor, RoundedCornerShape(16.dp))
                  )
                } else {
                  Image(
                    painter = painterResource(id = R.drawable.ic_launcher_logo_fg),
                    contentDescription = "My Notes logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .fillMaxSize()
                      .clip(RoundedCornerShape(16.dp))
                      .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                  )
                }
                Box(
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .border(1.5.dp, cardBg, CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = "Edit photo",
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                  )
                }
              }

              Column {
                Text(
                  text = if (themeStyle == AppThemeStyle.BENTO_STUDIO) "My Notes°" else "My Notes",
                  fontSize = 15.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = titleColor
                )
                Text(
                  text = if (profileFile != null) "Custom profile photo active" else "Offline · AES-256 Encrypted",
                  fontFamily = if (isModular) SpaceMonoFontFamily else JetBrainsMonoFontFamily,
                  fontSize = 11.sp,
                  color = subColor
                )
              }
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Surface(
                onClick = onEditProfilePhoto,
                shape = CircleShape,
                color = if (isMobileBento) mbColors.violetSoftBg else accentColor,
                modifier = Modifier.testTag("change_profile_photo_button")
              ) {
                Text(
                  text = if (profileFile != null) "Edit" else "Photo",
                  color = if (isMobileBento) mbColors.violetText else Color.White,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
              }

              if (profileFile != null) {
                Surface(
                  onClick = onRemoveProfilePhoto,
                  shape = CircleShape,
                  color = if (isMobileBento) mbColors.roseSoftBg else colors.subtleFill,
                  modifier = Modifier
                    .size(34.dp)
                    .testTag("remove_profile_photo_button")
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.DeleteOutline,
                      contentDescription = "Remove profile photo",
                      tint = if (isMobileBento) mbColors.roseText else subColor,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }
              }
            }
          }
        }
      }

      // UI Theme Style Switcher Card (Mobile Bento Default, Bento Studio, Modular Tech)
      item(key = "theme_style_card") {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = when (themeStyle) {
            AppThemeStyle.MOBILE_BENTO -> mbColors.bgCard
            AppThemeStyle.MODULAR_TECH -> modColors.card
            AppThemeStyle.BENTO_STUDIO -> colors.cardSurface
          },
          border = BorderStroke(1.dp, colors.borderSubtle),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (isMobileBento) mbColors.violetSoftBg else colors.subtleFill),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Filled.Palette,
                  contentDescription = null,
                  tint = accentColor,
                  modifier = Modifier.size(17.dp)
                )
              }
              Column {
                Text(
                  text = "Interface Theme",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = colors.textPrimary
                )
                Text(
                  text = "Choose between Mobile Bento, Bento Studio, and Modular Tech",
                  fontSize = 11.5.sp,
                  color = colors.textSecondary
                )
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              AppThemeStyle.entries.forEach { style ->
                val active = uiState.preferences.themeStyle == style
                val previewDotColor = when (style) {
                  AppThemeStyle.MOBILE_BENTO -> VioletPrimary
                  AppThemeStyle.BENTO_STUDIO -> SignalOrange
                  AppThemeStyle.MODULAR_TECH -> ModularRed
                }
                val itemBg = when {
                  active && isMobileBento -> mbColors.violetSoftBg
                  active && isModular -> modColors.pillActiveBg
                  active -> colors.heroSurface
                  isMobileBento -> mbColors.bgElevated
                  isModular -> modColors.cardElevated
                  else -> colors.subtleFill
                }
                val itemTextColor = when {
                  active && isMobileBento -> mbColors.textPrimary
                  active && isModular -> modColors.pillActiveText
                  active -> Color.White
                  else -> colors.textPrimary
                }
                val itemSubColor = when {
                  active && isMobileBento -> mbColors.violetText
                  active && isModular -> modColors.pillActiveText
                  active -> Color(0xFFC4C4C8)
                  else -> colors.textSecondary
                }

                Surface(
                  onClick = { onSelectThemeStyle(style) },
                  shape = RoundedCornerShape(16.dp),
                  color = itemBg,
                  border = BorderStroke(
                    width = if (active) 1.5.dp else 1.dp,
                    color = if (active) previewDotColor else colors.borderSubtle
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_style_${style.name.lowercase()}")
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      modifier = Modifier.weight(1f)
                    ) {
                      Box(
                        modifier = Modifier
                          .size(10.dp)
                          .clip(CircleShape)
                          .background(previewDotColor)
                      )
                      Column {
                        Text(
                          text = style.label,
                          fontSize = 13.5.sp,
                          fontWeight = FontWeight.Bold,
                          color = itemTextColor
                        )
                        Text(
                          text = style.subtitle,
                          fontSize = 11.sp,
                          color = itemSubColor
                        )
                      }
                    }

                    if (active) {
                      Box(
                        modifier = Modifier
                          .size(22.dp)
                          .clip(CircleShape)
                          .background(previewDotColor),
                        contentAlignment = Alignment.Center
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Check,
                          contentDescription = "Active theme",
                          tint = Color.White,
                          modifier = Modifier.size(13.dp)
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Appearance & Sizing Settings
      if (isMobileBento) {
        item(key = "mb_dark_mode") {
          MobileBentoSettingToggleCard(
            icon = Icons.Filled.DarkMode,
            iconBg = mbColors.violetSoftBg,
            iconTint = mbColors.violetText,
            title = "Dark Mode",
            subtitle = "Matte obsidian bento theme",
            checked = uiState.preferences.darkMode,
            onToggle = onToggleDarkMode,
            tag = "setting_dark_mode"
          )
        }
        item(key = "mb_word_count") {
          MobileBentoSettingToggleCard(
            icon = Icons.Filled.Tag,
            iconBg = mbColors.skySoftBg,
            iconTint = mbColors.skyText,
            title = "Show Word Count",
            subtitle = "Display word count on note cards",
            checked = uiState.preferences.showWordCount,
            onToggle = onToggleWordCount,
            tag = "setting_word_count"
          )
        }
        item(key = "mb_sizing_card") {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = mbColors.bgCard,
            border = BorderStroke(1.dp, mbColors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(mbColors.amberSoftBg),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Filled.GridView,
                    contentDescription = null,
                    tint = mbColors.amberText,
                    modifier = Modifier.size(16.dp)
                  )
                }
                Column {
                  Text("Note Card Size", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = mbColors.textPrimary)
                  Text("Compact, Standard, or Large previews", fontSize = 11.5.sp, color = mbColors.textMuted)
                }
              }
              CardSizeSelectorRow(
                selected = uiState.preferences.noteCardSize,
                accentColor = VioletPrimary,
                inactiveBg = mbColors.bgElevated,
                inactiveText = mbColors.textSecondary,
                onSelect = onSelectCardSize
              )

              SettingsDivider()

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(mbColors.emeraldSoftBg),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Filled.FormatSize,
                    contentDescription = null,
                    tint = mbColors.emeraldText,
                    modifier = Modifier.size(16.dp)
                  )
                }
                Column {
                  Text("Editor Text Size", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = mbColors.textPrimary)
                  Text("Reading & writing font scale", fontSize = 11.5.sp, color = mbColors.textMuted)
                }
              }
              TextSizeSelectorRow(
                selected = uiState.preferences.editorTextSize,
                accentColor = VioletPrimary,
                inactiveBg = mbColors.bgElevated,
                inactiveText = mbColors.textSecondary,
                onSelect = onSelectTextSize
              )
            }
          }
        }
      } else {
        item(key = "appearance_card") {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (isModular) modColors.card else colors.cardSurface,
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column {
              SettingsToggleRow(
                title = "Dark Mode",
                subtitle = if (isModular) "Switch between obsidian dark and stone light UI" else "Obsidian & signal orange theme",
                checked = uiState.preferences.darkMode,
                onToggle = onToggleDarkMode,
                themeStyle = themeStyle,
                tag = "setting_dark_mode"
              )
              SettingsDivider()
              SettingsToggleRow(
                title = "Show Word Count on Cards",
                subtitle = "Display word count instead of timestamp on grid cards",
                checked = uiState.preferences.showWordCount,
                onToggle = onToggleWordCount,
                themeStyle = themeStyle,
                tag = "setting_word_count"
              )
              SettingsDivider()
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Column {
                  Text(
                    text = "Note Card Size",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                  )
                  Text(
                    text = "Adjust home card height & preview lines",
                    fontSize = 11.5.sp,
                    color = colors.textSecondary
                  )
                }
                CardSizeSelectorRow(
                  selected = uiState.preferences.noteCardSize,
                  accentColor = accentColor,
                  inactiveBg = colors.subtleFill,
                  inactiveText = colors.textSecondary,
                  onSelect = onSelectCardSize
                )
              }
              SettingsDivider()
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Column {
                  Text(
                    text = "Editor Text Size",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                  )
                  Text(
                    text = "Reading & writing font scale",
                    fontSize = 11.5.sp,
                    color = colors.textSecondary
                  )
                }
                TextSizeSelectorRow(
                  selected = uiState.preferences.editorTextSize,
                  accentColor = accentColor,
                  inactiveBg = colors.subtleFill,
                  inactiveText = colors.textSecondary,
                  onSelect = onSelectTextSize
                )
              }
            }
          }
        }
      }

      // Security & Privacy Card (Includes optional Block Screenshots toggle, OFF by default)
      item(key = "security_card") {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = when (themeStyle) {
            AppThemeStyle.MOBILE_BENTO -> mbColors.bgCard
            AppThemeStyle.MODULAR_TECH -> modColors.card
            AppThemeStyle.BENTO_STUDIO -> colors.cardSurface
          },
          border = BorderStroke(1.dp, colors.borderSubtle),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = "Security & Privacy",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary
              )
            }
            SettingsDivider()
            SettingsToggleRow(
              title = "App Lock (PIN)",
              subtitle = if (uiState.preferences.appLockEnabled) "Protected with salted SHA-256 PIN" else "Require PIN on launch",
              checked = uiState.preferences.appLockEnabled,
              onToggle = {
                if (uiState.preferences.appLockEnabled) {
                  showDisablePinConfirm = true
                } else {
                  showPinDialog = true
                }
              },
              themeStyle = themeStyle,
              tag = "setting_app_lock"
            )
            if (uiState.preferences.appLockEnabled) {
              SettingsDivider()
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { showPinDialog = true }
                  .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                  )
                  Text(
                    text = "Change PIN code",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                  )
                }
                Text(
                  text = "Update",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = accentColor
                )
              }

              if (biometricAvailable) {
                SettingsDivider()
                SettingsToggleRow(
                  title = "Biometric unlock",
                  subtitle = "Use fingerprint or face unlock",
                  checked = uiState.preferences.biometricEnabled,
                  onToggle = { onToggleBiometric(!uiState.preferences.biometricEnabled) },
                  themeStyle = themeStyle,
                  tag = "setting_biometric"
                )
              }

              SettingsDivider()
              SettingsToggleRow(
                title = "Lock on background",
                subtitle = "Auto-lock when leaving My Notes",
                checked = uiState.preferences.lockOnBackground,
                onToggle = { onToggleLockOnBackground(!uiState.preferences.lockOnBackground) },
                themeStyle = themeStyle,
                tag = "setting_lock_bg"
              )
            }

            SettingsDivider()
            SettingsToggleRow(
              title = "Block Screenshots",
              subtitle = "Screenshots are allowed by default. Turn on to block capture",
              leadingIcon = if (isMobileBento) Icons.Filled.ScreenshotMonitor else null,
              checked = uiState.preferences.screenShieldEnabled,
              onToggle = { onToggleScreenShield(!uiState.preferences.screenShieldEnabled) },
              themeStyle = themeStyle,
              tag = "setting_screen_shield"
            )
          }
        }
      }

      // Backup & Restore Actions (Export + Import + Reset)
      item(key = "backup_actions") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            BackupActionCard(
              icon = Icons.Filled.Download,
              title = "Export JSON",
              subtitle = "Save backup file",
              tint = if (isMobileBento) mbColors.emeraldText else colors.textPrimary,
              iconBg = if (isMobileBento) mbColors.emeraldSoftBg else colors.subtleFill,
              cardBg = if (isMobileBento) mbColors.bgCard else if (isModular) modColors.card else colors.cardSurface,
              onClick = { showExportOptionsDialog = true },
              modifier = Modifier
                .weight(1f)
                .testTag("export_backup_button")
            )
            BackupActionCard(
              icon = Icons.Filled.Upload,
              title = "Import Backup",
              subtitle = "Restore from device",
              tint = if (isMobileBento) mbColors.skyText else accentColor,
              iconBg = if (isMobileBento) mbColors.skySoftBg else if (isModular) modColors.accentRedSoft else colors.heroBadgeBg,
              cardBg = if (isMobileBento) mbColors.bgCard else if (isModular) modColors.card else colors.cardSurface,
              onClick = onRequestImport,
              modifier = Modifier
                .weight(1f)
                .testTag("import_backup_button")
            )
          }

          Surface(
            onClick = { showResetConfirm = true },
            shape = RoundedCornerShape(22.dp),
            color = if (isMobileBento) mbColors.bgCard else if (isModular) modColors.card else colors.cardSurface,
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("reset_notes_button")
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (isMobileBento) mbColors.roseSoftBg else if (isModular) modColors.accentRedSoft else colors.heroBadgeBg),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Filled.RestartAlt,
                  contentDescription = null,
                  tint = if (isMobileBento) mbColors.roseText else accentColor,
                  modifier = Modifier.size(18.dp)
                )
              }
              Column {
                Text(
                  text = "Reset Sample Notes",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = colors.textPrimary
                )
                Text(
                  text = "Restore starter notes and default folders",
                  fontSize = 11.5.sp,
                  color = colors.textSecondary
                )
              }
            }
          }
        }
      }
    }
  }

  if (showPinDialog) {
    SetPinDialog(
      accentColor = accentColor,
      onDismiss = { showPinDialog = false },
      onConfirmPin = { newPin ->
        showPinDialog = false
        onSetupPin(newPin)
      }
    )
  }

  if (showDisablePinConfirm) {
    AlertDialog(
      onDismissRequest = { showDisablePinConfirm = false },
      title = { Text("Disable App Lock?") },
      text = { Text("Anyone with access to this phone will be able to open My Notes without a PIN.") },
      confirmButton = {
        TextButton(
          onClick = {
            showDisablePinConfirm = false
            onDisablePin()
          }
        ) {
          Text("Disable", color = accentColor, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDisablePinConfirm = false }) { Text("Cancel") }
      }
    )
  }

  if (showExportOptionsDialog) {
    ExportPasswordDialog(
      accentColor = accentColor,
      onDismiss = { showExportOptionsDialog = false },
      onExport = { password ->
        showExportOptionsDialog = false
        onRequestExport(password)
      }
    )
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      title = { Text("Reset Notes?") },
      text = { Text("Replace all current notes and folders with default sample notes?") },
      confirmButton = {
        TextButton(
          onClick = {
            showResetConfirm = false
            onResetSampleNotes()
          }
        ) {
          Text("Reset", color = accentColor, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun MobileBentoSettingToggleCard(
  icon: ImageVector,
  iconBg: Color,
  iconTint: Color,
  title: String,
  subtitle: String,
  checked: Boolean,
  onToggle: () -> Unit,
  tag: String,
) {
  val mbColors = LocalMobileBentoColors.current
  val haptics = LocalHapticFeedback.current
  Surface(
    onClick = {
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      onToggle()
    },
    shape = RoundedCornerShape(22.dp),
    color = mbColors.bgCard,
    border = BorderStroke(1.dp, mbColors.borderSubtle),
    modifier = Modifier
      .fillMaxWidth()
      .testTag(tag)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(iconBg),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
          )
        }
        Column {
          Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = mbColors.textPrimary
          )
          Text(
            text = subtitle,
            fontSize = 12.sp,
            color = mbColors.textMuted
          )
        }
      }

      MobileBentoToggleSwitch(
        checked = checked,
        onCheckedChange = onToggle,
        contentDescription = title
      )
    }
  }
}

@Composable
private fun CardSizeSelectorRow(
  selected: NoteCardSize,
  accentColor: Color,
  inactiveBg: Color,
  inactiveText: Color,
  onSelect: (NoteCardSize) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    NoteCardSize.entries.forEach { size ->
      val active = selected == size
      Surface(
        onClick = { onSelect(size) },
        shape = CircleShape,
        color = if (active) accentColor else inactiveBg,
        modifier = Modifier
          .weight(1f)
          .testTag("card_size_${size.name.lowercase()}")
      ) {
        Box(
          modifier = Modifier.padding(vertical = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = size.label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) Color.White else inactiveText
          )
        }
      }
    }
  }
}

@Composable
private fun TextSizeSelectorRow(
  selected: EditorTextSize,
  accentColor: Color,
  inactiveBg: Color,
  inactiveText: Color,
  onSelect: (EditorTextSize) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    EditorTextSize.entries.forEach { size ->
      val active = selected == size
      Surface(
        onClick = { onSelect(size) },
        shape = CircleShape,
        color = if (active) accentColor else inactiveBg,
        modifier = Modifier
          .weight(1f)
          .testTag("text_size_${size.name.lowercase()}")
      ) {
        Box(
          modifier = Modifier.padding(vertical = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = size.label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) Color.White else inactiveText
          )
        }
      }
    }
  }
}

@Composable
private fun SettingsToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onToggle: () -> Unit,
  themeStyle: AppThemeStyle,
  tag: String,
  leadingIcon: ImageVector? = null,
) {
  val colors = LocalBentoColors.current
  val haptics = LocalHapticFeedback.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onToggle()
      }
      .padding(horizontal = 16.dp, vertical = 14.dp)
      .testTag(tag),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .padding(end = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint = colors.textSecondary,
          modifier = Modifier.size(16.dp)
        )
      }
      Column {
        Text(
          text = title,
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium,
          color = colors.textPrimary
        )
        Text(
          text = subtitle,
          fontSize = 11.5.sp,
          color = colors.textSecondary
        )
      }
    }
    when (themeStyle) {
      AppThemeStyle.MOBILE_BENTO -> MobileBentoToggleSwitch(
        checked = checked,
        onCheckedChange = onToggle,
        contentDescription = title
      )
      AppThemeStyle.MODULAR_TECH -> ModularToggleSwitch(
        checked = checked,
        onCheckedChange = onToggle,
        contentDescription = title
      )
      AppThemeStyle.BENTO_STUDIO -> PillToggleSwitch(
        checked = checked,
        onCheckedChange = onToggle,
        contentDescription = title
      )
    }
  }
}

@Composable
private fun SettingsDivider() {
  val colors = LocalBentoColors.current
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(1.dp)
      .background(colors.borderSubtle)
  )
}

@Composable
private fun BackupActionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  tint: Color,
  iconBg: Color,
  cardBg: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalBentoColors.current
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(22.dp),
    color = cardBg,
    border = BorderStroke(1.dp, colors.borderSubtle),
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(iconBg),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = tint,
          modifier = Modifier.size(18.dp)
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.textPrimary
      )
      Text(
        text = subtitle,
        fontSize = 11.sp,
        color = colors.textSecondary
      )
    }
  }
}

@Composable
private fun SetPinDialog(
  accentColor: Color,
  onDismiss: () -> Unit,
  onConfirmPin: (String) -> Unit,
) {
  var pin by remember { mutableStateOf("") }
  var confirmPin by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Set App PIN") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Enter a 4 to 6 digit PIN. Your PIN is stored as a salted SHA-256 hash.",
          fontSize = 12.sp
        )
        OutlinedTextField(
          value = pin,
          onValueChange = { value ->
            if (value.length <= 6 && value.all { it.isDigit() }) {
              pin = value
              error = null
            }
          },
          singleLine = true,
          label = { Text("New PIN (4-6 digits)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          visualTransformation = PasswordVisualTransformation()
        )
        OutlinedTextField(
          value = confirmPin,
          onValueChange = { value ->
            if (value.length <= 6 && value.all { it.isDigit() }) {
              confirmPin = value
              error = null
            }
          },
          singleLine = true,
          label = { Text("Confirm PIN") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          visualTransformation = PasswordVisualTransformation()
        )
        error?.let {
          Text(it, color = accentColor, fontSize = 12.sp)
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          when {
            pin.length < 4 -> error = "PIN must be at least 4 digits."
            pin != confirmPin -> error = "PINs do not match."
            else -> onConfirmPin(pin)
          }
        }
      ) {
        Text("Enable Lock", color = accentColor, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}

@Composable
private fun ExportPasswordDialog(
  accentColor: Color,
  onDismiss: () -> Unit,
  onExport: (String?) -> Unit,
) {
  var password by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Export Backup") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Optional: Enter a password to encrypt your backup file with AES-256 before saving. Leave blank for standard JSON.",
          fontSize = 12.sp
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          singleLine = true,
          label = { Text("Backup password (optional)") },
          visualTransformation = PasswordVisualTransformation()
        )
      }
    },
    confirmButton = {
      TextButton(onClick = { onExport(password.takeIf { it.isNotBlank() }) }) {
        Text("Choose Save Location", color = accentColor, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
