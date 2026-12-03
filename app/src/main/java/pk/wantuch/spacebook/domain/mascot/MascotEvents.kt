package pk.wantuch.spacebook.domain.mascot

import pk.wantuch.spacebook.domain.model.PlayState

/**
 * Turns a change of the learner's [PlayState] into events for the mascot, so every screen that records an answer (quiz, reels, past papers,
 * Prep ...) makes Spaco react without calling it. [today] is the day number ([pk.wantuch.spacebook.domain.model.todayNumber]).
 * The list is ordered by importance (milestones first, the plain right / wrong answer last): the caller reacts to the first one.
 * A change of more than one answer at once is a load or a sync, not an answer, so it makes no answer event.
 */
object MascotEvents {
    fun diff(old: PlayState, new: PlayState, today: Int): List<MascotEvent> {
        val out = ArrayList<MascotEvent>()
        val answered = new.totalAnswered - old.totalAnswered
        if (new.level > old.level && answered == 1) out += MascotEvent.LEVEL_UP
        if (!old.answersDone(today) && new.answersDone(today) && answered == 1) out += MascotEvent.GOAL_REACHED
        if (answered == 1 && new.streakAt(today) > old.streakAt(today) && new.streakAt(today) > 0) out += MascotEvent.STREAK_KEPT
        if (answered == 1) out += if (new.totalCorrect > old.totalCorrect) MascotEvent.RIGHT_ANSWER else MascotEvent.WRONG_ANSWER
        return out
    }

    /** the facts the mascot needs from the play state */
    fun facts(base: MascotFacts, play: PlayState, today: Int): MascotFacts =
        base.copy(streak = play.streakAt(today), goalLeft = play.goalLeft(today), answeredToday = play.answeredAt(today), newUser = play.totalAnswered == 0 && play.xp == 0)
}
