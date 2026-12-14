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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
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
import com.example.data.model.AppThemeStyle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppThemeStyle
import com.example.ui.theme.LocalBentoColors
import com.example.ui.theme.RoseAccent
import java.io.File
import kotlinx.coroutines.delay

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
  val cardBg = if (colors.isDark) Color(0xFF0B0B0B) else Color(0xFFF4F4F6)
  val borderCol = if (colors.isDark) Color(0xFF262626) else Color(0xFFE2E2E8)

  var isPlaying by remember(audioPath) { mutableStateOf(false) }
  var playPositionSec by remember(audioPath) { mutableIntStateOf(0) }
  var totalDurationSec by remember(audioPath, durationSec) { mutableIntStateOf(durationSec) }
  var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

  LaunchedEffect(audioPath) {
    if (totalDurationSec <= 0 && File(audioPath).exists()) {
      runCatching {
        val probe = MediaPlayer()
        probe.setDataSource(audioPath)
        probe.prepare()
        val secs = (probe.duration / 1000).coerceAtLeast(1)
        probe.release()
        totalDurationSec = secs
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
    val file = File(audioPath)
    if (!file.exists() || file.length() == 0L) {
      onShowToast("Audio file unavailable")
      return
    }
    if (isPlaying) {
      stopPlayback()
      return
    }
    try {
      val player = MediaPlayer().apply {
        setDataSource(audioPath)
        prepare()
        val durSec = (duration / 1000).coerceAtLeast(1)
        if (totalDurationSec <= 0) totalDurationSec = durSec
        setOnCompletionListener {
          isPlaying = false
          playPositionSec = 0
          runCatching { release() }
          mediaPlayer = null
        }
        start()
      }
      mediaPlayer = player
      isPlaying = true
      playPositionSec = 0
    } catch (_: Throwable) {
      onShowToast("Unable to play voice memo")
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
    onDispose {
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
  onCancel: () -> Unit,
  onSaved: (path: String, durationSec: Int) -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colors = LocalBentoColors.current
  val barBg = if (colors.isDark) Color(0xFF161616) else Color.White

  var isRecording by remember { mutableStateOf(false) }
  var recordSeconds by remember { mutableIntStateOf(0) }
  var currentFile by remember { mutableStateOf<File?>(null) }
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
      currentFile?.let { runCatching { it.delete() } }
      currentFile = null
    }
  }

  @Suppress("DEPRECATION")
  fun beginRecording() {
    cleanupRecorder(deleteFile = true)
    val outFile = createOutputFile()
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
      recorder.setOutputFile(outFile.absolutePath)
      recorder.prepare()
      recorder.start()
      mediaRecorder = recorder
      currentFile = outFile
      recordSeconds = 0
      isRecording = true
      statusMessage = "Recording..."
    } catch (_: Throwable) {
      runCatching { recorder.release() }
      runCatching { outFile.delete() }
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
      permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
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
            cleanupRecorder(deleteFile = true)
            onCancel()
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
            val recorder = mediaRecorder
            val file = currentFile
            mediaRecorder = null
            currentFile = null
            isRecording = false
            val stopSucceeded = if (recorder != null) {
              val stopped = runCatching { recorder.stop() }.isSuccess
              runCatching { recorder.release() }
              stopped
            } else {
              false
            }
            if (stopSucceeded && file != null && file.exists() && file.length() > 0L) {
              onSaved(file.absolutePath, recordSeconds.coerceAtLeast(1))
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
            text = "Save",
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

@Composable
fun AudioRecorderPlayer(
  existingAudioPath: String?,
  initialDurationSec: Int,
  createOutputFile: () -> File,
  onAudioRecorded: (path: String, durationSec: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colors = LocalBentoColors.current
  val isMobileBento = LocalAppThemeStyle.current == AppThemeStyle.MOBILE_BENTO
  val recordAccent = if (isMobileBento) RoseAccent else colors.accent

  var isRecording by remember { mutableStateOf(false) }
  var isPlaying by remember { mutableStateOf(false) }
  var recordSeconds by remember(initialDurationSec) { mutableIntStateOf(initialDurationSec) }
  var playPositionSec by remember { mutableIntStateOf(0) }
  var audioPath by remember(existingAudioPath) { mutableStateOf(existingAudioPath) }
  var statusText by remember(existingAudioPath) {
    mutableStateOf(
      if (!existingAudioPath.isNullOrBlank() && File(existingAudioPath).exists()) {
        "Voice note ready"
      } else {
        "Tap mic to record voice note"
      }
    )
  }

  var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
  var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

  LaunchedEffect(audioPath) {
    val path = audioPath ?: return@LaunchedEffect
    if (recordSeconds <= 0 && File(path).exists()) {
      runCatching {
        val probe = MediaPlayer()
        probe.setDataSource(path)
        probe.prepare()
        val secs = (probe.duration / 1000).coerceAtLeast(1)
        probe.release()
        recordSeconds = secs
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

  fun stopRecording() {
    val recorder = mediaRecorder ?: return
    val stopOk = runCatching { recorder.stop() }.isSuccess
    runCatching { recorder.release() }
    mediaRecorder = null
    isRecording = false
    val savedPath = audioPath
    val file = savedPath?.let { File(it) }
    if (stopOk && file != null && file.exists() && file.length() > 0L) {
      statusText = "Voice clip recorded"
      onAudioRecorded(file.absolutePath, recordSeconds.coerceAtLeast(1))
    } else {
      file?.let { runCatching { it.delete() } }
      audioPath = null
      statusText = "Hold longer to record audio"
    }
  }

  @Suppress("DEPRECATION")
  fun startRecordingNow() {
    stopPlayback()
    val outFile = createOutputFile()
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
      recorder.setOutputFile(outFile.absolutePath)
      recorder.prepare()
      recorder.start()
      mediaRecorder = recorder
      audioPath = outFile.absolutePath
      recordSeconds = 0
      isRecording = true
      statusText = "Recording... tap to stop"
    } catch (_: Throwable) {
      runCatching { recorder.release() }
      runCatching { outFile.delete() }
      statusText = "Microphone unavailable on this device"
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      startRecordingNow()
    } else {
      statusText = "Microphone permission required for audio notes"
    }
  }

  fun togglePlay() {
    val path = audioPath ?: return
    if (!File(path).exists()) return
    if (isPlaying) {
      stopPlayback()
      return
    }
    try {
      val player = MediaPlayer().apply {
        setDataSource(path)
        prepare()
        if (recordSeconds <= 0) {
          recordSeconds = (duration / 1000).coerceAtLeast(1)
        }
        setOnCompletionListener {
          isPlaying = false
          playPositionSec = 0
          runCatching { release() }
          mediaPlayer = null
        }
        start()
      }
      mediaPlayer = player
      isPlaying = true
      playPositionSec = 0
    } catch (_: Throwable) {
      statusText = "Unable to play audio clip"
    }
  }

  LaunchedEffect(isRecording) {
    while (isRecording) {
      delay(1000L)
      recordSeconds += 1
    }
  }

  LaunchedEffect(isPlaying) {
    while (isPlaying) {
      delay(250L)
      val posMs = runCatching { mediaPlayer?.currentPosition ?: 0 }.getOrDefault(0)
      playPositionSec = posMs / 1000
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      runCatching { mediaRecorder?.stop() }
      runCatching { mediaRecorder?.release() }
      runCatching { mediaPlayer?.release() }
    }
  }

  val hasClip = !audioPath.isNullOrBlank() && File(audioPath!!).exists()

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = colors.cardSurface,
    border = BorderStroke(1.dp, colors.borderSubtle),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Surface(
            onClick = {
              if (isRecording) {
                stopRecording()
              } else {
                val hasPerm = ContextCompat.checkSelfPermission(
                  context,
                  Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                  startRecordingNow()
                } else {
                  permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
              }
            },
            shape = CircleShape,
            color = if (isRecording) Color(0xFF141414) else recordAccent,
            modifier = Modifier.size(48.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                contentDescription = if (isRecording) "Stop recording" else "Record audio",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
              )
            }
          }

          Column {
            Text(
              text = statusText,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = colors.textPrimary
            )
            Text(
              text = if (isPlaying) {
                "${formatDuration(playPositionSec)} / ${formatDuration(recordSeconds.coerceAtLeast(1))}"
              } else {
                formatDuration(recordSeconds)
              },
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.5.sp,
              color = if (isRecording) recordAccent else colors.textSecondary
            )
          }
        }

        if (hasClip && !isRecording) {
          Surface(
            onClick = { togglePlay() },
            shape = CircleShape,
            color = colors.subtleFill,
            modifier = Modifier.size(44.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                tint = colors.accent,
                modifier = Modifier.size(22.dp)
              )
            }
          }
        } else {
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(colors.subtleFill)
              .padding(horizontal = 10.dp, vertical = 4.dp)
          ) {
            Text(
              text = "VOICE",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              color = colors.textSecondary
            )
          }
        }
      }

      if (hasClip && !isRecording) {
        val total = recordSeconds.coerceAtLeast(1).toFloat()
        LinearProgressIndicator(
          progress = { (playPositionSec.toFloat() / total).coerceIn(0f, 1f) },
          color = colors.accent,
          trackColor = colors.subtleFill,
          modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
        )
      }
    }
  }
}
