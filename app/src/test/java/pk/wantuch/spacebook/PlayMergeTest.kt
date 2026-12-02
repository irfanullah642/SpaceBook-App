package pk.wantuch.spacebook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.model.GOAL_CASUAL
import pk.wantuch.spacebook.domain.model.GOAL_REGULAR
import pk.wantuch.spacebook.domain.model.GOAL_SERIOUS
import pk.wantuch.spacebook.domain.model.MAX_FREEZES
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.adoptRemoteProgress
import pk.wantuch.spacebook.domain.model.mergeWith

/** How the progress of two phones, or of a phone and the account, becomes one. */
class PlayMergeTest {
    private val a = PlayState(xp = 300, streak = 5, bestStreak = 9, lastActiveDay = 20_010, countDay = 20_010, answeredToday = 6, correctToday = 4,
        lessonDay = 20_010, chestDay = 20_009, bonusDay = 20_008, totalAnswered = 120, totalCorrect = 90, quizzes = 4, chests = 3, freezes = 1, freezesUsed = 1)
    private val b = PlayState(xp = 450, streak = 2, bestStreak = 4, lastActiveDay = 20_008, countDay = 20_008, answeredToday = 9, correctToday = 9,
        lessonDay = 20_005, chestDay = 20_008, bonusDay = 20_007, totalAnswered = 150, totalCorrect = 100, quizzes = 2, chests = 5, freezes = 2, freezesUsed = 0)

    @Test fun counters_that_only_go_up_take_the_larger_value() {
        val m = a.mergeWith(b)
        assertEquals(450, m.xp)
        assertEquals(150, m.totalAnswered)
        assertEquals(100, m.totalCorrect)
        assertEquals(4, m.quizzes)
        assertEquals(5, m.chests)
        assertEquals(9, m.bestStreak)
        assertEquals(20_010, m.lessonDay)
        assertEquals(20_009, m.chestDay)
        assertEquals(20_008, m.bonusDay)
        assertEquals(1, m.freezesUsed)
    }

    @Test fun the_phone_that_learned_last_owns_the_streak_and_the_freezes() {
        val m = a.mergeWith(b)
        assertEquals(20_010, m.lastActiveDay)
        assertEquals(5, m.streak)                       // a learned on the later day
        assertEquals(1, m.freezes)                      // b's 2 freezes are older news: a had already used one
        assertEquals(m.streak, b.mergeWith(a).streak)   // the same whichever way round
        assertEquals(m.freezes, b.mergeWith(a).freezes)
    }

    @Test fun on_the_same_last_day_the_larger_streak_and_the_fresher_freezes_win() {
        val x = a.copy(lastActiveDay = 20_010, streak = 5, freezes = 2, freezesUsed = 0)
        val y = a.copy(lastActiveDay = 20_010, streak = 7, freezes = 1, freezesUsed = 1)
        val m = x.mergeWith(y)
        assertEquals(7, m.streak)
        assertEquals(1, m.freezes)                      // y used one: it must not come back from x
        assertEquals(1, m.freezesUsed)
    }

    @Test fun the_day_counters_follow_the_later_day_or_the_larger_count_on_the_same_day() {
        val m = a.mergeWith(b)
        assertEquals(20_010, m.countDay)
        assertEquals(6, m.answeredToday)                // a's day is later: b's 9 belong to an earlier day
        assertEquals(4, m.correctToday)
        val same = a.mergeWith(a.copy(answeredToday = 8, correctToday = 7))
        assertEquals(8, same.answeredToday)
        assertEquals(7, same.correctToday)
    }

    @Test fun the_results_always_make_sense() {
        listOf(a.mergeWith(b), b.mergeWith(a), a.mergeWith(a), PlayState().mergeWith(b)).forEach { m ->
            assertTrue(m.totalCorrect <= m.totalAnswered)
            assertTrue(m.correctToday <= m.answeredToday)
            assertTrue(m.bestStreak >= m.streak)
            assertTrue(m.freezes in 0..MAX_FREEZES)
        }
        val odd = PlayState(totalAnswered = 10, totalCorrect = 10).mergeWith(PlayState(totalAnswered = 50, totalCorrect = 80))
        assertTrue(odd.totalCorrect <= odd.totalAnswered)
    }

    @Test fun merging_the_same_state_again_changes_nothing() {
        assertEquals(a, a.mergeWith(a))
        val once = a.mergeWith(b)
        assertEquals(once, once.mergeWith(b))
        assertEquals(once, once.mergeWith(a))
    }

    @Test fun a_fresh_phone_takes_everything_from_the_account() {
        val m = PlayState().mergeWith(a)
        assertEquals(a, m.copy(dailyGoal = a.dailyGoal))
    }

    @Test fun the_goal_is_the_accounts_choice_when_it_is_pulled() {
        val local = a.copy(dailyGoal = GOAL_CASUAL)
        val remote = b.copy(dailyGoal = GOAL_SERIOUS)
        assertEquals(GOAL_SERIOUS, local.mergeWith(remote, preferOtherGoal = true).dailyGoal)
        assertEquals(GOAL_CASUAL, local.mergeWith(remote).dailyGoal)
    }

    @Test fun a_guests_progress_is_kept_and_joined_to_the_account_when_they_sign_in() {
        val guest = a.copy(owner = 0)
        val adopted = adoptRemoteProgress(guest, b, uid = 7)
        assertEquals(7, adopted.owner)
        assertEquals(450, adopted.xp)
        assertEquals(5, adopted.streak)
        assertEquals(GOAL_REGULAR, adopted.dailyGoal)   // b's goal (the account's choice)
    }

    @Test fun the_same_account_merges_and_another_account_never_leaks_into_this_one() {
        val mine = adoptRemoteProgress(a.copy(owner = 7), b, uid = 7)
        assertEquals(7, mine.owner)
        assertEquals(450, mine.xp)
        // the phone held account 3's progress; account 7 signs in: it gets 7's own state, nothing of 3's
        val other = adoptRemoteProgress(a.copy(owner = 3, xp = 99_999), b, uid = 7)
        assertEquals(7, other.owner)
        assertEquals(b.xp, other.xp)
        assertEquals(b.streak, other.streak)
        assertEquals(b.totalAnswered, other.totalAnswered)
    }
}
