package pk.wantuch.spacebook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.model.ExamCountdown
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.recordAnswer
import pk.wantuch.spacebook.domain.model.widgetLines

/** The exam-date countdown and the home-screen widget's words. */
class V2ExamWidgetTest {
    private val d = 20_000

    @Test fun the_countdown_reads_in_days() {
        assertEquals("30 days to PST", ExamCountdown.text(d + 30, d, "PST"))
        assertEquals("2 days to CT", ExamCountdown.text(d + 2, d, "CT"))
        assertEquals("PST is tomorrow", ExamCountdown.text(d + 1, d, "PST"))
        assertEquals("PST is today. Good luck!", ExamCountdown.text(d, d, "PST"))
    }

    @Test fun no_date_or_a_passed_date_shows_nothing() {
        assertNull(ExamCountdown.text(null, d, "PST"))
        assertNull(ExamCountdown.text(d - 1, d, "PST"))
        assertNull(ExamCountdown.text(d + ExamCountdown.MAX_DAYS + 1, d, "PST"))
    }

    @Test fun only_a_date_from_today_up_to_two_years_is_kept() {
        assertTrue(ExamCountdown.isValid(d, d))
        assertTrue(ExamCountdown.isValid(d + ExamCountdown.MAX_DAYS, d))
        assertFalse(ExamCountdown.isValid(d - 1, d))
        assertFalse(ExamCountdown.isValid(d + ExamCountdown.MAX_DAYS + 1, d))
    }

    @Test fun the_widget_asks_a_new_learner_to_start() {
        val w = widgetLines(PlayState(), d)
        assertEquals("0", w.streak)
        assertEquals("Start a streak", w.caption)
        assertEquals("10 questions to go", w.goal)
    }

    @Test fun the_widget_shows_the_streak_and_the_goal_left() {
        val s = (d - 4..d).fold(PlayState()) { a, day -> a.recordAnswer(true, day) }.let { s0 -> (1..8).fold(s0) { a, _ -> a.recordAnswer(true, d) } }
        val w = widgetLines(s, d)
        assertEquals("5", w.streak)
        assertEquals("day streak", w.caption)
        assertEquals("1 question to go", w.goal)
        val done = (1..10).fold(s) { a, _ -> a.recordAnswer(true, d) }
        assertEquals("Goal done today", widgetLines(done, d).goal)
    }
}
