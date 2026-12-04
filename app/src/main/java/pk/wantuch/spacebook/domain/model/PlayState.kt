package pk.wantuch.spacebook.domain.model

import kotlinx.serialization.Serializable

const val LEVEL_XP = 150
const val XP_CORRECT = 10
const val XP_TRY = 2
const val XP_STAR = 5
const val XP_MISSION = 50
/** XP is paid for the first answers of a day only; later ones still count for the goal and the totals (stops XP farming by retrying) */
const val ANSWER_XP_CAP = 100

/** the daily goal a learner picks: answers a day (Casual / Regular / Serious) */
const val GOAL_CASUAL = 5
const val GOAL_REGULAR = 10
const val GOAL_SERIOUS = 20
val GOAL_CHOICES = listOf(GOAL_CASUAL, GOAL_REGULAR, GOAL_SERIOUS)

/** a streak freeze covers one missed day; one is earned every [FREEZE_EVERY_DAYS] days of streak, at most [MAX_FREEZES] are kept */
const val MAX_FREEZES = 2
const val FREEZE_EVERY_DAYS = 7

/**
 * Everything the Home "play" side remembers on this phone: XP, the daily streak, today's mission, the daily chest.
 * Days are whole local days (see [todayNumber]). All the rules are the pure functions below, so they can be tested.
 */
@Serializable
data class PlayState(
    val xp: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    /** the last day something was learned (an answer, a lesson, the chest) */
    val lastActiveDay: Int = -1,
    val countDay: Int = -1,
    val answeredToday: Int = 0,
    val correctToday: Int = 0,
    val lessonDay: Int = -1,
    val chestDay: Int = -1,
    val bonusDay: Int = -1,
    val totalAnswered: Int = 0,
    val totalCorrect: Int = 0,
    val quizzes: Int = 0,
    val chests: Int = 0,
    /** answers a day the learner wants to reach (one of [GOAL_CHOICES]); also the mission's answers task */
    val dailyGoal: Int = GOAL_REGULAR,
    /** streak freezes in hand, and how many have been used in all */
    val freezes: Int = 0,
    val freezesUsed: Int = 0,
    /** the account this progress belongs to (0: nobody signed in yet); kept on the phone, never sent to the server */
    val owner: Int = 0,
    /** right and total answers per subject id (cls9-math ...): the crowns of a subject (see [crownsOf]) */
    val subjectStats: Map<String, SubjectStat> = emptyMap(),
    /** answers of the last [DAY_LOG_DAYS] days, for the weekly report (a day appears once) */
    val days: List<DayLog> = emptyList(),
    /** the badges the learner has already been shown as new (names of [Badge]) */
    val seenBadges: List<String> = emptyList(),
    /** the last day the daily challenge was answered */
    val challengeDay: Int = -1,
    /** chapters that already paid reading XP ("subjectId:index"), and how many paid today */
    val readChapters: List<String> = emptyList(),
    val chapterXpDay: Int = -1,
    val chapterXpToday: Int = 0,
) {
    val level get() = xp / LEVEL_XP + 1
    val levelProgress get() = (xp % LEVEL_XP) / LEVEL_XP.toFloat()

    /** The streak as the student sees it today: a streak that missed yesterday has ended. */
    fun streakAt(today: Int): Int {
        if (lastActiveDay < 0) return 0
        val missed = today - lastActiveDay - 1   // whole days without learning, today not counted
        return if (missed <= 0 || missed <= freezes) streak else 0
    }

    /** how many freezes the next answer will use up (0 when the streak is not at risk) */
    fun freezesNeeded(today: Int): Int = if (lastActiveDay < 0) 0 else (today - lastActiveDay - 1).coerceAtLeast(0).takeIf { it <= freezes } ?: 0

    fun goalLeft(today: Int) = (dailyGoal - answeredAt(today)).coerceAtLeast(0)

    fun answeredAt(today: Int) = if (countDay == today) answeredToday else 0
    fun correctAt(today: Int) = if (countDay == today) correctToday else 0

    fun answersDone(today: Int) = answeredAt(today) >= dailyGoal
    fun lessonDone(today: Int) = lessonDay == today
    fun chestDone(today: Int) = chestDay == today
    fun missionDone(today: Int) = listOf(answersDone(today), lessonDone(today), chestDone(today)).count { it }
    fun chestReady(today: Int) = chestDay != today

    val badges: List<Badge> get() = Badge.entries.filter { it.earned(this) }

    /** badges earned that the learner has not been shown yet (a "new badge" cheer) */
    val newBadges: List<Badge> get() = badges.filter { it.name !in seenBadges }

    fun accuracy(): Int = if (totalAnswered == 0) 0 else totalCorrect * 100 / totalAnswered

    /** the most crowns any subject has */
    fun bestCrowns(): Int = subjectStats.values.maxOfOrNull { crownsOf(it) } ?: 0

    fun challengeDone(today: Int) = challengeDay == today
}

/** right and total answers in one subject */
@Serializable
data class SubjectStat(val answered: Int = 0, val correct: Int = 0)

/** the answers of one day (see [PlayState.days]) */
@Serializable
data class DayLog(val day: Int, val answered: Int = 0, val correct: Int = 0)

const val DAY_LOG_DAYS = 28
const val MAX_CROWNS = 5
const val XP_CHAPTER = 20
const val CHAPTER_XP_PER_DAY = 3
const val XP_CHALLENGE = 15

/** right answers needed for the 1st to 5th crown of a subject */
val CROWN_STEPS = listOf(10, 30, 60, 120, 200)

/**
 * The crowns of a subject, 0 to [MAX_CROWNS]: one for each step of right answers reached ([CROWN_STEPS]). A learner who guesses (under 60 percent right)
 * stops at 2 crowns until their accuracy improves, so crowns say "learned", not only "tried".
 */
fun crownsOf(s: SubjectStat): Int {
    val byCount = CROWN_STEPS.count { s.correct >= it }
    val accuracy = if (s.answered == 0) 0 else s.correct * 100 / s.answered
    return if (accuracy < 60) minOf(byCount, 2) else byCount
}

/** right answers still needed for the next crown, or 0 at the top */
fun nextCrownIn(s: SubjectStat): Int = CROWN_STEPS.firstOrNull { s.correct < it }?.minus(s.correct) ?: 0

enum class Badge(val emoji: String, val title: String, val hint: String, val earned: (PlayState) -> Boolean) {
    FirstAnswer("🌱", "First step", "Answer a question", { it.totalAnswered >= 1 }),
    Sharp("🎯", "Sharp mind", "Get 25 answers right", { it.totalCorrect >= 25 }),
    Hundred("💯", "Hundred club", "Answer 100 questions", { it.totalAnswered >= 100 }),
    FiveHundred("🌟", "Five hundred", "Answer 500 questions", { it.totalAnswered >= 500 }),
    Thousand("🏅", "One thousand", "Answer 1000 questions", { it.totalAnswered >= 1000 }),
    EagleEye("🦅", "Eagle eye", "90 percent right after 50 answers", { it.totalAnswered >= 50 && it.accuracy() >= 90 }),
    Streak3("🔥", "On fire", "Learn 3 days in a row", { it.bestStreak >= 3 }),
    Streak7("🏆", "Week champion", "Learn 7 days in a row", { it.bestStreak >= 7 }),
    Streak14("⚡", "Two weeks strong", "Learn 14 days in a row", { it.bestStreak >= 14 }),
    Streak30("🌙", "Month master", "Learn 30 days in a row", { it.bestStreak >= 30 }),
    Streak100("👑", "Hundred days", "Learn 100 days in a row", { it.bestStreak >= 100 }),
    Saved("🧊", "Saved by a freeze", "Let a streak freeze save your streak", { it.freezesUsed >= 1 }),
    Chest("🎁", "Treasure hunter", "Open 5 daily chests", { it.chests >= 5 }),
    Quizzer("🧠", "Quiz lover", "Finish 10 quizzes", { it.quizzes >= 10 }),
    Crown1("🥇", "First crown", "Earn a crown in a subject", { it.bestCrowns() >= 1 }),
    Crown3("🥈", "Three crowns", "Earn 3 crowns in a subject", { it.bestCrowns() >= 3 }),
    Crown5("💎", "Subject master", "Earn all 5 crowns in a subject", { it.bestCrowns() >= MAX_CROWNS }),
    Reader("📚", "Bookworm", "Finish reading 10 chapters", { it.readChapters.size >= 10 }),
    Challenger("🧩", "Daily challenger", "Answer the daily challenge", { it.challengeDay >= 0 }),
    Level5("🚀", "Level 5", "Reach level 5", { it.level >= 5 }),
    Level10("🛰️", "Level 10", "Reach level 10", { it.level >= 10 }),
    Level20("🌌", "Level 20", "Reach level 20", { it.level >= 20 }),
}

/** Whole local days since 1970; changes at the phone's midnight. */
fun todayNumber(nowMillis: Long = System.currentTimeMillis(), zoneOffsetMillis: Int = java.util.TimeZone.getDefault().getOffset(nowMillis)): Int =
    ((nowMillis + zoneOffsetMillis) / 86_400_000L).toInt()

/** What the daily chest holds: more for a longer streak, a little different each day. */
fun chestReward(streak: Int, today: Int) = 25 + 5 * minOf(streak, 10) + (today % 5) * 3

private fun PlayState.active(today: Int): PlayState = when {
    lastActiveDay >= today -> this   // today again, or the phone's clock went back: nothing changes
    lastActiveDay >= 0 && today - lastActiveDay - 1 <= freezes -> {   // the next day, or a gap the freezes cover
        val missed = today - lastActiveDay - 1
        val next = streak + 1
        copy(streak = next, bestStreak = maxOf(bestStreak, next), lastActiveDay = today, freezes = freezes - missed, freezesUsed = freezesUsed + missed)
            .let { if (next % FREEZE_EVERY_DAYS == 0) it.addFreeze() else it }
    }
    else -> copy(streak = 1, bestStreak = maxOf(bestStreak, 1), lastActiveDay = today)
}

/** one more streak freeze (a reward or a purchase), never above [MAX_FREEZES] */
fun PlayState.addFreeze(): PlayState = copy(freezes = minOf(MAX_FREEZES, freezes + 1))

/** the learner's daily goal; a number that is not one of [GOAL_CHOICES] is ignored */
fun PlayState.withGoal(answers: Int): PlayState = if (answers in GOAL_CHOICES) copy(dailyGoal = answers) else this

private fun PlayState.rollDay(today: Int) = if (countDay == today) this else copy(countDay = today, answeredToday = 0, correctToday = 0)

/** the three mission tasks done on one day pay a bonus, once */
private fun PlayState.settle(today: Int) =
    if (missionDone(today) == 3 && bonusDay != today) copy(bonusDay = today, xp = xp + XP_MISSION) else this

fun PlayState.recordAnswer(correct: Boolean, today: Int, xpCap: Int = ANSWER_XP_CAP, subjectId: String = ""): PlayState = rollDay(today).active(today).let {
    val gain = if (it.answeredToday >= xpCap) 0 else if (correct) XP_CORRECT else XP_TRY
    it.copy(
        xp = it.xp + gain,
        answeredToday = it.answeredToday + 1, correctToday = it.correctToday + if (correct) 1 else 0,
        totalAnswered = it.totalAnswered + 1, totalCorrect = it.totalCorrect + if (correct) 1 else 0,
        subjectStats = if (subjectId.isBlank()) it.subjectStats else it.subjectStats + (subjectId to it.subjectStats[subjectId].let { s ->
            SubjectStat((s?.answered ?: 0) + 1, (s?.correct ?: 0) + if (correct) 1 else 0)
        }),
        days = it.days.logAnswer(today, correct),
    ).settle(today)
}

/** one more answer on [today] in the day log, which keeps the last [DAY_LOG_DAYS] days */
fun List<DayLog>.logAnswer(today: Int, correct: Boolean): List<DayLog> {
    val old = firstOrNull { it.day == today }
    val now = DayLog(today, (old?.answered ?: 0) + 1, (old?.correct ?: 0) + if (correct) 1 else 0)
    return (filterNot { it.day == today } + now).filter { it.day > today - DAY_LOG_DAYS }.sortedBy { it.day }
}

/** the badges are now shown as seen (after the "new badge" cheer) */
fun PlayState.markBadgesSeen(): PlayState = copy(seenBadges = badges.map { it.name })

/**
 * Reading XP: a chapter the learner has finished pays [XP_CHAPTER] once. At most [CHAPTER_XP_PER_DAY] pay on one day (so opening the Learn tab for the first
 * time on an old account does not hand out a heap of XP); the others are only remembered as read, and the badge counts them.
 * @return the new state and the XP paid
 */
fun PlayState.creditChapters(keys: List<String>, today: Int): Pair<PlayState, Int> {
    val fresh = keys.filter { it !in readChapters }.distinct()
    if (fresh.isEmpty()) return this to 0
    val paidToday = if (chapterXpDay == today) chapterXpToday else 0
    val pay = minOf(fresh.size, (CHAPTER_XP_PER_DAY - paidToday).coerceAtLeast(0))
    val xpNow = pay * XP_CHAPTER
    return copy(readChapters = (readChapters + fresh).takeLast(400), chapterXpDay = today, chapterXpToday = paidToday + pay, xp = xp + xpNow).settle(today) to xpNow
}

/** the daily challenge: one question a day for a bonus; the answer counts like any answer */
fun PlayState.completeChallenge(correct: Boolean, today: Int, subjectId: String = "", xpCap: Int = ANSWER_XP_CAP): PlayState =
    if (challengeDay == today) this
    else recordAnswer(correct, today, xpCap, subjectId).let { it.copy(challengeDay = today, xp = it.xp + if (correct) XP_CHALLENGE else 0) }

/** a finished Quick Quiz: a little XP for every right answer, a bonus when all were right */
fun PlayState.finishQuiz(correct: Int, total: Int, today: Int): PlayState =
    copy(quizzes = quizzes + 1, xp = xp + correct * XP_STAR + if (total > 0 && correct == total) 10 else 0).settle(today)

fun PlayState.openLesson(today: Int): PlayState = if (lessonDay == today) this else active(today).copy(lessonDay = today).settle(today)

/** @return the new state and the XP the chest held (0 when today's chest was already open) */
fun PlayState.openChest(today: Int): Pair<PlayState, Int> {
    if (chestDay == today) return this to 0
    val reward = chestReward(active(today).streak, today)
    return active(today).copy(chestDay = today, chests = chests + 1, xp = xp + reward).settle(today) to reward
}
