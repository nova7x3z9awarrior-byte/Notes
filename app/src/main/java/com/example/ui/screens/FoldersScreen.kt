package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DEFAULT_FOLDER_NAME
import com.example.ui.MyNotesUiState
import com.example.ui.NotesSectionFilter
import com.example.ui.components.HatchedProgressBar
import com.example.ui.components.dotMatrixBackground
import com.example.ui.components.stretchOverscroll
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBentoColors
import com.example.ui.theme.SignalOrange
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun FoldersScreen(
  uiState: MyNotesUiState,
  onOpenFolder: (String) -> Unit,
  onOpenSection: (NotesSectionFilter) -> Unit,
  onCreateFolder: (String) -> Unit,
  onRenameFolder: (String, String) -> Unit,
  onDeleteFolder: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalBentoColors.current
  var showCreateDialog by remember { mutableStateOf(false) }
  var renameTarget by remember { mutableStateOf<String?>(null) }
  var deleteTarget by remember { mutableStateOf<String?>(null) }

  val activeNotes = remember(uiState.allNotes) {
    uiState.allNotes.filter { !it.archived && !it.trashed }
  }
  val archivedCount = remember(uiState.allNotes) {
    uiState.allNotes.count { it.archived && !it.trashed }
  }
  val trashCount = remember(uiState.allNotes) {
    uiState.allNotes.count { it.trashed }
  }

  val folderRows = remember(uiState.folders) { uiState.folders.chunked(2) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(colors.background)
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .widthIn(max = 640.dp)
        .align(Alignment.TopCenter)
        .stretchOverscroll(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 180.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      item(key = "folders_header") {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "Organization",
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              color = colors.textSecondary
            )
            Text(
              text = buildAnnotatedString {
                append("My ")
                withStyle(SpanStyle(color = colors.textSecondary, fontWeight = FontWeight.Normal)) {
                  append("Folders")
                }
              },
              fontSize = 24.sp,
              fontWeight = FontWeight.SemiBold,
              color = colors.textPrimary,
              letterSpacing = (-0.5).sp
            )
          }

          Surface(
            onClick = { showCreateDialog = true },
            shape = CircleShape,
            color = if (colors.isDark) SignalOrange else Color(0xFF111111),
            modifier = Modifier.testTag("new_folder_button")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
              )
              Text(
                text = "Folder",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
              )
            }
          }
        }
      }

      // 2-column Bento Folder Grid
      itemsIndexed(
        items = folderRows,
        key = { _, row -> row.joinToString("_") { it.name } }
      ) { rowIndex, rowFolders ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .animateItem(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          rowFolders.forEachIndexed { colIndex, folder ->
            val isHero = rowIndex == 0 && colIndex == 0
            val noteCount = activeNotes.count { it.folder.equals(folder.name, ignoreCase = true) }
            FolderBentoCard(
              name = folder.name,
              count = noteCount,
              isHero = isHero,
              isDefaultGeneral = folder.name == DEFAULT_FOLDER_NAME,
              onClick = { onOpenFolder(folder.name) },
              onRename = { renameTarget = folder.name },
              onDelete = { deleteTarget = folder.name },
              modifier = Modifier.weight(1f)
            )
          }
          if (rowFolders.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }

      // Keep-style Archive & Trash quick cards
      item(key = "archive_trash_row") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Surface(
            onClick = { onOpenSection(NotesSectionFilter.ARCHIVED) },
            shape = RoundedCornerShape(22.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier
              .weight(1f)
              .testTag("open_archive_card")
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.subtleFill),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Filled.Archive,
                    contentDescription = "Archive",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(16.dp)
                  )
                }
                Column {
                  Text(
                    text = "Archive",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                  )
                  Text(
                    text = "$archivedCount notes",
                    fontSize = 11.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.textSecondary
                  )
                }
              }
            }
          }

          Surface(
            onClick = { onOpenSection(NotesSectionFilter.TRASH) },
            shape = RoundedCornerShape(22.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier
              .weight(1f)
              .testTag("open_trash_card")
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (colors.isDark) Color(0xFF391D18) else Color(0xFFFDE8E1)),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Trash",
                    tint = SignalOrange,
                    modifier = Modifier.size(16.dp)
                  )
                }
                Column {
                  Text(
                    text = "Trash",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                  )
                  Text(
                    text = "$trashCount notes",
                    fontSize = 11.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.textSecondary
                  )
                }
              }
            }
          }
        }
      }

      // Local Storage Card with Hatched-Orange Bar
      item(key = "storage_card") {
        val bytes = uiState.storageBytes
        val sizeLabel = if (bytes >= 1024L * 1024L) {
          "${(bytes / (1024f * 1024f) * 10).roundToInt() / 10f} MB"
        } else {
          "${max(1L, bytes / 1024L)} KB"
        }
        val pct = ((bytes.toFloat() / (10f * 1024f * 1024f)) * 100f).roundToInt().coerceIn(4, 95)

        Surface(
          shape = RoundedCornerShape(22.dp),
          color = colors.cardSurface,
          border = BorderStroke(1.dp, colors.borderSubtle),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = "Local encrypted vault",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
                  color = colors.textSecondary
                )
                Row(
                  verticalAlignment = Alignment.Bottom,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                  modifier = Modifier.padding(top = 2.dp)
                ) {
                  Text(
                    text = "$pct%",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                  )
                  Text(
                    text = "used",
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 2.dp)
                  )
                }
              }

              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(colors.subtleFill)
                  .padding(horizontal = 10.dp, vertical = 5.dp)
              ) {
                Text(
                  text = sizeLabel,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 12.sp,
                  color = colors.textPrimary
                )
              }
            }

            HatchedProgressBar(progress = pct / 100f)
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    FolderInputDialog(
      title = "New Folder",
      subtitle = "Organize notes into a custom category.",
      initialValue = "",
      confirmLabel = "Create",
      onDismiss = { showCreateDialog = false },
      onConfirm = { name ->
        showCreateDialog = false
        onCreateFolder(name)
      }
    )
  }

  renameTarget?.let { oldName ->
    FolderInputDialog(
      title = "Rename Folder",
      subtitle = "Update folder \"$oldName\".",
      initialValue = oldName,
      confirmLabel = "Rename",
      onDismiss = { renameTarget = null },
      onConfirm = { newName ->
        renameTarget = null
        onRenameFolder(oldName, newName)
      }
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete \"$target\"?") },
      text = { Text("Notes inside this folder will be safely moved to General.") },
      confirmButton = {
        TextButton(
          onClick = {
            deleteTarget = null
            onDeleteFolder(target)
          }
        ) {
          Text("Delete", color = SignalOrange, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) {
          Text("Cancel")
        }
      }
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderBentoCard(
  name: String,
  count: Int,
  isHero: Boolean,
  isDefaultGeneral: Boolean,
  onClick: () -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalBentoColors.current
  var menuExpanded by remember { mutableStateOf(false) }

  Surface(
    shape = RoundedCornerShape(if (isHero) 26.dp else 22.dp),
    color = if (isHero) colors.heroSurface else colors.cardSurface,
    border = if (isHero && !colors.isDark) null else BorderStroke(1.dp, colors.borderSubtle),
    shadowElevation = if (isHero) 8.dp else 2.dp,
    modifier = modifier
      .height(132.dp)
      .clip(RoundedCornerShape(if (isHero) 26.dp else 22.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = { if (!isDefaultGeneral) menuExpanded = true }
      )
      .testTag("folder_card_$name")
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .dotMatrixBackground(if (isHero) colors.dotMatrixDarkCard else colors.dotMatrix)
        .padding(15.dp),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (isHero) SignalOrange else colors.subtleFill),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Filled.Folder,
            contentDescription = name,
            tint = if (isHero) Color.White else colors.textPrimary,
            modifier = Modifier.size(16.dp)
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = count.toString(),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 12.sp,
            color = if (isHero) Color(0xFF9E9EA3) else colors.textSecondary
          )
          if (!isDefaultGeneral) {
            Box {
              IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(28.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.MoreVert,
                  contentDescription = "Folder options",
                  tint = if (isHero) Color(0xFFADADB2) else colors.textSecondary,
                  modifier = Modifier.size(16.dp)
                )
              }
              DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
              ) {
                DropdownMenuItem(
                  text = { Text("Rename") },
                  onClick = {
                    menuExpanded = false
                    onRename()
                  }
                )
                DropdownMenuItem(
                  text = { Text("Delete", color = SignalOrange) },
                  onClick = {
                    menuExpanded = false
                    onDelete()
                  }
                )
              }
            }
          }
        }
      }

      Column {
        Text(
          text = name,
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (isHero) Color.White else colors.textPrimary,
          maxLines = 1
        )
        Text(
          text = if (count == 1) "1 note" else "$count notes",
          fontSize = 11.sp,
          color = if (isHero) Color(0xFF9E9EA3) else colors.textSecondary
        )
      }
    }
  }
}

@Composable
private fun FolderInputDialog(
  title: String,
  subtitle: String,
  initialValue: String,
  confirmLabel: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var value by remember { mutableStateOf(initialValue) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(subtitle, fontSize = 12.sp)
        OutlinedTextField(
          value = value,
          onValueChange = { value = it },
          singleLine = true,
          placeholder = { Text("Folder name...") }
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = { if (value.isNotBlank()) onConfirm(value.trim()) },
        enabled = value.isNotBlank()
      ) {
        Text(confirmLabel, color = SignalOrange, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
