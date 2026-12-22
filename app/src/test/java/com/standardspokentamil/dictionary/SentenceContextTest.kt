package com.standardspokentamil.dictionary

import org.junit.Assert.assertEquals
import org.junit.Test

class SentenceContextTest {

    private fun words(text: String) = SentenceContext.of(text).words

    @Test
    fun onlyTheCurrentSentenceCounts() {
        assertEquals(listOf("ní", "eňgà"), words("náŋ vaŗàŋ. ní eňgà "))
        assertEquals(emptyList<String>(), words("ní eňgà irùkkà? "))
        assertEquals(listOf("sari"), words("áŋ\nsari "))
        assertEquals(emptyList<String>(), words(""))
    }

    @Test
    fun punctuationAroundWordsIsDropped() {
        assertEquals(listOf("illà", "náŋ"), words("illà, \"náŋ\" "))
    }

    @Test
    fun trailingWordIsTheWordAtTheCursor() {
        assertEquals("vaŗàŋ", SentenceContext.trailingWord("náŋ vaŗàŋ"))
        assertEquals("", SentenceContext.trailingWord("náŋ "))
        assertEquals("a", SentenceContext.trailingWord("1a"))
        assertEquals("", SentenceContext.trailingWord(""))
    }
}
