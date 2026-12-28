package com.standardspokentamil.dictionary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PredictorTest {

    /** A small language: "come" with a stem change, "house", two pronouns and two particles. */
    private val predictor = Predictor(
        LanguageModel.parse(
            """
            V	1
            W	náŋ	0	p.nom	-	50000
            W	ava	1	p.nom	-	50000
            W	varù	2	stem	-	0
            W	vá	2	v.imp	-	10000
            W	vaŗàŋ	2	v.pres	1sg	20000
            W	vaŗá	2	v.pres	3sg_f	20000
            W	varùváŋ	2	v.hab	3sg_m	10000
            W	vaǹdù	2	v.conv	-	10000
            W	víḑù	3	n.nom	-	20000
            W	víţţùkkù	3	n.dat	-	20000
            W	viḑù	4	v.imp	-	10000
            W	viţţàŋ	4	v.past	1sg	10000
            W	adù	5	p.nom	-	40000
            W	áḑù	6	n.nom	-	10000
            S	náŋ	1sg
            S	ava	3sg_f
            S	adù	3sg_n
            E	question	v.hab	3sg_m	áŋ	áná	500
            E	quote	v.pres	1sg	àŋ	æŋnù	500
            T	<s>	p.nom	50000
            T	p.nom	n.dat	20000
            T	n.dat	v.pres	50000
            2	náŋ	víţţùkkù	3
            """.trimIndent().lineSequence(),
        ),
    )

    private fun suggest(before: String, typed: String, limit: Int = 15) =
        predictor.suggest(SentenceContext.of(before), typed, limit)

    @Test
    fun aSentenceStartsWithTheMostLikelyWords() {
        assertEquals(setOf("náŋ", "ava", "adù"), suggest("", "", 3).toSet())
    }

    @Test
    fun theNextWordComesFromTheWordBeforeIt() {
        assertEquals("víţţùkkù", suggest("náŋ ", "").first())
    }

    @Test
    fun theVerbAgreesWithTheSubjectAlsoAcrossOtherWords() {
        assertEquals("vaŗàŋ", suggest("náŋ víţţùkkù ", "").first())
        assertEquals("vaŗá", suggest("ava víţţùkkù ", "").first())
        assertEquals("vaŗàŋ", suggest("náŋ adù ", "va").first())
    }

    @Test
    fun theSubjectOfTheLastSentenceIsForgotten() {
        assertEquals(suggest("", "va"), suggest("ava. ", "va"))
    }

    @Test
    fun aRootOffersItsFormsEvenWhenTheStemChanges() {
        val forms = suggest("náŋ ", "varù")
        assertEquals("vaŗàŋ", forms.first())
        assertTrue(forms.containsAll(listOf("vaŗá", "varùváŋ", "vaǹdù", "vá")))
        assertFalse("a bare stem is not a word", "varù" in forms)
    }

    @Test
    fun aPlainNounOffersItsCaseForms() {
        assertEquals(listOf("víḑù", "víţţùkkù"), suggest("", "víḑù").take(2))
        assertFalse("forms of the look-alike viḑù", "viţţàŋ" in suggest("", "víḑù"))
    }

    @Test
    fun endingsJoinACompleteWord() {
        assertEquals(listOf("varùváŋ", "varùváná"), suggest("", "varùváŋ"))
        assertEquals(listOf("varùváná"), suggest("", "varùván"))
        assertEquals(listOf("vaŗæŋnù"), suggest("", "vaŗæ").take(1))
    }

    @Test
    fun endingsOnlyJoinTheFormsTheyBelongTo() {
        assertEquals(listOf("vaŗá"), suggest("", "vaŗá"))
    }

    @Test
    fun wordsAreFoundWithoutShiftButTypedShiftLettersCount() {
        assertTrue("áḑù" in suggest("", "adù"))
        assertEquals("adù", suggest("", "adù").first())
        assertEquals("áḑù", suggest("", "áḑ").first())
    }

    @Test
    fun nothingFitsUnknownLetters() {
        assertEquals(emptyList<String>(), suggest("", "zzz"))
        assertEquals(emptyList<String>(), suggest("", "va", 0))
        assertTrue(Predictor(LanguageModel.EMPTY).suggest(SentenceContext.EMPTY, "va", 3).isEmpty())
    }

    @Test
    fun anEndTypedWithShiftRulesOutOtherEndings() {
        val model = """
            V	1
            W	varùvà	2	v.hab	2sg	50000
            E	question	v.hab	2sg	à	iyá	900
            E	quote	v.hab	2sg	à	ænù	100
        """.trimIndent()
        val verbs = Predictor(LanguageModel.parse(model.lineSequence()))
        assertEquals("varùvænù", verbs.suggest(SentenceContext.EMPTY, "varùvæ", 15).first())
        assertEquals(listOf("varùvà", "varùviyá", "varùvænù"), verbs.suggest(SentenceContext.EMPTY, "varùvà", 15))
    }
}
