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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.theme.LocalModularColors
import com.example.ui.theme.SpaceMonoFontFamily
import java.io.File

@Composable
fun ModularSegmentedSwitch(
  checked: Boolean,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val modColors = LocalModularColors.current
  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(36.dp)
      .clip(CircleShape)
      .background(modColors.pillBg)
      .border(1.dp, modColors.borderSubtle, CircleShape)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        role = Role.Switch,
        onClickLabel = "Show pinned notes only",
        onClick = onToggle
      )
      .padding(3.dp)
  ) {
    val thumbWidth = (maxWidth - 6.dp) / 2f
    val thumbOffset by animateDpAsState(
      targetValue = if (checked) thumbWidth else 0.dp,
      animationSpec = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
      ),
      label = "modular_segmented_thumb"
    )

    Box(
      modifier = Modifier
        .offset(x = thumbOffset)
        .width(thumbWidth)
        .fillMaxHeight()
        .clip(CircleShape)
        .background(if (checked) modColors.accentRed else modColors.pillActiveBg)
    )

    Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        Text(
          text = "OFF",
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.6.sp,
          color = if (!checked) modColors.pillActiveText else modColors.textSecondary
        )
      }
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        Text(
          text = "ON",
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.6.sp,
          color = if (checked) Color.White else modColors.textSecondary
        )
      }
    }
  }
}

@Composable
fun ModularToggleSwitch(
  checked: Boolean,
  onCheckedChange: () -> Unit,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val modColors = LocalModularColors.current
  val knobOffset by animateDpAsState(
    targetValue = if (checked) 22.dp else 0.dp,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium
    ),
    label = "modular_toggle_knob"
  )

  Box(
    modifier = modifier
      .defaultMinSize(minWidth = 50.dp, minHeight = 32.dp)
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
        .width(50.dp)
        .height(28.dp)
        .clip(CircleShape)
        .background(if (checked) modColors.accentRed else modColors.pillBg)
        .border(
          width = 1.dp,
          color = if (checked) modColors.accentRed else modColors.borderStrong,
          shape = CircleShape
        )
        .padding(3.dp)
    ) {
      Box(
        modifier = Modifier
          .offset(x = knobOffset)
          .size(22.dp)
          .shadow(4.dp, CircleShape)
          .clip(CircleShape)
          .background(Color.White)
      )
    }
  }
}

@Composable
fun ModularBottomDock(
  activeTab: MainTab,
  onSelectTab: (MainTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val modColors = LocalModularColors.current
  Box(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 14.dp),
    contentAlignment = Alignment.Center
  ) {
    Surface(
      shape = CircleShape,
      color = modColors.navBg,
      border = BorderStroke(1.dp, modColors.borderStrong),
      shadowElevation = 16.dp,
      modifier = Modifier
        .fillMaxWidth()
        .height(60.dp)
    ) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        ModularNavItem(
          label = "Notes",
          icon = if (activeTab == MainTab.HOME) Icons.Filled.GridView else Icons.Outlined.GridView,
          selected = activeTab == MainTab.HOME,
          tag = "nav_notes",
          onClick = { onSelectTab(MainTab.HOME) },
          modifier = Modifier.weight(1f)
        )
        ModularNavItem(
          label = "Folders",
          icon = if (activeTab == MainTab.FOLDERS) Icons.Filled.Folder else Icons.Outlined.Folder,
          selected = activeTab == MainTab.FOLDERS,
          tag = "nav_folders",
          onClick = { onSelectTab(MainTab.FOLDERS) },
          modifier = Modifier.weight(1f)
        )
        ModularNavItem(
          label = "Settings",
          icon = if (activeTab == MainTab.SETTINGS) Icons.Filled.Tune else Icons.Outlined.Tune,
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
private fun ModularNavItem(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  tag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val modColors = LocalModularColors.current
  Box(
    modifier = modifier
      .fillMaxHeight()
      .clip(CircleShape)
      .background(if (selected) modColors.pillActiveBg else Color.Transparent)
      .clickable(onClick = onClick)
      .testTag(tag),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected) modColors.pillActiveText else modColors.textSecondary,
        modifier = Modifier.size(17.dp)
      )
      Text(
        text = label,
        color = if (selected) modColors.pillActiveText else modColors.textSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun ModularSpeedDialFab(
  isOpen: Boolean,
  onToggle: () -> Unit,
  onSelectMode: (NoteMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val modColors = LocalModularColors.current
  val rotation by animateFloatAsState(
    targetValue = if (isOpen) 135f else 0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMediumLow
    ),
    label = "modular_fab_rotation"
  )

  val items = remember {
    listOf(
      Triple(NoteMode.IMAGE, "Image", Icons.Filled.Image),
      Triple(NoteMode.DRAWING, "Drawing", Icons.Filled.Draw),
      Triple(NoteMode.AUDIO, "Audio", Icons.Filled.Mic),
      Triple(NoteMode.LIST, "List", Icons.Filled.CheckBox),
      Triple(NoteMode.TEXT, "Text", Icons.Filled.Description),
    )
  }

  Column(
    modifier = modifier
      .navigationBarsPadding()
      .padding(end = 18.dp, bottom = 88.dp),
    horizontalAlignment = Alignment.End,
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    AnimatedVisibility(
      visible = isOpen,
      enter = fadeIn() + slideInVertically { it / 3 } + scaleIn(initialScale = 0.85f),
      exit = fadeOut() + slideOutVertically { it / 3 } + scaleOut(targetScale = 0.85f),
    ) {
      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(9.dp)
      ) {
        items.forEach { (mode, label, icon) ->
          Surface(
            onClick = { onSelectMode(mode) },
            shape = CircleShape,
            color = modColors.card,
            border = BorderStroke(1.dp, modColors.borderStrong),
            shadowElevation = 10.dp,
            modifier = Modifier
              .defaultMinSize(minHeight = 48.dp)
              .testTag("speed_dial_${mode.name.lowercase()}")
          ) {
            Row(
              modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = label,
                color = modColors.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
              )
              Box(
                modifier = Modifier
                  .size(26.dp)
                  .clip(CircleShape)
                  .background(modColors.cardElevated),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = icon,
                  contentDescription = label,
                  tint = modColors.accentRed,
                  modifier = Modifier.size(14.dp)
                )
              }
            }
          }
        }
      }
    }

    Surface(
      onClick = onToggle,
      shape = CircleShape,
      color = if (isOpen) modColors.pillActiveBg else modColors.accentRed,
      shadowElevation = 14.dp,
      modifier = Modifier
        .size(58.dp)
        .testTag("fab_create_note")
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = if (isOpen) "Close create menu" else "Create note",
          tint = if (isOpen) modColors.pillActiveText else Color.White,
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
fun ModularNoteCard(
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
  val modColors = LocalModularColors.current
  val isCompact = cardSize == NoteCardSize.COMPACT
  val cardBg = if (note.colorTag == NoteColorTag.DEFAULT) {
    modColors.card
  } else {
    note.colorTag.surfaceColor(modColors.isDark)
  }
  val borderColor = when {
    isSelected -> modColors.accentRed
    note.pinned -> modColors.pinnedBorder
    note.colorTag != NoteColorTag.DEFAULT -> note.colorTag.dotColor()
    else -> modColors.borderSubtle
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
    shape = RoundedCornerShape(24.dp),
    color = cardBg,
    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = if (isCompact) 114.dp else cardSize.minHeightDp.dp)
      .clip(RoundedCornerShape(24.dp))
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
      modifier = Modifier.padding(if (isCompact) 12.dp else 14.dp),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = note.title.ifBlank { "Untitled" },
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 18.sp,
            color = modColors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .weight(1f)
              .padding(end = 6.dp)
          )

          if (isSelected) {
            Box(
              modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(modColors.accentRed),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
              )
            }
          } else {
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (note.pinned) modColors.accentRedSoft else modColors.pillBg)
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onTogglePin()
                },
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = if (note.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (note.pinned) "Unpin note" else "Pin note",
                tint = if (note.pinned) modColors.accentRed else modColors.textMuted,
                modifier = Modifier.size(13.dp)
              )
            }
          }
        }

        note.reminderAtMillis?.let { remMs ->
          Row(
            modifier = Modifier
              .clip(CircleShape)
              .background(modColors.accentRedSoft)
              .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = "Reminder",
              tint = modColors.accentRed,
              modifier = Modifier.size(10.dp)
            )
            Text(
              text = formatReminderLabel(remMs),
              fontFamily = SpaceMonoFontFamily,
              fontSize = 10.sp,
              color = modColors.accentRed,
              maxLines = 1
            )
          }
        }

        if (note.locked) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = "Locked note",
              tint = modColors.accentRed,
              modifier = Modifier.size(13.dp)
            )
            Text(
              text = "Protected • Tap to unlock",
              fontSize = 12.sp,
              color = modColors.textSecondary
            )
          }
        } else {
          val primaryVisual = existingVisuals.firstOrNull()
          if (primaryVisual != null) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(
                  when (cardSize) {
                    NoteCardSize.COMPACT -> 46.dp
                    NoteCardSize.STANDARD -> 74.dp
                    NoteCardSize.LARGE -> 98.dp
                  }
                )
                .clip(RoundedCornerShape(14.dp))
                .background(modColors.cardElevated)
                .border(1.dp, modColors.borderSubtle, RoundedCornerShape(14.dp))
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
                .clip(CircleShape)
                .background(modColors.cardElevated)
                .border(1.dp, modColors.borderSubtle, CircleShape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Audio note",
                tint = modColors.accentRed,
                modifier = Modifier.size(14.dp)
              )
              Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                listOf(6.dp, 12.dp, 8.dp, 11.dp, 5.dp).forEach { barH ->
                  Box(
                    modifier = Modifier
                      .width(2.dp)
                      .height(barH)
                      .clip(CircleShape)
                      .background(modColors.accentRed)
                  )
                }
              }
              Text(
                text = formatDuration(dur),
                fontFamily = SpaceMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = modColors.textPrimary
              )
            }
          }

          if (note.checklist.isNotEmpty()) {
            val previewLimit = when (cardSize) {
              NoteCardSize.COMPACT -> 2
              NoteCardSize.STANDARD -> 3
              NoteCardSize.LARGE -> 5
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              note.checklist.take(previewLimit).forEach { item ->
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Text(
                    text = if (item.done) "☑" else "☐",
                    color = if (item.done) modColors.accentRed else modColors.textMuted,
                    fontSize = 12.sp
                  )
                  Text(
                    text = item.text.ifBlank { "Item" },
                    fontSize = 12.sp,
                    color = if (item.done) modColors.textMuted else modColors.textSecondary,
                    textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
              if (note.checklist.size > previewLimit) {
                Text(
                  text = "+${note.checklist.size - previewLimit} more",
                  fontFamily = SpaceMonoFontFamily,
                  fontSize = 10.sp,
                  color = modColors.textMuted
                )
              }
            }
          }
          if (previewText.isNotBlank()) {
            val isMixedWithMediaOrList = primaryVisual != null || note.checklist.isNotEmpty()
            Text(
              text = previewText,
              fontSize = 12.5.sp,
              lineHeight = 17.5.sp,
              color = modColors.textSecondary,
              maxLines = if (isMixedWithMediaOrList || isCompact) 1 else cardSize.previewLines,
              overflow = TextOverflow.Ellipsis
            )
          } else if (note.checklist.isEmpty() && note.mode == NoteMode.TEXT && resolvedAtts.isEmpty()) {
            Text(
              text = "Empty note",
              fontSize = 12.sp,
              color = modColors.textMuted
            )
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(modColors.pillBg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
          Text(
            text = note.folder,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = modColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Text(
          text = if (showWordCount && note.wordCount > 0) "${note.wordCount}w" else formatRelativeDate(note.updatedAtMillis),
          fontFamily = SpaceMonoFontFamily,
          fontSize = 10.5.sp,
          color = modColors.textMuted
        )
      }
    }
  }
}
