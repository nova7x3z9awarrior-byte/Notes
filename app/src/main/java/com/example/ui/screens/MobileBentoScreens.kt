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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.components.MobileBentoNoteCard
import com.example.ui.components.MobileBentoToggleSwitch
import com.example.ui.components.mobileBentoFolderColors
import com.example.ui.components.stretchOverscroll
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMobileBentoColors
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.VioletSoft

@Composable
fun MobileBentoHomeScreen(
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
  val mbColors = LocalMobileBentoColors.current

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
      .background(mbColors.bgApp)
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .widthIn(max = 640.dp)
        .align(Alignment.TopCenter)
        .stretchOverscroll(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 180.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // 1. Header (App Logo / Profile Photo + "My Notes" + Search icon)
      item(key = "mb_header") {
        if (uiState.sectionFilter != NotesSectionFilter.ACTIVE) {
          MobileBentoSectionSubHeader(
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
                shape = RoundedCornerShape(14.dp),
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onEditProfilePhoto()
                },
                defaultBackground = Color.Transparent,
                defaultBorder = mbColors.borderSubtle,
                badgeBackground = VioletPrimary,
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

              Column {
                Text(
                  text = "My Notes",
                  fontSize = 18.sp,
                  fontWeight = FontWeight.Bold,
                  color = mbColors.textPrimary,
                  letterSpacing = (-0.3).sp
                )
                val subtitleText = if (
                  uiState.activeFolder == "All" &&
                  !uiState.pinnedOnly &&
                  uiState.searchQuery.isBlank()
                ) {
                  "All notes synced"
                } else {
                  "${filteredNotes.size} shown"
                }
                Text(
                  text = subtitleText,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium,
                  color = mbColors.textMuted
                )
              }
            }

            Box(
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleSearch)
                .testTag("header_search_button"),
              contentAlignment = Alignment.Center
            ) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(if (uiState.searchVisible) VioletPrimary else mbColors.bgCard)
                  .border(
                    width = 1.dp,
                    color = if (uiState.searchVisible) VioletSoft else mbColors.borderSubtle,
                    shape = CircleShape
                  ),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Filled.Search,
                  contentDescription = "Toggle search",
                  tint = if (uiState.searchVisible) Color.White else mbColors.textPrimary,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }
        }
      }

      // 2. Expandable Search Bar + Filter Chips
      item(key = "mb_search") {
        AnimatedVisibility(
          visible = uiState.searchVisible,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut()
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = mbColors.bgCard,
              border = BorderStroke(1.dp, mbColors.borderSubtle),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Search,
                  contentDescription = null,
                  tint = mbColors.textMuted,
                  modifier = Modifier.size(16.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                  if (uiState.searchQuery.isEmpty()) {
                    Text(
                      text = "Search titles, text, folders...",
                      color = mbColors.textMuted,
                      fontSize = 14.sp
                    )
                  }
                  BasicTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(VioletPrimary),
                    textStyle = TextStyle(
                      fontFamily = InterFontFamily,
                      fontSize = 14.sp,
                      color = mbColors.textPrimary
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("search_input")
                  )
                }
                if (uiState.searchQuery.isNotEmpty()) {
                  Box(
                    modifier = Modifier
                      .clip(CircleShape)
                      .background(mbColors.bgElevated)
                      .clickable { onSearchQueryChange("") }
                      .padding(horizontal = 7.dp, vertical = 4.dp)
                      .testTag("clear_search_button"),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "Clear search",
                      tint = mbColors.textSecondary,
                      modifier = Modifier.size(14.dp)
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
                  color = if (active) VioletPrimary else mbColors.bgCard,
                  border = BorderStroke(1.dp, if (active) VioletSoft else mbColors.borderSubtle),
                ) {
                  Text(
                    text = filter.label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) Color.White else mbColors.textSecondary,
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
                      color = if (active) mbColors.textPrimary else Color.Transparent,
                      shape = CircleShape
                    )
                    .clickable { onSearchColorChange(colorTag) }
                )
              }
            }
          }
        }
      }

      // 3. Violet Gradient Hero Bento Card + Pinned / Filter Row + Folder Pills
      if (uiState.sectionFilter == NotesSectionFilter.ACTIVE) {
        item(key = "mb_hero_card") {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(24.dp))
              .background(
                Brush.linearGradient(listOf(VioletDeep, VioletSoft, VioletPrimary))
              )
              .border(1.dp, mbColors.heroBorder, RoundedCornerShape(24.dp))
              .padding(16.dp)
          ) {
            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
              ) {
                Column {
                  Text(
                    text = "OVERVIEW",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.9.sp,
                    color = Color(0xFFE9D5FF)
                  )
                  Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                  ) {
                    Text(
                      text = totalActiveCount.toString(),
                      fontSize = 30.sp,
                      fontWeight = FontWeight.ExtraBold,
                      lineHeight = 32.sp,
                      color = Color.White
                    )
                    Text(
                      text = "Total Notes",
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Medium,
                      color = Color(0xFFEDE9FE),
                      modifier = Modifier.padding(bottom = 3.dp)
                    )
                  }
                }

                Box {
                  Surface(
                    onClick = { showQuickFolderMenu = true },
                    shape = CircleShape,
                    color = mbColors.heroPillBg,
                    border = BorderStroke(1.dp, mbColors.heroBorder),
                    modifier = Modifier.testTag("hero_folder_cycle_button")
                  ) {
                    Row(
                      modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                      Text(
                        text = uiState.activeFolder,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Quick folder selector",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                      )
                    }
                  }

                  DropdownMenu(
                    expanded = showQuickFolderMenu,
                    onDismissRequest = { showQuickFolderMenu = false }
                  ) {
                    (listOf("All") + uiState.folders.map { it.name }).forEach { folderName ->
                      DropdownMenuItem(
                        text = { Text(folderName) },
                        onClick = {
                          showQuickFolderMenu = false
                          onSelectFolder(folderName)
                        }
                      )
                    }
                  }
                }
              }

              Spacer(modifier = Modifier.height(14.dp))
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(1.dp)
                  .background(mbColors.heroDivider)
              )
              Spacer(modifier = Modifier.height(12.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = if (uiState.activeFolder == "All") {
                    "Showing all folders"
                  } else {
                    "Filtered by ${uiState.activeFolder}"
                  },
                  fontSize = 11.sp,
                  color = Color(0xFFEDE9FE)
                )

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .size(6.dp)
                      .clip(CircleShape)
                      .background(mbColors.heroLime)
                  )
                  Text(
                    text = "Ready",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = mbColors.heroLime
                  )
                }
              }
            }
          }
        }

        // Two-Column Row: Pinned Counter & Pinned Only Toggle
        item(key = "mb_pinned_row") {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Surface(
              shape = RoundedCornerShape(22.dp),
              color = mbColors.bgCard,
              border = BorderStroke(1.dp, mbColors.borderSubtle),
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .heightIn(min = 90.dp)
            ) {
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "PINNED",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = mbColors.textMuted
                  )
                  Box(
                    modifier = Modifier
                      .size(24.dp)
                      .clip(CircleShape)
                      .background(mbColors.roseSoftBg),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Filled.PushPin,
                      contentDescription = null,
                      tint = mbColors.roseText,
                      modifier = Modifier.size(13.dp)
                    )
                  }
                }
                Row(
                  verticalAlignment = Alignment.Bottom,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Text(
                    text = pinnedActiveCount.toString(),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 26.sp,
                    color = mbColors.textPrimary
                  )
                  Text(
                    text = "notes",
                    fontSize = 12.sp,
                    color = mbColors.textMuted,
                    modifier = Modifier.padding(bottom = 2.dp)
                  )
                }
              }
            }

            Surface(
              shape = RoundedCornerShape(22.dp),
              color = mbColors.bgCard,
              border = BorderStroke(1.dp, mbColors.borderSubtle),
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .heightIn(min = 90.dp)
                .clickable(onClick = onTogglePinnedOnly)
                .testTag("pinned_only_card")
            ) {
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "FILTER",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = mbColors.textMuted
                  )
                  Text(
                    text = if (uiState.pinnedOnly) "Active" else "Off",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (uiState.pinnedOnly) mbColors.emeraldText else mbColors.textMuted
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Pinned Only",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = mbColors.textPrimary
                  )
                  MobileBentoToggleSwitch(
                    checked = uiState.pinnedOnly,
                    onCheckedChange = onTogglePinnedOnly,
                    contentDescription = "Filter pinned notes only",
                    activeTrackColor = EmeraldAccent,
                    modifier = Modifier.testTag("pinned_only_toggle")
                  )
                }
              }
            }
          }
        }

        // Horizontal Scrollable Folder Filter Pills
        item(key = "mb_folder_pills") {
          val folderNames = remember(uiState.folders) {
            listOf("All") + uiState.folders.map { it.name }
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            folderNames.forEach { folderName ->
              val active = uiState.activeFolder.equals(folderName, ignoreCase = true)
              Surface(
                onClick = { onSelectFolder(folderName) },
                shape = CircleShape,
                color = if (active) VioletPrimary else mbColors.bgCard,
                border = BorderStroke(1.dp, if (active) VioletSoft else mbColors.borderSubtle),
                modifier = Modifier.testTag("folder_pill_$folderName")
              ) {
                Text(
                  text = folderName,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (active) Color.White else mbColors.textSecondary,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
              }
            }
          }
        }
      }

      // 4. 2-Column Modular Notes Grid or Empty State
      if (noteRows.isEmpty()) {
        item(key = "mb_empty") {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = mbColors.bgCard,
            border = BorderStroke(1.dp, mbColors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(mbColors.violetSoftBg),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Filled.AutoAwesome,
                  contentDescription = null,
                  tint = mbColors.violetText,
                  modifier = Modifier.size(24.dp)
                )
              }
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = when {
                  uiState.searchQuery.isNotBlank() -> "No matching notes"
                  uiState.sectionFilter == NotesSectionFilter.ARCHIVED -> "Archive is empty"
                  uiState.sectionFilter == NotesSectionFilter.TRASH -> "Trash is empty"
                  else -> "No matching notes"
                },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = mbColors.textPrimary
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Try another filter or tap + to create one.",
                fontSize = 12.sp,
                color = mbColors.textMuted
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
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            rowNotes.forEach { note ->
              MobileBentoNoteCard(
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
        .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
      MobileBentoSelectionActionBar(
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
          Text("Empty Trash", color = RoseAccent, fontWeight = FontWeight.Bold)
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
          Text("Delete Forever", color = RoseAccent, fontWeight = FontWeight.Bold)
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
fun MobileBentoFoldersScreen(
  uiState: MyNotesUiState,
  onOpenFolder: (String) -> Unit,
  onOpenSection: (NotesSectionFilter) -> Unit,
  onCreateFolder: (String) -> Unit,
  onRenameFolder: (String, String) -> Unit,
  onDeleteFolder: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val mbColors = LocalMobileBentoColors.current
  var showCreator by remember { mutableStateOf(false) }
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
      .background(mbColors.bgApp)
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .widthIn(max = 640.dp)
        .align(Alignment.TopCenter)
        .stretchOverscroll(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 180.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item(key = "mb_folders_header") {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = mbColors.bgCard,
          border = BorderStroke(1.dp, mbColors.borderSubtle),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Folders",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = mbColors.textPrimary
              )
              Text(
                text = "Tap a folder to filter your notes",
                fontSize = 12.sp,
                color = mbColors.textMuted
              )
            }

            Surface(
              onClick = { showCreator = !showCreator },
              shape = CircleShape,
              color = VioletPrimary
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.CreateNewFolder,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(15.dp)
                )
                Text(
                  text = "New Folder",
                  color = Color.White,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }
          }
        }
      }

      if (showCreator) {
        item(key = "mb_create_folder_box") {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = mbColors.bgCard,
            border = BorderStroke(1.dp, mbColors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "CREATE FOLDER",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.8.sp,
                  color = mbColors.textMuted
                )
                Text(
                  text = "Cancel",
                  fontSize = 12.sp,
                  color = mbColors.textMuted,
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                      showCreator = false
                      newFolderName = ""
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = mbColors.bgElevated,
                  border = BorderStroke(1.dp, mbColors.borderSubtle),
                  modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .fillMaxSize()
                      .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                  ) {
                    if (newFolderName.isEmpty()) {
                      Text(
                        text = "Folder name (e.g. Travel)",
                        color = mbColors.textMuted,
                        fontSize = 13.5.sp
                      )
                    }
                    BasicTextField(
                      value = newFolderName,
                      onValueChange = { if (it.length <= 22) newFolderName = it },
                      singleLine = true,
                      cursorBrush = SolidColor(VioletPrimary),
                      textStyle = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = mbColors.textPrimary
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
                      showCreator = false
                    }
                  },
                  shape = RoundedCornerShape(12.dp),
                  color = EmeraldAccent,
                  modifier = Modifier
                    .height(42.dp)
                    .testTag("new_folder_button")
                ) {
                  Box(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = "Add",
                      color = Color(0xFF09090B),
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              }
            }
          }
        }
      }

      items(
        items = folderRows,
        key = { row -> row.joinToString("_") { it.first.first } }
      ) { rowItems ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .animateItem(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          rowItems.forEach { (pair, isAllCard) ->
            val (name, count) = pair
            var menuExpanded by remember { mutableStateOf(false) }
            val isProtected = isAllCard || name == DEFAULT_FOLDER_NAME
            val (badgeBg, badgeText) = if (isAllCard) {
              mbColors.violetSoftBg to mbColors.violetText
            } else {
              mobileBentoFolderColors(name, mbColors)
            }

            Surface(
              shape = RoundedCornerShape(22.dp),
              color = mbColors.bgCard,
              border = BorderStroke(1.dp, mbColors.borderSubtle),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 112.dp)
                .clip(RoundedCornerShape(22.dp))
                .combinedClickable(
                  onClick = { onOpenFolder(if (isAllCard) "All" else name) },
                  onLongClick = { if (!isProtected) menuExpanded = true }
                )
                .testTag("folder_card_$name")
            ) {
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(16.dp),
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
                      .clip(RoundedCornerShape(14.dp))
                      .background(badgeBg),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = if (isAllCard) Icons.Filled.Layers else Icons.Filled.Folder,
                      contentDescription = name,
                      tint = badgeText,
                      modifier = Modifier.size(16.dp)
                    )
                  }

                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                  ) {
                    Box(
                      modifier = Modifier
                        .clip(CircleShape)
                        .background(mbColors.bgElevated)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                      Text(
                        text = count.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = mbColors.textSecondary
                      )
                    }
                    if (!isProtected) {
                      Box {
                        IconButton(
                          onClick = { menuExpanded = true },
                          modifier = Modifier.size(26.dp)
                        ) {
                          Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Folder options",
                            tint = mbColors.textMuted,
                            modifier = Modifier.size(15.dp)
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
                            text = { Text("Delete", color = RoseAccent) },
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

                Spacer(modifier = Modifier.height(12.dp))
                Column {
                  Text(
                    text = name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = mbColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = if (count == 1) "1 note" else "$count notes",
                    fontSize = 11.sp,
                    color = mbColors.textMuted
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
      item(key = "mb_archive_trash") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Surface(
            onClick = { onOpenSection(NotesSectionFilter.ARCHIVED) },
            shape = RoundedCornerShape(22.dp),
            color = mbColors.bgCard,
            border = BorderStroke(1.dp, mbColors.borderSubtle),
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
                  .background(mbColors.skySoftBg),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Filled.Archive,
                  contentDescription = "Archive",
                  tint = mbColors.skyText,
                  modifier = Modifier.size(17.dp)
                )
              }
              Column {
                Text("Archive", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = mbColors.textPrimary)
                Text("$archivedCount notes", fontSize = 11.sp, color = mbColors.textMuted)
              }
            }
          }

          Surface(
            onClick = { onOpenSection(NotesSectionFilter.TRASH) },
            shape = RoundedCornerShape(22.dp),
            color = mbColors.bgCard,
            border = BorderStroke(1.dp, mbColors.borderSubtle),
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
                  .background(mbColors.roseSoftBg),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Filled.DeleteOutline,
                  contentDescription = "Trash",
                  tint = mbColors.roseText,
                  modifier = Modifier.size(17.dp)
                )
              }
              Column {
                Text("Trash", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = mbColors.textPrimary)
                Text("$trashCount notes", fontSize = 11.sp, color = mbColors.textMuted)
              }
            }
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
          Text("Rename", color = VioletPrimary, fontWeight = FontWeight.Bold)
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
          Text("Delete", color = RoseAccent, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun MobileBentoSectionSubHeader(
  section: NotesSectionFilter,
  count: Int,
  onBack: () -> Unit,
  onEmptyTrash: () -> Unit,
) {
  val mbColors = LocalMobileBentoColors.current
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
        color = mbColors.bgCard,
        border = BorderStroke(1.dp, mbColors.borderSubtle),
        modifier = Modifier.size(40.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back to Notes",
            tint = mbColors.textPrimary,
            modifier = Modifier.size(18.dp)
          )
        }
      }
      Column {
        Text(
          text = if (section == NotesSectionFilter.ARCHIVED) "Archive" else "Trash",
          fontSize = 19.sp,
          fontWeight = FontWeight.Bold,
          color = mbColors.textPrimary
        )
        Text(
          text = "$count ${if (count == 1) "item" else "items"}",
          fontSize = 11.sp,
          color = mbColors.textMuted
        )
      }
    }

    if (section == NotesSectionFilter.TRASH && count > 0) {
      Surface(
        onClick = onEmptyTrash,
        shape = CircleShape,
        color = mbColors.roseSoftBg,
        border = BorderStroke(1.dp, mbColors.roseText)
      ) {
        Text(
          text = "Empty Trash",
          color = mbColors.roseText,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
      }
    }
  }
}

@Composable
private fun MobileBentoSelectionActionBar(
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
  val mbColors = LocalMobileBentoColors.current
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = mbColors.bgCard,
    border = BorderStroke(1.5.dp, VioletPrimary),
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
          Icon(Icons.Filled.Close, contentDescription = "Clear selection", tint = mbColors.textPrimary)
        }
        Text(
          text = "$selectedCount",
          color = mbColors.textPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 16.sp
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (sectionFilter == NotesSectionFilter.TRASH) {
          IconButton(onClick = onRestore) {
            Icon(Icons.Filled.RestoreFromTrash, contentDescription = "Restore", tint = mbColors.textPrimary)
          }
          IconButton(
            onClick = onDeleteForever,
            modifier = Modifier.testTag("selection_delete_button")
          ) {
            Icon(Icons.Filled.DeleteForever, contentDescription = "Delete forever", tint = RoseAccent)
          }
        } else {
          IconButton(onClick = onPin) {
            Icon(Icons.Filled.PushPin, contentDescription = "Pin selected", tint = mbColors.textPrimary)
          }

          Box {
            IconButton(onClick = { onToggleColorMenu(true) }) {
              Icon(Icons.Filled.Palette, contentDescription = "Note color", tint = mbColors.textPrimary)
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
              Icon(Icons.Filled.DriveFileMove, contentDescription = "Move folder", tint = mbColors.textPrimary)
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
              tint = mbColors.textPrimary
            )
          }
          IconButton(
            onClick = onTrash,
            modifier = Modifier.testTag("selection_delete_button")
          ) {
            Icon(Icons.Filled.Delete, contentDescription = "Move to trash", tint = RoseAccent)
          }
        }
      }
    }
  }
}
