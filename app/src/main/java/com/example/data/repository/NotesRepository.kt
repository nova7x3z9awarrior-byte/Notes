package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.net.Uri
import com.example.data.backup.BackupManager
import com.example.data.backup.ImportResult
import com.example.data.local.FolderEntity
import com.example.data.local.NoteDao
import com.example.data.local.NoteEntity
import com.example.data.local.PreferencesStore
import com.example.data.model.ChecklistItem
import com.example.data.model.DEFAULT_FOLDER_NAME
import com.example.data.model.FolderItem
import com.example.data.model.MAX_NOTE_WORDS
import com.example.data.model.NoteAttachment
import com.example.data.model.NoteAttachmentType
import com.example.data.model.NoteColorTag
import com.example.data.model.NoteItem
import com.example.data.model.NoteMode
import com.example.data.model.WordCounter
import com.example.security.CryptoManager
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class ChecklistRecord(
  val id: String,
  val text: String,
  val done: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class AttachmentRecord(
  val id: String,
  val type: String,
  val path: String,
  val durationSec: Int = 0,
)

class NotesRepository(
  private val context: Context,
  private val noteDao: NoteDao,
  private val preferencesStore: PreferencesStore,
  private val backupManager: BackupManager,
) {
  private val moshi = Moshi.Builder().build()
  private val checklistType = Types.newParameterizedType(List::class.java, ChecklistRecord::class.java)
  private val checklistAdapter = moshi.adapter<List<ChecklistRecord>>(checklistType)
  private val attachmentType = Types.newParameterizedType(List::class.java, AttachmentRecord::class.java)
  private val attachmentAdapter = moshi.adapter<List<AttachmentRecord>>(attachmentType)

  val mediaDir: File by lazy { File(context.filesDir, "media").apply { mkdirs() } }

  val notesFlow: Flow<List<NoteItem>> = noteDao.observeAllNotes()
    .map { entities -> entities.map { decryptEntity(it) } }
    .flowOn(Dispatchers.Default)

  val foldersFlow: Flow<List<FolderItem>> = noteDao.observeFolders()
    .map { list ->
      list.map { FolderItem(name = it.name, createdAtMillis = it.createdAtMillis, sortOrder = it.sortOrder) }
    }

  suspend fun getAllNotesSnapshot(): List<NoteItem> = withContext(Dispatchers.IO) {
    noteDao.getAllNotesSnapshot().map { decryptEntity(it) }
  }

  suspend fun getNoteById(id: String): NoteItem? = withContext(Dispatchers.IO) {
    noteDao.getAllNotesSnapshot().firstOrNull { it.id == id }?.let { decryptEntity(it) }
  }

  suspend fun clearReminder(noteId: String) = withContext(Dispatchers.IO) {
    val entity = noteDao.getAllNotesSnapshot().firstOrNull { it.id == noteId } ?: return@withContext
    noteDao.upsertNote(entity.copy(reminderAtMillis = null))
  }

  suspend fun ensureInitialDataSeeded() = withContext(Dispatchers.IO) {
    val prefs = preferencesStore.preferencesFlow.first()
    val existingFolders = noteDao.getAllFoldersSnapshot()
    if (existingFolders.isEmpty()) {
      seedDefaultFolders()
    } else {
      val missingDefaults = listOf("Work", "Personal", "Ideas", "Journal", DEFAULT_FOLDER_NAME)
        .filter { name -> existingFolders.none { it.name.equals(name, ignoreCase = true) } }
      if (missingDefaults.isNotEmpty()) {
        val now = System.currentTimeMillis()
        noteDao.upsertFolders(
          missingDefaults.mapIndexed { idx, name ->
            FolderEntity(
              name = name,
              createdAtMillis = now + idx,
              sortOrder = existingFolders.size + idx
            )
          }
        )
      }
    }

    val existingNotes = noteDao.getAllNotesSnapshot()
    if (!prefs.hasSeededDefaults) {
      if (existingNotes.isEmpty()) {
        seedSampleNotes()
      }
      preferencesStore.markSeeded()
      preferencesStore.markSeedsMigratedV2()
    } else if (!prefs.hasMigratedSeedsV2) {
      val decrypted = existingNotes.map { decryptEntity(it) }
      val legacySeedTitles = setOf(
        "Design System",
        "Material Theory",
        "Weekly Checklist",
        "Creative Act",
        "Weekend Trip",
        "Coffee Ratio",
      )
      val onlyUntouchedLegacySeeds = decrypted.isEmpty() || (
        decrypted.size <= 6 &&
          decrypted.all { it.id.startsWith("seed_") && it.title in legacySeedTitles }
        )
      if (onlyUntouchedLegacySeeds) {
        if (existingNotes.isNotEmpty()) {
          noteDao.deleteNotesByIds(existingNotes.map { it.id })
        }
        seedSampleNotes()
      }
      preferencesStore.markSeedsMigratedV2()
    }
  }

  private suspend fun seedDefaultFolders() {
    val now = System.currentTimeMillis()
    val defaults = listOf("Work", "Personal", "Ideas", "Journal", DEFAULT_FOLDER_NAME)
    noteDao.upsertFolders(
      defaults.mapIndexed { idx, name ->
        FolderEntity(name = name, createdAtMillis = now + idx, sortOrder = idx)
      }
    )
  }

  private fun ensureSampleGradientImagePath(): String? = runCatching {
    val outFile = File(mediaDir, "sample_gradient_concept.png")
    if (outFile.exists() && outFile.length() > 0L && CryptoManager.isEncryptedMediaFile(outFile)) {
      return@runCatching outFile.absolutePath
    }
    val w = 400
    val h = 220
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f,
        0f,
        w.toFloat(),
        h.toFloat(),
        intArrayOf(0xFF4C1D95.toInt(), 0xFF7C3AED.toInt(), 0xFF0EA5E9.toInt()),
        floatArrayOf(0f, 0.5f, 1f),
        Shader.TileMode.CLAMP
      )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0x29FFFFFF
    }
    canvas.drawCircle(310f, 60f, 46f, orbPaint)

    val wavePath = Path().apply {
      moveTo(0f, 175f)
      quadTo(110f, 115f, 210f, 155f)
      quadTo(305f, 195f, 400f, 130f)
      lineTo(400f, 220f)
      lineTo(0f, 220f)
      close()
    }
    val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0x7309090B
    }
    canvas.drawPath(wavePath, wavePaint)

    val pngBytes = java.io.ByteArrayOutputStream().use { out ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
      out.toByteArray()
    }
    bitmap.recycle()
    CryptoManager.writeEncryptedMediaFile(outFile, pngBytes)
    outFile.absolutePath
  }.getOrNull()

  private suspend fun seedSampleNotes() {
    val now = System.currentTimeMillis()
    val hour = 3_600_000L
    val day = 86_400_000L
    val gradientImagePath = ensureSampleGradientImagePath()
    val sampleImageAttachments = gradientImagePath?.let {
      listOf(NoteAttachment(id = "att_seed_3", type = NoteAttachmentType.IMAGE, path = it))
    }.orEmpty()

    val samples = listOf(
      NoteItem(
        id = "seed_1",
        title = "Q4 Product Sprint",
        body = "Finalize bento dashboard cards, refine spring micro-interactions, and ship mobile dark mode polish before Friday.",
        folder = "Work",
        mode = NoteMode.TEXT,
        colorTag = NoteColorTag.DEFAULT,
        pinned = true,
        createdAtMillis = now - 2 * hour,
        updatedAtMillis = now - 2 * hour,
      ),
      NoteItem(
        id = "seed_2",
        title = "Weekend Checklist",
        body = "",
        folder = "Personal",
        mode = NoteMode.LIST,
        checklist = listOf(
          ChecklistItem("c1", "Morning workout", done = true),
          ChecklistItem("c2", "College reading", done = false),
          ChecklistItem("c3", "UI Project review", done = false),
        ),
        colorTag = NoteColorTag.DEFAULT,
        pinned = true,
        createdAtMillis = now - day,
        updatedAtMillis = now - day,
      ),
      NoteItem(
        id = "seed_3",
        title = "Gradient Concept",
        body = "Violet to sky atmospheric backdrop for the hero summary widget.",
        folder = "Ideas",
        mode = NoteMode.IMAGE,
        mediaPath = gradientImagePath,
        attachments = sampleImageAttachments,
        colorTag = NoteColorTag.DEFAULT,
        pinned = false,
        createdAtMillis = now - 2 * day,
        updatedAtMillis = now - 2 * day,
      ),
      NoteItem(
        id = "seed_4",
        title = "Walk Voice Memo",
        body = "Captured quick thoughts on simplifying the floating bottom navigation pill.",
        folder = "Journal",
        mode = NoteMode.AUDIO,
        audioDurationSec = 34,
        colorTag = NoteColorTag.DEFAULT,
        pinned = false,
        createdAtMillis = now - 3 * day,
        updatedAtMillis = now - 3 * day,
      ),
      NoteItem(
        id = "seed_5",
        title = "Book Highlights",
        body = "Great interfaces reduce cognitive load by grouping related actions into predictable spatial zones.",
        folder = "Ideas",
        mode = NoteMode.TEXT,
        colorTag = NoteColorTag.DEFAULT,
        pinned = true,
        createdAtMillis = now - 4 * day,
        updatedAtMillis = now - 4 * day,
      ),
      NoteItem(
        id = "seed_6",
        title = "Client Sync Notes",
        body = "Confirmed deliverables, timeline milestones, and accessibility contrast targets for dark surfaces.",
        folder = "Work",
        mode = NoteMode.TEXT,
        colorTag = NoteColorTag.DEFAULT,
        pinned = false,
        createdAtMillis = now - 5 * day,
        updatedAtMillis = now - 5 * day,
      ),
      NoteItem(
        id = "seed_7",
        title = "Material Theory",
        body = "Explore obsidian bento elevation, high-contrast typography, and zero-latency offline search across 100,000-word notes.",
        folder = DEFAULT_FOLDER_NAME,
        mode = NoteMode.TEXT,
        colorTag = NoteColorTag.DEFAULT,
        pinned = false,
        createdAtMillis = now - 6 * day,
        updatedAtMillis = now - 6 * day,
      ),
    ).map { it.copy(wordCount = computeWordCount(it)) }

    noteDao.upsertNotes(samples.map { encryptNote(it) })
  }

  suspend fun saveNote(note: NoteItem) = withContext(Dispatchers.Default) {
    if (note.decryptionError) return@withContext
    val checklistWords = WordCounter.countChecklistWords(note.checklist)
    val remainingBodyBudget = (MAX_NOTE_WORDS - checklistWords).coerceAtLeast(0)
    val plainBodyWords = WordCounter.countWords(plainBodyText(note.body))
    val safeBody = if (plainBodyWords > remainingBodyBudget) {
      WordCounter.enforceMaxWords(note.body, remainingBodyBudget)
    } else {
      note.body
    }
    val attachments = note.resolvedAttachments()
    val primaryPath = attachments.firstOrNull()?.path ?: note.mediaPath
    val audioSec = attachments.firstOrNull { it.type == NoteAttachmentType.AUDIO }?.durationSec
      ?: note.audioDurationSec
    val canonicalFolder = ensureFolderExists(note.folder.ifBlank { DEFAULT_FOLDER_NAME })
    val sanitized = note.copy(
      body = safeBody,
      folder = canonicalFolder,
      attachments = attachments,
      mediaPath = primaryPath,
      audioDurationSec = audioSec,
      wordCount = computeWordCount(note.copy(body = safeBody)),
      updatedAtMillis = System.currentTimeMillis()
    )

    val allEntities = noteDao.getAllNotesSnapshot()
    val existingNote = allEntities.firstOrNull { it.id == note.id }?.let { decryptEntity(it) }
    noteDao.upsertNote(encryptNote(sanitized))

    if (existingNote != null) {
      val newPaths = buildSet {
        sanitized.mediaPath?.takeIf { it.isNotBlank() }?.let { add(it) }
        sanitized.attachments.forEach { if (it.path.isNotBlank()) add(it.path) }
      }
      val removedPaths = buildSet {
        existingNote.mediaPath?.takeIf { it.isNotBlank() && it !in newPaths }?.let { add(it) }
        existingNote.attachments.forEach { if (it.path.isNotBlank() && it.path !in newPaths) add(it.path) }
      }
      if (removedPaths.isNotEmpty()) {
        val otherNotesPaths = allEntities
          .filter { it.id != note.id }
          .map { decryptEntity(it) }
          .flatMap { other ->
            buildList {
              other.mediaPath?.takeIf { it.isNotBlank() }?.let { add(it) }
              other.attachments.forEach { if (it.path.isNotBlank()) add(it.path) }
            }
          }
          .toSet()
        removedPaths
          .filter { it !in otherNotesPaths }
          .forEach { path -> runCatching { File(path).delete() } }
      }
    }
  }

  suspend fun togglePin(note: NoteItem) = withContext(Dispatchers.Default) {
    noteDao.upsertNote(encryptNote(note.copy(pinned = !note.pinned, updatedAtMillis = System.currentTimeMillis())))
  }

  suspend fun batchSetPinned(notes: List<NoteItem>, pinned: Boolean) = withContext(Dispatchers.Default) {
    val now = System.currentTimeMillis()
    noteDao.upsertNotes(notes.map { encryptNote(it.copy(pinned = pinned, updatedAtMillis = now)) })
  }

  suspend fun batchSetColor(notes: List<NoteItem>, colorTag: NoteColorTag) = withContext(Dispatchers.Default) {
    val now = System.currentTimeMillis()
    noteDao.upsertNotes(notes.map { encryptNote(it.copy(colorTag = colorTag, updatedAtMillis = now)) })
  }

  suspend fun batchMoveFolder(notes: List<NoteItem>, folder: String) = withContext(Dispatchers.Default) {
    val canonicalFolder = ensureFolderExists(folder)
    val now = System.currentTimeMillis()
    noteDao.upsertNotes(notes.map { encryptNote(it.copy(folder = canonicalFolder, updatedAtMillis = now)) })
  }

  suspend fun batchSetArchived(notes: List<NoteItem>, archived: Boolean) = withContext(Dispatchers.Default) {
    val now = System.currentTimeMillis()
    noteDao.upsertNotes(
      notes.map {
        encryptNote(
          it.copy(
            archived = archived,
            trashed = false,
            trashedAtMillis = null,
            pinned = if (archived) false else it.pinned,
            updatedAtMillis = now
          )
        )
      }
    )
  }

  suspend fun moveToTrash(notes: List<NoteItem>) = withContext(Dispatchers.Default) {
    val now = System.currentTimeMillis()
    noteDao.upsertNotes(
      notes.map {
        encryptNote(
          it.copy(
            trashed = true,
            trashedAtMillis = now,
            archived = false,
            pinned = false,
            updatedAtMillis = now
          )
        )
      }
    )
  }

  suspend fun restoreFromTrash(notes: List<NoteItem>) = withContext(Dispatchers.Default) {
    val now = System.currentTimeMillis()
    noteDao.upsertNotes(
      notes.map { encryptNote(it.copy(trashed = false, trashedAtMillis = null, updatedAtMillis = now)) }
    )
  }

  suspend fun restoreSnapshots(notes: List<NoteItem>) = withContext(Dispatchers.Default) {
    if (notes.isEmpty()) return@withContext
    noteDao.upsertNotes(notes.map { encryptNote(it) })
  }

  suspend fun duplicateNote(source: NoteItem): NoteItem = withContext(Dispatchers.IO) {
    val copiedAttachments = source.resolvedAttachments().map { att ->
      val srcFile = File(att.path)
      val newPath = if (srcFile.exists() && srcFile.isFile) {
        val ext = srcFile.extension.ifBlank {
          when (att.type) {
            NoteAttachmentType.AUDIO -> "m4a"
            NoteAttachmentType.DRAWING -> "png"
            NoteAttachmentType.IMAGE -> "jpg"
          }
        }
        val prefix = when (att.type) {
          NoteAttachmentType.AUDIO -> "audio"
          NoteAttachmentType.DRAWING -> "draw"
          NoteAttachmentType.IMAGE -> "img"
        }
        val dest = File(mediaDir, "${prefix}_${UUID.randomUUID()}.$ext")
        runCatching { srcFile.copyTo(dest, overwrite = true); dest.absolutePath }.getOrDefault(att.path)
      } else {
        att.path
      }
      att.copy(id = "att_${UUID.randomUUID()}", path = newPath)
    }
    val now = System.currentTimeMillis()
    val baseTitle = source.title.trim().ifEmpty { "Untitled Note" }
    val copyTitle = if (baseTitle.endsWith(" (Copy)")) baseTitle else "$baseTitle (Copy)"
    val copy = source.copy(
      id = "note_${UUID.randomUUID()}",
      title = copyTitle,
      attachments = copiedAttachments,
      mediaPath = copiedAttachments.firstOrNull()?.path,
      checklist = source.checklist.map { it.copy(id = "item_${UUID.randomUUID()}") },
      reminderAtMillis = null,
      pinned = false,
      archived = false,
      trashed = false,
      trashedAtMillis = null,
      createdAtMillis = now,
      updatedAtMillis = now,
    )
    saveNote(copy)
    copy
  }

  private fun deleteUnreferencedMediaFiles(notesToDelete: List<NoteItem>, remainingEntities: List<NoteEntity>) {
    val activePaths = remainingEntities
      .map { decryptEntity(it) }
      .flatMap { other ->
        buildList {
          other.mediaPath?.takeIf { it.isNotBlank() }?.let { add(it) }
          other.attachments.forEach { if (it.path.isNotBlank()) add(it.path) }
        }
      }
      .toSet()

    val candidatePaths = buildSet {
      notesToDelete.forEach { note ->
        note.mediaPath?.takeIf { it.isNotBlank() }?.let { add(it) }
        note.attachments.forEach { if (it.path.isNotBlank()) add(it.path) }
      }
    }
    candidatePaths
      .filter { it !in activePaths }
      .forEach { path -> runCatching { File(path).delete() } }
  }

  suspend fun deletePermanently(notes: List<NoteItem>) = withContext(Dispatchers.IO) {
    val deletedIds = notes.map { it.id }.toSet()
    val remaining = noteDao.getAllNotesSnapshot().filterNot { it.id in deletedIds }
    deleteUnreferencedMediaFiles(notes, remaining)
    noteDao.deleteNotesByIds(notes.map { it.id })
  }

  suspend fun emptyTrash() = withContext(Dispatchers.IO) {
    val all = noteDao.getAllNotesSnapshot()
    val trashedNotes = all.filter { it.trashed }.map { decryptEntity(it) }
    val remaining = all.filterNot { it.trashed }
    deleteUnreferencedMediaFiles(trashedNotes, remaining)
    noteDao.emptyTrash()
  }

  suspend fun createFolder(name: String) = withContext(Dispatchers.IO) {
    val clean = name.trim()
    if (clean.isEmpty()) return@withContext
    val existing = noteDao.getAllFoldersSnapshot()
    if (existing.none { it.name.equals(clean, ignoreCase = true) }) {
      noteDao.upsertFolder(
        FolderEntity(name = clean, createdAtMillis = System.currentTimeMillis(), sortOrder = existing.size)
      )
    }
  }

  suspend fun renameFolder(oldName: String, newName: String) = withContext(Dispatchers.IO) {
    val clean = newName.trim()
    if (clean.isEmpty() || oldName == DEFAULT_FOLDER_NAME || oldName == clean) return@withContext
    val existing = noteDao.getAllFoldersSnapshot()
    val oldFolder = existing.firstOrNull { it.name == oldName } ?: return@withContext
    if (existing.any { it.name.equals(clean, ignoreCase = true) }) return@withContext
    noteDao.upsertFolder(oldFolder.copy(name = clean))
    noteDao.deleteFolderByName(oldName)
    noteDao.reassignFolder(oldName, clean)
  }

  suspend fun deleteFolder(name: String) = withContext(Dispatchers.IO) {
    if (name == DEFAULT_FOLDER_NAME) return@withContext
    noteDao.reassignFolder(name, DEFAULT_FOLDER_NAME)
    noteDao.deleteFolderByName(name)
  }

  suspend fun ensureFolderExists(name: String): String {
    val clean = name.trim().ifBlank { DEFAULT_FOLDER_NAME }
    val existing = noteDao.getAllFoldersSnapshot()
    val match = existing.firstOrNull { it.name.equals(clean, ignoreCase = true) }
    if (match != null) return match.name
    noteDao.upsertFolder(
      FolderEntity(name = clean, createdAtMillis = System.currentTimeMillis(), sortOrder = existing.size)
    )
    return clean
  }

  data class ExportBackupStats(
    val noteCount: Int,
    val skippedLargeMediaCount: Int,
  )

  suspend fun exportBackupToUri(uri: Uri, password: String? = null): Result<ExportBackupStats> = withContext(Dispatchers.IO) {
    runCatching {
      val notes = noteDao.getAllNotesSnapshot().map { decryptEntity(it) }
      val folders = noteDao.getAllFoldersSnapshot()
        .map { FolderItem(it.name, it.createdAtMillis, it.sortOrder) }
      val exportOutput = backupManager.createBackupJsonWithStats(notes, folders, password)
      context.contentResolver.openOutputStream(uri)?.use { stream ->
        stream.write(exportOutput.json.toByteArray(Charsets.UTF_8))
      } ?: error("Unable to open destination file")
      ExportBackupStats(noteCount = notes.size, skippedLargeMediaCount = exportOutput.skippedLargeMediaCount)
    }
  }

  suspend fun readBackupFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      context.contentResolver.openInputStream(uri)?.use { stream ->
        stream.bufferedReader(Charsets.UTF_8).readText()
      } ?: error("Unable to read selected backup file")
    }
  }

  suspend fun importBackupJson(
    rawJson: String,
    password: String?,
    replaceExisting: Boolean,
  ): ImportResult = withContext(Dispatchers.IO) {
    val (parseStatus, payload) = backupManager.parseBackupJson(rawJson, password)
    if (payload == null) return@withContext parseStatus

    val previousNotesById = if (replaceExisting) {
      emptyMap()
    } else {
      noteDao.getAllNotesSnapshot().map { decryptEntity(it) }.associateBy { it.id }
    }

    if (replaceExisting) {
      val profilePath = preferencesStore.preferencesFlow.first().profileImagePath
      mediaDir.listFiles()?.forEach { file ->
        if (file.absolutePath != profilePath) {
          runCatching { file.delete() }
        }
      }
      noteDao.deleteAllNotes()
      noteDao.deleteAllFolders()
      seedDefaultFolders()
    }

    val (restoredFolders, restoredNotes) = backupManager.restoreNotesFromPayload(payload)
    val existingFolders = noteDao.getAllFoldersSnapshot()
    val canonicalMap = existingFolders.associateBy({ it.name.lowercase() }, { it.name }).toMutableMap()
    val newFolderEntities = mutableListOf<FolderEntity>()
    restoredFolders.forEach { folder ->
      val key = folder.name.lowercase()
      if (!canonicalMap.containsKey(key)) {
        canonicalMap[key] = folder.name
        newFolderEntities += FolderEntity(folder.name, folder.createdAtMillis, existingFolders.size + newFolderEntities.size)
      }
    }
    if (newFolderEntities.isNotEmpty()) {
      noteDao.upsertFolders(newFolderEntities)
    }

    val normalizedNotes = restoredNotes.map { note ->
      val canonical = canonicalMap[note.folder.lowercase()] ?: ensureFolderExists(note.folder)
      note.copy(folder = canonical)
    }
    if (normalizedNotes.isNotEmpty()) {
      noteDao.upsertNotes(normalizedNotes.map { encryptNote(it) })
    }

    if (!replaceExisting && previousNotesById.isNotEmpty()) {
      val overwrittenOldMedia = normalizedNotes.flatMap { incoming ->
        val old = previousNotesById[incoming.id] ?: return@flatMap emptyList()
        buildList {
          old.mediaPath?.takeIf { it.isNotBlank() }?.let { add(it) }
          old.attachments.forEach { if (it.path.isNotBlank()) add(it.path) }
        }
      }.toSet()

      if (overwrittenOldMedia.isNotEmpty()) {
        val activePaths = noteDao.getAllNotesSnapshot()
          .map { decryptEntity(it) }
          .flatMap { n ->
            buildList {
              n.mediaPath?.takeIf { it.isNotBlank() }?.let { add(it) }
              n.attachments.forEach { if (it.path.isNotBlank()) add(it.path) }
            }
          }
          .toSet()
        overwrittenOldMedia
          .filter { it !in activePaths }
          .forEach { path -> runCatching { File(path).delete() } }
      }
    }

    ImportResult.Success(normalizedNotes.size, newFolderEntities.size)
  }

  suspend fun copyImageUriToPrivateStorage(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
      val bytes = context.contentResolver.openInputStream(sourceUri)?.use { input ->
        input.readBytes()
      } ?: return@runCatching null
      if (bytes.isEmpty()) return@runCatching null
      val file = File(mediaDir, "img_${UUID.randomUUID()}.jpg")
      CryptoManager.writeEncryptedMediaFile(file, bytes)
      file.absolutePath
    }.getOrNull()
  }

  fun createDrawingFile(): File = File(mediaDir, "draw_${UUID.randomUUID()}.png")

  fun createAudioFile(): File = File(mediaDir, "audio_${UUID.randomUUID()}.m4a")

  private fun plainBodyText(body: String): String =
    if (hasPossibleMarkdownMarkers(body)) {
      com.example.ui.components.MarkdownFormatter.toPlainText(body)
    } else {
      body
    }

  private fun computeWordCount(note: NoteItem): Int {
    val bodyWords = WordCounter.countWords(plainBodyText(note.body))
    val listWords = WordCounter.countChecklistWords(note.checklist)
    return bodyWords + listWords
  }

  private fun encryptNote(note: NoteItem): NoteEntity {
    val checklistJson = checklistAdapter.toJson(
      note.checklist.map { ChecklistRecord(it.id, it.text, it.done) }
    )
    val attachmentsJson = if (note.attachments.isNotEmpty()) {
      attachmentAdapter.toJson(
        note.attachments.map { AttachmentRecord(it.id, it.type.name, it.path, it.durationSec) }
      )
    } else {
      ""
    }
    return NoteEntity(
      id = note.id,
      encryptedTitle = CryptoManager.encryptLocal(note.title),
      encryptedBody = CryptoManager.encryptLocal(note.body),
      encryptedChecklistJson = CryptoManager.encryptLocal(checklistJson),
      encryptedMediaPath = CryptoManager.encryptLocal(note.mediaPath.orEmpty()),
      encryptedAttachmentsJson = if (attachmentsJson.isNotEmpty()) CryptoManager.encryptLocal(attachmentsJson) else "",
      folder = note.folder,
      mode = note.mode.name,
      colorTag = note.colorTag.id,
      audioDurationSec = note.audioDurationSec,
      reminderAtMillis = note.reminderAtMillis,
      trashedAtMillis = note.trashedAtMillis,
      pinned = note.pinned,
      archived = note.archived,
      trashed = note.trashed,
      locked = note.locked,
      createdAtMillis = note.createdAtMillis,
      updatedAtMillis = note.updatedAtMillis,
      wordCount = note.wordCount,
    )
  }

  private fun decryptEntity(entity: NoteEntity): NoteItem {
    val titleRes = CryptoManager.decryptLocalResult(entity.encryptedTitle)
    val bodyRes = CryptoManager.decryptLocalResult(entity.encryptedBody)
    val checklistRes = CryptoManager.decryptLocalResult(entity.encryptedChecklistJson)
    val mediaPathRes = CryptoManager.decryptLocalResult(entity.encryptedMediaPath)
    val attachmentsRes = if (entity.encryptedAttachmentsJson.isNotBlank()) {
      CryptoManager.decryptLocalResult(entity.encryptedAttachmentsJson)
    } else {
      Result.success("")
    }
    val hasDecryptionError =
      titleRes.isFailure || bodyRes.isFailure || checklistRes.isFailure || mediaPathRes.isFailure || attachmentsRes.isFailure

    val checklistJson = checklistRes.getOrDefault("")
    val records = if (checklistJson.isNotBlank()) {
      runCatching { checklistAdapter.fromJson(checklistJson) }.getOrNull().orEmpty()
    } else {
      emptyList()
    }
    val attachmentsJson = attachmentsRes.getOrDefault("")
    val attachmentRecords = if (attachmentsJson.isNotBlank()) {
      runCatching { attachmentAdapter.fromJson(attachmentsJson) }.getOrNull().orEmpty()
    } else {
      emptyList()
    }
    val mediaPath = mediaPathRes.getOrDefault("").takeIf { it.isNotBlank() }
    val mode = NoteMode.fromString(entity.mode)
    val attachments = if (attachmentRecords.isNotEmpty()) {
      attachmentRecords.map {
        NoteAttachment(
          id = it.id,
          type = NoteAttachmentType.fromString(it.type),
          path = it.path,
          durationSec = it.durationSec
        )
      }
    } else if (mediaPath != null) {
      val legacyType = when (mode) {
        NoteMode.DRAWING -> NoteAttachmentType.DRAWING
        NoteMode.AUDIO -> NoteAttachmentType.AUDIO
        else -> NoteAttachmentType.IMAGE
      }
      listOf(NoteAttachment(id = "legacy_${entity.id}", type = legacyType, path = mediaPath, durationSec = entity.audioDurationSec))
    } else {
      emptyList()
    }

    val safeTitle = if (titleRes.isFailure) "Decryption unavailable" else titleRes.getOrDefault("")

    return NoteItem(
      id = entity.id,
      title = safeTitle,
      body = bodyRes.getOrDefault(""),
      folder = entity.folder.ifBlank { DEFAULT_FOLDER_NAME },
      mode = mode,
      checklist = records.map { ChecklistItem(it.id, it.text, it.done) },
      mediaPath = mediaPath ?: attachments.firstOrNull()?.path,
      audioDurationSec = entity.audioDurationSec,
      attachments = attachments,
      reminderAtMillis = entity.reminderAtMillis,
      trashedAtMillis = entity.trashedAtMillis,
      colorTag = NoteColorTag.fromId(entity.colorTag),
      pinned = entity.pinned,
      archived = entity.archived,
      trashed = entity.trashed,
      locked = entity.locked,
      createdAtMillis = entity.createdAtMillis,
      updatedAtMillis = entity.updatedAtMillis,
      wordCount = entity.wordCount,
      decryptionError = hasDecryptionError,
    )
  }

  companion object {
    private fun hasPossibleMarkdownMarkers(text: String): Boolean =
      text.indexOf('*') >= 0 ||
        text.indexOf('`') >= 0 ||
        text.indexOf('#') >= 0 ||
        text.indexOf('>') >= 0 ||
        text.indexOf("- ") >= 0

    /**
     * Searches across title, body (including stripped rich-text/Markdown), checklist items, and folder.
     * Supports full phrase queries like "Material Theory" as well as multi-word matching.
     * When a note is locked (and lock protection is active), body & checklist content are excluded
     * so protected content never leaks in search results or card snippets.
     */
    fun matchesSearch(
      note: NoteItem,
      rawQuery: String,
      respectLockPrivacy: Boolean = true,
    ): Boolean {
      val q = rawQuery.trim()
      if (q.isEmpty()) return true
      val lowerQ = q.lowercase()
      val hideBodyAndChecklist = note.locked && respectLockPrivacy

      if (note.title.lowercase().contains(lowerQ)) return true
      if (note.folder.lowercase().contains(lowerQ)) return true
      val plainBodyLower = if (!hideBodyAndChecklist) {
        val rawLower = note.body.lowercase()
        if (rawLower.contains(lowerQ)) return true
        val stripped = if (hasPossibleMarkdownMarkers(note.body)) {
          com.example.ui.components.MarkdownFormatter.toPlainText(note.body).lowercase()
        } else {
          rawLower
        }
        if (stripped.contains(lowerQ)) return true
        if (note.checklist.any { it.text.lowercase().contains(lowerQ) }) return true
        stripped
      } else {
        ""
      }

      val tokens = lowerQ.split(Regex("\\s+")).filter { it.isNotBlank() }
      if (tokens.size <= 1) return false
      return tokens.all { token ->
        note.title.lowercase().contains(token) ||
          note.folder.lowercase().contains(token) ||
          (!hideBodyAndChecklist && (
            plainBodyLower.contains(token) ||
              note.checklist.any { it.text.lowercase().contains(token) }
            ))
      }
    }

    /**
     * Extracts a centered snippet around the matched keyword inside long (up to 100k-word) notes.
     */
    fun buildSearchSnippet(note: NoteItem, rawQuery: String, radiusChars: Int = 55): String {
      if (note.locked) return ""
      val cleanBody = if (hasPossibleMarkdownMarkers(note.body)) {
        com.example.ui.components.MarkdownFormatter.toPlainText(note.body)
      } else {
        note.body
      }
      val q = rawQuery.trim()
      if (q.isBlank()) return cleanBody
      val idx = cleanBody.indexOf(q, ignoreCase = true)
      if (idx >= 0) {
        val start = (idx - radiusChars).coerceAtLeast(0)
        val end = (idx + q.length + radiusChars).coerceAtMost(cleanBody.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < cleanBody.length) "…" else ""
        return prefix + cleanBody.substring(start, end).replace('\n', ' ') + suffix
      }
      val listMatch = note.checklist.firstOrNull { it.text.contains(q, ignoreCase = true) }
      if (listMatch != null) return "☑ ${listMatch.text}"
      return cleanBody
    }
  }
}
