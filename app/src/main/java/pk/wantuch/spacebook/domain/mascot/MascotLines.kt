package pk.wantuch.spacebook.domain.mascot

import kotlin.random.Random

/**
 * What Spaco says. Pure rules, no Android: [forScreen] picks a short line for the screen and the learner's state, [forEvent] reacts to
 * something that just happened. Tone: kind, short (one line), child-safe; a low score or a wrong answer is never blamed on the learner;
 * nothing about money, plans or prices, and no claim that any board or test body backs the app.
 *
 * To add a line: put it in the right list below (keep it under [MAX_LEN] characters; the unit test checks that and the banned words).
 */
object MascotLines {
    const val MAX_LEN = 60

    /** whole words that must never appear in a line (checked by MascotLinesTest) */
    val BANNED = listOf("official", "board", "price", "prices", "pay", "payment", "buy", "rs", "stupid", "dumb", "lazy", "fail", "failed", "idiot", "hate")

    /** all lines, for the tests (every one must pass the length and word rules) */
    fun all(): List<String> = (screenPool.values.flatten() + eventPool.values.flatten() + newUserLines + offlineLines + resultLines(90) + resultLines(60) + resultLines(10) + streakLines.map { it(5) } +
        goalLines.map { it(3) } + examLines.map { it(10, "PST") }).map { it.text }.distinct()

    private fun l(text: String, face: MascotFace = MascotFace.TALK) = MascotLine(text, face)

    private val screenPool: Map<MascotScreen, List<MascotLine>> = mapOf(
        MascotScreen.ONBOARDING to listOf(l("Swipe to see what SpaceBook has.", MascotFace.WAVE), l("Tap Skip any time.", MascotFace.HAPPY)),
        MascotScreen.LOGIN to listOf(l("Welcome back! Log in to continue.", MascotFace.WAVE), l("Forgot your password? Tap the link below.", MascotFace.THINKING)),
        MascotScreen.SIGNUP to listOf(l("A free account saves your progress.", MascotFace.HAPPY), l("Use a password you can remember.", MascotFace.THINKING)),
        MascotScreen.HOME to listOf(l("Ready to learn something small today?", MascotFace.HAPPY), l("Double tap me to ask a question.", MascotFace.WINK), l("A few answers a day build a habit.", MascotFace.HAPPY)),
        MascotScreen.LEARN to listOf(l("Pick a chapter. One step at a time.", MascotFace.HAPPY), l("Short lessons are easier to remember.", MascotFace.THINKING)),
        MascotScreen.PREP to listOf(l("Pick your test and follow the path.", MascotFace.HAPPY), l("Past papers and our own sets are labelled.", MascotFace.THINKING), l("Step by step is the best way.", MascotFace.HAPPY)),
        MascotScreen.LIBRARY to listOf(l("Books for every class are here.", MascotFace.HAPPY), l("Download a book to read it offline.", MascotFace.WINK)),
        MascotScreen.QUIZ to listOf(l("Take your time. Think first!", MascotFace.THINKING), l("Mistakes help us learn.", MascotFace.HAPPY)),
        MascotScreen.QUIZ_RESULT to listOf(l("Every quiz makes you stronger.", MascotFace.HAPPY), l("Want to try the tricky ones again?", MascotFace.WINK)),
        MascotScreen.LEAGUE to listOf(l("XP you earn this week moves you up.", MascotFace.HAPPY), l("Small steps climb the league.", MascotFace.WINK)),
        MascotScreen.STREAK to listOf(l("A streak grows one day at a time.", MascotFace.HAPPY), l("A freeze can protect a missed day.", MascotFace.THINKING)),
        MascotScreen.PAPERS to listOf(l("Past paper means an earlier real paper.", MascotFace.THINKING), l("Made by SpaceBook means our own set.", MascotFace.THINKING)),
        MascotScreen.DOWNLOADS to listOf(l("Downloaded books work without internet.", MascotFace.HAPPY), l("Large downloads are best on Wi-Fi.", MascotFace.WINK)),
        MascotScreen.READER to listOf(l("Tap a word to learn what it means.", MascotFace.THINKING), l("Rest your eyes if they feel tired.", MascotFace.SLEEPY)),
        MascotScreen.SETTINGS to listOf(l("Make the app yours here.", MascotFace.HAPPY), l("You can turn my chatter off here.", MascotFace.WINK)),
        MascotScreen.ERROR to listOf(l("Oops, that did not work. Try again?", MascotFace.WORRIED), l("Do not worry, it is not your fault.", MascotFace.SAD)),
        MascotScreen.EMPTY to listOf(l("Nothing here yet. Let us start!", MascotFace.HAPPY), l("This space is waiting for you.", MascotFace.WINK)),
        MascotScreen.OTHER to listOf(l("Double tap me if you need help.", MascotFace.WINK), l("You are doing great!", MascotFace.HAPPY)),
    )

    private val newUserLines = listOf(
        l("Hi! I am Spaco. Let us learn together.", MascotFace.WAVE), l("Welcome! Start with one small quiz.", MascotFace.HAPPY),
    )
    private val offlineLines = listOf(l("No internet. Downloaded books still work.", MascotFace.WORRIED), l("You are offline. Saved books are here.", MascotFace.WORRIED))

    private val streakLines: List<(Int) -> MascotLine> = listOf(
        { d -> l(if (d == 1) "1 day streak! Come back tomorrow." else "$d day streak! Keep it going.", MascotFace.CHEER) },
        { d -> l("Your $d-day streak is glowing!", MascotFace.HAPPY) },
    )
    private val goalLines: List<(Int) -> MascotLine> = listOf(
        { n -> l(if (n == 1) "1 answer to reach today's goal." else "$n answers to reach today's goal.", MascotFace.HAPPY) },
        { n -> l(if (n == 1) "Just 1 more for your daily goal!" else "Just $n more for your daily goal!", MascotFace.WINK) },
    )
    private val examLines: List<(Int, String) -> MascotLine> = listOf(
        { d, t -> l(when (d) { 0 -> "$t is today. Good luck!"; 1 -> "$t is tomorrow. You can do it!"; else -> "$d days to $t. Keep going!" }, MascotFace.HAPPY) },
    )

    private val eventPool: Map<MascotEvent, List<MascotLine>> = mapOf(
        MascotEvent.RIGHT_ANSWER to listOf(l("Yes! Correct!", MascotFace.CHEER), l("Well done!", MascotFace.CHEER), l("You got it!", MascotFace.HAPPY), l("Great thinking!", MascotFace.CHEER)),
        MascotEvent.WRONG_ANSWER to listOf(l("Nice try! Look at the hint.", MascotFace.HAPPY), l("Almost! Try again next time.", MascotFace.WINK), l("That one is tricky. You will get it.", MascotFace.THINKING), l("Every try teaches us something.", MascotFace.HAPPY)),
        MascotEvent.STREAK_KEPT to listOf(l("Streak kept! Super!", MascotFace.CHEER), l("Your streak is safe today!", MascotFace.CHEER)),
        MascotEvent.GOAL_REACHED to listOf(l("Daily goal reached! Hooray!", MascotFace.CHEER), l("Goal done! You are a star!", MascotFace.CHEER)),
        MascotEvent.LEVEL_UP to listOf(l("Level up! Amazing!", MascotFace.CHEER), l("New level! Keep shining!", MascotFace.CHEER)),
        MascotEvent.WENT_OFFLINE to listOf(l("No internet. Downloaded books still work.", MascotFace.WORRIED)),
        MascotEvent.BACK_ONLINE to listOf(l("Back online!", MascotFace.HAPPY)),
        MascotEvent.DOWNLOAD_DONE to listOf(l("Downloaded! It works offline now.", MascotFace.CHEER)),
        MascotEvent.COMBO to listOf(l("On fire! Keep going!", MascotFace.CHEER), l("What a run of right answers!", MascotFace.CHEER), l("You are on a roll!", MascotFace.CHEER)),
        MascotEvent.LESSON_DONE to listOf(l("Lesson done! Well done!", MascotFace.CHEER), l("Great lesson! Take a bow.", MascotFace.CHEER)),
        MascotEvent.NODE_DONE to listOf(l("New step unlocked!", MascotFace.CHEER), l("Step done! On to the next.", MascotFace.HAPPY)),
        MascotEvent.COMEBACK to listOf(l("Welcome back! I missed you.", MascotFace.WAVE), l("You are back! Let us learn.", MascotFace.WAVE)),
        MascotEvent.STREAK_RISK to listOf(l("Your streak needs you today!", MascotFace.WORRIED), l("One quick answer saves your streak.", MascotFace.WORRIED)),
        MascotEvent.EXAM_NEAR to listOf(l("Exam soon. You can do it!", MascotFace.HAPPY), l("Almost time. Small steps count.", MascotFace.HAPPY)),
    )

    /** events that are always spoken (rare and happy); the others (right/wrong answer) follow the faster gap in [MascotPacing] */
    val milestones = setOf(MascotEvent.STREAK_KEPT, MascotEvent.GOAL_REACHED, MascotEvent.LEVEL_UP, MascotEvent.DOWNLOAD_DONE, MascotEvent.COMBO, MascotEvent.LESSON_DONE,
        MascotEvent.NODE_DONE, MascotEvent.COMEBACK, MascotEvent.STREAK_RISK, MascotEvent.EXAM_NEAR)

    /** one line for the screen and state. [recent] are the lines said lately (newest last); the last one is never repeated. */
    fun forScreen(f: MascotFacts, recent: List<String>, random: Random): MascotLine {
        val candidates = ArrayList<MascotLine>()
        if (f.offline) candidates += offlineLines
        if (f.newUser && f.screen in setOf(MascotScreen.HOME, MascotScreen.LEARN, MascotScreen.PREP)) candidates += newUserLines
        val dayScreen = f.screen in setOf(MascotScreen.HOME, MascotScreen.LEARN, MascotScreen.PREP, MascotScreen.STREAK)
        if (dayScreen && !f.offline) {
            f.examDaysLeft?.takeIf { it in 0..MAX_EXAM_DAYS && f.screen == MascotScreen.PREP }?.let { d -> candidates += examLines.map { it(d, f.examName.ifBlank { "your test" }) } }
            if (f.streak > 0 && f.goalLeft != 0) candidates += streakLines.map { it(f.streak) }
            f.goalLeft?.takeIf { it > 0 && f.newUser.not() }?.let { n -> candidates += goalLines.map { it(n) } }
        }
        if (f.screen == MascotScreen.QUIZ_RESULT) candidates += resultLines(f.scorePercent)
        candidates += screenPool.getValue(f.screen)
        return choose(candidates, recent, random)
    }

    /** the result screen: kind at every score, never a blame */
    fun resultLines(score: Int?): List<MascotLine> = when {
        score == null -> emptyList()
        score >= 80 -> listOf(l("Wow, great score!", MascotFace.CHEER), l("You really know this!", MascotFace.CHEER))
        score >= 50 -> listOf(l("Good effort! A little more practice helps.", MascotFace.HAPPY), l("Nice work! Try the tricky ones again.", MascotFace.WINK))
        else -> listOf(l("Good start! Practice makes it easier.", MascotFace.HAPPY), l("This topic is tricky. We can try again.", MascotFace.HAPPY))
    }

    fun forEvent(e: MascotEvent, recent: List<String>, random: Random): MascotLine = choose(eventPool.getValue(e), recent, random)

    const val MAX_EXAM_DAYS = 365

    private fun choose(pool: List<MascotLine>, recent: List<String>, random: Random): MascotLine {
        val last = recent.lastOrNull()
        val fresh = pool.filter { it.text != last }
        // prefer something not said in the last few lines; fall back to anything but the very last
        val unseen = fresh.filter { it.text !in recent.takeLast(4) }
        val from = unseen.ifEmpty { fresh }.ifEmpty { pool }
        return from[random.nextInt(from.size)]
    }
}
