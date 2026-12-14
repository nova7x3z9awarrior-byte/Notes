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

  fun applyAction(value: TextFieldValue, action: MarkdownAction): TextFieldValue {
    val text = value.text
    val selStart = value.selection.min.coerceIn(0, text.length)
    val selEnd = value.selection.max.coerceIn(0, text.length)

    return when (action) {
      MarkdownAction.BOLD -> wrapSelection(text, selStart, selEnd, "**", "**")
      MarkdownAction.ITALIC -> wrapSelection(text, selStart, selEnd, "*", "*")
      MarkdownAction.CODE -> wrapSelection(text, selStart, selEnd, "`", "`")
      MarkdownAction.HEADING -> prefixCurrentLine(text, selStart, "# ")
      MarkdownAction.BULLET -> prefixCurrentLine(text, selStart, "- ")
      MarkdownAction.TASK -> prefixCurrentLine(text, selStart, "- [ ] ")
      MarkdownAction.QUOTE -> prefixCurrentLine(text, selStart, "> ")
    }
  }

  private fun wrapSelection(
    text: String,
    start: Int,
    end: Int,
    prefix: String,
    suffix: String,
  ): TextFieldValue {
    val selected = text.substring(start, end)
    val replacement = "$prefix$selected$suffix"
    val updated = text.replaceRange(start, end, replacement)
    val newSelection = if (selected.isEmpty()) {
      TextRange(start + prefix.length)
    } else {
      TextRange(start + prefix.length, end + prefix.length)
    }
    return TextFieldValue(text = updated, selection = newSelection)
  }

  private fun prefixCurrentLine(text: String, cursor: Int, prefix: String): TextFieldValue {
    val lineStart = if (cursor <= 0) {
      0
    } else {
      text.lastIndexOf('\n', startIndex = (cursor - 1).coerceAtMost(text.length - 1).coerceAtLeast(0))
        .let { if (it < 0) 0 else it + 1 }
    }
    val existingLine = text.substring(lineStart, (lineStart + prefix.length).coerceAtMost(text.length))
    return if (existingLine == prefix) {
      val updated = text.removeRange(lineStart, lineStart + prefix.length)
      val nextCursor = (cursor - prefix.length).coerceAtLeast(lineStart)
      TextFieldValue(text = updated, selection = TextRange(nextCursor))
    } else {
      val updated = text.substring(0, lineStart) + prefix + text.substring(lineStart)
      TextFieldValue(text = updated, selection = TextRange(cursor + prefix.length))
    }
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
    // Guard against huge notes stalling preview rendering
    val capped = if (rawText.length > 80_000) rawText.substring(0, 80_000) + "\n\n…" else rawText

    return buildAnnotatedString {
      val lines = capped.split('\n')
      lines.forEachIndexed { lineIdx, rawLine ->
        val lineStartInResult = length
        when {
          rawLine.startsWith("### ") -> {
            val content = rawLine.removePrefix("### ")
            pushStyle(SpanStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = primaryColor))
            appendInlineMarkdown(content, primaryColor, accentColor, codeBgColor)
            pop()
          }
          rawLine.startsWith("## ") -> {
            val content = rawLine.removePrefix("## ")
            pushStyle(SpanStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = primaryColor))
            appendInlineMarkdown(content, primaryColor, accentColor, codeBgColor)
            pop()
          }
          rawLine.startsWith("# ") -> {
            val content = rawLine.removePrefix("# ")
            pushStyle(SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = primaryColor))
            appendInlineMarkdown(content, primaryColor, accentColor, codeBgColor)
            pop()
          }
          rawLine.startsWith("> ") -> {
            val content = rawLine.removePrefix("> ")
            pushStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold))
            append("▎ ")
            pop()
            pushStyle(SpanStyle(color = secondaryColor, fontStyle = FontStyle.Italic))
            appendInlineMarkdown(content, secondaryColor, accentColor, codeBgColor)
            pop()
          }
          rawLine.startsWith("- [x] ", ignoreCase = true) -> {
            val content = rawLine.substring(6)
            pushStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold))
            append("☑ ")
            pop()
            pushStyle(SpanStyle(color = secondaryColor, textDecoration = TextDecoration.LineThrough))
            appendInlineMarkdown(content, secondaryColor, accentColor, codeBgColor)
            pop()
          }
          rawLine.startsWith("- [ ] ") -> {
            val content = rawLine.substring(6)
            pushStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold))
            append("☐ ")
            pop()
            appendInlineMarkdown(content, primaryColor, accentColor, codeBgColor)
          }
          rawLine.startsWith("- ") || rawLine.startsWith("* ") -> {
            val content = rawLine.substring(2)
            pushStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold))
            append("• ")
            pop()
            appendInlineMarkdown(content, primaryColor, accentColor, codeBgColor)
          }
          else -> {
            appendInlineMarkdown(rawLine, primaryColor, accentColor, codeBgColor)
          }
        }
        if (lineIdx < lines.lastIndex) {
          append('\n')
        }
        if (lineStartInResult < 0) Unit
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
      when {
        text.startsWith("**", i) -> {
          val end = text.indexOf("**", i + 2)
          if (end > i + 2) {
            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor))
            append(text.substring(i + 2, end))
            pop()
            i = end + 2
          } else {
            append("**")
            i += 2
          }
        }
        text.startsWith("~~", i) -> {
          val end = text.indexOf("~~", i + 2)
          if (end > i + 2) {
            pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = baseColor.copy(alpha = 0.7f)))
            append(text.substring(i + 2, end))
            pop()
            i = end + 2
          } else {
            append("~~")
            i += 2
          }
        }
        text[i] == '*' -> {
          val end = text.indexOf('*', i + 1)
          if (end > i + 1) {
            pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = baseColor))
            append(text.substring(i + 1, end))
            pop()
            i = end + 1
          } else {
            append('*')
            i++
          }
        }
        text[i] == '`' -> {
          val end = text.indexOf('`', i + 1)
          if (end > i + 1) {
            pushStyle(
              SpanStyle(
                fontFamily = FontFamily.Monospace,
                background = codeBgColor,
                color = accentColor,
                fontWeight = FontWeight.Medium
              )
            )
            append(" ${text.substring(i + 1, end)} ")
            pop()
            i = end + 1
          } else {
            append('`')
            i++
          }
        }
        else -> {
          append(text[i])
          i++
        }
      }
    }
  }
}

@Composable
fun MarkdownToolbar(
  isPreviewMode: Boolean,
  readOnly: Boolean,
  onTogglePreview: () -> Unit,
  onAction: (MarkdownAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalBentoColors.current
  val haptics = LocalHapticFeedback.current

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = colors.cardSurface,
    border = BorderStroke(1.dp, colors.borderSubtle),
    modifier = modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Surface(
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onTogglePreview()
        },
        shape = CircleShape,
        color = if (isPreviewMode) colors.accent else colors.subtleFill,
        modifier = Modifier
          .defaultMinSize(minHeight = 34.dp)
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
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isPreviewMode) Color.White else colors.textPrimary
          )
        }
      }

      if (!readOnly && !isPreviewMode) {
        val buttons = listOf(
          Triple(MarkdownAction.BOLD, Icons.Filled.FormatBold, "Bold"),
          Triple(MarkdownAction.ITALIC, Icons.Filled.FormatItalic, "Italic"),
          Triple(MarkdownAction.HEADING, Icons.Filled.Title, "Heading"),
          Triple(MarkdownAction.BULLET, Icons.Filled.FormatListBulleted, "Bullet"),
          Triple(MarkdownAction.TASK, Icons.Filled.CheckBox, "Task"),
          Triple(MarkdownAction.CODE, Icons.Filled.Code, "Code"),
          Triple(MarkdownAction.QUOTE, Icons.Filled.FormatQuote, "Quote"),
        )
        buttons.forEach { (action, icon, desc) ->
          MarkdownToolChip(
            icon = icon,
            contentDescription = desc,
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onAction(action)
            },
            tag = "md_${action.name.lowercase()}"
          )
        }
      } else {
        Box(modifier = Modifier.padding(horizontal = 6.dp)) {
          Text(
            text = if (isPreviewMode) "Markdown preview active" else "Read-only",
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
  onClick: () -> Unit,
  tag: String,
) {
  val colors = LocalBentoColors.current
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = colors.subtleFill,
    modifier = Modifier
      .size(34.dp)
      .testTag(tag)
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = colors.textPrimary,
        modifier = Modifier.size(16.dp)
      )
    }
  }
}
