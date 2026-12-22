package com.standardspokentamil.dictionary

import com.standardspokentamil.layout.TamSstLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LanguageModelTest {

    /** The model shipped with the app: a refreshed one must still pass these. */
    private val shipped by lazy {
        File("src/main/assets/${LanguageModelLoader.ASSET_NAME}").useLines { LanguageModel.parse(it) }
    }

    @Test
    fun shippedModelHasWordsEndingsAndFollowers() {
        assertFalse(shipped.isEmpty)
        assertTrue(shipped.endings.isNotEmpty())
        assertEquals("1sg", shipped.personOfSubject("náŋ"))
        assertTrue(shipped.afterWord(LanguageModel.SENTENCE_START).total > 0)
    }

    @Test
    fun everyShippedWordIsTypeableOnTheKeyboard() {
        val keyboard = TamSstLayout.letterKeys
            .flatMap { listOfNotNull(it.base, it.shift, it.alt, it.altShift) }
            .toSet()
        val untypeable = (shipped.forms.map { it.word } + shipped.endings.map { it.to })
            .filter { word -> word.codePoints().toArray().any { String(Character.toChars(it)) !in keyboard } }
        assertEquals(emptyList<String>(), untypeable)
    }

    @Test
    fun everyShippedEndingJoinsSomeWord() {
        val unused = shipped.endings.filter { ending -> shipped.forms.none(ending::joins) }.map { "${it.id} ${it.from}" }
        assertEquals(emptyList<String>(), unused)
    }

    @Test
    fun malformedFilesAreReportedWithTheirLine() {
        fun messageOf(vararg lines: String) =
            assertThrows(LanguageModel.FormatException::class.java) { LanguageModel.parse(lines.asSequence()) }.message!!
        assertTrue(messageOf("# x", "V\t1", "W\tadù").startsWith("line 3: missing columns"))
        assertTrue(messageOf("V\t1", "W\tadù\t0\tn.nom\t-\tmany").startsWith("line 2: not a number"))
        assertTrue(messageOf("V\t1", "?\ta").startsWith("line 2: unknown row type"))
        assertTrue(messageOf("V\t99").contains("version 99"))
        assertTrue(messageOf("W\tadù\t0\tn.nom\t-\t1").contains("version null"))
    }
}
