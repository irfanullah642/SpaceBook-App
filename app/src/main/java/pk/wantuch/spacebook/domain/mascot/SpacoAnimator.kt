package pk.wantuch.spacebook.domain.mascot

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** One step of a clip: do something now, wait, change something smoothly over time, or wait until Spaco has landed. */
sealed class Step {
    class Act(val run: SpacoAnimator.() -> Unit) : Step()
    class Wait(val ms: Long) : Step()
    class Tween(val ms: Long, val ease: (Float) -> Float, val fn: SpacoAnimator.(Float) -> Unit) : Step()
    object Land : Step()
}

/**
 * A short piece of choreography. [priority]: a clip never interrupts a clip of higher priority. [loopFrom] >= 0 makes the clip repeat from
 * that step until something interrupts it (sleep). With "remove animations" only [reducedFace] is shown for [reducedMs] (null = the clip is skipped).
 */
class SpacoClip(
    val name: String,
    val priority: Int,
    val steps: List<Step>,
    val loopFrom: Int = -1,
    val reducedFace: MascotFace? = null,
    val reducedMs: Long = 900L,
    /** with "remove animations": also done at the start of the face-only version (e.g. falling asleep, waking up) */
    val reducedAct: (SpacoAnimator.() -> Unit)? = null,
)

class ClipBuilder {
    val steps = ArrayList<Step>()
    var loopFrom = -1
    fun act(f: SpacoAnimator.() -> Unit) { steps += Step.Act(f) }
    fun pause(ms: Long) { steps += Step.Wait(ms) }
    fun tween(ms: Long, ease: (Float) -> Float = Ease.linear, f: SpacoAnimator.(Float) -> Unit) { steps += Step.Tween(ms, ease, f) }
    fun land() { steps += Step.Land }
    fun loopHere() { loopFrom = steps.size }
}

fun clip(name: String, priority: Int, reducedFace: MascotFace? = null, reducedMs: Long = 900L, reducedAct: (SpacoAnimator.() -> Unit)? = null, build: ClipBuilder.() -> Unit): SpacoClip {
    val b = ClipBuilder().apply(build)
    return SpacoClip(name, priority, b.steps, b.loopFrom, reducedFace, reducedMs, reducedAct)
}

/**
 * Spaco's body, as a small pure state machine: time goes in ([step] with a number of milliseconds, so tests use a fake clock) and the
 * drawing parameters come out ([pose], [particles]). No Android, no clock of its own, no allocation while stepping.
 *
 * What it does: spring physics for squash and stretch, lean, the antenna and the ring (they follow the body a moment later), a ballistic
 * jump with a landing squash, breathing, random natural blinking, eyes that follow a point, a walk bob, the clips of [SpacoClips] (one
 * at a time, by priority), and a pool of effect pieces. With [reduced] ("remove animations") nothing moves: only faces, gaze and blinks.
 *
 * Units: dp of the host. [x] and [floorY] are where the feet are; the host decides the walking range.
 */
class SpacoAnimator(val sizeDp: Float, seed: Long = 1L) {
    companion object {
        const val MAX_PARTICLES = 36
        private const val SUBSTEP = 1f / 120f
        private val CONFETTI = intArrayOf(0xFFFF5C7A.toInt(), 0xFFFFC53D.toInt(), 0xFF22C7A0.toInt(), 0xFF0785FF.toInt(), 0xFFB45CFF.toInt(), 0xFFFF9F1A.toInt())
    }

    val pose = SpacoPose()
    val particles = Array(MAX_PARTICLES) { Particle() }
    val random = Random(seed)

    /** "remove animations": no movement, only faces, gaze and tiny blinks */
    var reduced = false
    /** 0..1, from the learner's progress (SpacoMood): how lively he is */
    var energy = 0.5f
    /** the face he returns to when a clip ends (from the mood) */
    var baseFace = MascotFace.HAPPY
    var face = MascotFace.HAPPY
    var asleep = false
    var talking = false
    /** the highest he may jump (dp): small in the top bar, which has no head room */
    var maxLift = sizeDp * 0.5f
    /** hovering over the screen (guide, flight): a slow bob and a lower frame rate while he waits */
    var floating = false

    var nowMs = 0L
        private set
    var x = 0f
        private set
    var floorY = 0f
        private set
    var lift = 0f
        private set
    var vx = 0f
        private set
    var flip = 1f
    private var vy = 0f
    var air = false
        private set
    private var dt = 0.016f
    private var prevVx = 0f

    // targets the clips write
    var tSquash = 1f
    var tLean = 0f
    var tAnt = 0f
    var tArmL: Float? = null
    var tArmR: Float? = null
    var spinV = 0f
    var walking = false
    var walkBob = 0f
    private var walkPhase = 0f
    private var lastFoot = 0

    // gaze
    private var gazeX = 0f
    private var gazeY = 0f
    private var hasGaze = false
    private var gazeFromPointer = false
    private var gazeStamp = 0L

    // springs
    private val sy = Spring(1f, 300f, 15f)
    private val rot = Spring(0f, 160f, 11f)
    private val ant = Spring(0f, 95f, 4.2f)
    private val ringW = Spring(0f, 70f, 3.4f)
    private val aL = Spring(12f, 230f, 17f)
    private val aR = Spring(12f, 230f, 17f)
    private val px = Spring(0f, 420f, 30f)
    private val py = Spring(0f, 420f, 30f)
    private val mo = Spring(0f, 560f, 42f)
    private val fx = Spring(0f, 120f, 14f)
    private val fy = Spring(0f, 120f, 14f)
    private val lid = Spring(1f, 900f, 50f)
    private val springs = arrayOf(sy, rot, ant, ringW, aL, aR, px, py, mo, fx, fy, lid)
    /** the ring turning over like a coin, in degrees (a full turn is 360) */
    var ringSpin = 0f

    private var nextBlinkMs = 1800L
    private var blinkEndMs = -1L

    // the clip being played
    private var clip: SpacoClip? = null
    private var pending: SpacoClip? = null
    private var idx = 0
    private var stepT = 0f
    val clipName: String? get() = clip?.name
    val clipPriority: Int get() = clip?.priority ?: 0

    // ----------------------------------------------------------------------------------------------- control

    fun placeAt(newX: Float, newFloorY: Float) { x = newX; floorY = newFloorY; vx = 0f; prevVx = 0f }

    /** Starts a clip unless a clip of higher priority is playing. Returns whether it started. */
    fun play(c: SpacoClip): Boolean {
        val cur = clip
        if (cur != null && c.priority < cur.priority) return false
        if (reduced) {
            val f = c.reducedFace ?: return false
            val extra = c.reducedAct
            startClip(SpacoClip(c.name, c.priority, listOf(Step.Act { face = f; extra?.invoke(this) }, Step.Wait(c.reducedMs))))
            return true
        }
        startClip(c)
        return true
    }

    /** Plays the clip when nothing is playing, otherwise right after the current one ends (one place in the queue). */
    fun queue(c: SpacoClip) { if (clip == null) play(c) else pending = c }

    fun interrupt() { clip = null; pending = null; resetTargets() }

    private fun startClip(c: SpacoClip) {
        if (clip != null) resetTargets()
        clip = c; idx = 0; stepT = 0f
    }

    private fun finishClip() {
        clip = null
        resetTargets()
        val p = pending
        pending = null
        if (p != null) play(p)
    }

    private fun resetTargets() {
        tSquash = 1f; tLean = 0f; tAnt = 0f; tArmL = null; tArmR = null
        walking = false; walkBob = 0f; spinV = 0f
        ringSpin = (ringSpin / 360f).roundToInt() * 360f
        if (!gazeFromPointer) hasGaze = false
        face = if (asleep) MascotFace.SLEEPY else baseFace
        if (!talking) mo.target = 0f
    }

    /** the learner's finger (or a clip's glance): -1..1 each way; a finger look fades out after a few seconds by itself */
    fun lookAt(nx: Float, ny: Float, fromPointer: Boolean = false) {
        gazeX = nx.coerceIn(-1f, 1f); gazeY = ny.coerceIn(-1f, 1f); hasGaze = true; gazeFromPointer = fromPointer; gazeStamp = nowMs
    }

    fun lookAway() { hasGaze = false; gazeFromPointer = false }

    /** the mouth opening while a line is spoken (0..1) */
    fun setMouth(open: Float) { mo.target = open.coerceIn(0f, 1.2f) }

    fun kick(squashV: Float = 0f, antV: Float = 0f, ringV: Float = 0f) {
        if (reduced) return
        sy.v += squashV; ant.v += antV; ringW.v += ringV
    }

    /** an instant squash (or stretch) that springs back */
    fun squashNow(value: Float) { if (!reduced) sy.x = value }

    /** jump by a fraction of his own height; never above [maxLift] */
    fun launch(fraction: Float) {
        if (reduced) return
        val h = min(fraction * sizeDp * (0.8f + 0.4f * energy), maxLift)
        if (h < 0.5f) return
        vy = sqrt(2f * gravity() * h)
        air = true
    }

    private fun gravity() = sizeDp * 36f

    /** walking and flying both move the body with this (it also makes the bob, the foot swap and the lean) */
    fun stopMoving() { vx = 0f; prevVx = 0f; walkBob = 0f }

    fun moveBodyTo(nx: Float, ny: Float = floorY, maxLean: Float = 5f) {
        val dx = nx - x
        vx = if (dt > 0f) dx / dt else 0f
        x = nx; floorY = ny
        if (walking) {
            walkPhase += abs(dx) / (sizeDp * 0.3f)
            val speed = min(1f, abs(vx) / (sizeDp * 3.6f))
            walkBob = abs(sin(walkPhase * PI.toFloat())) * sizeDp * 0.058f * speed
            val f = floor(walkPhase).toInt()
            if (f != lastFoot) { lastFoot = f; if (!reduced) sy.v -= 1.4f * speed }
        }
        tLean = (vx / (sizeDp * 1.25f)).coerceIn(-maxLean, maxLean)
    }

    // ----------------------------------------------------------------------------------------------- effects

    fun rnd(a: Float, b: Float) = a + random.nextFloat() * (b - a)
    private fun freeParticle(): Particle? { for (p in particles) if (!p.active) return p; return null }
    private fun headY() = floorY - lift - sizeDp * 0.55f

    fun confetti(n: Int) {
        if (reduced) return
        val down = maxLift < sizeDp * 0.4f
        val sc = sizeDp / 72f
        repeat(n) { i ->
            val p = freeParticle() ?: return
            val a = if (down) rnd(PI.toFloat() * 0.08f, PI.toFloat() * 0.92f) else rnd(-PI.toFloat() * 0.95f, -PI.toFloat() * 0.05f)
            val s = (if (down) rnd(80f, 220f) else rnd(120f, 300f)) * sc
            p.active = true; p.kind = Particle.CONFETTI; p.x = x; p.y = headY() + sizeDp * 0.2f
            p.vx = kotlin.math.cos(a) * s; p.vy = sin(a) * s; p.gravity = 520f * sc
            p.life = 0f; p.maxLife = rnd(1.1f, 1.7f); p.rot = rnd(0f, 6f); p.spin = rnd(-9f, 9f); p.scale = 1f; p.color = CONFETTI[i % CONFETTI.size]; p.text = ""
        }
    }

    fun sparks(n: Int) {
        if (reduced) return
        val sc = sizeDp / 72f
        repeat(n) { i ->
            val p = freeParticle() ?: return
            val a = rnd(0f, 2f * PI.toFloat()); val s = rnd(40f, 110f) * sc
            p.active = true; p.kind = Particle.SPARK; p.x = x; p.y = headY()
            p.vx = kotlin.math.cos(a) * s; p.vy = sin(a) * s - 30f * sc; p.gravity = 60f * sc
            p.life = 0f; p.maxLife = rnd(0.55f, 0.95f); p.rot = 0f; p.spin = rnd(-4f, 4f); p.scale = rnd(0.8f, 1.5f)
            p.color = if (i % 2 == 0) 0xFFFFC53D.toInt() else 0xFFFFFFFF.toInt(); p.text = ""
        }
    }

    /** a small letter or symbol that floats up (Z, a heart, a note, "?") */
    fun glyph(text: String, color: Int, dxFrac: Float = 0.3f, dyFrac: Float = 0f, vxFrac: Float = 0f, vyFrac: Float = -0.4f, life: Float = 1.4f, scale: Float = 1f) {
        if (reduced) return
        val p = freeParticle() ?: return
        p.active = true; p.kind = Particle.GLYPH; p.x = x + dxFrac * sizeDp; p.y = headY() + dyFrac * sizeDp
        p.vx = vxFrac * sizeDp; p.vy = vyFrac * sizeDp; p.gravity = 0f; p.life = 0f; p.maxLife = life; p.rot = 0f; p.spin = 0f; p.scale = scale; p.color = color; p.text = text
    }

    // ----------------------------------------------------------------------------------------------- the frame

    /** Advances everything by [dtMs] milliseconds (a long pause counts as at most 50 ms, so he never "catches up"). */
    fun step(dtMs: Long) {
        val ms = dtMs.coerceIn(0L, 50L)
        nowMs += ms
        dt = ms / 1000f
        advanceClip(ms.toFloat())
        if (!reduced) ballistic()
        targets()
        val n = ceil(dt / SUBSTEP).toInt().coerceAtLeast(1)
        val h = dt / n
        for (i in 0 until n) for (s in springs) s.step(h)
        if (!reduced) ringSpin += spinV * dt
        particlesStep()
        if (reduced) { sy.x = 1f; sy.v = 0f; rot.x = 0f; rot.v = 0f; ant.x = 0f; ant.v = 0f; ringW.x = 0f; ringW.v = 0f; aL.snap(); aR.snap() }
        writePose()
    }

    private fun advanceClip(dtMs: Float) {
        var budget = dtMs
        var guard = 0
        while (guard++ < 64) {
            val c = clip ?: return
            if (idx >= c.steps.size) {
                if (c.loopFrom in 0 until c.steps.size) { idx = c.loopFrom; stepT = 0f; continue }
                finishClip(); return
            }
            when (val s = c.steps[idx]) {
                is Step.Act -> { s.run(this); idx++ }
                is Step.Wait -> {
                    if (stepT + budget >= s.ms) { budget -= (s.ms - stepT); stepT = 0f; idx++ } else { stepT += budget; return }
                }
                is Step.Tween -> {
                    if (stepT + budget >= s.ms) { s.fn(this, s.ease(1f)); budget -= (s.ms - stepT); stepT = 0f; idx++ }
                    else { stepT += budget; s.fn(this, s.ease(stepT / s.ms)); return }
                }
                Step.Land -> { if (air) return else idx++ }
            }
        }
    }

    private fun ballistic() {
        if (air || lift > 0f) {
            vy -= gravity() * dt
            lift += vy * dt
            if (lift <= 0f && vy < 0f) {
                val imp = -vy
                lift = 0f; vy = 0f; air = false
                val sc = 72f / sizeDp
                sy.x = 1f - (imp / (sizeDp * 20f)).coerceIn(0.04f, 0.32f); sy.v = 0f
                ant.v += imp * sc * 0.02f; ringW.v += imp * sc * 0.012f
            }
        }
    }

    private fun targets() {
        val spec = SpacoFaces.of(face)
        val t = nowMs / 1000f
        val breath = if (reduced) 0f else sin(t * 2f * PI.toFloat() / (3.6f / (0.7f + energy * 0.6f))) * (if (asleep) 0.03f else 0.012f)
        sy.target = tSquash + breath
        rot.target = tLean
        ant.target = tAnt
        aL.target = tArmL ?: spec.armL
        aR.target = tArmR ?: spec.armR
        // drag: the antenna and the ring lag behind when the body speeds up or slows down
        if (!reduced && dt > 0f) {
            val ax = (vx - prevVx) / dt
            val sc = 72f / sizeDp
            ant.v += -ax * flip * sc * 0.0035f * dt * 30f
            ringW.v += -ax * flip * sc * 0.0016f * dt * 30f
        }
        prevVx = vx
        // gaze
        if (hasGaze && gazeFromPointer && nowMs - gazeStamp > 2500L) hasGaze = false
        if (asleep) { px.target = 0f; py.target = 0.5f; fx.target = 0f; fy.target = 0f }
        else {
            val gx = if (hasGaze) gazeX else spec.px
            val gy = if (hasGaze) gazeY else spec.py
            px.target = gx; py.target = gy; fx.target = gx * 2.2f; fy.target = gy * 1.2f
        }
        // blink: tiny, natural, never while asleep or with closed eyes; also with "remove animations" (lids only)
        if (blinkEndMs >= 0L && nowMs >= blinkEndMs) { lid.target = 1f; blinkEndMs = -1L }
        if (nowMs >= nextBlinkMs) {
            if (!asleep && spec.canBlink) {
                lid.target = 0f; blinkEndMs = nowMs + 95L
                val gap = if (random.nextFloat() < 0.18f) 260f else rnd(2200f, 5600f) / (0.8f + 0.4f * energy)
                nextBlinkMs = nowMs + gap.toLong()
            } else nextBlinkMs = nowMs + 1500L
        }
    }

    private fun particlesStep() {
        for (p in particles) {
            if (!p.active) continue
            p.life += dt
            if (p.life > p.maxLife) { p.active = false; continue }
            p.vy += p.gravity * dt; p.x += p.vx * dt; p.y += p.vy * dt; p.rot += p.spin * dt
        }
    }

    private fun writePose() {
        val p = pose
        p.face = face; p.x = x; p.floorY = floorY
        val hover = if (floating && !reduced) (sin(nowMs / 1000f * 3f) * 0.04f + 0.04f) * sizeDp else 0f
        p.lift = lift + hover
        p.squash = sy.x; p.lean = rot.x; p.antenna = ant.x; p.ringWobble = ringW.x; p.ringSpin = ringSpin
        p.armL = aL.x; p.armR = aR.x; p.lookX = px.x; p.lookY = py.x; p.lid = lid.x.coerceIn(0f, 1f)
        p.mouth = mo.x.coerceIn(0f, 1.2f); p.talking = talking; p.flip = flip; p.bob = walkBob; p.walkPhase = walkPhase; p.walking = walking
        p.asleep = asleep; p.faceShiftX = fx.x; p.faceShiftY = fy.x
    }

    // ----------------------------------------------------------------------------------------------- power

    private fun particlesActive(): Boolean { for (p in particles) if (p.active) return true; return false }

    /** true while something is moving: the host then draws every frame; otherwise a slow tick is enough */
    fun hasWork(): Boolean {
        if (clip != null || talking || air || lift > 0f || spinV != 0f || particlesActive()) return true
        for (s in springs) {
            // the body breathes all the time, so its height only counts as moving when it is clearly away from its resting value
            val still = if (s === sy) abs(s.x - tSquash) < 0.04f && abs(s.v) < 0.12f else s.settled()
            if (!still) return true
        }
        return false
    }

    /** how long the host may sleep between draws: 0 = every frame, then 33 ms hovering, 80 ms idle (breathing), 160 ms asleep, 400 ms with reduced motion */
    fun frameGapMs(): Long = when {
        asleep && (clip == null || clip!!.loopFrom >= 0) -> 160L   // sleeping (breathing, the floating Z): about 6 frames a second
        hasWork() -> 0L
        floating -> 33L
        asleep -> 160L
        reduced -> 400L
        else -> 80L
    }
}
