package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AppThemeStyle
import com.example.data.model.NoteAttachment
import com.example.data.model.NoteAttachmentType
import com.example.ui.theme.LocalAppThemeStyle
import com.example.ui.theme.LocalBentoColors
import com.example.ui.theme.LocalMobileBentoColors
import java.io.File

@Composable
fun NoteAttachmentActionStrip(
  readOnly: Boolean,
  hasChecklistVisible: Boolean,
  onPickImages: () -> Unit,
  onAddSketch: () -> Unit,
  onAddVoice: () -> Unit,
  onToggleChecklist: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (readOnly) return
  val colors = LocalBentoColors.current
  val mbColors = LocalMobileBentoColors.current
  val isMobileBento = LocalAppThemeStyle.current == AppThemeStyle.MOBILE_BENTO

  Row(
    modifier = modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    AttachmentQuickButton(
      icon = Icons.Filled.PhotoLibrary,
      label = "+ Photo",
      tint = if (isMobileBento) mbColors.skyText else colors.accent,
      bg = if (isMobileBento) mbColors.skySoftBg else colors.cardSurface,
      onClick = onPickImages,
      tag = "attach_photo_button"
    )
    AttachmentQuickButton(
      icon = Icons.Filled.Draw,
      label = "+ Sketch",
      tint = if (isMobileBento) mbColors.amberText else colors.accent,
      bg = if (isMobileBento) mbColors.amberSoftBg else colors.cardSurface,
      onClick = onAddSketch,
      tag = "attach_sketch_button"
    )
    AttachmentQuickButton(
      icon = Icons.Filled.Mic,
      label = "+ Voice",
      tint = if (isMobileBento) mbColors.roseText else colors.accent,
      bg = if (isMobileBento) mbColors.roseSoftBg else colors.cardSurface,
      onClick = onAddVoice,
      tag = "attach_voice_button"
    )
    AttachmentQuickButton(
      icon = Icons.Filled.CheckBox,
      label = if (hasChecklistVisible) "Checklist ✓" else "+ Checklist",
      tint = if (isMobileBento) mbColors.emeraldText else colors.accent,
      bg = if (isMobileBento) mbColors.emeraldSoftBg else colors.cardSurface,
      onClick = onToggleChecklist,
      tag = "attach_checklist_button"
    )
  }
}

@Composable
private fun AttachmentQuickButton(
  icon: ImageVector,
  label: String,
  tint: Color,
  bg: Color,
  onClick: () -> Unit,
  tag: String,
) {
  val colors = LocalBentoColors.current
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = bg,
    border = BorderStroke(1.dp, colors.borderSubtle),
    modifier = Modifier.testTag(tag)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
      Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
      Text(
        text = label,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = tint
      )
    }
  }
}

private data class PanelMediaSlot(
  val id: String,
  val attachment: NoteAttachment?,
  val isDraft: Boolean,
)

@Composable
fun NoteAttachmentsPanel(
  attachments: List<NoteAttachment>,
  draftAudioIds: List<String>,
  draftSketchIds: List<String>,
  readOnly: Boolean,
  createDrawingFile: () -> File,
  createAudioFile: () -> File,
  onRemoveAttachment: (String) -> Unit,
  onDrawingSaved: (id: String, isDraft: Boolean, path: String) -> Unit,
  onAudioSaved: (id: String, isDraft: Boolean, path: String, durationSec: Int) -> Unit,
  onDismissDraftAudio: (String) -> Unit,
  onDismissDraftSketch: (String) -> Unit,
) {
  val colors = LocalBentoColors.current
  var previewImagePath by remember { mutableStateOf<String?>(null) }

  val imageAttachments = attachments.filter { it.type == NoteAttachmentType.IMAGE }
  val drawingAttachments = attachments.filter { it.type == NoteAttachmentType.DRAWING }
  val audioAttachments = attachments.filter { it.type == NoteAttachmentType.AUDIO }

  if (imageAttachments.isNotEmpty()) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = colors.cardSurface,
      border = BorderStroke(1.dp, colors.borderSubtle),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "Photos (${imageAttachments.size})",
          fontSize = 12.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          imageAttachments.forEach { att ->
            key(att.id) {
              val file = remember(att.path) { File(att.path) }
              val exists = remember(att.path) { file.exists() }
              if (exists) {
                Box(
                  modifier = Modifier
                    .width(if (imageAttachments.size == 1) 260.dp else 156.dp)
                    .height(156.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.subtleFill)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                    .clickable { previewImagePath = att.path }
                ) {
                  AsyncImage(
                    model = file,
                    contentDescription = "Attached image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                  )
                  if (!readOnly) {
                    Surface(
                      onClick = { onRemoveAttachment(att.id) },
                      shape = CircleShape,
                      color = Color.Black.copy(alpha = 0.65f),
                      modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(26.dp)
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = Icons.Filled.Close,
                          contentDescription = "Remove image",
                          tint = Color.White,
                          modifier = Modifier.size(14.dp)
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
    }
  }

  var activeSketchSlot by remember { mutableStateOf<PanelMediaSlot?>(null) }

  val drawingSlots = remember(drawingAttachments, draftSketchIds) {
    drawingAttachments.map { PanelMediaSlot(it.id, it, isDraft = false) } +
      draftSketchIds.map { PanelMediaSlot(it, null, isDraft = true) }
  }

  drawingSlots.forEach { slot ->
    key(slot.id) {
      if (slot.isDraft) {
        Surface(
          onClick = { activeSketchSlot = slot },
          shape = RoundedCornerShape(14.dp),
          color = colors.cardSurface,
          border = BorderStroke(1.dp, colors.borderSubtle),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            "Open sketch pad",
            color = colors.textPrimary,
            modifier = Modifier.padding(14.dp),
            fontSize = 13.sp
          )
        }
      } else {
        val sketchPath = slot.attachment?.path.orEmpty()
        Surface(
          onClick = { if (!readOnly) activeSketchSlot = slot else previewImagePath = sketchPath },
          shape = RoundedCornerShape(14.dp),
          color = colors.cardSurface,
          border = BorderStroke(1.dp, colors.borderSubtle),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            AsyncImage(
              model = File(sketchPath),
              contentDescription = "Attached sketch",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
            )
            Text("Sketch", color = colors.textPrimary, modifier = Modifier.weight(1f))
            if (!readOnly) {
              TextButton(onClick = { onRemoveAttachment(slot.id) }) {
                Text("Remove", color = colors.textSecondary)
              }
            }
          }
        }
      }
    }
  }

  activeSketchSlot?.let { slot ->
    FullScreenSketchModal(
      existingImagePath = slot.attachment?.path,
      createOutputFile = createDrawingFile,
      onCancel = {
        if (slot.isDraft) onDismissDraftSketch(slot.id)
        activeSketchSlot = null
      },
      onSaved = { savedPath ->
        onDrawingSaved(slot.id, slot.isDraft, savedPath)
        activeSketchSlot = null
      }
    )
  }

  val audioSlots = remember(audioAttachments, draftAudioIds) {
    audioAttachments.map { PanelMediaSlot(it.id, it, isDraft = false) } +
      draftAudioIds.map { PanelMediaSlot(it, null, isDraft = true) }
  }

  audioSlots.forEach { slot ->
    key(slot.id) {
      if (slot.isDraft) {
        VoiceRecorderBar(
          createOutputFile = createAudioFile,
          onCancel = { onDismissDraftAudio(slot.id) },
          onSaved = { path, duration ->
            onAudioSaved(slot.id, true, path, duration)
          },
          onShowToast = {}
        )
      } else {
        VoiceMemoAttachmentCard(
          audioPath = slot.attachment?.path.orEmpty(),
          durationSec = slot.attachment?.durationSec ?: 0,
          readOnly = readOnly,
          onRemove = { onRemoveAttachment(slot.id) }
        )
      }
    }
  }

  previewImagePath?.let { fullPath ->
    AlertDialog(
      onDismissRequest = { previewImagePath = null },
      title = { Text("Image Preview") },
      text = {
        AsyncImage(
          model = File(fullPath),
          contentDescription = "Full image preview",
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(RoundedCornerShape(14.dp))
        )
      },
      confirmButton = {
        TextButton(onClick = { previewImagePath = null }) {
          Text("Done", color = colors.accent, fontWeight = FontWeight.Bold)
        }
      }
    )
  }
}
