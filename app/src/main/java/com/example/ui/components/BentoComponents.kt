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
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FormatListBulleted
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBentoColors
import com.example.ui.theme.SignalOrange
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun Modifier.dotMatrixBackground(
  dotColor: Color,
  spacingDp: Dp = 10.dp,
  radiusDp: Dp = 0.45.dp,
): Modifier = this.drawBehind {
  val step = spacingDp.toPx()
  val radius = radiusDp.toPx()
  var x = step / 2f
  while (x < size.width) {
    var y = step / 2f
    while (y < size.height) {
      drawCircle(color = dotColor, radius = radius, center = Offset(x, y))
      y += step
    }
    x += step
  }
}

@Composable
fun HatchedProgressBar(
  progress: Float,
  modifier: Modifier = Modifier,
) {
  val colors = LocalBentoColors.current
  val clamped = progress.coerceIn(0.05f, 1f)
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(20.dp)
      .clip(CircleShape)
      .background(colors.subtleFill)
      .padding(4.dp)
  ) {
    Box(
      modifier = Modifier
        .fillMaxHeight()
        .fillMaxWidth(clamped)
        .clip(CircleShape)
        .background(if (colors.isDark) Color(0xFF391D18) else Color(0xFFFBE1D9))
        .drawBehind {
          val step = 7.dp.toPx()
          val stroke = 2.5.dp.toPx()
          var x = -size.height
          while (x < size.width + size.height) {
            drawLine(
              color = SignalOrange,
              start = Offset(x, size.height),
              end = Offset(x + size.height, 0f),
              strokeWidth = stroke
            )
            x += step
          }
        }
    )
  }
}

@Composable
fun PillToggleSwitch(
  checked: Boolean,
  onCheckedChange: () -> Unit,
  modifier: Modifier = Modifier,
  contentDescription: String,
) {
  val colors = LocalBentoColors.current
  val knobOffset by animateDpAsState(
    targetValue = if (checked) 20.dp else 0.dp,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium
    ),
    label = "pill_knob"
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
        .width(48.dp)
        .height(28.dp)
        .clip(CircleShape)
        .background(if (checked) SignalOrange else colors.toggleTrackOff)
        .padding(3.dp)
    ) {
      Box(
        modifier = Modifier
          .offset(x = knobOffset)
          .size(22.dp)
          .clip(CircleShape)
          .background(Color.White)
      )
    }
  }
}

@Composable
fun FloatingPillNavBar(
  activeTab: MainTab,
  onSelectTab: (MainTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalBentoColors.current
  Box(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 20.dp, vertical = 14.dp),
    contentAlignment = Alignment.Center
  ) {
    Surface(
      shape = CircleShape,
      color = colors.floatingNavBg,
      border = BorderStroke(1.dp, colors.navBorder),
      shadowElevation = 14.dp,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        NavPillItem(
          label = "Notes",
          icon = if (activeTab == MainTab.HOME) Icons.Filled.Description else Icons.Outlined.Description,
          selected = activeTab == MainTab.HOME,
          tag = "nav_notes",
          onClick = { onSelectTab(MainTab.HOME) }
        )
        NavPillItem(
          label = "Folders",
          icon = if (activeTab == MainTab.FOLDERS) Icons.Filled.Folder else Icons.Outlined.Folder,
          selected = activeTab == MainTab.FOLDERS,
          tag = "nav_folders",
          onClick = { onSelectTab(MainTab.FOLDERS) }
        )
        NavPillItem(
          label = "Settings",
          icon = if (activeTab == MainTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
          selected = activeTab == MainTab.SETTINGS,
          tag = "nav_settings",
          onClick = { onSelectTab(MainTab.SETTINGS) }
        )
      }
    }
  }
}

@Composable
private fun NavPillItem(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  tag: String,
  onClick: () -> Unit,
) {
  val colors = LocalBentoColors.current
  Box(
    modifier = Modifier
      .height(44.dp)
      .clip(CircleShape)
      .background(if (selected) colors.navActivePillBg else Color.Transparent)
      .clickable(onClick = onClick)
      .testTag(tag)
      .padding(horizontal = 16.dp),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected) Color.White else colors.navInactiveContent,
        modifier = Modifier.size(16.dp)
      )
      Text(
        text = label,
        color = if (selected) Color.White else colors.navInactiveContent,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun SpeedDialFab(
  isOpen: Boolean,
  onToggle: () -> Unit,
  onSelectMode: (NoteMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalBentoColors.current
  val rotation by animateFloatAsState(
    targetValue = if (isOpen) 45f else 0f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "fab_rotation"
  )

  val items = remember {
    listOf(
      Triple(NoteMode.IMAGE, "Image", Icons.Filled.Image),
      Triple(NoteMode.DRAWING, "Drawing", Icons.Filled.Draw),
      Triple(NoteMode.AUDIO, "Audio", Icons.Filled.Mic),
      Triple(NoteMode.LIST, "List", Icons.Filled.FormatListBulleted),
      Triple(NoteMode.TEXT, "Text", Icons.Filled.Description),
    )
  }

  Column(
    modifier = modifier
      .navigationBarsPadding()
      .padding(end = 20.dp, bottom = 86.dp),
    horizontalAlignment = Alignment.End,
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    AnimatedVisibility(
      visible = isOpen,
      enter = fadeIn() + slideInVertically { it / 3 } + scaleIn(initialScale = 0.9f),
      exit = fadeOut() + slideOutVertically { it / 3 } + scaleOut(targetScale = 0.9f),
    ) {
      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(9.dp)
      ) {
        items.forEach { (mode, label, icon) ->
          Surface(
            onClick = { onSelectMode(mode) },
            shape = CircleShape,
            color = colors.speedDialItemBg,
            border = BorderStroke(1.dp, Color(0xFF3B3B40)),
            shadowElevation = 10.dp,
            modifier = Modifier
              .defaultMinSize(minHeight = 48.dp)
              .testTag("speed_dial_${mode.name.lowercase()}")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(
                imageVector = icon,
                contentDescription = label,
                tint = SignalOrange,
                modifier = Modifier.size(17.dp)
              )
              Text(
                text = label,
                color = Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
        }
      }
    }

    Surface(
      onClick = onToggle,
      shape = CircleShape,
      color = if (isOpen) Color(0xFF141414) else SignalOrange,
      border = BorderStroke(2.dp, if (isOpen) Color(0xFF555558) else Color(0xFFFF8666)),
      shadowElevation = 12.dp,
      modifier = Modifier
        .size(56.dp)
        .testTag("fab_create_note")
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = if (isOpen) "Close create menu" else "Create note",
          tint = Color.White,
          modifier = Modifier
            .size(26.dp)
            .rotate(rotation)
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BentoNoteTile(
  note: NoteItem,
  cardSize: NoteCardSize,
  showWordCount: Boolean,
  isSelected: Boolean,
  searchQuery: String,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onTogglePin: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalBentoColors.current
  val cardBg = if (note.colorTag == NoteColorTag.DEFAULT) {
    colors.cardSurface
  } else {
    note.colorTag.surfaceColor(colors.isDark)
  }
  val borderColor = when {
    isSelected -> SignalOrange
    note.colorTag != NoteColorTag.DEFAULT -> note.colorTag.dotColor()
    else -> colors.borderSubtle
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
    shadowElevation = if (colors.isDark) 4.dp else 2.dp,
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
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(
                  when {
                    note.pinned -> SignalOrange
                    note.colorTag != NoteColorTag.DEFAULT -> note.colorTag.dotColor()
                    else -> colors.mutedDot
                  }
                )
            )
            Text(
              text = note.title.ifBlank { "Untitled" },
              style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp
              ),
              color = colors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
          }

          if (isSelected) {
            Box(
              modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(SignalOrange),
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
                .size(30.dp)
                .clip(CircleShape)
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onTogglePin()
                },
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = if (note.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (note.pinned) "Unpin note" else "Pin note",
                tint = if (note.pinned) SignalOrange else colors.textSecondary,
                modifier = Modifier.size(14.dp)
              )
            }
          }
        }

        note.reminderAtMillis?.let { remMs ->
          Row(
            modifier = Modifier
              .padding(top = 6.dp)
              .clip(CircleShape)
              .background(colors.heroBadgeBg)
              .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = "Reminder",
              tint = SignalOrange,
              modifier = Modifier.size(10.dp)
            )
            Text(
              text = formatReminderLabel(remMs),
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              color = SignalOrange,
              maxLines = 1
            )
          }
        }

        if (note.locked) {
          Row(
            modifier = Modifier.padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = "Locked note",
              tint = SignalOrange,
              modifier = Modifier.size(13.dp)
            )
            Text(
              text = "Protected note • Tap to unlock",
              fontSize = 11.sp,
              color = colors.textSecondary
            )
          }
        } else {
          val primaryVisual = existingVisuals.firstOrNull()
          if (primaryVisual != null) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(if (cardSize == NoteCardSize.LARGE) 96.dp else 68.dp)
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.subtleFill)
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
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.subtleFill)
                .padding(horizontal = 8.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = "Voice clip",
                tint = SignalOrange,
                modifier = Modifier.size(13.dp)
              )
              Text(
                text = formatDuration(dur),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = colors.textPrimary
              )
            }
          }

          if (note.checklist.isNotEmpty()) {
            val previewLimit = when (cardSize) {
              NoteCardSize.COMPACT -> 2
              NoteCardSize.STANDARD -> 3
              NoteCardSize.LARGE -> 5
            }
            Column(
              modifier = Modifier.padding(top = 6.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
              note.checklist.take(previewLimit).forEach { item ->
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .size(11.dp)
                      .clip(RoundedCornerShape(3.dp))
                      .background(if (item.done) SignalOrange else Color.Transparent)
                      .border(
                        width = 1.dp,
                        color = if (item.done) SignalOrange else colors.textSecondary,
                        shape = RoundedCornerShape(3.dp)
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
                    color = colors.textSecondary,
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
                  fontFamily = JetBrainsMonoFontFamily,
                  color = colors.textSecondary
                )
              }
            }
          }
          if (previewText.isNotBlank()) {
            val isMixedWithMediaOrList = primaryVisual != null || note.checklist.isNotEmpty()
            Text(
              text = previewText,
              fontSize = 11.5.sp,
              lineHeight = 16.5.sp,
              color = colors.textSecondary,
              maxLines = if (isMixedWithMediaOrList || cardSize == NoteCardSize.COMPACT) 1 else cardSize.previewLines,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(top = 6.dp)
            )
          } else if (note.checklist.isEmpty() && note.mode == NoteMode.TEXT && resolvedAtts.isEmpty()) {
            Text(
              text = "Empty note",
              fontSize = 11.5.sp,
              color = colors.textSecondary,
              modifier = Modifier.padding(top = 6.dp)
            )
          }
        }
      }

      Column(modifier = Modifier.padding(top = 10.dp)) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colors.borderSubtle)
        )
        Spacer(modifier = Modifier.height(7.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f)
          ) {
            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(colors.subtleFill)
                .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
              Text(
                text = note.folder,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            if (note.mode != NoteMode.TEXT) {
              Text(
                text = note.mode.badge,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                color = SignalOrange
              )
            }
          }

          Text(
            text = if (showWordCount && note.wordCount > 0) "${note.wordCount}w" else formatRelativeDate(note.updatedAtMillis),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = colors.textSecondary
          )
        }
      }
    }
  }
}

fun formatDuration(seconds: Int): String {
  val m = seconds / 60
  val s = seconds % 60
  return "%02d:%02d".format(m, s)
}

fun formatRelativeDate(millis: Long): String {
  val now = System.currentTimeMillis()
  val diff = now - millis
  return when {
    diff < 60_000L -> "Just now"
    diff < 86_400_000L -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
    diff < 172_800_000L -> "Yesterday"
    else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(millis))
  }
}
