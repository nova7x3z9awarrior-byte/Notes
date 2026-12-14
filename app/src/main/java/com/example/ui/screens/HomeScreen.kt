package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.NoteColorTag
import com.example.data.model.NoteItem
import com.example.data.repository.NotesRepository
import com.example.ui.MyNotesUiState
import com.example.ui.NotesSectionFilter
import com.example.ui.SearchTypeFilter
import com.example.ui.components.BentoNoteTile
import com.example.ui.components.EditableProfileAvatar
import com.example.ui.components.stretchOverscroll
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBentoColors
import com.example.ui.theme.SignalOrange
import java.util.Calendar

@Composable
fun HomeScreen(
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
  val colors = LocalBentoColors.current

  val sectionNotes = remember(uiState.allNotes, uiState.sectionFilter) {
    when (uiState.sectionFilter) {
      NotesSectionFilter.ACTIVE -> uiState.allNotes.filter { !it.archived && !it.trashed }
      NotesSectionFilter.ARCHIVED -> uiState.allNotes.filter { it.archived && !it.trashed }
      NotesSectionFilter.TRASH -> uiState.allNotes.filter { it.trashed }
    }
  }

  val totalActiveCount = sectionNotes.size
  val lifecycleOwner = LocalLifecycleOwner.current
  var resumeTick by remember { mutableIntStateOf(0) }
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        resumeTick++
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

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

  val noteRows = remember(filteredNotes) { filteredNotes.chunked(2) }
  var showEmptyTrashConfirm by remember { mutableStateOf(false) }
  var showBatchDeleteConfirm by remember { mutableStateOf(false) }
  var showBatchColorMenu by remember { mutableStateOf(false) }
  var showBatchFolderMenu by remember { mutableStateOf(false) }

  LaunchedEffect(uiState.selectedNoteIds.isEmpty()) {
    if (uiState.selectedNoteIds.isEmpty()) {
      showBatchColorMenu = false
      showBatchFolderMenu = false
    }
  }
  val allSelectedPinned = remember(uiState.selectedNoteIds, uiState.allNotes) {
    val selected = uiState.allNotes.filter { it.id in uiState.selectedNoteIds }
    selected.isNotEmpty() && selected.all { it.pinned }
  }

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
      // 1. Header
      item(key = "header") {
        if (uiState.sectionFilter != NotesSectionFilter.ACTIVE) {
          SectionSubHeader(
            section = uiState.sectionFilter,
            count = totalActiveCount,
            onBack = onBackToActiveNotes,
            onEmptyTrash = { showEmptyTrashConfirm = true }
          )
        } else {
          HomeTopHeader(
            profileImagePath = uiState.preferences.profileImagePath,
            resumeTick = resumeTick,
            onEditProfilePhoto = onEditProfilePhoto,
            onSearchClick = onToggleSearch,
            searchOpen = uiState.searchVisible
          )
        }
      }

      // 2. Expandable Google Keep-style Search Bar & Filter Chips
      if (uiState.searchVisible) {
        item(key = "search_bar") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = colors.cardSurface,
              border = BorderStroke(1.dp, SignalOrange),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Search,
                  contentDescription = null,
                  tint = colors.textSecondary,
                  modifier = Modifier.size(18.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                  if (uiState.searchQuery.isEmpty()) {
                    Text(
                      text = "Search notes, phrases, checklists...",
                      color = colors.textSecondary,
                      fontSize = 14.sp
                    )
                  }
                  BasicTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(SignalOrange),
                    textStyle = TextStyle(
                      fontFamily = InterFontFamily,
                      fontSize = 14.sp,
                      color = colors.textPrimary
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("search_input")
                  )
                }
                if (uiState.searchQuery.isNotEmpty()) {
                  Text(
                    text = "Clear",
                    color = SignalOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .clickable { onSearchQueryChange("") }
                      .padding(horizontal = 6.dp, vertical = 2.dp)
                      .testTag("clear_search_button")
                  )
                }
              }
            }

            // Keep-style Filter Chips + Color Filter Dots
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
                  color = if (active) SignalOrange else colors.cardSurface,
                  border = BorderStroke(1.dp, if (active) SignalOrange else colors.borderSubtle),
                ) {
                  Text(
                    text = filter.label,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) Color.White else colors.textSecondary,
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
                      color = if (active) colors.textPrimary else Color.Transparent,
                      shape = CircleShape
                    )
                    .clickable { onSearchColorChange(colorTag) }
                )
              }
            }
          }
        }
      }

      // 3. Compact Pinned & Folder Filter Pills (only on Active Notes view)
      if (uiState.sectionFilter == NotesSectionFilter.ACTIVE) {
        item(key = "folder_pills") {
          val folderNames = remember(uiState.folders) {
            listOf("All") + uiState.folders.map { it.name }
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Surface(
              onClick = onTogglePinnedOnly,
              shape = CircleShape,
              color = if (uiState.pinnedOnly) SignalOrange else colors.cardSurface,
              border = if (uiState.pinnedOnly) null else BorderStroke(1.dp, colors.borderSubtle),
              modifier = Modifier.testTag("pinned_only_toggle")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
              ) {
                Icon(
                  imageVector = if (uiState.pinnedOnly) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                  contentDescription = "Filter pinned notes only",
                  tint = if (uiState.pinnedOnly) Color.White else colors.textSecondary,
                  modifier = Modifier.size(13.dp)
                )
                Text(
                  text = "Pinned",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (uiState.pinnedOnly) Color.White else colors.textSecondary
                )
              }
            }

            folderNames.forEach { folderName ->
              val active = uiState.activeFolder.equals(folderName, ignoreCase = true)
              Surface(
                onClick = { onSelectFolder(folderName) },
                shape = CircleShape,
                color = when {
                  active && colors.isDark -> SignalOrange
                  active -> Color(0xFF111111)
                  else -> colors.cardSurface
                },
                border = if (active) null else BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.testTag("folder_pill_$folderName")
              ) {
                Text(
                  text = folderName,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (active) Color.White else colors.textSecondary,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
              }
            }
          }
        }
      }

      // 4. Section Label ("Recent notes" + count)
      item(key = "section_label") {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = buildAnnotatedString {
              val prefix = when (uiState.sectionFilter) {
                NotesSectionFilter.ACTIVE -> "Recent "
                NotesSectionFilter.ARCHIVED -> "Archived "
                NotesSectionFilter.TRASH -> "Deleted "
              }
              append(prefix)
              withStyle(SpanStyle(color = colors.textSecondary, fontWeight = FontWeight.Normal)) {
                append("notes")
              }
            },
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary
          )
          Text(
            text = "${filteredNotes.size} ${if (filteredNotes.size == 1) "note" else "notes"}",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.5.sp,
            color = colors.textSecondary
          )
        }
      }

      // 5. 2-Notes-Per-Row Grid or Empty State
      if (noteRows.isEmpty()) {
        item(key = "empty_state") {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
              horizontalAlignment = Alignment.CenterHorizontally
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
                color = colors.textPrimary
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = if (uiState.sectionFilter == NotesSectionFilter.ACTIVE) {
                  "Tap the orange + button to create one."
                } else {
                  "Long-press any note to organize, archive, or restore."
                },
                fontSize = 12.sp,
                color = colors.textSecondary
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
              BentoNoteTile(
                note = note,
                cardSize = uiState.preferences.noteCardSize,
                showWordCount = uiState.preferences.showWordCount,
                hideFolderBadge = uiState.sectionFilter == NotesSectionFilter.ACTIVE &&
                  !uiState.activeFolder.equals("All", ignoreCase = true),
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
        .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
      SelectionActionBar(
        selectedCount = uiState.selectedNoteIds.size,
        allPinned = allSelectedPinned,
        sectionFilter = uiState.sectionFilter,
        folders = uiState.folders.map { it.name },
        showColorMenu = showBatchColorMenu,
        showFolderMenu = showBatchFolderMenu,
        onToggleColorMenu = { showBatchColorMenu = it },
        onToggleFolderMenu = { showBatchFolderMenu = it },
        onClear = onClearSelection,
        onPin = { onBatchPin(!allSelectedPinned) },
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
          Text("Empty Trash", color = SignalOrange, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showEmptyTrashConfirm = false }) {
          Text("Cancel")
        }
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
          Text("Delete Forever", color = SignalOrange, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showBatchDeleteConfirm = false }) {
          Text("Cancel")
        }
      }
    )
  }
}

@Composable
private fun HomeTopHeader(
  profileImagePath: String?,
  resumeTick: Int,
  onEditProfilePhoto: () -> Unit,
  onSearchClick: () -> Unit,
  searchOpen: Boolean,
) {
  val colors = LocalBentoColors.current
  val haptics = LocalHapticFeedback.current
  val greeting = remember(resumeTick) {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    when {
      hour < 12 -> "Good morning"
      hour < 17 -> "Good afternoon"
      else -> "Good evening"
    }
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      EditableProfileAvatar(
        profileImagePath = profileImagePath,
        size = 42.dp,
        shape = CircleShape,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onEditProfilePhoto()
        },
        defaultBackground = Color.Transparent,
        defaultBorder = colors.borderSubtle,
        badgeBackground = SignalOrange,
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
          text = greeting,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          color = colors.textSecondary
        )
        Text(
          text = buildAnnotatedString {
            append("My Notes")
            withStyle(SpanStyle(color = SignalOrange)) { append("°") }
          },
          fontSize = 17.sp,
          fontWeight = FontWeight.Bold,
          color = colors.textPrimary,
          letterSpacing = (-0.3).sp
        )
      }
    }

    // Only Search button in header (Dark Mode toggle moved to Settings as requested)
    Box(
      modifier = Modifier
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .clip(CircleShape)
        .clickable(onClick = onSearchClick)
        .testTag("header_search_button"),
      contentAlignment = Alignment.Center
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(if (searchOpen) SignalOrange else colors.cardSurface)
          .border(1.dp, if (searchOpen) SignalOrange else colors.borderSubtle, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Filled.Search,
          contentDescription = "Search notes",
          tint = if (searchOpen) Color.White else colors.textPrimary,
          modifier = Modifier.size(19.dp)
        )
      }
    }
  }
}

@Composable
private fun SectionSubHeader(
  section: NotesSectionFilter,
  count: Int,
  onBack: () -> Unit,
  onEmptyTrash: () -> Unit,
) {
  val colors = LocalBentoColors.current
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
        color = colors.cardSurface,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.size(42.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back to Notes",
            tint = colors.textPrimary,
            modifier = Modifier.size(18.dp)
          )
        }
      }
      Column {
        Text(
          text = if (section == NotesSectionFilter.ARCHIVED) "Archive" else "Trash",
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          color = colors.textPrimary
        )
        Text(
          text = "$count ${if (count == 1) "item" else "items"}",
          fontSize = 11.sp,
          fontFamily = JetBrainsMonoFontFamily,
          color = colors.textSecondary
        )
      }
    }

    if (section == NotesSectionFilter.TRASH && count > 0) {
      Surface(
        onClick = onEmptyTrash,
        shape = CircleShape,
        color = colors.heroBadgeBg,
        border = BorderStroke(1.dp, SignalOrange)
      ) {
        Text(
          text = "Empty Trash",
          color = SignalOrange,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
      }
    }
  }
}

@Composable
private fun SelectionActionBar(
  selectedCount: Int,
  allPinned: Boolean,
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
  val colors = LocalBentoColors.current
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = colors.heroSurface,
    border = BorderStroke(1.5.dp, SignalOrange),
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
          Icon(Icons.Filled.Close, contentDescription = "Clear selection", tint = Color.White)
        }
        Text(
          text = "$selectedCount",
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = 16.sp
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (sectionFilter == NotesSectionFilter.TRASH) {
          IconButton(onClick = onRestore) {
            Icon(Icons.Filled.RestoreFromTrash, contentDescription = "Restore", tint = Color.White)
          }
          IconButton(
            onClick = onDeleteForever,
            modifier = Modifier.testTag("selection_delete_button")
          ) {
            Icon(Icons.Filled.DeleteForever, contentDescription = "Delete forever", tint = SignalOrange)
          }
        } else {
          IconButton(onClick = onPin) {
            Icon(
              imageVector = if (allPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
              contentDescription = if (allPinned) "Unpin selected" else "Pin selected",
              tint = if (allPinned) SignalOrange else Color.White
            )
          }

          Box {
            IconButton(onClick = { onToggleColorMenu(true) }) {
              Icon(Icons.Filled.Palette, contentDescription = "Note color", tint = Color.White)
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
              Icon(Icons.Filled.DriveFileMove, contentDescription = "Move folder", tint = Color.White)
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
              tint = Color.White
            )
          }
          IconButton(
            onClick = onTrash,
            modifier = Modifier.testTag("selection_delete_button")
          ) {
            Icon(Icons.Filled.Delete, contentDescription = "Move to trash", tint = SignalOrange)
          }
        }
      }
    }
  }
}
