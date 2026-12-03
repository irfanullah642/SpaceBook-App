package pk.wantuch.spacebook.domain.mascot

import kotlin.math.abs

/** A damped spring: [x] chases [target]; a small k and d make it wobble (follow-through), a large one makes it snap. */
class Spring(var x: Float, val k: Float, val d: Float) {
    var v = 0f
    var target = x
    fun step(dt: Float) {
        val a = k * (target - x) - d * v
        v += a * dt
        x += v * dt
    }
    fun settled(): Boolean = abs(x - target) < 0.002f && abs(v) < 0.02f
    fun snap() { x = target; v = 0f }
}

/**
 * Everything the drawing needs for one frame; the animator fills it, the Canvas reads it. One object that is reused (no allocation per frame).
 * Lengths are in dp of the host (feet position [x], [floorY]); [lift] is the height above the floor.
 */
class SpacoPose {
    var face = MascotFace.HAPPY
    var x = 0f
    var floorY = 0f
    var lift = 0f
    /** body height factor (1 = normal, below 1 = squashed, above 1 = stretched); the width follows so the volume stays */
    var squash = 1f
    /** body tilt in degrees (positive = clockwise), already in screen direction before the flip */
    var lean = 0f
    var antenna = 0f
    var ringWobble = 0f
    /** the ring turns over like a coin: degrees, 0 = normal */
    var ringSpin = 0f
    var armL = 12f
    var armR = 12f
    var lookX = 0f
    var lookY = 0f
    /** 1 = eyes open, 0 = closed (a blink); used only when the face has open eyes */
    var lid = 1f
    /** how far the mouth is open (0..1) while talking or yawning */
    var mouth = 0f
    var talking = false
    /** 1 = faces right, -1 = faces left (the whole drawing is mirrored) */
    var flip = 1f
    var bob = 0f
    var walkPhase = 0f
    var walking = false
    var asleep = false
    var faceShiftX = 0f
    var faceShiftY = 0f
}

/** One effect piece (confetti, sparkle star or a floating letter); lives in the host's dp space, fixed pool, never allocated while drawing. */
class Particle {
    var active = false
    var kind = CONFETTI
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var gravity = 0f
    var life = 0f
    var maxLife = 1f
    var rot = 0f
    var spin = 0f
    var scale = 1f
    var color = 0
    var text = ""

    companion object {
        const val CONFETTI = 0
        const val SPARK = 1
        const val GLYPH = 2
    }
}

object Ease {
    val linear: (Float) -> Float = { it }
    val inOut: (Float) -> Float = { u -> if (u < 0.5f) 2f * u * u else 1f - (-2f * u + 2f).let { it * it } / 2f }
}
