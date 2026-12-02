package pk.wantuch.spacebook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.addFreeze
import pk.wantuch.spacebook.domain.model.openLesson
import pk.wantuch.spacebook.domain.model.recordAnswer
import pk.wantuch.spacebook.domain.model.withGoal
import pk.wantuch.spacebook.ui.components.MascotMood
import pk.wantuch.spacebook.ui.home.goalName
import pk.wantuch.spacebook.ui.home.playGreeting
import pk.wantuch.spacebook.ui.home.playMood
import pk.wantuch.spacebook.ui.league.daysLeft
import pk.wantuch.spacebook.ui.league.ordinal
import pk.wantuch.spacebook.ui.play.QuizRequest
import pk.wantuch.spacebook.ui.plans.parentMessage
import java.text.SimpleDateFormat
import java.util.Locale

/** The words and small rules of the new screens: what the mascot says, the parent message, the league's labels, the quiz request. */
class V2UiTextTest {
    private val d = 20_000

    private fun learned(days: Int, upTo: Int = d - 1) = (upTo - days + 1..upTo).fold(PlayState()) { s, day -> s.recordAnswer(true, day) }

    // ---------- the mascot ----------
    @Test fun a_new_learner_is_asked_to_start_a_streak() {
        assertEquals("Salam Ali! Answer 10 questions and start your first streak.", playGreeting(PlayState(), d, "Ali Khan"))
        assertEquals("Salam! Answer 10 questions and start your first streak.", playGreeting(PlayState(), d, "  "))
        assertEquals("Salam! Answer 5 questions and start your first streak.", playGreeting(PlayState().withGoal(5), d, ""))
    }

    @Test fun a_streak_from_a_lesson_alone_is_kept_not_started_again() {
        val s = PlayState().openLesson(d)                                 // a lesson was opened today: a 1-day streak, no answers yet
        assertEquals("Salam! 10 more questions keep your 1-day streak.", playGreeting(s, d, ""))
    }

    @Test fun a_running_streak_is_kept_with_the_questions_that_are_left() {
        val s = learned(12)
        assertEquals("Salam Ali! 10 more questions keep your 12-day streak.", playGreeting(s, d, "Ali"))
        val nearly = (1..9).fold(s) { a, _ -> a.recordAnswer(true, d) }
        assertEquals("Salam Ali! 1 more question keeps your 13-day streak.", playGreeting(nearly, d, "Ali"))
    }

    @Test fun reaching_the_goal_is_celebrated_and_a_lost_streak_gets_a_fresh_start() {
        val done = (1..10).fold(learned(3)) { a, _ -> a.recordAnswer(true, d) }
        assertEquals("Salam! Goal reached. Your 4-day streak is safe.", playGreeting(done, d, ""))
        assertEquals("Salam! Start a new streak: 10 questions to go.", playGreeting(learned(3, upTo = d - 5), d, ""))
    }

    @Test fun a_freeze_is_mentioned_when_it_is_protecting_the_streak() {
        val s = learned(5, upTo = d - 2).addFreeze()
        assertEquals("Salam! A streak freeze is protecting your 5 days. Answer 10 questions today.", playGreeting(s, d, ""))
    }

    @Test fun the_mascots_face_follows_the_day() {
        assertEquals(MascotMood.HAPPY, playMood(PlayState(), d))
        assertEquals(MascotMood.SLEEPY, playMood(learned(3), d))                                  // a streak at risk, nothing learned today
        assertEquals(MascotMood.HAPPY, playMood(learned(3).recordAnswer(true, d), d))             // learning today, goal not yet reached
        assertEquals(MascotMood.CHEER, playMood((1..10).fold(learned(3)) { a, _ -> a.recordAnswer(true, d) }, d))
        assertEquals("Casual", goalName(5)); assertEquals("Regular", goalName(10)); assertEquals("Serious", goalName(20)); assertEquals("Custom", goalName(7))
    }

    // ---------- the parent message ----------
    @Test fun the_parent_message_has_the_progress_and_never_a_link_or_a_price() {
        val m = parentMessage(learned(12), d, "Class 9")
        assertTrue(m.contains("12-day streak"))
        assertTrue(m.contains("Class 9"))
        assertTrue(m.contains("Unlock"))
        assertTrue(m.contains("Google Play"))
        assertFalse(m.contains("http", ignoreCase = true))
        assertFalse(m.contains("www.", ignoreCase = true))
        assertFalse(m.contains("Rs", ignoreCase = false))
        assertFalse(m.contains("easypaisa", ignoreCase = true) || m.contains("jazzcash", ignoreCase = true))
        val fresh = parentMessage(PlayState(), d, "")
        assertTrue(fresh.contains("level 1"))
        assertTrue(fresh.contains("the next chapters"))
        assertFalse(fresh.contains("streak"))
    }

    // ---------- the league ----------
    @Test fun ranks_are_written_as_ordinals() {
        assertEquals("1st", ordinal(1)); assertEquals("2nd", ordinal(2)); assertEquals("3rd", ordinal(3)); assertEquals("4th", ordinal(4))
        assertEquals("11th", ordinal(11)); assertEquals("12th", ordinal(12)); assertEquals("13th", ordinal(13))
        assertEquals("21st", ordinal(21)); assertEquals("22nd", ordinal(22)); assertEquals("30th", ordinal(30))
    }

    @Test fun the_days_left_of_the_week_are_rounded_up_and_never_negative() {
        val ends = "2026-12-07T00:00:00+05:00"
        val endMs = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).parse(ends)!!.time
        assertEquals(1, daysLeft(ends, endMs - 1))
        assertEquals(1, daysLeft(ends, endMs - 86_400_000L))
        assertEquals(2, daysLeft(ends, endMs - 86_400_000L - 1))
        assertEquals(7, daysLeft(ends, endMs - 7 * 86_400_000L))
        assertEquals(0, daysLeft(ends, endMs))
        assertEquals(0, daysLeft(ends, endMs + 5_000))
        assertNull(daysLeft("", endMs))
        assertNull(daysLeft("not a date", endMs))
    }

    // ---------- what the next quiz should be ----------
    @Test fun a_quiz_request_is_read_once_and_then_cleared() {
        QuizRequest.subjectId = "maths9"
        QuizRequest.mistakes = true
        assertEquals("maths9" to true, QuizRequest.take())
        assertEquals(null to false, QuizRequest.take())
    }
}
