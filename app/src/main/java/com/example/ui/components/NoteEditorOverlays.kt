package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FolderItem
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBentoColors

private val CrimsonAccent = Color(0xFFE13227)

@Composable
fun EditorSheetBackdrop(
  onDismiss: () -> Unit,
  content: @Composable () -> Unit,
) {
  BackHandler { onDismiss() }
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.70f))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onDismiss
      )
  ) {
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .widthIn(max = 680.dp)
        .fillMaxWidth()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {}
        )
    ) {
      content()
    }
  }
}

@Composable
fun EditorInsertBlockSheet(
  onDismiss: () -> Unit,
  onPickPhoto: () -> Unit,
  onOpenSketch: () -> Unit,
  onStartVoice: () -> Unit,
  onAddChecklist: () -> Unit,
) {
  val colors = LocalBentoColors.current
  val sheetBg = if (colors.isDark) Color(0xFF141414) else Color.White
  val borderCol = if (colors.isDark) Color(0xFF262626) else Color(0xFFE2E2E8)
  val itemBg = if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFF4F4F6)
  val handleCol = if (colors.isDark) Color(0xFF3F3F46) else Color(0xFFD4D4DC)

  EditorSheetBackdrop(onDismiss = onDismiss) {
    Surface(
      shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
      color = sheetBg,
      border = BorderStroke(1.dp, borderCol),
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .testTag("editor_insert_sheet")
    ) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        Box(
          modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .width(36.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(handleCol)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "INSERT BLOCK",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 11.sp,
          letterSpacing = 1.sp,
          color = colors.textSecondary,
          modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          InsertBlockOptionCard(
            icon = Icons.Filled.Image,
            title = "Photo",
            subtitle = "Upload image",
            bg = itemBg,
            borderCol = borderCol,
            onClick = onPickPhoto,
            tag = "sheet_add_photo",
            modifier = Modifier.weight(1f)
          )
          InsertBlockOptionCard(
            icon = Icons.Filled.Draw,
            title = "Sketch",
            subtitle = "Draw canvas",
            bg = itemBg,
            borderCol = borderCol,
            onClick = onOpenSketch,
            tag = "sheet_add_sketch",
            modifier = Modifier.weight(1f)
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          InsertBlockOptionCard(
            icon = Icons.Filled.Mic,
            title = "Voice",
            subtitle = "Audio memo",
            bg = itemBg,
            borderCol = borderCol,
            onClick = onStartVoice,
            tag = "sheet_add_voice",
            modifier = Modifier.weight(1f)
          )
          InsertBlockOptionCard(
            icon = Icons.Filled.CheckBox,
            title = "Checklist",
            subtitle = "Todo item",
            bg = itemBg,
            borderCol = borderCol,
            onClick = onAddChecklist,
            tag = "sheet_add_checklist",
            modifier = Modifier.weight(1f)
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }
}

@Composable
private fun InsertBlockOptionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  bg: Color,
  borderCol: Color,
  onClick: () -> Unit,
  tag: String,
  modifier: Modifier = Modifier,
) {
  val colors = LocalBentoColors.current
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = bg,
    border = BorderStroke(1.dp, borderCol),
    modifier = modifier.testTag(tag)
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = CrimsonAccent,
        modifier = Modifier.size(18.dp)
      )
      Column {
        Text(
          text = title,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium,
          color = colors.textPrimary
        )
        Text(
          text = subtitle,
          fontSize = 10.5.sp,
          color = colors.textSecondary
        )
      }
    }
  }
}

@Composable
fun EditorMoreOptionsSheet(
  updatedAtMillis: Long,
  isTrashed: Boolean,
  isArchived: Boolean,
  isLocked: Boolean,
  readOnlyMode: Boolean,
  hasReminder: Boolean,
  appLockEnabled: Boolean,
  onDismiss: () -> Unit,
  onReminder: () -> Unit,
  onFindInNote: () -> Unit,
  onMakeCopy: () -> Unit,
  onSend: () -> Unit,
  onLabels: () -> Unit,
  onArchiveToggle: () -> Unit,
  onLockToggle: () -> Unit,
  onReadOnlyToggle: () -> Unit,
  onDelete: () -> Unit,
  onRestore: () -> Unit,
  onDeleteForever: () -> Unit,
  onHelpFeedback: () -> Unit,
) {
  val colors = LocalBentoColors.current
  val sheetBg = if (colors.isDark) Color(0xFF141414) else Color.White
  val borderCol = if (colors.isDark) Color(0xFF262626) else Color(0xFFE2E2E8)
  val dividerCol = if (colors.isDark) Color(0xFF242426) else Color(0xFFE6E6EC)
  val handleCol = if (colors.isDark) Color(0xFF3F3F46) else Color(0xFFD4D4DC)

  EditorSheetBackdrop(onDismiss = onDismiss) {
    Surface(
      shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
      color = sheetBg,
      border = BorderStroke(1.dp, borderCol),
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .testTag("editor_more_sheet")
    ) {
      Column(
        modifier = Modifier
          .padding(horizontal = 16.dp, vertical = 12.dp)
          .heightIn(max = 520.dp)
      ) {
        Box(
          modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .width(36.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(handleCol)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Edited ${formatRelativeDate(updatedAtMillis)}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textPrimary
          )
          Text(
            text = "OPTIONS",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            color = colors.textSecondary
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(dividerCol))
        Spacer(modifier = Modifier.height(6.dp))

        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          if (!isTrashed) {
            MoreOptionRow(
              icon = if (hasReminder) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone,
              label = "Reminder",
              iconTint = if (hasReminder) CrimsonAccent else colors.textSecondary,
              onClick = onReminder,
              tag = "more_reminder"
            )
            MoreOptionRow(
              icon = Icons.Filled.Search,
              label = "Find in note",
              onClick = onFindInNote,
              tag = "more_find"
            )
            MoreOptionRow(
              icon = Icons.Filled.ContentCopy,
              label = "Make a copy",
              onClick = onMakeCopy,
              tag = "more_copy"
            )
            MoreOptionRow(
              icon = Icons.Filled.Share,
              label = "Send",
              onClick = onSend,
              tag = "more_send"
            )
            MoreOptionRow(
              icon = Icons.AutoMirrored.Filled.Label,
              label = "Labels",
              onClick = onLabels,
              tag = "more_labels"
            )
            MoreOptionRow(
              icon = if (isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
              label = if (isArchived) "Unarchive" else "Archive",
              onClick = onArchiveToggle,
              tag = "more_archive"
            )
            if (appLockEnabled) {
              MoreOptionRow(
                icon = if (isLocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                label = if (isLocked) "Unlock note" else "Lock note with PIN",
                onClick = onLockToggle,
                tag = "more_lock"
              )
            }
            MoreOptionRow(
              icon = Icons.Filled.MenuBook,
              label = if (readOnlyMode) "Switch to Edit Mode" else "Reading Mode",
              onClick = onReadOnlyToggle,
              tag = "more_readonly"
            )
            MoreOptionRow(
              icon = Icons.Filled.DeleteOutline,
              label = "Delete",
              labelColor = CrimsonAccent,
              iconTint = CrimsonAccent,
              onClick = onDelete,
              tag = "more_delete"
            )
            MoreOptionRow(
              icon = Icons.AutoMirrored.Filled.HelpOutline,
              label = "Help & feedback",
              onClick = onHelpFeedback,
              tag = "more_help"
            )
          } else {
            MoreOptionRow(
              icon = Icons.Filled.RestoreFromTrash,
              label = "Restore note",
              onClick = onRestore,
              tag = "more_restore"
            )
            MoreOptionRow(
              icon = Icons.Filled.Search,
              label = "Find in note",
              onClick = onFindInNote,
              tag = "more_find"
            )
            MoreOptionRow(
              icon = Icons.Filled.Share,
              label = "Send",
              onClick = onSend,
              tag = "more_send"
            )
            MoreOptionRow(
              icon = Icons.Filled.DeleteForever,
              label = "Delete forever",
              labelColor = CrimsonAccent,
              iconTint = CrimsonAccent,
              onClick = onDeleteForever,
              tag = "more_delete_forever"
            )
            MoreOptionRow(
              icon = Icons.AutoMirrored.Filled.HelpOutline,
              label = "Help & feedback",
              onClick = onHelpFeedback,
              tag = "more_help"
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MoreOptionRow(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  tag: String,
  labelColor: Color = LocalBentoColors.current.textPrimary,
  iconTint: Color = LocalBentoColors.current.textSecondary,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = Color.Transparent,
    modifier = Modifier
      .fillMaxWidth()
      .testTag(tag)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = iconTint,
        modifier = Modifier.size(18.dp)
      )
      Text(
        text = label,
        fontSize = 13.5.sp,
        color = labelColor
      )
    }
  }
}

@Composable
fun EditorLabelsSheet(
  folders: List<FolderItem>,
  selectedFolder: String,
  onSelectFolder: (String) -> Unit,
  onCreateFolder: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = LocalBentoColors.current
  val sheetBg = if (colors.isDark) Color(0xFF141414) else Color.White
  val borderCol = if (colors.isDark) Color(0xFF262626) else Color(0xFFE2E2E8)
  val activeBg = if (colors.isDark) Color(0xFF1F1F1F) else Color(0xFFF0F0F5)
  val inputBg = if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFF4F4F6)
  val handleCol = if (colors.isDark) Color(0xFF3F3F46) else Color(0xFFD4D4DC)
  var newFolderName by remember { mutableStateOf("") }

  EditorSheetBackdrop(onDismiss = onDismiss) {
    Surface(
      shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
      color = sheetBg,
      border = BorderStroke(1.dp, borderCol),
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .imePadding()
        .testTag("editor_labels_sheet")
    ) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        Box(
          modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .width(36.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(handleCol)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "LABELS & CATEGORY",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 11.sp,
          letterSpacing = 1.sp,
          color = colors.textSecondary,
          modifier = Modifier.padding(horizontal = 6.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(
          modifier = Modifier
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          folders.forEach { folder ->
            val active = folder.name.equals(selectedFolder, ignoreCase = true)
            Surface(
              onClick = { onSelectFolder(folder.name) },
              shape = RoundedCornerShape(12.dp),
              color = if (active) activeBg else Color.Transparent,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("label_option_${folder.name}")
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = folder.name,
                  fontSize = 14.sp,
                  fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                  color = colors.textPrimary
                )
                if (active) {
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = CrimsonAccent,
                    modifier = Modifier.size(16.dp)
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = inputBg,
            border = BorderStroke(1.dp, borderCol),
            modifier = Modifier.weight(1f)
          ) {
            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
              if (newFolderName.isEmpty()) {
                Text("New label...", fontSize = 13.sp, color = colors.textSecondary)
              }
              BasicTextField(
                value = newFolderName,
                onValueChange = { if (it.length <= 28) newFolderName = it },
                singleLine = true,
                cursorBrush = SolidColor(CrimsonAccent),
                textStyle = TextStyle(
                  fontFamily = InterFontFamily,
                  fontSize = 13.sp,
                  color = colors.textPrimary
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("new_label_input")
              )
            }
          }

          Surface(
            onClick = {
              val clean = newFolderName.trim()
              if (clean.isNotEmpty()) {
                val existingMatch = folders.firstOrNull { it.name.equals(clean, ignoreCase = true) }
                if (existingMatch != null) {
                  onSelectFolder(existingMatch.name)
                } else {
                  onCreateFolder(clean)
                  onSelectFolder(clean)
                }
                newFolderName = ""
              }
            },
            shape = RoundedCornerShape(12.dp),
            color = CrimsonAccent,
            modifier = Modifier.testTag("create_label_button")
          ) {
            Text(
              text = "Add",
              fontSize = 12.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
fun EditorHelpModal(onDismiss: () -> Unit) {
  val colors = LocalBentoColors.current
  val modalBg = if (colors.isDark) Color(0xFF161616) else Color.White
  val borderCol = if (colors.isDark) Color(0xFF262626) else Color(0xFFE2E2E8)

  BackHandler { onDismiss() }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.75f))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onDismiss
      )
      .padding(20.dp),
    contentAlignment = Alignment.Center
  ) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = modalBg,
      border = BorderStroke(1.dp, borderCol),
      shadowElevation = 18.dp,
      modifier = Modifier
        .widthIn(max = 320.dp)
        .fillMaxWidth()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {}
        )
        .testTag("editor_help_modal")
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Markdown & Shortcuts",
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(32.dp)
              .testTag("help_close_button")
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close help",
              tint = colors.textSecondary,
              modifier = Modifier.size(16.dp)
            )
          }
        }

        val items = listOf(
          "**bold**" to "Bold text",
          "*italic*" to "Italic text",
          "# Heading" to "Section title",
          "- item" to "Bullet list",
          "`code`" to "Inline code",
          "> quote" to "Blockquote",
        )
        items.forEach { (syntax, desc) ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = syntax,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 12.sp,
              color = colors.textPrimary
            )
            Text(
              text = desc,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 12.sp,
              color = colors.textSecondary
            )
          }
        }
      }
    }
  }
}
