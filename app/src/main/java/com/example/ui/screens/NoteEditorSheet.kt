package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.model.AppThemeStyle
import com.example.data.model.ChecklistItem
import com.example.data.model.EditorTextSize
import com.example.data.model.FolderItem
import com.example.data.model.MAX_NOTE_WORDS
import com.example.data.model.NoteAttachment
import com.example.data.model.NoteAttachmentType
import com.example.data.model.NoteColorTag
import com.example.data.model.NoteItem
import com.example.data.model.NoteMode
import com.example.data.model.WordCounter
import com.example.notifications.ReminderScheduler
import com.example.ui.components.MarkdownFormatter
import com.example.ui.components.MarkdownToolbar
import com.example.ui.components.NoteAttachmentActionStrip
import com.example.ui.components.NoteAttachmentsPanel
import com.example.ui.components.ReminderPickerDialog
import com.example.ui.components.formatReminderLabel
import com.example.ui.components.stretchOverscroll
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppThemeStyle
import com.example.ui.theme.LocalBentoColors
import com.example.ui.theme.LocalMobileBentoColors
import com.example.ui.theme.RoseAccent
import java.io.File
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NoteEditorSheet(
  initialNote: NoteItem,
  folders: List<FolderItem>,
  editorTextSize: EditorTextSize,
  appLockEnabled: Boolean,
  liveReminderAtMillis: Long? = initialNote.reminderAtMillis,
  onLaunchingSystemPicker: () -> Unit = {},
  onSaveAndAutoSync: (NoteItem, showToast: Boolean) -> Unit,
  onClose: () -> Unit,
  onMoveToTrash: (NoteItem) -> Unit,
  onArchiveToggle: (NoteItem) -> Unit,
  onRestoreFromTrash: (NoteItem) -> Unit,
  onDeleteForever: (NoteItem) -> Unit,
  onImportImageUri: suspend (Uri) -> String?,
  createDrawingFile: () -> File,
  createAudioFile: () -> File,
  onShowToast: (String) -> Unit = {},
) {
  val colors = LocalBentoColors.current
  val themeStyle = LocalAppThemeStyle.current
  val mbColors = LocalMobileBentoColors.current
  val isMobileBento = themeStyle == AppThemeStyle.MOBILE_BENTO
  val destructiveColor = if (isMobileBento) RoseAccent else colors.accent
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  var title by remember(initialNote.id) { mutableStateOf(initialNote.title) }
  var bodyValue by remember(initialNote.id) {
    mutableStateOf(TextFieldValue(initialNote.body, TextRange(initialNote.body.length)))
  }
  var folder by remember(initialNote.id) { mutableStateOf(initialNote.folder) }
  var pinned by remember(initialNote.id) { mutableStateOf(initialNote.pinned) }
  var locked by remember(initialNote.id) { mutableStateOf(initialNote.locked) }
  var colorTag by remember(initialNote.id) { mutableStateOf(initialNote.colorTag) }
  var reminderAtMillis by remember(initialNote.id) { mutableStateOf(initialNote.reminderAtMillis) }

  var lastObservedLiveReminder by remember(initialNote.id) { mutableStateOf(liveReminderAtMillis) }
  LaunchedEffect(liveReminderAtMillis) {
    if (lastObservedLiveReminder != null && liveReminderAtMillis == null) {
      reminderAtMillis = null
    }
    lastObservedLiveReminder = liveReminderAtMillis
  }

  val initialResolvedAttachments = remember(initialNote.id) { initialNote.resolvedAttachments() }
  val attachments = remember(initialNote.id) {
    mutableStateListOf<NoteAttachment>().apply { addAll(initialResolvedAttachments) }
  }
  var checklistVisible by remember(initialNote.id) {
    mutableStateOf(initialNote.mode == NoteMode.LIST || initialNote.checklist.isNotEmpty())
  }
  val draftSketchIds = remember(initialNote.id) {
    mutableStateListOf<String>().apply {
      if (!initialNote.trashed && initialNote.mode == NoteMode.DRAWING &&
        initialResolvedAttachments.none { it.type == NoteAttachmentType.DRAWING }
      ) {
        add("att_${UUID.randomUUID()}")
      }
    }
  }
  val draftAudioIds = remember(initialNote.id) {
    mutableStateListOf<String>().apply {
      if (!initialNote.trashed && initialNote.mode == NoteMode.AUDIO &&
        initialResolvedAttachments.none { it.type == NoteAttachmentType.AUDIO }
      ) {
        add("att_${UUID.randomUUID()}")
      }
    }
  }
  val checklist = remember(initialNote.id) {
    mutableStateListOf<ChecklistItem>().apply { addAll(initialNote.checklist) }
  }

  // Debounced / chunked Undo & Redo stacks preserving cursor selection
  val undoStack = remember(initialNote.id) { mutableStateListOf<TextFieldValue>() }
  val redoStack = remember(initialNote.id) { mutableStateListOf<TextFieldValue>() }
  var lastUndoCheckpoint by remember(initialNote.id) {
    mutableStateOf(TextFieldValue(initialNote.body, TextRange(initialNote.body.length)))
  }

  var readOnlyMode by remember(initialNote.id) { mutableStateOf(initialNote.trashed) }
  val isEffectivelyReadOnly = readOnlyMode || initialNote.trashed
  var markdownPreviewMode by remember { mutableStateOf(false) }
  var showFindBar by remember { mutableStateOf(false) }
  var findQuery by remember { mutableStateOf("") }
  var activeMatchIndex by remember { mutableIntStateOf(0) }
  var showFolderMenu by remember { mutableStateOf(false) }
  var showMoreMenu by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var showReminderDialog by remember { mutableStateOf(false) }
  var newItemText by remember { mutableStateOf("") }
  var showCheckedItems by remember { mutableStateOf(true) }

  val editorScrollState = rememberScrollState()
  var bodyLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
  var previewLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
  var bodyContainerTopPx by remember { mutableFloatStateOf(0f) }

  // Offload word count calculation on large notes (>15k chars) to keep typing responsive
  val checklistWords = remember(checklist.toList()) {
    WordCounter.countChecklistWords(checklist)
  }
  var bodyWordCount by remember(initialNote.id) {
    mutableIntStateOf(WordCounter.countWords(initialNote.body))
  }
  LaunchedEffect(bodyValue.text) {
    val txt = bodyValue.text
    if (txt.length <= 15_000) {
      bodyWordCount = WordCounter.countWords(txt)
    } else {
      delay(180L)
      bodyWordCount = withContext(Dispatchers.Default) { WordCounter.countWords(txt) }
    }
  }
  val currentWordCount = bodyWordCount + checklistWords

  // Debounced undo checkpointing after typing pause
  LaunchedEffect(bodyValue.text) {
    val current = bodyValue
    if (current.text != lastUndoCheckpoint.text) {
      delay(450L)
      if (bodyValue.text == current.text && current.text != lastUndoCheckpoint.text) {
        val maxSnapshots = if (current.text.length > 100_000) 10 else 25
        if (undoStack.size >= maxSnapshots) undoStack.removeAt(0)
        undoStack.add(lastUndoCheckpoint)
        lastUndoCheckpoint = current
      }
    }
  }

  val isPreviewRendered = markdownPreviewMode || isEffectivelyReadOnly

  // Build Markdown preview AnnotatedString (unhighlighted base first so Find offsets match rendered characters)
  val basePreviewAnnotated = remember(
    isPreviewRendered,
    bodyValue.text,
    colors.textPrimary,
    colors.textSecondary,
    colors.accent,
    colors.subtleFill,
  ) {
    if (!isPreviewRendered || bodyValue.text.isBlank()) {
      AnnotatedString("")
    } else {
      MarkdownFormatter.renderMarkdownPreview(
        rawText = bodyValue.text,
        primaryColor = colors.textPrimary,
        secondaryColor = colors.textSecondary,
        accentColor = colors.accent,
        codeBgColor = colors.subtleFill
      )
    }
  }

  // Offload Find match scanning for smooth scrolling on 100k-word notes & Markdown preview
  var matchIndices by remember(initialNote.id) { mutableStateOf<List<Int>>(emptyList()) }
  LaunchedEffect(bodyValue.text, basePreviewAnnotated.text, findQuery, showFindBar, isPreviewRendered) {
    if (!showFindBar || findQuery.isBlank()) {
      matchIndices = emptyList()
      activeMatchIndex = 0
      return@LaunchedEffect
    }
    val textSnapshot = if (isPreviewRendered) basePreviewAnnotated.text else bodyValue.text
    val querySnapshot = findQuery
    if (textSnapshot.length > 20_000) delay(120L)
    val computed = withContext(Dispatchers.Default) {
      MarkdownFormatter.findMatchOffsets(textSnapshot, querySnapshot)
    }
    matchIndices = computed
    if (activeMatchIndex >= computed.size) activeMatchIndex = 0
  }

  val activeMatchOffset = matchIndices.getOrNull(activeMatchIndex) ?: -1

  // Scroll editor automatically when navigating Find Previous/Next arrows in both Edit and Preview modes
  LaunchedEffect(activeMatchIndex, matchIndices, showFindBar, isPreviewRendered) {
    if (!showFindBar || findQuery.isBlank() || activeMatchOffset < 0) return@LaunchedEffect
    val layout = if (isPreviewRendered) previewLayoutResult else bodyLayoutResult
    layout ?: return@LaunchedEffect
    val safeOffset = activeMatchOffset.coerceIn(0, layout.layoutInput.text.length)
    val box = layout.getBoundingBox(safeOffset)
    val targetScrollPx = (bodyContainerTopPx + box.top - 120f).toInt().coerceAtLeast(0)
    editorScrollState.animateScrollTo(targetScrollPx)
  }

  fun resolveEffectiveMode(): NoteMode {
    if (attachments.any { it.type == NoteAttachmentType.IMAGE }) return NoteMode.IMAGE
    if (attachments.any { it.type == NoteAttachmentType.DRAWING }) return NoteMode.DRAWING
    if (attachments.any { it.type == NoteAttachmentType.AUDIO }) return NoteMode.AUDIO
    if (checklist.any { it.text.isNotBlank() }) return NoteMode.LIST
    return if (initialNote.mode == NoteMode.LIST && checklistVisible) NoteMode.LIST else NoteMode.TEXT
  }

  fun buildCurrentNote(): NoteItem {
    val currentAttachments = attachments.toList()
    val firstMedia = currentAttachments.firstOrNull()?.path
    val audioDur = currentAttachments.firstOrNull { it.type == NoteAttachmentType.AUDIO }?.durationSec ?: 0
    return initialNote.copy(
      title = title,
      body = bodyValue.text,
      folder = folder,
      mode = resolveEffectiveMode(),
      pinned = pinned,
      locked = locked,
      colorTag = colorTag,
      mediaPath = firstMedia,
      audioDurationSec = audioDur,
      attachments = currentAttachments,
      reminderAtMillis = reminderAtMillis,
      checklist = checklist.filter { it.text.isNotBlank() },
      wordCount = currentWordCount,
      updatedAtMillis = System.currentTimeMillis(),
    )
  }

  fun saveAndClose() {
    if (!initialNote.trashed) {
      onSaveAndAutoSync(buildCurrentNote(), true)
    }
    onClose()
  }

  BackHandler {
    saveAndClose()
  }

  // Debounced auto-save after 800ms of inactivity (skip trashed read-only notes)
  LaunchedEffect(
    title,
    bodyValue.text,
    folder,
    pinned,
    locked,
    colorTag,
    reminderAtMillis,
    attachments.toList(),
    checklist.toList()
  ) {
    if (initialNote.trashed) return@LaunchedEffect
    delay(800L)
    onSaveAndAutoSync(buildCurrentNote(), false)
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
  ) { uris ->
    if (uris.isNotEmpty()) {
      scope.launch {
        uris.forEach { uri ->
          val copiedPath = onImportImageUri(uri)
          if (copiedPath != null) {
            attachments.add(
              NoteAttachment(
                id = "att_${UUID.randomUUID()}",
                type = NoteAttachmentType.IMAGE,
                path = copiedPath
              )
            )
          }
        }
      }
    }
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      showReminderDialog = true
    } else {
      onShowToast("Allow notifications in Settings to set note reminders")
    }
  }

  fun openReminderPicker() {
    if (initialNote.trashed) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      !ReminderScheduler.hasNotificationPermission(context)
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      showReminderDialog = true
    }
  }

  fun shareNoteWithAttachments() {
    val shareBody = buildString {
      if (title.isNotBlank()) appendLine(title)
      if (checklist.isNotEmpty()) {
        checklist.forEach { item ->
          appendLine("${if (item.done) "[x]" else "[ ]"} ${item.text}")
        }
      }
      if (bodyValue.text.isNotBlank()) append(bodyValue.text)
    }.trim()

    val uris = ArrayList<Uri>()
    attachments.forEach { att ->
      val file = File(att.path)
      if (file.exists()) {
        runCatching {
          FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()?.let { uris.add(it) }
      }
    }

    val intent = when {
      uris.isEmpty() -> Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "My Notes" })
        putExtra(Intent.EXTRA_TEXT, shareBody)
      }
      uris.size == 1 -> {
        val firstType = attachments.firstOrNull { File(it.path).exists() }?.type
        val mime = if (firstType == NoteAttachmentType.AUDIO) "audio/*" else "image/*"
        Intent(Intent.ACTION_SEND).apply {
          type = mime
          putExtra(Intent.EXTRA_STREAM, uris.first())
          putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "My Notes" })
          if (shareBody.isNotBlank()) putExtra(Intent.EXTRA_TEXT, shareBody)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      }
      else -> Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = "*/*"
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "My Notes" })
        if (shareBody.isNotBlank()) putExtra(Intent.EXTRA_TEXT, shareBody)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    }
    onLaunchingSystemPicker()
    context.startActivity(Intent.createChooser(intent, "Share Note"))
  }

  val sheetBg = if (colorTag == NoteColorTag.DEFAULT) {
    colors.background
  } else {
    colorTag.surfaceColor(colors.isDark)
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(sheetBg)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding()
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp)
        .align(Alignment.TopCenter)
        .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
      // Top Action Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Surface(
            onClick = { saveAndClose() },
            shape = CircleShape,
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier
              .size(40.dp)
              .testTag("editor_close_button")
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Save and close",
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp)
              )
            }
          }

          Box {
            Surface(
              onClick = { if (!initialNote.trashed) showFolderMenu = true },
              shape = CircleShape,
              color = colors.cardSurface,
              border = BorderStroke(1.dp, colors.borderSubtle),
              modifier = Modifier.testTag("editor_folder_selector")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Text(
                  text = folder,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = colors.textPrimary
                )
                if (!initialNote.trashed) {
                  Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Select folder",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(14.dp)
                  )
                }
              }
            }
            DropdownMenu(
              expanded = showFolderMenu,
              onDismissRequest = { showFolderMenu = false }
            ) {
              folders.forEach { f ->
                DropdownMenuItem(
                  text = { Text(f.name) },
                  onClick = {
                    folder = f.name
                    showFolderMenu = false
                  }
                )
              }
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          IconButton(
            onClick = {
              if (undoStack.isNotEmpty() && !isEffectivelyReadOnly) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val maxSnapshots = if (bodyValue.text.length > 100_000) 10 else 25
                if (redoStack.size >= maxSnapshots) redoStack.removeAt(0)
                redoStack.add(bodyValue)
                val prev = undoStack.removeAt(undoStack.lastIndex)
                lastUndoCheckpoint = prev
                bodyValue = prev
              }
            },
            enabled = undoStack.isNotEmpty() && !isEffectivelyReadOnly,
            modifier = Modifier.size(34.dp)
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Undo,
              contentDescription = "Undo",
              tint = if (undoStack.isNotEmpty() && !isEffectivelyReadOnly) colors.textPrimary else colors.textSecondary.copy(alpha = 0.35f),
              modifier = Modifier.size(18.dp)
            )
          }
          IconButton(
            onClick = {
              if (redoStack.isNotEmpty() && !isEffectivelyReadOnly) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val maxSnapshots = if (bodyValue.text.length > 100_000) 10 else 25
                if (undoStack.size >= maxSnapshots) undoStack.removeAt(0)
                undoStack.add(bodyValue)
                val next = redoStack.removeAt(redoStack.lastIndex)
                lastUndoCheckpoint = next
                bodyValue = next
              }
            },
            enabled = redoStack.isNotEmpty() && !isEffectivelyReadOnly,
            modifier = Modifier.size(34.dp)
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Redo,
              contentDescription = "Redo",
              tint = if (redoStack.isNotEmpty() && !isEffectivelyReadOnly) colors.textPrimary else colors.textSecondary.copy(alpha = 0.35f),
              modifier = Modifier.size(18.dp)
            )
          }

          if (!initialNote.trashed) {
            IconButton(
              onClick = { openReminderPicker() },
              modifier = Modifier
                .size(34.dp)
                .testTag("editor_reminder_button")
            ) {
              Icon(
                imageVector = if (reminderAtMillis != null) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone,
                contentDescription = "Set reminder",
                tint = if (reminderAtMillis != null) colors.accent else colors.textPrimary,
                modifier = Modifier.size(18.dp)
              )
            }
          }

          IconButton(
            onClick = {
              showFindBar = !showFindBar
              if (!showFindBar) findQuery = ""
            },
            modifier = Modifier
              .size(34.dp)
              .testTag("editor_find_button")
          ) {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = "Find in note",
              tint = if (showFindBar) colors.accent else colors.textPrimary,
              modifier = Modifier.size(18.dp)
            )
          }

          if (!initialNote.trashed) {
            Surface(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                pinned = !pinned
              },
              shape = CircleShape,
              color = if (pinned) colors.heroBadgeBg else colors.cardSurface,
              border = BorderStroke(1.dp, if (pinned) colors.accent else colors.borderSubtle),
              modifier = Modifier
                .size(36.dp)
                .testTag("editor_pin_button")
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                  contentDescription = "Pin note",
                  tint = if (pinned) colors.accent else colors.textSecondary,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }

          Box {
            IconButton(
              onClick = { showMoreMenu = true },
              modifier = Modifier.size(34.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "More options",
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp)
              )
            }
            DropdownMenu(
              expanded = showMoreMenu,
              onDismissRequest = { showMoreMenu = false }
            ) {
              if (!initialNote.trashed) {
                DropdownMenuItem(
                  text = { Text(if (readOnlyMode) "Switch to Edit Mode" else "Reading Mode (Read-Only)") },
                  leadingIcon = { Icon(Icons.Filled.MenuBook, contentDescription = null) },
                  onClick = {
                    readOnlyMode = !readOnlyMode
                    showMoreMenu = false
                  }
                )
                if (appLockEnabled) {
                  DropdownMenuItem(
                    text = { Text(if (locked) "Unlock Note" else "Lock Note with PIN") },
                    leadingIcon = {
                      Icon(if (locked) Icons.Filled.LockOpen else Icons.Filled.Lock, contentDescription = null)
                    },
                    onClick = {
                      locked = !locked
                      showMoreMenu = false
                    }
                  )
                }
              }
              DropdownMenuItem(
                text = { Text(if (attachments.isEmpty()) "Share as Text" else "Share Note & Media") },
                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                onClick = {
                  showMoreMenu = false
                  shareNoteWithAttachments()
                }
              )
              if (!initialNote.trashed) {
                DropdownMenuItem(
                  text = { Text(if (initialNote.archived) "Unarchive" else "Archive") },
                  leadingIcon = {
                    Icon(if (initialNote.archived) Icons.Filled.Unarchive else Icons.Filled.Archive, contentDescription = null)
                  },
                  onClick = {
                    showMoreMenu = false
                    onArchiveToggle(buildCurrentNote())
                  }
                )
              }
              if (initialNote.trashed) {
                DropdownMenuItem(
                  text = { Text("Restore Note") },
                  leadingIcon = { Icon(Icons.Filled.RestoreFromTrash, contentDescription = null) },
                  onClick = {
                    showMoreMenu = false
                    onRestoreFromTrash(buildCurrentNote())
                  }
                )
                DropdownMenuItem(
                  text = { Text("Delete Forever", color = destructiveColor) },
                  leadingIcon = { Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = destructiveColor) },
                  onClick = {
                    showMoreMenu = false
                    showDeleteConfirm = true
                  }
                )
              } else {
                DropdownMenuItem(
                  text = { Text("Move to Trash", color = destructiveColor) },
                  leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = destructiveColor) },
                  onClick = {
                    showMoreMenu = false
                    onMoveToTrash(buildCurrentNote())
                  }
                )
              }
            }
          }

          Surface(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              saveAndClose()
            },
            shape = CircleShape,
            color = colors.accent,
            modifier = Modifier.testTag("editor_save_button")
          ) {
            Text(
              text = if (initialNote.trashed) "Done" else "Save",
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
          }
        }
      }

      // In-Note Find Bar
      AnimatedVisibility(visible = showFindBar) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = colors.cardSurface,
          border = BorderStroke(1.dp, colors.accent),
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
            Box(modifier = Modifier.weight(1f)) {
              if (findQuery.isEmpty()) {
                Text("Find inside note...", color = colors.textSecondary, fontSize = 13.sp)
              }
              BasicTextField(
                value = findQuery,
                onValueChange = {
                  findQuery = it
                  activeMatchIndex = 0
                },
                singleLine = true,
                cursorBrush = SolidColor(colors.accent),
                textStyle = TextStyle(fontSize = 13.sp, color = colors.textPrimary),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("editor_find_input")
              )
            }
            if (findQuery.isNotEmpty()) {
              val matchLabel = if (matchIndices.isEmpty()) "0/0" else "${activeMatchIndex + 1}/${matchIndices.size}"
              Text(
                text = matchLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = colors.accent,
                modifier = Modifier.testTag("editor_find_counter")
              )
              IconButton(
                onClick = {
                  if (matchIndices.isNotEmpty()) {
                    activeMatchIndex = (activeMatchIndex - 1 + matchIndices.size) % matchIndices.size
                  }
                },
                modifier = Modifier
                  .size(28.dp)
                  .testTag("editor_find_prev")
              ) {
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Previous match", tint = colors.textPrimary)
              }
              IconButton(
                onClick = {
                  if (matchIndices.isNotEmpty()) {
                    activeMatchIndex = (activeMatchIndex + 1) % matchIndices.size
                  }
                },
                modifier = Modifier
                  .size(28.dp)
                  .testTag("editor_find_next")
              ) {
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Next match", tint = colors.textPrimary)
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Scrollable Editor Body
      Column(
        modifier = Modifier
          .weight(1f)
          .stretchOverscroll()
          .verticalScroll(editorScrollState)
          .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        if (initialNote.trashed) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = destructiveColor.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, destructiveColor.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "This note is in Trash (read-only)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = destructiveColor
              )
              TextButton(onClick = { onRestoreFromTrash(buildCurrentNote()) }) {
                Text("Restore", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.accent)
              }
            }
          }
        }

        // Title + Mode Badge
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(modifier = Modifier.weight(1f)) {
            if (title.isEmpty()) {
              Text(
                text = "Note title...",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary.copy(alpha = 0.55f)
              )
            }
            BasicTextField(
              value = title,
              onValueChange = { if (!isEffectivelyReadOnly) title = it },
              readOnly = isEffectivelyReadOnly,
              cursorBrush = SolidColor(colors.accent),
              textStyle = TextStyle(
                fontFamily = InterFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                letterSpacing = (-0.4).sp
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_title_input")
            )
          }

          val currentBadge = resolveEffectiveMode().badge
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(if (isMobileBento) mbColors.violetSoftBg else colors.heroSurface)
              .padding(horizontal = 9.dp, vertical = 4.dp)
          ) {
            Text(
              text = currentBadge,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
              color = if (isMobileBento) mbColors.violetText else Color.White
            )
          }
        }

        // Reminder Pill (when scheduled)
        reminderAtMillis?.let { reminderMs ->
          Surface(
            onClick = { if (!initialNote.trashed) openReminderPicker() },
            shape = CircleShape,
            color = if (isMobileBento) mbColors.amberSoftBg else colors.heroBadgeBg,
            border = BorderStroke(1.dp, colors.accent),
            modifier = Modifier.testTag("editor_reminder_chip")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.NotificationsActive,
                contentDescription = "Reminder",
                tint = if (isMobileBento) mbColors.amberText else colors.accent,
                modifier = Modifier.size(14.dp)
              )
              Text(
                text = "Reminder: ${formatReminderLabel(reminderMs)}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isMobileBento) mbColors.amberText else colors.accent
              )
            }
          }
        }

        // Word Counter + Keep Color Tags Strip
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          val formattedCount = remember(currentWordCount) {
            NumberFormat.getIntegerInstance(Locale.US).format(currentWordCount)
          }
          val wordColor = when {
            currentWordCount >= MAX_NOTE_WORDS -> destructiveColor
            currentWordCount >= 95_000 -> Color(0xFFE5A93B)
            else -> colors.textSecondary
          }
          Text(
            text = "$formattedCount / 100,000 words",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            color = wordColor
          )

          Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
          ) {
            NoteColorTag.entries.forEach { tag ->
              val selected = colorTag == tag
              Box(
                modifier = Modifier
                  .size(22.dp)
                  .clip(CircleShape)
                  .background(tag.dotColor())
                  .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) colors.accent else colors.borderSubtle,
                    shape = CircleShape
                  )
                  .clickable(enabled = !isEffectivelyReadOnly) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    colorTag = tag
                  }
              )
            }
          }
        }

        // Mixed Multi-Media Attachment Quick Strip (+ Photo, + Sketch, + Voice, + Checklist)
        NoteAttachmentActionStrip(
          readOnly = isEffectivelyReadOnly,
          hasChecklistVisible = checklistVisible,
          onPickImages = {
            onLaunchingSystemPicker()
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          onAddSketch = { draftSketchIds.add("att_${UUID.randomUUID()}") },
          onAddVoice = { draftAudioIds.add("att_${UUID.randomUUID()}") },
          onToggleChecklist = {
            if (!checklistVisible) {
              checklistVisible = true
              if (checklist.isEmpty()) {
                checklist.add(ChecklistItem("item_${UUID.randomUUID()}", "", false))
              }
            } else if (checklist.none { it.text.isNotBlank() }) {
              checklist.clear()
              checklistVisible = false
            } else {
              onShowToast("Clear checklist items to hide section")
            }
          }
        )

        // Multi-Media Attachments Panel (Images, Drawings, Audio Clips)
        NoteAttachmentsPanel(
          attachments = attachments,
          draftAudioIds = draftAudioIds,
          draftSketchIds = draftSketchIds,
          readOnly = isEffectivelyReadOnly,
          createDrawingFile = createDrawingFile,
          createAudioFile = createAudioFile,
          onRemoveAttachment = { id -> attachments.removeAll { it.id == id } },
          onDrawingSaved = { id, isDraft, path ->
            if (!isDraft) {
              val idx = attachments.indexOfFirst { it.id == id }
              if (idx >= 0) attachments[idx] = attachments[idx].copy(path = path)
            } else {
              attachments.add(
                NoteAttachment(
                  id = id,
                  type = NoteAttachmentType.DRAWING,
                  path = path
                )
              )
              draftSketchIds.remove(id)
            }
          },
          onAudioSaved = { id, isDraft, path, duration ->
            if (!isDraft) {
              val idx = attachments.indexOfFirst { it.id == id }
              if (idx >= 0) attachments[idx] = attachments[idx].copy(path = path, durationSec = duration)
            } else {
              attachments.add(
                NoteAttachment(
                  id = id,
                  type = NoteAttachmentType.AUDIO,
                  path = path,
                  durationSec = duration
                )
              )
              draftAudioIds.remove(id)
            }
          },
          onDismissDraftAudio = { id -> draftAudioIds.remove(id) },
          onDismissDraftSketch = { id -> draftSketchIds.remove(id) }
        )

        // Inline Checklist Panel (Available in ANY note, alongside photos/audio/text!)
        if (checklistVisible) {
          ChecklistEditorPanel(
            checklist = checklist,
            readOnly = isEffectivelyReadOnly,
            newItemText = newItemText,
            onNewItemTextChange = { incoming ->
              val remaining = (MAX_NOTE_WORDS - currentWordCount).coerceAtLeast(0)
              newItemText = if (WordCounter.countWords(incoming) > remaining) {
                WordCounter.enforceMaxWords(incoming, remaining)
              } else {
                incoming
              }
            },
            showCheckedItems = showCheckedItems,
            onToggleShowChecked = { showCheckedItems = !showCheckedItems },
            currentTotalWordCount = currentWordCount,
            onAddItem = {
              val txt = newItemText.trim()
              if (txt.isNotEmpty() && currentWordCount + WordCounter.countWords(txt) <= MAX_NOTE_WORDS) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                checklist.add(ChecklistItem("item_${UUID.randomUUID()}", txt, false))
                newItemText = ""
              }
            }
          )
        }

        // Rich Text / Markdown Formatting & Preview Toolbar
        MarkdownToolbar(
          isPreviewMode = isPreviewRendered,
          readOnly = isEffectivelyReadOnly,
          onTogglePreview = { if (!isEffectivelyReadOnly) markdownPreviewMode = !markdownPreviewMode },
          onAction = { action ->
            val updated = MarkdownFormatter.applyAction(bodyValue, action)
            val remainingBudget = (MAX_NOTE_WORDS - checklistWords).coerceAtLeast(0)
            val finalText = if (currentWordCount >= 99_500 || updated.text.length - bodyValue.text.length > 400) {
              WordCounter.enforceMaxWords(updated.text, remainingBudget)
            } else {
              updated.text
            }
            val maxSnapshots = if (finalText.length > 100_000) 10 else 25
            if (undoStack.size >= maxSnapshots) undoStack.removeAt(0)
            undoStack.add(bodyValue)
            redoStack.clear()
            val nextValue = updated.copy(
              text = finalText,
              selection = TextRange(
                updated.selection.start.coerceAtMost(finalText.length),
                updated.selection.end.coerceAtMost(finalText.length)
              )
            )
            lastUndoCheckpoint = nextValue
            bodyValue = nextValue
          }
        )

        // Markdown Preview OR Rich Text Body Editor (Up to 100,000 words)
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = colors.cardSurface,
          border = BorderStroke(1.dp, colors.borderSubtle),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (!checklistVisible && attachments.isEmpty()) 300.dp else 150.dp)
            .onGloballyPositioned { coords ->
              bodyContainerTopPx = coords.positionInParent().y
            }
        ) {
          Box(modifier = Modifier.padding(16.dp)) {
            if (isPreviewRendered) {
              if (bodyValue.text.isBlank()) {
                Text(
                  text = "Nothing written yet.",
                  fontSize = editorTextSize.bodySizeSp.sp,
                  color = colors.textSecondary.copy(alpha = 0.6f)
                )
              } else {
                val previewAnnotated = remember(
                  bodyValue.text,
                  colors.textPrimary,
                  colors.textSecondary,
                  colors.accent,
                  colors.subtleFill,
                  findQuery,
                  showFindBar,
                  activeMatchOffset
                ) {
                  MarkdownFormatter.renderMarkdownPreview(
                    rawText = bodyValue.text,
                    primaryColor = colors.textPrimary,
                    secondaryColor = colors.textSecondary,
                    accentColor = colors.accent,
                    codeBgColor = colors.subtleFill,
                    findQuery = if (showFindBar) findQuery else "",
                    activeMatchOffset = activeMatchOffset
                  )
                }
                Text(
                  text = previewAnnotated,
                  onTextLayout = { previewLayoutResult = it },
                  fontFamily = InterFontFamily,
                  fontSize = editorTextSize.bodySizeSp.sp,
                  lineHeight = editorTextSize.lineHeightSp.sp,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_markdown_preview")
                )
              }
            } else {
              if (bodyValue.text.isEmpty()) {
                Text(
                  text = "Write your note here... (Markdown supported, up to 100,000 words offline)",
                  fontSize = editorTextSize.bodySizeSp.sp,
                  color = colors.textSecondary.copy(alpha = 0.6f)
                )
              }
              BasicTextField(
                value = bodyValue,
                onValueChange = { incoming ->
                  val remainingBudget = (MAX_NOTE_WORDS - checklistWords).coerceAtLeast(0)
                  val delta = incoming.text.length - bodyValue.text.length
                  val needsWordClamp = delta > 0 && (
                    currentWordCount >= 99_500 ||
                      delta > 500 ||
                      incoming.text.length > 450_000
                    )
                  val safeText = if (needsWordClamp) {
                    WordCounter.enforceMaxWords(incoming.text, remainingBudget)
                  } else {
                    incoming.text
                  }
                  val nextValue = incoming.copy(
                    text = safeText,
                    selection = TextRange(
                      incoming.selection.start.coerceAtMost(safeText.length),
                      incoming.selection.end.coerceAtMost(safeText.length)
                    )
                  )
                  if (safeText != bodyValue.text) {
                    // Instant undo snapshot on large edits/paste or word boundary after >= 8 chars
                    val diffLen = kotlin.math.abs(safeText.length - lastUndoCheckpoint.text.length)
                    val endsWithBoundary = safeText.lastOrNull()?.isWhitespace() == true
                    if (kotlin.math.abs(delta) >= 12 || (endsWithBoundary && diffLen >= 8)) {
                      val maxSnapshots = if (safeText.length > 100_000) 10 else 25
                      if (undoStack.size >= maxSnapshots) undoStack.removeAt(0)
                      undoStack.add(lastUndoCheckpoint)
                      lastUndoCheckpoint = nextValue
                    }
                    redoStack.clear()
                  }
                  bodyValue = nextValue
                },
                onTextLayout = { bodyLayoutResult = it },
                cursorBrush = SolidColor(colors.accent),
                visualTransformation = remember(findQuery, showFindBar, colors.accent, activeMatchOffset) {
                  if (showFindBar && findQuery.isNotBlank()) {
                    HighlightMatchesTransformation(findQuery, colors.accent, activeMatchOffset)
                  } else {
                    VisualTransformation.None
                  }
                },
                textStyle = TextStyle(
                  fontFamily = InterFontFamily,
                  fontSize = editorTextSize.bodySizeSp.sp,
                  lineHeight = editorTextSize.lineHeightSp.sp,
                  color = colors.textPrimary
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = if (!checklistVisible && attachments.isEmpty()) 260.dp else 118.dp)
                  .testTag("editor_body_input")
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }

  if (showReminderDialog) {
    ReminderPickerDialog(
      existingReminderMillis = reminderAtMillis,
      accentColor = colors.accent,
      destructiveColor = destructiveColor,
      onDismiss = { showReminderDialog = false },
      onSetReminder = { millis ->
        showReminderDialog = false
        reminderAtMillis = millis
        onSaveAndAutoSync(buildCurrentNote().copy(reminderAtMillis = millis), false)
        onShowToast(
          if (millis != null) "Reminder set for ${formatReminderLabel(millis)}" else "Reminder cleared"
        )
      }
    )
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Delete Forever?") },
      text = { Text("This note will be permanently wiped from your device.") },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteConfirm = false
            onDeleteForever(buildCurrentNote())
          }
        ) {
          Text("Delete Forever", color = destructiveColor, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun ChecklistEditorPanel(
  checklist: MutableList<ChecklistItem>,
  readOnly: Boolean,
  newItemText: String,
  onNewItemTextChange: (String) -> Unit,
  showCheckedItems: Boolean,
  onToggleShowChecked: () -> Unit,
  currentTotalWordCount: Int,
  onAddItem: () -> Unit,
) {
  val colors = LocalBentoColors.current
  val isMobileBento = LocalAppThemeStyle.current == AppThemeStyle.MOBILE_BENTO
  val checklistAccent = if (isMobileBento) EmeraldAccent else colors.accent
  val unchecked = checklist.filter { !it.done }
  val checked = checklist.filter { it.done }
  val chevronRotation by animateFloatAsState(
    targetValue = if (showCheckedItems) 180f else 0f,
    label = "checked_chevron_rotation"
  )

  fun enforceChecklistEditBudget(oldText: String, newText: String): String {
    val oldWords = WordCounter.countWords(oldText)
    val newWords = WordCounter.countWords(newText)
    if (newWords <= oldWords) return newText
    val budgetForItem = (MAX_NOTE_WORDS - (currentTotalWordCount - oldWords)).coerceAtLeast(0)
    return if (newWords > budgetForItem) WordCounter.enforceMaxWords(newText, budgetForItem) else newText
  }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = colors.cardSurface,
    border = BorderStroke(1.dp, colors.borderSubtle),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      if (unchecked.isEmpty() && checked.isEmpty()) {
        Text("No checklist items yet.", fontSize = 12.5.sp, color = colors.textSecondary)
      }

      unchecked.forEach { item ->
        ChecklistRow(
          item = item,
          readOnly = readOnly,
          onToggle = {
            val idx = checklist.indexOfFirst { it.id == item.id }
            if (idx >= 0) checklist[idx] = item.copy(done = true)
          },
          onTextChange = { updated ->
            val idx = checklist.indexOfFirst { it.id == item.id }
            if (idx >= 0) {
              val safe = enforceChecklistEditBudget(item.text, updated)
              checklist[idx] = item.copy(text = safe)
            }
          },
          onRemove = { checklist.removeAll { it.id == item.id } }
        )
      }

      if (!readOnly) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.subtleFill,
            modifier = Modifier.weight(1f)
          ) {
            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
              if (newItemText.isEmpty()) {
                Text("Add list item...", fontSize = 13.5.sp, color = colors.textSecondary)
              }
              BasicTextField(
                value = newItemText,
                onValueChange = onNewItemTextChange,
                singleLine = true,
                cursorBrush = SolidColor(colors.accent),
                textStyle = TextStyle(fontSize = 13.5.sp, color = colors.textPrimary),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("new_checklist_input")
              )
            }
          }

          Surface(
            onClick = onAddItem,
            shape = RoundedCornerShape(14.dp),
            color = checklistAccent,
            modifier = Modifier.testTag("add_checklist_button")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(Icons.Filled.Add, contentDescription = "Add item", tint = Color.White, modifier = Modifier.size(16.dp))
              Text("Add", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }

      if (checked.isNotEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colors.borderSubtle)
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleShowChecked)
            .padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "${checked.size} checked ${if (checked.size == 1) "item" else "items"}",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary
          )
          Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = if (showCheckedItems) "Collapse checked items" else "Expand checked items",
            tint = colors.textSecondary,
            modifier = Modifier
              .size(16.dp)
              .rotate(chevronRotation)
          )
        }
        if (showCheckedItems) {
          checked.forEach { item ->
            ChecklistRow(
              item = item,
              readOnly = readOnly,
              onToggle = {
                val idx = checklist.indexOfFirst { it.id == item.id }
                if (idx >= 0) checklist[idx] = item.copy(done = false)
              },
              onTextChange = { updated ->
                val idx = checklist.indexOfFirst { it.id == item.id }
                if (idx >= 0) {
                  val safe = enforceChecklistEditBudget(item.text, updated)
                  checklist[idx] = item.copy(text = safe)
                }
              },
              onRemove = { checklist.removeAll { it.id == item.id } }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ChecklistRow(
  item: ChecklistItem,
  readOnly: Boolean,
  onToggle: () -> Unit,
  onTextChange: (String) -> Unit,
  onRemove: () -> Unit,
) {
  val colors = LocalBentoColors.current
  val isMobileBento = LocalAppThemeStyle.current == AppThemeStyle.MOBILE_BENTO
  val checkColor = if (isMobileBento) EmeraldAccent else colors.accent
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Box(
      modifier = Modifier
        .size(22.dp)
        .clip(RoundedCornerShape(6.dp))
        .background(if (item.done) checkColor else Color.Transparent)
        .border(
          width = 1.5.dp,
          color = if (item.done) checkColor else colors.textSecondary.copy(alpha = 0.55f),
          shape = RoundedCornerShape(6.dp)
        )
        .clickable(enabled = !readOnly, onClick = onToggle),
      contentAlignment = Alignment.Center
    ) {
      if (item.done) {
        Icon(Icons.Filled.Check, contentDescription = "Checked", tint = Color.White, modifier = Modifier.size(14.dp))
      }
    }

    Box(modifier = Modifier.weight(1f)) {
      if (item.text.isEmpty()) {
        Text("List item...", fontSize = 14.sp, color = colors.textSecondary.copy(alpha = 0.6f))
      }
      BasicTextField(
        value = item.text,
        onValueChange = { if (!readOnly) onTextChange(it) },
        readOnly = readOnly,
        cursorBrush = SolidColor(colors.accent),
        textStyle = TextStyle(
          fontFamily = InterFontFamily,
          fontSize = 14.sp,
          color = if (item.done) colors.textSecondary else colors.textPrimary,
          textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
        ),
        modifier = Modifier.fillMaxWidth()
      )
    }

    if (!readOnly) {
      IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
        Icon(Icons.Filled.Close, contentDescription = "Remove item", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
      }
    }
  }
}

private class HighlightMatchesTransformation(
  private val query: String,
  private val highlightColor: Color,
  private val activeOffset: Int,
) : VisualTransformation {
  override fun filter(text: AnnotatedString): TransformedText {
    if (query.isBlank()) return TransformedText(text, OffsetMapping.Identity)
    val raw = text.text
    val annotated = buildAnnotatedString {
      append(raw)
      val qLen = query.length.coerceAtLeast(1)
      // Center scan window around activeOffset on large/dense notes so current match is always highlighted
      val scanStart = if (activeOffset > 8_000 && raw.length > 30_000) {
        (activeOffset - 12_000).coerceAtLeast(0)
      } else {
        0
      }
      var idx = raw.indexOf(query, startIndex = scanStart, ignoreCase = true)
      var styledCount = 0
      var activeStyled = false
      while (idx >= 0 && styledCount < 250) {
        val isActive = activeOffset >= 0 && idx == activeOffset
        if (isActive) activeStyled = true
        addStyle(
          style = SpanStyle(
            background = highlightColor.copy(alpha = if (isActive) 0.72f else 0.25f),
            color = if (isActive) Color.White else Color.Unspecified,
            fontWeight = FontWeight.Bold
          ),
          start = idx,
          end = (idx + query.length).coerceAtMost(raw.length)
        )
        styledCount++
        idx = raw.indexOf(query, startIndex = idx + qLen, ignoreCase = true)
      }
      if (!activeStyled && activeOffset in 0 until raw.length) {
        addStyle(
          style = SpanStyle(
            background = highlightColor.copy(alpha = 0.72f),
            color = Color.White,
            fontWeight = FontWeight.Bold
          ),
          start = activeOffset,
          end = (activeOffset + query.length).coerceAtMost(raw.length)
        )
      }
    }
    return TransformedText(annotated, OffsetMapping.Identity)
  }
}
