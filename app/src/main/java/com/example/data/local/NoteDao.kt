package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

  @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAtMillis DESC")
  fun observeAllNotes(): Flow<List<NoteEntity>>

  @Query("SELECT * FROM notes")
  suspend fun getAllNotesSnapshot(): List<NoteEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNote(note: NoteEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNotes(notes: List<NoteEntity>)

  @Query("DELETE FROM notes WHERE id = :id")
  suspend fun deleteNoteById(id: String)

  @Query("DELETE FROM notes WHERE id IN (:ids)")
  suspend fun deleteNotesByIds(ids: List<String>)

  @Query("DELETE FROM notes WHERE trashed = 1")
  suspend fun emptyTrash()

  @Query("DELETE FROM notes")
  suspend fun deleteAllNotes()

  @Query("UPDATE notes SET folder = :newName WHERE folder = :oldName")
  suspend fun reassignFolder(oldName: String, newName: String)

  @Query("SELECT * FROM folders ORDER BY sortOrder ASC, createdAtMillis ASC")
  fun observeFolders(): Flow<List<FolderEntity>>

  @Query("SELECT * FROM folders ORDER BY sortOrder ASC, createdAtMillis ASC")
  suspend fun getAllFoldersSnapshot(): List<FolderEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFolder(folder: FolderEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFolders(folders: List<FolderEntity>)

  @Query("DELETE FROM folders WHERE name = :name")
  suspend fun deleteFolderByName(name: String)

  @Query("DELETE FROM folders")
  suspend fun deleteAllFolders()
}
