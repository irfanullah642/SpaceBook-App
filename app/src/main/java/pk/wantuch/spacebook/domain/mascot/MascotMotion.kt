package pk.wantuch.spacebook.domain.mascot

import kotlin.random.Random

/**
 * Where Spaco goes and what it does while it rests: a plan for the top bar. Pure rules, so they are unit-tested.
 * Positions are fractions 0..1 of the free width of the bar. The screen runs one [Step] at a time: walk to [Step.x] (taking
 * [Step.walkMs]), then rest [Step.restMs] with the given [Step.idle] behaviours. With reduced motion there is no walk: Spaco stays
 * where it is and only changes its face now and then (so nothing moves and almost nothing is drawn).
 */
object MascotMotion {
    const val MIN_HOP = 0.22f
    const val MIN_REST_MS = 6_000L
    const val MAX_REST_MS = 14_000L
    const val MIN_REDUCED_REST_MS = 12_000L
    const val MAX_REDUCED_REST_MS = 24_000L
    /** how long a full-width walk takes; a short hop is proportionally quicker, never under [MIN_WALK_MS] */
    const val FULL_WALK_MS = 2_400L
    const val MIN_WALK_MS = 700L

    enum class Idle { BLINK, LOOK_AROUND, LOOK_USER, SMILE, WINK, SLEEPY, THINK }

    data class Step(val x: Float, val walkMs: Long, val restMs: Long, val idle: List<Idle>, val face: MascotFace?)

    private val faces = listOf(MascotFace.HAPPY, MascotFace.WINK, MascotFace.THINKING, MascotFace.HAPPY, MascotFace.CHEER)

    /** the next step from position [from]. [sleepy] makes it rest with a sleepy face (e.g. the streak is at risk). */
    fun next(from: Float, random: Random, reduced: Boolean = false, sleepy: Boolean = false): Step {
        val start = from.coerceIn(0f, 1f)
        if (reduced) {
            return Step(start, 0L, random.nextLong(MIN_REDUCED_REST_MS, MAX_REDUCED_REST_MS + 1), listOf(Idle.BLINK), if (sleepy) MascotFace.SLEEPY else faces[random.nextInt(faces.size)])
        }
        var x = random.nextFloat()
        var guard = 0
        while (kotlin.math.abs(x - start) < MIN_HOP && guard++ < 8) x = random.nextFloat()
        if (kotlin.math.abs(x - start) < MIN_HOP) x = if (start < 0.5f) 1f else 0f   // always a real move
        val walk = (kotlin.math.abs(x - start) * FULL_WALK_MS).toLong().coerceAtLeast(MIN_WALK_MS)
        val rest = random.nextLong(MIN_REST_MS, MAX_REST_MS + 1)
        val pool = if (sleepy) listOf(Idle.BLINK, Idle.SLEEPY) else listOf(Idle.BLINK, Idle.LOOK_AROUND, Idle.LOOK_USER, Idle.SMILE, Idle.WINK, Idle.THINK)
        val idle = List(random.nextInt(2, 4)) { pool[random.nextInt(pool.size)] }.distinctConsecutive()
        return Step(x.coerceIn(0f, 1f), walk, rest, idle, if (sleepy) MascotFace.SLEEPY else faces[random.nextInt(faces.size)])
    }

    /** how a face is looking for an idle behaviour */
    fun faceFor(i: Idle): MascotFace = when (i) {
        Idle.BLINK -> MascotFace.BLINK
        Idle.LOOK_AROUND -> MascotFace.LOOK_LEFT
        Idle.LOOK_USER -> MascotFace.LOOK_USER
        Idle.SMILE -> MascotFace.HAPPY
        Idle.WINK -> MascotFace.WINK
        Idle.SLEEPY -> MascotFace.SLEEPY
        Idle.THINK -> MascotFace.THINKING
    }

    private fun <T> List<T>.distinctConsecutive(): List<T> = fold(ArrayList<T>()) { acc, v -> if (acc.lastOrNull() != v) acc.add(v); acc }
}
