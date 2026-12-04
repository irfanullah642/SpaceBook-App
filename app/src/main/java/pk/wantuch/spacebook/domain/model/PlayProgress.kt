package pk.wantuch.spacebook.domain.model

/**
 * How the learner's progress of two phones (or of a phone and the account on the server) becomes one. Pure rules, no network.
 *
 * Every counter that only goes up takes the larger value. The phone that learned last owns the streak and the freezes in hand (a freeze
 * that one phone already used must not come back from another). The day counters follow the later day; on the same day the larger count wins.
 * The daily goal is a choice, not a counter: the account's choice wins when it is pulled.
 */
fun PlayState.mergeWith(other: PlayState, preferOtherGoal: Boolean = false): PlayState {
    val lead = when {
        other.lastActiveDay > lastActiveDay -> other
        other.lastActiveDay < lastActiveDay -> this
        else -> null                                        // learned on the same last day: the larger streak, the safer freezes
    }
    val streakNow = lead?.streak ?: maxOf(streak, other.streak)
    val freezesNow = when {
        lead != null -> lead.freezes
        other.freezesUsed > freezesUsed -> other.freezes
        other.freezesUsed < freezesUsed -> freezes
        else -> maxOf(freezes, other.freezes)
    }.coerceIn(0, MAX_FREEZES)

    val day = maxOf(countDay, other.countDay)
    val sameDay = countDay == other.countDay
    val dayOwner = if (other.countDay > countDay) other else this
    val answered = if (sameDay) maxOf(answeredToday, other.answeredToday) else dayOwner.answeredToday
    val correctDay = (if (sameDay) maxOf(correctToday, other.correctToday) else dayOwner.correctToday).coerceAtMost(answered)

    val answeredAll = maxOf(totalAnswered, other.totalAnswered)
    return copy(
        xp = maxOf(xp, other.xp),
        streak = streakNow,
        bestStreak = maxOf(bestStreak, other.bestStreak, streakNow),
        lastActiveDay = maxOf(lastActiveDay, other.lastActiveDay),
        countDay = day, answeredToday = answered, correctToday = correctDay,
        lessonDay = maxOf(lessonDay, other.lessonDay), chestDay = maxOf(chestDay, other.chestDay), bonusDay = maxOf(bonusDay, other.bonusDay),
        totalAnswered = answeredAll, totalCorrect = maxOf(totalCorrect, other.totalCorrect).coerceAtMost(answeredAll),
        quizzes = maxOf(quizzes, other.quizzes), chests = maxOf(chests, other.chests),
        dailyGoal = if (preferOtherGoal) other.dailyGoal else dailyGoal,
        freezes = freezesNow, freezesUsed = maxOf(freezesUsed, other.freezesUsed),
        subjectStats = mergeStats(subjectStats, other.subjectStats),
        days = mergeDays(days, other.days),
        seenBadges = (seenBadges + other.seenBadges).distinct(),
        challengeDay = maxOf(challengeDay, other.challengeDay),
        readChapters = (readChapters + other.readChapters).distinct().takeLast(400),
        chapterXpDay = maxOf(chapterXpDay, other.chapterXpDay),
        chapterXpToday = if (chapterXpDay == other.chapterXpDay) maxOf(chapterXpToday, other.chapterXpToday) else if (other.chapterXpDay > chapterXpDay) other.chapterXpToday else chapterXpToday,
    )
}

/** per subject the larger counts (both only go up) */
private fun mergeStats(a: Map<String, SubjectStat>, b: Map<String, SubjectStat>): Map<String, SubjectStat> =
    (a.keys + b.keys).associateWith { k -> SubjectStat(maxOf(a[k]?.answered ?: 0, b[k]?.answered ?: 0), maxOf(a[k]?.correct ?: 0, b[k]?.correct ?: 0)) }

/** per day the larger counts, the last [DAY_LOG_DAYS] days */
private fun mergeDays(a: List<DayLog>, b: List<DayLog>): List<DayLog> {
    val byDay = (a + b).groupBy { it.day }.map { (d, v) -> DayLog(d, v.maxOf { it.answered }, v.maxOf { it.correct }.coerceAtMost(v.maxOf { it.answered })) }
    val last = byDay.maxOfOrNull { it.day } ?: return emptyList()
    return byDay.filter { it.day > last - DAY_LOG_DAYS }.sortedBy { it.day }
}

/**
 * What a phone does with the progress the account holds ([remote]) once it knows who is signed in ([uid]).
 * A phone with no account yet, or with the same account, merges (a guest's progress is kept when they sign in); a phone that held
 * ANOTHER account's progress takes this account's own, so one learner's XP never lands on another.
 */
fun adoptRemoteProgress(local: PlayState, remote: PlayState, uid: Int): PlayState =
    if (local.owner == 0 || local.owner == uid) local.mergeWith(remote, preferOtherGoal = true).copy(owner = uid)
    else remote.copy(owner = uid)
