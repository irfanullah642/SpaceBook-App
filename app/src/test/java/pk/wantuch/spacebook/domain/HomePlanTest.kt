package pk.wantuch.spacebook.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.model.CtaKind
import pk.wantuch.spacebook.domain.model.DayState
import pk.wantuch.spacebook.domain.model.LeagueCard
import pk.wantuch.spacebook.domain.model.LeagueStanding
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.QuestKind
import pk.wantuch.spacebook.domain.model.chestUnlocked
import pk.wantuch.spacebook.domain.model.examCardOf
import pk.wantuch.spacebook.domain.model.homeCta
import pk.wantuch.spacebook.domain.model.homeQuests
import pk.wantuch.spacebook.domain.model.homeWeek
import pk.wantuch.spacebook.domain.model.leagueCardOf
import pk.wantuch.spacebook.domain.model.mistakesTileText
import pk.wantuch.spacebook.domain.model.openChest
import pk.wantuch.spacebook.domain.model.openLesson
import pk.wantuch.spacebook.domain.model.questsDone
import pk.wantuch.spacebook.domain.model.recordAnswer
import pk.wantuch.spacebook.domain.model.weekCaption
import pk.wantuch.spacebook.domain.model.wordsLine

/** The rules of the Home tab (domain/model/HomePlan.kt): quests and their taps, the big button, the week, the league and exam cards. */
class HomePlanTest {
    private val d = 20_000
    private fun answered(n: Int, s: PlayState = PlayState(), day: Int = d) = (1..n).fold(s) { a, _ -> a.recordAnswer(true, day) }
    private val standing = LeagueStanding(week = 1, endsAt = "", tier = 2, tierName = "Silver", rank = 3, size = 30, promoteTop = 5, demoteBottom = 3, members = emptyList())

    // ---------- quests ----------
    @Test fun a_new_learner_has_four_open_quests_and_a_closed_chest() {
        val q = homeQuests(PlayState(), d, wordsToday = 0)
        assertEquals(listOf(QuestKind.ANSWERS, QuestKind.LESSON, QuestKind.WORDS, QuestKind.CHEST), q.map { it.kind })
        assertEquals("0/10", q[0].status)
        assertEquals(0f, q[0].progress)
        assertTrue(q[0].tappable && q[1].tappable && q[2].tappable)
        assertFalse(q[3].tappable)
        assertEquals("Locked", q[3].status)
        assertEquals(0 to 4, questsDone(q))
    }

    @Test fun answers_progress_is_capped_and_done_rows_are_not_tappable() {
        val q = homeQuests(answered(12), d, 0)
        assertEquals("Done", q[0].status)
        assertEquals(1f, q[0].progress)
        assertTrue(q[0].done)
        assertFalse(q[0].tappable)
        assertEquals("6/10", homeQuests(answered(6), d, 0)[0].status)
        assertEquals(0.6f, homeQuests(answered(6), d, 0)[0].progress!!, 0.001f)
    }

    @Test fun a_lesson_and_words_mark_their_rows_done() {
        val q = homeQuests(PlayState().openLesson(d), d, wordsToday = 3)
        assertTrue(q[1].done); assertFalse(q[1].tappable)
        assertTrue(q[2].done); assertTrue(q[2].tappable)          // the Word Bank stays open to add more
        assertEquals("3 today", q[2].note)
    }

    @Test fun the_chest_opens_after_the_goal_and_only_once_a_day() {
        assertFalse(chestUnlocked(answered(9), d))
        val goal = answered(10)
        assertTrue(chestUnlocked(goal, d))
        assertTrue(homeQuests(goal, d, 0)[3].tappable)
        val opened = goal.openChest(d).first
        val chest = homeQuests(opened, d, 0)[3]
        assertTrue(chest.done); assertFalse(chest.tappable)
        assertEquals("Opened today", chest.note)
    }

    @Test fun the_chest_text_never_shows_a_wrong_xp_number() {
        assertEquals("A gift is waiting for you", homeQuests(answered(10), d, 0)[3].note)
    }

    // ---------- the big button ----------
    @Test fun the_big_button_asks_a_learner_without_a_class_to_start() {
        val c = homeCta(PlayState(), d, "")
        assertEquals(CtaKind.CONTINUE, c.kind)
        assertEquals("Start learning", c.title)
        assertEquals("Choose your class and start", c.sub)
    }

    @Test fun the_big_button_continues_the_class() {
        val c = homeCta(answered(3), d, "Class 7")
        assertEquals("Continue", c.title)
        assertEquals("Your next lesson · Class 7", c.sub)
        assertEquals("Continue", homeCta(answered(3), d, "").title)       // has answered before, no class chosen
    }

    @Test fun reaching_the_goal_turns_the_button_into_the_chest_then_back() {
        val goal = answered(10)
        assertEquals(CtaKind.CHEST, homeCta(goal, d, "Class 7").kind)
        assertEquals(CtaKind.CONTINUE, homeCta(goal.openChest(d).first, d, "Class 7").kind)
    }

    // ---------- the week ----------
    @Test fun the_week_has_seven_days_ending_today() {
        val w = homeWeek(PlayState(), d)
        assertEquals(7, w.size)
        assertTrue(w.last().today)
        assertEquals(1, w.count { it.today })
        assertEquals(DayState.TODAY, w.last().state)
    }

    @Test fun the_week_caption_counts_the_streak_kindly() {
        assertEquals("Start today", weekCaption(PlayState(), d))
        val s = (d - 4..d).fold(PlayState()) { a, day -> a.recordAnswer(true, day) }
        assertEquals("5 days in a row", weekCaption(s, d))
        assertEquals(5, homeWeek(s, d).count { it.state == DayState.LEARNED })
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

    // ---------- mistakes, exam, words ----------
    @Test fun the_mistakes_tile_never_shames() {
        assertEquals("Nothing yet. Good start", mistakesTileText(0, 0))
        assertEquals("7 to review today", mistakesTileText(9, 7))
        assertEquals("All caught up 👍", mistakesTileText(9, 0))
    }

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

    @Test fun the_words_line_is_counts_only() {
        assertEquals("Your first words will show here.", wordsLine(0, 0, 0))
        assertEquals("Today 3 · This week 12 · All 40", wordsLine(3, 12, 40))
    }
}
