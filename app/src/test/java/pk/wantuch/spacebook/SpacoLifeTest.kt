package pk.wantuch.spacebook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.mascot.BRect
import pk.wantuch.spacebook.domain.mascot.BubbleLayout
import pk.wantuch.spacebook.domain.mascot.BubbleSide
import pk.wantuch.spacebook.domain.mascot.MascotEvent
import pk.wantuch.spacebook.domain.mascot.MascotFace
import pk.wantuch.spacebook.domain.mascot.MascotFacts
import pk.wantuch.spacebook.domain.mascot.MascotGuide
import pk.wantuch.spacebook.domain.mascot.MascotLines
import pk.wantuch.spacebook.domain.mascot.MascotScreen
import pk.wantuch.spacebook.domain.mascot.MascotSpeech
import pk.wantuch.spacebook.domain.mascot.Particle
import pk.wantuch.spacebook.domain.mascot.SpacoAnimator
import pk.wantuch.spacebook.domain.mascot.SpacoClips
import pk.wantuch.spacebook.domain.mascot.SpacoFaces
import pk.wantuch.spacebook.domain.mascot.SpacoIdleDirector
import pk.wantuch.spacebook.domain.mascot.SpacoMoodRules
import pk.wantuch.spacebook.domain.mascot.SpacoTapRules
import pk.wantuch.spacebook.domain.mascot.Spring
import kotlin.random.Random

/**
 * Spaco's life: the animation state machine (with a fake clock: every step is 16 ms we pass in), the idle and tap rules, the speech bubble
 * placement and reveal, the mood from the learner's progress, and the guide. All pure Kotlin, no Android.
 */
class SpacoLifeTest {
    private fun anim(size: Float = 44f, seed: Long = 1L) = SpacoAnimator(size, seed).also { it.placeAt(100f, 50f); it.maxLift = 30f }
    /** steps until nothing moves any more (a blink may be in progress); false if it never settles */
    private fun settle(a: SpacoAnimator, maxMs: Int = 4_000): Boolean { var t = 0; while (a.hasWork() && t < maxMs) { a.step(16); t += 16 }; return !a.hasWork() }
    private fun SpacoAnimator.run(ms: Int, each: (SpacoAnimator) -> Unit = {}) { var t = 0; while (t < ms) { step(16); each(this); t += 16 } }

    // ---------------------------------------------------------------------------------------------- springs and the body

    @Test fun a_loose_spring_overshoots_and_then_settles() {
        val s = Spring(0f, 95f, 4.2f); s.target = 1f
        var max = 0f
        repeat(600) { s.step(1f / 120f); max = maxOf(max, s.x) }
        assertTrue("follow-through: it passes the target", max > 1.05f)
        assertTrue(s.settled())
    }

    @Test fun a_jump_crouches_leaves_the_floor_and_lands_with_a_squash() {
        val a = anim()
        assertTrue(a.play(SpacoClips.hop(0.28f)))
        var minSquash = 9f; var maxSquash = 0f; var maxLift = 0f; var sawAir = false
        a.run(2_000) { minSquash = minOf(minSquash, it.pose.squash); maxSquash = maxOf(maxSquash, it.pose.squash); maxLift = maxOf(maxLift, it.pose.lift); if (it.air) sawAir = true }
        assertTrue(sawAir); assertTrue("he really leaves the floor", maxLift > 3f)
        assertTrue("anticipation or landing squash", minSquash < 0.85f)
        assertTrue("stretch while rising", maxSquash > 1.05f)
        assertEquals(0f, a.pose.lift, 0.01f)
        assertNull("the clip is over", a.clipName)
    }

    @Test fun the_top_bar_has_no_head_room_so_jumps_are_capped() {
        val a = anim(); a.maxLift = 8f
        a.play(SpacoClips.celebrate())
        var max = 0f
        a.run(4_000) { max = maxOf(max, it.pose.lift) }
        assertTrue("never above the cap: $max", max <= 8.01f)
    }

    @Test fun confetti_falls_from_the_top_bar_and_is_thrown_up_in_a_corner() {
        fun firstConfetti(maxLift: Float): List<Float> {
            val a = anim(); a.maxLift = maxLift
            a.play(SpacoClips.celebrate())
            var t = 0
            while (t < 3_000) { a.step(16); t += 16; if (a.particles.any { it.active && it.kind == Particle.CONFETTI }) break }
            return a.particles.filter { it.active && it.kind == Particle.CONFETTI }.map { it.vy }
        }
        val bar = firstConfetti(6f)
        assertTrue(bar.isNotEmpty()); assertTrue("down", bar.all { it > 0f })
        val corner = firstConfetti(40f)
        assertTrue(corner.isNotEmpty()); assertTrue("up", corner.any { it < 0f })
    }

    @Test fun at_most_36_effect_pieces_exist() {
        val a = anim()
        repeat(10) { a.confetti(30); a.sparks(30) }
        assertTrue(a.particles.count { it.active } <= SpacoAnimator.MAX_PARTICLES)
        a.run(3_000)
        assertEquals(0, a.particles.count { it.active })
    }

    @Test fun squash_keeps_the_volume_and_everything_is_finite() {
        val a = anim()
        a.play(SpacoClips.celebrate())
        a.run(5_000) {
            val p = it.pose
            assertTrue(p.squash in 0.4f..1.6f); assertFalse(p.antenna.isNaN()); assertFalse(p.lean.isNaN()); assertFalse(p.x.isNaN())
        }
    }

    // ---------------------------------------------------------------------------------------------- walking

    @Test fun a_walk_arrives_bobbing_and_leaning_into_the_direction() {
        val a = anim(); a.placeAt(10f, 50f)
        a.play(SpacoClips.walk(10f, 110f, 44f))
        var bob = 0f; var lean = 0f
        a.run(3_500) { bob = maxOf(bob, it.pose.bob); lean = maxOf(lean, it.pose.lean) }
        assertEquals(110f, a.x, 0.5f); assertEquals(1f, a.pose.flip, 0f)
        assertTrue("body bob", bob > 0.5f); assertTrue("leans forward (right)", lean > 1f)
        assertNull(a.clipName)
        a.play(SpacoClips.walk(110f, 20f, 44f)); a.run(3_500)
        assertEquals(20f, a.x, 0.5f); assertEquals(-1f, a.pose.flip, 0f)
    }

    @Test fun a_flight_arcs_up_and_ends_floating() {
        val a = anim(); a.placeAt(20f, 50f)
        a.play(SpacoClips.fly(20f, 50f, 200f, 300f, 44f, hover = true))
        var aboveLine = false
        a.run(2_500) { val straight = 50f + (it.x - 20f) / 180f * 250f; if (it.floorY < straight - 10f) aboveLine = true }
        assertEquals(200f, a.x, 0.5f); assertEquals(300f, a.floorY, 0.5f); assertTrue(a.floating)
        assertTrue("an arc above the straight line", aboveLine)
    }

    // ---------------------------------------------------------------------------------------------- clips, priorities, sleep

    @Test fun a_clip_never_interrupts_a_more_important_one() {
        val a = anim()
        assertTrue(a.play(SpacoClips.celebrate()))
        assertFalse(a.play(SpacoClips.hop())); assertFalse(a.play(SpacoClips.tap(SpacoTapRules.Kind.POKE))); assertFalse(a.play(SpacoClips.rightAnswer()))
        assertEquals("celebrate", a.clipName)
        val b = anim()
        b.play(SpacoClips.hop()); b.run(200)
        assertTrue("a tap beats an idle hop", b.play(SpacoClips.tap(SpacoTapRules.Kind.GIGGLE)))
        assertEquals("tap-giggle", b.clipName)
    }

    @Test fun every_event_has_a_clip_and_it_ends_back_in_the_baseline_face() {
        for (e in MascotEvent.values()) {
            val a = anim(); a.baseFace = MascotFace.HAPPY
            assertTrue(e.name, a.play(SpacoClips.forEvent(e)))
            a.run(8_000)
            assertNull("${e.name} did not finish", a.clipName)
            assertEquals(e.name, MascotFace.HAPPY, a.face)
            assertEquals(1f, a.pose.squash, 0.05f)
        }
    }

    @Test fun a_wrong_answer_slumps_and_then_encourages() {
        val a = anim()
        a.play(SpacoClips.wrongAnswer())
        val faces = HashSet<MascotFace>(); var minSquash = 9f; var antennaDroop = 0f
        a.run(3_000) { faces += it.pose.face; minSquash = minOf(minSquash, it.pose.squash); antennaDroop = minOf(antennaDroop, it.pose.antenna) }
        assertTrue(MascotFace.SAD in faces); assertTrue(MascotFace.THUMBS in faces)
        assertTrue("sinks", minSquash < 0.95f); assertTrue("antenna droops", antennaDroop < -5f)
        assertTrue("never a blaming face afterwards", a.face == MascotFace.HAPPY)
    }

    @Test fun he_falls_asleep_with_zzz_and_wakes_up_on_a_touch() {
        val a = anim()
        a.play(SpacoClips.sleep())
        var sawYawn = false
        a.run(4_000) { if (it.pose.face == MascotFace.YAWN) sawYawn = true }
        assertTrue(sawYawn); assertTrue(a.asleep); assertEquals("sleep", a.clipName)
        a.run(3_000)
        assertTrue("a floating Z", a.particles.any { it.active && it.kind == Particle.GLYPH && (it.text == "z" || it.text == "Z") })
        assertEquals("asleep he draws only about 6 frames a second", 160L, a.frameGapMs())
        assertTrue(a.play(SpacoClips.wake()))
        a.run(3_000)
        assertFalse(a.asleep); assertEquals(MascotFace.HAPPY, a.face); assertNull(a.clipName)
    }

    @Test fun a_reaction_waits_its_turn_behind_the_wake_up() {
        val a = anim()
        a.play(SpacoClips.sleep()); a.run(4_000)
        a.play(SpacoClips.wake()); a.queue(SpacoClips.rightAnswer())
        var sawRight = false
        a.run(5_000) { if (it.clipName == "right") sawRight = true }
        assertTrue(sawRight); assertFalse(a.asleep)
    }

    // ---------------------------------------------------------------------------------------------- faces, blinking, gaze

    @Test fun he_blinks_naturally_while_awake_and_never_while_asleep() {
        val a = anim(seed = 5)
        var blinks = 0; var wasClosed = false
        a.run(30_000) { val closed = it.pose.lid < 0.4f; if (closed && !wasClosed) blinks++; wasClosed = closed }
        assertTrue("blinks: $blinks", blinks in 4..30)
        val b = anim(seed = 5); b.play(SpacoClips.sleep()); b.run(4_000)
        var sleepBlinks = 0
        b.run(20_000) { if (it.pose.lid < 0.4f) sleepBlinks++ }
        assertEquals(0, sleepBlinks)
    }

    @Test fun his_eyes_follow_the_finger_and_look_away_by_themselves() {
        val a = anim()
        a.lookAt(1f, 0f, fromPointer = true)
        a.run(500)
        assertTrue(a.pose.lookX > 0.8f); assertTrue(a.pose.faceShiftX > 1f)
        a.run(3_500)
        assertTrue(Math.abs(a.pose.lookX) < 0.1f)
    }

    @Test fun the_mouth_opens_and_closes_while_he_talks() {
        val a = anim()
        a.talking = true; a.setMouth(1f); a.run(300)
        assertTrue(a.pose.talking); assertTrue(a.pose.mouth > 0.9f)
        a.setMouth(0f); a.run(300)
        assertTrue(a.pose.mouth < 0.1f)
    }

    @Test fun every_face_has_a_drawing() {
        for (f in MascotFace.values()) SpacoFaces.of(f)
    }

    // ---------------------------------------------------------------------------------------------- remove animations

    @Test fun with_remove_animations_nothing_moves_and_only_faces_change() {
        val a = anim(); a.reduced = true
        assertTrue(a.play(SpacoClips.celebrate()))
        assertFalse("a walk is skipped", a.play(SpacoClips.walk(100f, 200f, 44f)).also { a.interrupt() })
        a.play(SpacoClips.celebrate())
        val faces = HashSet<MascotFace>()
        a.run(2_500) {
            faces += it.pose.face
            assertEquals(0f, it.pose.lift, 0f); assertEquals(1f, it.pose.squash, 0f); assertEquals(0f, it.pose.lean, 0f); assertEquals(0f, it.pose.antenna, 0f)
            assertEquals(100f, it.pose.x, 0f)
            assertEquals(0, it.particles.count { p -> p.active })
        }
        assertTrue(MascotFace.CHEER in faces)
        assertTrue(settle(a)); assertEquals("a slow tick only", 400L, a.frameGapMs())
    }

    @Test fun reduced_motion_can_still_fall_asleep_and_wake_up() {
        val a = anim(); a.reduced = true
        a.play(SpacoClips.sleep()); a.run(2_000)
        assertTrue(a.asleep)
        a.play(SpacoClips.wake()); a.run(1_500)
        assertFalse(a.asleep)
    }

    // ---------------------------------------------------------------------------------------------- power

    @Test fun when_everything_has_settled_he_asks_for_a_slow_tick() {
        val a = anim()
        a.play(SpacoClips.hop()); a.run(1_000)
        assertTrue("breathing alone is not work", settle(a))
        assertEquals(80L, a.frameGapMs())
        a.floating = true
        assertEquals(33L, a.frameGapMs())
        a.floating = false
        a.play(SpacoClips.walk(100f, 160f, 44f))
        assertEquals(0L, a.frameGapMs())
    }

    @Test fun the_same_seed_gives_the_same_performance() {
        fun trace(): List<Float> {
            val a = anim(seed = 9); a.play(SpacoClips.celebrate()); val out = ArrayList<Float>()
            a.run(3_000) { out += it.pose.squash + it.pose.antenna }
            return out
        }
        assertEquals(trace(), trace())
    }

    // ---------------------------------------------------------------------------------------------- idle director and taps

    private fun simulate(energy: Float, ms: Long, seed: Int = 1, touchAt: (Long) -> Boolean = { true }): List<Pair<Long, SpacoIdleDirector.Action>> {
        val d = SpacoIdleDirector(Random(seed)); d.screenOpened(0L)
        val out = ArrayList<Pair<Long, SpacoIdleDirector.Action>>()
        var t = 0L
        while (t < ms) {
            if (touchAt(t)) d.touch(t)
            val act = d.tick(t, energy, canWalk = true, busy = false, talking = false, asleep = false, reduced = false)
            if (act != SpacoIdleDirector.Action.NONE) out += t to act
            t += 100L
        }
        return out
    }

    private val seeking = setOf(SpacoIdleDirector.Action.HOP, SpacoIdleDirector.Action.WAVE, SpacoIdleDirector.Action.RING_SPIN, SpacoIdleDirector.Action.STRETCH, SpacoIdleDirector.Action.DANCE)

    @Test fun attention_seeking_moves_have_a_hard_cap() {
        for (seed in 1..6) {
            val att = simulate(1f, 600_000L, seed).filter { it.second in seeking }.map { it.first }
            assertTrue("at most 12 in ten minutes: ${att.size}", att.size <= SpacoIdleDirector.MAX_IN_WINDOW)
            for (i in 1 until att.size) assertTrue("gap ${att[i] - att[i - 1]}", att[i] - att[i - 1] >= 20_000L)
            assertTrue("he does move a bit", att.isNotEmpty())
        }
    }

    @Test fun a_tired_spaco_waits_longer_between_big_moves() {
        val d = SpacoIdleDirector(Random(1))
        assertEquals(20_000L, d.attentionGapMs(1f)); assertEquals(40_000L, d.attentionGapMs(0f))
        val att = simulate(0.2f, 600_000L).filter { it.second in seeking }.map { it.first }
        for (i in 1 until att.size) assertTrue(att[i] - att[i - 1] >= d.attentionGapMs(0.2f))
    }

    @Test fun he_never_seeks_attention_in_the_first_seconds_of_a_screen() {
        for (seed in 1..20) {
            val early = simulate(1f, SpacoIdleDirector.QUIET_AFTER_SCREEN_MS, seed)
            assertTrue(early.none { it.second in seeking })
        }
    }

    @Test fun he_does_not_act_while_busy_or_talking_and_falls_asleep_when_nobody_touches_him() {
        val d = SpacoIdleDirector(Random(2)); d.screenOpened(0L)
        var t = 0L
        while (t < 60_000L) {
            assertEquals(SpacoIdleDirector.Action.NONE, d.tick(t, 1f, true, busy = true, talking = false, asleep = false, reduced = false))
            assertEquals(SpacoIdleDirector.Action.NONE, d.tick(t + 50, 1f, true, busy = false, talking = true, asleep = false, reduced = false))
            t += 100L
        }
        val acts = simulate(0.5f, 60_000L) { false }
        assertTrue("he sleeps after 45 s", acts.any { it.second == SpacoIdleDirector.Action.SLEEP && it.first >= SpacoIdleDirector.SLEEP_AFTER_MS })
        val touched = simulate(0.5f, 120_000L) { it % 10_000L == 0L }
        assertTrue("a touch every 10 s keeps him awake", touched.none { it.second == SpacoIdleDirector.Action.SLEEP })
    }

    @Test fun with_remove_animations_only_glances_and_sleep_remain() {
        val d = SpacoIdleDirector(Random(3)); d.screenOpened(0L)
        var t = 0L; val seen = HashSet<SpacoIdleDirector.Action>()
        while (t < 300_000L) { if (t < 40_000L) d.touch(t); seen += d.tick(t, 1f, true, false, false, false, reduced = true); t += 100L }
        assertTrue(seen.all { it == SpacoIdleDirector.Action.NONE || it == SpacoIdleDirector.Action.LOOK_AROUND || it == SpacoIdleDirector.Action.SLEEP })
    }

    @Test fun taps_shuffle_six_reactions_and_never_repeat_back_to_back() {
        val r = SpacoTapRules(Random(4))
        var t = 0L; val kinds = ArrayList<SpacoTapRules.Kind>()
        repeat(60) { t += 5_000L; kinds += r.tap(t) }
        for (i in 1 until kinds.size) assertNotEquals(kinds[i - 1], kinds[i])
        assertEquals(6, kinds.toSet().size); assertFalse(SpacoTapRules.Kind.CALM in kinds)
        for (i in 0 until 60 step 6) assertEquals("each bag has all six", 6, kinds.subList(i, i + 6).toSet().size)
    }

    @Test fun fast_tapping_gets_only_a_calm_squish() {
        val r = SpacoTapRules(Random(5))
        assertNotEquals(SpacoTapRules.Kind.CALM, r.tap(0)); r.tap(200); r.tap(400)
        assertEquals(SpacoTapRules.Kind.CALM, r.tap(600)); assertEquals(SpacoTapRules.Kind.CALM, r.tap(800))
        assertNotEquals(SpacoTapRules.Kind.CALM, r.tap(10_000))
    }

    // ---------------------------------------------------------------------------------------------- the speech bubble

    private val screen = BRect(0f, 0f, 360f, 640f)
    private val body = { x: Float, y: Float -> BRect(x - 22f, y - 44f, 44f, 44f) }
    private fun place(ax: Float, ay: Float, w: Float = 120f, h: Float = 34f, keep: List<BRect> = emptyList(), rtl: Boolean = false, prev: BubbleSide? = null, bounds: BRect = screen) =
        BubbleLayout.place(ax, ay, w, h, body(ax, ay + 12f), 22f, bounds, keep, rtl, prev)

    @Test fun the_bubble_comes_out_beside_the_mouth_with_the_tail_pointing_at_it() {
        val p = place(100f, 80f)
        assertEquals(BubbleSide.RIGHT, p.side)
        assertTrue("tail tip next to the mouth", Math.abs(p.tipX - 100f) <= BubbleLayout.MOUTH_HALF + 1.01f && p.tipY == 80f)
        assertTrue(p.rect.x > 100f); assertTrue(p.baseAlong in p.rect.y..p.rect.bottom)
    }

    @Test fun the_bubble_flips_to_the_other_side_near_the_edge_and_follows_a_right_to_left_language() {
        assertEquals(BubbleSide.LEFT, place(320f, 80f).side)
        assertEquals(BubbleSide.LEFT, place(200f, 80f, rtl = true).side)
        assertEquals(BubbleSide.RIGHT, place(40f, 80f, rtl = true).side)
    }

    @Test fun the_bubble_always_stays_inside_the_screen() {
        val rnd = Random(8)
        repeat(500) {
            val ax = rnd.nextFloat() * 360f; val ay = 40f + rnd.nextFloat() * 560f
            val p = place(ax, ay, 40f + rnd.nextFloat() * 110f, 28f + rnd.nextFloat() * 30f, rtl = rnd.nextBoolean())
            assertTrue("x ${p.rect.x} at $ax,$ay", p.rect.x >= 5.9f && p.rect.right <= 354.1f && p.rect.y >= 5.9f && p.rect.bottom <= 634.1f)
        }
    }

    @Test fun the_bubble_goes_below_him_when_there_is_no_room_at_the_sides_and_keeps_clear_of_controls() {
        val narrow = BRect(0f, 0f, 150f, 300f)
        assertEquals(BubbleSide.BELOW, place(75f, 50f, w = 120f, bounds = narrow).side)
        val button = BRect(230f, 60f, 120f, 40f)                      // sits right of him
        val p = place(200f, 80f, keep = listOf(button))
        assertEquals(BubbleSide.LEFT, p.side)
        assertEquals(0f, p.rect.overlap(button), 0f)
        for (k in listOf(BRect(0f, 540f, 360f, 100f), BRect(10f, 500f, 340f, 50f))) {
            val q = place(180f, 520f, keep = listOf(k))
            assertEquals(0f, q.rect.overlap(k), 0f)
        }
    }

    @Test fun the_bubble_keeps_its_side_while_it_is_still_fine() {
        val first = place(180f, 80f)
        assertEquals(BubbleSide.RIGHT, first.side)
        assertEquals(BubbleSide.LEFT, place(180f, 80f, prev = BubbleSide.LEFT).side)       // both fit: no flicker
        assertEquals(BubbleSide.LEFT, place(330f, 80f, prev = BubbleSide.RIGHT).side)      // the old side no longer fits
    }

    @Test fun the_guide_hovers_next_to_the_control_and_never_on_top_of_it() {
        val target = BRect(16f, 600f, 90f, 40f)                       // a bottom bar item
        val spot = BubbleLayout.guideSpot(target, 44f, screen, emptyList())
        assertEquals(0f, spot.overlap(target), 0f); assertTrue(spot.bottom <= 636f && spot.right <= 356f)
        val blocked = BubbleLayout.guideSpot(BRect(100f, 300f, 160f, 50f), 44f, screen, listOf(BRect(0f, 356f, 360f, 120f)))
        assertEquals(0f, blocked.overlap(BRect(0f, 356f, 360f, 120f)), 0f)
    }

    @Test fun a_line_appears_letter_by_letter_or_word_by_word_and_the_mouth_follows() {
        val t = "Great job! Keep going."
        assertEquals(0, MascotSpeech.shown(t, 0)); assertEquals(t.length, MascotSpeech.shown(t, MascotSpeech.revealMillis(t) + 1))
        var prev = 0
        for (ms in 0L..MascotSpeech.revealMillis(t) step 20L) { val n = MascotSpeech.shown(t, ms); assertTrue(n >= prev); prev = n }
        assertTrue("under two seconds", MascotSpeech.revealMillis(t) < 2_000L)
        val words = "Hello big world"
        val starts = setOf(0, 5, 6, 9, 10, 15)
        for (ms in 0L..MascotSpeech.revealMillis(words, true) step 25L) assertTrue(MascotSpeech.shown(words, ms, true) in starts)
        assertEquals(0f, MascotSpeech.mouthOpen(t, 0), 0f); assertEquals(0f, MascotSpeech.mouthOpen(t, t.length), 0f)
        assertTrue("a vowel opens wide", MascotSpeech.mouthOpen(t, 3) > 0.75f)          // "Gre" -> e
        assertTrue("a space is nearly shut", MascotSpeech.mouthOpen(t, 11) < 0.1f)
    }

    @Test fun every_line_and_guide_step_is_short_and_kind() {
        for (text in MascotLines.all()) assertTrue("$text: ${MascotSpeech.wordCount(text)} words", MascotSpeech.wordCount(text) <= MascotSpeech.MAX_WORDS)
        for (s in MascotGuide.steps) {
            assertTrue(s.text, MascotSpeech.wordCount(s.text) <= MascotSpeech.MAX_WORDS && s.text.length <= MascotLines.MAX_LEN)
            for (w in MascotLines.BANNED) assertFalse("'$w' in ${s.text}", Regex("\\b$w\\b", RegexOption.IGNORE_CASE).containsMatchIn(s.text))
        }
        assertEquals("ids are unique", MascotGuide.steps.size, MascotGuide.steps.map { it.id }.toSet().size)
    }

    // ---------------------------------------------------------------------------------------------- mood and guide

    @Test fun progress_sets_his_baseline_face_and_energy() {
        fun mood(f: MascotFacts, hour: Int = 12) = SpacoMoodRules.of(f, hour)
        assertEquals(MascotFace.HAPPY, mood(MascotFacts()).face)
        assertEquals(MascotFace.CONFUSED, mood(MascotFacts(offline = true)).face)
        assertEquals(MascotFace.WORRIED, mood(MascotFacts(streak = 5, answeredToday = 0), hour = 20).face)
        assertEquals("not worried in the morning", MascotFace.HAPPY, mood(MascotFacts(streak = 5, answeredToday = 0), hour = 9).face)
        assertEquals("not worried once learning started", MascotFace.HAPPY, mood(MascotFacts(streak = 5, answeredToday = 3, goalLeft = 7), hour = 20).face)
        assertEquals(MascotFace.DETERMINED, mood(MascotFacts(examDaysLeft = 5)).face)
        assertEquals(MascotFace.HAPPY, mood(MascotFacts(examDaysLeft = 40)).face)
        val low = mood(MascotFacts(streak = 0, goalLeft = 10, answeredToday = 0)).energy
        val high = mood(MascotFacts(streak = 20, goalLeft = 0, answeredToday = 10)).energy
        assertTrue(low < high); assertTrue(low in 0.2f..1f && high in 0.2f..1f)
        assertTrue(mood(MascotFacts(goalLeft = 0, answeredToday = 10)).proud)
    }

    @Test fun the_guide_shows_each_step_once_and_at_most_three_per_visit() {
        val first = MascotGuide.next(MascotScreen.HOME, emptySet())
        assertTrue(first.isNotEmpty() && first.size <= MascotGuide.MAX_STEPS)
        val seen = first.map { it.id }.toSet()
        assertTrue(MascotGuide.next(MascotScreen.HOME, seen).none { it.id in seen })
        assertTrue(MascotGuide.next(MascotScreen.QUIZ, emptySet()).isEmpty())
        assertTrue("no guide on the quiz, the reader or sign in", listOf(MascotScreen.QUIZ, MascotScreen.READER, MascotScreen.LOGIN, MascotScreen.SIGNUP, MascotScreen.ONBOARDING).all { MascotGuide.next(it, emptySet()).isEmpty() })
    }
}
