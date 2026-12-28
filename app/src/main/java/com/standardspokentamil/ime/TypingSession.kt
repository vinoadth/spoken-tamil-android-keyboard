package com.standardspokentamil.ime

import com.standardspokentamil.dictionary.SentenceContext
import com.standardspokentamil.dictionary.WordNormalizer

/**
 * Tracks the word being typed as composing text and publishes suggestions for it, or for the next word
 * while no word is being typed.
 * Kept free of Android types so the editing rules can be unit-tested against a fake [Editor].
 */
class TypingSession(
    private val editor: Editor,
    private val suggest: (SentenceContext, String) -> List<String>,
    private val onSuggestions: (List<String>) -> Unit,
) {

    interface Editor {
        /** Makes several [edits] as one change, so that the field reports only their result. */
        fun batch(edits: () -> Unit)

        fun setComposingText(text: String)
        fun finishComposingText()
        fun commitText(text: String)

        /** Deletes backwards when no word is being composed (selection, previous character, …). */
        fun deleteBackward()

        /** Deletes [length] chars in front of the cursor. */
        fun deleteBefore(length: Int)

        /** The text around the cursor, or null when it is unknown or text is selected. */
        fun textAroundCursor(): Surroundings?
    }

    /** The last part of the text [before] the cursor and at least the first character [after] it. */
    class Surroundings(val before: String, val after: String)

    private val word = StringBuilder()

    /** The words before the composing word; read from the field when the word starts. */
    private var context = SentenceContext.EMPTY

    val composingWord: String get() = word.toString()

    /** When false, text is committed immediately and no suggestions are offered. */
    var suggestionsEnabled: Boolean = false
        set(value) {
            if (field == value) return
            endWord()
            field = value
            publish()
        }

    fun type(text: String) {
        if (suggestionsEnabled && WordNormalizer.isWordText(text)) {
            editor.batch {
                if (word.isEmpty()) continueWordAtCursor()
                word.append(text)
                editor.setComposingText(composingWord)
            }
        } else {
            endWord()
            editor.commitText(text)
        }
        publish()
    }

    fun backspace() {
        if (word.isEmpty()) {
            editor.deleteBackward()
        } else {
            word.setLength(word.offsetByCodePoints(word.length, -1))
            editor.setComposingText(composingWord)
            if (word.isEmpty()) editor.finishComposingText()
        }
        publish()
    }

    fun pickSuggestion(suggestion: String) {
        editor.batch {
            if (word.isEmpty()) editor.deleteBefore(wordAtCursor().length)
            word.clear()
            editor.commitText("$suggestion ")
        }
        publish()
    }

    /** Mirrors `InputMethodService.onUpdateSelection`; ends the word if the cursor left it. */
    fun onSelectionChanged(selStart: Int, selEnd: Int, candidatesStart: Int, candidatesEnd: Int) {
        if (word.isNotEmpty()) {
            when {
                // The report can be older than the word. Then the field still has the word as composing text,
                // and a later deletion would skip it and remove the text before it, so end it there too.
                candidatesStart < 0 || candidatesEnd < 0 -> endWord()
                selStart != selEnd || selEnd != candidatesEnd -> endWord()
                else -> return
            }
        }
        publish()
    }

    /** Commits the word in progress as typed, e.g. when leaving the field. */
    fun finishWord() {
        endWord()
        onSuggestions(emptyList())
    }

    private fun endWord() {
        if (word.isEmpty()) return
        word.clear()
        editor.finishComposingText()
    }

    /** Forgets the word without touching the editor, for a newly started field. */
    fun reset() {
        word.clear()
        publish()
    }

    /**
     * Takes over the word directly in front of the cursor, so that an ending can be added to it after
     * the space of a picked suggestion was deleted.
     */
    private fun continueWordAtCursor() {
        val started = wordAtCursor()
        context = contextBefore(started)
        if (started.isEmpty()) return
        editor.deleteBefore(started.length)
        word.append(started)
    }

    /** The word that ends at the cursor; empty when the cursor is inside a word. */
    private fun wordAtCursor(): String {
        val around = editor.textAroundCursor() ?: return ""
        if (startsInsideWord(around)) return ""
        return SentenceContext.trailingWord(around.before)
    }

    private fun contextBefore(started: String): SentenceContext =
        editor.textAroundCursor()?.let { SentenceContext.of(it.before.dropLast(started.length)) } ?: SentenceContext.EMPTY

    private fun startsInsideWord(around: Surroundings) =
        around.after.isNotEmpty() && WordNormalizer.isWordText(around.after.substring(0, around.after.offsetByCodePoints(0, 1)))

    private fun publish() {
        onSuggestions(if (suggestionsEnabled) currentSuggestions() else emptyList())
    }

    private fun currentSuggestions(): List<String> {
        if (word.isNotEmpty()) return suggest(context, composingWord)
        val around = editor.textAroundCursor() ?: return emptyList()
        if (startsInsideWord(around)) return emptyList()
        val started = SentenceContext.trailingWord(around.before)
        // Right after a digit or a symbol such as @ a new word is not expected.
        val before = around.before.dropLast(started.length)
        if (started.isEmpty() && before.isNotEmpty() && !before.last().isWhitespace()) return emptyList()
        return suggest(SentenceContext.of(before), started)
    }
}
