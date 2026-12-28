package com.standardspokentamil.dictionary

/**
 * Suggests words from a [LanguageModel]: completions and grammatical forms of the word being typed, or
 * the next word when nothing is typed yet.
 *
 * A word's score is its probability after the words before it, from four sources that back each other up:
 * the last two words, the last word, the kind of the last word (after a dative, after an infinitive, …)
 * and how common the word is. A verb whose person ending agrees with the subject pronoun of the sentence
 * scores higher (náŋ … vaŗàŋ), one that disagrees lower.
 */
class Predictor(private val model: LanguageModel) {

    val isEmpty: Boolean get() = model.isEmpty

    private data class Query(val context: SentenceContext, val typed: String, val limit: Int)

    /** The editor reports every edit a second time as a cursor movement, which asks the same again. */
    private var lastQuery: Query? = null
    private var lastAnswer: List<String> = emptyList()

    fun suggest(context: SentenceContext, typed: String, limit: Int): List<String> {
        if (limit <= 0 || model.isEmpty) return emptyList()
        val query = Query(context, typed, limit)
        if (query != lastQuery) {
            val scorer = Scorer(context)
            lastAnswer = if (typed.isEmpty()) nextWords(scorer, limit) else completions(scorer, typed, limit)
            lastQuery = query
        }
        return lastAnswer
    }

    private fun nextWords(scorer: Scorer, limit: Int): List<String> {
        val scores = Scores()
        for (form in model.forms) if (!form.isStem) scores.add(form.word, scorer.score(form), form.lexeme)

        // A few forms of one verb would otherwise fill the whole bar.
        val perLexeme = HashMap<Int, Int>()
        return scores.ranked()
            .filter { it.lexeme < 0 || perLexeme.merge(it.lexeme, 1, Int::plus)!! <= MAX_FORMS_PER_WORD }
            .take(limit).map { it.word }.toList()
    }

    private fun completions(scorer: Scorer, typed: String, limit: Int): List<String> {
        val exact = WordNormalizer.canonical(typed)
        val key = WordNormalizer.key(typed)
        val scores = Scores()

        val typedWords = ArrayList<LanguageModel.Form>()
        for (form in model.formsStartingWith(key)) {
            if (form.key == key && form.lexeme >= 0 && isDictionaryForm(form)) typedWords += form
            if (!form.isStem) scores.add(form.word, scorer.score(form) * spellingMatch(exact, form.word), form.lexeme)
        }

        // The typed word is a root or a plain noun: offer its other forms, also those that change the
        // stem, such as víḑù -> víţţùkkù and varù -> vaŗàŋ.
        val meant = typedWords.filter { it.word == exact }.ifEmpty { typedWords }.map { it.lexeme }.distinct()
        for (lexeme in meant) {
            for (form in model.paradigm(lexeme)) {
                if (!form.key.startsWith(key)) scores.add(form.word, scorer.score(form) * OTHER_STEM, form.lexeme)
            }
        }

        // A complete word plus an ending, from the moment the word itself is complete: varùváŋ -> varùváná.
        for (ending in model.endings) {
            val hosts = LinkedHashMap<LanguageModel.Form, String>()
            if (key.endsWith(ending.fromKey)) {
                // Only the letters before the replaced end have to match, unless the end was typed with Shift
                // as another letter: varùvæ means varùvænù, not varùviyá.
                val end = exact.takeLast(ending.from.length)
                val meantOtherEnd = end != ending.from && end != WordNormalizer.key(end)
                val letters = if (meantOtherEnd) exact else exact.dropLast(ending.from.length)
                model.formsWithKey(key).forEach { hosts[it] = letters }
            }
            for (typedPart in 1..ending.toKey.length) {
                if (!key.endsWith(ending.toKey.take(typedPart))) continue
                model.formsWithKey(key.dropLast(typedPart) + ending.fromKey).forEach { hosts.putIfAbsent(it, exact) }
            }
            for ((host, letters) in hosts) {
                if (!ending.joins(host)) continue
                val word = ending.join(host)
                val complete = if (host.word == exact) COMPLETE_WORD else 1.0
                scores.add(word, scorer.score(host, ending) * spellingMatch(letters, word) * complete, host.lexeme)
            }
        }

        val ranked = scores.ranked().map { it.word }
        val isWord = model.formsOf(exact).isNotEmpty()
        return (if (isWord) sequenceOf(exact) + ranked.filter { it != exact } else ranked).take(limit).toList()
    }

    private fun isDictionaryForm(form: LanguageModel.Form) = form.isStem || form.tag == "n.nom" || form.tag == "v.imp"

    /**
     * How well [word] fits the letters [typed]. Keys typed without Shift or long-press still find the word,
     * but a letter that was typed with Shift is meant.
     */
    private fun spellingMatch(typed: String, word: String): Double {
        var match = 1.0
        var i = 0
        while (i < typed.length && i < word.length) {
            val t = typed.codePointAt(i)
            if (t != word.codePointAt(i)) {
                val letter = String(Character.toChars(t))
                match *= if (WordNormalizer.key(letter) == letter) SHIFT_SKIPPED else OTHER_LETTER
            }
            i += Character.charCount(t)
        }
        return match
    }

    /** Scores forms after a given [context]. */
    private inner class Scorer(context: SentenceContext) {

        private val last = context.words.lastOrNull() ?: LanguageModel.SENTENCE_START
        private val beforeLast = context.words.getOrNull(context.words.size - 2) ?: LanguageModel.SENTENCE_START

        private val afterLast = model.afterWord(last)
        private val afterBoth = model.afterWords(beforeLast, last)

        private val person: String? = subjectPerson(context.words)

        /** How likely each tag is after the last word. */
        private val tagChance: Map<String, Double> = run {
            val before = tagsOf(last)
            model.tags.associateWith { tag ->
                before.entries.sumOf { (previous, share) ->
                    val after = model.afterTag(previous)
                    share * (after[tag] + TAG_BACKOFF * model.shareOfTag(tag)) / (after.total + TAG_BACKOFF)
                }
            }
        }

        fun score(form: LanguageModel.Form): Double {
            val byTag = (tagChance[form.tag] ?: 0.0) * form.shareOfTag
            // A spelling with several roles is one word: share its counts between them.
            val share = form.shareOfSpelling
            val byWord = (afterLast[form.word] * share + WORD_BACKOFF * byTag) / (afterLast.total + WORD_BACKOFF)
            val chance = (afterBoth[form.word] * share + WORD_BACKOFF * byWord) / (afterBoth.total + WORD_BACKOFF)
            return chance * agreement(form)
        }

        fun score(host: LanguageModel.Form, ending: LanguageModel.Ending): Double = score(host) * ending.rate

        private fun agreement(form: LanguageModel.Form): Double = when {
            person == null || form.person == null -> 1.0
            person == form.person -> AGREES
            else -> DISAGREES
        }
    }

    /**
     * The person of the sentence's subject: its last subject pronoun. adù and idù are also objects
     * (náŋ adù …), so they only count when there is no other one.
     */
    private fun subjectPerson(words: List<String>): String? {
        val persons = words.mapNotNull(model::personOfSubject)
        return persons.lastOrNull { it != THING } ?: persons.lastOrNull()
    }

    private fun tagsOf(word: String): Map<String, Double> {
        if (word == LanguageModel.SENTENCE_START) return mapOf(word to 1.0)
        val forms = model.formsOf(word)
        if (forms.isNotEmpty()) {
            val total = forms.sumOf { it.weight }
            return forms.groupingBy { it.tag }.fold(0.0) { sum, form -> sum + form.weight / total }
        }
        for (ending in model.endings) {
            if (!word.endsWith(ending.to)) continue
            val host = word.dropLast(ending.to.length) + ending.from
            if (model.formsOf(host).any(ending::joins)) return mapOf(ending.tag to 1.0)
        }
        return mapOf(LanguageModel.UNKNOWN_TAG to 1.0)
    }

    private class Scored(val word: String, val lexeme: Int, var score: Double)

    /** Adds up the scores of the different roles of one spelling. */
    private class Scores {
        private val byWord = HashMap<String, Scored>()

        fun add(word: String, score: Double, lexeme: Int) {
            byWord.getOrPut(word) { Scored(word, lexeme, 0.0) }.score += score
        }

        fun ranked(): Sequence<Scored> = byWord.values
            .sortedWith(compareByDescending<Scored> { it.score }.thenBy { it.word.length }.thenBy { it.word })
            .asSequence()
    }

    private companion object {
        const val MAX_FORMS_PER_WORD = 2

        /** How many sightings the less specific source is worth. */
        const val WORD_BACKOFF = 3.0
        const val TAG_BACKOFF = 5.0

        const val AGREES = 4.0
        const val DISAGREES = 0.1
        const val THING = "3sg_n"

        const val SHIFT_SKIPPED = 0.5
        const val OTHER_LETTER = 0.0001
        const val OTHER_STEM = 0.5

        /** Endings of a word that is typed in full come before most longer words that start the same. */
        const val COMPLETE_WORD = 10.0
    }
}
