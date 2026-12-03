package pk.wantuch.spacebook.domain.model

/*
 * The rules of the Home tab (SpaceBook 2.0, "Home v3"): which words, which card and which tap. Pure, so they are unit-tested
 * (HomePlanTest); ui/home/HomeV3.kt only draws what these functions return.
 */

/** What a quest row does when it is tapped. */
enum class QuestKind { ANSWERS, LESSON, WORDS, CHEST }

/**
 * One row of "Today's quests". [progress] is 0..1 for a row with a bar (null: no bar). [tappable] is false for a row that has nothing to do
 * right now (a finished one, or a chest that is still closed).
 */
data class HomeQuest(
    val kind: QuestKind,
    val icon: String,
    val title: String,
    val note: String,
    val progress: Float?,
    val status: String,
    val done: Boolean,
    val tappable: Boolean,
)

/** The daily chest opens once today's answers goal is reached (a gift for the habit, never a lock on learning). */
fun chestUnlocked(play: PlayState, today: Int): Boolean = play.answersDone(today)

/** the four quests, in the order Home shows them */
fun homeQuests(play: PlayState, today: Int, wordsToday: Int): List<HomeQuest> {
    val answered = minOf(play.answeredAt(today), play.dailyGoal)
    val answersDone = play.answersDone(today)
    val lessonDone = play.lessonDone(today)
    val chestOpen = play.chestDone(today)
    val unlocked = chestUnlocked(play, today)
    return listOf(
        HomeQuest(
            QuestKind.ANSWERS, "🎯", "Answer ${play.dailyGoal} questions", "", (answered / play.dailyGoal.toFloat()).coerceIn(0f, 1f),
            if (answersDone) "Done" else "$answered/${play.dailyGoal}", answersDone, !answersDone,
        ),
        HomeQuest(QuestKind.LESSON, "📖", "Finish 1 lesson", "", null, if (lessonDone) "Done" else "Start", lessonDone, !lessonDone),
        HomeQuest(
            QuestKind.WORDS, "📝", "Learn new words", if (wordsToday > 0) "$wordsToday today" else "", null,
            if (wordsToday > 0) "Done" else "Open", wordsToday > 0, true,
        ),
        HomeQuest(
            QuestKind.CHEST, "🎁", "Daily chest",
            when {
                chestOpen -> "Opened today"
                unlocked -> "A gift is waiting for you"
                else -> "Reach your goal to open it"
            },
            null,
            when {
                chestOpen -> "Done"
                unlocked -> "Open"
                else -> "Locked"
            },
            chestOpen, !chestOpen && unlocked,
        ),
    )
}

/** how many quests are done, of how many */
fun questsDone(quests: List<HomeQuest>): Pair<Int, Int> = quests.count { it.done } to quests.size

/** What the big green button does. */
enum class CtaKind { CONTINUE, CHEST }

data class HomeCta(val kind: CtaKind, val title: String, val sub: String)

/**
 * The one big button. Goal reached with the chest still closed: it opens the chest (the next thing to enjoy). A learner who has not picked a
 * class yet is asked to start; everyone else continues the next lesson of their class.
 */
fun homeCta(play: PlayState, today: Int, className: String): HomeCta = when {
    chestUnlocked(play, today) && play.chestReady(today) -> HomeCta(CtaKind.CHEST, "Open your chest 🎁", "Then keep going if you like")
    className.isBlank() -> HomeCta(CtaKind.CONTINUE, if (play.totalAnswered == 0) "Start learning" else "Continue", "Choose your class and start")
    else -> HomeCta(CtaKind.CONTINUE, "Continue", "Your next lesson · $className")
}

/** One day of the week row: the weekday letter, how it looks, and whether it is today. */
data class WeekDay(val letter: String, val state: DayState, val today: Boolean)

fun homeWeek(play: PlayState, today: Int): List<WeekDay> =
    weekView(play, today).map { WeekDay(weekdayLetter(it.day), it.state, it.day == today) }

/** the small line on the right of "This week" */
fun weekCaption(play: PlayState, today: Int): String {
    val streak = play.streakAt(today)
    return if (streak > 0) "${daysText(streak)} in a row" else "Start today"
}

/** What the league card shows. */
sealed interface LeagueCard {
    /** not signed in: a kind invitation (the league needs an account, and only a nickname is ever shown) */
    data object SignIn : LeagueCard

    /** signed in but nothing to show yet (new learner, offline, or the first answers have not counted yet) */
    data class Waiting(val text: String) : LeagueCard

    data class Rank(val title: String, val rank: Int, val line: String) : LeagueCard
}

/**
 * The league card, or null when the server has switched the league off ([enabled] false). [daysLeft] is the whole days until the week ends
 * (null when unknown).
 */
fun leagueCardOf(signedIn: Boolean, enabled: Boolean, standing: LeagueStanding?, daysLeft: Int?, totalAnswered: Int): LeagueCard? = when {
    !enabled -> null
    !signedIn -> LeagueCard.SignIn
    standing == null -> LeagueCard.Waiting(if (totalAnswered == 0) "Answer your first questions to join" else "Open to see your group")
    else -> {
        val parts = buildList {
            if (standing.promoteTop > 0) add("Top ${standing.promoteTop} move up")
            if (daysLeft != null) add(if (daysLeft <= 1) "ends today" else "$daysLeft days left")
        }
        LeagueCard.Rank("${standing.tierName} league", standing.rank, parts.joinToString(" · ").ifEmpty { "${standing.size} learners" })
    }
}

/** the subtitle of the "Practise mistakes" tile */
fun mistakesTileText(inBook: Int, due: Int): String = when {
    inBook == 0 -> "Nothing yet. Good start"
    due > 0 -> "$due to review today"
    else -> "All caught up 👍"
}

/** the exam countdown card: [days] is the whole days to the date */
data class ExamCard(val title: String, val days: Int, val line: String, val readyPercent: Int?)

/**
 * The countdown card for the test the learner uses, or null when no date is kept, it was more than a day ago or it is not a real date.
 * The date is the learner's own word. [readyPercent] is the readiness percent once enough answers exist (else null).
 */
fun examCardOf(test: String, examDay: Int?, today: Int, readyPercent: Int?): ExamCard? {
    if (examDay == null) return null
    val line = ExamCountdown.text(examDay, today, test) ?: return null
    return ExamCard(test, ExamCountdown.daysLeft(examDay, today), line, readyPercent)
}

/** the words card: counts only (the Word Bank keeps the words themselves) */
fun wordsLine(today: Int, week: Int, total: Int): String = when {
    total <= 0 && today <= 0 -> "Your first words will show here."
    else -> "Today $today · This week $week · All $total"
}
