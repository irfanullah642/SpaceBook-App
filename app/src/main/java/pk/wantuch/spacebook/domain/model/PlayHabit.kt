package pk.wantuch.spacebook.domain.model

/** How one day of the last week looks on the streak screen. */
enum class DayState {
    /** learned that day (inside the running streak) */
    LEARNED,

    /** today, nothing learned yet: still to do */
    TODAY,

    /** a day before the streak, or one that was missed */
    MISSED,

    /** a day that has not come yet (never shown in the week that ends today, kept for a week that starts on a fixed weekday) */
    FUTURE,
}

/** One dot of the week: [day] is the day number, [state] how it looks. */
data class DayDot(val day: Int, val state: DayState)

/**
 * The seven days that end today, oldest first, for the streak screen. A day is LEARNED when it lies inside the running streak, that is the
 * days from `lastActiveDay - streak + 1` to `lastActiveDay` (a day a streak freeze covered also counts as part of the streak). Today is TODAY
 * until something is learned. Pure, so it is tested.
 */
fun weekView(play: PlayState, today: Int): List<DayDot> {
    val streak = play.streakAt(today)
    val last = play.lastActiveDay
    val first = last - streak + 1
    return (today - 6..today).map { d ->
        val inStreak = streak > 0 && d in first..last
        DayDot(
            d,
            when {
                inStreak -> DayState.LEARNED
                d == today -> DayState.TODAY
                d > today -> DayState.FUTURE
                else -> DayState.MISSED
            },
        )
    }
}

/** the weekday letter of a day number (day 0 was a Thursday, 1 January 1970): M T W T F S S */
fun weekdayLetter(day: Int): String = "MTWTFSS"[Math.floorMod(day + 3, 7)].toString()

/**
 * What the daily reminder says, or null when there is nothing to remind about (today's goal is done). Gentle: it says what is left and what
 * is safe, never blames. Used by the reminder job.
 */
fun goalReminderText(play: PlayState, today: Int): String? {
    val left = play.goalLeft(today)
    if (left == 0) return null
    val streak = play.streakAt(today)
    val q = if (left == 1) "1 question" else "$left questions"
    val keep = if (left == 1) "keeps" else "keep"
    return if (streak > 0) "$q $keep your $streak-day streak." else "$q to reach today's goal. A few minutes is enough."
}

/** "1 day", "3 days" */
fun daysText(n: Int): String = if (n == 1) "1 day" else "$n days"
