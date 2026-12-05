package pk.wantuch.spacebook.domain.model

/*
 * The rules of the Home tab (SpaceBook 2.0, "Home v3"): which words, which card and which tap. Pure, so they are unit-tested
 * (HomePlanTest); ui/home/HomeV3.kt only draws what these functions return.
 */

/** What a quest row does when it is tapped. */
enum class QuestKind { ANSWERS, LESSON, CHEST }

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

/** the three quests, in the order Home shows them (short words: a child reads them in a glance; the words quest lives in "More") */
fun homeQuests(play: PlayState, today: Int): List<HomeQuest> {
    val answered = minOf(play.answeredAt(today), play.dailyGoal)
    val answersDone = play.answersDone(today)
    val lessonDone = play.lessonDone(today)
    val chestOpen = play.chestDone(today)
    val unlocked = chestUnlocked(play, today)
    return listOf(
        HomeQuest(
            QuestKind.ANSWERS, "🎯", "${play.dailyGoal} questions", "", (answered / play.dailyGoal.toFloat()).coerceIn(0f, 1f),
            if (answersDone) "Done" else "$answered/${play.dailyGoal}", answersDone, !answersDone,
        ),
        HomeQuest(QuestKind.LESSON, "📖", "1 lesson", "", null, if (lessonDone) "Done" else "Go", lessonDone, !lessonDone),
        HomeQuest(QuestKind.CHEST, "🎁", "Chest", "", null, if (chestOpen) "Done" else if (unlocked) "Open" else "Locked", chestOpen, !chestOpen && unlocked),
    )
}

/** how many quests are done, of how many */
fun questsDone(quests: List<HomeQuest>): Pair<Int, Int> = quests.count { it.done } to quests.size

/** What the big green button does. The chest is no longer a button: it is a small chip beside it (Home v5), so the button always means learning. */
enum class CtaKind { CONTINUE, PREP, QUIZ }

data class HomeCta(val kind: CtaKind, val title: String, val sub: String)

/** a test within this many days comes first: the big button then goes to Prep */
const val PREP_FIRST_DAYS = 30

/**
 * The one big button, chosen for the learner: Prep when the learner's test is [PREP_FIRST_DAYS] days away or less; else the book where they
 * stopped ([reading], "English · Unit 4"); else today's questions (a class is chosen and the goal is open); else their class, else "pick
 * your class". Words are short on purpose.
 */
fun homeCta(play: PlayState, today: Int, className: String, reading: String, exam: ExamCard?): HomeCta = when {
    exam != null && exam.days in 0..PREP_FIRST_DAYS ->
        HomeCta(CtaKind.PREP, "Continue ${exam.title}", when (exam.days) { 0 -> "Test day. Good luck!"; 1 -> "Tomorrow"; else -> "${exam.days} days to go" })
    reading.isNotBlank() -> HomeCta(CtaKind.CONTINUE, "Continue", reading)
    className.isBlank() -> HomeCta(CtaKind.CONTINUE, if (play.totalAnswered == 0) "Start" else "Continue", "Pick your class")
    !play.answersDone(today) -> HomeCta(CtaKind.QUIZ, "Today's questions", "${play.goalLeft(today)} to go")
    else -> HomeCta(CtaKind.CONTINUE, "Continue", className)
}

/** the chest chip beside the big button: true only when the goal is reached and the chest is still closed */
fun chestChip(play: PlayState, today: Int): Boolean = chestUnlocked(play, today) && play.chestReady(today)

/** a learner with no answers and no book yet sees the three first steps instead of empty cards */
fun isNewLearner(play: PlayState, hasRead: Boolean): Boolean = play.totalAnswered == 0 && !hasRead

data class StartStep(val no: Int, val title: String, val done: Boolean)

/** the 3-step start of a new learner: pick the class, read one chapter, answer first questions (a step is done once its fact is true) */
fun startSteps(className: String, hasRead: Boolean, totalAnswered: Int): List<StartStep> = listOf(
    StartStep(1, "Pick your class", className.isNotBlank()),
    StartStep(2, "Read your first chapter", hasRead),
    StartStep(3, "Answer your first questions", totalAnswered > 0),
)

/** a subject needs work when it has at least [MIN_WEAK_ANSWERS] answers and fewer than [WEAK_BELOW] percent right; the weakest one wins */
const val MIN_WEAK_ANSWERS = 5
const val WEAK_BELOW = 75

fun weakSubject(play: PlayState): String? = play.subjectStats.entries
    .filter { (id, s) -> id.isNotBlank() && s.answered >= MIN_WEAK_ANSWERS && s.correct * 100 / s.answered < WEAK_BELOW }
    .sortedWith(compareBy({ it.value.correct * 100 / it.value.answered }, { it.key }))
    .firstOrNull()?.key

/** What a row of "My tests" opens. */
enum class TestRowKind { PREP, CLASS_TEST, CHALLENGE, WEAK }

data class HomeTestRow(val kind: TestRowKind, val icon: String, val title: String, val sub: String, val badge: String = "")

private fun daysSub(days: Int) = when { days <= 0 -> "Test day"; days == 1 -> "Tomorrow"; else -> "$days days to go" }

/**
 * "My tests", the star of Home: at most four rows, each with one job. [exam] is the countdown card (null: no date set), [prepTitle] the test
 * path the learner started (null: none), [weakName] the name of the weakest subject (null: none yet), [dueMistakes] the mistakes due today.
 */
fun homeTestRows(exam: ExamCard?, prepTitle: String?, className: String, play: PlayState, today: Int, weakName: String?, dueMistakes: Int): List<HomeTestRow> = buildList {
    when {
        exam != null -> add(HomeTestRow(TestRowKind.PREP, "🎯", "${exam.title} test", daysSub(exam.days), exam.readyPercent?.let { "$it%" }.orEmpty()))
        prepTitle != null -> add(HomeTestRow(TestRowKind.PREP, "🎯", "$prepTitle test", "Continue your path"))
        else -> add(HomeTestRow(TestRowKind.PREP, "🎯", "Test prep", "Pick your test"))
    }
    add(HomeTestRow(TestRowKind.CLASS_TEST, "📘", if (className.isBlank()) "Class tests" else "$className tests", "Class and subject tests"))
    add(HomeTestRow(TestRowKind.CHALLENGE, "🧩", "Daily challenge", if (play.challengeDone(today)) "Done ✓" else "+15 XP"))
    if (weakName != null) add(HomeTestRow(TestRowKind.WEAK, "🛠", "Practise $weakName", "Needs work", if (dueMistakes > 0) "$dueMistakes mistakes" else ""))
    else if (dueMistakes > 0) add(HomeTestRow(TestRowKind.WEAK, "🛠", "Fix your mistakes", "$dueMistakes due today"))
}

/** the one short line above the big button: kind, never a reproach */
fun homeSay(play: PlayState, today: Int, exam: ExamCard?): String {
    val left = play.goalLeft(today)
    val streak = play.streakAt(today)
    return when {
        left == 0 -> "Goal done. Well done!"
        exam != null && exam.days in 2..PREP_FIRST_DAYS -> "${exam.days} days to ${exam.title}."
        play.totalAnswered == 0 && streak == 0 -> "Salam! Let's begin."
        streak > 0 -> if (left == 1) "1 more keeps your streak." else "$left more keep your streak."
        else -> "$left more for today's goal."
    }
}

/** the small grey text on the closed "More" row: the two things most worth knowing (test, league, mistakes), or empty */
fun moreHint(exam: ExamCard?, league: LeagueCard?, dueMistakes: Int): String = listOfNotNull(
    exam?.let { if (it.days >= 2) "${it.title} in ${it.days} days" else if (it.days == 1) "${it.title} tomorrow" else "${it.title} today" },
    (league as? LeagueCard.Rank)?.let { "League #${it.rank}" },
    if (dueMistakes > 0) (if (dueMistakes == 1) "1 mistake" else "$dueMistakes mistakes") else null,
).take(2).joinToString(" · ")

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
