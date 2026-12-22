package com.standardspokentamil.dictionary

import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Measures the suggestions on sentences the model has not seen; run with `make prediction-quality`.
 * Skipped in a normal test run, because it needs a model built without those sentences.
 */
class PredictionQualityTest {

    @Test
    fun report() {
        val dir = System.getenv("SST_QUALITY_DIR")
        assumeTrue("SST_QUALITY_DIR is not set", dir != null)
        val predictor = Predictor(File(dir, "model.tsv").useLines { LanguageModel.parse(it) })
        val sentences = File(dir, "holdout.txt").readLines().map { it.split(' ') }.filter { it.first().isNotEmpty() }

        var words = 0
        var letters = 0
        var saved = 0
        var found = 0
        var nextInBar = 0
        var nextVisible = 0
        for (sentence in sentences) for ((i, word) in sentence.withIndex()) {
            val context = SentenceContext(sentence.take(i))
            words++
            letters += word.length
            val rank = predictor.suggest(context, "", BAR).indexOf(word)
            if (rank in 0 until BAR) nextInBar++
            if (rank in 0 until VISIBLE) nextVisible++
            val typed = (0..word.length).firstOrNull { word in predictor.suggest(context, word.take(it), VISIBLE) }
            if (typed != null && typed < word.length) {
                saved += word.length - typed
                found++
            }
        }
        fun percent(n: Int, of: Int) = "${"%.1f".format(100.0 * n / of)}%"
        File(dir, "report.txt").writeText(
            """
            |$words words in ${sentences.size} unseen sentences
            |next word among the $VISIBLE visible suggestions before typing: ${percent(nextVisible, words)}
            |next word anywhere in the bar before typing: ${percent(nextInBar, words)}
            |offered among the $VISIBLE visible suggestions before it was fully typed: ${percent(found, words)}
            |letters saved: ${percent(saved, letters)}
            |
            """.trimMargin(),
        )
    }

    private companion object {
        const val VISIBLE = 3
        const val BAR = 15
    }
}
