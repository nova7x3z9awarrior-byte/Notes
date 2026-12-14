package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.sp

enum class RichInlineStyle {
  BOLD,
  ITALIC,
  CODE,
}

data class RichInlineSpan(
  val start: Int,
  val end: Int,
  val style: RichInlineStyle,
)

data class RichTextDocument(
  val text: String,
  val inlineSpans: List<RichInlineSpan> = emptyList(),
  val headingLevels: Map<Int, Int> = emptyMap(),
)

data class RichEditResult(
  val value: TextFieldValue,
  val document: RichTextDocument,
  val activeTypingStyles: Set<RichInlineStyle>,
)

object RichTextEngine {

  const val BULLET_PREFIX = "• "
  const val QUOTE_PREFIX = "▎ "

  fun fromMarkdown(rawMarkdown: String): RichTextDocument {
    if (rawMarkdown.isEmpty()) return RichTextDocument("")

    val rawLines = rawMarkdown.split('\n')
    val outText = StringBuilder(rawMarkdown.length)
    val spans = mutableListOf<RichInlineSpan>()
    val headings = mutableMapOf<Int, Int>()

    rawLines.forEachIndexed { lineIdx, rawLine ->
      val lineStart = outText.length
      var contentToParse = rawLine
      when {
        rawLine.startsWith("> ") -> {
          outText.append(QUOTE_PREFIX)
          contentToParse = rawLine.substring(2)
        }
        (rawLine.startsWith("- ") || rawLine.startsWith("* ")) &&
          !rawLine.startsWith("- [ ] ") &&
          !rawLine.startsWith("- [x] ", ignoreCase = true) -> {
          outText.append(BULLET_PREFIX)
          contentToParse = rawLine.substring(2)
        }
      }

      when {
        contentToParse.startsWith("### ") -> {
          headings[lineIdx] = 3
          contentToParse = contentToParse.substring(4)
        }
        contentToParse.startsWith("## ") -> {
          headings[lineIdx] = 2
          contentToParse = contentToParse.substring(3)
        }
        contentToParse.startsWith("# ") -> {
          headings[lineIdx] = 1
          contentToParse = contentToParse.substring(2)
        }
      }

      parseInlineMarkdownInto(
        source = contentToParse,
        baseOffset = outText.length,
        outText = outText,
        outSpans = spans
      )

      if (lineIdx < rawLines.lastIndex) {
        outText.append('\n')
      }
      if (lineStart < 0) Unit
    }

    return RichTextDocument(
      text = outText.toString(),
      inlineSpans = normalizeSpans(spans, outText.length),
      headingLevels = headings
    )
  }

  private fun parseInlineMarkdownInto(
    source: String,
    baseOffset: Int,
    outText: StringBuilder,
    outSpans: MutableList<RichInlineSpan>,
  ) {
    var i = 0
    while (i < source.length) {
      val ch = source[i]
      when {
        ch == '\\' && i + 1 < source.length && source[i + 1] in charArrayOf('\\', '*', '`', '_', '#', '-', '>') -> {
          outText.append(source[i + 1])
          i += 2
        }
        source.startsWith("***", i) -> {
          val end = findClosingSequence(source, "***", i + 3)
          if (end > i + 3) {
            val inner = source.substring(i + 3, end)
            val startPos = outText.length
            parseInlineMarkdownInto(inner, baseOffset, outText, outSpans)
            val endPos = outText.length
            if (endPos > startPos) {
              outSpans += RichInlineSpan(startPos, endPos, RichInlineStyle.BOLD)
              outSpans += RichInlineSpan(startPos, endPos, RichInlineStyle.ITALIC)
            }
            i = end + 3
          } else {
            outText.append("***")
            i += 3
          }
        }
        source.startsWith("**", i) -> {
          val end = findClosingSequence(source, "**", i + 2)
          if (end > i + 2) {
            val inner = source.substring(i + 2, end)
            val startPos = outText.length
            parseInlineMarkdownInto(inner, baseOffset, outText, outSpans)
            val endPos = outText.length
            if (endPos > startPos) {
              outSpans += RichInlineSpan(startPos, endPos, RichInlineStyle.BOLD)
            }
            i = end + 2
          } else {
            outText.append("**")
            i += 2
          }
        }
        ch == '*' -> {
          val end = findClosingSingleAsterisk(source, i + 1)
          if (end > i + 1) {
            val inner = source.substring(i + 1, end)
            val startPos = outText.length
            parseInlineMarkdownInto(inner, baseOffset, outText, outSpans)
            val endPos = outText.length
            if (endPos > startPos) {
              outSpans += RichInlineSpan(startPos, endPos, RichInlineStyle.ITALIC)
            }
            i = end + 1
          } else {
            outText.append('*')
            i++
          }
        }
        ch == '_' && (i == 0 || !source[i - 1].isLetterOrDigit()) -> {
          val end = findClosingUnderscore(source, i + 1)
          if (end > i + 1) {
            val inner = source.substring(i + 1, end)
            val startPos = outText.length
            parseInlineMarkdownInto(inner, baseOffset, outText, outSpans)
            val endPos = outText.length
            if (endPos > startPos) {
              outSpans += RichInlineSpan(startPos, endPos, RichInlineStyle.ITALIC)
            }
            i = end + 1
          } else {
            outText.append('_')
            i++
          }
        }
        ch == '`' -> {
          val end = findClosingBacktick(source, i + 1)
          if (end > i + 1) {
            val inner = source.substring(i + 1, end)
            val startPos = outText.length
            appendUnescapedCode(inner, outText)
            val endPos = outText.length
            if (endPos > startPos) {
              outSpans += RichInlineSpan(startPos, endPos, RichInlineStyle.CODE)
            }
            i = end + 1
          } else {
            outText.append('`')
            i++
          }
        }
        else -> {
          outText.append(ch)
          i++
        }
      }
    }
  }

  private fun appendUnescapedCode(inner: String, outText: StringBuilder) {
    var i = 0
    while (i < inner.length) {
      if (inner[i] == '\\' && i + 1 < inner.length && (inner[i + 1] == '`' || inner[i + 1] == '\\')) {
        outText.append(inner[i + 1])
        i += 2
      } else {
        outText.append(inner[i])
        i++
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

  fun toMarkdown(doc: RichTextDocument): String {
    if (doc.text.isEmpty()) return ""
    val text = doc.text
    val lines = text.split('\n')
    val normalizedSpans = normalizeSpans(doc.inlineSpans, text.length)
    val sb = StringBuilder(text.length + normalizedSpans.size * 4)
    var lineStartOffset = 0

    lines.forEachIndexed { lineIdx, line ->
      val lineEndOffset = lineStartOffset + line.length
      val headingLevel = doc.headingLevels[lineIdx]

      var contentStart = lineStartOffset
      var mdPrefix = ""
      when {
        line.startsWith(BULLET_PREFIX) -> {
          mdPrefix = "- "
          contentStart = lineStartOffset + BULLET_PREFIX.length
        }
        line.startsWith(QUOTE_PREFIX) -> {
          mdPrefix = "> "
          contentStart = lineStartOffset + QUOTE_PREFIX.length
        }
      }

      if (mdPrefix.isNotEmpty()) {
        sb.append(mdPrefix)
      }
      if (headingLevel != null) {
        sb.append("#".repeat(headingLevel.coerceIn(1, 3))).append(' ')
      }

      if (contentStart < lineEndOffset) {
        val needsLinePrefixEscape = mdPrefix.isEmpty() && headingLevel == null && (
          line.startsWith("# ") ||
            line.startsWith("## ") ||
            line.startsWith("### ") ||
            line.startsWith("> ") ||
            line.startsWith("- ") ||
            line.startsWith("* ")
          )
        appendFormattedSegment(
          text = text,
          rangeStart = contentStart,
          rangeEnd = lineEndOffset,
          spans = normalizedSpans,
          out = sb,
          escapeLeadingChar = needsLinePrefixEscape
        )
      }

      if (lineIdx < lines.lastIndex) {
        sb.append('\n')
      }
      lineStartOffset = lineEndOffset + 1
    }

    return sb.toString()
  }

  private fun appendEscapedMarkdownText(
    source: CharSequence,
    start: Int,
    end: Int,
    out: StringBuilder,
    escapeLeadingPrefixChar: Boolean = false,
  ) {
    for (idx in start until end) {
      val c = source[idx]
      if (escapeLeadingPrefixChar && idx == start && c in charArrayOf('#', '>', '-')) {
        out.append('\\').append(c)
      } else if (c == '\\' || c == '*' || c == '`') {
        out.append('\\').append(c)
      } else {
        out.append(c)
      }
    }
  }

  private fun appendEscapedCodeText(source: CharSequence, out: StringBuilder) {
    for (i in 0 until source.length) {
      val c = source[i]
      if (c == '\\' || c == '`') {
        out.append('\\').append(c)
      } else {
        out.append(c)
      }
    }
  }

  private data class StyledSegmentInfo(
    val start: Int,
    val end: Int,
    val hasBold: Boolean,
    val hasItalic: Boolean,
    val hasCode: Boolean,
    val isBlank: Boolean,
  ) {
    val startsWithStar: Boolean
      get() = !isBlank && (hasBold || hasItalic)
  }

  private fun appendFormattedSegment(
    text: String,
    rangeStart: Int,
    rangeEnd: Int,
    spans: List<RichInlineSpan>,
    out: StringBuilder,
    escapeLeadingChar: Boolean = false,
  ) {
    val relevant = spans.filter { it.end > rangeStart && it.start < rangeEnd }
    if (relevant.isEmpty()) {
      appendEscapedMarkdownText(text, rangeStart, rangeEnd, out, escapeLeadingPrefixChar = escapeLeadingChar)
      return
    }

    val boundaries = sortedSetOf(rangeStart, rangeEnd)
    relevant.forEach { span ->
      boundaries.add(span.start.coerceIn(rangeStart, rangeEnd))
      boundaries.add(span.end.coerceIn(rangeStart, rangeEnd))
    }

    val points = boundaries.toList()
    val segments = mutableListOf<StyledSegmentInfo>()
    for (idx in 0 until points.lastIndex) {
      val s = points[idx]
      val e = points[idx + 1]
      if (s >= e) continue

      var hasBold = false
      var hasItalic = false
      var hasCode = false
      relevant.forEach { span ->
        if (span.start <= s && span.end >= e) {
          when (span.style) {
            RichInlineStyle.BOLD -> hasBold = true
            RichInlineStyle.ITALIC -> hasItalic = true
            RichInlineStyle.CODE -> hasCode = true
          }
        }
      }
      val isBlank = (s until e).all { text[it].isWhitespace() }
      segments += StyledSegmentInfo(s, e, hasBold, hasItalic, hasCode, isBlank)
    }

    var prevEndedWithStar = false
    segments.forEachIndexed { idx, seg ->
      val isFirstSegment = idx == 0
      if (!seg.hasBold && !seg.hasItalic && !seg.hasCode) {
        appendEscapedMarkdownText(
          source = text,
          start = seg.start,
          end = seg.end,
          out = out,
          escapeLeadingPrefixChar = escapeLeadingChar && isFirstSegment
        )
        prevEndedWithStar = false
        return@forEachIndexed
      }

      val segment = text.substring(seg.start, seg.end)
      if (seg.isBlank) {
        out.append(segment)
        prevEndedWithStar = false
        return@forEachIndexed
      }

      val leadSpaces = segment.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
      val trailEnd = segment.indexOfLast { !it.isWhitespace() } + 1
      val core = segment.substring(leadSpaces, trailEnd)
      val nextSeg = segments.getOrNull(idx + 1)
      val adjacentNextStar = trailEnd == segment.length && nextSeg != null && nextSeg.startsWithStar
      val adjacentPrevStar = leadSpaces == 0 && prevEndedWithStar

      if (leadSpaces > 0) out.append(segment, 0, leadSpaces)

      val italicMarker = if (seg.hasItalic && !seg.hasBold && !core.contains('_') && (adjacentPrevStar || adjacentNextStar)) {
        "_"
      } else if (seg.hasItalic && !seg.hasBold) {
        "*"
      } else {
        null
      }

      val outerPrefix: String
      val outerSuffix: String
      when {
        seg.hasBold && seg.hasItalic && (adjacentPrevStar || adjacentNextStar) && !core.contains('_') -> {
          outerPrefix = "**_"
          outerSuffix = "_**"
        }
        seg.hasBold && seg.hasItalic -> {
          outerPrefix = "***"
          outerSuffix = "***"
        }
        seg.hasBold -> {
          outerPrefix = "**"
          outerSuffix = "**"
        }
        italicMarker != null -> {
          outerPrefix = italicMarker
          outerSuffix = italicMarker
        }
        else -> {
          outerPrefix = ""
          outerSuffix = ""
        }
      }

      out.append(outerPrefix)
      if (seg.hasCode) {
        out.append('`')
        appendEscapedCodeText(core, out)
        out.append('`')
      } else {
        appendEscapedMarkdownText(core, 0, core.length, out)
      }
      out.append(outerSuffix)
      if (trailEnd < segment.length) {
        out.append(segment, trailEnd, segment.length)
        prevEndedWithStar = false
      } else {
        prevEndedWithStar = outerSuffix.endsWith('*')
      }
    }
  }

  fun onTextFieldChange(
    currentDoc: RichTextDocument,
    currentValue: TextFieldValue,
    incomingValue: TextFieldValue,
    activeTypingStyles: Set<RichInlineStyle>,
  ): RichEditResult {
    val oldText = currentDoc.text
    val newText = incomingValue.text

    // Selection/cursor move only
    if (oldText == newText) {
      val synced = computeActiveStylesForSelection(
        text = newText,
        selection = incomingValue.selection,
        spans = currentDoc.inlineSpans
      )
      return RichEditResult(
        value = incomingValue,
        document = currentDoc,
        activeTypingStyles = synced
      )
    }

    // Compute exact edit delta
    val minLen = minOf(oldText.length, newText.length)
    var prefix = 0
    while (prefix < minLen && oldText[prefix] == newText[prefix]) {
      prefix++
    }
    var suffix = 0
    val maxSuffix = minLen - prefix
    while (
      suffix < maxSuffix &&
      oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
    ) {
      suffix++
    }

    val deletedStart = prefix
    val deletedEnd = oldText.length - suffix
    val insertedLen = newText.length - suffix - prefix
    val delta = insertedLen - (deletedEnd - deletedStart)

    // Auto-continue or exit bullet/quote list on single Enter
    var finalText = newText
    var finalSelection = incomingValue.selection
    var adjustedDeletedStart = deletedStart
    var adjustedDeletedEnd = deletedEnd
    var adjustedInsertedLen = insertedLen
    var adjustedDelta = delta

    var autoPrefixInserted = false
    if (
      deletedStart == deletedEnd &&
      insertedLen == 1 &&
      newText[deletedStart] == '\n' &&
      incomingValue.selection.collapsed &&
      incomingValue.selection.start == deletedStart + 1
    ) {
      val lineStart = findLineStart(oldText, deletedStart)
      val currentLineBeforeCursor = oldText.substring(lineStart, deletedStart)
      val autoPrefix = when {
        currentLineBeforeCursor == BULLET_PREFIX -> BULLET_PREFIX
        currentLineBeforeCursor.startsWith(BULLET_PREFIX) -> BULLET_PREFIX
        currentLineBeforeCursor == QUOTE_PREFIX -> QUOTE_PREFIX
        else -> null
      }
      if (autoPrefix != null) {
        if (currentLineBeforeCursor == autoPrefix) {
          // Pressed Enter on empty bullet/quote -> clear the empty prefix instead of inserting blank bullet
          finalText = oldText.removeRange(lineStart, deletedStart)
          finalSelection = TextRange(lineStart)
          adjustedDeletedStart = lineStart
          adjustedDeletedEnd = deletedStart
          adjustedInsertedLen = 0
          adjustedDelta = lineStart - deletedStart
        } else {
          // Continue bullet on next line
          finalText = newText.substring(0, deletedStart + 1) + autoPrefix + newText.substring(deletedStart + 1)
          finalSelection = TextRange(deletedStart + 1 + autoPrefix.length)
          adjustedInsertedLen = 1 + autoPrefix.length
          adjustedDelta = adjustedInsertedLen
          autoPrefixInserted = true
        }
      }
    }

    val updatedSpans = shiftSpansForEdit(
      spans = currentDoc.inlineSpans,
      deletedStart = adjustedDeletedStart,
      deletedEnd = adjustedDeletedEnd,
      insertedLen = adjustedInsertedLen,
      delta = adjustedDelta,
      activeStyles = if (autoPrefixInserted) emptySet() else activeTypingStyles,
      newLength = finalText.length
    )

    val updatedHeadings = shiftHeadingsForEdit(
      oldText = oldText,
      newText = finalText,
      oldHeadings = currentDoc.headingLevels,
      deletedStart = adjustedDeletedStart,
      deletedEnd = adjustedDeletedEnd,
      insertedLen = adjustedInsertedLen
    )

    val clampedSel = TextRange(
      finalSelection.start.coerceIn(0, finalText.length),
      finalSelection.end.coerceIn(0, finalText.length)
    )

    return RichEditResult(
      value = incomingValue.copy(text = finalText, selection = clampedSel),
      document = RichTextDocument(
        text = finalText,
        inlineSpans = updatedSpans,
        headingLevels = updatedHeadings
      ),
      activeTypingStyles = when {
        autoPrefixInserted -> emptySet()
        clampedSel.collapsed -> activeTypingStyles
        else -> computeActiveStylesForSelection(finalText, clampedSel, updatedSpans)
      }
    )
  }

  private fun shiftSpansForEdit(
    spans: List<RichInlineSpan>,
    deletedStart: Int,
    deletedEnd: Int,
    insertedLen: Int,
    delta: Int,
    activeStyles: Set<RichInlineStyle>,
    newLength: Int,
  ): List<RichInlineSpan> {
    val result = mutableListOf<RichInlineSpan>()

    spans.forEach { span ->
      // Surviving portion strictly before the edited range
      if (span.start < deletedStart) {
        val beforeEnd = minOf(span.end, deletedStart)
        if (beforeEnd > span.start) {
          result += RichInlineSpan(span.start, beforeEnd, span.style)
        }
      }
      // Surviving portion strictly after the deleted range
      if (span.end > deletedEnd) {
        val afterStart = (maxOf(span.start, deletedEnd) + delta).coerceIn(0, newLength)
        val afterEnd = (span.end + delta).coerceIn(0, newLength)
        if (afterEnd > afterStart) {
          result += RichInlineSpan(afterStart, afterEnd, span.style)
        }
      }
    }

    if (insertedLen > 0 && activeStyles.isNotEmpty()) {
      val insEnd = (deletedStart + insertedLen).coerceAtMost(newLength)
      if (insEnd > deletedStart) {
        activeStyles.forEach { style ->
          result += RichInlineSpan(deletedStart, insEnd, style)
        }
      }
    }

    return normalizeSpans(result, newLength)
  }

  private fun shiftHeadingsForEdit(
    oldText: String,
    newText: String,
    oldHeadings: Map<Int, Int>,
    deletedStart: Int,
    deletedEnd: Int,
    insertedLen: Int,
  ): Map<Int, Int> {
    if (oldHeadings.isEmpty()) return emptyMap()
    val safeDelStart = deletedStart.coerceIn(0, oldText.length)
    val safeDelEnd = deletedEnd.coerceIn(safeDelStart, oldText.length)
    val safeInsEnd = (deletedStart + insertedLen).coerceIn(deletedStart.coerceAtMost(newText.length), newText.length)

    val editLineIdx = countNewlines(oldText, 0, safeDelStart)
    val deletedNewlines = countNewlines(oldText, safeDelStart, safeDelEnd)
    val insertedNewlines = countNewlines(newText, safeDelStart.coerceAtMost(newText.length), safeInsEnd)
    val lineDelta = insertedNewlines - deletedNewlines

    val editLineStartOffset = findLineStart(oldText, safeDelStart)
    val editLineTextBeforeDel = oldText.substring(editLineStartOffset, safeDelStart)
    val insertedPureNewlineAtStart =
      safeDelStart == editLineStartOffset &&
        insertedLen == 1 &&
        safeDelStart < newText.length &&
        newText[safeDelStart] == '\n'
    val mergedNextLineOntoEmptyLine =
      deletedNewlines > 0 &&
        insertedNewlines == 0 &&
        editLineTextBeforeDel.isEmpty() &&
        oldHeadings[editLineIdx] == null

    val result = mutableMapOf<Int, Int>()
    oldHeadings.forEach { (lineIdx, level) ->
      when {
        lineIdx < editLineIdx -> result[lineIdx] = level
        lineIdx == editLineIdx -> {
          if (insertedPureNewlineAtStart) {
            result[editLineIdx + insertedNewlines] = level
          } else {
            result[editLineIdx] = level
          }
        }
        mergedNextLineOntoEmptyLine && lineIdx == editLineIdx + deletedNewlines -> {
          result[editLineIdx] = level
        }
        lineIdx > editLineIdx + deletedNewlines -> {
          val shifted = lineIdx + lineDelta
          if (shifted >= 0) result[shifted] = level
        }
      }
    }
    return result
  }

  private fun countNewlines(text: String, start: Int, end: Int): Int {
    var count = 0
    for (i in start until end.coerceAtMost(text.length)) {
      if (text[i] == '\n') count++
    }
    return count
  }

  fun applyAction(
    currentDoc: RichTextDocument,
    currentValue: TextFieldValue,
    activeTypingStyles: Set<RichInlineStyle>,
    action: MarkdownAction,
  ): RichEditResult {
    return when (action) {
      MarkdownAction.BOLD -> applyInlineStyleAction(currentDoc, currentValue, activeTypingStyles, RichInlineStyle.BOLD)
      MarkdownAction.ITALIC -> applyInlineStyleAction(currentDoc, currentValue, activeTypingStyles, RichInlineStyle.ITALIC)
      MarkdownAction.CODE -> applyInlineStyleAction(currentDoc, currentValue, activeTypingStyles, RichInlineStyle.CODE)
      MarkdownAction.HEADING -> toggleHeadingAction(currentDoc, currentValue, activeTypingStyles)
      MarkdownAction.BULLET -> toggleLinePrefixAction(currentDoc, currentValue, activeTypingStyles, BULLET_PREFIX)
      MarkdownAction.QUOTE -> toggleLinePrefixAction(currentDoc, currentValue, activeTypingStyles, QUOTE_PREFIX)
      MarkdownAction.TASK -> RichEditResult(currentValue, currentDoc, activeTypingStyles)
    }
  }

  private fun applyInlineStyleAction(
    doc: RichTextDocument,
    value: TextFieldValue,
    activeTypingStyles: Set<RichInlineStyle>,
    style: RichInlineStyle,
  ): RichEditResult {
    val text = doc.text
    val selStart = value.selection.min.coerceIn(0, text.length)
    val selEnd = value.selection.max.coerceIn(0, text.length)

    // 1. Selected range -> toggle directly on [selStart, selEnd)
    if (selStart < selEnd) {
      val fullyCovered = isRangeCoveredByStyle(doc.inlineSpans, selStart, selEnd, style)
      val nextSpans = if (fullyCovered) {
        removeStyleFromRange(doc.inlineSpans, selStart, selEnd, style)
      } else {
        normalizeSpans(doc.inlineSpans + RichInlineSpan(selStart, selEnd, style), text.length)
      }
      val nextActive = if (fullyCovered) activeTypingStyles - style else activeTypingStyles + style
      return RichEditResult(value, doc.copy(inlineSpans = nextSpans), nextActive)
    }

    // 2. Collapsed cursor:
    val pos = selStart
    val hasWordLeft = pos > 0 && !text[pos - 1].isWhitespace()
    val hasWordRight = pos < text.length && !text[pos].isWhitespace()
    val strictlyInsideWord = hasWordLeft && hasWordRight

    // If user is actively typing with this style at the end of a word/line, toggle typing mode off cleanly
    if (!strictlyInsideWord && style in activeTypingStyles) {
      return RichEditResult(value, doc, activeTypingStyles - style)
    }

    // If cursor is on or touching a word (and not ending an active typing run), toggle style on that word
    if (hasWordLeft || hasWordRight) {
      var wordStart = pos
      while (wordStart > 0 && !text[wordStart - 1].isWhitespace()) wordStart--
      var wordEnd = pos
      while (wordEnd < text.length && !text[wordEnd].isWhitespace()) wordEnd++

      if (wordStart < wordEnd) {
        val fullyCovered = isRangeCoveredByStyle(doc.inlineSpans, wordStart, wordEnd, style)
        val nextSpans = if (fullyCovered) {
          removeStyleFromRange(doc.inlineSpans, wordStart, wordEnd, style)
        } else {
          normalizeSpans(doc.inlineSpans + RichInlineSpan(wordStart, wordEnd, style), text.length)
        }
        val nextActive = if (strictlyInsideWord) {
          if (fullyCovered) activeTypingStyles - style else activeTypingStyles + style
        } else {
          // Leave active typing off when cursor sits at end of word so next word starts normal
          activeTypingStyles - style
        }
        return RichEditResult(value, doc.copy(inlineSpans = nextSpans), nextActive)
      }
    }

    // 3. Whitespace or empty line -> toggle active typing style for upcoming text
    val nextActive = if (style in activeTypingStyles) {
      activeTypingStyles - style
    } else {
      activeTypingStyles + style
    }
    return RichEditResult(value, doc, nextActive)
  }

  private fun toggleHeadingAction(
    doc: RichTextDocument,
    value: TextFieldValue,
    activeTypingStyles: Set<RichInlineStyle>,
  ): RichEditResult {
    val text = doc.text
    val selStart = value.selection.min.coerceIn(0, text.length)
    val selEnd = value.selection.max.coerceIn(0, text.length)
    val firstLineIdx = countNewlines(text, 0, selStart)
    val effectiveEnd = if (selEnd > selStart && selEnd > 0 && text[selEnd - 1] == '\n') selEnd - 1 else selEnd
    val lastLineIdx = countNewlines(text, 0, effectiveEnd)

    val allAreHeadings = (firstLineIdx..lastLineIdx).all { doc.headingLevels[it] != null }
    val nextHeadings = doc.headingLevels.toMutableMap()
    for (idx in firstLineIdx..lastLineIdx) {
      if (allAreHeadings) {
        nextHeadings.remove(idx)
      } else {
        nextHeadings[idx] = 1
      }
    }
    return RichEditResult(
      value = value,
      document = doc.copy(headingLevels = nextHeadings),
      activeTypingStyles = activeTypingStyles
    )
  }

  private fun toggleLinePrefixAction(
    doc: RichTextDocument,
    value: TextFieldValue,
    activeTypingStyles: Set<RichInlineStyle>,
    targetPrefix: String,
  ): RichEditResult {
    val text = doc.text
    val selStart = value.selection.min.coerceIn(0, text.length)
    val selEnd = value.selection.max.coerceIn(0, text.length)

    val firstLineStart = findLineStart(text, selStart)
    val effectiveEnd = if (selEnd > selStart && selEnd > 0 && text[selEnd - 1] == '\n') selEnd - 1 else selEnd
    val lastLineEnd = text.indexOf('\n', startIndex = effectiveEnd.coerceAtMost(text.length)).let {
      if (it < 0) text.length else it
    }

    val lineStarts = mutableListOf<Int>()
    var cursor = firstLineStart
    while (true) {
      lineStarts.add(cursor)
      val nl = text.indexOf('\n', cursor)
      if (nl < 0 || nl >= lastLineEnd) break
      cursor = nl + 1
    }

    val allHaveTarget = lineStarts.all { start -> text.startsWith(targetPrefix, start) }
    val otherPrefix = if (targetPrefix == BULLET_PREFIX) QUOTE_PREFIX else BULLET_PREFIX

    var workingText = text
    var workingSpans = doc.inlineSpans
    var workingHeadings = doc.headingLevels
    var newSelStart = selStart
    var newSelEnd = selEnd

    // Process lines from bottom to top so earlier indices remain stable
    for (i in lineStarts.indices.reversed()) {
      val ls = lineStarts[i]
      val editStart: Int
      val editEnd: Int
      val replacement: String

      if (allHaveTarget) {
        editStart = ls
        editEnd = ls + targetPrefix.length
        replacement = ""
      } else if (workingText.startsWith(otherPrefix, ls)) {
        editStart = ls
        editEnd = ls + otherPrefix.length
        replacement = targetPrefix
      } else {
        editStart = ls
        editEnd = ls
        replacement = targetPrefix
      }

      val prevText = workingText
      val delta = replacement.length - (editEnd - editStart)
      workingText = prevText.replaceRange(editStart, editEnd, replacement)
      workingSpans = shiftSpansForEdit(
        spans = workingSpans,
        deletedStart = editStart,
        deletedEnd = editEnd,
        insertedLen = replacement.length,
        delta = delta,
        activeStyles = emptySet(),
        newLength = workingText.length
      )
      workingHeadings = shiftHeadingsForEdit(
        oldText = prevText,
        newText = workingText,
        oldHeadings = workingHeadings,
        deletedStart = editStart,
        deletedEnd = editEnd,
        insertedLen = replacement.length
      )

      if (selStart >= editEnd) {
        newSelStart += delta
      } else if (selStart > editStart) {
        newSelStart = editStart + replacement.length
      }
      if (selEnd >= editEnd) {
        newSelEnd += delta
      } else if (selEnd > editStart) {
        newSelEnd = editStart + replacement.length
      }
    }

    val clampedSel = TextRange(
      newSelStart.coerceIn(0, workingText.length),
      newSelEnd.coerceIn(0, workingText.length)
    )

    return RichEditResult(
      value = value.copy(text = workingText, selection = clampedSel),
      document = RichTextDocument(
        text = workingText,
        inlineSpans = workingSpans,
        headingLevels = workingHeadings
      ),
      activeTypingStyles = activeTypingStyles
    )
  }

  fun activeToolbarActions(
    doc: RichTextDocument,
    selection: TextRange,
    activeTypingStyles: Set<RichInlineStyle>,
  ): Set<MarkdownAction> {
    val result = mutableSetOf<MarkdownAction>()
    if (RichInlineStyle.BOLD in activeTypingStyles) result += MarkdownAction.BOLD
    if (RichInlineStyle.ITALIC in activeTypingStyles) result += MarkdownAction.ITALIC
    if (RichInlineStyle.CODE in activeTypingStyles) result += MarkdownAction.CODE

    val text = doc.text
    val selStart = selection.min.coerceIn(0, text.length)
    val selEnd = selection.max.coerceIn(0, text.length)
    val firstLineIdx = countNewlines(text, 0, selStart)
    val effectiveEnd = if (selEnd > selStart && selEnd > 0 && text[selEnd - 1] == '\n') selEnd - 1 else selEnd
    val lastLineIdx = countNewlines(text, 0, effectiveEnd)

    if ((firstLineIdx..lastLineIdx).all { doc.headingLevels[it] != null }) {
      result += MarkdownAction.HEADING
    }

    val firstLineStart = findLineStart(text, selStart)
    if (text.startsWith(BULLET_PREFIX, firstLineStart)) {
      result += MarkdownAction.BULLET
    } else if (text.startsWith(QUOTE_PREFIX, firstLineStart)) {
      result += MarkdownAction.QUOTE
    }

    return result
  }

  fun computeActiveStylesForSelection(
    text: String,
    selection: TextRange,
    spans: List<RichInlineSpan>,
  ): Set<RichInlineStyle> {
    if (spans.isEmpty()) return emptySet()
    val min = selection.min.coerceIn(0, text.length)
    val max = selection.max.coerceIn(0, text.length)
    return if (min < max) {
      RichInlineStyle.entries.filter { style ->
        isRangeCoveredByStyle(spans, min, max, style)
      }.toSet()
    } else {
      // Collapsed cursor: inherit only when strictly inside a styled span (not right after its end)
      RichInlineStyle.entries.filter { style ->
        spans.any { it.style == style && it.start < min && min < it.end }
      }.toSet()
    }
  }

  private fun isRangeCoveredByStyle(
    spans: List<RichInlineSpan>,
    start: Int,
    end: Int,
    style: RichInlineStyle,
  ): Boolean {
    if (start >= end) return false
    var coveredUpTo = start
    spans
      .asSequence()
      .filter { it.style == style && it.end > start && it.start < end }
      .sortedBy { it.start }
      .forEach { span ->
        if (span.start > coveredUpTo) return false
        if (span.end > coveredUpTo) coveredUpTo = span.end
        if (coveredUpTo >= end) return true
      }
    return coveredUpTo >= end
  }

  private fun removeStyleFromRange(
    spans: List<RichInlineSpan>,
    start: Int,
    end: Int,
    style: RichInlineStyle,
  ): List<RichInlineSpan> {
    val result = mutableListOf<RichInlineSpan>()
    spans.forEach { span ->
      if (span.style != style || span.end <= start || span.start >= end) {
        result += span
      } else {
        if (span.start < start) {
          result += RichInlineSpan(span.start, start, style)
        }
        if (span.end > end) {
          result += RichInlineSpan(end, span.end, style)
        }
      }
    }
    return result
  }

  fun normalizeSpans(spans: List<RichInlineSpan>, maxLength: Int): List<RichInlineSpan> {
    if (spans.isEmpty() || maxLength <= 0) return emptyList()
    val result = mutableListOf<RichInlineSpan>()
    RichInlineStyle.entries.forEach { style ->
      val filtered = spans
        .asSequence()
        .filter { it.style == style }
        .mapNotNull { span ->
          val s = span.start.coerceIn(0, maxLength)
          val e = span.end.coerceIn(0, maxLength)
          if (s < e) RichInlineSpan(s, e, style) else null
        }
        .sortedWith(compareBy<RichInlineSpan> { it.start }.thenBy { it.end })
        .toList()

      var current: RichInlineSpan? = null
      filtered.forEach { span ->
        val prev = current
        current = if (prev == null) {
          span
        } else if (span.start <= prev.end) {
          prev.copy(end = maxOf(prev.end, span.end))
        } else {
          result += prev
          span
        }
      }
      current?.let { result += it }
    }
    return result
  }

  private fun findLineStart(text: String, pos: Int): Int {
    if (pos <= 0 || text.isEmpty()) return 0
    val searchFrom = (pos - 1).coerceIn(0, text.length - 1)
    val nl = text.lastIndexOf('\n', startIndex = searchFrom)
    return if (nl < 0) 0 else nl + 1
  }
}

class RichTextVisualTransformation(
  private val document: RichTextDocument,
  private val baseFontSizeSp: Float,
  private val primaryColor: Color,
  private val secondaryColor: Color,
  private val accentColor: Color,
  private val codeBgColor: Color,
  private val findQuery: String = "",
  private val activeMatchOffset: Int = -1,
) : VisualTransformation {

  override fun filter(text: AnnotatedString): TransformedText {
    val raw = text.text
    if (raw.isEmpty()) return TransformedText(text, OffsetMapping.Identity)

    val annotated = buildAnnotatedString {
      append(raw)

      // 1. Heading lines (scan only up to highest heading line index)
      if (document.headingLevels.isNotEmpty()) {
        val maxHeadingLine = document.headingLevels.keys.maxOrNull() ?: -1
        var lineIdx = 0
        var lineStart = 0
        while (lineStart <= raw.length && lineIdx <= maxHeadingLine) {
          val nextNl = raw.indexOf('\n', lineStart)
          val lineEnd = if (nextNl < 0) raw.length else nextNl
          val level = document.headingLevels[lineIdx]
          if (level != null && lineStart < lineEnd) {
            val bump = when (level) {
              1 -> 5.5f
              2 -> 3.5f
              else -> 1.5f
            }
            addStyle(
              style = SpanStyle(
                fontSize = (baseFontSizeSp + bump).sp,
                fontWeight = FontWeight.ExtraBold,
                color = primaryColor
              ),
              start = lineStart,
              end = lineEnd
            )
          }
          if (nextNl < 0) break
          lineIdx++
          lineStart = nextNl + 1
        }
      }

      // 2. Bullet & Quote visual line accents (indexOf scan is fast even on large notes)
      styleLinePrefixRuns(
        raw = raw,
        prefix = RichTextEngine.BULLET_PREFIX,
        styleWholeLine = false
      )
      styleLinePrefixRuns(
        raw = raw,
        prefix = RichTextEngine.QUOTE_PREFIX,
        styleWholeLine = true
      )

      // 3. Inline rich spans (Bold, Italic, Code)
      document.inlineSpans.forEach { span ->
        val s = span.start.coerceIn(0, raw.length)
        val e = span.end.coerceIn(0, raw.length)
        if (s < e) {
          val style = when (span.style) {
            RichInlineStyle.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
            RichInlineStyle.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
            RichInlineStyle.CODE -> SpanStyle(
              fontFamily = FontFamily.Monospace,
              background = codeBgColor,
              color = accentColor,
              fontWeight = FontWeight.Medium
            )
          }
          addStyle(style = style, start = s, end = e)
        }
      }

      // 4. Find-in-note highlights (1:1 OffsetMapping.Identity)
      if (findQuery.isNotBlank()) {
        val qLen = findQuery.length.coerceAtLeast(1)
        val scanStart = if (activeMatchOffset > 8_000 && raw.length > 30_000) {
          (activeMatchOffset - 12_000).coerceAtLeast(0)
        } else {
          0
        }
        var idx = raw.indexOf(findQuery, startIndex = scanStart, ignoreCase = true)
        var styledCount = 0
        var activeStyled = false
        while (idx >= 0 && styledCount < 250) {
          val isActive = activeMatchOffset >= 0 && idx == activeMatchOffset
          if (isActive) activeStyled = true
          addStyle(
            style = SpanStyle(
              background = accentColor.copy(alpha = if (isActive) 0.72f else 0.25f),
              color = if (isActive) Color.White else Color.Unspecified,
              fontWeight = FontWeight.Bold
            ),
            start = idx,
            end = (idx + findQuery.length).coerceAtMost(raw.length)
          )
          styledCount++
          idx = raw.indexOf(findQuery, startIndex = idx + qLen, ignoreCase = true)
        }
        if (!activeStyled && activeMatchOffset in 0 until raw.length) {
          addStyle(
            style = SpanStyle(
              background = accentColor.copy(alpha = 0.72f),
              color = Color.White,
              fontWeight = FontWeight.Bold
            ),
            start = activeMatchOffset,
            end = (activeMatchOffset + findQuery.length).coerceAtMost(raw.length)
          )
        }
      }
    }

    return TransformedText(annotated, OffsetMapping.Identity)
  }

  private fun AnnotatedString.Builder.styleLinePrefixRuns(
    raw: String,
    prefix: String,
    styleWholeLine: Boolean,
  ) {
    var pos = 0
    var guard = 0
    while (pos < raw.length && guard < 100_000) {
      val matchAtLineStart = if (pos == 0 && raw.startsWith(prefix)) {
        0
      } else {
        val found = raw.indexOf("\n$prefix", startIndex = pos)
        if (found >= 0) found + 1 else -1
      }
      if (matchAtLineStart < 0) break

      addStyle(
        style = SpanStyle(color = accentColor, fontWeight = FontWeight.ExtraBold),
        start = matchAtLineStart,
        end = (matchAtLineStart + 1).coerceAtMost(raw.length)
      )
      val nextNl = raw.indexOf('\n', startIndex = matchAtLineStart + prefix.length)
      val lineEnd = if (nextNl < 0) raw.length else nextNl
      if (styleWholeLine && matchAtLineStart + prefix.length < lineEnd) {
        addStyle(
          style = SpanStyle(color = secondaryColor, fontStyle = FontStyle.Italic),
          start = matchAtLineStart + prefix.length,
          end = lineEnd
        )
      }
      pos = if (nextNl < 0) raw.length else nextNl
      guard++
    }
  }
}
