package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.NoteAttachmentType
import com.example.data.model.NoteCardSize
import com.example.data.model.NoteColorTag
import com.example.data.model.NoteItem
import com.example.data.model.NoteMode
import com.example.data.repository.NotesRepository
import com.example.ui.MainTab
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.LocalMobileBentoColors
import com.example.ui.theme.MobileBentoColors
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.RoseDeep
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.VioletSoft
import java.io.File

@Composable
fun EditableProfileAvatar(
  profileImagePath: String?,
  size: Dp,
  shape: Shape,
  onClick: () -> Unit,
  defaultBackground: Color,
  defaultBorder: Color,
  badgeBackground: Color,
  badgeIconTint: Color = Color.White,
  showEditBadge: Boolean = true,
  modifier: Modifier = Modifier,
  defaultContent: @Composable () -> Unit,
) {
  val mbColors = LocalMobileBentoColors.current
  val imageFile = remember(profileImagePath) {
    profileImagePath?.let { File(it) }?.takeIf { it.exists() }
  }

  Box(
    modifier = modifier
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .clip(shape)
      .clickable(onClick = onClick)
      .testTag("profile_avatar_button"),
    contentAlignment = Alignment.Center
  ) {
    Box(modifier = Modifier.size(size)) {
      if (imageFile != null) {
        AsyncImage(
          model = imageFile,
          contentDescription = "Edit profile photo",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .border(1.5.dp, defaultBorder, shape)
        )
      } else {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(defaultBackground)
            .border(1.dp, defaultBorder, shape),
          contentAlignment = Alignment.Center
        ) {
          defaultContent()
        }
      }

      if (showEditBadge) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .size(15.dp)
            .clip(CircleShape)
            .background(badgeBackground)
            .border(1.5.dp, mbColors.bgApp, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Filled.CameraAlt,
            contentDescription = null,
            tint = badgeIconTint,
            modifier = Modifier.size(8.dp)
          )
        }
      }
    }
  }
}

fun mobileBentoFolderColors(folder: String, mbColors: MobileBentoColors): Pair<Color, Color> {
  return when (folder.lowercase()) {
    "work" -> mbColors.skySoftBg to mbColors.skyText
    "personal" -> mbColors.emeraldSoftBg to mbColors.emeraldText
    "ideas" -> mbColors.amberSoftBg to mbColors.amberText
    "journal", "general" -> mbColors.violetSoftBg to mbColors.violetText
    else -> mbColors.pinkSoftBg to mbColors.pinkText
  }
}

@Composable
fun MobileBentoToggleSwitch(
  checked: Boolean,
  onCheckedChange: () -> Unit,
  contentDescription: String,
  activeTrackColor: Color = VioletPrimary,
  modifier: Modifier = Modifier,
) {
  val mbColors = LocalMobileBentoColors.current
  val knobOffset by animateDpAsState(
    targetValue = if (checked) 20.dp else 0.dp,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium
    ),
    label = "mobile_bento_toggle"
  )

  Box(
    modifier = modifier
      .defaultMinSize(minWidth = 48.dp, minHeight = 32.dp)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        role = Role.Switch,
        onClickLabel = contentDescription,
        onClick = onCheckedChange
      ),
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .width(44.dp)
        .height(24.dp)
        .clip(CircleShape)
        .background(if (checked) activeTrackColor else mbColors.toggleTrackOff)
        .padding(2.dp)
    ) {
      Box(
        modifier = Modifier
          .offset(x = knobOffset)
          .size(20.dp)
          .clip(CircleShape)
          .background(Color.White)
      )
    }
  }
}

@Composable
fun MobileBentoFloatingFooter(
  activeTab: MainTab,
  onSelectTab: (MainTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val mbColors = LocalMobileBentoColors.current
  Box(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 14.dp),
    contentAlignment = Alignment.Center
  ) {
    Surface(
      shape = CircleShape,
      color = mbColors.footerBg,
      border = BorderStroke(1.dp, mbColors.footerBorder),
      shadowElevation = 14.dp,
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        MobileBentoNavTab(
          label = "Notes",
          icon = if (activeTab == MainTab.HOME) Icons.Filled.Description else Icons.Outlined.Description,
          selected = activeTab == MainTab.HOME,
          tag = "nav_notes",
          onClick = { onSelectTab(MainTab.HOME) },
          modifier = Modifier.weight(1f)
        )
        MobileBentoNavTab(
          label = "Folders",
          icon = if (activeTab == MainTab.FOLDERS) Icons.Filled.Folder else Icons.Outlined.Folder,
          selected = activeTab == MainTab.FOLDERS,
          tag = "nav_folders",
          onClick = { onSelectTab(MainTab.FOLDERS) },
          modifier = Modifier.weight(1f)
        )
        MobileBentoNavTab(
          label = "Settings",
          icon = if (activeTab == MainTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
          selected = activeTab == MainTab.SETTINGS,
          tag = "nav_settings",
          onClick = { onSelectTab(MainTab.SETTINGS) },
          modifier = Modifier.weight(1f)
        )
      }
    }
  }
}

@Composable
private fun MobileBentoNavTab(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  tag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val mbColors = LocalMobileBentoColors.current
  Box(
    modifier = modifier
      .height(42.dp)
      .clip(CircleShape)
      .background(if (selected) VioletPrimary else Color.Transparent)
      .clickable(onClick = onClick)
      .testTag(tag),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected) Color.White else mbColors.textSecondary,
        modifier = Modifier.size(16.dp)
      )
      Text(
        text = label,
        color = if (selected) Color.White else mbColors.textSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1
      )
    }
  }
}

@Composable
fun MobileBentoSpeedDialFab(
  isOpen: Boolean,
  onToggle: () -> Unit,
  onSelectMode: (NoteMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val mbColors = LocalMobileBentoColors.current
  val rotation by animateFloatAsState(
    targetValue = if (isOpen) 45f else 0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMediumLow
    ),
    label = "mobile_bento_fab_rotation"
  )

  val items = remember(mbColors) {
    listOf(
      SpeedDialSpec(NoteMode.IMAGE, "Image", Icons.Filled.Image, mbColors.skySoftBg, mbColors.skyText),
      SpeedDialSpec(NoteMode.DRAWING, "Drawing", Icons.Filled.Draw, mbColors.amberSoftBg, mbColors.amberText),
      SpeedDialSpec(NoteMode.AUDIO, "Audio", Icons.Filled.Mic, mbColors.roseSoftBg, mbColors.roseText),
      SpeedDialSpec(NoteMode.LIST, "List", Icons.Filled.CheckBox, mbColors.emeraldSoftBg, mbColors.emeraldText),
      SpeedDialSpec(NoteMode.TEXT, "Text", Icons.Filled.Description, mbColors.violetSoftBg, mbColors.violetText),
    )
  }

  Column(
    modifier = modifier
      .navigationBarsPadding()
      .padding(end = 18.dp, bottom = 86.dp),
    horizontalAlignment = Alignment.End,
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    AnimatedVisibility(
      visible = isOpen,
      enter = fadeIn() + slideInVertically { it / 3 } + scaleIn(initialScale = 0.86f),
      exit = fadeOut() + slideOutVertically { it / 3 } + scaleOut(targetScale = 0.86f),
    ) {
      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        items.forEach { spec ->
          Surface(
            onClick = { onSelectMode(spec.mode) },
            shape = CircleShape,
            color = mbColors.bgCard,
            border = BorderStroke(1.dp, mbColors.borderSubtle),
            shadowElevation = 10.dp,
            modifier = Modifier
              .defaultMinSize(minHeight = 48.dp)
              .testTag("speed_dial_${spec.mode.name.lowercase()}")
          ) {
            Row(
              modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = spec.label,
                color = mbColors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
              )
              Box(
                modifier = Modifier
                  .size(28.dp)
                  .clip(CircleShape)
                  .background(spec.badgeBg),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = spec.icon,
                  contentDescription = spec.label,
                  tint = spec.iconTint,
                  modifier = Modifier.size(14.dp)
                )
              }
            }
          }
        }
      }
    }

    val fabBrush = if (isOpen) {
      Brush.linearGradient(listOf(RoseAccent, RoseDeep))
    } else {
      Brush.linearGradient(listOf(VioletSoft, VioletDeep))
    }
    Box(
      modifier = Modifier
        .size(56.dp)
        .clip(CircleShape)
        .background(fabBrush)
        .border(1.dp, if (isOpen) Color(0xFFFDA4AF) else Color(0xFFA78BFA), CircleShape)
        .clickable(onClick = onToggle)
        .testTag("fab_create_note"),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.Filled.Add,
        contentDescription = if (isOpen) "Close create menu" else "Create note",
        tint = Color.White,
        modifier = Modifier
          .size(24.dp)
          .rotate(rotation)
      )
    }
  }
}

private data class SpeedDialSpec(
  val mode: NoteMode,
  val label: String,
  val icon: ImageVector,
  val badgeBg: Color,
  val iconTint: Color,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MobileBentoNoteCard(
  note: NoteItem,
  cardSize: NoteCardSize,
  showWordCount: Boolean,
  isSelected: Boolean,
  searchQuery: String,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onTogglePin: () -> Unit,
  modifier: Modifier = Modifier,
  hideFolderBadge: Boolean = false,
) {
  val mbColors = LocalMobileBentoColors.current
  val (folderBg, folderText) = mobileBentoFolderColors(note.folder, mbColors)
  val cardBg = if (note.colorTag == NoteColorTag.DEFAULT) {
    mbColors.bgCard
  } else {
    note.colorTag.surfaceColor(mbColors.isDark)
  }
  val borderColor = when {
    isSelected -> VioletPrimary
    note.colorTag != NoteColorTag.DEFAULT -> note.colorTag.dotColor()
    else -> mbColors.borderSubtle
  }

  val haptics = LocalHapticFeedback.current
  val previewText = remember(note.body, note.checklist, note.locked, searchQuery) {
    if (searchQuery.isNotBlank()) {
      NotesRepository.buildSearchSnippet(note, searchQuery)
    } else {
      MarkdownFormatter.toCardPreviewText(note.body)
    }
  }
  val resolvedAtts = remember(note.attachments, note.mediaPath, note.mode, note.audioDurationSec) {
    note.resolvedAttachments()
  }
  val visualAttachments = remember(resolvedAtts) {
    resolvedAtts.filter {
      it.type == NoteAttachmentType.IMAGE || it.type == NoteAttachmentType.DRAWING
    }
  }
  val existingVisuals = remember(visualAttachments) {
    visualAttachments.filter { File(it.path).exists() }
  }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = cardBg,
    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = cardSize.minHeightDp.dp)
      .clip(RoundedCornerShape(22.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          onLongClick()
        }
      )
      .testTag("note_card_${note.id}")
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = note.title.ifBlank { "Untitled" },
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 18.sp,
            color = mbColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .weight(1f)
              .padding(end = 6.dp)
          )

          if (isSelected) {
            Box(
              modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(VioletPrimary),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = Color.White,
                modifier = Modifier.size(13.dp)
              )
            }
          } else {
            Box(
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onTogglePin()
                },
              contentAlignment = Alignment.Center
            ) {
              Box(
                modifier = Modifier
                  .size(28.dp)
                  .clip(CircleShape)
                  .background(if (note.pinned) mbColors.roseSoftBg else Color.Transparent),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = if (note.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                  contentDescription = if (note.pinned) "Unpin note" else "Pin note",
                  tint = if (note.pinned) mbColors.roseText else mbColors.textMuted,
                  modifier = Modifier.size(14.dp)
                )
              }
            }
          }
        }

        note.reminderAtMillis?.let { remMs ->
          Row(
            modifier = Modifier
              .padding(top = 6.dp)
              .clip(CircleShape)
              .background(mbColors.amberSoftBg)
              .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = "Reminder scheduled",
              tint = mbColors.amberText,
              modifier = Modifier.size(10.dp)
            )
            Text(
              text = formatReminderLabel(remMs),
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
              color = mbColors.amberText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        if (note.locked) {
          Row(
            modifier = Modifier.padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = "Locked note",
              tint = VioletPrimary,
              modifier = Modifier.size(13.dp)
            )
            Text(
              text = "Protected • Tap to unlock",
              fontSize = 11.5.sp,
              color = mbColors.textSecondary
            )
          }
        } else {
          val primaryVisual = existingVisuals.firstOrNull()
          if (primaryVisual != null) {
            Box(
              modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .height(if (cardSize == NoteCardSize.LARGE) 92.dp else 64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(mbColors.bgElevated)
                .border(1.dp, mbColors.borderSubtle, RoundedCornerShape(12.dp))
            ) {
              AsyncImage(
                model = File(primaryVisual.path),
                contentDescription = "Note media attachment",
                contentScale = if (primaryVisual.type == NoteAttachmentType.IMAGE) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
              )
              if (existingVisuals.size > 1) {
                Box(
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                  Text(
                    text = "+${existingVisuals.size - 1}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }

          val audioAtt = resolvedAtts.firstOrNull { it.type == NoteAttachmentType.AUDIO }
          if (audioAtt != null || note.mode == NoteMode.AUDIO) {
            val dur = audioAtt?.durationSec ?: note.audioDurationSec
            Row(
              modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(mbColors.roseSoftBg)
                .padding(horizontal = 10.dp, vertical = 7.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Mic,
                  contentDescription = "Voice clip",
                  tint = mbColors.roseText,
                  modifier = Modifier.size(13.dp)
                )
                Text(
                  text = "Voice",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = mbColors.roseText
                )
              }
              Text(
                text = formatDuration(dur),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = mbColors.roseText
              )
            }
          }

          if (note.checklist.isNotEmpty()) {
            val previewLimit = when (cardSize) {
              NoteCardSize.COMPACT -> 1
              NoteCardSize.STANDARD -> 3
              NoteCardSize.LARGE -> 5
            }
            Column(
              modifier = Modifier.padding(top = 7.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              note.checklist.take(previewLimit).forEach { item ->
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .size(12.dp)
                      .clip(CircleShape)
                      .background(if (item.done) EmeraldAccent else Color.Transparent)
                      .border(
                        width = 1.dp,
                        color = if (item.done) EmeraldAccent else mbColors.textMuted,
                        shape = CircleShape
                      ),
                    contentAlignment = Alignment.Center
                  ) {
                    if (item.done) {
                      Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(8.dp)
                      )
                    }
                  }
                  Text(
                    text = item.text.ifBlank { "Item" },
                    fontSize = 11.5.sp,
                    color = if (item.done) mbColors.textMuted else mbColors.textSecondary,
                    textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
              if (note.checklist.size > previewLimit) {
                Text(
                  text = "+${note.checklist.size - previewLimit} more",
                  fontSize = 10.sp,
                  color = mbColors.textMuted
                )
              }
            }
          }
          if (previewText.isNotBlank()) {
            val isMixedWithMediaOrList = primaryVisual != null || note.checklist.isNotEmpty()
            Text(
              text = previewText,
              fontSize = 12.sp,
              lineHeight = 17.sp,
              color = mbColors.textSecondary,
              maxLines = if (isMixedWithMediaOrList || cardSize == NoteCardSize.COMPACT) 1 else cardSize.previewLines,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(top = 6.dp)
            )
          } else if (note.checklist.isEmpty() && note.mode == NoteMode.TEXT && resolvedAtts.isEmpty()) {
            Text(
              text = "Empty note",
              fontSize = 12.sp,
              color = mbColors.textMuted,
              modifier = Modifier.padding(top = 6.dp)
            )
          }
        }
      }

      Column(modifier = Modifier.padding(top = 12.dp)) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(mbColors.borderSubtle)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = if (hideFolderBadge) Arrangement.End else Arrangement.SpaceBetween
        ) {
          if (!hideFolderBadge) {
            Box(
              modifier = Modifier
                .weight(1f, fill = false)
                .clip(CircleShape)
                .background(folderBg)
                .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
              Text(
                text = note.folder,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = folderText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }

            Spacer(modifier = Modifier.width(6.dp))
          }

          val dateStr = formatRelativeDate(note.updatedAtMillis)
          val metaText = if (showWordCount && note.wordCount > 0) "${note.wordCount}w · $dateStr" else dateStr
          Text(
            text = metaText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = mbColors.textMuted,
            maxLines = 1
          )
        }
      }
    }
  }
}

