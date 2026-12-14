package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBentoColors
import kotlinx.coroutines.delay

@Composable
fun LockScreen(
  biometricAvailable: Boolean,
  biometricEnabled: Boolean,
  expectedPinLength: Int = 0,
  failedAttempts: Int = 0,
  lockoutUntilMillis: Long = 0L,
  onFailedAttemptRecorded: (newFailedAttempts: Int, newLockoutUntilMillis: Long) -> Unit = { _, _ -> },
  onResetAttempts: () -> Unit = {},
  onVerifyPin: (String) -> Boolean,
  onUnlocked: () -> Unit,
  onRequestBiometric: () -> Unit,
  subtitle: String = "Enter PIN to unlock your encrypted notes",
  onCancel: (() -> Unit)? = null,
) {
  val colors = LocalBentoColors.current
  val haptics = LocalHapticFeedback.current
  val maxPinLength = if (expectedPinLength in 4..6) expectedPinLength else 6
  var enteredPin by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var remainingCooldownSec by remember(lockoutUntilMillis) {
    mutableIntStateOf(
      if (lockoutUntilMillis > System.currentTimeMillis()) {
        ((lockoutUntilMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(1)
      } else {
        0
      }
    )
  }
  var localFailedAttempts by remember(failedAttempts) { mutableIntStateOf(failedAttempts) }

  LaunchedEffect(lockoutUntilMillis) {
    while (lockoutUntilMillis > System.currentTimeMillis()) {
      remainingCooldownSec = ((lockoutUntilMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(1)
      delay(500L)
    }
    if (lockoutUntilMillis > 0L) {
      localFailedAttempts = 0
      onResetAttempts()
      errorMessage = null
    }
    remainingCooldownSec = 0
  }

  LaunchedEffect(biometricAvailable, biometricEnabled) {
    if (biometricAvailable && biometricEnabled) {
      onRequestBiometric()
    }
  }

  fun recordFailedAttempt() {
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    val nextAttempts = localFailedAttempts + 1
    localFailedAttempts = nextAttempts
    enteredPin = ""
    if (nextAttempts >= 5) {
      val until = System.currentTimeMillis() + 30_000L
      remainingCooldownSec = 30
      onFailedAttemptRecorded(nextAttempts, until)
      errorMessage = "Too many attempts. Locked for 30s."
    } else {
      onFailedAttemptRecorded(nextAttempts, 0L)
      val remaining = 5 - nextAttempts
      errorMessage = "Incorrect PIN. $remaining ${if (remaining == 1) "attempt" else "attempts"} left."
    }
  }

  fun onDigit(digit: String) {
    if (remainingCooldownSec > 0 || enteredPin.length >= maxPinLength) return
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    errorMessage = null
    val updated = enteredPin + digit
    enteredPin = updated
    if (updated.length >= 4 && onVerifyPin(updated)) {
      enteredPin = ""
      localFailedAttempts = 0
      onResetAttempts()
      onUnlocked()
    } else if (updated.length == maxPinLength) {
      recordFailedAttempt()
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 380.dp)
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
      Image(
        painter = painterResource(id = R.drawable.ic_launcher_logo_fg),
        contentDescription = "My Notes logo",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(68.dp)
          .clip(CircleShape)
          .border(1.dp, colors.borderSubtle, CircleShape)
      )

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "Vault Locked",
          fontSize = 22.sp,
          fontWeight = FontWeight.Bold,
          color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = if (remainingCooldownSec > 0) "Wait ${remainingCooldownSec}s before trying again" else subtitle,
          fontSize = 12.5.sp,
          color = if (remainingCooldownSec > 0) colors.accent else colors.textSecondary
        )
      }

      // PIN Dots (Matches exact configured PIN length when known)
      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        repeat(maxPinLength) { idx ->
          val filled = idx < enteredPin.length
          Box(
            modifier = Modifier
              .size(13.dp)
              .clip(CircleShape)
              .background(if (filled) colors.accent else Color.Transparent)
              .border(
                width = 1.5.dp,
                color = if (filled) colors.accent else colors.textSecondary,
                shape = CircleShape
              )
          )
        }
      }

      if (errorMessage != null) {
        Text(
          text = errorMessage!!,
          fontSize = 12.sp,
          fontFamily = JetBrainsMonoFontFamily,
          color = colors.accent
        )
      } else {
        Spacer(modifier = Modifier.height(16.dp))
      }

      val keypadRows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("BIO", "0", "DEL")
      )

      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        keypadRows.forEach { row ->
          Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            row.forEach { key ->
              when (key) {
                "BIO" -> {
                  if (biometricAvailable && biometricEnabled) {
                    KeypadButton(
                      onClick = onRequestBiometric,
                      content = {
                        Icon(
                          imageVector = Icons.Filled.Fingerprint,
                          contentDescription = "Biometric unlock",
                          tint = colors.accent,
                          modifier = Modifier.size(26.dp)
                        )
                      }
                    )
                  } else if (onCancel != null) {
                    KeypadButton(
                      onClick = onCancel,
                      content = {
                        Text(
                          text = "Cancel",
                          fontSize = 12.sp,
                          fontWeight = FontWeight.SemiBold,
                          color = colors.textSecondary
                        )
                      }
                    )
                  } else {
                    Spacer(modifier = Modifier.size(72.dp))
                  }
                }
                "DEL" -> {
                  KeypadButton(
                    onClick = {
                      if (enteredPin.isNotEmpty() && remainingCooldownSec == 0) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        enteredPin = enteredPin.dropLast(1)
                      }
                    },
                    content = {
                      Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                      )
                    }
                  )
                }
                else -> {
                  KeypadButton(
                    onClick = { onDigit(key) },
                    modifier = Modifier.testTag("pin_key_$key"),
                    content = {
                      Text(
                        text = key,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                      )
                    }
                  )
                }
              }
            }
          }
        }
      }

      if (expectedPinLength !in 4..6 && enteredPin.length >= 4 && remainingCooldownSec == 0) {
        Surface(
          onClick = {
            if (onVerifyPin(enteredPin)) {
              enteredPin = ""
              localFailedAttempts = 0
              onResetAttempts()
              onUnlocked()
            } else {
              recordFailedAttempt()
            }
          },
          shape = CircleShape,
          color = colors.accent
        ) {
          Text(
            text = "Unlock",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
          )
        }
      }

      if (onCancel != null && biometricAvailable && biometricEnabled) {
        Surface(
          onClick = onCancel,
          shape = CircleShape,
          color = colors.cardSurface,
          border = BorderStroke(1.dp, colors.borderSubtle),
          modifier = Modifier.testTag("lock_cancel_button")
        ) {
          Text(
            text = "Cancel",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun KeypadButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val colors = LocalBentoColors.current
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = colors.cardSurface,
    border = BorderStroke(1.dp, colors.borderSubtle),
    modifier = modifier.size(72.dp)
  ) {
    Box(contentAlignment = Alignment.Center) {
      content()
    }
  }
}
