package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.data.model.AppThemeStyle
import com.example.data.model.ChecklistItem
import com.example.data.model.MAX_NOTE_WORDS
import com.example.data.model.NoteColorTag
import com.example.data.model.NoteItem
import com.example.data.model.NoteMode
import com.example.data.model.WordCounter
import com.example.data.repository.NotesRepository
import com.example.ui.components.MarkdownAction
import com.example.ui.components.MarkdownFormatter
import com.example.ui.components.RichInlineSpan
import com.example.ui.components.RichInlineStyle
import com.example.ui.components.RichTextDocument
import com.example.ui.components.RichTextEngine
import com.example.ui.components.formatRelativeDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownAndLogicUnitTest {

  @Test
  fun markdownFormatter_appliesWrapsUnwrapsMultiLineAndReplacesConflictingPrefixes() {
    // 1. Word at cursor wraps and toggles back cleanly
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

    // 2. Selected text unwraps when markers are inside or outside selection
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

    // 3. Double-tapping collapsed bold inserts then removes empty marker pair
    val emptyPair = MarkdownFormatter.applyAction(
      TextFieldValue("text ", TextRange(5)),
      MarkdownAction.BOLD
    )
    assertEquals("text ****", emptyPair.text)
    val cleaned = MarkdownFormatter.applyAction(emptyPair, MarkdownAction.BOLD)
    assertEquals("text ", cleaned.text)

    // 4. Multi-line bullet toggle & prefix replacement without stacking
    val multiBullet = MarkdownFormatter.applyAction(
      TextFieldValue("one\ntwo", TextRange(0, 7)),
      MarkdownAction.BULLET
    )
    assertEquals("- one\n- two", multiBullet.text)

    val switchToQuote = MarkdownFormatter.applyAction(multiBullet, MarkdownAction.QUOTE)
    assertEquals("> one\n> two", switchToQuote.text)

    val switchToHeading = MarkdownFormatter.applyAction(switchToQuote, MarkdownAction.HEADING)
    assertEquals("# one\n# two", switchToHeading.text)

    val removeHeading = MarkdownFormatter.applyAction(switchToHeading, MarkdownAction.HEADING)
    assertEquals("one\ntwo", removeHeading.text)
  }

  @Test
  fun richTextEngine_formatsWithoutVisibleStarsAndPreservesRoundTrip() {
    // 1. Selecting a word and toggling Bold/Italic adds spans with ZERO '*' stars in editor text
    val initialDoc = RichTextDocument("Hello world")
    val bolded = RichTextEngine.applyAction(
      currentDoc = initialDoc,
      currentValue = TextFieldValue("Hello world", TextRange(0, 5)),
      activeTypingStyles = emptySet(),
      action = MarkdownAction.BOLD
    )
    assertEquals("Hello world", bolded.document.text)
    assertFalse(bolded.document.text.contains("*"))
    assertEquals(1, bolded.document.inlineSpans.size)
    assertEquals(RichInlineStyle.BOLD, bolded.document.inlineSpans[0].style)
    assertEquals(0, bolded.document.inlineSpans[0].start)
    assertEquals(5, bolded.document.inlineSpans[0].end)

    // Tapping Bold again unbolds cleanly
    val unbolded = RichTextEngine.applyAction(
      currentDoc = bolded.document,
      currentValue = bolded.value,
      activeTypingStyles = bolded.activeTypingStyles,
      action = MarkdownAction.BOLD
    )
    assertTrue(unbolded.document.inlineSpans.isEmpty())

    // 2. Typing with active Bold style after space, then toggling off
    val afterSpace = RichTextEngine.applyAction(
      currentDoc = bolded.document,
      currentValue = TextFieldValue("Hello ", TextRange(6)),
      activeTypingStyles = emptySet(),
      action = MarkdownAction.ITALIC
    )
    val docWithSpace = bolded.document.copy(text = "Hello ")
    val toggledItalic = RichTextEngine.applyAction(
      currentDoc = docWithSpace,
      currentValue = TextFieldValue("Hello ", TextRange(6)),
      activeTypingStyles = emptySet(),
      action = MarkdownAction.ITALIC
    )
    assertTrue(RichInlineStyle.ITALIC in toggledItalic.activeTypingStyles)
    val typedItalic = RichTextEngine.onTextFieldChange(
      currentDoc = toggledItalic.document,
      currentValue = toggledItalic.value,
      incomingValue = TextFieldValue("Hello world", TextRange(11)),
      activeTypingStyles = toggledItalic.activeTypingStyles
    )
    assertEquals("**Hello** *world*", RichTextEngine.toMarkdown(typedItalic.document))

    // 3. Round-trip Markdown -> RichTextDocument -> Markdown with Heading, Bullet, Quote, Code
    val md = "# Title\n- **First** item\n> *Quoted* `code`"
    val parsed = RichTextEngine.fromMarkdown(md)
    assertEquals("Title\n• First item\n▎ Quoted code", parsed.text)
    assertEquals(mapOf(0 to 1), parsed.headingLevels)
    assertEquals(md, RichTextEngine.toMarkdown(parsed))

    // 4. Bullet auto-continuation on Enter & exit on empty bullet
    val bulletDoc = RichTextEngine.fromMarkdown("- Buy milk")
    val afterEnter = RichTextEngine.onTextFieldChange(
      currentDoc = bulletDoc,
      currentValue = TextFieldValue(bulletDoc.text, TextRange(bulletDoc.text.length)),
      incomingValue = TextFieldValue(bulletDoc.text + "\n", TextRange(bulletDoc.text.length + 1)),
      activeTypingStyles = emptySet()
    )
    assertEquals("• Buy milk\n• ", afterEnter.document.text)
    val exitBullet = RichTextEngine.onTextFieldChange(
      currentDoc = afterEnter.document,
      currentValue = afterEnter.value,
      incomingValue = TextFieldValue(afterEnter.document.text + "\n", TextRange(afterEnter.document.text.length + 1)),
      activeTypingStyles = emptySet()
    )
    assertEquals("• Buy milk\n", exitBullet.document.text)

    // Keep unused variable referenced cleanly
    assertTrue(afterSpace.document.text.isNotEmpty())
  }

  @Test
  fun markdownPreview_rendersCodeBlocksRulesAndFindsOffsets() {
    val preview = MarkdownFormatter.renderMarkdownPreview(
      rawText = "# Heading\n- **Bold** and *italic*\n---\n```\nval x = 1\n```\n> Quote",
      primaryColor = Color.White,
      secondaryColor = Color.Gray,
      accentColor = Color.Red,
      codeBgColor = Color.DarkGray
    ).text

    assertTrue(preview.contains("Heading"))
    assertTrue(preview.contains("• Bold and italic"))
    assertTrue(preview.contains("val x = 1"))
    assertTrue(preview.contains("▎ Quote"))

    val offsets = MarkdownFormatter.findMatchOffsets("Alpha beta alpha ALPHA", "alpha")
    assertEquals(listOf(0, 11, 17), offsets)
  }

  @Test
  fun wordCounter_andSearchPrivacy_andFormattedSearch_behaveCorrectly() {
    val words = List(10) { "note" }.joinToString(" ")
    assertEquals(10, WordCounter.countWords(words))
    assertEquals(5, WordCounter.countWords(WordCounter.enforceMaxWords(words, 5)))
    assertEquals(100_000, MAX_NOTE_WORDS)

    // Searching "hello world" finds note even when "hello" is Markdown-bolded
    val formattedNote = NoteItem(
      id = "f1",
      title = "Formatted",
      body = "**hello** world",
      folder = "Work",
      mode = NoteMode.TEXT,
    )
    assertTrue(NotesRepository.matchesSearch(formattedNote, "hello world"))
    assertEquals("hello world", NotesRepository.buildSearchSnippet(formattedNote, "hello"))
    assertEquals("hello world", MarkdownFormatter.toCardPreviewText(formattedNote.body))

    val lockedNote = NoteItem(
      id = "l1",
      title = "Vault",
      body = "Secret token xyz",
      folder = "Work",
      mode = NoteMode.TEXT,
      checklist = listOf(ChecklistItem("c1", "Secret item", false)),
      locked = true
    )
    assertFalse(NotesRepository.matchesSearch(lockedNote, "xyz", respectLockPrivacy = true))
    assertTrue(NotesRepository.matchesSearch(lockedNote, "Vault", respectLockPrivacy = true))
    assertEquals("", NotesRepository.buildSearchSnippet(lockedNote, "xyz"))

    assertEquals(AppThemeStyle.MOBILE_BENTO, AppThemeStyle.fromName(null))
    assertEquals(0xFF141414L, NoteColorTag.DEFAULT.darkSurfaceHex)
  }

  @Test
  fun richTextEngine_supportsCombinedPrefixesEscapesBackspaceAndAdjacentStyles() {
    // 1. Combined bullet + heading and quote + heading round-trip
    val combinedMd = "- # Bulleted heading\n> ## Quoted title"
    val parsed = RichTextEngine.fromMarkdown(combinedMd)
    assertEquals("• Bulleted heading\n▎ Quoted title", parsed.text)
    assertEquals(mapOf(0 to 1, 1 to 2), parsed.headingLevels)
    assertEquals(combinedMd, RichTextEngine.toMarkdown(parsed))

    // 2. Deleting an empty line before a heading shifts & preserves heading level on line 0
    val twoLineHeading = RichTextDocument(text = "\nHeader", headingLevels = mapOf(1 to 1))
    val merged = RichTextEngine.onTextFieldChange(
      currentDoc = twoLineHeading,
      currentValue = TextFieldValue("\nHeader", TextRange(1)),
      incomingValue = TextFieldValue("Header", TextRange(0)),
      activeTypingStyles = emptySet()
    )
    assertEquals("Header", merged.document.text)
    assertEquals(mapOf(0 to 1), merged.document.headingLevels)

    // 3. Adjacent bold + italic and code + bold round-trip without ambiguity
    val adjacentDoc = RichTextDocument(
      text = "ab",
      inlineSpans = listOf(
        RichInlineSpan(0, 1, RichInlineStyle.BOLD),
        RichInlineSpan(1, 2, RichInlineStyle.ITALIC)
      )
    )
    val adjacentMd = RichTextEngine.toMarkdown(adjacentDoc)
    val reparsedAdjacent = RichTextEngine.fromMarkdown(adjacentMd)
    assertEquals("ab", reparsedAdjacent.text)
    assertTrue(reparsedAdjacent.inlineSpans.contains(RichInlineSpan(0, 1, RichInlineStyle.BOLD)))
    assertTrue(reparsedAdjacent.inlineSpans.contains(RichInlineSpan(1, 2, RichInlineStyle.ITALIC)))

    val codeBoldDoc = RichTextDocument(
      text = "api",
      inlineSpans = listOf(
        RichInlineSpan(0, 3, RichInlineStyle.CODE),
        RichInlineSpan(0, 3, RichInlineStyle.BOLD)
      )
    )
    val codeBoldParsed = RichTextEngine.fromMarkdown(RichTextEngine.toMarkdown(codeBoldDoc))
    assertEquals("api", codeBoldParsed.text)
    assertTrue(codeBoldParsed.inlineSpans.any { it.style == RichInlineStyle.CODE })
    assertTrue(codeBoldParsed.inlineSpans.any { it.style == RichInlineStyle.BOLD })

    // 4. Escaped literal '*' round-trip preserves literal star without italicizing
    val escapedDoc = RichTextEngine.fromMarkdown("2\\*3\\*4")
    assertEquals("2*3*4", escapedDoc.text)
    assertTrue(escapedDoc.inlineSpans.isEmpty())
    assertEquals("2\\*3\\*4", RichTextEngine.toMarkdown(escapedDoc))

    // 5. Bullet auto-continuation clears active typing styles
    val styledBullet = RichTextDocument("• bold")
    val afterEnter = RichTextEngine.onTextFieldChange(
      currentDoc = styledBullet,
      currentValue = TextFieldValue("• bold", TextRange(6)),
      incomingValue = TextFieldValue("• bold\n", TextRange(7)),
      activeTypingStyles = setOf(RichInlineStyle.BOLD)
    )
    assertEquals("• bold\n• ", afterEnter.document.text)
    assertTrue(afterEnter.activeTypingStyles.isEmpty())

    // 6. Future timestamps do not display "Just now"
    val futureLabel = formatRelativeDate(System.currentTimeMillis() + 3_600_000L)
    assertNotEquals("Just now", futureLabel)
  }
}
