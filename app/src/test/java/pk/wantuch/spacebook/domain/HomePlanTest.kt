package pk.wantuch.spacebook.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.model.CtaKind
import pk.wantuch.spacebook.domain.model.LeagueCard
import pk.wantuch.spacebook.domain.model.LeagueStanding
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.QuestKind
import pk.wantuch.spacebook.domain.model.chestUnlocked
import pk.wantuch.spacebook.domain.model.examCardOf
import pk.wantuch.spacebook.domain.model.homeCta
import pk.wantuch.spacebook.domain.model.homeQuests
import pk.wantuch.spacebook.domain.model.homeSay
import pk.wantuch.spacebook.domain.model.TestRowKind
import pk.wantuch.spacebook.domain.model.SubjectStat
import pk.wantuch.spacebook.domain.model.chestChip
import pk.wantuch.spacebook.domain.model.homeTestRows
import pk.wantuch.spacebook.domain.model.isNewLearner
import pk.wantuch.spacebook.domain.model.startSteps
import pk.wantuch.spacebook.domain.model.weakSubject
import pk.wantuch.spacebook.domain.model.moreHint
import pk.wantuch.spacebook.domain.model.leagueCardOf
import pk.wantuch.spacebook.domain.model.openChest
import pk.wantuch.spacebook.domain.model.openLesson
import pk.wantuch.spacebook.domain.model.questsDone
import pk.wantuch.spacebook.domain.model.recordAnswer

/** The rules of the Home tab (domain/model/HomePlan.kt): quests and their taps, the big button, the week, the league and exam cards. */
class HomePlanTest {
    private val d = 20_000
    private fun answered(n: Int, s: PlayState = PlayState(), day: Int = d) = (1..n).fold(s) { a, _ -> a.recordAnswer(true, day) }
    private val standing = LeagueStanding(week = 1, endsAt = "", tier = 2, tierName = "Silver", rank = 3, size = 30, promoteTop = 5, demoteBottom = 3, members = emptyList())

    private val exam14 = examCardOf("PST", d + 14, d, 62)!!
    private val exam60 = examCardOf("PST", d + 60, d, null)!!

    // ---------- quests ----------
    @Test fun a_new_learner_has_three_short_open_quests_and_a_closed_chest() {
        val q = homeQuests(PlayState(), d)
        assertEquals(listOf(QuestKind.ANSWERS, QuestKind.LESSON, QuestKind.CHEST), q.map { it.kind })
        assertEquals(listOf("10 questions", "1 lesson", "Chest"), q.map { it.title })
        assertEquals("0/10", q[0].status)
        assertEquals(0f, q[0].progress)
        assertTrue(q[0].tappable && q[1].tappable)
        assertFalse(q[2].tappable)
        assertEquals("Locked", q[2].status)
        assertEquals(0 to 3, questsDone(q))
    }

    @Test fun answers_progress_is_capped_and_done_rows_are_not_tappable() {
        val q = homeQuests(answered(12), d)
        assertEquals("Done", q[0].status)
        assertEquals(1f, q[0].progress)
        assertTrue(q[0].done)
        assertFalse(q[0].tappable)
        assertEquals("6/10", homeQuests(answered(6), d)[0].status)
        assertEquals(0.6f, homeQuests(answered(6), d)[0].progress!!, 0.001f)
    }

    @Test fun a_lesson_marks_its_row_done() {
        val q = homeQuests(PlayState().openLesson(d), d)
        assertTrue(q[1].done); assertFalse(q[1].tappable)
        assertEquals("Go", homeQuests(PlayState(), d)[1].status)
    }

    @Test fun the_chest_opens_after_the_goal_and_only_once_a_day() {
        assertFalse(chestUnlocked(answered(9), d))
        val goal = answered(10)
        assertTrue(chestUnlocked(goal, d))
        assertTrue(homeQuests(goal, d)[2].tappable)
        assertEquals("Open", homeQuests(goal, d)[2].status)
        val opened = goal.openChest(d).first
        val chest = homeQuests(opened, d)[2]
        assertTrue(chest.done); assertFalse(chest.tappable)
        assertEquals("Done", chest.status)
    }

    // ---------- the big button ----------
    @Test fun the_big_button_asks_a_learner_without_a_class_to_start() {
        val c = homeCta(PlayState(), d, "", "", null)
        assertEquals(CtaKind.CONTINUE, c.kind)
        assertEquals("Start", c.title)
        assertEquals("Pick your class", c.sub)
        assertEquals("Continue", homeCta(answered(4), d, "", "", null).title)       // has answered before, no class chosen
    }

    @Test fun the_big_button_continues_the_book_where_the_learner_stopped_else_the_class() {
        assertEquals("English · Unit 4", homeCta(answered(3), d, "Class 7", "English · Unit 4", null).sub)
        val c = homeCta(answered(10), d, "Class 7", "", null)
        assertEquals("Continue", c.title)
        assertEquals("Class 7", c.sub)
    }

    @Test fun a_near_test_sends_the_big_button_to_prep_and_a_far_one_does_not() {
        val c = homeCta(answered(3), d, "Class 7", "English · Unit 4", exam14)
        assertEquals(CtaKind.PREP, c.kind)
        assertEquals("Continue PST", c.title)
        assertEquals("14 days to go", c.sub)
        assertEquals(CtaKind.CONTINUE, homeCta(answered(3), d, "Class 7", "English · Unit 4", exam60).kind)
        assertEquals("Tomorrow", homeCta(PlayState(), d, "", "", examCardOf("PST", d + 1, d, null)).sub)
        assertEquals("Test day. Good luck!", homeCta(PlayState(), d, "", "", examCardOf("PST", d, d, null)).sub)
    }

    @Test fun an_open_goal_with_a_class_and_no_book_sends_the_button_to_todays_questions() {
        val c = homeCta(answered(3), d, "Class 7", "", null)
        assertEquals(CtaKind.QUIZ, c.kind)
        assertEquals("Today's questions", c.title)
        assertEquals("7 to go", c.sub)
        assertEquals("Class 7", homeCta(answered(10), d, "Class 7", "", null).sub)      // goal done: back to the class
    }

    @Test fun the_chest_is_a_chip_not_the_big_button() {
        val goal = answered(10)
        assertTrue(chestChip(goal, d))
        assertEquals(CtaKind.PREP, homeCta(goal, d, "Class 7", "", exam14).kind)        // a near test still owns the button
        assertTrue(!chestChip(goal.openChest(d).first, d))
        assertTrue(!chestChip(answered(3), d))
    }

    @Test fun a_new_learner_gets_three_start_steps_that_tick_off() {
        assertTrue(isNewLearner(PlayState(), false))
        assertTrue(!isNewLearner(PlayState(), true))
        assertTrue(!isNewLearner(answered(1), false))
        val s = startSteps("", false, 0)
        assertEquals(3, s.size)
        assertTrue(s.none { it.done })
        assertEquals(listOf(true, true, false), startSteps("Class 7", true, 0).map { it.done })
    }

    @Test fun the_weakest_subject_needs_enough_answers_and_a_low_score() {
        fun st(vararg p: Triple<String, Int, Int>) = PlayState(subjectStats = p.associate { it.first to SubjectStat(it.second, it.third) })
        assertNull(weakSubject(PlayState()))
        assertNull(weakSubject(st(Triple("phy", 4, 0))))                               // too few answers
        assertNull(weakSubject(st(Triple("phy", 10, 9))))                              // doing well
        assertEquals("chem", weakSubject(st(Triple("phy", 10, 6), Triple("chem", 8, 2), Triple("eng", 10, 10))))
        assertEquals("a", weakSubject(st(Triple("b", 10, 5), Triple("a", 10, 5))))     // a tie: the same one every time
    }

    @Test fun my_tests_has_one_job_per_row_and_only_real_extras() {
        val noExtras = homeTestRows(null, null, "", PlayState(), d, null, 0)
        assertEquals(listOf(TestRowKind.PREP, TestRowKind.CLASS_TEST, TestRowKind.CHALLENGE), noExtras.map { it.kind })
        assertEquals("Class tests", noExtras[1].title)
        assertEquals("+15 XP", noExtras[2].sub)
        val full = homeTestRows(exam14, "PST", "Class 9", PlayState(challengeDay = d), d, "Chemistry", 8)
        assertEquals(4, full.size)
        assertEquals("PST test", full[0].title)
        assertEquals("14 days to go", full[0].sub)
        assertEquals("62%", full[0].badge)
        assertEquals("Class 9 tests", full[1].title)
        assertEquals("Done ✓", full[2].sub)
        assertEquals("Practise Chemistry", full[3].title)
        assertEquals("8 mistakes", full[3].badge)
        assertEquals("Fix your mistakes", homeTestRows(null, "PST", "Class 9", PlayState(), d, null, 3)[3].title)
        assertEquals("Continue your path", homeTestRows(null, "PST", "Class 9", PlayState(), d, null, 0)[0].sub)
    }


    // ---------- the line above the button ----------
    @Test fun the_line_above_the_button_is_short_and_kind() {
        assertEquals("Salam! Let's begin.", homeSay(PlayState(), d, null))
        assertEquals("6 more keep your streak.", homeSay(answered(4), d, null))
        assertEquals("Goal done. Well done!", homeSay(answered(10), d, exam14))
        assertEquals("14 days to PST.", homeSay(answered(2), d, exam14))
        assertEquals("1 more keeps your streak.", homeSay(answered(9, (d - 3..d - 1).fold(PlayState()) { a, day -> a.recordAnswer(true, day) }), d, null))
        assertEquals("10 more keep your streak.", homeSay((d - 3..d - 1).fold(PlayState()) { a, day -> a.recordAnswer(true, day) }, d, null))
    }

    // ---------- the closed "More" row ----------
    @Test fun the_more_row_hints_at_the_two_most_useful_things() {
        val rank = LeagueCard.Rank("Silver league", 3, "x")
        assertEquals("", moreHint(null, null, 0))
        assertEquals("League #3 · 7 mistakes", moreHint(null, rank, 7))
        assertEquals("PST in 14 days · League #3", moreHint(exam14, rank, 7))
        assertEquals("1 mistake", moreHint(null, LeagueCard.SignIn, 1))
        assertEquals("PST tomorrow", moreHint(examCardOf("PST", d + 1, d, null), null, 0))
    }

    // ---------- the league ----------
    @Test fun the_league_card_is_hidden_when_the_server_switched_it_off() {
        assertNull(leagueCardOf(true, false, standing, 3, 50))
        assertNull(leagueCardOf(false, false, null, null, 0))
    }

    @Test fun a_guest_is_invited_not_pushed() {
        assertEquals(LeagueCard.SignIn, leagueCardOf(false, true, null, null, 0))
        assertEquals(LeagueCard.SignIn, leagueCardOf(false, true, standing, 3, 40))
    }

    @Test fun a_signed_in_learner_without_a_group_sees_a_waiting_line() {
        assertEquals(LeagueCard.Waiting("Answer your first questions to join"), leagueCardOf(true, true, null, null, 0))
        assertEquals(LeagueCard.Waiting("Open to see your group"), leagueCardOf(true, true, null, null, 12))
    }

    @Test fun the_rank_card_names_the_tier_rank_and_days_left() {
        assertEquals(LeagueCard.Rank("Silver league", 3, "Top 5 move up · 3 days left"), leagueCardOf(true, true, standing, 3, 50))
        assertEquals(LeagueCard.Rank("Silver league", 3, "Top 5 move up · ends today"), leagueCardOf(true, true, standing, 0, 50))
        assertEquals(LeagueCard.Rank("Silver league", 3, "30 learners"), leagueCardOf(true, true, standing.copy(promoteTop = 0), null, 50))
        assertEquals(LeagueCard.Rank("Silver league", 3, "2 days left"), leagueCardOf(true, true, standing.copy(promoteTop = 0), 2, 50))
    }

    // ---------- exam ----------
    @Test fun the_exam_card_needs_a_real_date() {
        assertNull(examCardOf("PST", null, d, 60))
        assertNull(examCardOf("PST", d - 5, d, 60))                 // long past
        assertNull(examCardOf("PST", d + 5000, d, 60))              // not a real countdown
        val c = examCardOf("PST", d + 14, d, 62)!!
        assertEquals(14, c.days)
        assertEquals("14 days to PST", c.line)
        assertEquals(62, c.readyPercent)
        assertEquals("PST is today. Good luck!", examCardOf("PST", d, d, null)!!.line)
        assertEquals("PST is tomorrow", examCardOf("PST", d + 1, d, null)!!.line)
    }
}
