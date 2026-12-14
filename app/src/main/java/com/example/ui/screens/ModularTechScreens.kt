package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DEFAULT_FOLDER_NAME
import com.example.data.model.NoteColorTag
import com.example.data.model.NoteItem
import com.example.data.model.NoteMode
import com.example.data.repository.NotesRepository
import com.example.ui.MyNotesUiState
import com.example.ui.NotesSectionFilter
import com.example.ui.SearchTypeFilter
import com.example.ui.components.EditableProfileAvatar
import com.example.ui.components.HatchedProgressBar
import com.example.ui.components.ModularNoteCard
import com.example.ui.components.ModularSegmentedSwitch
import com.example.ui.components.dotMatrixBackground
import com.example.ui.components.stretchOverscroll
import com.example.ui.theme.DotGothic16FontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalModularColors
import com.example.ui.theme.SpaceMonoFontFamily
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ModularHomeScreen(
  uiState: MyNotesUiState,
  onToggleSearch: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSearchTypeChange: (SearchTypeFilter) -> Unit,
  onSearchColorChange: (NoteColorTag?) -> Unit,
  onTogglePinnedOnly: () -> Unit,
  onSelectFolder: (String) -> Unit,
  onEditProfilePhoto: () -> Unit,
  onBackToActiveNotes: () -> Unit,
  onEmptyTrash: () -> Unit,
  onNoteClick: (NoteItem) -> Unit,
  onNoteLongClick: (NoteItem) -> Unit,
  onTogglePinNote: (NoteItem) -> Unit,
  onClearSelection: () -> Unit,
  onBatchPin: (Boolean) -> Unit,
  onBatchColor: (NoteColorTag) -> Unit,
  onBatchMoveFolder: (String) -> Unit,
  onBatchArchive: (Boolean) -> Unit,
  onBatchTrash: () -> Unit,
  onBatchRestore: () -> Unit,
  onBatchDeleteForever: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val modColors = LocalModularColors.current

  val sectionNotes = remember(uiState.allNotes, uiState.sectionFilter) {
    when (uiState.sectionFilter) {
      NotesSectionFilter.ACTIVE -> uiState.allNotes.filter { !it.archived && !it.trashed }
      NotesSectionFilter.ARCHIVED -> uiState.allNotes.filter { it.archived && !it.trashed }
      NotesSectionFilter.TRASH -> uiState.allNotes.filter { it.trashed }
    }
  }

  val totalActiveCount = sectionNotes.size
  val pinnedActiveCount = sectionNotes.count { it.pinned }

  val filteredNotes = remember(
    sectionNotes,
    uiState.pinnedOnly,
    uiState.activeFolder,
    uiState.searchQuery,
    uiState.searchTypeFilter,
    uiState.searchColorFilter,
    uiState.preferences.appLockEnabled
  ) {
    sectionNotes.filter { note ->
      if (uiState.sectionFilter == NotesSectionFilter.ACTIVE && uiState.pinnedOnly && !note.pinned) {
        return@filter false
      }
      if (uiState.sectionFilter == NotesSectionFilter.ACTIVE &&
        uiState.activeFolder != "All" &&
        !note.folder.equals(uiState.activeFolder, ignoreCase = true)
      ) {
        return@filter false
      }
      when (uiState.searchTypeFilter) {
        SearchTypeFilter.ALL -> Unit
        SearchTypeFilter.PINNED -> if (!note.pinned) return@filter false
        SearchTypeFilter.LIST -> if (!note.hasChecklistContent()) return@filter false
        SearchTypeFilter.AUDIO -> if (!note.hasAudioContent()) return@filter false
        SearchTypeFilter.DRAWING -> if (!note.hasDrawingContent()) return@filter false
        SearchTypeFilter.IMAGE -> if (!note.hasImageContent()) return@filter false
      }
      if (uiState.searchColorFilter != null && note.colorTag != uiState.searchColorFilter) {
        return@filter false
      }
      NotesRepository.matchesSearch(note, uiState.searchQuery, uiState.preferences.appLockEnabled)
    }.sortedWith(
      compareByDescending<NoteItem> { it.pinned }.thenByDescending { it.updatedAtMillis }
    )
  }

  val haptics = LocalHapticFeedback.current
  val noteRows = remember(filteredNotes) { filteredNotes.chunked(2) }
  var showEmptyTrashConfirm by remember { mutableStateOf(false) }
  var showBatchDeleteConfirm by remember { mutableStateOf(false) }
  var showQuickFolderMenu by remember { mutableStateOf(false) }
  var showBatchColorMenu by remember { mutableStateOf(false) }
  var showBatchFolderMenu by remember { mutableStateOf(false) }

  LaunchedEffect(uiState.selectedNoteIds.isEmpty()) {
    if (uiState.selectedNoteIds.isEmpty()) {
      showBatchColorMenu = false
      showBatchFolderMenu = false
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(modColors.background)
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .widthIn(max = 640.dp)
        .align(Alignment.TopCenter)
        .stretchOverscroll(),
      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 180.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // 1. Header (App Logo / Photo + My Notes + Search button)
      item(key = "modular_header") {
        if (uiState.sectionFilter != NotesSectionFilter.ACTIVE) {
          ModularSectionSubHeader(
            section = uiState.sectionFilter,
            count = totalActiveCount,
            onBack = onBackToActiveNotes,
            onEmptyTrash = { showEmptyTrashConfirm = true }
          )
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              EditableProfileAvatar(
                profileImagePath = uiState.preferences.profileImagePath,
                size = 38.dp,
                shape = CircleShape,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onEditProfilePhoto()
                },
                defaultBackground = Color.Transparent,
                defaultBorder = modColors.borderStrong,
                badgeBackground = modColors.accentRed,
                showEditBadge = false,
                defaultContent = {
                  Image(
                    painter = painterResource(id = R.drawable.ic_launcher_logo_fg),
                    contentDescription = "My Notes logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                  )
                }
              )
              Text(
                text = "My Notes",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = modColors.textPrimary,
                letterSpacing = (-0.4).sp
              )
            }

            Surface(
              onClick = onToggleSearch,
              shape = CircleShape,
              color = if (uiState.searchVisible) modColors.pillActiveBg else modColors.card,
              border = if (uiState.searchVisible) null else BorderStroke(1.dp, modColors.borderSubtle),
              modifier = Modifier
                .size(44.dp)
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("header_search_button")
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Search,
                  contentDescription = "Toggle search",
                  tint = if (uiState.searchVisible) modColors.pillActiveText else modColors.textPrimary,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }
      }

      // 2. Expandable Search Pill + Filter Chips
      item(key = "modular_search") {
        AnimatedVisibility(
          visible = uiState.searchVisible,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut()
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
              shape = CircleShape,
              color = modColors.card,
              border = BorderStroke(1.dp, modColors.borderStrong),
              modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
            ) {
              Row(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Search,
                  contentDescription = null,
                  tint = modColors.textMuted,
                  modifier = Modifier.size(16.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                  if (uiState.searchQuery.isEmpty()) {
                    Text(
                      text = "Search titles, text, lists, folders...",
                      color = modColors.textMuted,
                      fontSize = 14.sp
                    )
                  }
                  BasicTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(modColors.accentRed),
                    textStyle = TextStyle(
                      fontFamily = InterFontFamily,
                      fontSize = 14.sp,
                      color = modColors.textPrimary
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("search_input")
                  )
                }
                if (uiState.searchQuery.isNotEmpty()) {
                  Box(
                    modifier = Modifier
                      .size(22.dp)
                      .clip(CircleShape)
                      .background(modColors.pillBg)
                      .clickable { onSearchQueryChange("") }
                      .testTag("clear_search_button"),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "Clear search",
                      tint = modColors.textSecondary,
                      modifier = Modifier.size(13.dp)
                    )
                  }
                }
              }
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              SearchTypeFilter.entries.forEach { filter ->
                val active = uiState.searchTypeFilter == filter
                Surface(
                  onClick = { onSearchTypeChange(filter) },
                  shape = CircleShape,
                  color = if (active) modColors.pillActiveBg else modColors.card,
                  border = BorderStroke(1.dp, if (active) Color.Transparent else modColors.borderSubtle),
                ) {
                  Text(
                    text = filter.label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) modColors.pillActiveText else modColors.textSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                  )
                }
              }

              NoteColorTag.entries.filter { it != NoteColorTag.DEFAULT }.forEach { colorTag ->
                val active = uiState.searchColorFilter == colorTag
                Box(
                  modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(colorTag.dotColor())
                    .border(
                      width = if (active) 2.5.dp else 1.dp,
                      color = if (active) modColors.textPrimary else Color.Transparent,
                      shape = CircleShape
                    )
                    .clickable { onSearchColorChange(colorTag) }
                )
              }
            }
          }
        }
      }

      // 3. Overview Section (Total Notes + Quick Folder, Pinned Notes + Pinned Only OFF/ON, Folder Pills)
      if (uiState.sectionFilter == NotesSectionFilter.ACTIVE) {
        item(key = "modular_overview_summary") {
          Surface(
            shape = RoundedCornerShape(26.dp),
            color = modColors.card,
            border = BorderStroke(1.dp, modColors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .dotMatrixBackground(modColors.dotPattern, spacingDp = 12.dp, radiusDp = 0.45.dp)
                .padding(18.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "TOTAL NOTES",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  letterSpacing = 0.9.sp,
                  color = modColors.textSecondary
                )
                Row(
                  verticalAlignment = Alignment.Bottom,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Text(
                    text = totalActiveCount.toString(),
                    fontFamily = DotGothic16FontFamily,
                    fontSize = 40.sp,
                    lineHeight = 40.sp,
                    color = modColors.textPrimary
                  )
                  Text(
                    text = if (uiState.activeFolder == "All" && !uiState.pinnedOnly && uiState.searchQuery.isBlank()) {
                      "all folders"
                    } else {
                      "${filteredNotes.size} shown"
                    },
                    fontSize = 12.sp,
                    color = modColors.textMuted,
                    modifier = Modifier.padding(bottom = 5.dp)
                  )
                }
              }

              Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = "QUICK FOLDER",
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold,
                  letterSpacing = 0.8.sp,
                  color = modColors.textMuted
                )
                Box {
                  Surface(
                    onClick = { showQuickFolderMenu = true },
                    shape = CircleShape,
                    color = modColors.cardElevated,
                    border = BorderStroke(1.dp, modColors.borderStrong),
                    modifier = Modifier.testTag("hero_folder_cycle_button")
                  ) {
                    Row(
                      modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Text(
                        text = if (uiState.activeFolder == "All") "All Folders" else uiState.activeFolder,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = modColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Quick folder selector",
                        tint = modColors.textSecondary,
                        modifier = Modifier.size(16.dp)
                      )
                    }
                  }

                  DropdownMenu(
                    expanded = showQuickFolderMenu,
                    onDismissRequest = { showQuickFolderMenu = false }
                  ) {
                    (listOf("All") + uiState.folders.map { it.name }).forEach { folderName ->
                      DropdownMenuItem(
                        text = { Text(if (folderName == "All") "All Folders" else folderName) },
                        onClick = {
                          showQuickFolderMenu = false
                          onSelectFolder(folderName)
                        }
                      )
                    }
                  }
                }
              }
            }
          }
        }

        item(key = "modular_overview_row") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = modColors.card,
              border = BorderStroke(1.dp, modColors.borderSubtle),
              modifier = Modifier
                .weight(1f)
                .height(92.dp)
            ) {
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Pinned Notes",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = modColors.textSecondary
                  )
                  Box(
                    modifier = Modifier
                      .size(8.dp)
                      .clip(CircleShape)
                      .background(modColors.accentRed)
                  )
                }
                Text(
                  text = pinnedActiveCount.toString(),
                  fontFamily = DotGothic16FontFamily,
                  fontSize = 28.sp,
                  lineHeight = 30.sp,
                  color = modColors.textPrimary
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(24.dp),
              color = modColors.card,
              border = BorderStroke(1.dp, modColors.borderSubtle),
              modifier = Modifier
                .weight(1f)
                .height(92.dp)
                .testTag("pinned_only_card")
            ) {
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Pinned Only",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = modColors.textSecondary
                  )
                  Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = null,
                    tint = modColors.textMuted,
                    modifier = Modifier.size(14.dp)
                  )
                }
                ModularSegmentedSwitch(
                  checked = uiState.pinnedOnly,
                  onToggle = onTogglePinnedOnly,
                  modifier = Modifier.testTag("pinned_only_toggle")
                )
              }
            }
          }
        }

        item(key = "modular_folder_pills") {
          val folderNames = remember(uiState.folders) {
            listOf("All") + uiState.folders.map { it.name }
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            folderNames.forEach { folderName ->
              val active = uiState.activeFolder.equals(folderName, ignoreCase = true)
              Surface(
                onClick = { onSelectFolder(folderName) },
                shape = CircleShape,
                color = if (active) modColors.pillActiveBg else modColors.card,
                border = if (active) null else BorderStroke(1.dp, modColors.borderSubtle),
                modifier = Modifier.testTag("folder_pill_$folderName")
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  if (active) {
                    Box(
                      modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(modColors.accentRed)
                    )
                  }
                  Text(
                    text = folderName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) modColors.pillActiveText else modColors.textSecondary
                  )
                }
              }
            }
          }
        }
      }

      // 4. 2-Column Notes Grid or Empty State
      if (noteRows.isEmpty()) {
        item(key = "modular_empty") {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = modColors.card,
            border = BorderStroke(1.dp, modColors.borderStrong),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(34.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = when {
                  uiState.searchQuery.isNotBlank() -> "No matching notes"
                  uiState.sectionFilter == NotesSectionFilter.ARCHIVED -> "Archive is empty"
                  uiState.sectionFilter == NotesSectionFilter.TRASH -> "Trash is empty"
                  else -> "No notes found"
                },
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = modColors.textPrimary
              )
              Text(
                text = "Tap the red + button below to create a note.",
                fontSize = 12.5.sp,
                color = modColors.textSecondary
              )
            }
          }
        }
      } else {
        items(
          items = noteRows,
          key = { row -> row.joinToString("_") { it.id } }
        ) { rowNotes ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .animateItem(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            rowNotes.forEach { note ->
              ModularNoteCard(
                note = note,
                cardSize = uiState.preferences.noteCardSize,
                showWordCount = uiState.preferences.showWordCount,
                isSelected = note.id in uiState.selectedNoteIds,
                searchQuery = uiState.searchQuery,
                onClick = { onNoteClick(note) },
                onLongClick = { onNoteLongClick(note) },
                onTogglePin = { onTogglePinNote(note) },
                modifier = Modifier.weight(1f)
              )
            }
            if (rowNotes.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    }

    // Floating Sticky Selection Action Bar (stays pinned at top while scrolling)
    AnimatedVisibility(
      visible = uiState.selectedNoteIds.isNotEmpty(),
      enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
      exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .statusBarsPadding()
        .widthIn(max = 640.dp)
        .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
      ModularSelectionActionBar(
        selectedCount = uiState.selectedNoteIds.size,
        sectionFilter = uiState.sectionFilter,
        folders = uiState.folders.map { it.name },
        showColorMenu = showBatchColorMenu,
        showFolderMenu = showBatchFolderMenu,
        onToggleColorMenu = { showBatchColorMenu = it },
        onToggleFolderMenu = { showBatchFolderMenu = it },
        onClear = onClearSelection,
        onPin = { onBatchPin(true) },
        onSelectColor = {
          showBatchColorMenu = false
          onBatchColor(it)
        },
        onSelectFolder = {
          showBatchFolderMenu = false
          onBatchMoveFolder(it)
        },
        onArchive = { onBatchArchive(uiState.sectionFilter != NotesSectionFilter.ARCHIVED) },
        onTrash = onBatchTrash,
        onRestore = onBatchRestore,
        onDeleteForever = { showBatchDeleteConfirm = true },
      )
    }
  }

  if (showEmptyTrashConfirm) {
    AlertDialog(
      onDismissRequest = { showEmptyTrashConfirm = false },
      title = { Text("Empty Trash?") },
      text = { Text("All deleted notes in Trash will be permanently removed from your device.") },
      confirmButton = {
        TextButton(
          onClick = {
            showEmptyTrashConfirm = false
            onEmptyTrash()
          }
        ) {
          Text("Empty Trash", color = modColors.accentRed, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showEmptyTrashConfirm = false }) { Text("Cancel") }
      }
    )
  }

  if (showBatchDeleteConfirm) {
    val selectedCount = uiState.selectedNoteIds.size
    AlertDialog(
      onDismissRequest = { showBatchDeleteConfirm = false },
      title = { Text("Delete Permanently?") },
      text = {
        Text(
          "Delete $selectedCount selected ${if (selectedCount == 1) "note" else "notes"} permanently? This cannot be undone."
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showBatchDeleteConfirm = false
            onBatchDeleteForever()
          }
        ) {
          Text("Delete Forever", color = modColors.accentRed, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showBatchDeleteConfirm = false }) { Text("Cancel") }
      }
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ModularFoldersScreen(
  uiState: MyNotesUiState,
  onOpenFolder: (String) -> Unit,
  onOpenSection: (NotesSectionFilter) -> Unit,
  onCreateFolder: (String) -> Unit,
  onRenameFolder: (String, String) -> Unit,
  onDeleteFolder: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val modColors = LocalModularColors.current
  var newFolderName by remember { mutableStateOf("") }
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

  val folderEntries = remember(uiState.folders, activeNotes) {
    listOf(Pair("All Notes", activeNotes.size) to true) + uiState.folders.map { folder ->
      val count = activeNotes.count { it.folder.equals(folder.name, ignoreCase = true) }
      Pair(folder.name, count) to false
    }
  }
  val folderRows = remember(folderEntries) { folderEntries.chunked(2) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(modColors.background)
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .widthIn(max = 640.dp)
        .align(Alignment.TopCenter)
        .stretchOverscroll(),
      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 180.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item(key = "modular_folders_header") {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .shadow(8.dp, CircleShape, ambientColor = modColors.accentRed, spotColor = modColors.accentRed)
              .clip(CircleShape)
              .background(modColors.accentRed)
          )
          Text(
            text = "Folders",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = modColors.textPrimary
          )
        }
      }

      // Inline New Folder Creation Card
      item(key = "new_folder_bar") {
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = modColors.card,
          border = BorderStroke(1.dp, modColors.borderSubtle),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Surface(
              shape = CircleShape,
              color = modColors.cardElevated,
              border = BorderStroke(1.dp, modColors.borderStrong),
              modifier = Modifier
                .weight(1f)
                .height(40.dp)
            ) {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
              ) {
                if (newFolderName.isEmpty()) {
                  Text(
                    text = "New folder name...",
                    color = modColors.textMuted,
                    fontSize = 13.5.sp
                  )
                }
                BasicTextField(
                  value = newFolderName,
                  onValueChange = { if (it.length <= 22) newFolderName = it },
                  singleLine = true,
                  cursorBrush = SolidColor(modColors.accentRed),
                  textStyle = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    color = modColors.textPrimary
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_folder_input")
                )
              }
            }

            Surface(
              onClick = {
                val trimmed = newFolderName.trim()
                if (trimmed.isNotEmpty()) {
                  onCreateFolder(trimmed)
                  newFolderName = ""
                }
              },
              shape = CircleShape,
              color = modColors.accentRed,
              modifier = Modifier
                .height(40.dp)
                .testTag("new_folder_button")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.CreateNewFolder,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = "Add",
                  color = Color.White,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }
      }

      // 2-Column Folder Grid
      items(
        items = folderRows,
        key = { row -> row.joinToString("_") { it.first.first } }
      ) { rowItems ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .animateItem(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          rowItems.forEach { (pair, isAllCard) ->
            val (name, count) = pair
            var menuExpanded by remember { mutableStateOf(false) }
            val isProtected = isAllCard || name == DEFAULT_FOLDER_NAME
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = modColors.card,
              border = BorderStroke(1.dp, modColors.borderSubtle),
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .combinedClickable(
                  onClick = { onOpenFolder(if (isAllCard) "All" else name) },
                  onLongClick = { if (!isProtected) menuExpanded = true }
                )
                .testTag("folder_card_$name")
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Box(
                    modifier = Modifier
                      .size(38.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(modColors.cardElevated)
                      .border(1.dp, modColors.borderSubtle, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = if (isAllCard) Icons.Filled.Layers else Icons.Filled.Folder,
                      contentDescription = name,
                      tint = if (isAllCard) modColors.accentRed else modColors.textPrimary,
                      modifier = Modifier.size(18.dp)
                    )
                  }

                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = count.toString(),
                      fontFamily = DotGothic16FontFamily,
                      fontSize = 22.sp,
                      color = modColors.textPrimary
                    )
                    if (!isProtected) {
                      Box {
                        IconButton(
                          onClick = { menuExpanded = true },
                          modifier = Modifier.size(28.dp)
                        ) {
                          Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Folder options",
                            tint = modColors.textSecondary,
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
                              renameTarget = name
                            }
                          )
                          DropdownMenuItem(
                            text = { Text("Delete", color = modColors.accentRed) },
                            onClick = {
                              menuExpanded = false
                              deleteTarget = name
                            }
                          )
                        }
                      }
                    }
                  }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = modColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = if (count == 1) "1 note" else "$count notes",
                    fontSize = 11.sp,
                    color = modColors.textSecondary
                  )
                }
              }
            }
          }
          if (rowItems.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }

      // Archive & Trash Cards
      item(key = "modular_archive_trash") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Surface(
            onClick = { onOpenSection(NotesSectionFilter.ARCHIVED) },
            shape = RoundedCornerShape(24.dp),
            color = modColors.card,
            border = BorderStroke(1.dp, modColors.borderSubtle),
            modifier = Modifier
              .weight(1f)
              .testTag("open_archive_card")
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(modColors.cardElevated),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Filled.Archive,
                  contentDescription = "Archive",
                  tint = modColors.textPrimary,
                  modifier = Modifier.size(17.dp)
                )
              }
              Column {
                Text("Archive", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = modColors.textPrimary)
                Text(
                  text = "$archivedCount notes",
                  fontFamily = SpaceMonoFontFamily,
                  fontSize = 11.sp,
                  color = modColors.textSecondary
                )
              }
            }
          }

          Surface(
            onClick = { onOpenSection(NotesSectionFilter.TRASH) },
            shape = RoundedCornerShape(24.dp),
            color = modColors.card,
            border = BorderStroke(1.dp, modColors.borderSubtle),
            modifier = Modifier
              .weight(1f)
              .testTag("open_trash_card")
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(modColors.accentRedSoft),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Filled.DeleteOutline,
                  contentDescription = "Trash",
                  tint = modColors.accentRed,
                  modifier = Modifier.size(17.dp)
                )
              }
              Column {
                Text("Trash", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = modColors.textPrimary)
                Text(
                  text = "$trashCount notes",
                  fontFamily = SpaceMonoFontFamily,
                  fontSize = 11.sp,
                  color = modColors.textSecondary
                )
              }
            }
          }
        }
      }

      // Vault Storage Card
      item(key = "modular_storage") {
        val bytes = uiState.storageBytes
        val sizeLabel = if (bytes >= 1024L * 1024L) {
          "${(bytes / (1024f * 1024f) * 10).roundToInt() / 10f} MB"
        } else {
          "${max(1L, bytes / 1024L)} KB"
        }
        val pct = ((bytes.toFloat() / (10f * 1024f * 1024f)) * 100f).roundToInt().coerceIn(4, 95)

        Surface(
          shape = RoundedCornerShape(24.dp),
          color = modColors.card,
          border = BorderStroke(1.dp, modColors.borderSubtle),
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
                Text("Local encrypted vault", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = modColors.textSecondary)
                Text(
                  text = "$pct% used",
                  fontFamily = DotGothic16FontFamily,
                  fontSize = 22.sp,
                  color = modColors.textPrimary
                )
              }
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(modColors.pillBg)
                  .padding(horizontal = 10.dp, vertical = 5.dp)
              ) {
                Text(
                  text = sizeLabel,
                  fontFamily = SpaceMonoFontFamily,
                  fontSize = 12.sp,
                  color = modColors.textPrimary
                )
              }
            }
            HatchedProgressBar(progress = pct / 100f)
          }
        }
      }
    }
  }

  renameTarget?.let { oldName ->
    var value by remember(oldName) { mutableStateOf(oldName) }
    AlertDialog(
      onDismissRequest = { renameTarget = null },
      title = { Text("Rename Folder") },
      text = {
        OutlinedTextField(
          value = value,
          onValueChange = { value = it },
          singleLine = true,
          placeholder = { Text("Folder name...") }
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            if (value.isNotBlank()) {
              onRenameFolder(oldName, value.trim())
              renameTarget = null
            }
          }
        ) {
          Text("Rename", color = modColors.accentRed, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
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
            onDeleteFolder(target)
            deleteTarget = null
          }
        ) {
          Text("Delete", color = modColors.accentRed, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun ModularSectionSubHeader(
  section: NotesSectionFilter,
  count: Int,
  onBack: () -> Unit,
  onEmptyTrash: () -> Unit,
) {
  val modColors = LocalModularColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Surface(
        onClick = onBack,
        shape = CircleShape,
        color = modColors.card,
        border = BorderStroke(1.dp, modColors.borderSubtle),
        modifier = Modifier.size(42.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back to Notes",
            tint = modColors.textPrimary,
            modifier = Modifier.size(18.dp)
          )
        }
      }
      Column {
        Text(
          text = if (section == NotesSectionFilter.ARCHIVED) "Archive" else "Trash",
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          color = modColors.textPrimary
        )
        Text(
          text = "$count ${if (count == 1) "item" else "items"}",
          fontFamily = SpaceMonoFontFamily,
          fontSize = 11.sp,
          color = modColors.textSecondary
        )
      }
    }

    if (section == NotesSectionFilter.TRASH && count > 0) {
      Surface(
        onClick = onEmptyTrash,
        shape = CircleShape,
        color = modColors.accentRedSoft,
        border = BorderStroke(1.dp, modColors.accentRed)
      ) {
        Text(
          text = "Empty Trash",
          color = modColors.accentRed,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
      }
    }
  }
}

@Composable
private fun ModularSelectionActionBar(
  selectedCount: Int,
  sectionFilter: NotesSectionFilter,
  folders: List<String>,
  showColorMenu: Boolean,
  showFolderMenu: Boolean,
  onToggleColorMenu: (Boolean) -> Unit,
  onToggleFolderMenu: (Boolean) -> Unit,
  onClear: () -> Unit,
  onPin: () -> Unit,
  onSelectColor: (NoteColorTag) -> Unit,
  onSelectFolder: (String) -> Unit,
  onArchive: () -> Unit,
  onTrash: () -> Unit,
  onRestore: () -> Unit,
  onDeleteForever: () -> Unit,
) {
  val modColors = LocalModularColors.current
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = modColors.card,
    border = BorderStroke(1.5.dp, modColors.accentRed),
    shadowElevation = 14.dp,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("selection_action_bar")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onClear,
          modifier = Modifier.testTag("selection_clear_button")
        ) {
          Icon(Icons.Filled.Close, contentDescription = "Clear selection", tint = modColors.textPrimary)
        }
        Text(
          text = "$selectedCount",
          fontFamily = DotGothic16FontFamily,
          color = modColors.textPrimary,
          fontSize = 18.sp
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (sectionFilter == NotesSectionFilter.TRASH) {
          IconButton(onClick = onRestore) {
            Icon(Icons.Filled.RestoreFromTrash, contentDescription = "Restore", tint = modColors.textPrimary)
          }
          IconButton(
            onClick = onDeleteForever,
            modifier = Modifier.testTag("selection_delete_button")
          ) {
            Icon(Icons.Filled.DeleteForever, contentDescription = "Delete forever", tint = modColors.accentRed)
          }
        } else {
          IconButton(onClick = onPin) {
            Icon(Icons.Filled.PushPin, contentDescription = "Pin selected", tint = modColors.textPrimary)
          }

          Box {
            IconButton(onClick = { onToggleColorMenu(true) }) {
              Icon(Icons.Filled.Palette, contentDescription = "Note color", tint = modColors.textPrimary)
            }
            DropdownMenu(
              expanded = showColorMenu,
              onDismissRequest = { onToggleColorMenu(false) }
            ) {
              NoteColorTag.entries.forEach { tag ->
                DropdownMenuItem(
                  text = { Text(tag.label) },
                  leadingIcon = {
                    Box(
                      modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(tag.dotColor())
                    )
                  },
                  onClick = { onSelectColor(tag) }
                )
              }
            }
          }

          Box {
            IconButton(onClick = { onToggleFolderMenu(true) }) {
              Icon(Icons.Filled.DriveFileMove, contentDescription = "Move folder", tint = modColors.textPrimary)
            }
            DropdownMenu(
              expanded = showFolderMenu,
              onDismissRequest = { onToggleFolderMenu(false) }
            ) {
              folders.forEach { folder ->
                DropdownMenuItem(
                  text = { Text(folder) },
                  onClick = { onSelectFolder(folder) }
                )
              }
            }
          }

          IconButton(onClick = onArchive) {
            Icon(
              imageVector = if (sectionFilter == NotesSectionFilter.ARCHIVED) {
                Icons.Filled.Unarchive
              } else {
                Icons.Filled.Archive
              },
              contentDescription = "Archive",
              tint = modColors.textPrimary
            )
          }
          IconButton(
            onClick = onTrash,
            modifier = Modifier.testTag("selection_delete_button")
          ) {
            Icon(Icons.Filled.Delete, contentDescription = "Move to trash", tint = modColors.accentRed)
          }
        }
      }
    }
  }
}
