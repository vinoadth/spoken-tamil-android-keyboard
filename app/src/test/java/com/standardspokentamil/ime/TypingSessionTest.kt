package com.standardspokentamil.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TypingSessionTest {

    /** A text field with the cursor always at the end, like the start of a fresh message. */
    private class FakeEditor : TypingSession.Editor {
        val text = StringBuilder()
        var composing: IntRange? = null
        var finishCalls = 0
        var deleteCalls = 0

        override fun batch(edits: () -> Unit) = edits()

        override fun setComposingText(text: String) {
            val start = replaceComposing(text)
            composing = if (text.isEmpty()) null else start until this.text.length
        }

        override fun finishComposingText() {
            finishCalls++
            composing = null
        }

        override fun commitText(text: String) {
            replaceComposing(text)
            composing = null
        }

        override fun deleteBackward() {
            deleteCalls++
            if (text.isNotEmpty()) text.setLength(text.offsetByCodePoints(text.length, -1))
        }

        override fun deleteBefore(length: Int) = text.setLength(text.length - length)

        var after = ""
        var selected = false

        override fun textAroundCursor() =
            if (selected) null else TypingSession.Surroundings(text.toString(), after)

        private fun replaceComposing(replacement: String): Int {
            val start = composing?.first ?: text.length
            text.replace(start, text.length, replacement)
            return start
        }

        val composingText: String? get() = composing?.let { text.substring(it.first, it.last + 1) }
    }

    private lateinit var editor: FakeEditor
    private lateinit var session: TypingSession
    private val queries = mutableListOf<String>()
    private var lastContext: List<String> = emptyList()

    private val nextWords = listOf("next1", "next2")
    private var suggestions: List<String> = emptyList()

    @Before
    fun setUp() {
        editor = FakeEditor()
        session = TypingSession(
            editor,
            suggest = { context, typed ->
                lastContext = context.words
                if (typed.isEmpty()) nextWords else listOf("${typed}1", "${typed}2").also { queries += typed }
            },
            onSuggestions = { suggestions = it },
        )
        session.suggestionsEnabled = true
    }

    private fun type(vararg keys: String) = keys.forEach(session::type)

    @Test
    fun lettersAreComposedAndSuggested() {
        type("a", "v")
        assertEquals("av", editor.text.toString())
        assertEquals("av", editor.composingText)
        assertEquals("av", session.composingWord)
        assertEquals(listOf("a", "av"), queries)
        assertEquals(listOf("av1", "av2"), suggestions)
    }

    @Test
    fun shiftLevelLettersAreComposed() {
        type("\u0163", "a", "\u0146")
        assertEquals("\u0163a\u0146", editor.composingText)
    }

    @Test
    fun spaceEndsTheWordAndSuggestsTheNextOne() {
        type("a", "v", " ")
        assertEquals("av ", editor.text.toString())
        assertNull(editor.composing)
        assertEquals(1, editor.finishCalls)
        assertEquals("", session.composingWord)
        assertEquals(nextWords, suggestions)
        assertEquals(listOf("av"), lastContext)
    }

    @Test
    fun punctuationAndDigitsEndTheWord() {
        type("a", ",", "b", "1", "c", ".")
        assertEquals("a,b1c.", editor.text.toString())
        assertNull(editor.composing)
        assertEquals(listOf("a", "b", "c"), queries)
    }

    @Test
    fun combiningMarkStaysInTheWordAndIsDeletedFirst() {
        type("b", "\u0324", "a")
        assertEquals("b\u0324a", session.composingWord)
        session.backspace()
        session.backspace()
        assertEquals("b", editor.text.toString())
    }

    @Test
    fun tortoiseShellBracketsEndTheWord() {
        type("\u3014", "a", "\u3015")
        assertEquals("\u3014a\u3015", editor.text.toString())
        assertNull(editor.composing)
    }

    @Test
    fun newWordStartsAfterASeparator() {
        type("a", " ", "b", "c")
        assertEquals("a bc", editor.text.toString())
        assertEquals("bc", editor.composingText)
    }

    @Test
    fun backspaceShortensTheComposingWord() {
        type("a", "b", "c")
        session.backspace()
        assertEquals("ab", editor.text.toString())
        assertEquals("ab", editor.composingText)
        assertEquals(listOf("ab1", "ab2"), suggestions)
        assertEquals(0, editor.deleteCalls)
    }

    @Test
    fun backspacingTheLastLetterEndsComposition() {
        type("a")
        session.backspace()
        assertEquals("", editor.text.toString())
        assertNull(editor.composing)
        assertEquals(1, editor.finishCalls)
        assertEquals(nextWords, suggestions)
    }

    @Test
    fun backspaceWithoutAWordDeletesFromTheField() {
        type("a", " ")
        session.backspace()
        assertEquals(1, editor.deleteCalls)
        assertEquals("a", editor.text.toString())
        assertEquals("", session.composingWord)
    }

    @Test
    fun backspaceRemovesAWholeCodePoint() {
        val supplementaryLetter = String(Character.toChars(0x1D51E))
        type("a", supplementaryLetter)
        session.backspace()
        assertEquals("a", editor.composingText)
    }

    @Test
    fun pickingASuggestionReplacesTheWordAndAddsASpace() {
        editor.text.append("hi ")
        type("a", "v")
        session.pickSuggestion("avan")
        assertEquals("hi avan ", editor.text.toString())
        assertNull(editor.composing)
        assertEquals("", session.composingWord)
        assertEquals(nextWords, suggestions)
    }

    @Test
    fun typingAfterAPickStartsANewWord() {
        type("a")
        session.pickSuggestion("avan")
        type("b")
        assertEquals("avan b", editor.text.toString())
        assertEquals("b", editor.composingText)
    }

    @Test
    fun selectionAtTheEndOfTheWordKeepsComposing() {
        type("a", "b")
        session.onSelectionChanged(2, 2, 0, 2)
        assertEquals("ab", session.composingWord)
        assertEquals(0, editor.finishCalls)
        assertEquals(listOf("ab1", "ab2"), suggestions)
    }

    @Test
    fun movingTheCursorAwayFinishesTheWord() {
        type("a", "b")
        editor.after = "b"
        session.onSelectionChanged(1, 1, 0, 2)
        assertEquals("", session.composingWord)
        assertEquals(1, editor.finishCalls)
        assertEquals("ab", editor.text.toString())
        assertEquals(emptyList<String>(), suggestions)
    }

    @Test
    fun selectingTextFinishesTheWord() {
        type("a", "b")
        session.onSelectionChanged(0, 2, 0, 2)
        assertEquals("", session.composingWord)
        assertEquals(1, editor.finishCalls)
    }

    @Test
    fun composingRemovedByTheAppForgetsTheWord() {
        type("a", "b")
        editor.text.clear()
        editor.composing = null
        session.onSelectionChanged(0, 0, -1, -1)
        assertEquals("", session.composingWord)
        assertEquals("", editor.text.toString())
        assertEquals(nextWords, suggestions)
    }

    @Test
    fun movingTheCursorWithoutAWordSuggestsForTheNewPlace() {
        type("a", " ")
        suggestions = emptyList()
        editor.text.append("b ")
        session.onSelectionChanged(4, 4, -1, -1)
        assertEquals(nextWords, suggestions)
        assertEquals(listOf("a", "b"), lastContext)
        assertEquals(1, editor.finishCalls)
    }

    @Test
    fun nothingIsSuggestedInsideAWordOrForSelectedText() {
        editor.text.append("a")
        editor.after = "b"
        session.onSelectionChanged(1, 1, -1, -1)
        assertEquals(emptyList<String>(), suggestions)
        editor.after = ""
        editor.selected = true
        session.onSelectionChanged(0, 1, -1, -1)
        assertEquals(emptyList<String>(), suggestions)
    }

    @Test
    fun deletingTheSpaceAfterAPickOffersEndingsForThatWord() {
        type("a")
        session.pickSuggestion("avan")
        session.backspace()
        assertEquals(listOf("avan1", "avan2"), suggestions)
        session.pickSuggestion("avanukku")
        assertEquals("avanukku ", editor.text.toString())
    }

    @Test
    fun typingRightAfterAWordContinuesIt() {
        editor.text.append("hi avan")
        type("u")
        assertEquals("hi avanu", editor.text.toString())
        assertEquals("avanu", editor.composingText)
        assertEquals(listOf("hi"), lastContext)
    }

    @Test
    fun typingInsideAWordDoesNotTakeOverItsStart() {
        editor.text.append("av")
        editor.after = "an"
        type("u")
        assertEquals("u", editor.composingText)
    }

    @Test
    fun finishWordKeepsTheTypedText() {
        type("a", "b")
        session.finishWord()
        assertEquals("ab", editor.text.toString())
        assertNull(editor.composing)
        assertEquals(emptyList<String>(), suggestions)
    }

    @Test
    fun finishWordWithoutAWordDoesNothing() {
        session.finishWord()
        assertEquals(0, editor.finishCalls)
    }

    @Test
    fun resetForgetsTheWordWithoutTouchingTheField() {
        type("a", "b")
        editor.text.clear()
        session.reset()
        assertEquals("", session.composingWord)
        assertEquals(0, editor.finishCalls)
        assertEquals(nextWords, suggestions)
    }

    @Test
    fun disabledSessionCommitsDirectlyAndNeverSuggests() {
        session.suggestionsEnabled = false
        type("a", "b")
        assertEquals("ab", editor.text.toString())
        assertNull(editor.composing)
        assertTrue(queries.isEmpty())
        assertEquals(emptyList<String>(), suggestions)
        session.backspace()
        assertEquals(1, editor.deleteCalls)
    }

    @Test
    fun disablingMidWordFinishesIt() {
        type("a", "b")
        session.suggestionsEnabled = false
        assertEquals("ab", editor.text.toString())
        assertNull(editor.composing)
        assertEquals(1, editor.finishCalls)
        assertEquals(emptyList<String>(), suggestions)
    }

    @Test
    fun reenablingContinuesTheWordAtTheCursor() {
        type("a")
        session.suggestionsEnabled = false
        session.suggestionsEnabled = true
        type("b")
        assertEquals("ab", editor.text.toString())
        assertEquals("ab", editor.composingText)
    }

    /**
     * A text field that behaves like Android's: deleting skips the composing text, and every change is
     * reported back later, when the keyboard may already have made the next one.
     */
    private class AndroidField(var text: String) : TypingSession.Editor {
        private var composingStart = -1
        private var batchDepth = 0
        private var changed = false
        val updates = ArrayDeque<IntArray>()

        private fun report() {
            changed = true
            if (batchDepth > 0) return
            changed = false
            updates += intArrayOf(text.length, composingStart, if (composingStart < 0) -1 else text.length)
        }

        override fun batch(edits: () -> Unit) {
            batchDepth++
            edits()
            batchDepth--
            if (changed) report()
        }

        override fun setComposingText(text: String) {
            val start = if (composingStart < 0) this.text.length else composingStart
            this.text = this.text.take(start) + text
            composingStart = if (text.isEmpty()) -1 else start
            report()
        }

        override fun finishComposingText() {
            if (composingStart < 0) return
            composingStart = -1
            report()
        }

        override fun commitText(text: String) {
            this.text = this.text.take(if (composingStart < 0) this.text.length else composingStart) + text
            composingStart = -1
            report()
        }

        override fun deleteBackward() = deleteBefore(1)

        override fun deleteBefore(length: Int) {
            val end = if (composingStart < 0) text.length else composingStart
            val start = maxOf(0, end - length)
            text = text.removeRange(start, end)
            if (composingStart >= 0) composingStart = start
            report()
        }

        override fun textAroundCursor() = TypingSession.Surroundings(text, "")
    }

    /** Runs [keys] ("<" is backspace) and reports the field's changes after every [lag] keys. */
    private fun typeInField(field: AndroidField, keys: List<String>, lag: Int, pick: String? = null) {
        val typing = TypingSession(field, suggest = { _, _ -> emptyList() }, onSuggestions = {})
        typing.suggestionsEnabled = true
        fun deliver() {
            while (field.updates.isNotEmpty()) {
                val (cursor, start, end) = field.updates.removeFirst()
                typing.onSelectionChanged(cursor, cursor, start, end)
            }
        }
        keys.forEachIndexed { i, key ->
            if (key == "<") typing.backspace() else typing.type(key)
            if ((i + 1) % lag == 0) deliver()
        }
        deliver()
        if (pick != null) typing.pickSuggestion(pick)
    }

    @Test
    fun pickingAfterChangingTheLastLetterKeepsThePreviousWord() {
        for (lag in 1..4) {
            // varùvà was picked: delete its space and the à, then type æ.
            val field = AndroidField("ní eppo varùvà ")
            typeInField(field, listOf("<", "<", "æ"), lag, pick = "varùvænù")
            assertEquals("lag $lag", "ní eppo varùvænù ", field.text)
        }
    }

    @Test
    fun pickingAfterChangingTheEndOfATypedWordKeepsThePreviousWord() {
        for (lag in 1..12) {
            val field = AndroidField("ní eppo ")
            typeInField(field, listOf("v", "a", "r", "ù", "v", "à", "<", "æ"), lag, pick = "varùvænù")
            assertEquals("lag $lag", "ní eppo varùvænù ", field.text)
        }
    }

    @Test
    fun fastTypingAndDeletingChangesOnlyTheLastWord() {
        for (lag in 1..12) {
            val field = AndroidField("ní")
            typeInField(field, listOf(" ", "e", "p", " ", "v", "à", "<", "<", "æ", "ù", "<", "à", " ", "a"), lag)
            assertEquals("lag $lag", "ní ep æà a", field.text)
        }
    }
}
