package com.standardspokentamil.dictionary

/** The words of the current sentence that come before the word being typed. */
data class SentenceContext(val words: List<String>) {

    companion object {
        val EMPTY = SentenceContext(emptyList())

        private const val SENTENCE_ENDS = ".?!;:\n\u2026"

        /** Reads the context from the [text] in front of the word being typed. */
        fun of(text: CharSequence): SentenceContext {
            val sentence = text.substring(text.indexOfLast { it in SENTENCE_ENDS } + 1)
            val words = sentence.split(' ', '\t', '\u00A0')
                .map { chunk -> chunk.trim { !it.isLetterOrDigit() && !isMark(it) } }
                .filter { it.isNotEmpty() }
                .map(WordNormalizer::canonical)
            return SentenceContext(words)
        }

        /** The letters directly in front of the cursor, when [text] ends in the middle or at the end of a word. */
        fun trailingWord(text: CharSequence): String {
            var start = text.length
            while (start > 0) {
                val cp = Character.codePointBefore(text, start)
                if (!WordNormalizer.isWordText(String(Character.toChars(cp)))) break
                start -= Character.charCount(cp)
            }
            return text.substring(start)
        }

        private fun isMark(c: Char): Boolean = Character.getType(c) == Character.NON_SPACING_MARK.toInt()
    }
}
