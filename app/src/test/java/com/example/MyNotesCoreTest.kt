package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.backup.ImportResult
import com.example.data.local.MyNotesDatabase
import com.example.data.local.PreferencesStore
import com.example.data.local.UserPreferences
import com.example.data.model.AppThemeStyle
import com.example.data.model.ChecklistItem
import com.example.data.model.FolderItem
import com.example.data.model.MAX_NOTE_WORDS
import com.example.data.model.NoteAttachment
import com.example.data.model.NoteAttachmentType
import com.example.data.model.NoteColorTag
import com.example.data.model.NoteItem
import com.example.data.model.NoteMode
import com.example.data.model.WordCounter
import com.example.data.repository.NotesRepository
import com.example.security.CryptoManager
import com.example.ui.components.MarkdownAction
import com.example.ui.components.MarkdownFormatter
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MyNotesCoreTest {

  @Test
  fun wordCounter_supportsUpTo100kWordsAndEnforcesLimit() {
    val hundredThousandWords = buildString {
      repeat(MAX_NOTE_WORDS) { idx ->
        if (idx > 0) append(' ')
        append("word")
      }
    }
    assertEquals(100_000, WordCounter.countWords(hundredThousandWords))
    val overLimit = "$hundredThousandWords extra1 extra2"
    val clamped = WordCounter.enforceMaxWords(overLimit, MAX_NOTE_WORDS)
    assertEquals(100_000, WordCounter.countWords(clamped))
  }

  @Test
  fun fullTextSearch_matchesPhraseAcrossTitleBodyAndChecklist() {
    val bodyMatchNote = NoteItem(
      id = "1",
      title = "Lecture 04",
      body = "Today we discussed Material Theory and structural resilience.",
      folder = "General"
    )
    val checklistMatchNote = NoteItem(
      id = "2",
      title = "Reading List",
      body = "",
      mode = NoteMode.LIST,
      checklist = listOf(ChecklistItem("c1", "Chapter 2: Material Theory", false))
    )
    val nonMatchNote = NoteItem(
      id = "3",
      title = "Grocery",
      body = "Coffee beans and oat milk"
    )

    assertTrue(NotesRepository.matchesSearch(bodyMatchNote, "Material Theory"))
    assertTrue(NotesRepository.matchesSearch(checklistMatchNote, "material theory"))
    assertFalse(NotesRepository.matchesSearch(nonMatchNote, "Material Theory"))
  }

  @Test
  fun lockedNoteSearchPrivacy_hidesBodyAndChecklistWhenLocked() {
    val lockedNote = NoteItem(
      id = "locked-1",
      title = "Private Vault",
      body = "Secret launch code alpha-99",
      folder = "Work",
      checklist = listOf(ChecklistItem("c1", "Verify passphrase", false)),
      locked = true
    )

    // Must not match body/checklist text when respectLockPrivacy = true
    assertFalse(NotesRepository.matchesSearch(lockedNote, "alpha-99", respectLockPrivacy = true))
    assertFalse(NotesRepository.matchesSearch(lockedNote, "passphrase", respectLockPrivacy = true))
    // Title & folder metadata remain searchable
    assertTrue(NotesRepository.matchesSearch(lockedNote, "Private Vault", respectLockPrivacy = true))
    assertTrue(NotesRepository.matchesSearch(lockedNote, "Work", respectLockPrivacy = true))
    // When app lock is disabled / privacy bypassed, body matches again
    assertTrue(NotesRepository.matchesSearch(lockedNote, "alpha-99", respectLockPrivacy = false))
    // Snippet builder never leaks locked note content
    assertEquals("", NotesRepository.buildSearchSnippet(lockedNote, "alpha-99"))
  }

  @Test
  fun cryptoManager_encryptsLocalAndHashesPinAndBackupRoundTrip() {
    val cipherLocal = CryptoManager.encryptLocal("Private research note on Material Theory")
    assertNotEquals("Private research note on Material Theory", cipherLocal)
    assertEquals("Private research note on Material Theory", CryptoManager.decryptLocal(cipherLocal))

    val salt = CryptoManager.generateSaltHex()
    val hash = CryptoManager.hashPin("4829", salt)
    assertTrue(CryptoManager.verifyPin("4829", salt, hash))
    assertFalse(CryptoManager.verifyPin("0000", salt, hash))

    val json = """{"app":"My Notes","notes":[{"title":"Secret"}]}"""
    val (header, cipher) = CryptoManager.encryptBackupWithPassword(json, "strong-passphrase")
    assertNotEquals(json, cipher)
    val decrypted = CryptoManager.decryptBackupWithPassword(header, cipher, "strong-passphrase")
    assertEquals(json, decrypted)
  }

  @Test
  fun backupManager_exportsAndRestoresMultiAttachmentsAndReminder() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = BackupManager(context)
    val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
    val imgFile = File(mediaDir, "photo_a.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
    val drawFile = File(mediaDir, "sketch_b.png").apply { writeBytes(byteArrayOf(5, 6, 7, 8)) }
    val reminderAt = 1_900_000_000_000L

    val folders = listOf(FolderItem("General"), FolderItem("Study"))
    val notes = listOf(
      NoteItem(
        id = "n1",
        title = "Material Theory",
        body = "Detailed offline notes.",
        folder = "General",
        attachments = listOf(
          NoteAttachment("a1", NoteAttachmentType.IMAGE, imgFile.absolutePath),
          NoteAttachment("a2", NoteAttachmentType.DRAWING, drawFile.absolutePath),
        ),
        reminderAtMillis = reminderAt,
        colorTag = NoteColorTag.CORAL,
        pinned = true
      )
    )

    val encryptedJson = manager.createBackupJson(notes, folders, password = "my-secret-password")
    val (missingPwdResult, _) = manager.parseBackupJson(encryptedJson, password = null)
    assertTrue(missingPwdResult is ImportResult.PasswordRequired)

    val (okResult, payload) = manager.parseBackupJson(encryptedJson, password = "my-secret-password")
    assertTrue(okResult is ImportResult.Success)
    val (restoredFolders, restoredNotes) = manager.restoreNotesFromPayload(payload!!)
    assertEquals(2, restoredFolders.size)
    assertEquals(1, restoredNotes.size)
    val restored = restoredNotes.first()
    assertEquals("Material Theory", restored.title)
    assertEquals(NoteColorTag.CORAL, restored.colorTag)
    assertEquals(reminderAt, restored.reminderAtMillis)
    assertEquals(2, restored.attachments.size)
    assertEquals(NoteAttachmentType.IMAGE, restored.attachments[0].type)
    assertEquals(NoteAttachmentType.DRAWING, restored.attachments[1].type)
    // Collision-safe restore creates distinct files rather than overwriting existing ones
    assertTrue(File(restored.attachments[0].path).exists())
    assertTrue(File(restored.attachments[1].path).exists())
    assertNotEquals(imgFile.absolutePath, restored.attachments[0].path)
  }

  @Test
  fun markdownFormatter_appliesActionsAndRendersPreview() {
    val selected = TextFieldValue("hello world", TextRange(0, 5))
    val bolded = MarkdownFormatter.applyAction(selected, MarkdownAction.BOLD)
    assertEquals("**hello** world", bolded.text)
    assertEquals(TextRange(2, 7), bolded.selection)

    val italicized = MarkdownFormatter.applyAction(TextFieldValue("word", TextRange(0, 4)), MarkdownAction.ITALIC)
    assertEquals("*word*", italicized.text)

    val coded = MarkdownFormatter.applyAction(TextFieldValue("x=1", TextRange(0, 3)), MarkdownAction.CODE)
    assertEquals("`x=1`", coded.text)

    val headed = MarkdownFormatter.applyAction(TextFieldValue("Title", TextRange(5)), MarkdownAction.HEADING)
    assertEquals("# Title", headed.text)
    val unheaded = MarkdownFormatter.applyAction(headed, MarkdownAction.HEADING)
    assertEquals("Title", unheaded.text)

    val bulleted = MarkdownFormatter.applyAction(TextFieldValue("Item", TextRange(4)), MarkdownAction.BULLET)
    assertEquals("- Item", bulleted.text)

    val tasked = MarkdownFormatter.applyAction(TextFieldValue("Todo", TextRange(4)), MarkdownAction.TASK)
    assertEquals("- [ ] Todo", tasked.text)

    val quoted = MarkdownFormatter.applyAction(TextFieldValue("Quote", TextRange(5)), MarkdownAction.QUOTE)
    assertEquals("> Quote", quoted.text)

    val preview = MarkdownFormatter.renderMarkdownPreview(
      rawText = "# Heading\n- **Bold** item\n- [x] Done\n> Note",
      primaryColor = Color.White,
      secondaryColor = Color.Gray,
      accentColor = Color.Magenta,
      codeBgColor = Color.DarkGray,
      findQuery = "Bold",
      activeMatchOffset = 10
    ).text
    assertTrue(preview.contains("Heading"))
    assertTrue(preview.contains("• Bold item"))
    assertTrue(preview.contains("☑ Done"))
    assertTrue(preview.contains("▎ Note"))
  }

  @Test
  fun notesRepository_persistsMultiMediaReminderAndTrashUndo() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, MyNotesDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = NotesRepository(
        context = context,
        noteDao = db.noteDao(),
        preferencesStore = PreferencesStore(context),
        backupManager = BackupManager(context),
      )

      val original = NoteItem(
        id = "note-rt-1",
        title = "Mixed Note",
        body = "**Summary** text",
        folder = "Ideas",
        checklist = listOf(ChecklistItem("c1", "First item", false)),
        attachments = listOf(
          NoteAttachment("img1", NoteAttachmentType.IMAGE, "/tmp/img1.jpg"),
          NoteAttachment("aud1", NoteAttachmentType.AUDIO, "/tmp/aud1.m4a", durationSec = 14),
        ),
        reminderAtMillis = 1_950_000_000_000L,
        pinned = true,
      )
      repo.saveNote(original)

      val loaded = repo.getNoteById("note-rt-1")
      assertNotNull(loaded)
      assertEquals(2, loaded!!.attachments.size)
      assertEquals(1_950_000_000_000L, loaded.reminderAtMillis)
      assertEquals(14, loaded.audioDurationSec)
      assertTrue(loaded.hasChecklistContent())
      assertTrue(loaded.hasImageContent())
      assertTrue(loaded.hasAudioContent())

      // Move to trash & undo via restoreSnapshots
      repo.moveToTrash(listOf(loaded))
      val trashed = repo.getNoteById("note-rt-1")!!
      assertTrue(trashed.trashed)
      assertNotNull(trashed.trashedAtMillis)
      assertFalse(trashed.pinned)

      repo.restoreSnapshots(listOf(loaded))
      val restored = repo.getNoteById("note-rt-1")!!
      assertFalse(restored.trashed)
      assertNull(restored.trashedAtMillis)
      assertTrue(restored.pinned)

      repo.clearReminder("note-rt-1")
      assertNull(repo.getNoteById("note-rt-1")!!.reminderAtMillis)
    } finally {
      db.close()
    }
  }

  @Test
  fun appThemeStyle_defaultsToMobileBentoAndAllowsScreenshotsByDefault() {
    val defaultPrefs = UserPreferences()
    assertTrue(defaultPrefs.darkMode)
    assertFalse(defaultPrefs.screenShieldEnabled)
    assertNull(defaultPrefs.profileImagePath)
    assertEquals(0, defaultPrefs.pinLength)
    assertEquals(AppThemeStyle.MOBILE_BENTO, defaultPrefs.themeStyle)
    assertEquals(AppThemeStyle.MOBILE_BENTO, AppThemeStyle.fromName(null))
    assertEquals(AppThemeStyle.BENTO_STUDIO, AppThemeStyle.fromName("BENTO_STUDIO"))
    assertEquals(AppThemeStyle.MODULAR_TECH, AppThemeStyle.fromName("MODULAR_TECH"))
  }

  @Test
  fun markdownFormatter_handlesCursorZeroOnLeadingNewlineAndFindMatchOffsets() {
    val prefixed = MarkdownFormatter.applyAction(
      TextFieldValue("\nhello", TextRange(0)),
      MarkdownAction.BULLET
    )
    assertEquals("- \nhello", prefixed.text)
    assertEquals(TextRange(2), prefixed.selection)

    val offsets = MarkdownFormatter.findMatchOffsets("Alpha beta alpha ALPHA", "alpha")
    assertEquals(listOf(0, 11, 17), offsets)
  }

  @Test
  fun notesRepository_deduplicatesFolderCaseInsensitivelyAndBackupTracksLargeMedia() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, MyNotesDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
    val hugeFile = File(mediaDir, "huge_test_video.bin")
    try {
      java.io.RandomAccessFile(hugeFile, "rw").use { it.setLength(11L * 1024L * 1024L) }

      val backupManager = BackupManager(context)
      val repo = NotesRepository(
        context = context,
        noteDao = db.noteDao(),
        preferencesStore = PreferencesStore(context),
        backupManager = backupManager,
      )

      repo.createFolder("Travel")
      val canonical = repo.ensureFolderExists("travel")
      assertEquals("Travel", canonical)
      assertEquals(1, repo.foldersFlow.first().count { it.name.equals("travel", ignoreCase = true) })

      val noteWithHugeMedia = NoteItem(
        id = "huge-1",
        title = "Large Media",
        body = "Note body",
        folder = canonical,
        attachments = listOf(NoteAttachment("att1", NoteAttachmentType.IMAGE, hugeFile.absolutePath))
      )
      val exportOutput = backupManager.createBackupJsonWithStats(
        notes = listOf(noteWithHugeMedia),
        folders = listOf(FolderItem(canonical)),
        password = null
      )
      assertEquals(1, exportOutput.skippedLargeMediaCount)
    } finally {
      hugeFile.delete()
      db.close()
    }
  }

  @Test
  fun markdownFormatter_supportsWordToggleUnwrapMultiLineAndPrefixReplacement() {
    // Word-at-cursor wrap & toggle unwrap
    val wordBold = MarkdownFormatter.applyAction(
      TextFieldValue("hello world", TextRange(3)),
      MarkdownAction.BOLD
    )
    assertEquals("**hello** world", wordBold.text)

    val wordUnbold = MarkdownFormatter.applyAction(
      TextFieldValue("**hello** world", TextRange(4)),
      MarkdownAction.BOLD
    )
    assertEquals("hello world", wordUnbold.text)

    // Selected text unwrap (both inner & outer markers)
    val unwrapInner = MarkdownFormatter.applyAction(
      TextFieldValue("**alpha**", TextRange(0, 9)),
      MarkdownAction.BOLD
    )
    assertEquals("alpha", unwrapInner.text)

    val unwrapOuter = MarkdownFormatter.applyAction(
      TextFieldValue("*alpha*", TextRange(1, 6)),
      MarkdownAction.ITALIC
    )
    assertEquals("alpha", unwrapOuter.text)

    // Double-tap empty marker cleanup
    val emptyPair = MarkdownFormatter.applyAction(
      TextFieldValue("text ", TextRange(5)),
      MarkdownAction.BOLD
    )
    assertEquals("text ****", emptyPair.text)
    val collapsedCleaned = MarkdownFormatter.applyAction(emptyPair, MarkdownAction.BOLD)
    assertEquals("text ", collapsedCleaned.text)

    // Multi-line bullet toggle & prefix replacement without stacking
    val multiBullet = MarkdownFormatter.applyAction(
      TextFieldValue("one\ntwo", TextRange(0, 7)),
      MarkdownAction.BULLET
    )
    assertEquals("- one\n- two", multiBullet.text)

    val switchToQuote = MarkdownFormatter.applyAction(multiBullet, MarkdownAction.QUOTE)
    assertEquals("> one\n> two", switchToQuote.text)
  }

  @Test
  fun notesRepository_duplicateNoteCopiesMediaIndependently() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, MyNotesDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
    val origPhoto = File(mediaDir, "orig_copy_test.jpg").apply { writeBytes(byteArrayOf(9, 8, 7, 6)) }
    try {
      val repo = NotesRepository(
        context = context,
        noteDao = db.noteDao(),
        preferencesStore = PreferencesStore(context),
        backupManager = BackupManager(context),
      )

      val source = NoteItem(
        id = "src-1",
        title = "Design Spec",
        body = "Body text",
        folder = "Work",
        attachments = listOf(NoteAttachment("att-1", NoteAttachmentType.IMAGE, origPhoto.absolutePath)),
        pinned = true,
        reminderAtMillis = 1_900_000_000_000L,
      )
      repo.saveNote(source)

      val copy = repo.duplicateNote(source)
      assertNotEquals(source.id, copy.id)
      assertEquals("Design Spec (Copy)", copy.title)
      assertFalse(copy.pinned)
      assertNull(copy.reminderAtMillis)
      assertEquals(1, copy.attachments.size)
      val copiedPath = copy.attachments.first().path
      assertNotEquals(origPhoto.absolutePath, copiedPath)
      assertTrue(File(copiedPath).exists())

      // Deleting original permanently must not delete copy's media file
      repo.deletePermanently(listOf(source))
      assertFalse(origPhoto.exists())
      assertTrue(File(copiedPath).exists())

      repo.deletePermanently(listOf(copy))
      assertFalse(File(copiedPath).exists())
    } finally {
      origPhoto.delete()
      db.close()
    }
  }

  @Test
  fun cryptoManager_encryptsMediaAndDetectsCorruptedLocalCiphertext() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val mediaFile = File(context.cacheDir, "enc_media_test_${System.nanoTime()}.m4a")
    val originalBytes = byteArrayOf(10, 20, 30, 40, 50, 60, 70, 80)
    try {
      CryptoManager.writeEncryptedMediaFile(mediaFile, originalBytes)
      assertTrue(mediaFile.exists())
      assertTrue(CryptoManager.isEncryptedMediaFile(mediaFile))
      assertFalse(mediaFile.readBytes().contentEquals(originalBytes))

      val decrypted = CryptoManager.readDecryptedMediaBytes(mediaFile)
      assertNotNull(decrypted)
      assertTrue(decrypted!!.contentEquals(originalBytes))

      // Tampering with encrypted note payload returns Result failure instead of empty success
      val cipher = CryptoManager.encryptLocal("Sensitive content")
      val tampered = cipher.dropLast(4) + "AAAA"
      assertTrue(CryptoManager.decryptLocalResult(tampered).isFailure)
    } finally {
      mediaFile.delete()
    }
  }

  @Test
  fun notesRepository_preservesStoredNoteOnDecryptionErrorAndCountsPlainWords() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, MyNotesDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = NotesRepository(
        context = context,
        noteDao = db.noteDao(),
        preferencesStore = PreferencesStore(context),
        backupManager = BackupManager(context),
      )

      val saved = NoteItem(
        id = "safe-1",
        title = "Original Title",
        body = "# Heading\n**Hello** *world*",
        wordCount = 0,
      )
      repo.saveNote(saved)

      val loaded = repo.getNoteById("safe-1")!!
      assertEquals(3, loaded.wordCount)

      // Attempting to save a decryptionError placeholder must NOT overwrite stored data
      repo.saveNote(
        loaded.copy(
          title = "Decryption unavailable",
          body = "",
          decryptionError = true
        )
      )
      val stillIntact = repo.getNoteById("safe-1")!!
      assertEquals("Original Title", stillIntact.title)
      assertEquals("# Heading\n**Hello** *world*", stillIntact.body)
      assertFalse(stillIntact.decryptionError)
    } finally {
      db.close()
    }
  }
}
