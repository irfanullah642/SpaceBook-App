package pk.wantuch.spacebook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.mascot.MascotEvent
import pk.wantuch.spacebook.domain.mascot.MascotEvents
import pk.wantuch.spacebook.domain.mascot.MascotFace
import pk.wantuch.spacebook.domain.mascot.MascotFacts
import pk.wantuch.spacebook.domain.mascot.MascotLines
import pk.wantuch.spacebook.domain.mascot.MascotMotion
import pk.wantuch.spacebook.domain.mascot.MascotPacing
import pk.wantuch.spacebook.domain.mascot.MascotScreen
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.recordAnswer
import kotlin.random.Random

/** The mascot's pure rules: what it says, how often, where it walks, and which events a change of the play state makes. */
class MascotRulesTest {
    private val today = 20_000

    // ---------- the lines ----------
    @Test fun every_line_is_short_and_child_safe() {
        val all = MascotLines.all()
        assertTrue(all.size > 60)
        for (t in all) {
            assertTrue("too long: $t", t.length <= MascotLines.MAX_LEN)
            for (w in MascotLines.BANNED) assertFalse("'$w' in: $t", Regex("\\b$w\\b", RegexOption.IGNORE_CASE).containsMatchIn(t))
        }
    }

    @Test fun every_screen_has_a_line() {
        for (s in MascotScreen.values()) {
            val line = MascotLines.forScreen(MascotFacts(screen = s), emptyList(), Random(1))
            assertTrue(s.name, line.text.isNotBlank())
        }
    }

    @Test fun the_same_line_never_comes_twice_in_a_row() {
        for (s in MascotScreen.values()) {
            val f = MascotFacts(screen = s)
            var recent = emptyList<String>()
            val rnd = Random(7)
            repeat(60) {
                val t = MascotLines.forScreen(f, recent, rnd).text
                assertNotEquals("$s repeated: $t", recent.lastOrNull(), t)
                recent = recent + t
            }
        }
        var recent = emptyList<String>()
        val rnd = Random(3)
        repeat(60) {
            val t = MascotLines.forEvent(MascotEvent.RIGHT_ANSWER, recent, rnd).text
            assertNotEquals(recent.lastOrNull(), t); recent = recent + t
        }
    }

    @Test fun lines_use_the_learners_state() {
        val streak = MascotFacts(screen = MascotScreen.HOME, streak = 5, goalLeft = 3)
        val texts = (1..200).map { MascotLines.forScreen(streak, emptyList(), Random(it)).text }.toSet()
        assertTrue(texts.any { "5" in it && "streak" in it.lowercase() })
        assertTrue(texts.any { "3" in it && "goal" in it.lowercase() })
        val exam = MascotFacts(screen = MascotScreen.PREP, examDaysLeft = 12, examName = "PST")
        assertTrue((1..200).map { MascotLines.forScreen(exam, emptyList(), Random(it)).text }.any { it == "12 days to PST. Keep going!" })
        assertTrue((1..200).map { MascotLines.forScreen(exam.copy(examDaysLeft = 1), emptyList(), Random(it)).text }.any { it == "PST is tomorrow. You can do it!" })
        val fresh = MascotFacts(screen = MascotScreen.HOME, newUser = true)
        assertTrue((1..200).map { MascotLines.forScreen(fresh, emptyList(), Random(it)).text }.any { it.startsWith("Hi! I am Spaco") })
        val off = MascotFacts(screen = MascotScreen.HOME, offline = true)
        assertTrue((1..100).map { MascotLines.forScreen(off, emptyList(), Random(it)).text }.any { "internet" in it || "offline" in it })
    }

    @Test fun an_exam_far_away_or_unset_is_not_mentioned() {
        val far = MascotFacts(screen = MascotScreen.PREP, examDaysLeft = 900, examName = "PST")
        assertTrue((1..100).none { "900" in MascotLines.forScreen(far, emptyList(), Random(it)).text })
        val past = MascotFacts(screen = MascotScreen.PREP, examDaysLeft = -3, examName = "PST")
        assertTrue((1..100).none { "-3" in MascotLines.forScreen(past, emptyList(), Random(it)).text })
    }

    @Test fun a_low_score_is_met_with_kindness() {
        for (score in listOf(0, 20, 49)) {
            val lines = MascotLines.resultLines(score).map { it.text.lowercase() }
            assertTrue(lines.isNotEmpty())
            for (t in lines) assertTrue(t, listOf("bad", "wrong", "poor", "fail", "weak").none { it in t })
        }
        assertTrue(MascotLines.resultLines(95).all { it.face == MascotFace.CHEER })
        assertTrue(MascotLines.resultLines(null).isEmpty())
    }

    @Test fun a_wrong_answer_gets_an_encouraging_face_not_a_sad_blame() {
        val faces = (1..50).map { MascotLines.forEvent(MascotEvent.WRONG_ANSWER, emptyList(), Random(it)).face }.toSet()
        assertTrue(faces.all { it in setOf(MascotFace.HAPPY, MascotFace.WINK, MascotFace.THINKING) })
    }

    // ---------- pacing ----------
    @Test fun chatter_has_a_gap_an_hourly_cap_and_an_off_switch() {
        assertTrue(MascotPacing.canChatter(100_000, emptyList(), true))
        assertFalse(MascotPacing.canChatter(100_000, emptyList(), false))
        assertFalse(MascotPacing.canChatter(100_000, listOf(70_000L), true))                       // 30 s ago: too soon
        assertTrue(MascotPacing.canChatter(100_000, listOf(50_000L), true))                        // 50 s ago: fine
        val many = (0 until MascotPacing.CHATTER_PER_HOUR).map { it * 100_000L }                   // 30 lines inside the hour
        assertFalse(MascotPacing.canChatter(3_000_000, many, true))
        assertTrue(MascotPacing.canChatter(5_000_000, many, true))                                 // an hour later
    }

    @Test fun answer_reactions_are_rarer_than_milestones() {
        val spoken = listOf(100_000L)
        assertFalse(MascotPacing.canReact(MascotEvent.RIGHT_ANSWER, 103_000, spoken, true))
        assertTrue(MascotPacing.canReact(MascotEvent.RIGHT_ANSWER, 109_000, spoken, true))
        assertTrue(MascotPacing.canReact(MascotEvent.GOAL_REACHED, 102_000, spoken, true))
        assertFalse(MascotPacing.canReact(MascotEvent.GOAL_REACHED, 100_200, spoken, true))        // not twice in a second
        assertFalse(MascotPacing.canReact(MascotEvent.GOAL_REACHED, 500_000, spoken, false))       // chatter off
    }

    @Test fun a_bubble_stays_three_to_six_seconds() {
        assertEquals(3_000L, MascotPacing.bubbleMillis("Yes!"))
        assertTrue(MascotPacing.bubbleMillis("Downloaded books still work without any internet at all today") <= 6_000L)
        assertTrue(MascotPacing.trim((0..100).map { it * 1_000L }, 100_000).size <= 40)
    }

    // ---------- motion ----------
    @Test fun the_mascot_always_makes_a_real_move_and_rests_a_while() {
        val rnd = Random(11)
        var x = 0.5f
        repeat(300) {
            val s = MascotMotion.next(x, rnd)
            assertTrue(kotlin.math.abs(s.x - x) >= MascotMotion.MIN_HOP - 1e-4f)
            assertTrue(s.x in 0f..1f)
            assertTrue(s.restMs in MascotMotion.MIN_REST_MS..MascotMotion.MAX_REST_MS)
            assertTrue(s.walkMs in MascotMotion.MIN_WALK_MS..MascotMotion.FULL_WALK_MS)
            assertTrue(s.idle.isNotEmpty())
            x = s.x
        }
        assertEquals(0.5f, MascotMotion.next(0.5f, Random(1), reduced = true).x)
    }

    @Test fun reduced_motion_never_walks_and_rests_longer() {
        val rnd = Random(5)
        repeat(100) {
            val s = MascotMotion.next(0.3f, rnd, reduced = true)
            assertEquals(0.3f, s.x); assertEquals(0L, s.walkMs)
            assertTrue(s.restMs >= MascotMotion.MIN_REDUCED_REST_MS)
        }
    }

    @Test fun a_sleepy_mascot_rests_with_a_sleepy_face() {
        val s = MascotMotion.next(0.1f, Random(2), sleepy = true)
        assertEquals(MascotFace.SLEEPY, s.face)
        assertTrue(s.idle.all { it == MascotMotion.Idle.BLINK || it == MascotMotion.Idle.SLEEPY })
    }

    // ---------- events from the play state ----------
    private fun learner(streakDays: Int = 3): PlayState {
        var s = PlayState()
        for (d in (today - streakDays)..(today - 1)) s = s.recordAnswer(true, d)
        return s
    }

    @Test fun a_right_and_a_wrong_answer_are_told_apart() {
        val base = learner()
        assertTrue(MascotEvent.RIGHT_ANSWER in MascotEvents.diff(base, base.recordAnswer(true, today), today))
        assertTrue(MascotEvent.WRONG_ANSWER in MascotEvents.diff(base, base.recordAnswer(false, today), today))
        assertTrue(MascotEvents.diff(base, base, today).isEmpty())
    }

    @Test fun the_first_answer_of_the_day_keeps_the_streak_and_reaching_the_goal_is_noticed_once() {
        val base = learner(3)
        val first = base.recordAnswer(true, today)
        assertTrue(MascotEvent.STREAK_KEPT in MascotEvents.diff(base, first, today))
        assertFalse(MascotEvent.STREAK_KEPT in MascotEvents.diff(first, first.recordAnswer(true, today), today))
        var s = first
        var reached = 0
        repeat(14) { val n = s.recordAnswer(true, today); if (MascotEvent.GOAL_REACHED in MascotEvents.diff(s, n, today)) reached++; s = n }
        assertEquals(1, reached)
    }

    @Test fun xp_levels_up_are_noticed() {
        val base = PlayState(xp = 148)
        assertTrue(MascotEvent.LEVEL_UP in MascotEvents.diff(base, base.copy(xp = 160, totalAnswered = 1, totalCorrect = 1), today))
        assertFalse(MascotEvent.LEVEL_UP in MascotEvents.diff(base, base.copy(xp = 160, totalAnswered = 40, totalCorrect = 30), today))   // a sync, not one answer
    }

    @Test fun facts_come_from_the_play_state() {
        val f = MascotEvents.facts(MascotFacts(screen = MascotScreen.HOME), learner(4), today)
        assertEquals(4, f.streak); assertEquals(10, f.goalLeft); assertFalse(f.newUser)
        assertTrue(MascotEvents.facts(MascotFacts(), PlayState(), today).newUser)
        assertNull(MascotFacts().goalLeft)
    }
}

/** The onboarding tour and the route-to-screen mapping (pure files of the ui layer). */
class OnboardingAndRoutesTest {
    @Test fun the_tour_has_eight_short_screens_ending_with_the_call_to_action() {
        val pages = pk.wantuch.spacebook.ui.onboarding.onboardingPages
        assertEquals(8, pages.size)
        assertEquals(pk.wantuch.spacebook.ui.onboarding.OnbArt.START, pages.last().art)
        assertEquals("Create account", pages.last().button)
        assertEquals(pages.size, pages.map { it.art }.toSet().size)   // one idea each
        for (p in pages) { assertTrue(p.title, p.title.length <= 40); assertTrue(p.text, p.text.length <= 100) }
    }

    @Test fun the_tour_never_mentions_money_or_an_official_backing() {
        val text = pk.wantuch.spacebook.ui.onboarding.onboardingPages.joinToString(" ") { it.title + " " + it.text + " " + it.button }.lowercase()
        val banned = Regex("\\b(official|board|price|prices|rs|payment|pay|buy|subscription|endorsed|approved)\\b")
        assertFalse(banned.find(text)?.value ?: "", banned.containsMatchIn(text))
    }

    @Test fun real_papers_and_our_own_sets_have_different_labels() {
        assertEquals("Past paper", pk.wantuch.spacebook.ui.onboarding.LABEL_PAST_PAPER)
        assertEquals("Made by SpaceBook", pk.wantuch.spacebook.ui.onboarding.LABEL_MADE_BY_SPACEBOOK)
    }

    @Test fun routes_map_to_mascot_screens() {
        val r = pk.wantuch.spacebook.ui.Routes
        fun s(route: String?, page: String = "") = pk.wantuch.spacebook.ui.mascot.mascotScreenFor(route, page)
        assertEquals(MascotScreen.HOME, s(r.HOME)); assertEquals(MascotScreen.LEARN, s(r.LEARN)); assertEquals(MascotScreen.PREP, s(r.PREP))
        assertEquals(MascotScreen.QUIZ, s(r.QUIZ)); assertEquals(MascotScreen.LEAGUE, s(r.LEAGUE)); assertEquals(MascotScreen.STREAK, s(r.STREAK))
        assertEquals(MascotScreen.LOGIN, s(r.AUTH)); assertEquals(MascotScreen.SIGNUP, s(r.AUTH_SIGNUP)); assertEquals(MascotScreen.ONBOARDING, s(r.ONBOARDING))
        assertEquals(MascotScreen.DOWNLOADS, s(r.OFFLINE)); assertEquals(MascotScreen.PAPERS, s(r.WEB, "papers")); assertEquals(MascotScreen.OTHER, s(null))
    }
}
