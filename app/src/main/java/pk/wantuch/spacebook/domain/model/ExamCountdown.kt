package pk.wantuch.spacebook.domain.model

/** The learner's own exam date for a test (PST, CT ...), as a day number (see [todayNumber]). The date is the learner's word, never from a board. */
object ExamCountdown {
    /** a date more than this many days away is not a real countdown (probably a typing slip) */
    const val MAX_DAYS = 730

    /** whole days from [today] to [examDay]; negative when the date has passed */
    fun daysLeft(examDay: Int, today: Int): Int = examDay - today

    /** true when the date can be kept: today or later, and within [MAX_DAYS] */
    fun isValid(examDay: Int, today: Int): Boolean = daysLeft(examDay, today) in 0..MAX_DAYS

    /** the line shown on the readiness card; null when no date is kept or it passed more than a day ago */
    fun text(examDay: Int?, today: Int, test: String): String? {
        if (examDay == null) return null
        return when (val d = daysLeft(examDay, today)) {
            0 -> "$test is today. Good luck!"
            1 -> "$test is tomorrow"
            in 2..MAX_DAYS -> "$d days to $test"
            else -> null
        }
    }
}
