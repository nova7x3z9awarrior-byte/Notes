package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.security.ByteArrayMediaDataSource
import com.example.security.CryptoManager
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBentoColors
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val EditorCrimson = Color(0xFFE13227)

@Composable
fun VoiceMemoAttachmentCard(
  audioPath: String,
  durationSec: Int,
  readOnly: Boolean,
  onRemove: () -> Unit,
  onShowToast: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val colors = LocalBentoColors.current
  val scope = rememberCoroutineScope()
  val cardBg = if (colors.isDark) Color(0xFF0B0B0B) else Color(0xFFF4F4F6)
  val borderCol = if (colors.isDark) Color(0xFF262626) else Color(0xFFE2E2E8)

  var isPlaying by remember(audioPath) { mutableStateOf(false) }
  var isLoading by remember(audioPath) { mutableStateOf(false) }
  var isDisposed by remember(audioPath) { mutableStateOf(false) }
  var playPositionSec by remember(audioPath) { mutableIntStateOf(0) }
  var totalDurationSec by remember(audioPath, durationSec) { mutableIntStateOf(durationSec) }
  var mediaPlayer by remember(audioPath) { mutableStateOf<MediaPlayer?>(null) }

  LaunchedEffect(audioPath) {
    if (totalDurationSec <= 0) {
      val probedSec = withContext(Dispatchers.IO) {
        val file = File(audioPath)
        if (!file.exists() || file.length() == 0L) return@withContext 0
        val bytes = CryptoManager.readDecryptedMediaBytes(file) ?: return@withContext 0
        runCatching {
          val probe = MediaPlayer()
          try {
            probe.setDataSource(ByteArrayMediaDataSource(bytes))
            probe.prepare()
            (probe.duration / 1000).coerceAtLeast(1)
          } finally {
            runCatching { probe.release() }
          }
        }.getOrDefault(0)
      }
      if (probedSec > 0) {
        totalDurationSec = probedSec
      }
    }
  }

  fun stopPlayback() {
    runCatching { mediaPlayer?.stop() }
    runCatching { mediaPlayer?.release() }
    mediaPlayer = null
    isPlaying = false
    playPositionSec = 0
  }

  fun togglePlay() {
    if (isLoading) return
    if (isPlaying) {
      stopPlayback()
      return
    }
    isLoading = true
    scope.launch {
      val decryptedBytes = withContext(Dispatchers.IO) {
        val file = File(audioPath)
        if (!file.exists() || file.length() == 0L) null else CryptoManager.readDecryptedMediaBytes(file)
      }
      if (isDisposed) {
        isLoading = false
        return@launch
      }
      if (decryptedBytes == null || decryptedBytes.isEmpty()) {
        isLoading = false
        onShowToast("Audio file unavailable")
        return@launch
      }
      val prepared = withContext(Dispatchers.IO) {
        runCatching {
          MediaPlayer().apply {
            setDataSource(ByteArrayMediaDataSource(decryptedBytes))
            prepare()
          }
        }.getOrNull()
      }
      isLoading = false
      if (isDisposed) {
        runCatching { prepared?.release() }
        return@launch
      }
      if (prepared == null) {
        onShowToast("Unable to play voice memo")
        return@launch
      }
      runCatching {
        val durSec = (prepared.duration / 1000).coerceAtLeast(1)
        if (totalDurationSec <= 0) totalDurationSec = durSec
        prepared.setOnCompletionListener {
          isPlaying = false
          playPositionSec = 0
          runCatching { prepared.release() }
          if (mediaPlayer === prepared) mediaPlayer = null
        }
        prepared.start()
        mediaPlayer = prepared
        isPlaying = true
        playPositionSec = 0
      }.onFailure {
        runCatching { prepared.release() }
        onShowToast("Unable to play voice memo")
      }
    }
  }

  LaunchedEffect(isPlaying) {
    while (isPlaying) {
      delay(250L)
      val posMs = runCatching { mediaPlayer?.currentPosition ?: 0 }.getOrDefault(0)
      playPositionSec = posMs / 1000
    }
  }

  DisposableEffect(audioPath) {
    isDisposed = false
    onDispose {
      isDisposed = true
      runCatching { mediaPlayer?.stop() }
      runCatching { mediaPlayer?.release() }
      mediaPlayer = null
    }
  }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = cardBg,
    border = BorderStroke(1.dp, borderCol),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Surface(
            onClick = { togglePlay() },
            shape = CircleShape,
            color = EditorCrimson.copy(alpha = 0.16f),
            modifier = Modifier.size(34.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "Pause voice memo" else "Play voice memo",
                tint = EditorCrimson,
                modifier = Modifier.size(18.dp)
              )
            }
          }

          Column {
            Text(
              text = "Voice Memo",
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Medium,
              color = colors.textPrimary
            )
            Text(
              text = if (isPlaying) {
                "${formatDuration(playPositionSec)} / ${formatDuration(totalDurationSec.coerceAtLeast(1))}"
              } else {
                formatDuration(totalDurationSec.coerceAtLeast(1))
              },
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
              color = if (isPlaying) EditorCrimson else colors.textSecondary
            )
          }
        }

        if (!readOnly) {
          IconButton(
            onClick = {
              stopPlayback()
              onRemove()
            },
            modifier = Modifier.size(32.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Remove voice memo",
              tint = colors.textSecondary,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      }

      if (isPlaying) {
        val total = totalDurationSec.coerceAtLeast(1).toFloat()
        LinearProgressIndicator(
          progress = { (playPositionSec.toFloat() / total).coerceIn(0f, 1f) },
          color = EditorCrimson,
          trackColor = borderCol,
          modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
        )
      }
    }
  }
}

@Composable
fun VoiceRecorderBar(
  createOutputFile: () -> File,
  onLaunchingSystemPicker: () -> Unit = {},
  isAppLocked: Boolean = false,
  onCancel: () -> Unit,
  onSaved: (path: String, durationSec: Int) -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colors = LocalBentoColors.current
  val scope = rememberCoroutineScope()
  val barBg = if (colors.isDark) Color(0xFF161616) else Color.White

  var isRecording by remember { mutableStateOf(false) }
  var isSaving by remember { mutableStateOf(false) }
  var recordSeconds by remember { mutableIntStateOf(0) }
  var tempFile by remember { mutableStateOf<File?>(null) }
  var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
  var statusMessage by remember { mutableStateOf("Starting mic...") }

  fun cleanupRecorder(deleteFile: Boolean) {
    val recorder = mediaRecorder
    mediaRecorder = null
    if (recorder != null) {
      runCatching { recorder.stop() }
      runCatching { recorder.release() }
    }
    isRecording = false
    if (deleteFile) {
      tempFile?.let { runCatching { it.delete() } }
      tempFile = null
    }
  }

  @Suppress("DEPRECATION")
  fun beginRecording() {
    cleanupRecorder(deleteFile = true)
    val scratchFile = File(context.cacheDir, "voice_tmp_${UUID.randomUUID()}.m4a")
    val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      MediaRecorder(context)
    } else {
      MediaRecorder()
    }
    try {
      recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
      recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
      recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
      recorder.setAudioEncodingBitRate(96_000)
      recorder.setAudioSamplingRate(44_100)
      recorder.setOutputFile(scratchFile.absolutePath)
      recorder.prepare()
      recorder.start()
      mediaRecorder = recorder
      tempFile = scratchFile
      recordSeconds = 0
      isRecording = true
      statusMessage = "Recording..."
    } catch (_: Throwable) {
      runCatching { recorder.release() }
      runCatching { scratchFile.delete() }
      statusMessage = "Microphone unavailable"
      onShowToast("Microphone unavailable on this device")
      onCancel()
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      beginRecording()
    } else {
      onShowToast("Microphone permission required to record voice memo")
      onCancel()
    }
  }

  LaunchedEffect(Unit) {
    val hasPermission = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
    if (hasPermission) {
      beginRecording()
    } else {
      onLaunchingSystemPicker()
      permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  LaunchedEffect(isAppLocked) {
    if (isAppLocked) {
      cleanupRecorder(deleteFile = true)
      onCancel()
    }
  }

  LaunchedEffect(isRecording) {
    while (isRecording) {
      delay(1000L)
      recordSeconds += 1
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      cleanupRecorder(deleteFile = true)
    }
  }

  val pulse = rememberInfiniteTransition(label = "voice_pulse")
  val pulseAlpha by pulse.animateFloat(
    initialValue = 1f,
    targetValue = 0.28f,
    animationSpec = infiniteRepeatable(
      animation = tween(650),
      repeatMode = RepeatMode.Reverse
    ),
    label = "voice_dot_alpha"
  )

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = barBg,
    border = BorderStroke(1.dp, EditorCrimson.copy(alpha = 0.55f)),
    modifier = modifier
      .fillMaxWidth()
      .testTag("editor_voice_recorder_bar")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .alpha(if (isRecording) pulseAlpha else 1f)
            .clip(CircleShape)
            .background(EditorCrimson)
        )
        Text(
          text = statusMessage,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          color = colors.textPrimary
        )
        Text(
          text = formatDuration(recordSeconds),
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 12.sp,
          color = colors.textSecondary
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Surface(
          onClick = {
            if (!isSaving) {
              cleanupRecorder(deleteFile = true)
              onCancel()
            }
          },
          shape = RoundedCornerShape(10.dp),
          color = Color.Transparent,
          modifier = Modifier.testTag("voice_recorder_cancel")
        ) {
          Text(
            text = "Cancel",
            fontSize = 12.sp,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
          )
        }

        Surface(
          onClick = {
            if (isSaving) return@Surface
            val recorder = mediaRecorder
            val file = tempFile
            val capturedSec = recordSeconds.coerceAtLeast(1)
            mediaRecorder = null
            tempFile = null
            isRecording = false
            val stopSucceeded = if (recorder != null) {
              val stopped = runCatching { recorder.stop() }.isSuccess
              runCatching { recorder.release() }
              stopped
            } else {
              false
            }
            if (stopSucceeded && file != null && file.exists() && file.length() > 0L) {
              isSaving = true
              statusMessage = "Encrypting..."
              scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                  runCatching {
                    val rawBytes = file.readBytes()
                    val encryptedOut = createOutputFile()
                    CryptoManager.writeEncryptedMediaFile(encryptedOut, rawBytes)
                    encryptedOut.absolutePath
                  }.getOrNull().also {
                    runCatching { file.delete() }
                  }
                }
                isSaving = false
                if (savedPath != null) {
                  onSaved(savedPath, capturedSec)
                } else {
                  onShowToast("Unable to save voice memo")
                  onCancel()
                }
              }
            } else {
              file?.let { runCatching { it.delete() } }
              onShowToast("Record for at least 1 second to save")
              onCancel()
            }
          },
          shape = RoundedCornerShape(10.dp),
          color = EditorCrimson,
          modifier = Modifier.testTag("voice_recorder_save")
        ) {
          Text(
            text = if (isSaving) "Saving..." else "Save",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
          )
        }
      }
    }
  }
}

