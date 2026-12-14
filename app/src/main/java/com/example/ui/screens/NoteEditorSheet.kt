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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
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
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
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
import com.example.security.CryptoManager
import com.example.ui.components.EditorHelpModal
import com.example.ui.components.EditorInsertBlockSheet
import com.example.ui.components.EditorLabelsSheet
import com.example.ui.components.EditorMoreOptionsSheet
import com.example.ui.components.FullScreenSketchModal
import com.example.ui.components.MarkdownAction
import com.example.ui.components.MarkdownFormatter
import com.example.ui.components.MarkdownToolbar
import com.example.ui.components.ReminderPickerDialog
import com.example.ui.components.RichInlineSpan
import com.example.ui.components.RichInlineStyle
import com.example.ui.components.RichTextDocument
import com.example.ui.components.RichTextEngine
import com.example.ui.components.RichTextVisualTransformation
import com.example.ui.components.VoiceMemoAttachmentCard
import com.example.ui.components.VoiceRecorderBar
import com.example.ui.components.formatReminderLabel
import com.example.ui.components.stretchOverscroll
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBentoColors
import java.io.File
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val EditorCrimson = Color(0xFFE13227)

private enum class EditorBoxPanel { COLOR, FORMAT }
private enum class EditorOverlaySheet { ADD, MORE, CATEGORY }

private data class RichUndoSnapshot(
  val title: String,
  val checklist: List<ChecklistItem>,
  val value: TextFieldValue,
  val document: RichTextDocument,
  val activeStyles: Set<RichInlineStyle>,
)

private data class NoteEditorSnapshot(
  val title: String,
  val bodyText: String,
  val inlineSpans: List<RichInlineSpan>,
  val headingLevels: Map<Int, Int>,
  val folder: String,
  val pinned: Boolean,
  val locked: Boolean,
  val colorTag: NoteColorTag,
  val reminderAtMillis: Long?,
  val attachments: List<NoteAttachment>,
  val checklist: List<ChecklistItem>,
) {
  companion object {
    fun from(note: NoteItem, initialDoc: RichTextDocument): NoteEditorSnapshot = NoteEditorSnapshot(
      title = note.title,
      bodyText = initialDoc.text,
      inlineSpans = initialDoc.inlineSpans,
      headingLevels = initialDoc.headingLevels,
      folder = note.folder,
      pinned = note.pinned,
      locked = note.locked,
      colorTag = note.colorTag,
      reminderAtMillis = note.reminderAtMillis,
      attachments = note.resolvedAttachments(),
      checklist = note.checklist.filter { it.text.isNotBlank() }
    )
  }
}

@Composable
fun NoteEditorSheet(
  initialNote: NoteItem,
  folders: List<FolderItem>,
  editorTextSize: EditorTextSize,
  appLockEnabled: Boolean,
  isAppLocked: Boolean = false,
  liveReminderAtMillis: Long? = initialNote.reminderAtMillis,
  onLaunchingSystemPicker: () -> Unit = {},
  onSaveAndAutoSync: (NoteItem, showToast: Boolean) -> Unit,
  onClose: () -> Unit,
  onDuplicateNote: (NoteItem) -> Unit = {},
  onCreateFolder: (String) -> Unit = {},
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
  val isDark = colors.isDark
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  // Pitch-dark HTML palette (with clean light mode counterpart)
  val shellBg = if (isDark) Color(0xFF0B0B0B) else Color(0xFFF6F6F8)
  val pillBg = if (isDark) Color(0xFF161616) else Color.White
  val pillBorder = if (isDark) Color(0xFF262626) else Color(0xFFE2E2E8)
  val panelInnerBg = if (isDark) Color(0xFF1A1A1C) else Color(0xFFF3F3F6)
  val panelInnerBorder = if (isDark) Color(0xFF2A2A2D) else Color(0xFFE2E2E8)
  val circleBtnBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF1F1F5)
  val circleBtnBorder = if (isDark) Color(0xFF2B2B2E) else Color(0xFFDFDFE6)
  val subtleDivider = if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFE5E5EA)
  val textPrimary = if (isDark) Color(0xFFF3F4F6) else Color(0xFF141416)
  val textBody = if (isDark) Color(0xFFE4E4E7) else Color(0xFF1F1F24)
  val textMuted = if (isDark) Color(0xFF8E8E93) else Color(0xFF6B6B73)
  val placeholderCol = if (isDark) Color(0xFF52525B) else Color(0xFF9E9EA8)

  val initialRichDoc = remember(initialNote.id) { RichTextEngine.fromMarkdown(initialNote.body) }
  var title by remember(initialNote.id) { mutableStateOf(initialNote.title) }
  var richDoc by remember(initialNote.id) { mutableStateOf(initialRichDoc) }
  var bodyValue by remember(initialNote.id) {
    mutableStateOf(TextFieldValue(initialRichDoc.text, TextRange(initialRichDoc.text.length)))
  }
  var activeTypingStyles by remember(initialNote.id) { mutableStateOf(emptySet<RichInlineStyle>()) }
  var folder by remember(initialNote.id) { mutableStateOf(initialNote.folder) }
  var pinned by remember(initialNote.id) { mutableStateOf(initialNote.pinned) }
  var locked by remember(initialNote.id) { mutableStateOf(initialNote.locked) }
  var colorTag by remember(initialNote.id) { mutableStateOf(initialNote.colorTag) }
  var reminderAtMillis by remember(initialNote.id) { mutableStateOf(initialNote.reminderAtMillis) }
  var lastEditedMillis by remember(initialNote.id) { mutableLongStateOf(initialNote.updatedAtMillis) }

  val initialResolvedAttachments = remember(initialNote.id) { initialNote.resolvedAttachments() }
  val attachments = remember(initialNote.id) {
    mutableStateListOf<NoteAttachment>().apply { addAll(initialResolvedAttachments) }
  }
  val checklist = remember(initialNote.id) {
    mutableStateListOf<ChecklistItem>().apply { addAll(initialNote.checklist) }
  }

  var lastSyncedSnapshot by remember(initialNote.id) {
    mutableStateOf(NoteEditorSnapshot.from(initialNote, initialRichDoc))
  }

  var lastObservedLiveReminder by remember(initialNote.id) { mutableStateOf(liveReminderAtMillis) }
  LaunchedEffect(liveReminderAtMillis) {
    if (lastObservedLiveReminder != null && liveReminderAtMillis == null) {
      reminderAtMillis = null
      lastSyncedSnapshot = lastSyncedSnapshot.copy(reminderAtMillis = null)
    }
    lastObservedLiveReminder = liveReminderAtMillis
  }

  // Undo & Redo stacks preserving cursor selection, title, checklist and rich formatting spans
  val undoStack = remember(initialNote.id) { mutableStateListOf<RichUndoSnapshot>() }
  val redoStack = remember(initialNote.id) { mutableStateListOf<RichUndoSnapshot>() }
  var lastUndoCheckpoint by remember(initialNote.id) {
    mutableStateOf(
      RichUndoSnapshot(
        title = initialNote.title,
        checklist = initialNote.checklist.toList(),
        value = TextFieldValue(initialRichDoc.text, TextRange(initialRichDoc.text.length)),
        document = initialRichDoc,
        activeStyles = emptySet()
      )
    )
  }

  var readOnlyMode by remember(initialNote.id) {
    mutableStateOf(initialNote.trashed || initialNote.decryptionError)
  }
  val isEffectivelyReadOnly = readOnlyMode || initialNote.trashed || initialNote.decryptionError
  var markdownPreviewMode by remember(initialNote.id) { mutableStateOf(false) }

  var activeBoxPanel by remember(initialNote.id) { mutableStateOf<EditorBoxPanel?>(null) }
  var activeOverlaySheet by remember(initialNote.id) { mutableStateOf<EditorOverlaySheet?>(null) }
  var showHelpModal by remember(initialNote.id) { mutableStateOf(false) }
  var showFindBar by remember(initialNote.id) { mutableStateOf(false) }
  var findQuery by remember(initialNote.id) { mutableStateOf("") }
  var activeMatchIndex by remember(initialNote.id) { mutableIntStateOf(0) }
  var showDeleteConfirm by remember(initialNote.id) { mutableStateOf(false) }
  var showReminderDialog by remember(initialNote.id) { mutableStateOf(false) }
  var previewImagePath by remember(initialNote.id) { mutableStateOf<String?>(null) }

  var showSketchModal by remember(initialNote.id) {
    mutableStateOf(
      !initialNote.trashed &&
        initialNote.mode == NoteMode.DRAWING &&
        initialResolvedAttachments.none { it.type == NoteAttachmentType.DRAWING }
    )
  }
  var editingSketchAttachmentId by remember(initialNote.id) { mutableStateOf<String?>(null) }
  var sketchRenderVersion by remember(initialNote.id) { mutableIntStateOf(0) }

  var showVoiceRecorder by remember(initialNote.id) {
    mutableStateOf(
      !initialNote.trashed &&
        initialNote.mode == NoteMode.AUDIO &&
        initialResolvedAttachments.none { it.type == NoteAttachmentType.AUDIO }
    )
  }

  var pendingChecklistFocusId by remember(initialNote.id) { mutableStateOf<String?>(null) }
  val bodyFocusRequester = remember { FocusRequester() }
  var bodyFocusTrigger by remember { mutableIntStateOf(0) }

  LaunchedEffect(bodyFocusTrigger) {
    if (bodyFocusTrigger > 0 && !markdownPreviewMode && !isEffectivelyReadOnly) {
      delay(40L)
      runCatching { bodyFocusRequester.requestFocus() }
    }
  }

  val editorScrollState = rememberScrollState()
  var bodyLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
  var previewLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
  var bodyContainerTopPx by remember { mutableFloatStateOf(0f) }

  // Word counting (offloaded on large notes)
  val checklistWords = remember(checklist.toList()) {
    WordCounter.countChecklistWords(checklist)
  }
  var bodyWordCount by remember(initialNote.id) {
    mutableIntStateOf(WordCounter.countWords(initialRichDoc.text))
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

  // Debounced undo checkpointing after typing/checklist/title pause
  val checklistSnapshotForUndo = checklist.toList()
  LaunchedEffect(title, checklistSnapshotForUndo, richDoc) {
    val currentTitle = title
    val currentChecklist = checklistSnapshotForUndo
    val currentDoc = richDoc
    val currentVal = bodyValue
    val currentStyles = activeTypingStyles
    val changed = currentTitle != lastUndoCheckpoint.title ||
      currentChecklist != lastUndoCheckpoint.checklist ||
      currentDoc != lastUndoCheckpoint.document
    if (changed) {
      delay(450L)
      if (title == currentTitle &&
        checklist.toList() == currentChecklist &&
        richDoc == currentDoc &&
        (currentTitle != lastUndoCheckpoint.title ||
          currentChecklist != lastUndoCheckpoint.checklist ||
          currentDoc != lastUndoCheckpoint.document)
      ) {
        val maxSnapshots = if (currentDoc.text.length > 100_000) 10 else 25
        if (undoStack.size >= maxSnapshots) undoStack.removeAt(0)
        undoStack.add(lastUndoCheckpoint)
        lastUndoCheckpoint = RichUndoSnapshot(
          title = currentTitle,
          checklist = currentChecklist,
          value = currentVal,
          document = currentDoc,
          activeStyles = currentStyles
        )
      }
    }
  }

  val isPreviewRendered = markdownPreviewMode || isEffectivelyReadOnly

  val previewMarkdownSource = remember(isPreviewRendered, richDoc) {
    if (!isPreviewRendered || richDoc.text.isBlank()) "" else RichTextEngine.toMarkdown(richDoc)
  }

  var basePreviewAnnotated by remember(initialNote.id) { mutableStateOf(AnnotatedString("")) }
  LaunchedEffect(
    isPreviewRendered,
    previewMarkdownSource,
    textPrimary,
    textMuted,
    circleBtnBg,
  ) {
    if (!isPreviewRendered || previewMarkdownSource.isBlank()) {
      basePreviewAnnotated = AnnotatedString("")
    } else if (previewMarkdownSource.length <= 12_000) {
      basePreviewAnnotated = MarkdownFormatter.renderMarkdownPreview(
        rawText = previewMarkdownSource,
        primaryColor = textPrimary,
        secondaryColor = textMuted,
        accentColor = EditorCrimson,
        codeBgColor = circleBtnBg
      )
    } else {
      val snapshot = previewMarkdownSource
      val rendered = withContext(Dispatchers.Default) {
        MarkdownFormatter.renderMarkdownPreview(
          rawText = snapshot,
          primaryColor = textPrimary,
          secondaryColor = textMuted,
          accentColor = EditorCrimson,
          codeBgColor = circleBtnBg
        )
      }
      basePreviewAnnotated = rendered
    }
  }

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

  LaunchedEffect(activeMatchIndex, matchIndices, showFindBar, isPreviewRendered) {
    if (!showFindBar || findQuery.isBlank() || activeMatchOffset < 0) return@LaunchedEffect
    val layout = if (isPreviewRendered) previewLayoutResult else bodyLayoutResult
    layout ?: return@LaunchedEffect
    val safeOffset = activeMatchOffset.coerceIn(0, layout.layoutInput.text.length)
    val box = layout.getBoundingBox(safeOffset)
    val targetScrollPx = (bodyContainerTopPx + box.top - 120f).toInt().coerceAtLeast(0)
    editorScrollState.animateScrollTo(targetScrollPx)
  }

  fun currentSnapshot(): NoteEditorSnapshot = NoteEditorSnapshot(
    title = title,
    bodyText = richDoc.text,
    inlineSpans = richDoc.inlineSpans,
    headingLevels = richDoc.headingLevels,
    folder = folder,
    pinned = pinned,
    locked = locked,
    colorTag = colorTag,
    reminderAtMillis = reminderAtMillis,
    attachments = attachments.toList(),
    checklist = checklist.filter { it.text.isNotBlank() }
  )

  fun resolveEffectiveMode(): NoteMode {
    if (attachments.any { it.type == NoteAttachmentType.IMAGE }) return NoteMode.IMAGE
    if (attachments.any { it.type == NoteAttachmentType.DRAWING }) return NoteMode.DRAWING
    if (attachments.any { it.type == NoteAttachmentType.AUDIO }) return NoteMode.AUDIO
    if (checklist.any { it.text.isNotBlank() } || checklist.isNotEmpty()) return NoteMode.LIST
    return NoteMode.TEXT
  }

  fun buildCurrentNote(): NoteItem {
    val currentAttachments = attachments.toList()
    val firstMedia = currentAttachments.firstOrNull()?.path
    val audioDur = currentAttachments.firstOrNull { it.type == NoteAttachmentType.AUDIO }?.durationSec ?: 0
    val serializedMarkdown = RichTextEngine.toMarkdown(richDoc)
    return initialNote.copy(
      title = title,
      body = serializedMarkdown,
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

  fun saveIfDirty(showToast: Boolean) {
    if (initialNote.trashed || initialNote.decryptionError) return
    val snap = currentSnapshot()
    if (snap != lastSyncedSnapshot) {
      val built = buildCurrentNote()
      lastSyncedSnapshot = snap
      lastEditedMillis = built.updatedAtMillis
      onSaveAndAutoSync(built, showToast)
    }
  }

  var handledTerminalAction by remember(initialNote.id) { mutableStateOf(false) }
  val latestSaveIfDirty by rememberUpdatedState { saveIfDirty(showToast = false) }
  val latestHandledTerminal by rememberUpdatedState(handledTerminalAction)
  DisposableEffect(initialNote.id) {
    onDispose {
      if (!latestHandledTerminal) {
        latestSaveIfDirty()
      }
    }
  }

  fun saveAndClose() {
    handledTerminalAction = true
    saveIfDirty(showToast = true)
    onClose()
  }

  BackHandler(
    enabled = !showSketchModal &&
      activeOverlaySheet == null &&
      !showHelpModal &&
      previewImagePath == null
  ) {
    saveAndClose()
  }

  // Debounced auto-save ONLY when user actually changed content/metadata
  LaunchedEffect(
    title,
    richDoc,
    folder,
    pinned,
    locked,
    colorTag,
    reminderAtMillis,
    attachments.toList(),
    checklist.toList()
  ) {
    if (initialNote.trashed || initialNote.decryptionError) return@LaunchedEffect
    val snap = currentSnapshot()
    if (snap == lastSyncedSnapshot) return@LaunchedEffect
    delay(800L)
    if (currentSnapshot() != lastSyncedSnapshot) {
      val built = buildCurrentNote()
      lastSyncedSnapshot = currentSnapshot()
      lastEditedMillis = built.updatedAtMillis
      onSaveAndAutoSync(built, false)
    }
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
    if (initialNote.trashed || initialNote.decryptionError) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      !ReminderScheduler.hasNotificationPermission(context)
    ) {
      onLaunchingSystemPicker()
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      showReminderDialog = true
    }
  }

  fun addChecklistItemAndFocus() {
    if (isEffectivelyReadOnly) return
    val newId = "item_${UUID.randomUUID()}"
    checklist.add(ChecklistItem(newId, "", false))
    pendingChecklistFocusId = newId
    redoStack.clear()
    lastEditedMillis = System.currentTimeMillis()
  }

  fun applyMarkdownFormatting(action: MarkdownAction) {
    if (isEffectivelyReadOnly) return
    if (markdownPreviewMode) {
      markdownPreviewMode = false
    }
    val result = RichTextEngine.applyAction(
      currentDoc = richDoc,
      currentValue = bodyValue,
      activeTypingStyles = activeTypingStyles,
      action = action
    )
    if (result.document != richDoc) {
      val maxSnapshots = if (result.document.text.length > 100_000) 10 else 25
      if (undoStack.size >= maxSnapshots) undoStack.removeAt(0)
      undoStack.add(RichUndoSnapshot(title, checklist.toList(), bodyValue, richDoc, activeTypingStyles))
      redoStack.clear()
      val nextSnapshot = RichUndoSnapshot(
        title = title,
        checklist = checklist.toList(),
        value = result.value,
        document = result.document,
        activeStyles = result.activeTypingStyles
      )
      lastUndoCheckpoint = nextSnapshot
      lastEditedMillis = System.currentTimeMillis()
    }
    richDoc = result.document
    bodyValue = result.value
    activeTypingStyles = result.activeTypingStyles
    bodyFocusTrigger++
  }

  fun shareNoteWithAttachments() {
    val shareTitle = title
    val shareBody = buildString {
      if (shareTitle.isNotBlank()) appendLine(shareTitle)
      if (checklist.isNotEmpty()) {
        checklist.filter { it.text.isNotBlank() }.forEach { item ->
          appendLine("${if (item.done) "[x]" else "[ ]"} ${item.text}")
        }
      }
      if (bodyValue.text.isNotBlank()) append(bodyValue.text)
    }.trim()
    val currentAttachments = attachments.toList()

    scope.launch {
      val (uris, firstValidType) = withContext(Dispatchers.IO) {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        exportsDir.listFiles()?.forEach { old -> runCatching { old.delete() } }

        val collectedUris = ArrayList<Uri>()
        var firstType: NoteAttachmentType? = null
        currentAttachments.forEach { att ->
          val sourceFile = File(att.path)
          if (sourceFile.exists() && sourceFile.length() > 0L) {
            val shareFile = if (CryptoManager.isEncryptedMediaFile(sourceFile)) {
              val decrypted = CryptoManager.readDecryptedMediaBytes(sourceFile)
              if (decrypted != null && decrypted.isNotEmpty()) {
                val ext = sourceFile.extension.ifBlank {
                  if (att.type == NoteAttachmentType.AUDIO) "m4a" else "png"
                }
                File(exportsDir, "share_${UUID.randomUUID()}.$ext").also { tmp ->
                  tmp.writeBytes(decrypted)
                }
              } else {
                null
              }
            } else {
              sourceFile
            }
            if (shareFile != null && shareFile.exists()) {
              runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)
              }.getOrNull()?.let { uri ->
                if (firstType == null) firstType = att.type
                collectedUris.add(uri)
              }
            }
          }
        }
        collectedUris to firstType
      }

      val intent = when {
        uris.isEmpty() -> Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_SUBJECT, shareTitle.ifBlank { "My Notes" })
          putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        uris.size == 1 -> {
          val mime = if (firstValidType == NoteAttachmentType.AUDIO) "audio/*" else "image/*"
          Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uris.first())
            putExtra(Intent.EXTRA_SUBJECT, shareTitle.ifBlank { "My Notes" })
            if (shareBody.isNotBlank()) putExtra(Intent.EXTRA_TEXT, shareBody)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          }
        }
        else -> Intent(Intent.ACTION_SEND_MULTIPLE).apply {
          type = "*/*"
          putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
          putExtra(Intent.EXTRA_SUBJECT, shareTitle.ifBlank { "My Notes" })
          if (shareBody.isNotBlank()) putExtra(Intent.EXTRA_TEXT, shareBody)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      }
      onLaunchingSystemPicker()
      context.startActivity(Intent.createChooser(intent, "Share Note"))
    }
  }

  val targetCardBg = colorTag.surfaceColor(isDark)
  val animatedCardBg by animateColorAsState(
    targetValue = targetCardBg,
    animationSpec = tween(durationMillis = 250),
    label = "note_card_bg"
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(shellBg)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding()
        .widthIn(max = 680.dp)
        .align(Alignment.TopCenter)
        .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
      // Top Bar (X, Folder ▾, Undo, Redo, Bell, Search, Pin)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Surface(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              saveAndClose()
            },
            shape = CircleShape,
            color = pillBg,
            border = BorderStroke(1.dp, pillBorder),
            modifier = Modifier
              .size(40.dp)
              .testTag("editor_close_button")
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Save and close",
                tint = textPrimary,
                modifier = Modifier.size(16.dp)
              )
            }
          }

          Surface(
            onClick = {
              if (!initialNote.trashed && !initialNote.decryptionError) {
                activeOverlaySheet = EditorOverlaySheet.CATEGORY
              }
            },
            shape = CircleShape,
            color = pillBg,
            border = BorderStroke(1.dp, pillBorder),
            modifier = Modifier
              .height(40.dp)
              .testTag("editor_folder_selector")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Text(
                text = folder,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              if (!initialNote.trashed && !initialNote.decryptionError) {
                Icon(
                  imageVector = Icons.Filled.KeyboardArrowDown,
                  contentDescription = "Select folder",
                  tint = textMuted,
                  modifier = Modifier.size(14.dp)
                )
              }
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          IconButton(
            onClick = {
              if (undoStack.isNotEmpty() && !isEffectivelyReadOnly) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val maxSnapshots = if (bodyValue.text.length > 100_000) 10 else 25
                if (redoStack.size >= maxSnapshots) redoStack.removeAt(0)
                redoStack.add(
                  RichUndoSnapshot(title, checklist.toList(), bodyValue, richDoc, activeTypingStyles)
                )
                val prev = undoStack.removeAt(undoStack.lastIndex)
                lastUndoCheckpoint = prev
                title = prev.title
                checklist.clear()
                checklist.addAll(prev.checklist)
                bodyValue = prev.value
                richDoc = prev.document
                activeTypingStyles = prev.activeStyles
                lastEditedMillis = System.currentTimeMillis()
              }
            },
            enabled = undoStack.isNotEmpty() && !isEffectivelyReadOnly,
            modifier = Modifier
              .size(34.dp)
              .testTag("editor_undo_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Undo,
              contentDescription = "Undo",
              tint = if (undoStack.isNotEmpty() && !isEffectivelyReadOnly) textPrimary else textMuted.copy(alpha = 0.35f),
              modifier = Modifier.size(17.dp)
            )
          }

          IconButton(
            onClick = {
              if (redoStack.isNotEmpty() && !isEffectivelyReadOnly) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val maxSnapshots = if (bodyValue.text.length > 100_000) 10 else 25
                if (undoStack.size >= maxSnapshots) undoStack.removeAt(0)
                undoStack.add(
                  RichUndoSnapshot(title, checklist.toList(), bodyValue, richDoc, activeTypingStyles)
                )
                val next = redoStack.removeAt(redoStack.lastIndex)
                lastUndoCheckpoint = next
                title = next.title
                checklist.clear()
                checklist.addAll(next.checklist)
                bodyValue = next.value
                richDoc = next.document
                activeTypingStyles = next.activeStyles
                lastEditedMillis = System.currentTimeMillis()
              }
            },
            enabled = redoStack.isNotEmpty() && !isEffectivelyReadOnly,
            modifier = Modifier
              .size(34.dp)
              .testTag("editor_redo_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Redo,
              contentDescription = "Redo",
              tint = if (redoStack.isNotEmpty() && !isEffectivelyReadOnly) textPrimary else textMuted.copy(alpha = 0.35f),
              modifier = Modifier.size(17.dp)
            )
          }

          if (!initialNote.trashed && !initialNote.decryptionError) {
            IconButton(
              onClick = { openReminderPicker() },
              modifier = Modifier
                .size(34.dp)
                .testTag("editor_reminder_button")
            ) {
              Icon(
                imageVector = if (reminderAtMillis != null) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone,
                contentDescription = "Set reminder",
                tint = if (reminderAtMillis != null) EditorCrimson else textPrimary,
                modifier = Modifier.size(17.dp)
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
              tint = if (showFindBar) EditorCrimson else textPrimary,
              modifier = Modifier.size(17.dp)
            )
          }

          if (!initialNote.trashed && !initialNote.decryptionError) {
            Spacer(modifier = Modifier.size(4.dp))
            Surface(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                pinned = !pinned
                onShowToast(if (pinned) "Note pinned" else "Unpinned")
              },
              shape = CircleShape,
              color = pillBg,
              border = BorderStroke(1.dp, if (pinned) EditorCrimson else pillBorder),
              modifier = Modifier
                .size(40.dp)
                .testTag("editor_pin_button")
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                  contentDescription = "Pin note",
                  tint = if (pinned) EditorCrimson else textPrimary,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }
        }
      }

      // Expandable Find in Note Bar
      AnimatedVisibility(visible = showFindBar) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = pillBg,
          border = BorderStroke(1.dp, if (findQuery.isNotEmpty()) EditorCrimson.copy(alpha = 0.7f) else pillBorder),
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = null,
              tint = textMuted,
              modifier = Modifier.size(16.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
              if (findQuery.isEmpty()) {
                Text("Find in note...", color = placeholderCol, fontSize = 13.5.sp)
              }
              BasicTextField(
                value = findQuery,
                onValueChange = {
                  findQuery = it
                  activeMatchIndex = 0
                },
                singleLine = true,
                cursorBrush = SolidColor(EditorCrimson),
                textStyle = TextStyle(fontSize = 13.5.sp, color = textPrimary),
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
                color = if (matchIndices.isEmpty()) textMuted else EditorCrimson,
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
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Previous match", tint = textPrimary)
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
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Next match", tint = textPrimary)
              }
            }
            IconButton(
              onClick = {
                showFindBar = false
                findQuery = ""
              },
              modifier = Modifier
                .size(28.dp)
                .testTag("editor_find_close")
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Close find", tint = textMuted, modifier = Modifier.size(16.dp))
            }
          }
        }
      }

      // Trash / Decryption Error Read-Only Banners
      if (initialNote.trashed) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = EditorCrimson.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, EditorCrimson.copy(alpha = 0.35f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "This note is in Trash (read-only)",
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
              color = EditorCrimson
            )
            TextButton(onClick = {
              handledTerminalAction = true
              onRestoreFromTrash(buildCurrentNote())
            }) {
              Text("Restore", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EditorCrimson)
            }
          }
        }
      } else if (initialNote.decryptionError) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = EditorCrimson.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, EditorCrimson.copy(alpha = 0.35f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .testTag("editor_decryption_error_banner")
        ) {
          Text(
            text = "Decryption unavailable — this note is locked in read-only mode so its stored data isn't overwritten.",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = EditorCrimson,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp)
          )
        }
      }

      // Title + Mode/Preview Badge Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(modifier = Modifier.weight(1f)) {
          if (title.isEmpty()) {
            Text(
              text = "Note title...",
              fontFamily = InterFontFamily,
              fontSize = 22.sp,
              fontWeight = FontWeight.Medium,
              color = placeholderCol
            )
          }
          BasicTextField(
            value = title,
            onValueChange = {
              if (!isEffectivelyReadOnly) {
                title = it
                redoStack.clear()
                lastEditedMillis = System.currentTimeMillis()
              }
            },
            readOnly = isEffectivelyReadOnly,
            singleLine = true,
            cursorBrush = SolidColor(EditorCrimson),
            textStyle = TextStyle(
              fontFamily = InterFontFamily,
              fontSize = 22.sp,
              fontWeight = FontWeight.Medium,
              color = textPrimary,
              letterSpacing = (-0.3).sp
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("editor_title_input")
          )
        }

        if (isPreviewRendered) {
          Surface(
            shape = CircleShape,
            color = pillBg,
            border = BorderStroke(1.dp, EditorCrimson.copy(alpha = 0.55f))
          ) {
            Text(
              text = "PREVIEW",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              letterSpacing = 0.8.sp,
              color = EditorCrimson,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Clean Word Count + Compact Status Badges Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        val formattedCount = remember(currentWordCount) {
          NumberFormat.getIntegerInstance(Locale.US).format(currentWordCount)
        }
        val wordColor = when {
          currentWordCount >= MAX_NOTE_WORDS -> EditorCrimson
          currentWordCount >= 95_000 -> Color(0xFFEAB308)
          else -> textMuted
        }
        val wordLabel = if (currentWordCount == 1) "word" else "words"
        val wordCountText = if (currentWordCount >= 90_000) {
          "$formattedCount / 100,000 $wordLabel"
        } else {
          "$formattedCount $wordLabel"
        }
        Text(
          text = wordCountText,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 12.sp,
          color = wordColor
        )

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
          reminderAtMillis?.let { reminderMs ->
            Surface(
              onClick = { if (!initialNote.trashed && !initialNote.decryptionError) openReminderPicker() },
              shape = CircleShape,
              color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFEEEEF3),
              border = BorderStroke(1.dp, pillBorder),
              modifier = Modifier.testTag("editor_reminder_chip")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = EditorCrimson, modifier = Modifier.size(10.dp))
                Text(
                  text = formatReminderLabel(reminderMs),
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Medium,
                  color = textPrimary
                )
              }
            }
          }

          if (locked) {
            Surface(
              shape = CircleShape,
              color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFEEEEF3),
              border = BorderStroke(1.dp, pillBorder)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = textMuted, modifier = Modifier.size(10.dp))
                Text("Locked", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = textMuted)
              }
            }
          }

          if (readOnlyMode && !initialNote.trashed && !initialNote.decryptionError) {
            Surface(
              onClick = { readOnlyMode = false },
              shape = CircleShape,
              color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFEEEEF3),
              border = BorderStroke(1.dp, pillBorder)
            ) {
              Text(
                text = "Reading Mode",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = textMuted,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Main Note Body Card (Tools & 4 Bottom Buttons neatly tucked INSIDE)
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = animatedCardBg,
        border = BorderStroke(1.dp, pillBorder),
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          // Inner Scrollable Content Area (Attachments, Checklist, Body / Preview)
          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .stretchOverscroll()
              .verticalScroll(editorScrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            // 1. Attached Photos, Sketches & Voice Memos
            attachments.forEach { att ->
              key(att.id) {
                val mediaFile = remember(att.path) { File(att.path) }
                if (att.type == NoteAttachmentType.AUDIO) {
                  VoiceMemoAttachmentCard(
                    audioPath = att.path,
                    durationSec = att.durationSec,
                    readOnly = isEffectivelyReadOnly,
                    onRemove = { attachments.removeAll { it.id == att.id } },
                    onShowToast = onShowToast
                  )
                } else if (mediaFile.exists()) {
                  val cardBg = if (isDark) Color(0xFF0B0B0B) else Color(0xFFF4F4F6)
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, pillBorder),
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Column {
                      val modelRequest = if (att.type == NoteAttachmentType.DRAWING) {
                        ImageRequest.Builder(context)
                          .data(mediaFile)
                          .memoryCacheKey("${att.id}_$sketchRenderVersion")
                          .diskCachePolicy(CachePolicy.DISABLED)
                          .build()
                      } else {
                        mediaFile
                      }
                      AsyncImage(
                        model = modelRequest,
                        contentDescription = if (att.type == NoteAttachmentType.DRAWING) "Sketch" else "Photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                          .fillMaxWidth()
                          .heightIn(min = 100.dp, max = 185.dp)
                          .clickable {
                            if (att.type == NoteAttachmentType.DRAWING && !isEffectivelyReadOnly) {
                              editingSketchAttachmentId = att.id
                              showSketchModal = true
                            } else {
                              previewImagePath = att.path
                            }
                          }
                      )
                      Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(pillBorder))
                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Text(
                          text = if (att.type == NoteAttachmentType.DRAWING) "sketch" else "photo",
                          fontFamily = JetBrainsMonoFontFamily,
                          fontSize = 11.sp,
                          color = textMuted
                        )
                        if (!isEffectivelyReadOnly) {
                          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (att.type == NoteAttachmentType.DRAWING) {
                              Text(
                                text = "Edit",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = textPrimary,
                                modifier = Modifier.clickable {
                                  editingSketchAttachmentId = att.id
                                  showSketchModal = true
                                }
                              )
                            }
                            Text(
                              text = "Remove",
                              fontSize = 11.5.sp,
                              fontWeight = FontWeight.Medium,
                              color = EditorCrimson,
                              modifier = Modifier.clickable {
                                attachments.removeAll { it.id == att.id }
                              }
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            // 2. Checklist Items inside the card
            if (checklist.isNotEmpty()) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                checklist.forEach { item ->
                  key(item.id) {
                    val rowFocusRequester = remember { FocusRequester() }
                    LaunchedEffect(pendingChecklistFocusId) {
                      if (pendingChecklistFocusId == item.id) {
                        delay(40L)
                        runCatching { rowFocusRequester.requestFocus() }
                        pendingChecklistFocusId = null
                      }
                    }

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                      Box(
                        modifier = Modifier
                          .size(20.dp)
                          .clip(RoundedCornerShape(6.dp))
                          .background(if (item.done) EditorCrimson else Color.Transparent)
                          .border(
                            width = 1.5.dp,
                            color = if (item.done) EditorCrimson else Color(0xFF3F3F46),
                            shape = RoundedCornerShape(6.dp)
                          )
                          .clickable(enabled = !isEffectivelyReadOnly) {
                            val idx = checklist.indexOfFirst { it.id == item.id }
                            if (idx >= 0) {
                              checklist[idx] = item.copy(done = !item.done)
                              redoStack.clear()
                              lastEditedMillis = System.currentTimeMillis()
                            }
                          },
                        contentAlignment = Alignment.Center
                      ) {
                        if (item.done) {
                          Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Checked",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                          )
                        }
                      }

                      Box(modifier = Modifier.weight(1f)) {
                        if (item.text.isEmpty()) {
                          Text("Checklist item...", fontSize = 14.sp, color = placeholderCol)
                        }
                        BasicTextField(
                          value = item.text,
                          onValueChange = { incoming ->
                            if (!isEffectivelyReadOnly) {
                              val oldWords = WordCounter.countWords(item.text)
                              val newWords = WordCounter.countWords(incoming)
                              val budget = (MAX_NOTE_WORDS - (currentWordCount - oldWords)).coerceAtLeast(0)
                              val safe = if (newWords > oldWords && newWords > budget) {
                                WordCounter.enforceMaxWords(incoming, budget)
                              } else {
                                incoming
                              }
                              val idx = checklist.indexOfFirst { it.id == item.id }
                              if (idx >= 0) {
                                checklist[idx] = item.copy(text = safe)
                                redoStack.clear()
                                lastEditedMillis = System.currentTimeMillis()
                              }
                            }
                          },
                          readOnly = isEffectivelyReadOnly,
                          cursorBrush = SolidColor(EditorCrimson),
                          textStyle = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            color = if (item.done) textMuted else textBody,
                            textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                          ),
                          modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(rowFocusRequester)
                        )
                      }

                      if (!isEffectivelyReadOnly) {
                        IconButton(
                          onClick = {
                            checklist.removeAll { it.id == item.id }
                            redoStack.clear()
                            lastEditedMillis = System.currentTimeMillis()
                          },
                          modifier = Modifier.size(28.dp)
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove checklist item",
                            tint = placeholderCol,
                            modifier = Modifier.size(15.dp)
                          )
                        }
                      }
                    }
                  }
                }

                if (!isEffectivelyReadOnly) {
                  Row(
                    modifier = Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .clickable { addChecklistItemAndFocus() }
                      .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Add,
                      contentDescription = "Add checklist item",
                      tint = textMuted,
                      modifier = Modifier.size(15.dp)
                    )
                    Text(
                      text = "Add item",
                      fontSize = 13.sp,
                      color = textMuted
                    )
                  }
                }
              }
            }

            // 3. Body Textarea OR Markdown Preview
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp)
                .onGloballyPositioned { coords ->
                  bodyContainerTopPx = coords.positionInParent().y
                }
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = null,
                  enabled = !isPreviewRendered && !isEffectivelyReadOnly
                ) {
                  runCatching { bodyFocusRequester.requestFocus() }
                }
            ) {
              if (isPreviewRendered) {
                if (bodyValue.text.isBlank()) {
                  Text(
                    text = "Nothing written yet.",
                    fontSize = editorTextSize.bodySizeSp.sp,
                    color = placeholderCol
                  )
                } else {
                  val previewAnnotated = remember(
                    basePreviewAnnotated,
                    findQuery,
                    showFindBar,
                    matchIndices,
                    activeMatchOffset,
                    activeMatchIndex,
                    textPrimary,
                  ) {
                    if (!showFindBar || findQuery.isBlank() || basePreviewAnnotated.isEmpty() || matchIndices.isEmpty()) {
                      basePreviewAnnotated
                    } else {
                      buildAnnotatedString {
                        append(basePreviewAnnotated)
                        val maxLen = basePreviewAnnotated.length
                        val queryLen = findQuery.length.coerceAtLeast(1)
                        val startIdx = if (matchIndices.size > 200 && activeMatchIndex > 100) {
                          (activeMatchIndex - 100).coerceAtMost(matchIndices.size - 200)
                        } else {
                          0
                        }
                        val endIdx = (startIdx + 200).coerceAtMost(matchIndices.size)
                        var activeHighlighted = false
                        for (i in startIdx until endIdx) {
                          val idx = matchIndices[i]
                          if (idx in 0 until maxLen) {
                            val isCurrent = idx == activeMatchOffset
                            if (isCurrent) activeHighlighted = true
                            addStyle(
                              style = SpanStyle(
                                background = EditorCrimson.copy(alpha = if (isCurrent) 0.65f else 0.25f),
                                color = if (isCurrent) Color.White else textPrimary,
                                fontWeight = FontWeight.Bold
                              ),
                              start = idx,
                              end = (idx + queryLen).coerceAtMost(maxLen)
                            )
                          }
                        }
                        if (!activeHighlighted && activeMatchOffset in 0 until maxLen) {
                          addStyle(
                            style = SpanStyle(
                              background = EditorCrimson.copy(alpha = 0.65f),
                              color = Color.White,
                              fontWeight = FontWeight.Bold
                            ),
                            start = activeMatchOffset,
                            end = (activeMatchOffset + queryLen).coerceAtMost(maxLen)
                          )
                        }
                      }
                    }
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
                    text = "Write your note here... (up to 100,000 words offline)",
                    fontSize = editorTextSize.bodySizeSp.sp,
                    lineHeight = editorTextSize.lineHeightSp.sp,
                    color = placeholderCol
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
                    val clampedIncoming = incoming.copy(
                      text = safeText,
                      selection = TextRange(
                        incoming.selection.start.coerceAtMost(safeText.length),
                        incoming.selection.end.coerceAtMost(safeText.length)
                      )
                    )
                    val editResult = RichTextEngine.onTextFieldChange(
                      currentDoc = richDoc,
                      currentValue = bodyValue,
                      incomingValue = clampedIncoming,
                      activeTypingStyles = activeTypingStyles
                    )
                    if (editResult.document.text != richDoc.text) {
                      val diffLen = kotlin.math.abs(
                        editResult.document.text.length - lastUndoCheckpoint.document.text.length
                      )
                      val endsWithBoundary = editResult.document.text.lastOrNull()?.isWhitespace() == true
                      if (kotlin.math.abs(delta) >= 12 || (endsWithBoundary && diffLen >= 8)) {
                        val maxSnapshots = if (editResult.document.text.length > 100_000) 10 else 25
                        if (undoStack.size >= maxSnapshots) undoStack.removeAt(0)
                        undoStack.add(lastUndoCheckpoint)
                        lastUndoCheckpoint = RichUndoSnapshot(
                          title = title,
                          checklist = checklist.toList(),
                          value = editResult.value,
                          document = editResult.document,
                          activeStyles = editResult.activeTypingStyles
                        )
                      }
                      redoStack.clear()
                      lastEditedMillis = System.currentTimeMillis()
                    }
                    richDoc = editResult.document
                    bodyValue = editResult.value
                    activeTypingStyles = editResult.activeTypingStyles
                  },
                  onTextLayout = { bodyLayoutResult = it },
                  cursorBrush = SolidColor(EditorCrimson),
                  visualTransformation = remember(
                    richDoc,
                    editorTextSize.bodySizeSp,
                    textPrimary,
                    textMuted,
                    circleBtnBg,
                    findQuery,
                    showFindBar,
                    activeMatchOffset
                  ) {
                    RichTextVisualTransformation(
                      document = richDoc,
                      baseFontSizeSp = editorTextSize.bodySizeSp,
                      primaryColor = textPrimary,
                      secondaryColor = textMuted,
                      accentColor = EditorCrimson,
                      codeBgColor = circleBtnBg,
                      findQuery = if (showFindBar) findQuery else "",
                      activeMatchOffset = activeMatchOffset
                    )
                  },
                  textStyle = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = editorTextSize.bodySizeSp.sp,
                    lineHeight = editorTextSize.lineHeightSp.sp,
                    color = textBody
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp)
                    .focusRequester(bodyFocusRequester)
                    .testTag("editor_body_input")
                )
              }
            }
          }

          // Inline Voice Recorder Bar (when recording)
          AnimatedVisibility(visible = showVoiceRecorder && !isEffectivelyReadOnly) {
            VoiceRecorderBar(
              createOutputFile = createAudioFile,
              onLaunchingSystemPicker = onLaunchingSystemPicker,
              isAppLocked = isAppLocked,
              onCancel = { showVoiceRecorder = false },
              onSaved = { path, durationSec ->
                attachments.add(
                  NoteAttachment(
                    id = "att_${UUID.randomUUID()}",
                    type = NoteAttachmentType.AUDIO,
                    path = path,
                    durationSec = durationSec
                  )
                )
                showVoiceRecorder = false
                lastEditedMillis = System.currentTimeMillis()
                onShowToast("Voice memo added")
              },
              onShowToast = onShowToast
            )
          }

          // Expandable Panel 1: 6 Color Dots INSIDE Card
          AnimatedVisibility(visible = activeBoxPanel == EditorBoxPanel.COLOR && !isEffectivelyReadOnly) {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = panelInnerBg,
              border = BorderStroke(1.dp, panelInnerBorder),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_color_panel")
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Color",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 11.sp,
                  color = textMuted
                )
                Row(
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  NoteColorTag.entries.forEach { tag ->
                    val selected = colorTag == tag
                    Box(
                      modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .border(
                          width = if (selected) 2.dp else 0.dp,
                          color = if (selected) EditorCrimson else Color.Transparent,
                          shape = CircleShape
                        )
                        .padding(if (selected) 3.dp else 0.dp)
                        .clip(CircleShape)
                        .background(tag.dotColor())
                        .border(
                          width = 1.dp,
                          color = if (selected) Color.Transparent else panelInnerBorder,
                          shape = CircleShape
                        )
                        .clickable {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          colorTag = tag
                          lastEditedMillis = System.currentTimeMillis()
                        }
                        .testTag("editor_color_${tag.id}")
                    )
                  }
                }
              }
            }
          }

          // Expandable Panel 2: Formatting Toolbar INSIDE Card
          val activeToolbarActions = remember(richDoc, bodyValue.selection, activeTypingStyles) {
            RichTextEngine.activeToolbarActions(richDoc, bodyValue.selection, activeTypingStyles)
          }
          AnimatedVisibility(visible = activeBoxPanel == EditorBoxPanel.FORMAT) {
            MarkdownToolbar(
              isPreviewMode = isPreviewRendered,
              readOnly = isEffectivelyReadOnly,
              activeActions = activeToolbarActions,
              onTogglePreview = {
                if (!isEffectivelyReadOnly) {
                  markdownPreviewMode = !markdownPreviewMode
                  if (!markdownPreviewMode) bodyFocusTrigger++
                }
              },
              onAction = { action -> applyMarkdownFormatting(action) },
              onAddChecklistItem = {
                if (!isEffectivelyReadOnly) {
                  addChecklistItemAndFocus()
                }
              }
            )
          }

          // Subtle Top Divider + Compact 4-Button Bottom Bar INSIDE Note Card
          Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(subtleDivider))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              // 1. '+' Add Block Button
              EditorBottomCircleButton(
                active = activeOverlaySheet == EditorOverlaySheet.ADD,
                enabled = !isEffectivelyReadOnly,
                defaultBg = circleBtnBg,
                defaultBorder = circleBtnBorder,
                onClick = {
                  activeOverlaySheet = EditorOverlaySheet.ADD
                },
                tag = "editor_add_block_button"
              ) { tint ->
                Icon(
                  imageVector = Icons.Outlined.AddBox,
                  contentDescription = "Add Photo, Sketch, Voice, Checklist",
                  tint = tint,
                  modifier = Modifier.size(17.dp)
                )
              }

              // 2. Palette Button (6 Color Themes)
              EditorBottomCircleButton(
                active = activeBoxPanel == EditorBoxPanel.COLOR,
                enabled = !isEffectivelyReadOnly,
                defaultBg = circleBtnBg,
                defaultBorder = circleBtnBorder,
                onClick = {
                  activeBoxPanel = if (activeBoxPanel == EditorBoxPanel.COLOR) null else EditorBoxPanel.COLOR
                },
                tag = "editor_palette_button"
              ) { tint ->
                Icon(
                  imageVector = Icons.Outlined.Palette,
                  contentDescription = "Note color theme",
                  tint = tint,
                  modifier = Modifier.size(17.dp)
                )
              }

              // 3. 'A' Formatting & Preview Button (with Crimson underline)
              EditorBottomCircleButton(
                active = activeBoxPanel == EditorBoxPanel.FORMAT,
                enabled = true,
                defaultBg = circleBtnBg,
                defaultBorder = circleBtnBorder,
                onClick = {
                  activeBoxPanel = if (activeBoxPanel == EditorBoxPanel.FORMAT) null else EditorBoxPanel.FORMAT
                },
                tag = "editor_format_button"
              ) { tint ->
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center
                ) {
                  Text(
                    text = "A",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tint,
                    lineHeight = 14.sp
                  )
                  Box(
                    modifier = Modifier
                      .size(width = 11.dp, height = 2.dp)
                      .clip(CircleShape)
                      .background(EditorCrimson)
                  )
                }
              }
            }

            // 4. '⋮' More Options Button
            EditorBottomCircleButton(
              active = activeOverlaySheet == EditorOverlaySheet.MORE,
              enabled = true,
              defaultBg = circleBtnBg,
              defaultBorder = circleBtnBorder,
              onClick = {
                activeOverlaySheet = EditorOverlaySheet.MORE
              },
              tag = "editor_more_button"
            ) { tint ->
              Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "More options",
                tint = tint,
                modifier = Modifier.size(17.dp)
              )
            }
          }
        }
      }
    }

    // Bottom Sheets Overlay
    when (activeOverlaySheet) {
      EditorOverlaySheet.ADD -> EditorInsertBlockSheet(
        onDismiss = { activeOverlaySheet = null },
        onPickPhoto = {
          activeOverlaySheet = null
          onLaunchingSystemPicker()
          photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
          )
        },
        onOpenSketch = {
          activeOverlaySheet = null
          editingSketchAttachmentId = null
          showSketchModal = true
        },
        onStartVoice = {
          activeOverlaySheet = null
          showVoiceRecorder = true
        },
        onAddChecklist = {
          activeOverlaySheet = null
          addChecklistItemAndFocus()
        }
      )

      EditorOverlaySheet.MORE -> EditorMoreOptionsSheet(
        updatedAtMillis = lastEditedMillis,
        isTrashed = initialNote.trashed,
        isArchived = initialNote.archived,
        isLocked = locked,
        readOnlyMode = readOnlyMode,
        appLockEnabled = appLockEnabled,
        onDismiss = { activeOverlaySheet = null },
        onMakeCopy = {
          activeOverlaySheet = null
          if (!initialNote.decryptionError) {
            saveIfDirty(showToast = false)
            onDuplicateNote(buildCurrentNote())
          }
        },
        onSend = {
          activeOverlaySheet = null
          shareNoteWithAttachments()
        },
        onArchiveToggle = {
          activeOverlaySheet = null
          handledTerminalAction = true
          onArchiveToggle(buildCurrentNote())
        },
        onLockToggle = {
          activeOverlaySheet = null
          if (!initialNote.decryptionError) {
            locked = !locked
            onShowToast(if (locked) "Note locked with PIN" else "Note unlocked")
          }
        },
        onReadOnlyToggle = {
          activeOverlaySheet = null
          if (!initialNote.decryptionError) {
            readOnlyMode = !readOnlyMode
          }
        },
        onDelete = {
          activeOverlaySheet = null
          handledTerminalAction = true
          onMoveToTrash(buildCurrentNote())
        },
        onRestore = {
          activeOverlaySheet = null
          handledTerminalAction = true
          onRestoreFromTrash(buildCurrentNote())
        },
        onDeleteForever = {
          activeOverlaySheet = null
          showDeleteConfirm = true
        },
        onHelpFeedback = {
          activeOverlaySheet = null
          showHelpModal = true
        }
      )

      EditorOverlaySheet.CATEGORY -> EditorLabelsSheet(
        folders = folders,
        selectedFolder = folder,
        onSelectFolder = { chosen ->
          folder = chosen
          lastEditedMillis = System.currentTimeMillis()
          activeOverlaySheet = null
        },
        onCreateFolder = { created -> onCreateFolder(created) },
        onDismiss = { activeOverlaySheet = null }
      )

      null -> Unit
    }

    // Help & Markdown Shortcuts Modal
    if (showHelpModal) {
      EditorHelpModal(onDismiss = { showHelpModal = false })
    }

    // Full-Screen Sketch Canvas Modal
    if (showSketchModal) {
      val existingPath = editingSketchAttachmentId?.let { editId ->
        attachments.firstOrNull { it.id == editId }?.path
      }
      FullScreenSketchModal(
        existingImagePath = existingPath,
        createOutputFile = createDrawingFile,
        onCancel = {
          showSketchModal = false
          editingSketchAttachmentId = null
        },
        onSaved = { savedPath ->
          val editId = editingSketchAttachmentId
          if (editId != null) {
            val idx = attachments.indexOfFirst { it.id == editId }
            if (idx >= 0) {
              attachments[idx] = attachments[idx].copy(path = savedPath)
            }
          } else {
            attachments.add(
              NoteAttachment(
                id = "att_${UUID.randomUUID()}",
                type = NoteAttachmentType.DRAWING,
                path = savedPath
              )
            )
          }
          sketchRenderVersion++
          lastEditedMillis = System.currentTimeMillis()
          showSketchModal = false
          editingSketchAttachmentId = null
          onShowToast(if (editId != null) "Sketch updated" else "Sketch added")
        }
      )
    }
  }

  // Enlarged Photo/Sketch Preview Dialog
  previewImagePath?.let { fullPath ->
    AlertDialog(
      onDismissRequest = { previewImagePath = null },
      title = { Text("Image Preview") },
      text = {
        AsyncImage(
          model = ImageRequest.Builder(context)
            .data(File(fullPath))
            .diskCachePolicy(CachePolicy.DISABLED)
            .build(),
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
          Text("Done", color = EditorCrimson, fontWeight = FontWeight.Bold)
        }
      }
    )
  }

  if (showReminderDialog) {
    ReminderPickerDialog(
      existingReminderMillis = reminderAtMillis,
      accentColor = EditorCrimson,
      destructiveColor = EditorCrimson,
      onDismiss = { showReminderDialog = false },
      onSetReminder = { millis ->
        showReminderDialog = false
        reminderAtMillis = millis
        val built = buildCurrentNote().copy(reminderAtMillis = millis)
        lastSyncedSnapshot = currentSnapshot().copy(reminderAtMillis = millis)
        lastEditedMillis = built.updatedAtMillis
        onSaveAndAutoSync(built, false)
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
            handledTerminalAction = true
            onDeleteForever(buildCurrentNote())
          }
        ) {
          Text("Delete Forever", color = EditorCrimson, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun EditorBottomCircleButton(
  active: Boolean,
  enabled: Boolean,
  defaultBg: Color,
  defaultBorder: Color,
  onClick: () -> Unit,
  tag: String,
  content: @Composable (tint: Color) -> Unit,
) {
  val colors = LocalBentoColors.current
  val bgColor = if (active) Color(0xFF241616) else defaultBg
  val borderColor = if (active) EditorCrimson.copy(alpha = 0.6f) else defaultBorder
  val tintColor = when {
    !enabled -> colors.textSecondary.copy(alpha = 0.35f)
    active -> Color.White
    else -> if (colors.isDark) Color(0xFFD4D4D8) else colors.textPrimary
  }

  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = CircleShape,
    color = bgColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = Modifier
      .size(38.dp)
      .testTag(tag)
  ) {
    Box(contentAlignment = Alignment.Center) {
      content(tintColor)
    }
  }
}
