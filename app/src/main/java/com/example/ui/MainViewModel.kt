package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.backup.ImportResult
import com.example.data.local.MyNotesDatabase
import com.example.data.local.PreferencesStore
import com.example.data.local.UserPreferences
import com.example.data.model.AppThemeStyle
import com.example.data.model.ChecklistItem
import com.example.data.model.DEFAULT_FOLDER_NAME
import com.example.data.model.EditorTextSize
import com.example.data.model.FolderItem
import com.example.data.model.NoteCardSize
import com.example.data.model.NoteColorTag
import com.example.data.model.NoteItem
import com.example.data.model.NoteMode
import com.example.data.repository.NotesRepository
import com.example.notifications.ReminderScheduler
import com.example.security.CryptoManager
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab { HOME, FOLDERS, SETTINGS }
enum class NotesSectionFilter { ACTIVE, ARCHIVED, TRASH }
enum class SearchTypeFilter(val label: String) {
  ALL("All"),
  PINNED("Pinned"),
  LIST("Lists"),
  AUDIO("Audio"),
  DRAWING("Drawings"),
  IMAGE("Images"),
}

sealed interface PendingLockedBatchAction {
  data class Pin(val notes: List<NoteItem>, val pin: Boolean) : PendingLockedBatchAction
  data class Color(val notes: List<NoteItem>, val color: NoteColorTag) : PendingLockedBatchAction
  data class MoveFolder(val notes: List<NoteItem>, val folder: String) : PendingLockedBatchAction
  data class Archive(val notes: List<NoteItem>, val archive: Boolean) : PendingLockedBatchAction
  data class Trash(val notes: List<NoteItem>) : PendingLockedBatchAction
  data class DeleteForever(val notes: List<NoteItem>) : PendingLockedBatchAction
  data object EmptyTrash : PendingLockedBatchAction
}

sealed interface PendingSecurityAction {
  data object DisableAppLock : PendingSecurityAction
  data object OpenChangePinDialog : PendingSecurityAction
  data object ExportBackup : PendingSecurityAction
  data class ReplaceImport(val rawJson: String, val password: String?) : PendingSecurityAction
}

data class MyNotesUiState(
  val allNotes: List<NoteItem> = emptyList(),
  val folders: List<FolderItem> = emptyList(),
  val preferences: UserPreferences = UserPreferences(),
  val activeTab: MainTab = MainTab.HOME,
  val sectionFilter: NotesSectionFilter = NotesSectionFilter.ACTIVE,
  val activeFolder: String = "All",
  val pinnedOnly: Boolean = false,
  val searchVisible: Boolean = false,
  val searchQuery: String = "",
  val searchTypeFilter: SearchTypeFilter = SearchTypeFilter.ALL,
  val searchColorFilter: NoteColorTag? = null,
  val selectedNoteIds: Set<String> = emptySet(),
  val speedDialOpen: Boolean = false,
  val editingNote: NoteItem? = null,
  val isAppLocked: Boolean = false,
  val pendingUnlockNote: NoteItem? = null,
  val pendingLockedBatchAction: PendingLockedBatchAction? = null,
  val pendingSecurityAction: PendingSecurityAction? = null,
  val openSetPinDialogTrigger: Int = 0,
  val openExportDialogTrigger: Int = 0,
  val pendingImportJson: String? = null,
  val showImportPasswordDialog: Boolean = false,
  val showImportStrategyDialog: Boolean = false,
  val toastMessage: String? = null,
  val toastActionLabel: String? = null,
  val toastId: Long = 0L,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val db = MyNotesDatabase.getInstance(application)
  val preferencesStore = PreferencesStore(application)
  private val backupManager = BackupManager(application)
  val repository = NotesRepository(application, db.noteDao(), preferencesStore, backupManager)

  private val _activeTab = MutableStateFlow(MainTab.HOME)
  private val _sectionFilter = MutableStateFlow(NotesSectionFilter.ACTIVE)
  private val _activeFolder = MutableStateFlow("All")
  private val _pinnedOnly = MutableStateFlow(false)
  private val _searchVisible = MutableStateFlow(false)
  private val _searchQuery = MutableStateFlow("")
  private val _searchTypeFilter = MutableStateFlow(SearchTypeFilter.ALL)
  private val _searchColorFilter = MutableStateFlow<NoteColorTag?>(null)
  private val _selectedNoteIds = MutableStateFlow<Set<String>>(emptySet())
  private val _speedDialOpen = MutableStateFlow(false)
  private val _editingNote = MutableStateFlow<NoteItem?>(null)
  private val _isAppLocked = MutableStateFlow(false)
  private val _pendingUnlockNote = MutableStateFlow<NoteItem?>(null)
  private val _pendingLockedBatchAction = MutableStateFlow<PendingLockedBatchAction?>(null)
  private val _pendingSecurityAction = MutableStateFlow<PendingSecurityAction?>(null)
  private val _openSetPinDialogTrigger = MutableStateFlow(0)
  private val _openExportDialogTrigger = MutableStateFlow(0)
  private val _pendingImportJson = MutableStateFlow<String?>(null)
  private val _showImportPasswordDialog = MutableStateFlow(false)
  private val _showImportStrategyDialog = MutableStateFlow(false)
  private val _toastMessage = MutableStateFlow<String?>(null)
  private val _toastActionLabel = MutableStateFlow<String?>(null)
  private val _toastId = MutableStateFlow(0L)

  private var lastTrashedSnapshots: List<NoteItem> = emptyList()
  private var pendingNotificationNoteId: String? = null

  @Volatile
  private var isAuthInitialized: Boolean = false

  @Volatile
  private var suppressNextBackgroundLock: Boolean = false

  private data class NavBundle(
    val activeTab: MainTab,
    val sectionFilter: NotesSectionFilter,
    val activeFolder: String,
    val pinnedOnly: Boolean,
    val searchVisible: Boolean,
  )

  private data class SearchBundle(
    val searchQuery: String,
    val searchTypeFilter: SearchTypeFilter,
    val searchColorFilter: NoteColorTag?,
    val selectedNoteIds: Set<String>,
    val speedDialOpen: Boolean,
  )

  private data class ToastBundle(
    val message: String? = null,
    val actionLabel: String? = null,
    val id: Long = 0L,
  )

  private data class SecurityDialogBundle(
    val pendingSecurityAction: PendingSecurityAction? = null,
    val openSetPinDialogTrigger: Int = 0,
    val openExportDialogTrigger: Int = 0,
  )

  private data class ExtraUiBundle(
    val editingNote: NoteItem? = null,
    val isAppLocked: Boolean = false,
    val pendingUnlockNote: NoteItem? = null,
    val pendingLockedBatchAction: PendingLockedBatchAction? = null,
    val security: SecurityDialogBundle = SecurityDialogBundle(),
    val pendingImportJson: String? = null,
    val showImportPasswordDialog: Boolean = false,
    val showImportStrategyDialog: Boolean = false,
    val toast: ToastBundle = ToastBundle(),
  )

  private val navBundleFlow = combine(
    _activeTab,
    _sectionFilter,
    _activeFolder,
    _pinnedOnly,
    _searchVisible,
  ) { tab, section, folder, pinnedOnly, searchVisible ->
    NavBundle(tab, section, folder, pinnedOnly, searchVisible)
  }

  private val searchBundleFlow = combine(
    _searchQuery,
    _searchTypeFilter,
    _searchColorFilter,
    _selectedNoteIds,
    _speedDialOpen,
  ) { query, typeFilter, colorFilter, selected, dial ->
    SearchBundle(query, typeFilter, colorFilter, selected, dial)
  }

  private val toastBundleFlow = combine(
    _toastMessage,
    _toastActionLabel,
    _toastId
  ) { msg, action, id ->
    ToastBundle(msg, action, id)
  }

  private val securityDialogBundleFlow = combine(
    _pendingSecurityAction,
    _openSetPinDialogTrigger,
    _openExportDialogTrigger,
  ) { pendingSec, pinTrig, exportTrig ->
    SecurityDialogBundle(pendingSec, pinTrig, exportTrig)
  }

  private val extraBundleFlow = combine(
    combine(_editingNote, _isAppLocked, _pendingUnlockNote, _pendingLockedBatchAction) {
        editing, locked, pendingNote, pendingBatch ->
      Quad(editing, locked, pendingNote, pendingBatch)
    },
    combine(
      securityDialogBundleFlow,
      _pendingImportJson,
      _showImportPasswordDialog,
      _showImportStrategyDialog,
      toastBundleFlow
    ) { sec, pJson, pPwd, pStrat, toast ->
      Penta(sec, pJson, pPwd, pStrat, toast)
    }
  ) { lockSlice, miscSlice ->
    ExtraUiBundle(
      editingNote = lockSlice.first,
      isAppLocked = lockSlice.second,
      pendingUnlockNote = lockSlice.third,
      pendingLockedBatchAction = lockSlice.fourth,
      security = miscSlice.first,
      pendingImportJson = miscSlice.second,
      showImportPasswordDialog = miscSlice.third,
      showImportStrategyDialog = miscSlice.fourth,
      toast = miscSlice.fifth,
    )
  }

  private val dataBundleFlow = combine(
    repository.notesFlow,
    repository.foldersFlow,
    preferencesStore.preferencesFlow,
  ) { notes, folders, prefs ->
    Triple(notes, folders, prefs)
  }

  val uiState: StateFlow<MyNotesUiState> = combine(
    dataBundleFlow,
    navBundleFlow,
    searchBundleFlow,
    extraBundleFlow,
  ) { (notes, folders, prefs), nav, search, extra ->
    MyNotesUiState(
      allNotes = notes,
      folders = folders,
      preferences = prefs,
      activeTab = nav.activeTab,
      sectionFilter = nav.sectionFilter,
      activeFolder = nav.activeFolder,
      pinnedOnly = nav.pinnedOnly,
      searchVisible = nav.searchVisible,
      searchQuery = search.searchQuery,
      searchTypeFilter = search.searchTypeFilter,
      searchColorFilter = search.searchColorFilter,
      selectedNoteIds = search.selectedNoteIds,
      speedDialOpen = search.speedDialOpen,
      editingNote = extra.editingNote,
      isAppLocked = extra.isAppLocked,
      pendingUnlockNote = extra.pendingUnlockNote,
      pendingLockedBatchAction = extra.pendingLockedBatchAction,
      pendingSecurityAction = extra.security.pendingSecurityAction,
      openSetPinDialogTrigger = extra.security.openSetPinDialogTrigger,
      openExportDialogTrigger = extra.security.openExportDialogTrigger,
      pendingImportJson = extra.pendingImportJson,
      showImportPasswordDialog = extra.showImportPasswordDialog,
      showImportStrategyDialog = extra.showImportStrategyDialog,
      toastMessage = extra.toast.message,
      toastActionLabel = extra.toast.actionLabel,
      toastId = extra.toast.id,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = MyNotesUiState()
  )

  private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
  )

  private data class Penta<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E,
  )

  init {
    viewModelScope.launch {
      repository.ensureInitialDataSeeded()
      val prefs = preferencesStore.preferencesFlow.first()
      if (prefs.appLockEnabled && prefs.pinHash.isNotBlank()) {
        _isAppLocked.value = true
      }
      isAuthInitialized = true
      val allNotes = repository.getAllNotesSnapshot()
      ReminderScheduler.rescheduleAll(getApplication(), allNotes)
      pendingNotificationNoteId?.let { id ->
        if (!_isAppLocked.value) {
          openNoteById(id)
        }
      }
    }
  }

  fun showToast(message: String, actionLabel: String? = null) {
    _toastId.value = _toastId.value + 1L
    _toastActionLabel.value = actionLabel
    _toastMessage.value = message
  }

  fun clearToast() {
    _toastMessage.value = null
    _toastActionLabel.value = null
  }

  fun performToastAction() {
    if (_toastActionLabel.value == "Undo" && lastTrashedSnapshots.isNotEmpty()) {
      val snapshots = lastTrashedSnapshots
      lastTrashedSnapshots = emptyList()
      clearToast()
      viewModelScope.launch {
        repository.restoreSnapshots(snapshots)
        snapshots.forEach { ReminderScheduler.scheduleNoteReminder(getApplication(), it) }
        showToast("Restored from Trash")
      }
    }
  }

  fun switchTab(tab: MainTab) {
    _speedDialOpen.value = false
    _selectedNoteIds.value = emptySet()
    _activeTab.value = tab
  }

  fun openSection(section: NotesSectionFilter) {
    _speedDialOpen.value = false
    _sectionFilter.value = section
    _selectedNoteIds.value = emptySet()
    _activeTab.value = MainTab.HOME
  }

  fun setFolderFilter(folder: String) {
    _activeFolder.value = folder
  }

  fun togglePinnedOnly() {
    _pinnedOnly.value = !_pinnedOnly.value
  }

  fun toggleSearchBar() {
    val next = !_searchVisible.value
    _searchVisible.value = next
    if (!next) {
      _searchQuery.value = ""
      _searchTypeFilter.value = SearchTypeFilter.ALL
      _searchColorFilter.value = null
    }
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun setSearchTypeFilter(filter: SearchTypeFilter) {
    _searchTypeFilter.value = filter
  }

  fun setSearchColorFilter(color: NoteColorTag?) {
    _searchColorFilter.value = if (_searchColorFilter.value == color) null else color
  }

  fun setSpeedDialOpen(open: Boolean) {
    _speedDialOpen.value = open
  }

  fun toggleNoteSelection(noteId: String) {
    val current = _selectedNoteIds.value.toMutableSet()
    if (!current.add(noteId)) current.remove(noteId)
    _selectedNoteIds.value = current
  }

  fun clearSelection() {
    _selectedNoteIds.value = emptySet()
  }

  fun startNewNote(mode: NoteMode) {
    _speedDialOpen.value = false
    val currentFolder = _activeFolder.value
    // Default category is "General" unless user is currently viewing a specific folder
    val targetFolder = if (currentFolder == "All") DEFAULT_FOLDER_NAME else currentFolder
    val now = System.currentTimeMillis()
    _editingNote.value = NoteItem(
      id = "note_${UUID.randomUUID()}",
      title = "",
      body = "",
      folder = targetFolder,
      mode = mode,
      checklist = if (mode == NoteMode.LIST) listOf(ChecklistItem("item_${UUID.randomUUID()}", "", false)) else emptyList(),
      createdAtMillis = now,
      updatedAtMillis = now,
    )
  }

  fun openNote(note: NoteItem) {
    _speedDialOpen.value = false
    viewModelScope.launch {
      val prefs = preferencesStore.preferencesFlow.first()
      if (note.locked && prefs.appLockEnabled && prefs.pinHash.isNotBlank()) {
        _pendingUnlockNote.value = note
      } else {
        _editingNote.value = note
      }
    }
  }

  fun openNoteById(noteId: String) {
    pendingNotificationNoteId = noteId
    if (!isAuthInitialized || _isAppLocked.value) return
    viewModelScope.launch {
      val prefs = preferencesStore.preferencesFlow.first()
      if (_isAppLocked.value) return@launch
      val note = uiState.value.allNotes.firstOrNull { it.id == noteId } ?: repository.getNoteById(noteId)
      if (note != null) {
        pendingNotificationNoteId = null
        _activeTab.value = MainTab.HOME
        _sectionFilter.value = when {
          note.trashed -> NotesSectionFilter.TRASH
          note.archived -> NotesSectionFilter.ARCHIVED
          else -> NotesSectionFilter.ACTIVE
        }
        if (note.locked && prefs.appLockEnabled && prefs.pinHash.isNotBlank()) {
          _pendingUnlockNote.value = note
        } else {
          _editingNote.value = note
        }
      }
    }
  }

  fun confirmPendingNoteUnlock() {
    val note = _pendingUnlockNote.value
    _pendingUnlockNote.value = null
    if (note != null) {
      _editingNote.value = note
    }
  }

  fun dismissPendingNoteUnlock() {
    _pendingUnlockNote.value = null
  }

  fun closeEditor() {
    _editingNote.value = null
  }

  private fun isMeaningfulNote(note: NoteItem): Boolean =
    note.title.trim().isNotEmpty() ||
      note.body.isNotBlank() ||
      note.checklist.any { it.text.isNotBlank() } ||
      !note.mediaPath.isNullOrBlank() ||
      note.attachments.isNotEmpty() ||
      note.reminderAtMillis != null

  fun saveNote(note: NoteItem, showConfirmation: Boolean = true) {
    if (note.decryptionError) return
    viewModelScope.launch {
      val trimmedTitle = note.title.trim()
      val existsInVault = uiState.value.allNotes.any { it.id == note.id }
      val isMeaningful = isMeaningfulNote(note)

      // Skip saving completely blank brand-new drafts, but ALWAYS save edits to existing notes
      if (!isMeaningful && !existsInVault) return@launch

      val finalNote = note.copy(
        title = trimmedTitle.ifEmpty { "Untitled Note" }
      )
      repository.saveNote(finalNote)
      ReminderScheduler.scheduleNoteReminder(getApplication(), finalNote)
      if (showConfirmation) showToast("Saved locally")
    }
  }

  fun duplicateNote(note: NoteItem) {
    viewModelScope.launch {
      repository.duplicateNote(note)
      showToast("Note copied")
    }
  }

  fun togglePinNote(note: NoteItem) {
    viewModelScope.launch {
      repository.togglePin(note)
      showToast(if (!note.pinned) "Pinned" else "Unpinned")
    }
  }

  fun moveSingleNoteToTrash(note: NoteItem) {
    viewModelScope.launch {
      val existsInVault = uiState.value.allNotes.any { it.id == note.id }
      if (!existsInVault && !isMeaningfulNote(note)) {
        _editingNote.value = null
        return@launch
      }
      val normalized = if (!note.decryptionError) {
        val clean = note.copy(title = note.title.trim().ifEmpty { "Untitled Note" })
        repository.saveNote(clean)
        clean
      } else {
        note
      }
      lastTrashedSnapshots = listOf(normalized)
      repository.moveToTrash(listOf(normalized))
      ReminderScheduler.cancelNoteReminder(getApplication(), normalized.id)
      _editingNote.value = null
      showToast("Moved to Trash", actionLabel = "Undo")
    }
  }

  fun archiveSingleNote(note: NoteItem) {
    viewModelScope.launch {
      val existsInVault = uiState.value.allNotes.any { it.id == note.id }
      if (!existsInVault && !isMeaningfulNote(note)) {
        _editingNote.value = null
        return@launch
      }
      val normalized = if (!note.decryptionError) {
        val clean = note.copy(title = note.title.trim().ifEmpty { "Untitled Note" })
        repository.saveNote(clean)
        clean
      } else {
        note
      }
      repository.batchSetArchived(listOf(normalized), !normalized.archived)
      _editingNote.value = null
      showToast(if (!normalized.archived) "Archived" else "Unarchived")
    }
  }

  fun restoreSingleNote(note: NoteItem) {
    viewModelScope.launch {
      repository.restoreFromTrash(listOf(note))
      ReminderScheduler.scheduleNoteReminder(getApplication(), note)
      _editingNote.value = null
      showToast("Note restored")
    }
  }

  fun deleteSingleNoteForever(note: NoteItem) {
    viewModelScope.launch {
      lastTrashedSnapshots = lastTrashedSnapshots.filterNot { it.id == note.id }
      ReminderScheduler.cancelNoteReminder(getApplication(), note.id)
      repository.deletePermanently(listOf(note))
      _editingNote.value = null
      showToast("Deleted permanently")
    }
  }

  private fun requiresLockForNotes(targets: List<NoteItem>): Boolean {
    val prefs = uiState.value.preferences
    return prefs.appLockEnabled && prefs.pinHash.isNotBlank() && targets.any { it.locked }
  }

  fun confirmPendingLockedBatchAction() {
    val action = _pendingLockedBatchAction.value ?: return
    _pendingLockedBatchAction.value = null
    viewModelScope.launch {
      executeBatchAction(action)
    }
  }

  fun dismissPendingLockedBatchAction() {
    _pendingLockedBatchAction.value = null
  }

  private suspend fun executeBatchAction(action: PendingLockedBatchAction) {
    when (action) {
      is PendingLockedBatchAction.Pin -> {
        repository.batchSetPinned(action.notes, action.pin)
        clearSelection()
        showToast(if (action.pin) "Pinned selected" else "Unpinned selected")
      }
      is PendingLockedBatchAction.Color -> {
        repository.batchSetColor(action.notes, action.color)
        clearSelection()
        showToast("Updated color")
      }
      is PendingLockedBatchAction.MoveFolder -> {
        repository.batchMoveFolder(action.notes, action.folder)
        clearSelection()
        showToast("Moved to ${action.folder}")
      }
      is PendingLockedBatchAction.Archive -> {
        repository.batchSetArchived(action.notes, action.archive)
        clearSelection()
        showToast(if (action.archive) "Archived" else "Restored to Notes")
      }
      is PendingLockedBatchAction.Trash -> {
        lastTrashedSnapshots = action.notes
        repository.moveToTrash(action.notes)
        action.notes.forEach { ReminderScheduler.cancelNoteReminder(getApplication(), it.id) }
        clearSelection()
        val msg = if (action.notes.size == 1) "Moved to Trash" else "Moved ${action.notes.size} notes to Trash"
        showToast(msg, actionLabel = "Undo")
      }
      is PendingLockedBatchAction.DeleteForever -> {
        val deletedIds = action.notes.map { it.id }.toSet()
        lastTrashedSnapshots = lastTrashedSnapshots.filterNot { it.id in deletedIds }
        action.notes.forEach { ReminderScheduler.cancelNoteReminder(getApplication(), it.id) }
        repository.deletePermanently(action.notes)
        clearSelection()
        showToast("Deleted permanently")
      }
      PendingLockedBatchAction.EmptyTrash -> {
        lastTrashedSnapshots = emptyList()
        uiState.value.allNotes.filter { it.trashed }.forEach {
          ReminderScheduler.cancelNoteReminder(getApplication(), it.id)
        }
        repository.emptyTrash()
        showToast("Trash emptied")
      }
    }
  }

  // Batch multi-select actions
  fun batchPinSelected(pin: Boolean) {
    val targets = selectedNotes()
    if (targets.isEmpty()) return
    val action = PendingLockedBatchAction.Pin(targets, pin)
    if (requiresLockForNotes(targets)) {
      _pendingLockedBatchAction.value = action
    } else {
      viewModelScope.launch { executeBatchAction(action) }
    }
  }

  fun batchColorSelected(color: NoteColorTag) {
    val targets = selectedNotes()
    if (targets.isEmpty()) return
    val action = PendingLockedBatchAction.Color(targets, color)
    if (requiresLockForNotes(targets)) {
      _pendingLockedBatchAction.value = action
    } else {
      viewModelScope.launch { executeBatchAction(action) }
    }
  }

  fun batchMoveSelectedToFolder(folder: String) {
    val targets = selectedNotes()
    if (targets.isEmpty()) return
    val action = PendingLockedBatchAction.MoveFolder(targets, folder)
    if (requiresLockForNotes(targets)) {
      _pendingLockedBatchAction.value = action
    } else {
      viewModelScope.launch { executeBatchAction(action) }
    }
  }

  fun batchArchiveSelected(archive: Boolean) {
    val targets = selectedNotes()
    if (targets.isEmpty()) return
    val action = PendingLockedBatchAction.Archive(targets, archive)
    if (requiresLockForNotes(targets)) {
      _pendingLockedBatchAction.value = action
    } else {
      viewModelScope.launch { executeBatchAction(action) }
    }
  }

  fun batchTrashSelected() {
    val targets = selectedNotes()
    if (targets.isEmpty()) return
    val action = PendingLockedBatchAction.Trash(targets)
    if (requiresLockForNotes(targets)) {
      _pendingLockedBatchAction.value = action
    } else {
      viewModelScope.launch { executeBatchAction(action) }
    }
  }

  fun batchRestoreFromTrash() {
    val targets = selectedNotes()
    if (targets.isEmpty()) return
    viewModelScope.launch {
      repository.restoreFromTrash(targets)
      targets.forEach { ReminderScheduler.scheduleNoteReminder(getApplication(), it) }
      clearSelection()
      showToast("Restored")
    }
  }

  fun batchDeleteForever() {
    val targets = selectedNotes()
    if (targets.isEmpty()) return
    val action = PendingLockedBatchAction.DeleteForever(targets)
    if (requiresLockForNotes(targets)) {
      _pendingLockedBatchAction.value = action
    } else {
      viewModelScope.launch { executeBatchAction(action) }
    }
  }

  fun emptyTrash() {
    val trashedNotes = uiState.value.allNotes.filter { it.trashed }
    if (trashedNotes.isEmpty()) return
    if (requiresLockForNotes(trashedNotes)) {
      _pendingLockedBatchAction.value = PendingLockedBatchAction.EmptyTrash
    } else {
      viewModelScope.launch { executeBatchAction(PendingLockedBatchAction.EmptyTrash) }
    }
  }

  private fun selectedNotes(): List<NoteItem> {
    val ids = _selectedNoteIds.value
    return uiState.value.allNotes.filter { it.id in ids }
  }

  // Folders
  fun createFolder(name: String) {
    viewModelScope.launch {
      repository.createFolder(name)
      showToast("Folder \"$name\" added")
    }
  }

  fun renameFolder(oldName: String, newName: String) {
    viewModelScope.launch {
      repository.renameFolder(oldName, newName)
      if (_activeFolder.value == oldName) _activeFolder.value = newName
      showToast("Folder renamed")
    }
  }

  fun deleteFolder(name: String) {
    viewModelScope.launch {
      repository.deleteFolder(name)
      if (_activeFolder.value == name) _activeFolder.value = "All"
      showToast("Folder deleted; notes moved to General")
    }
  }

  // Settings & Security
  fun toggleDarkMode() {
    viewModelScope.launch {
      val current = uiState.value.preferences.darkMode
      preferencesStore.setDarkMode(!current)
    }
  }

  fun setAppThemeStyle(style: AppThemeStyle) {
    viewModelScope.launch {
      preferencesStore.setAppThemeStyle(style)
      showToast("${style.label} theme applied")
    }
  }

  fun toggleShowWordCount() {
    viewModelScope.launch {
      val current = uiState.value.preferences.showWordCount
      preferencesStore.setShowWordCount(!current)
    }
  }

  fun setNoteCardSize(size: NoteCardSize) {
    viewModelScope.launch { preferencesStore.setNoteCardSize(size) }
  }

  fun setEditorTextSize(size: EditorTextSize) {
    viewModelScope.launch { preferencesStore.setEditorTextSize(size) }
  }

  private fun isPinLockActive(): Boolean {
    val prefs = uiState.value.preferences
    return prefs.appLockEnabled && prefs.pinHash.isNotBlank()
  }

  fun requestDisableAppLock() {
    if (isPinLockActive()) {
      _pendingSecurityAction.value = PendingSecurityAction.DisableAppLock
    } else {
      disableAppLock()
    }
  }

  fun requestChangePin() {
    if (isPinLockActive()) {
      _pendingSecurityAction.value = PendingSecurityAction.OpenChangePinDialog
    } else {
      _openSetPinDialogTrigger.value = _openSetPinDialogTrigger.value + 1
    }
  }

  fun requestExportBackupFlow() {
    if (isPinLockActive()) {
      _pendingSecurityAction.value = PendingSecurityAction.ExportBackup
    } else {
      _openExportDialogTrigger.value = _openExportDialogTrigger.value + 1
    }
  }

  fun confirmPendingSecurityAction() {
    val action = _pendingSecurityAction.value ?: return
    _pendingSecurityAction.value = null
    when (action) {
      PendingSecurityAction.DisableAppLock -> disableAppLock()
      PendingSecurityAction.OpenChangePinDialog -> {
        _openSetPinDialogTrigger.value = _openSetPinDialogTrigger.value + 1
      }
      PendingSecurityAction.ExportBackup -> {
        _openExportDialogTrigger.value = _openExportDialogTrigger.value + 1
      }
      is PendingSecurityAction.ReplaceImport -> {
        executeImport(action.rawJson, action.password, replaceExisting = true)
      }
    }
  }

  fun dismissPendingSecurityAction() {
    _pendingSecurityAction.value = null
  }

  fun setPinLock(pin: String) {
    viewModelScope.launch {
      val salt = CryptoManager.generateSaltHex()
      val hash = CryptoManager.hashPin(pin, salt)
      preferencesStore.setAppLockCredentials(
        pinHash = hash,
        pinSalt = salt,
        pinLength = pin.length,
        enabled = true
      )
      showToast("PIN lock enabled")
    }
  }

  fun disableAppLock() {
    viewModelScope.launch {
      preferencesStore.disableAppLock()
      _isAppLocked.value = false
      showToast("App lock disabled")
    }
  }

  fun toggleBiometric(enabled: Boolean) {
    viewModelScope.launch { preferencesStore.setBiometricEnabled(enabled) }
  }

  fun toggleLockOnBackground(enabled: Boolean) {
    viewModelScope.launch { preferencesStore.setLockOnBackground(enabled) }
  }

  fun toggleScreenShield(enabled: Boolean) {
    viewModelScope.launch { preferencesStore.setScreenShieldEnabled(enabled) }
  }

  fun verifyPin(candidate: String): Boolean {
    val prefs = uiState.value.preferences
    return CryptoManager.verifyPin(candidate, prefs.pinSalt, prefs.pinHash)
  }

  fun recordFailedPinAttempt(attempts: Int, lockoutUntilMillis: Long) {
    viewModelScope.launch {
      preferencesStore.setPinAttemptState(attempts, lockoutUntilMillis)
    }
  }

  fun resetPinAttempts() {
    viewModelScope.launch {
      preferencesStore.setPinAttemptState(0, 0L)
    }
  }

  fun unlockApp() {
    _isAppLocked.value = false
    pendingNotificationNoteId?.let { id ->
      openNoteById(id)
    }
  }

  fun suppressLockForSystemPicker() {
    suppressNextBackgroundLock = true
  }

  fun onAppResumed() {
    suppressNextBackgroundLock = false
  }

  fun onAppBackgrounded() {
    if (suppressNextBackgroundLock) return
    val prefs = uiState.value.preferences
    if (prefs.appLockEnabled && prefs.lockOnBackground && prefs.pinHash.isNotBlank()) {
      _isAppLocked.value = true
    }
  }

  // Backup Export & Import
  fun exportBackup(uri: Uri, password: String?) {
    viewModelScope.launch {
      val result = repository.exportBackupToUri(uri, password)
      result.onSuccess { stats ->
        val encSuffix = if (!password.isNullOrBlank()) " (Encrypted)" else ""
        val skippedSuffix = if (stats.skippedLargeMediaCount > 0) {
          " • ${stats.skippedLargeMediaCount} file(s) >10MB skipped"
        } else {
          ""
        }
        showToast("Exported ${stats.noteCount} notes$encSuffix$skippedSuffix")
      }.onFailure { err ->
        showToast("Export failed: ${err.localizedMessage ?: "error"}")
      }
    }
  }

  fun startImportFromUri(uri: Uri) {
    viewModelScope.launch {
      val readResult = repository.readBackupFromUri(uri)
      readResult.onFailure {
        showToast("Could not read backup file")
        return@launch
      }
      val raw = readResult.getOrThrow()
      _pendingImportJson.value = raw
      val (status, _) = withContext(Dispatchers.Default) {
        backupManager.parseBackupJson(raw, null)
      }
      when (status) {
        is ImportResult.PasswordRequired -> _showImportPasswordDialog.value = true
        is ImportResult.Success -> _showImportStrategyDialog.value = true
        is ImportResult.Error -> {
          _pendingImportJson.value = null
          showToast(status.message)
        }
      }
    }
  }

  private var _cachedImportPassword: String? = null

  fun submitImportPassword(password: String) {
    val raw = _pendingImportJson.value ?: return
    viewModelScope.launch {
      val (status, _) = withContext(Dispatchers.Default) {
        backupManager.parseBackupJson(raw, password)
      }
      when (status) {
        is ImportResult.Success -> {
          _cachedImportPassword = password
          _showImportPasswordDialog.value = false
          _showImportStrategyDialog.value = true
        }
        is ImportResult.Error -> showToast(status.message)
        ImportResult.PasswordRequired -> showToast("Password is required")
      }
    }
  }

  fun confirmImport(replaceExisting: Boolean) {
    val raw = _pendingImportJson.value ?: return
    val pwd = _cachedImportPassword
    _showImportStrategyDialog.value = false
    _pendingImportJson.value = null
    _cachedImportPassword = null

    if (replaceExisting && requiresLockForNotes(uiState.value.allNotes)) {
      _pendingSecurityAction.value = PendingSecurityAction.ReplaceImport(raw, pwd)
      return
    }
    executeImport(raw, pwd, replaceExisting)
  }

  private fun executeImport(raw: String, pwd: String?, replaceExisting: Boolean) {
    viewModelScope.launch {
      when (val res = repository.importBackupJson(raw, pwd, replaceExisting)) {
        is ImportResult.Success -> {
          val allNotes = repository.getAllNotesSnapshot()
          ReminderScheduler.rescheduleAll(getApplication(), allNotes)
          showToast("Imported ${res.importedNotesCount} notes")
        }
        is ImportResult.Error -> showToast(res.message)
        ImportResult.PasswordRequired -> showToast("Password required")
      }
    }
  }

  fun cancelImport() {
    _pendingImportJson.value = null
    _cachedImportPassword = null
    _showImportPasswordDialog.value = false
    _showImportStrategyDialog.value = false
  }

  suspend fun importPickedImage(uri: Uri): String? = repository.copyImageUriToPrivateStorage(uri)

  fun updateProfilePhoto(uri: Uri) {
    viewModelScope.launch {
      val previousPath = uiState.value.preferences.profileImagePath
      val savedPath = repository.copyImageUriToPrivateStorage(uri)
      if (savedPath != null) {
        preferencesStore.setProfileImagePath(savedPath)
        if (!previousPath.isNullOrBlank() && previousPath != savedPath) {
          runCatching { File(previousPath).delete() }
        }
        showToast("Profile photo updated")
      } else {
        showToast("Could not update profile photo")
      }
    }
  }

  fun removeProfilePhoto() {
    viewModelScope.launch {
      val previousPath = uiState.value.preferences.profileImagePath
      preferencesStore.setProfileImagePath(null)
      if (!previousPath.isNullOrBlank()) {
        runCatching { File(previousPath).delete() }
      }
      showToast("Profile photo removed")
    }
  }

  fun createDrawingFile(): File = repository.createDrawingFile()

  fun createAudioFile(): File = repository.createAudioFile()
}
