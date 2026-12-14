package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppThemeStyle
import com.example.notifications.ReminderScheduler
import com.example.security.BiometricHelper
import com.example.security.EncryptedMediaCoil
import com.example.ui.MainTab
import com.example.ui.MainViewModel
import com.example.ui.NotesSectionFilter
import com.example.ui.PendingSecurityAction
import com.example.ui.components.FloatingPillNavBar
import com.example.ui.components.MobileBentoFloatingFooter
import com.example.ui.components.MobileBentoSpeedDialFab
import com.example.ui.components.ModularBottomDock
import com.example.ui.components.ModularSpeedDialFab
import com.example.ui.components.SpeedDialFab
import com.example.ui.screens.FoldersScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.MobileBentoFoldersScreen
import com.example.ui.screens.MobileBentoHomeScreen
import com.example.ui.screens.ModularFoldersScreen
import com.example.ui.screens.ModularHomeScreen
import com.example.ui.screens.NoteEditorSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalBentoColors
import com.example.ui.theme.LocalMobileBentoColors
import com.example.ui.theme.LocalModularColors
import com.example.ui.theme.MyNotesTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

class MainActivity : FragmentActivity() {

  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    EncryptedMediaCoil.ensureInstalled(applicationContext)
    enableEdgeToEdge()
    handleReminderIntent(intent)

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val lifecycleOwner = LocalLifecycleOwner.current
      var biometricAvailable by remember {
        mutableStateOf(BiometricHelper.isBiometricAvailable(this@MainActivity))
      }

      // Apply FLAG_SECURE screenshot shield dynamically (off by default so screenshots are allowed)
      LaunchedEffect(uiState.preferences.screenShieldEnabled) {
        if (uiState.preferences.screenShieldEnabled) {
          window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
      }

      // Auto-lock when app goes to background; refresh biometrics & clear temporary suppression on resume
      DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
          when (event) {
            Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
            Lifecycle.Event.ON_RESUME -> {
              viewModel.onAppResumed()
              biometricAvailable = BiometricHelper.isBiometricAvailable(this@MainActivity)
            }
            else -> Unit
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      var pendingExportPassword by remember { mutableStateOf<String?>(null) }
      var showProfilePhotoDialog by remember { mutableStateOf(false) }

      val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
      ) { uri ->
        val pwd = pendingExportPassword
        pendingExportPassword = null
        if (uri != null) {
          viewModel.exportBackup(uri, pwd)
        }
      }

      val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
      ) { uri ->
        if (uri != null) {
          viewModel.startImportFromUri(uri)
        }
      }

      val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
      ) { uri ->
        if (uri != null) {
          viewModel.updateProfilePhoto(uri)
        }
      }

      val requestEditProfilePhoto = {
        showProfilePhotoDialog = true
      }

      MyNotesTheme(
        darkTheme = uiState.preferences.darkMode,
        themeStyle = uiState.preferences.themeStyle
      ) {
        val themeStyle = uiState.preferences.themeStyle
        val isModular = themeStyle == AppThemeStyle.MODULAR_TECH
        val accentColor = LocalBentoColors.current.accent
        val haptics = LocalHapticFeedback.current

        Box(modifier = Modifier.fillMaxSize()) {
          // Handle Back navigation on secondary tabs / Archive / Trash / SpeedDial / Selection when unlocked
          BackHandler(
            enabled = !uiState.isAppLocked &&
              uiState.pendingUnlockNote == null &&
              uiState.pendingLockedBatchAction == null &&
              uiState.pendingSecurityAction == null &&
              uiState.editingNote == null &&
              (
                uiState.speedDialOpen ||
                  uiState.selectedNoteIds.isNotEmpty() ||
                  uiState.sectionFilter != NotesSectionFilter.ACTIVE ||
                  uiState.activeTab != MainTab.HOME
                )
          ) {
            when {
              uiState.speedDialOpen -> viewModel.setSpeedDialOpen(false)
              uiState.selectedNoteIds.isNotEmpty() -> viewModel.clearSelection()
              uiState.sectionFilter != NotesSectionFilter.ACTIVE -> viewModel.openSection(NotesSectionFilter.ACTIVE)
              uiState.activeTab != MainTab.HOME -> viewModel.switchTab(MainTab.HOME)
            }
          }

          // Main Tabs Content (kept mounted under LockScreen so editor state is preserved)
            when (uiState.activeTab) {
              MainTab.HOME -> when (themeStyle) {
                AppThemeStyle.MOBILE_BENTO -> MobileBentoHomeScreen(
                  uiState = uiState,
                  onToggleSearch = { viewModel.toggleSearchBar() },
                  onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                  onSearchTypeChange = { viewModel.setSearchTypeFilter(it) },
                  onSearchColorChange = { viewModel.setSearchColorFilter(it) },
                  onTogglePinnedOnly = { viewModel.togglePinnedOnly() },
                  onSelectFolder = { viewModel.setFolderFilter(it) },
                  onEditProfilePhoto = requestEditProfilePhoto,
                  onBackToActiveNotes = { viewModel.openSection(NotesSectionFilter.ACTIVE) },
                  onEmptyTrash = { viewModel.emptyTrash() },
                  onNoteClick = { note ->
                    if (uiState.selectedNoteIds.isNotEmpty()) {
                      viewModel.toggleNoteSelection(note.id)
                    } else {
                      viewModel.openNote(note)
                    }
                  },
                  onNoteLongClick = { note -> viewModel.toggleNoteSelection(note.id) },
                  onTogglePinNote = { note -> viewModel.togglePinNote(note) },
                  onClearSelection = { viewModel.clearSelection() },
                  onBatchPin = { pin -> viewModel.batchPinSelected(pin) },
                  onBatchColor = { color -> viewModel.batchColorSelected(color) },
                  onBatchMoveFolder = { folder -> viewModel.batchMoveSelectedToFolder(folder) },
                  onBatchArchive = { archive -> viewModel.batchArchiveSelected(archive) },
                  onBatchTrash = { viewModel.batchTrashSelected() },
                  onBatchRestore = { viewModel.batchRestoreFromTrash() },
                  onBatchDeleteForever = { viewModel.batchDeleteForever() },
                )

                AppThemeStyle.MODULAR_TECH -> ModularHomeScreen(
                  uiState = uiState,
                  onToggleSearch = { viewModel.toggleSearchBar() },
                  onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                  onSearchTypeChange = { viewModel.setSearchTypeFilter(it) },
                  onSearchColorChange = { viewModel.setSearchColorFilter(it) },
                  onTogglePinnedOnly = { viewModel.togglePinnedOnly() },
                  onSelectFolder = { viewModel.setFolderFilter(it) },
                  onEditProfilePhoto = requestEditProfilePhoto,
                  onBackToActiveNotes = { viewModel.openSection(NotesSectionFilter.ACTIVE) },
                  onEmptyTrash = { viewModel.emptyTrash() },
                  onNoteClick = { note ->
                    if (uiState.selectedNoteIds.isNotEmpty()) {
                      viewModel.toggleNoteSelection(note.id)
                    } else {
                      viewModel.openNote(note)
                    }
                  },
                  onNoteLongClick = { note -> viewModel.toggleNoteSelection(note.id) },
                  onTogglePinNote = { note -> viewModel.togglePinNote(note) },
                  onClearSelection = { viewModel.clearSelection() },
                  onBatchPin = { pin -> viewModel.batchPinSelected(pin) },
                  onBatchColor = { color -> viewModel.batchColorSelected(color) },
                  onBatchMoveFolder = { folder -> viewModel.batchMoveSelectedToFolder(folder) },
                  onBatchArchive = { archive -> viewModel.batchArchiveSelected(archive) },
                  onBatchTrash = { viewModel.batchTrashSelected() },
                  onBatchRestore = { viewModel.batchRestoreFromTrash() },
                  onBatchDeleteForever = { viewModel.batchDeleteForever() },
                )

                AppThemeStyle.BENTO_STUDIO -> HomeScreen(
                  uiState = uiState,
                  onToggleSearch = { viewModel.toggleSearchBar() },
                  onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                  onSearchTypeChange = { viewModel.setSearchTypeFilter(it) },
                  onSearchColorChange = { viewModel.setSearchColorFilter(it) },
                  onTogglePinnedOnly = { viewModel.togglePinnedOnly() },
                  onSelectFolder = { viewModel.setFolderFilter(it) },
                  onEditProfilePhoto = requestEditProfilePhoto,
                  onBackToActiveNotes = { viewModel.openSection(NotesSectionFilter.ACTIVE) },
                  onEmptyTrash = { viewModel.emptyTrash() },
                  onNoteClick = { note ->
                    if (uiState.selectedNoteIds.isNotEmpty()) {
                      viewModel.toggleNoteSelection(note.id)
                    } else {
                      viewModel.openNote(note)
                    }
                  },
                  onNoteLongClick = { note -> viewModel.toggleNoteSelection(note.id) },
                  onTogglePinNote = { note -> viewModel.togglePinNote(note) },
                  onClearSelection = { viewModel.clearSelection() },
                  onBatchPin = { pin -> viewModel.batchPinSelected(pin) },
                  onBatchColor = { color -> viewModel.batchColorSelected(color) },
                  onBatchMoveFolder = { folder -> viewModel.batchMoveSelectedToFolder(folder) },
                  onBatchArchive = { archive -> viewModel.batchArchiveSelected(archive) },
                  onBatchTrash = { viewModel.batchTrashSelected() },
                  onBatchRestore = { viewModel.batchRestoreFromTrash() },
                  onBatchDeleteForever = { viewModel.batchDeleteForever() },
                )
              }

              MainTab.FOLDERS -> when (themeStyle) {
                AppThemeStyle.MOBILE_BENTO -> MobileBentoFoldersScreen(
                  uiState = uiState,
                  onOpenFolder = { folderName ->
                    viewModel.setFolderFilter(folderName)
                    viewModel.openSection(NotesSectionFilter.ACTIVE)
                  },
                  onOpenSection = { section -> viewModel.openSection(section) },
                  onCreateFolder = { name -> viewModel.createFolder(name) },
                  onRenameFolder = { oldName, newName -> viewModel.renameFolder(oldName, newName) },
                  onDeleteFolder = { name -> viewModel.deleteFolder(name) },
                )

                AppThemeStyle.MODULAR_TECH -> ModularFoldersScreen(
                  uiState = uiState,
                  onOpenFolder = { folderName ->
                    viewModel.setFolderFilter(folderName)
                    viewModel.openSection(NotesSectionFilter.ACTIVE)
                  },
                  onOpenSection = { section -> viewModel.openSection(section) },
                  onCreateFolder = { name -> viewModel.createFolder(name) },
                  onRenameFolder = { oldName, newName -> viewModel.renameFolder(oldName, newName) },
                  onDeleteFolder = { name -> viewModel.deleteFolder(name) },
                )

                AppThemeStyle.BENTO_STUDIO -> FoldersScreen(
                  uiState = uiState,
                  onOpenFolder = { folderName ->
                    viewModel.setFolderFilter(folderName)
                    viewModel.openSection(NotesSectionFilter.ACTIVE)
                  },
                  onOpenSection = { section -> viewModel.openSection(section) },
                  onCreateFolder = { name -> viewModel.createFolder(name) },
                  onRenameFolder = { oldName, newName -> viewModel.renameFolder(oldName, newName) },
                  onDeleteFolder = { name -> viewModel.deleteFolder(name) },
                )
              }

              MainTab.SETTINGS -> SettingsScreen(
                uiState = uiState,
                onToggleDarkMode = { viewModel.toggleDarkMode() },
                onSelectThemeStyle = { style -> viewModel.setAppThemeStyle(style) },
                onToggleWordCount = { viewModel.toggleShowWordCount() },
                onSelectCardSize = { viewModel.setNoteCardSize(it) },
                onSelectTextSize = { viewModel.setEditorTextSize(it) },
                onSetupPin = { pin -> viewModel.setPinLock(pin) },
                onDisablePin = { viewModel.requestDisableAppLock() },
                onRequestChangePin = { viewModel.requestChangePin() },
                onToggleBiometric = { viewModel.toggleBiometric(it) },
                onToggleLockOnBackground = { viewModel.toggleLockOnBackground(it) },
                onToggleScreenShield = { viewModel.toggleScreenShield(it) },
                onRequestExportDialog = { viewModel.requestExportBackupFlow() },
                onRequestExport = { password ->
                  pendingExportPassword = password
                  viewModel.suppressLockForSystemPicker()
                  val dateStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                  exportBackupLauncher.launch("my-notes-backup-$dateStamp.json")
                },
                onRequestImport = {
                  viewModel.suppressLockForSystemPicker()
                  importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
              )
            }

            val showCreateFab =
              uiState.activeTab == MainTab.HOME &&
                uiState.sectionFilter == NotesSectionFilter.ACTIVE

            // Speed-Dial Scrim Backdrop
            AnimatedVisibility(
              visible = uiState.speedDialOpen && showCreateFab,
              enter = fadeIn(),
              exit = fadeOut()
            ) {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(Color.Black.copy(alpha = if (isModular) 0.52f else 0.45f))
                  .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                  ) { viewModel.setSpeedDialOpen(false) }
              )
            }

            // Floating '+' Speed-Dial FAB (Notes home only) & Bottom Pill Dock
            if (uiState.editingNote == null &&
              uiState.pendingUnlockNote == null &&
              uiState.pendingLockedBatchAction == null &&
              uiState.pendingSecurityAction == null
            ) {
              when (themeStyle) {
                AppThemeStyle.MOBILE_BENTO -> {
                  if (showCreateFab) {
                    MobileBentoSpeedDialFab(
                      isOpen = uiState.speedDialOpen,
                      onToggle = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.setSpeedDialOpen(!uiState.speedDialOpen)
                      },
                      onSelectMode = { mode ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.startNewNote(mode)
                      },
                      modifier = Modifier.align(Alignment.BottomEnd)
                    )
                  }

                  MobileBentoFloatingFooter(
                    activeTab = uiState.activeTab,
                    onSelectTab = { tab ->
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      viewModel.switchTab(tab)
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                  )
                }

                AppThemeStyle.MODULAR_TECH -> {
                  if (showCreateFab) {
                    ModularSpeedDialFab(
                      isOpen = uiState.speedDialOpen,
                      onToggle = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.setSpeedDialOpen(!uiState.speedDialOpen)
                      },
                      onSelectMode = { mode ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.startNewNote(mode)
                      },
                      modifier = Modifier.align(Alignment.BottomEnd)
                    )
                  }

                  ModularBottomDock(
                    activeTab = uiState.activeTab,
                    onSelectTab = { tab ->
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      viewModel.switchTab(tab)
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                  )
                }

                AppThemeStyle.BENTO_STUDIO -> {
                  if (showCreateFab) {
                    SpeedDialFab(
                      isOpen = uiState.speedDialOpen,
                      onToggle = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.setSpeedDialOpen(!uiState.speedDialOpen)
                      },
                      onSelectMode = { mode ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.startNewNote(mode)
                      },
                      modifier = Modifier.align(Alignment.BottomEnd)
                    )
                  }

                  FloatingPillNavBar(
                    activeTab = uiState.activeTab,
                    onSelectTab = { tab ->
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      viewModel.switchTab(tab)
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                  )
                }
              }
            }

            // Full-Screen Note Editor Sheet
            AnimatedVisibility(
              visible = uiState.editingNote != null,
              enter = slideInVertically { it } + fadeIn(),
              exit = slideOutVertically { it } + fadeOut(),
            ) {
              uiState.editingNote?.let { note ->
                val liveNoteInVault = uiState.allNotes.firstOrNull { it.id == note.id }
                val liveReminder = if (liveNoteInVault != null) liveNoteInVault.reminderAtMillis else note.reminderAtMillis
                NoteEditorSheet(
                  initialNote = note,
                  liveReminderAtMillis = liveReminder,
                  folders = uiState.folders,
                  editorTextSize = uiState.preferences.editorTextSize,
                  appLockEnabled = uiState.preferences.appLockEnabled,
                  isAppLocked = uiState.isAppLocked,
                  onLaunchingSystemPicker = { viewModel.suppressLockForSystemPicker() },
                  onSaveAndAutoSync = { updated, showToast -> viewModel.saveNote(updated, showToast) },
                  onClose = { viewModel.closeEditor() },
                  onDuplicateNote = { viewModel.duplicateNote(it) },
                  onCreateFolder = { viewModel.createFolder(it) },
                  onMoveToTrash = { viewModel.moveSingleNoteToTrash(it) },
                  onArchiveToggle = { viewModel.archiveSingleNote(it) },
                  onRestoreFromTrash = { viewModel.restoreSingleNote(it) },
                  onDeleteForever = { viewModel.deleteSingleNoteForever(it) },
                  onImportImageUri = { uri -> viewModel.importPickedImage(uri) },
                  createDrawingFile = { viewModel.createDrawingFile() },
                  createAudioFile = { viewModel.createAudioFile() },
                  onShowToast = { msg -> viewModel.showToast(msg) }
                )
              }
            }

            // Per-Note Lock Screen Gate
            if (uiState.pendingUnlockNote != null && !uiState.isAppLocked) {
              BackHandler { viewModel.dismissPendingNoteUnlock() }
              LockScreen(
                biometricAvailable = biometricAvailable,
                biometricEnabled = uiState.preferences.biometricEnabled,
                expectedPinLength = uiState.preferences.pinLength,
                failedAttempts = uiState.preferences.pinFailedAttempts,
                lockoutUntilMillis = uiState.preferences.pinLockoutUntilMillis,
                onFailedAttemptRecorded = { attempts, until -> viewModel.recordFailedPinAttempt(attempts, until) },
                onResetAttempts = { viewModel.resetPinAttempts() },
                onVerifyPin = { pin -> viewModel.verifyPin(pin) },
                onUnlocked = { viewModel.confirmPendingNoteUnlock() },
                onRequestBiometric = {
                  BiometricHelper.authenticate(
                    activity = this@MainActivity,
                    title = "Unlock Protected Note",
                    onSuccess = { viewModel.confirmPendingNoteUnlock() },
                    onError = { msg -> viewModel.showToast(msg) }
                  )
                },
                subtitle = "Enter PIN to open protected note",
                onCancel = { viewModel.dismissPendingNoteUnlock() }
              )
            }

            // Batch Action Gate for Locked Notes
            if (uiState.pendingLockedBatchAction != null && !uiState.isAppLocked) {
              BackHandler { viewModel.dismissPendingLockedBatchAction() }
              LockScreen(
                biometricAvailable = biometricAvailable,
                biometricEnabled = uiState.preferences.biometricEnabled,
                expectedPinLength = uiState.preferences.pinLength,
                failedAttempts = uiState.preferences.pinFailedAttempts,
                lockoutUntilMillis = uiState.preferences.pinLockoutUntilMillis,
                onFailedAttemptRecorded = { attempts, until -> viewModel.recordFailedPinAttempt(attempts, until) },
                onResetAttempts = { viewModel.resetPinAttempts() },
                onVerifyPin = { pin -> viewModel.verifyPin(pin) },
                onUnlocked = { viewModel.confirmPendingLockedBatchAction() },
                onRequestBiometric = {
                  BiometricHelper.authenticate(
                    activity = this@MainActivity,
                    title = "Unlock Protected Notes",
                    onSuccess = { viewModel.confirmPendingLockedBatchAction() },
                    onError = { msg -> viewModel.showToast(msg) }
                  )
                },
                subtitle = "Enter PIN to modify protected note(s)",
                onCancel = { viewModel.dismissPendingLockedBatchAction() }
              )
            }

            // Sensitive Security/Backup Action Gate
            uiState.pendingSecurityAction?.let { secAction ->
              if (!uiState.isAppLocked) {
                BackHandler { viewModel.dismissPendingSecurityAction() }
                val gateSubtitle = when (secAction) {
                  PendingSecurityAction.DisableAppLock -> "Enter PIN to disable App Lock"
                  PendingSecurityAction.OpenChangePinDialog -> "Enter current PIN to change PIN"
                  PendingSecurityAction.ExportBackup -> "Enter PIN to export backup"
                  is PendingSecurityAction.ReplaceImport -> "Enter PIN to replace existing notes"
                }
                LockScreen(
                  biometricAvailable = biometricAvailable,
                  biometricEnabled = uiState.preferences.biometricEnabled,
                  expectedPinLength = uiState.preferences.pinLength,
                  failedAttempts = uiState.preferences.pinFailedAttempts,
                  lockoutUntilMillis = uiState.preferences.pinLockoutUntilMillis,
                  onFailedAttemptRecorded = { attempts, until -> viewModel.recordFailedPinAttempt(attempts, until) },
                  onResetAttempts = { viewModel.resetPinAttempts() },
                  onVerifyPin = { pin -> viewModel.verifyPin(pin) },
                  onUnlocked = { viewModel.confirmPendingSecurityAction() },
                  onRequestBiometric = {
                    BiometricHelper.authenticate(
                      activity = this@MainActivity,
                      title = "Verify Identity",
                      onSuccess = { viewModel.confirmPendingSecurityAction() },
                      onError = { msg -> viewModel.showToast(msg) }
                    )
                  },
                  subtitle = gateSubtitle,
                  onCancel = { viewModel.dismissPendingSecurityAction() }
                )
              }
            }

          // App-Wide Lock Screen Overlay (preserves underlying editor/UI state)
          if (uiState.isAppLocked) {
            BackHandler { moveTaskToBack(true) }
            Box(
              modifier = Modifier
                .fillMaxSize()
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = null
                ) {}
            ) {
              LockScreen(
                biometricAvailable = biometricAvailable,
                biometricEnabled = uiState.preferences.biometricEnabled,
                expectedPinLength = uiState.preferences.pinLength,
                failedAttempts = uiState.preferences.pinFailedAttempts,
                lockoutUntilMillis = uiState.preferences.pinLockoutUntilMillis,
                onFailedAttemptRecorded = { attempts, until -> viewModel.recordFailedPinAttempt(attempts, until) },
                onResetAttempts = { viewModel.resetPinAttempts() },
                onVerifyPin = { pin -> viewModel.verifyPin(pin) },
                onUnlocked = { viewModel.unlockApp() },
                onRequestBiometric = {
                  BiometricHelper.authenticate(
                    activity = this@MainActivity,
                    onSuccess = { viewModel.unlockApp() },
                    onError = { msg -> viewModel.showToast(msg) }
                  )
                }
              )
            }
          }

          // Profile Photo Options Dialog ("Choose from Gallery" + optional reset to app logo)
          if (showProfilePhotoDialog && !uiState.isAppLocked) {
            val hasCustomPhoto = uiState.preferences.profileImagePath != null
            AlertDialog(
              onDismissRequest = { showProfilePhotoDialog = false },
              title = { Text("App Logo & Photo") },
              text = {
                Text(
                  if (hasCustomPhoto) {
                    "Choose a new photo from your gallery or restore the default My Notes logo."
                  } else {
                    "Choose a custom photo from your gallery to show beside My Notes."
                  }
                )
              },
              confirmButton = {
                TextButton(
                  onClick = {
                    showProfilePhotoDialog = false
                    viewModel.suppressLockForSystemPicker()
                    profilePhotoPicker.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  }
                ) {
                  Text("Choose from Gallery", color = accentColor, fontWeight = FontWeight.Bold)
                }
              },
              dismissButton = {
                Row {
                  if (hasCustomPhoto) {
                    TextButton(
                      onClick = {
                        showProfilePhotoDialog = false
                        viewModel.removeProfilePhoto()
                      }
                    ) {
                      Text("Use Default Logo")
                    }
                  }
                  TextButton(onClick = { showProfilePhotoDialog = false }) {
                    Text("Cancel")
                  }
                }
              }
            )
          }

          // Backup Import Password Dialog
          if (uiState.showImportPasswordDialog && !uiState.isAppLocked) {
            ImportPasswordDialog(
              accentColor = accentColor,
              onDismiss = { viewModel.cancelImport() },
              onSubmit = { pwd -> viewModel.submitImportPassword(pwd) }
            )
          }

          // Backup Import Strategy Dialog (Merge vs Replace)
          if (uiState.showImportStrategyDialog && !uiState.isAppLocked) {
            AlertDialog(
              onDismissRequest = { viewModel.cancelImport() },
              title = { Text("Restore Backup") },
              text = {
                Text("Do you want to merge these notes with your existing notes, or replace everything on this device?")
              },
              confirmButton = {
                TextButton(onClick = { viewModel.confirmImport(replaceExisting = false) }) {
                  Text("Merge Notes", color = accentColor, fontWeight = FontWeight.Bold)
                }
              },
              dismissButton = {
                Row {
                  TextButton(onClick = { viewModel.cancelImport() }) {
                    Text("Cancel")
                  }
                  TextButton(onClick = { viewModel.confirmImport(replaceExisting = true) }) {
                    Text("Replace All")
                  }
                }
              }
            )
          }

          // Top Floating Toast Pill (with optional Undo action button)
          uiState.toastMessage?.let { msg ->
            val actionLabel = uiState.toastActionLabel
            LaunchedEffect(uiState.toastId, msg, actionLabel) {
              delay(if (actionLabel != null) 4200L else 2200L)
              viewModel.clearToast()
            }
            AppToastPill(
              message = msg,
              actionLabel = actionLabel,
              onActionClick = { viewModel.performToastAction() },
              themeStyle = themeStyle,
              accentColor = accentColor,
              modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp)
            )
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleReminderIntent(intent)
  }

  private fun handleReminderIntent(intent: Intent?) {
    val noteId = intent?.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID) ?: return
    intent.removeExtra(ReminderScheduler.EXTRA_NOTE_ID)
    viewModel.openNoteById(noteId)
  }
}

@Composable
private fun AppToastPill(
  message: String,
  actionLabel: String?,
  onActionClick: () -> Unit,
  themeStyle: AppThemeStyle,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val modColors = LocalModularColors.current
  val mbColors = LocalMobileBentoColors.current
  val bg = when (themeStyle) {
    AppThemeStyle.MOBILE_BENTO -> mbColors.footerBg
    AppThemeStyle.MODULAR_TECH -> modColors.pillActiveBg
    AppThemeStyle.BENTO_STUDIO -> Color(0xFF141414)
  }
  val fg = when (themeStyle) {
    AppThemeStyle.MOBILE_BENTO -> mbColors.textPrimary
    AppThemeStyle.MODULAR_TECH -> modColors.pillActiveText
    AppThemeStyle.BENTO_STUDIO -> Color.White
  }

  Surface(
    shape = CircleShape,
    color = bg,
    shadowElevation = 10.dp,
    modifier = modifier
  ) {
    Row(
      modifier = Modifier.padding(
        start = 16.dp,
        end = if (actionLabel != null) 8.dp else 16.dp,
        top = 8.dp,
        bottom = 8.dp
      ),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(accentColor)
        )
        Text(
          text = message,
          color = fg,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium
        )
      }
      if (actionLabel != null) {
        Surface(
          onClick = onActionClick,
          shape = CircleShape,
          color = accentColor,
          modifier = Modifier.testTag("toast_action_button")
        ) {
          Text(
            text = actionLabel,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun ImportPasswordDialog(
  accentColor: Color,
  onDismiss: () -> Unit,
  onSubmit: (String) -> Unit,
) {
  var password by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Encrypted Backup") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Enter the password used when exporting this backup.", fontSize = 12.sp)
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          singleLine = true,
          label = { Text("Backup password") },
          visualTransformation = PasswordVisualTransformation()
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = { if (password.isNotBlank()) onSubmit(password) },
        enabled = password.isNotBlank()
      ) {
        Text("Decrypt", color = accentColor, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
