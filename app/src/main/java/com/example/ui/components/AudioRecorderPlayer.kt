package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
  var recordSeconds by remember { mutableIntStateOf(initialDurationSec) }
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

  fun stopPlayback() {
    runCatching { mediaPlayer?.stop() }
    runCatching { mediaPlayer?.release() }
    mediaPlayer = null
    isPlaying = false
    playPositionSec = 0
  }

  fun stopRecording() {
    val recorder = mediaRecorder ?: return
    runCatching { recorder.stop() }
    runCatching { recorder.release() }
    mediaRecorder = null
    isRecording = false
    val savedPath = audioPath
    if (!savedPath.isNullOrBlank() && File(savedPath).exists()) {
      statusText = "Voice clip recorded"
      onAudioRecorded(savedPath, recordSeconds.coerceAtLeast(1))
    } else {
      statusText = "Recording failed"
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
