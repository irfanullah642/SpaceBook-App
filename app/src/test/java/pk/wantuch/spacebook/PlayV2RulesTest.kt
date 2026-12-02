package pk.wantuch.spacebook

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.model.ANSWER_XP_CAP
import pk.wantuch.spacebook.domain.model.FREEZE_EVERY_DAYS
import pk.wantuch.spacebook.domain.model.GOAL_CASUAL
import pk.wantuch.spacebook.domain.model.GOAL_REGULAR
import pk.wantuch.spacebook.domain.model.GOAL_SERIOUS
import pk.wantuch.spacebook.domain.model.MAX_FREEZES
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.XP_CORRECT
import pk.wantuch.spacebook.domain.model.addFreeze
import pk.wantuch.spacebook.domain.model.recordAnswer
import pk.wantuch.spacebook.domain.model.withGoal

/** The v2 rules of the play state: a daily goal the learner picks, and streak freezes. */
class PlayV2RulesTest {
    private val d = 20_000

    private fun learnDays(from: Int, days: Int, start: PlayState = PlayState()) =
        (0 until days).fold(start) { s, i -> s.recordAnswer(true, from + i) }

    @Test fun theDefaultGoalIsRegularAndTheAnswersTaskFollowsIt() {
        val s = PlayState()
        assertEquals(GOAL_REGULAR, s.dailyGoal)
        val nine = (1..GOAL_REGULAR - 1).fold(s) { a, _ -> a.recordAnswer(true, d) }
        assertFalse(nine.answersDone(d))
        assertEquals(1, nine.goalLeft(d))
        assertTrue(nine.recordAnswer(true, d).answersDone(d))
        assertEquals(0, nine.recordAnswer(true, d).goalLeft(d))
    }

    @Test fun onlyTheThreeGoalsCanBePicked() {
        assertEquals(GOAL_CASUAL, PlayState().withGoal(GOAL_CASUAL).dailyGoal)
        assertEquals(GOAL_SERIOUS, PlayState().withGoal(GOAL_SERIOUS).dailyGoal)
        assertEquals(GOAL_REGULAR, PlayState().withGoal(7).dailyGoal)           // not a choice: ignored
        assertEquals(GOAL_SERIOUS, PlayState().withGoal(GOAL_SERIOUS).withGoal(0).dailyGoal)
        // a smaller goal finishes the answers task sooner
        assertTrue((1..GOAL_CASUAL).fold(PlayState().withGoal(GOAL_CASUAL)) { a, _ -> a.recordAnswer(true, d) }.answersDone(d))
    }

    @Test fun aFreezeCoversOneMissedDayAndIsUsedUp() {
        val three = learnDays(d, 3).addFreeze()                       // learned d, d+1, d+2
        assertEquals(1, three.freezes)
        assertEquals(3, three.streakAt(d + 3))                       // nothing learned yet today, yesterday was d+2
        assertEquals(3, three.streakAt(d + 4))                       // d+3 missed, but the freeze covers it
        assertEquals(1, three.freezesNeeded(d + 4))
        val back = three.recordAnswer(true, d + 4)
        assertEquals(4, back.streakAt(d + 4))
        assertEquals(0, back.freezes)
        assertEquals(1, back.freezesUsed)
    }

    @Test fun withoutAFreezeAMissedDayBreaksTheStreak() {
        val three = learnDays(d, 3)
        assertEquals(0, three.streakAt(d + 4))
        assertEquals(0, three.freezesNeeded(d + 4))
        assertEquals(1, three.recordAnswer(true, d + 4).streakAt(d + 4))
        assertEquals(3, three.recordAnswer(true, d + 4).bestStreak)
    }

    @Test fun twoMissedDaysNeedTwoFreezes() {
        val three = learnDays(d, 3).addFreeze()
        assertEquals(0, three.streakAt(d + 5))                       // d+3 and d+4 missed, one freeze: broken
        assertEquals(1, three.recordAnswer(true, d + 5).streakAt(d + 5))
        val two = three.addFreeze()
        assertEquals(3, two.streakAt(d + 5))
        val back = two.recordAnswer(true, d + 5)
        assertEquals(4, back.streakAt(d + 5))
        assertEquals(0, back.freezes)
        assertEquals(2, back.freezesUsed)
    }

    @Test fun everySeventhDayEarnsAFreezeAndTwoAreTheMost() {
        assertEquals(0, learnDays(d, FREEZE_EVERY_DAYS - 1).freezes)
        assertEquals(1, learnDays(d, FREEZE_EVERY_DAYS).freezes)
        assertEquals(MAX_FREEZES, learnDays(d, FREEZE_EVERY_DAYS * 2).freezes)
        assertEquals(MAX_FREEZES, learnDays(d, FREEZE_EVERY_DAYS * 3).freezes)   // the cap holds
        assertEquals(MAX_FREEZES, PlayState().addFreeze().addFreeze().addFreeze().freezes)
    }

    @Test fun learningTwiceInADayChangesNothingAboutTheStreakOrFreezes() {
        val once = learnDays(d, 2).addFreeze().recordAnswer(true, d + 2)
        val twice = once.recordAnswer(true, d + 2)
        assertEquals(once.streak, twice.streak)
        assertEquals(once.freezes, twice.freezes)
    }

    @Test fun aPhoneClockThatGoesBackDoesNotBreakTheStreak() {
        val s = learnDays(d, 3)
        val back = s.recordAnswer(true, d)                            // the date is earlier than the last learning day
        assertEquals(3, back.streak)
        assertEquals(s.lastActiveDay, back.lastActiveDay)
    }

    @Test fun xpIsPaidForTheFirstAnswersOfADayOnly() {
        val paid = (1..ANSWER_XP_CAP).fold(PlayState()) { a, _ -> a.recordAnswer(true, d) }
        assertEquals(ANSWER_XP_CAP * XP_CORRECT, paid.xp)
        val over = paid.recordAnswer(true, d)
        assertEquals(paid.xp, over.xp)                                    // no more XP today (retry farming)
        assertEquals(ANSWER_XP_CAP + 1, over.answeredAt(d))               // but the goal and the totals still count it
        assertEquals(ANSWER_XP_CAP + 1, over.totalAnswered)
        assertEquals(over.xp + XP_CORRECT, over.recordAnswer(true, d + 1).xp)   // a new day pays again
    }

    @Test fun savedStateFromBeforeV2StillLoadsWithTheDefaults() {
        val old = """{"xp":240,"streak":4,"bestStreak":6,"lastActiveDay":19999,"totalAnswered":80}"""
        val s = Json { ignoreUnknownKeys = true }.decodeFromString<PlayState>(old)
        assertEquals(240, s.xp)
        assertEquals(GOAL_REGULAR, s.dailyGoal)
        assertEquals(0, s.freezes)
        assertEquals(4, s.streakAt(20_000))
    }
}
