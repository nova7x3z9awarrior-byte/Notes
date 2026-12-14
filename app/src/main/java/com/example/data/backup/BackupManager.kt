package com.example.data.backup

import android.content.Context
import android.util.Base64
import com.example.data.model.ChecklistItem
import com.example.data.model.DEFAULT_FOLDER_NAME
import com.example.data.model.FolderItem
import com.example.data.model.NoteAttachment
import com.example.data.model.NoteAttachmentType
import com.example.data.model.NoteColorTag
import com.example.data.model.NoteItem
import com.example.data.model.NoteMode
import com.example.data.model.WordCounter
import com.example.security.CryptoManager
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import java.io.File
import java.util.UUID

@JsonClass(generateAdapter = true)
data class BackupChecklistItem(
  val id: String,
  val text: String,
  val done: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class BackupAttachment(
  val id: String,
  val type: String,
  val fileName: String? = null,
  val mediaBase64: String? = null,
  val durationSec: Int = 0,
)

@JsonClass(generateAdapter = true)
data class BackupNoteItem(
  val id: String,
  val title: String,
  val body: String,
  val folder: String = DEFAULT_FOLDER_NAME,
  val mode: String = NoteMode.TEXT.name,
  val checklist: List<BackupChecklistItem> = emptyList(),
  val mediaFileName: String? = null,
  val mediaBase64: String? = null,
  val audioDurationSec: Int = 0,
  val attachments: List<BackupAttachment> = emptyList(),
  val reminderAtMillis: Long? = null,
  val trashedAtMillis: Long? = null,
  val colorTag: String = NoteColorTag.DEFAULT.id,
  val pinned: Boolean = false,
  val archived: Boolean = false,
  val trashed: Boolean = false,
  val locked: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class BackupFolderItem(
  val name: String,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val sortOrder: Int = 0,
)

@JsonClass(generateAdapter = true)
data class MyNotesBackupPayload(
  val app: String = "My Notes",
  val schemaVersion: Int = 2,
  val exportedAtMillis: Long = System.currentTimeMillis(),
  val folders: List<BackupFolderItem> = emptyList(),
  val notes: List<BackupNoteItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class EncryptedBackupEnvelope(
  val app: String = "My Notes",
  val encrypted: Boolean = true,
  val kdfHeader: String,
  val cipherPayload: String,
)

sealed class ImportResult {
  data class Success(val importedNotesCount: Int, val importedFoldersCount: Int) : ImportResult()
  data object PasswordRequired : ImportResult()
  data class Error(val message: String) : ImportResult()
}

data class BackupExportOutput(
  val json: String,
  val skippedLargeMediaCount: Int = 0,
)

class BackupManager(private val context: Context) {

  private val moshi: Moshi = Moshi.Builder().build()
  private val payloadAdapter = moshi.adapter(MyNotesBackupPayload::class.java).indent("  ")
  private val envelopeAdapter = moshi.adapter(EncryptedBackupEnvelope::class.java).indent("  ")

  private fun mediaDir(): File = File(context.filesDir, "media").apply { mkdirs() }

  private sealed interface MediaEncodeResult {
    data class Encoded(val fileName: String, val base64: String) : MediaEncodeResult
    data object SkippedTooLarge : MediaEncodeResult
    data object Missing : MediaEncodeResult
  }

  private fun encodeMediaFile(path: String?): MediaEncodeResult {
    val mediaFile = path?.let { File(it) }?.takeIf { it.exists() && it.isFile } ?: return MediaEncodeResult.Missing
    if (mediaFile.length() > 10L * 1024L * 1024L) {
      return MediaEncodeResult.SkippedTooLarge
    }
    val plainBytes = CryptoManager.readDecryptedMediaBytes(mediaFile) ?: return MediaEncodeResult.Missing
    if (plainBytes.size > 10 * 1024 * 1024) {
      return MediaEncodeResult.SkippedTooLarge
    }
    val encoded = runCatching {
      Base64.encodeToString(plainBytes, Base64.NO_WRAP)
    }.getOrNull() ?: return MediaEncodeResult.Missing
    return MediaEncodeResult.Encoded(mediaFile.name, encoded)
  }

  fun createBackupJson(
    notes: List<NoteItem>,
    folders: List<FolderItem>,
    password: String? = null,
  ): String = createBackupJsonWithStats(notes, folders, password).json

  fun createBackupJsonWithStats(
    notes: List<NoteItem>,
    folders: List<FolderItem>,
    password: String? = null,
  ): BackupExportOutput {
    var skippedLargeMediaCount = 0
    val backupNotes = notes.map { note ->
      val resolved = note.resolvedAttachments()
      val backupAttachments = resolved.mapNotNull { att ->
        when (val encoded = encodeMediaFile(att.path)) {
          is MediaEncodeResult.Encoded -> BackupAttachment(
            id = att.id,
            type = att.type.name,
            fileName = encoded.fileName,
            mediaBase64 = encoded.base64,
            durationSec = att.durationSec,
          )
          MediaEncodeResult.SkippedTooLarge -> {
            skippedLargeMediaCount += 1
            null
          }
          MediaEncodeResult.Missing -> null
        }
      }
      val firstAtt = backupAttachments.firstOrNull()
      BackupNoteItem(
        id = note.id,
        title = note.title,
        body = note.body,
        folder = note.folder,
        mode = note.mode.name,
        checklist = note.checklist.map { BackupChecklistItem(it.id, it.text, it.done) },
        mediaFileName = firstAtt?.fileName,
        mediaBase64 = firstAtt?.mediaBase64,
        audioDurationSec = note.audioDurationSec,
        attachments = backupAttachments,
        reminderAtMillis = note.reminderAtMillis,
        trashedAtMillis = note.trashedAtMillis,
        colorTag = note.colorTag.id,
        pinned = note.pinned,
        archived = note.archived,
        trashed = note.trashed,
        locked = note.locked,
        createdAtMillis = note.createdAtMillis,
        updatedAtMillis = note.updatedAtMillis,
      )
    }

    val payload = MyNotesBackupPayload(
      folders = folders.mapIndexed { idx, f ->
        BackupFolderItem(name = f.name, createdAtMillis = f.createdAtMillis, sortOrder = idx)
      },
      notes = backupNotes,
    )

    val plainJson = payloadAdapter.toJson(payload)
    val finalJson = if (!password.isNullOrBlank()) {
      val (header, cipher) = CryptoManager.encryptBackupWithPassword(plainJson, password)
      envelopeAdapter.toJson(
        EncryptedBackupEnvelope(kdfHeader = header, cipherPayload = cipher)
      )
    } else {
      plainJson
    }
    return BackupExportOutput(json = finalJson, skippedLargeMediaCount = skippedLargeMediaCount)
  }

  fun parseBackupJson(
    rawJson: String,
    password: String? = null,
  ): Pair<ImportResult, MyNotesBackupPayload?> {
    val trimmed = rawJson.trim()
    if (trimmed.isEmpty()) {
      return ImportResult.Error("Backup file is empty.") to null
    }

    // Check if this is a password-encrypted envelope
    val envelope = runCatching { envelopeAdapter.fromJson(trimmed) }.getOrNull()
    val resolvedJson = if (envelope != null && envelope.encrypted && envelope.cipherPayload.isNotBlank()) {
      if (password.isNullOrBlank()) {
        return ImportResult.PasswordRequired to null
      }
      try {
        CryptoManager.decryptBackupWithPassword(
          saltAndIv = envelope.kdfHeader,
          cipherB64 = envelope.cipherPayload,
          password = password
        )
      } catch (_: Throwable) {
        return ImportResult.Error("Wrong backup password or corrupted encrypted file.") to null
      }
    } else {
      trimmed
    }

    val payload = runCatching { payloadAdapter.fromJson(resolvedJson) }.getOrNull()
      ?: return ImportResult.Error("Invalid My Notes backup format.") to null

    return ImportResult.Success(payload.notes.size, payload.folders.size) to payload
  }

  private fun writeMediaCollisionSafe(dir: File, fileName: String, base64: String): String? = runCatching {
    val sanitized = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    var outFile = File(dir, sanitized)
    if (outFile.exists()) {
      outFile = File(dir, "${UUID.randomUUID().toString().take(8)}_$sanitized")
    }
    CryptoManager.writeEncryptedMediaFile(outFile, Base64.decode(base64, Base64.NO_WRAP))
    outFile.absolutePath
  }.getOrNull()

  fun restoreNotesFromPayload(payload: MyNotesBackupPayload): Pair<List<FolderItem>, List<NoteItem>> {
    val folders = payload.folders
      .filter { it.name.isNotBlank() }
      .map { FolderItem(name = it.name.trim(), createdAtMillis = it.createdAtMillis, sortOrder = it.sortOrder) }

    val dir = mediaDir()
    val notes = payload.notes.map { bn ->
      val mode = NoteMode.fromString(bn.mode)
      val restoredAttachments = if (bn.attachments.isNotEmpty()) {
        bn.attachments.mapNotNull { ba ->
          if (ba.mediaBase64.isNullOrBlank() || ba.fileName.isNullOrBlank()) {
            null
          } else {
            writeMediaCollisionSafe(dir, ba.fileName, ba.mediaBase64)?.let { path ->
              NoteAttachment(
                id = ba.id.ifBlank { "att_${UUID.randomUUID()}" },
                type = NoteAttachmentType.fromString(ba.type),
                path = path,
                durationSec = ba.durationSec,
              )
            }
          }
        }
      } else if (!bn.mediaBase64.isNullOrBlank() && !bn.mediaFileName.isNullOrBlank()) {
        val path = writeMediaCollisionSafe(dir, bn.mediaFileName, bn.mediaBase64)
        if (path != null) {
          val legacyType = when (mode) {
            NoteMode.DRAWING -> NoteAttachmentType.DRAWING
            NoteMode.AUDIO -> NoteAttachmentType.AUDIO
            else -> NoteAttachmentType.IMAGE
          }
          listOf(
            NoteAttachment(
              id = "att_${UUID.randomUUID()}",
              type = legacyType,
              path = path,
              durationSec = bn.audioDurationSec
            )
          )
        } else {
          emptyList()
        }
      } else {
        emptyList()
      }

      val checklist = bn.checklist.map { ChecklistItem(it.id, it.text, it.done) }
      val enforcedBody = WordCounter.enforceMaxWords(bn.body)
      val words = WordCounter.countChecklistWords(checklist) + WordCounter.countWords(enforcedBody)
      val primaryPath = restoredAttachments.firstOrNull()?.path
      val audioSec = restoredAttachments.firstOrNull { it.type == NoteAttachmentType.AUDIO }?.durationSec
        ?: bn.audioDurationSec

      NoteItem(
        id = bn.id,
        title = bn.title,
        body = enforcedBody,
        folder = bn.folder.ifBlank { DEFAULT_FOLDER_NAME },
        mode = mode,
        checklist = checklist,
        mediaPath = primaryPath,
        audioDurationSec = audioSec,
        attachments = restoredAttachments,
        reminderAtMillis = bn.reminderAtMillis,
        trashedAtMillis = bn.trashedAtMillis,
        colorTag = NoteColorTag.fromId(bn.colorTag),
        pinned = bn.pinned,
        archived = bn.archived,
        trashed = bn.trashed,
        locked = bn.locked,
        createdAtMillis = bn.createdAtMillis,
        updatedAtMillis = bn.updatedAtMillis,
        wordCount = words,
      )
    }

    return folders to notes
  }
}
