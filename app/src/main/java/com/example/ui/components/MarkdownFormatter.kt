package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBentoColors

enum class MarkdownAction(val label: String) {
  BOLD("Bold"),
  ITALIC("Italic"),
  HEADING("Heading"),
  BULLET("Bullet"),
  TASK("Task"),
  CODE("Code"),
  QUOTE("Quote"),
}

object MarkdownFormatter {

  private val knownLinePrefixes = listOf(
    "- [x] ",
    "- [X] ",
    "- [ ] ",
    "### ",
    "## ",
    "# ",
    "- ",
    "* ",
    "> ",
  )

  fun applyAction(value: TextFieldValue, action: MarkdownAction): TextFieldValue {
    val text = value.text
    val selStart = value.selection.min.coerceIn(0, text.length)
    val selEnd = value.selection.max.coerceIn(0, text.length)

    return when (action) {
      MarkdownAction.BOLD -> wrapOrToggleInline(text, selStart, selEnd, "**")
      MarkdownAction.ITALIC -> wrapOrToggleInline(text, selStart, selEnd, "*")
      MarkdownAction.CODE -> wrapOrToggleInline(text, selStart, selEnd, "`")
      MarkdownAction.HEADING -> toggleLinePrefix(text, selStart, selEnd, "# ")
      MarkdownAction.BULLET -> toggleLinePrefix(text, selStart, selEnd, "- ")
      MarkdownAction.TASK -> toggleLinePrefix(text, selStart, selEnd, "- [ ] ")
      MarkdownAction.QUOTE -> toggleLinePrefix(text, selStart, selEnd, "> ")
    }
  }

  private fun isWrappedWithMarker(text: String, start: Int, end: Int, marker: String): Boolean {
    if (start < marker.length || end + marker.length > text.length) return false
    val before = text.substring(start - marker.length, start)
    val after = text.substring(end, end + marker.length)
    if (before != marker || after != marker) return false
    // Avoid confusing single '*' italic with '**' bold
    if (marker == "*") {
      val extraBefore = start - 2 >= 0 && text[start - 2] == '*'
      val extraAfter = end + 1 < text.length && text[end + 1] == '*'
      if (extraBefore && extraAfter) return false
    }
    return true
  }

  private fun wrapOrToggleInline(
    text: String,
    start: Int,
    end: Int,
    marker: String,
  ): TextFieldValue {
    // 1. Empty selection (cursor only)
    if (start == end) {
      // If user tapped twice on an empty marker pair (e.g., **|**), remove the empty pair
      if (isWrappedWithMarker(text, start, end, marker)) {
        val updated = text.removeRange(start - marker.length, end + marker.length)
        return TextFieldValue(updated, TextRange(start - marker.length))
      }

      // If cursor is on or touching a word (not whitespace), wrap/toggle that word
      val hasWordLeft = start > 0 && !text[start - 1].isWhitespace()
      val hasWordRight = start < text.length && !text[start].isWhitespace()
      if (hasWordLeft || hasWordRight) {
        var wordStart = start
        while (wordStart > 0 && !text[wordStart - 1].isWhitespace()) wordStart--
        var wordEnd = start
        while (wordEnd < text.length && !text[wordEnd].isWhitespace()) wordEnd++

        val word = text.substring(wordStart, wordEnd)
        if (word.length > marker.length * 2 && word.startsWith(marker) && word.endsWith(marker) &&
          !(marker == "*" && word.startsWith("**") && word.endsWith("**"))
        ) {
          val inner = word.substring(marker.length, word.length - marker.length)
          val updated = text.replaceRange(wordStart, wordEnd, inner)
          return TextFieldValue(updated, TextRange(wordStart + inner.length))
        }

        val wrapped = "$marker$word$marker"
        val updated = text.replaceRange(wordStart, wordEnd, wrapped)
        return TextFieldValue(updated, TextRange(wordStart + wrapped.length))
      }

      // Otherwise insert marker pair with cursor inside
      val updated = text.replaceRange(start, end, "$marker$marker")
      return TextFieldValue(updated, TextRange(start + marker.length))
    }

    // 2. Selected text: unwrap if already wrapped either inside selection or just outside selection
    val selected = text.substring(start, end)
    val selectedSelfWrapped = selected.length >= marker.length * 2 &&
      selected.startsWith(marker) &&
      selected.endsWith(marker) &&
      !(marker == "*" && selected.startsWith("**") && selected.endsWith("**"))

    if (selectedSelfWrapped) {
      val inner = selected.substring(marker.length, selected.length - marker.length)
      val updated = text.replaceRange(start, end, inner)
      return TextFieldValue(updated, TextRange(start, start + inner.length))
    }

    if (isWrappedWithMarker(text, start, end, marker)) {
      val updated = text.removeRange(end, end + marker.length)
        .removeRange(start - marker.length, start)
      val newStart = start - marker.length
      return TextFieldValue(updated, TextRange(newStart, newStart + selected.length))
    }

    // 3. Wrap selected text
    val replacement = "$marker$selected$marker"
    val updated = text.replaceRange(start, end, replacement)
    return TextFieldValue(
      text = updated,
      selection = TextRange(start + marker.length, end + marker.length)
    )
  }

  private fun findLineStart(text: String, pos: Int): Int {
    if (pos <= 0 || text.isEmpty()) return 0
    val searchFrom = (pos - 1).coerceIn(0, text.length - 1)
    val nl = text.lastIndexOf('\n', startIndex = searchFrom)
    return if (nl < 0) 0 else nl + 1
  }

  private fun toggleLinePrefix(
    text: String,
    selStart: Int,
    selEnd: Int,
    prefix: String,
  ): TextFieldValue {
    val firstLineStart = findLineStart(text, selStart)
    val effectiveEnd = if (selEnd > selStart && selEnd > 0 && text[selEnd - 1] == '\n') {
      selEnd - 1
    } else {
      selEnd
    }
    val lastLineEnd = text.indexOf('\n', startIndex = effectiveEnd.coerceAtMost(text.length)).let {
      if (it < 0) text.length else it
    }

    val block = text.substring(firstLineStart, lastLineEnd)
    val lines = block.split('\n')

    // Single line or multi-line: toggle off if ALL lines already start with target prefix
    val allHavePrefix = lines.all { line -> line.startsWith(prefix) }
    var firstLineDelta = 0
    var totalDelta = 0

    val transformedLines = lines.mapIndexed { idx, line ->
      val updatedLine = if (allHavePrefix) {
        line.removePrefix(prefix)
      } else {
        val existingOther = knownLinePrefixes.firstOrNull { line.startsWith(it) }
        if (existingOther != null) {
          prefix + line.removePrefix(existingOther)
        } else {
          prefix + line
        }
      }
      val delta = updatedLine.length - line.length
      if (idx == 0) firstLineDelta = delta
      totalDelta += delta
      updatedLine
    }

    val updatedBlock = transformedLines.joinToString("\n")
    val updatedText = text.substring(0, firstLineStart) + updatedBlock + text.substring(lastLineEnd)

    val newStart = if (selStart == selEnd) {
      (selStart + firstLineDelta).coerceIn(firstLineStart, updatedText.length)
    } else {
      (selStart + firstLineDelta).coerceIn(firstLineStart, updatedText.length)
    }
    val newEnd = if (selStart == selEnd) {
      newStart
    } else {
      (selEnd + totalDelta).coerceIn(newStart, updatedText.length)
    }

    return TextFieldValue(
      text = updatedText,
      selection = TextRange(newStart, newEnd)
    )
  }

  fun findMatchOffsets(renderedText: String, findQuery: String): List<Int> {
    if (findQuery.isBlank() || renderedText.isEmpty()) return emptyList()
    val offsets = mutableListOf<Int>()
    val step = findQuery.length.coerceAtLeast(1)
    var idx = renderedText.indexOf(findQuery, ignoreCase = true)
    while (idx >= 0) {
      offsets.add(idx)
      idx = renderedText.indexOf(findQuery, startIndex = idx + step, ignoreCase = true)
    }
    return offsets
  }

  /**
   * Strips Markdown tokens (`**`, `*`, `` ` ``, `# `, `- `, `> `) for clean full-text search & snippets.
   * Bounded efficiently for large notes.
   */
  fun toPlainText(rawText: String): String {
    if (rawText.isEmpty()) return ""
    val rich = RichTextEngine.fromMarkdown(rawText)
    return rich.text
      .replace(RichTextEngine.BULLET_PREFIX, "")
      .replace(RichTextEngine.QUOTE_PREFIX, "")
  }

  /**
   * Strips inline Markdown tokens (`**`, `*`, `` ` ``, `# `) while keeping clean visual bullets (`• `)
   * and quote bars (`▎ `) for Home note card previews.
   */
  fun toCardPreviewText(rawText: String, maxChars: Int = 600): String {
    if (rawText.isEmpty()) return ""
    val slice = if (rawText.length > maxChars * 2) rawText.substring(0, maxChars * 2) else rawText
    return RichTextEngine.fromMarkdown(slice).text
  }

  fun renderMarkdownPreview(
    rawText: String,
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color,
    codeBgColor: Color,
    findQuery: String = "",
    activeMatchOffset: Int = -1,
  ): AnnotatedString {
    if (rawText.isEmpty()) return AnnotatedString("")

    return buildAnnotatedString {
      val lines = rawText.split('\n')
      var inCodeBlock = false

      lines.forEachIndexed { lineIdx, rawLine ->
        val trimmed = rawLine.trim()
        if (trimmed.startsWith("```")) {
          inCodeBlock = !inCodeBlock
          if (lineIdx < lines.lastIndex) append('\n')
          return@forEachIndexed
        }

        if (inCodeBlock) {
          pushStyle(
            SpanStyle(
              fontFamily = FontFamily.Monospace,
              background = codeBgColor,
              color = accentColor,
              fontSize = 13.sp
            )
          )
          append(rawLine)
          pop()
        } else {
          var remaining = rawLine
          var consumedPrefix = false
          var quoteActive = false
          when {
            trimmed == "---" || trimmed == "***" -> {
              pushStyle(SpanStyle(color = secondaryColor.copy(alpha = 0.45f)))
              append("────────────────────")
              pop()
              consumedPrefix = true
              remaining = ""
            }
            rawLine.startsWith("> ") -> {
              pushStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold))
              append("▎ ")
              pop()
              quoteActive = true
              remaining = rawLine.substring(2)
            }
            rawLine.startsWith("- [x] ", ignoreCase = true) -> {
              val content = rawLine.substring(6)
              pushStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold))
              append("☑ ")
              pop()
              pushStyle(SpanStyle(color = secondaryColor, textDecoration = TextDecoration.LineThrough))
              appendInlineMarkdown(content, secondaryColor, accentColor, codeBgColor)
              pop()
              consumedPrefix = true
              remaining = ""
            }
            rawLine.startsWith("- [ ] ") -> {
              val content = rawLine.substring(6)
              pushStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold))
              append("☐ ")
              pop()
              appendInlineMarkdown(content, primaryColor, accentColor, codeBgColor)
              consumedPrefix = true
              remaining = ""
            }
            rawLine.startsWith("- ") || rawLine.startsWith("* ") -> {
              pushStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold))
              append("• ")
              pop()
              remaining = rawLine.substring(2)
            }
          }

          if (!consumedPrefix) {
            val baseCol = if (quoteActive) secondaryColor else primaryColor
            when {
              remaining.startsWith("### ") -> {
                val content = remaining.removePrefix("### ")
                pushStyle(SpanStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = baseCol))
                appendInlineMarkdown(content, baseCol, accentColor, codeBgColor)
                pop()
              }
              remaining.startsWith("## ") -> {
                val content = remaining.removePrefix("## ")
                pushStyle(SpanStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = baseCol))
                appendInlineMarkdown(content, baseCol, accentColor, codeBgColor)
                pop()
              }
              remaining.startsWith("# ") -> {
                val content = remaining.removePrefix("# ")
                pushStyle(SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = baseCol))
                appendInlineMarkdown(content, baseCol, accentColor, codeBgColor)
                pop()
              }
              else -> {
                if (quoteActive) {
                  pushStyle(SpanStyle(color = secondaryColor, fontStyle = FontStyle.Italic))
                  appendInlineMarkdown(remaining, secondaryColor, accentColor, codeBgColor)
                  pop()
                } else {
                  appendInlineMarkdown(remaining, primaryColor, accentColor, codeBgColor)
                }
              }
            }
          }
        }
        if (lineIdx < lines.lastIndex) {
          append('\n')
        }
      }

      if (findQuery.isNotBlank()) {
        val rendered = toString()
        val scanStart = if (rendered.length > 40_000 && activeMatchOffset > 8_000) {
          (activeMatchOffset - 12_000).coerceAtLeast(0)
        } else {
          0
        }
        var idx = rendered.indexOf(findQuery, startIndex = scanStart, ignoreCase = true)
        var count = 0
        var activeStyled = false
        while (idx >= 0 && count < 200) {
          val isCurrent = activeMatchOffset >= 0 && idx == activeMatchOffset
          if (isCurrent) activeStyled = true
          addStyle(
            style = SpanStyle(
              background = accentColor.copy(alpha = if (isCurrent) 0.65f else 0.25f),
              color = if (isCurrent) Color.White else primaryColor,
              fontWeight = FontWeight.Bold
            ),
            start = idx,
            end = (idx + findQuery.length).coerceAtMost(rendered.length)
          )
          count++
          idx = rendered.indexOf(findQuery, startIndex = idx + findQuery.length.coerceAtLeast(1), ignoreCase = true)
        }
        if (!activeStyled && activeMatchOffset in 0 until rendered.length) {
          addStyle(
            style = SpanStyle(
              background = accentColor.copy(alpha = 0.65f),
              color = Color.White,
              fontWeight = FontWeight.Bold
            ),
            start = activeMatchOffset,
            end = (activeMatchOffset + findQuery.length).coerceAtMost(rendered.length)
          )
        }
      }
    }
  }

  private fun AnnotatedString.Builder.appendInlineMarkdown(
    text: String,
    baseColor: Color,
    accentColor: Color,
    codeBgColor: Color,
  ) {
    var i = 0
    while (i < text.length) {
      val ch = text[i]
      when {
        ch == '\\' && i + 1 < text.length && text[i + 1] in charArrayOf('\\', '*', '`', '_', '#', '-', '>') -> {
          append(text[i + 1])
          i += 2
        }
        text.startsWith("***", i) -> {
          val end = findClosingSequence(text, "***", i + 3)
          if (end > i + 3) {
            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, color = baseColor))
            appendInlineMarkdown(text.substring(i + 3, end), baseColor, accentColor, codeBgColor)
            pop()
            i = end + 3
          } else {
            append("***")
            i += 3
          }
        }
        text.startsWith("**", i) -> {
          val end = findClosingSequence(text, "**", i + 2)
          if (end > i + 2) {
            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor))
            appendInlineMarkdown(text.substring(i + 2, end), baseColor, accentColor, codeBgColor)
            pop()
            i = end + 2
          } else {
            append("**")
            i += 2
          }
        }
        text.startsWith("~~", i) -> {
          val end = findClosingSequence(text, "~~", i + 2)
          if (end > i + 2) {
            pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = baseColor.copy(alpha = 0.7f)))
            appendInlineMarkdown(text.substring(i + 2, end), baseColor, accentColor, codeBgColor)
            pop()
            i = end + 2
          } else {
            append("~~")
            i += 2
          }
        }
        ch == '*' -> {
          val end = findClosingSingleAsterisk(text, i + 1)
          if (end > i + 1) {
            pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = baseColor))
            appendInlineMarkdown(text.substring(i + 1, end), baseColor, accentColor, codeBgColor)
            pop()
            i = end + 1
          } else {
            append('*')
            i++
          }
        }
        ch == '_' && (i == 0 || !text[i - 1].isLetterOrDigit()) -> {
          val end = findClosingUnderscore(text, i + 1)
          if (end > i + 1) {
            pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = baseColor))
            appendInlineMarkdown(text.substring(i + 1, end), baseColor, accentColor, codeBgColor)
            pop()
            i = end + 1
          } else {
            append('_')
            i++
          }
        }
        ch == '`' -> {
          val end = findClosingBacktick(text, i + 1)
          if (end > i + 1) {
            pushStyle(
              SpanStyle(
                fontFamily = FontFamily.Monospace,
                background = codeBgColor,
                color = accentColor,
                fontWeight = FontWeight.Medium
              )
            )
            append(' ')
            var k = i + 1
            while (k < end) {
              if (text[k] == '\\' && k + 1 < end && (text[k + 1] == '`' || text[k + 1] == '\\')) {
                append(text[k + 1])
                k += 2
              } else {
                append(text[k])
                k++
              }
            }
            append(' ')
            pop()
            i = end + 1
          } else {
            append('`')
            i++
          }
        }
        else -> {
          append(ch)
          i++
        }
      }
    }
  }

  private fun isEscapedAt(text: String, index: Int): Boolean {
    var bs = 0
    var p = index - 1
    while (p >= 0 && text[p] == '\\') {
      bs++
      p--
    }
    return bs % 2 == 1
  }

  private fun findClosingSequence(text: String, marker: String, startFrom: Int): Int {
    var idx = startFrom
    while (idx < text.length) {
      val found = text.indexOf(marker, idx)
      if (found < 0) return -1
      if (!isEscapedAt(text, found)) return found
      idx = found + 1
    }
    return -1
  }

  private fun findClosingBacktick(text: String, startFrom: Int): Int {
    var idx = startFrom
    while (idx < text.length) {
      if (text[idx] == '`' && !isEscapedAt(text, idx)) return idx
      idx++
    }
    return -1
  }

  private fun findClosingUnderscore(text: String, startFrom: Int): Int {
    var idx = startFrom
    while (idx < text.length) {
      if (text[idx] == '_' && !isEscapedAt(text, idx)) {
        val nextOk = idx + 1 >= text.length || !text[idx + 1].isLetterOrDigit()
        if (nextOk) return idx
      }
      idx++
    }
    return -1
  }

  private fun findClosingSingleAsterisk(text: String, startFrom: Int): Int {
    var idx = startFrom
    while (idx < text.length) {
      if (text[idx] == '*' && !isEscapedAt(text, idx)) {
        val isDouble = idx + 1 < text.length && text[idx + 1] == '*'
        val prevStar = idx > 0 && text[idx - 1] == '*'
        if (!isDouble && !prevStar) return idx
      }
      idx++
    }
    return -1
  }
}

@Composable
fun MarkdownToolbar(
  isPreviewMode: Boolean,
  readOnly: Boolean,
  onTogglePreview: () -> Unit,
  onAction: (MarkdownAction) -> Unit,
  activeActions: Set<MarkdownAction> = emptySet(),
  onAddChecklistItem: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val colors = LocalBentoColors.current
  val haptics = LocalHapticFeedback.current
  val editorCrimson = Color(0xFFE13227)
  val panelBg = if (colors.isDark) Color(0xFF1A1A1C) else Color(0xFFF3F3F6)
  val panelBorder = if (colors.isDark) Color(0xFF2A2A2D) else Color(0xFFE2E2E8)
  val chipBg = if (colors.isDark) Color(0xFF222225) else Color(0xFFE9E9EE)
  val previewIdleBg = if (colors.isDark) Color(0xFF252528) else Color(0xFFE4E4EA)

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = panelBg,
    border = BorderStroke(1.dp, panelBorder),
    modifier = modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 6.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Surface(
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onTogglePreview()
        },
        shape = RoundedCornerShape(12.dp),
        color = if (isPreviewMode) editorCrimson else previewIdleBg,
        modifier = Modifier
          .defaultMinSize(minHeight = 32.dp)
          .testTag("markdown_preview_toggle")
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Icon(
            imageVector = if (isPreviewMode) Icons.Filled.Edit else Icons.Filled.Visibility,
            contentDescription = if (isPreviewMode) "Edit Markdown" else "Preview Markdown",
            tint = if (isPreviewMode) Color.White else colors.textPrimary,
            modifier = Modifier.size(14.dp)
          )
          Text(
            text = if (isPreviewMode) "Edit" else "Preview",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (isPreviewMode) Color.White else colors.textPrimary
          )
        }
      }

      if (!readOnly) {
        val fmtButtons = listOf(
          Triple(MarkdownAction.BOLD, Icons.Filled.FormatBold, "Bold"),
          Triple(MarkdownAction.ITALIC, Icons.Filled.FormatItalic, "Italic"),
          Triple(MarkdownAction.HEADING, Icons.Filled.Title, "Heading"),
          Triple(MarkdownAction.BULLET, Icons.Filled.FormatListBulleted, "Bullet"),
          Triple(MarkdownAction.TASK, Icons.Filled.CheckBox, "Checklist"),
          Triple(MarkdownAction.CODE, Icons.Filled.Code, "Code"),
          Triple(MarkdownAction.QUOTE, Icons.Filled.FormatQuote, "Quote"),
        )
        fmtButtons.forEach { (action, icon, desc) ->
          val tag = if (action == MarkdownAction.TASK && onAddChecklistItem != null) {
            "md_checklist"
          } else {
            "md_${action.name.lowercase()}"
          }
          MarkdownToolChip(
            icon = icon,
            contentDescription = desc,
            active = action in activeActions,
            activeBg = editorCrimson,
            chipBg = chipBg,
            textLabel = when (action) {
              MarkdownAction.BOLD -> "B"
              MarkdownAction.ITALIC -> "I"
              MarkdownAction.HEADING -> "T"
              else -> null
            },
            isItalicLabel = action == MarkdownAction.ITALIC,
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              if (action == MarkdownAction.TASK && onAddChecklistItem != null) {
                onAddChecklistItem()
              } else {
                onAction(action)
              }
            },
            tag = tag
          )
        }
      } else {
        Box(modifier = Modifier.padding(horizontal = 6.dp)) {
          Text(
            text = "Read-only",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            color = colors.textSecondary
          )
        }
      }
    }
  }
}

@Composable
private fun MarkdownToolChip(
  icon: ImageVector,
  contentDescription: String,
  active: Boolean,
  activeBg: Color,
  chipBg: Color,
  textLabel: String?,
  isItalicLabel: Boolean,
  onClick: () -> Unit,
  tag: String,
) {
  val colors = LocalBentoColors.current
  val contentTint = if (active) Color.White else colors.textPrimary
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = if (active) activeBg else chipBg,
    modifier = Modifier
      .size(32.dp)
      .testTag(tag)
  ) {
    Box(contentAlignment = Alignment.Center) {
      if (textLabel != null) {
        Text(
          text = textLabel,
          fontSize = 13.sp,
          fontWeight = if (isItalicLabel) FontWeight.Medium else FontWeight.Bold,
          fontStyle = if (isItalicLabel) FontStyle.Italic else FontStyle.Normal,
          fontFamily = if (isItalicLabel) FontFamily.Serif else FontFamily.Default,
          color = contentTint
        )
      } else {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = contentTint,
          modifier = Modifier.size(15.dp)
        )
      }
    }
  }
}
