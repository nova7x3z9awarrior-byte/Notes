package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
  @PrimaryKey val id: String,
  val encryptedTitle: String,
  val encryptedBody: String,
  val encryptedChecklistJson: String,
  val encryptedMediaPath: String,
  val encryptedAttachmentsJson: String = "",
  val folder: String,
  val mode: String,
  val colorTag: String,
  val audioDurationSec: Int,
  val reminderAtMillis: Long? = null,
  val trashedAtMillis: Long? = null,
  val pinned: Boolean,
  val archived: Boolean,
  val trashed: Boolean,
  val locked: Boolean,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
  val wordCount: Int,
)

@Entity(tableName = "folders")
data class FolderEntity(
  @PrimaryKey val name: String,
  val createdAtMillis: Long,
  val sortOrder: Int,
)
