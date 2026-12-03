package pk.wantuch.spacebook.domain.mascot

/**
 * How a line appears while Spaco says it: a quick typewriter (letters) or word by word, and how wide his mouth is open at that moment
 * (wide on vowels, half on consonants, nearly shut on spaces and punctuation, closed when the line is complete). Pure, so it is tested.
 */
object MascotSpeech {
    const val MAX_WORDS = 8
    private const val LETTER_MS = 34L
    private const val SPACE_MS = 20L
    private const val PAUSE_MS = 80L
    private const val WORD_MS = 170L
    private const val WORD_SPACE_MS = 10L
    private const val VOWELS = "aeiouAEIOU\u0627\u0648\u06CC\u06D2"

    private fun isPause(c: Char) = c == '.' || c == '!' || c == '?' || c == ',' || c == '\u2026' || c == '\u06D4'

    /** the time it takes for the character at [i] to appear after the one before it */
    private fun cost(text: String, i: Int, byWord: Boolean): Long {
        val c = text[i]
        if (byWord) {
            return if (c == ' ') WORD_SPACE_MS else if (i == 0 || text[i - 1] == ' ') WORD_MS else 0L
        }
        return if (c == ' ') SPACE_MS else if (isPause(c)) PAUSE_MS else LETTER_MS
    }

    fun revealMillis(text: String, byWord: Boolean = false): Long {
        var t = 0L
        for (i in text.indices) t += cost(text, i, byWord)
        return t
    }

    /** how many characters are visible after [elapsedMs] */
    fun shown(text: String, elapsedMs: Long, byWord: Boolean = false): Int {
        var t = 0L
        for (i in text.indices) {
            t += cost(text, i, byWord)
            if (t > elapsedMs) return i
        }
        return text.length
    }

    /** the mouth opening 0..1 when [shown] characters are visible: 0 when nothing is said yet or the line is complete */
    fun mouthOpen(text: String, shown: Int): Float {
        if (shown <= 0 || shown >= text.length) return 0f
        val c = text[shown - 1]
        val jitter = ((shown * 31 + 7) % 10) / 10f
        return when {
            c in VOWELS -> 0.8f + 0.2f * jitter
            c.isLetter() -> 0.3f + 0.25f * jitter
            else -> 0.05f
        }
    }

    fun wordCount(text: String): Int = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
}
