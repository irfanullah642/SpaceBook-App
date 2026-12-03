package pk.wantuch.spacebook.domain.mascot

import kotlin.random.Random

/**
 * What Spaco does when nobody asks, and when. Pure rules with a clock that is passed in, so the tests use a fake one.
 *  - He looks around often (cheap), walks now and then, and falls asleep after [SLEEP_AFTER_MS] without a touch.
 *  - The attention-seeking moves (hop, wave, ring spin, stretch, dance) share one hard cap: at most one every 20 s (up to 40 s when he is tired),
 *    at most [MAX_IN_WINDOW] in ten minutes, never in the first [QUIET_AFTER_SCREEN_MS] of a screen, never while he talks or is busy.
 *  - With "remove animations" only glances (faces) and sleeping remain.
 */
class SpacoIdleDirector(private val random: Random) {
    enum class Action { NONE, LOOK_AROUND, HOP, WAVE, RING_SPIN, STRETCH, DANCE, WALK, SLEEP }

    companion object {
        const val SLEEP_AFTER_MS = 45_000L
        const val QUIET_AFTER_SCREEN_MS = 6_000L
        const val WINDOW_MS = 600_000L
        const val MAX_IN_WINDOW = 12
        const val BASE_GAP_MS = 20_000L
        private val attentionPool = listOf(Action.HOP, Action.WAVE, Action.RING_SPIN, Action.STRETCH, Action.DANCE)
    }

    private var nextTick = 0L
    private var lastTouch = 0L
    private var screenAt = 0L
    private var lastAttention = -1L
    private val attention = ArrayList<Long>()

    /** the learner touched the app or Spaco: the sleep timer starts again */
    fun touch(now: Long) { lastTouch = now }

    fun screenOpened(now: Long) { screenAt = now; lastTouch = now }

    fun attentionGapMs(energy: Float): Long = BASE_GAP_MS + ((1f - energy.coerceIn(0f, 1f)) * 20_000f).toLong()

    fun canSeekAttention(now: Long, energy: Float): Boolean {
        if (now - screenAt < QUIET_AFTER_SCREEN_MS) return false
        if (lastAttention >= 0L && now - lastAttention < attentionGapMs(energy)) return false
        attention.removeAll { now - it >= WINDOW_MS }
        return attention.size < MAX_IN_WINDOW
    }

    /** called often (a cheap check); returns what to do now, usually [Action.NONE] */
    fun tick(now: Long, energy: Float, canWalk: Boolean, busy: Boolean, talking: Boolean, asleep: Boolean, reduced: Boolean): Action {
        if (now < nextTick) return Action.NONE
        nextTick = now + random.nextLong(1_800L, 4_001L)
        if (busy || talking || asleep) return Action.NONE
        if (now - lastTouch >= SLEEP_AFTER_MS) return Action.SLEEP
        if (reduced) return if (random.nextFloat() < 0.2f) Action.LOOK_AROUND else Action.NONE
        val r = random.nextFloat()
        if (r < 0.30f) return Action.LOOK_AROUND
        if (r < 0.30f + 0.5f * energy && canSeekAttention(now, energy)) {
            lastAttention = now
            attention += now
            return attentionPool[random.nextInt(attentionPool.size)]
        }
        if (r < 0.8f && canWalk) return Action.WALK
        return Action.NONE
    }
}

/**
 * What a tap on Spaco does: a shuffled bag of six reactions (so the same one never comes twice in a row and all of them appear),
 * and when the learner taps fast (more than 3 taps in 4 seconds) only a calm little squish: he never gets annoying.
 */
class SpacoTapRules(private val random: Random) {
    enum class Kind { POKE, GIGGLE, RING, HOP, WAVE, SURPRISE, CALM }

    private val bag = ArrayList<Kind>()
    private var last: Kind? = null
    private val times = ArrayList<Long>()

    fun tap(now: Long): Kind {
        times.removeAll { now - it > 4_000L }
        times += now
        if (times.size > 3) return Kind.CALM
        if (bag.isEmpty()) refill()
        val k = bag.removeAt(bag.size - 1)
        last = k
        return k
    }

    private fun refill() {
        bag += listOf(Kind.POKE, Kind.GIGGLE, Kind.RING, Kind.HOP, Kind.WAVE, Kind.SURPRISE).shuffled(random)
        if (bag.last() == last) { val t = bag[0]; bag[0] = bag[bag.size - 1]; bag[bag.size - 1] = t }
    }
}
