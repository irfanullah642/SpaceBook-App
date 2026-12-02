package pk.wantuch.spacebook.domain.model

/** What the home-screen widget shows: the streak number, a caption under it and the daily goal line. Pure, so it can be tested. */
data class WidgetLines(val streak: String, val caption: String, val goal: String)

fun widgetLines(s: PlayState, today: Int): WidgetLines {
    val streak = s.streakAt(today)
    val left = s.goalLeft(today)
    val caption = if (streak <= 0) "Start a streak" else "day streak"
    val goal = when {
        s.answersDone(today) -> "Goal done today"
        left == 1 -> "1 question to go"
        else -> "$left questions to go"
    }
    return WidgetLines(streak.toString(), caption, goal)
}
