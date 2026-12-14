package com.example.data.model

import androidx.compose.ui.graphics.Color

const val MAX_NOTE_WORDS = 100_000
const val DEFAULT_FOLDER_NAME = "General"

enum class NoteMode(val badge: String) {
  TEXT("TEXT"),
  LIST("LIST"),
  AUDIO("AUDIO"),
  DRAWING("DRAWING"),
  IMAGE("IMAGE");

  companion object {
    fun fromString(value: String?): NoteMode =
      entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: TEXT
  }
}

enum class NoteAttachmentType {
  IMAGE,
  DRAWING,
  AUDIO;

  companion object {
    fun fromString(value: String?): NoteAttachmentType =
      entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: IMAGE
  }
}

data class NoteAttachment(
  val id: String,
  val type: NoteAttachmentType,
  val path: String,
  val durationSec: Int = 0,
)

enum class NoteColorTag(
  val id: String,
  val label: String,
  val darkSurfaceHex: Long,
  val lightSurfaceHex: Long,
  val dotHex: Long,
) {
  DEFAULT("default", "Default", 0xFF141414, 0xFFFFFFFF, 0xFFD4D4D8),
  CORAL("coral", "Crimson", 0xFF221313, 0xFFFFEFEA, 0xFFF94F2E),
  SAND("sand", "Amber", 0xFF211C10, 0xFFFCF6E8, 0xFFEAB308),
  MINT("mint", "Emerald", 0xFF102117, 0xFFEDF8F2, 0xFF22C55E),
  COBALT("cobalt", "Cobalt", 0xFF121B29, 0xFFEEF4FC, 0xFF3B82F6),
  DUSK("dusk", "Violet", 0xFF1D1426, 0xFFF5EFFC, 0xFFA855F7);

  fun surfaceColor(isDark: Boolean): Color = Color(if (isDark) darkSurfaceHex else lightSurfaceHex)
  fun dotColor(): Color = Color(dotHex)

  companion object {
    fun fromId(id: String?): NoteColorTag =
      entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
  }
}

enum class NoteCardSize(
  val label: String,
  val previewLines: Int,
  val minHeightDp: Int,
) {
  COMPACT("Compact", 2, 122),
  STANDARD("Standard", 3, 146),
  LARGE("Large", 6, 198);

  companion object {
    fun fromName(name: String?): NoteCardSize =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: STANDARD
  }
}

enum class EditorTextSize(
  val label: String,
  val bodySizeSp: Float,
  val lineHeightSp: Float,
) {
  SMALL("Small", 13.5f, 20f),
  MEDIUM("Medium", 15.5f, 23.5f),
  LARGE("Large", 18.5f, 28f);

  companion object {
    fun fromName(name: String?): EditorTextSize =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: MEDIUM
  }
}

enum class AppThemeStyle(
  val label: String,
  val subtitle: String,
) {
  MOBILE_BENTO("Mobile Bento", "Violet & obsidian bento (Default)"),
  BENTO_STUDIO("Bento Studio", "Signal orange & charcoal bento"),
  MODULAR_TECH("Modular Tech", "DotGothic & crisp crimson grid");

  companion object {
    fun fromName(name: String?): AppThemeStyle =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: MOBILE_BENTO
  }
}

data class ChecklistItem(
  val id: String,
  val text: String,
  val done: Boolean = false,
)

data class NoteItem(
  val id: String,
  val title: String,
  val body: String,
  val folder: String = DEFAULT_FOLDER_NAME,
  val mode: NoteMode = NoteMode.TEXT,
  val checklist: List<ChecklistItem> = emptyList(),
  val mediaPath: String? = null,
  val audioDurationSec: Int = 0,
  val attachments: List<NoteAttachment> = emptyList(),
  val reminderAtMillis: Long? = null,
  val trashedAtMillis: Long? = null,
  val colorTag: NoteColorTag = NoteColorTag.DEFAULT,
  val pinned: Boolean = false,
  val archived: Boolean = false,
  val trashed: Boolean = false,
  val locked: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
  val wordCount: Int = 0,
  val decryptionError: Boolean = false,
) {
  fun resolvedAttachments(): List<NoteAttachment> {
    if (attachments.isNotEmpty()) return attachments
    val legacyPath = mediaPath?.takeIf { it.isNotBlank() } ?: return emptyList()
    val legacyType = when (mode) {
      NoteMode.DRAWING -> NoteAttachmentType.DRAWING
      NoteMode.AUDIO -> NoteAttachmentType.AUDIO
      else -> NoteAttachmentType.IMAGE
    }
    return listOf(
      NoteAttachment(
        id = "legacy_$id",
        type = legacyType,
        path = legacyPath,
        durationSec = audioDurationSec
      )
    )
  }

  fun hasChecklistContent(): Boolean = mode == NoteMode.LIST || checklist.isNotEmpty()
  fun hasAudioContent(): Boolean = mode == NoteMode.AUDIO || resolvedAttachments().any { it.type == NoteAttachmentType.AUDIO }
  fun hasDrawingContent(): Boolean = mode == NoteMode.DRAWING || resolvedAttachments().any { it.type == NoteAttachmentType.DRAWING }
  fun hasImageContent(): Boolean = mode == NoteMode.IMAGE || resolvedAttachments().any { it.type == NoteAttachmentType.IMAGE }
}

data class FolderItem(
  val name: String,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val sortOrder: Int = 0,
)

object WordCounter {
  fun countWords(text: CharSequence): Int {
    var count = 0
    var inWord = false
    for (i in 0 until text.length) {
      val c = text[i]
      if (c.isWhitespace()) {
        inWord = false
      } else if (!inWord) {
        inWord = true
        count++
      }
    }
    return count
  }

  fun countChecklistWords(items: List<ChecklistItem>): Int {
    var total = 0
    for (item in items) {
      total += countWords(item.text)
    }
    return total
  }

  fun enforceMaxWords(text: String, maxWords: Int = MAX_NOTE_WORDS): String {
    var count = 0
    var inWord = false
    for (i in text.indices) {
      val c = text[i]
      if (c.isWhitespace()) {
        inWord = false
      } else if (!inWord) {
        inWord = true
        count++
        if (count > maxWords) {
          return text.substring(0, i).trimEnd()
        }
      }
    }
    return text
  }
}
