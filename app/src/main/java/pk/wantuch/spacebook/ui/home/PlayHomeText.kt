package pk.wantuch.spacebook.ui.home

import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.ui.components.MascotMood

private fun questions(n: Int) = if (n == 1) "1 question" else "$n questions"

private fun moreQuestionsKeep(n: Int) = if (n == 1) "1 more question keeps" else "$n more questions keep"

/**
 * What the mascot says on Home. Short, warm, never guilt: it tells what is left today and what is safe, and it names the learner only
 * when it knows the name. Pure, so the rules are tested.
 */
fun playGreeting(play: PlayState, today: Int, name: String): String {
    val first = name.trim().substringBefore(' ')
    val hello = if (first.isNotEmpty()) "Salam $first!" else "Salam!"
    val streak = play.streakAt(today)
    val left = play.goalLeft(today)
    return when {
        left == 0 && streak > 0 -> "$hello Goal reached. Your $streak-day streak is safe."
        left == 0 -> "$hello Goal reached. Well done!"
        play.totalAnswered == 0 && streak == 0 -> "$hello Answer ${questions(play.dailyGoal)} and start your first streak."
        streak == 0 -> "$hello Start a new streak: ${questions(left)} to go."
        play.freezesNeeded(today) > 0 -> "$hello A streak freeze is protecting your $streak days. Answer ${questions(left)} today."
        else -> "$hello ${moreQuestionsKeep(left)} your $streak-day streak."
    }
}

/** the mascot's face: cheering when the goal is done, sleepy when the streak is at risk with nothing learned today, otherwise smiling */
fun playMood(play: PlayState, today: Int): MascotMood = when {
    play.goalLeft(today) == 0 -> MascotMood.CHEER
    play.streakAt(today) > 0 && play.answeredAt(today) == 0 && play.lastActiveDay < today -> MascotMood.SLEEPY
    else -> MascotMood.HAPPY
}

/** the names of the three goals the learner can pick */
fun goalName(answers: Int): String = when (answers) {
    5 -> "Casual"
    10 -> "Regular"
    20 -> "Serious"
    else -> "Custom"
}
