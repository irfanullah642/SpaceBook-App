package pk.wantuch.spacebook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.model.ChapterDto
import pk.wantuch.spacebook.domain.model.DayState
import pk.wantuch.spacebook.domain.model.LearnPath
import pk.wantuch.spacebook.domain.model.MistakeBook
import pk.wantuch.spacebook.domain.model.NodeState
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.ReadingPosition
import pk.wantuch.spacebook.domain.model.Readiness
import pk.wantuch.spacebook.domain.model.ReadinessBand
import pk.wantuch.spacebook.domain.model.ReadinessCalc
import pk.wantuch.spacebook.domain.model.SessionResult
import pk.wantuch.spacebook.domain.model.SubjectAttempt
import pk.wantuch.spacebook.domain.model.daysText
import pk.wantuch.spacebook.domain.model.goalReminderText
import pk.wantuch.spacebook.domain.model.recordAnswer
import pk.wantuch.spacebook.domain.model.weekView
import pk.wantuch.spacebook.domain.model.weekdayLetter

/** The new pure rules of SpaceBook 2.0: the learning path, readiness, the mistakes book, the week of the streak, the daily reminder. */
class V2DomainTest {
    // ---------- the learning path ----------
    private val chapters = listOf("Numbers", "Fractions", "Geometry", "Data").map { ChapterDto(it) }
    private fun at(chapter: Int, page: Int, count: Int) = ReadingPosition("maths", "cls5", chapter, "t", page, count, 0L)
    private fun states(nodes: List<pk.wantuch.spacebook.domain.model.PathNode>) = nodes.map { it.state }

    @Test fun a_subject_not_started_begins_at_its_first_chapter() {
        val n = LearnPath.of(chapters, null) { true }
        assertEquals(listOf(NodeState.CURRENT, NodeState.OPEN, NodeState.OPEN, NodeState.OPEN, NodeState.OPEN), states(n))   // the last is the quiz
        assertTrue(n.last().isQuiz)
        assertEquals(0, LearnPath.next(n)?.index)
        assertEquals(0 to 4, LearnPath.progress(n))
    }

    @Test fun stopping_in_the_middle_of_a_chapter_leaves_it_as_the_one_to_continue() {
        val n = LearnPath.of(chapters, at(1, 3, 10)) { true }
        assertEquals(listOf(NodeState.DONE, NodeState.CURRENT, NodeState.OPEN, NodeState.OPEN), states(n).take(4))
        assertEquals("Fractions", LearnPath.next(n)?.title)
        assertEquals(1 to 4, LearnPath.progress(n))
    }

    @Test fun stopping_on_the_last_page_finishes_the_chapter() {
        val n = LearnPath.of(chapters, at(1, 9, 10)) { true }
        assertEquals(listOf(NodeState.DONE, NodeState.DONE, NodeState.CURRENT, NodeState.OPEN), states(n).take(4))
        assertEquals(2, LearnPath.next(n)?.index)
    }

    @Test fun every_chapter_done_makes_the_quiz_the_next_step() {
        val n = LearnPath.of(chapters, at(3, 5, 6)) { true }
        assertTrue(n.dropLast(1).all { it.state == NodeState.DONE })
        assertEquals(NodeState.CURRENT, n.last().state)
        assertNull(LearnPath.next(n))
        assertEquals(4 to 4, LearnPath.progress(n))
    }

    @Test fun chapters_a_plan_does_not_open_are_locked_and_the_first_one_is_where_a_plan_is_offered() {
        val free = { i: Int -> i < 2 }
        val start = LearnPath.of(chapters, null, free)
        assertEquals(listOf(NodeState.CURRENT, NodeState.OPEN, NodeState.LOCKED, NodeState.LOCKED), states(start).take(4))
        assertEquals(2, LearnPath.firstLocked(start)?.index)
        // the learner finished the two free chapters: nothing is current, only the lock is left
        val stuck = LearnPath.of(chapters, at(1, 9, 10), free)
        assertEquals(listOf(NodeState.DONE, NodeState.DONE, NodeState.LOCKED, NodeState.LOCKED), states(stuck).take(4))
        assertNull(LearnPath.next(stuck))
        assertEquals(2, LearnPath.firstLocked(stuck)?.index)
    }

    @Test fun an_empty_subject_has_no_path_and_a_blank_title_gets_a_name() {
        assertTrue(LearnPath.of(emptyList(), null) { true }.isEmpty())
        assertEquals("Chapter 1", LearnPath.of(listOf(ChapterDto("  ")), null) { true }.first().title)
    }

    // ---------- readiness ----------
    private val now = 1_800_000_000_000L
    private val day = 86_400_000L

    @Test fun without_answers_there_is_no_score() {
        val r = ReadinessCalc.of(emptyList(), emptyList(), now)
        assertEquals(0, r.percent)
        assertFalse(r.enough)
        assertTrue(r.weak.isEmpty())
    }

    @Test fun enough_answers_give_a_score_and_a_band() {
        val r = ReadinessCalc.of(listOf(SessionResult(now - day, 40, 30)), emptyList(), now)
        assertEquals(75, r.percent)
        assertTrue(r.enough)
        assertEquals(ReadinessBand.GETTING_THERE, r.band)
        assertEquals(ReadinessBand.READY, Readiness(80, 50, true, emptyList(), emptyList()).band)
        assertEquals(ReadinessBand.NEEDS_WORK, Readiness(59, 50, true, emptyList(), emptyList()).band)
    }

    @Test fun fewer_than_the_minimum_is_not_enough_to_say() {
        val r = ReadinessCalc.of(listOf(SessionResult(now, ReadinessCalc.MIN_ANSWERS - 1, 25)), emptyList(), now)
        assertFalse(r.enough)
        assertEquals(ReadinessCalc.MIN_ANSWERS - 1, r.answered)
    }

    @Test fun newer_answers_count_more_than_old_ones() {
        val improving = ReadinessCalc.of(listOf(SessionResult(now - 120 * day, 50, 0), SessionResult(now - day, 50, 50)), emptyList(), now)
        val worsening = ReadinessCalc.of(listOf(SessionResult(now - 120 * day, 50, 50), SessionResult(now - day, 50, 0)), emptyList(), now)
        assertTrue("an old failure should weigh little: ${improving.percent}", improving.percent > 90)
        assertTrue("an old success should weigh little: ${worsening.percent}", worsening.percent < 10)
    }

    @Test fun nonsense_sessions_are_ignored() {
        val r = ReadinessCalc.of(listOf(SessionResult(now, 10, 20), SessionResult(now, 0, 0), SessionResult(now, 40, 40)), emptyList(), now)
        assertEquals(100, r.percent)
        assertEquals(40, r.answered)
    }

    @Test fun weak_subjects_are_the_lowest_with_enough_answers() {
        fun many(subject: String, n: Int, right: Int) = (0 until n).map { SubjectAttempt(subject, it < right, now - day) }
        val attempts = many("Maths", 10, 3) + many("English", 10, 9) + many("Science", 8, 4) + many("Urdu", 3, 0) + many("History", 10, 5)
        val r = ReadinessCalc.of(emptyList(), attempts, now)
        // lowest first (a tie by name), Urdu has too few answers to judge, English is strong, at most 3
        assertEquals(listOf("Maths", "History", "Science"), r.weak)
        assertEquals(30, r.subjects.first { it.subject == "Maths" }.percent)
        assertEquals(90, r.subjects.first { it.subject == "English" }.percent)
    }

    @Test fun single_answers_give_the_overall_score_when_there_are_no_sessions() {
        val attempts = (0 until 40).map { SubjectAttempt("Maths", it % 2 == 0, now) }
        val r = ReadinessCalc.of(emptyList(), attempts, now)
        assertEquals(50, r.percent)
        assertTrue(r.enough)
    }

    // ---------- the mistakes book ----------
    @Test fun a_wrong_answer_comes_back_tomorrow_and_then_after_longer_gaps() {
        var b = MistakeBook().wrong(7, "maths", today = 100)
        assertEquals(0, b.dueCount(100))
        assertEquals(listOf(7), b.due(101).map { it.id })
        b = b.right(7, 101)                       // box 1: due in 3 days
        assertEquals(0, b.dueCount(103))
        assertEquals(1, b.dueCount(104))
        b = b.right(7, 104)                       // box 2: due in 7 days
        assertEquals(0, b.dueCount(110))
        assertEquals(1, b.dueCount(111))
        b = b.right(7, 111)                       // the last step: mastered, it leaves the book
        assertTrue(b.items.isEmpty())
    }

    @Test fun answering_wrong_again_starts_the_question_over() {
        var b = MistakeBook().wrong(7, "maths", 100).right(7, 101)
        assertEquals(1, b.items.single().box)
        b = b.wrong(7, "maths", 105)
        assertEquals(1, b.items.size)
        assertEquals(0, b.items.single().box)
        assertEquals(106, b.items.single().due)
    }

    @Test fun a_right_answer_to_a_question_not_in_the_book_adds_nothing() {
        val b = MistakeBook().right(3, 100)
        assertTrue(b.items.isEmpty())
        assertEquals(b, b.right(99, 100))
    }

    @Test fun the_due_list_is_oldest_first_and_limited_and_the_book_is_capped() {
        val b = MistakeBook().wrong(5, "a", 10).wrong(2, "a", 8).wrong(9, "a", 9)
        assertEquals(listOf(2, 9, 5), b.due(100).map { it.id })
        assertEquals(listOf(2, 9), b.due(100, limit = 2).map { it.id })
        var big = MistakeBook()
        for (i in 0 until MistakeBook.MAX_ITEMS + 25) big = big.wrong(i, "a", 1)
        assertEquals(MistakeBook.MAX_ITEMS, big.items.size)
        assertNotNull(big.items.firstOrNull { it.id == MistakeBook.MAX_ITEMS + 24 })   // the newest are kept
    }

    @Test fun mistakes_can_be_practised_at_once_with_the_ones_due_first() {
        val b = MistakeBook().wrong(5, "a", 100).wrong(2, "a", 98)         // due 101 and 99
        assertEquals(0, b.dueCount(98))
        assertEquals(listOf(2, 5), b.toPractise(98, 5).map { it.id })      // none is due yet: the soonest first
        assertEquals(listOf(2), b.toPractise(99, 5).map { it.id })         // one is due: only the due ones
        assertEquals(listOf(2, 5), b.toPractise(200, 5).map { it.id })
        assertEquals(listOf(2), b.toPractise(98, 1).map { it.id })
        assertTrue(MistakeBook().toPractise(100, 5).isEmpty())
    }

    @Test fun days_are_counted_in_the_singular_and_the_plural() {
        assertEquals("0 days", daysText(0)); assertEquals("1 day", daysText(1)); assertEquals("12 days", daysText(12))
    }

    // ---------- the week on the streak screen ----------
    private val d = 20_000

    @Test fun a_fresh_learner_has_only_today_to_do() {
        val w = weekView(PlayState(), d)
        assertEquals(7, w.size)
        assertEquals(DayState.TODAY, w.last().state)
        assertTrue(w.dropLast(1).all { it.state == DayState.MISSED })
        assertEquals(d - 6, w.first().day)
    }

    @Test fun the_days_of_the_running_streak_are_learned() {
        var s = PlayState()
        for (i in -2..0) s = s.recordAnswer(true, d + i)
        val w = weekView(s, d)
        assertEquals(listOf(DayState.MISSED, DayState.MISSED, DayState.MISSED, DayState.MISSED, DayState.LEARNED, DayState.LEARNED, DayState.LEARNED), w.map { it.state })
    }

    @Test fun a_streak_alive_through_yesterday_still_shows_today_to_do() {
        var s = PlayState()
        for (i in -3..-1) s = s.recordAnswer(true, d + i)
        val w = weekView(s, d)
        assertEquals(DayState.TODAY, w.last().state)
        assertEquals(listOf(DayState.LEARNED, DayState.LEARNED, DayState.LEARNED), w.map { it.state }.subList(3, 6))
    }

    @Test fun the_weekday_letters_follow_the_calendar() {
        assertEquals("T", weekdayLetter(0))       // 1 January 1970 was a Thursday
        assertEquals("M", weekdayLetter(4))
        assertEquals("S", weekdayLetter(10))      // a Sunday
        assertEquals("T", weekdayLetter(7))
        assertEquals("M", weekdayLetter(-3))      // before 1970 too
    }

    // ---------- the daily reminder ----------
    @Test fun the_reminder_says_what_is_left_and_is_silent_once_the_goal_is_reached() {
        val none = PlayState()
        assertEquals("10 questions to reach today's goal. A few minutes is enough.", goalReminderText(none, d))
        var s = PlayState()
        for (i in -3..-1) s = s.recordAnswer(true, d + i)
        assertEquals("10 questions keep your 3-day streak.", goalReminderText(s, d))
        val done = (1..10).fold(s) { a, _ -> a.recordAnswer(true, d) }
        assertNull(goalReminderText(done, d))
        val one = (1..9).fold(s) { a, _ -> a.recordAnswer(true, d) }
        assertEquals("1 question keeps your 4-day streak.", goalReminderText(one, d))
    }
}
