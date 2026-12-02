package pk.wantuch.spacebook.domain.model

/**
 * The key a sentence's stored translation is filed under: the website's SBSentKey.key (public/js/sb_sentkey.js), a cyrb53 hash in base 36
 * of the text's letters and digits in lower case. The same text gives the same key here, on the website and in the build tools.
 */
object SentKey {
    fun norm(s: String?): String = (s ?: "").lowercase().filter { it in 'a'..'z' || it in '0'..'9' }

    fun key(text: String?): String {
        val n = norm(text)
        if (n.isEmpty()) return ""
        var h1 = 0xdeadbeef.toInt()
        var h2 = 0x41c6ce57
        for (c in n) {
            h1 = (h1 xor c.code) * 2654435761L.toInt()
            h2 = (h2 xor c.code) * 1597334677
        }
        h1 = ((h1 xor (h1 ushr 16)) * 2246822507L.toInt()) xor ((h2 xor (h2 ushr 13)) * 3266489909L.toInt())
        h2 = ((h2 xor (h2 ushr 16)) * 2246822507L.toInt()) xor ((h1 xor (h1 ushr 13)) * 3266489909L.toInt())
        val v = 4294967296L * (2097151 and h2).toLong() + (h1.toLong() and 0xffffffffL)
        return v.toString(36)
    }
}

/** Text of a question bank MCQ that does not need a screen. */
object QuestionText {
    /** some book MCQs repeat their options ("○ 2 ○ 3") in the question: only the question is shown */
    fun stem(q: String?): String = (q ?: "").replace(Regex("""\s*○[\s\S]*$"""), "")
}
