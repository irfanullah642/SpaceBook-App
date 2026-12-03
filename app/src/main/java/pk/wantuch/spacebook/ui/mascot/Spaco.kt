package pk.wantuch.spacebook.ui.mascot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pk.wantuch.spacebook.domain.mascot.MascotFace

/**
 * "Spaco", the SpaceBook mascot: a little blue planet-kid with an orange orbit ring, a gold star on its antenna and rosy cheeks.
 * Drawn only with a Canvas (no image, no vector file): sharp at any size, almost free to draw, and every part can move.
 * The drawing follows the approved design (docs/design/mascot-onboarding.html), on a 120 x 128 grid.
 *
 * [walk] 0..1 swings the feet (the walker animates it only while it moves); [flip] mirrors it to face the other way.
 * To add a face, add a name in [MascotFace] and a row in [look] below.
 */
@Composable
fun Spaco(face: MascotFace, modifier: Modifier = Modifier, size: Dp = 48.dp, walk: Float = 0f, flip: Boolean = false, description: String? = "SpaceBook mascot Spaco") {
    Canvas(modifier.size(size).let { if (description != null) it.semantics { contentDescription = description } else it }) {
        val k = this.size.minDimension / 128f
        scale(k, k, pivot = Offset.Zero) {
            if (flip) scale(-1f, 1f, pivot = Offset(60f, 0f)) { drawSpaco(look(face), walk) } else drawSpaco(look(face), walk)
        }
    }
}

internal enum class Eye { OPEN, WIDE, CLOSED, HAPPY, SLEEP, WINK }
internal enum class Mouth { SMILE, BIG, FLAT, O, FROWN, TALK, THINK }
internal enum class Arms { DOWN, UP, WAVE, THINK }

/** What one face is made of: the eyes, where the pupils look (-1..1), the eyebrows (0 none, 1 worried, 2 raised, 3 thinking), the mouth, the arms, and extras. */
internal data class Look(val eye: Eye, val mouth: Mouth, val px: Float = 0f, val py: Float = 0f, val brow: Int = 0, val arms: Arms = Arms.DOWN, val zz: Boolean = false, val sweat: Boolean = false)

internal fun look(f: MascotFace): Look = when (f) {
    MascotFace.HAPPY -> Look(Eye.OPEN, Mouth.SMILE)
    MascotFace.CHEER -> Look(Eye.HAPPY, Mouth.BIG, arms = Arms.UP)
    MascotFace.SLEEPY -> Look(Eye.SLEEP, Mouth.FLAT, zz = true)
    MascotFace.THINKING -> Look(Eye.OPEN, Mouth.THINK, px = -1f, py = -1f, brow = 3, arms = Arms.THINK)
    MascotFace.SURPRISED -> Look(Eye.WIDE, Mouth.O, brow = 2)
    MascotFace.SAD -> Look(Eye.OPEN, Mouth.FROWN, py = 1f, brow = 1)
    MascotFace.WINK -> Look(Eye.WINK, Mouth.SMILE)
    MascotFace.TALK -> Look(Eye.OPEN, Mouth.TALK)
    MascotFace.LOOK_LEFT -> Look(Eye.OPEN, Mouth.SMILE, px = -1f)
    MascotFace.LOOK_RIGHT -> Look(Eye.OPEN, Mouth.SMILE, px = 1f)
    MascotFace.LOOK_USER -> Look(Eye.OPEN, Mouth.SMILE)
    MascotFace.BLINK -> Look(Eye.CLOSED, Mouth.SMILE)
    MascotFace.WAVE -> Look(Eye.HAPPY, Mouth.BIG, arms = Arms.WAVE)
    MascotFace.WORRIED -> Look(Eye.OPEN, Mouth.FLAT, brow = 1, sweat = true)
}

private val Body = Color(0xFF4C9AFF)
private val Limb = Color(0xFF3F8EF0)
private val Foot = Color(0xFF1F5FB8)
private val Ring = Color(0xFFFF9F1A)
private val Gold = Color(0xFFFFC53D)
private val Ink = Color(0xFF1B2347)
private val Cheek = Color(0xFFFF8FA3)

private fun DrawScope.line(a: Offset, b: Offset, w: Float, c: Color = Ink) = drawLine(c, a, b, strokeWidth = w, cap = StrokeCap.Round)
private fun DrawScope.curve(x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float, w: Float, c: Color = Ink) =
    drawPath(Path().apply { moveTo(x0, y0); quadraticTo(cx, cy, x1, y1) }, c, style = Stroke(w, cap = StrokeCap.Round))
private fun DrawScope.limb(cx: Float, cy: Float, rx: Float, ry: Float, deg: Float) =
    rotate(deg, Offset(cx, cy)) { drawOval(Limb, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2)) }

private fun DrawScope.drawSpaco(l: Look, walk: Float) = translate(0f, 8f) {
    // antenna and its star
    line(Offset(60f, 18f), Offset(60f, 9f), 3f, Limb)
    drawPath(Path().apply {
        for (i in 0 until 10) {
            val a = Math.toRadians((-90 + i * 36).toDouble())
            val r = if (i % 2 == 0) 7.5f else 3.2f
            val x = 60f + (r * Math.cos(a)).toFloat(); val y = 6f + (r * Math.sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }, Gold)
    // feet (they swap places while walking)
    val sw = (kotlin.math.sin(walk * 2f * Math.PI) * 4.0).toFloat()
    drawOval(Foot, Offset(35f + sw, 102f), Size(22f, 12f))
    drawOval(Foot, Offset(63f - sw, 102f), Size(22f, 12f))
    // arms
    when (l.arms) {
        Arms.DOWN -> { limb(22f, 78f, 7f, 10f, 20f); limb(98f, 78f, 7f, 10f, -20f) }
        Arms.UP -> { limb(18f, 48f, 7f, 11f, -25f); limb(102f, 48f, 7f, 11f, 25f) }
        Arms.WAVE -> { limb(22f, 78f, 7f, 10f, 20f); limb(104f, 42f, 7f, 11f, 30f) }
        Arms.THINK -> { limb(22f, 78f, 7f, 10f, 20f); limb(80f, 86f, 7f, 10f, 60f) }
    }
    // body, shine, orbit ring, cheeks
    drawCircle(Body, 44f, Offset(60f, 62f))
    curve(26f, 40f, 34f, 24f, 52f, 20f, 5f, Color.White.copy(alpha = .45f))
    rotate(-8f, Offset(60f, 90f)) { drawOval(Ring, Offset(8f, 81f), Size(104f, 18f), style = Stroke(5f)) }
    drawCircle(Cheek.copy(alpha = .6f), 6f, Offset(30f, 68f)); drawCircle(Cheek.copy(alpha = .6f), 6f, Offset(90f, 68f))
    // eyes
    for ((i, cx) in listOf(42f, 78f).withIndex()) {
        val kind = if (l.eye == Eye.WINK) (if (i == 0) Eye.OPEN else Eye.HAPPY) else l.eye
        when (kind) {
            Eye.CLOSED -> curve(cx - 7f, 53f, cx, 59f, cx + 7f, 53f, 3f)
            Eye.HAPPY -> curve(cx - 7f, 56f, cx, 46f, cx + 7f, 56f, 3.2f)
            Eye.SLEEP -> line(Offset(cx - 7f, 53f), Offset(cx + 7f, 53f), 3f)
            else -> {
                val wide = kind == Eye.WIDE
                val r = if (wide) 10.5f else 8.5f
                val pr = if (wide) 3.5f else 5f
                val px = cx + l.px * 3.5f; val py = 52f + l.py * 3f
                drawCircle(Color.White, r, Offset(cx, 52f))
                drawCircle(Ink, pr, Offset(px, py))
                drawCircle(Color.White, 1.5f, Offset(px + 1.6f, py - 1.8f))
            }
        }
    }
    // eyebrows
    when (l.brow) {
        1 -> { line(Offset(33f, 38f), Offset(50f, 41f), 2.6f); line(Offset(87f, 38f), Offset(70f, 41f), 2.6f) }
        2 -> { curve(33f, 41f, 41f, 33f, 50f, 38f, 2.6f); curve(87f, 41f, 79f, 33f, 70f, 38f, 2.6f) }
        3 -> { line(Offset(33f, 36f), Offset(50f, 40f), 2.6f); line(Offset(87f, 41f), Offset(70f, 36f), 2.6f) }
    }
    // mouth
    when (l.mouth) {
        Mouth.SMILE -> curve(50f, 72f, 60f, 82f, 70f, 72f, 3.2f)
        Mouth.BIG -> {
            drawPath(Path().apply { moveTo(46f, 70f); quadraticTo(60f, 92f, 74f, 70f); close() }, Ink)
            drawPath(Path().apply { moveTo(52f, 80f); quadraticTo(60f, 76f, 68f, 80f); quadraticTo(60f, 86f, 52f, 80f); close() }, Color(0xFFFF7A8A))
        }
        Mouth.FLAT -> line(Offset(52f, 76f), Offset(68f, 76f), 3f)
        Mouth.O -> drawOval(Ink, Offset(55f, 70.5f), Size(10f, 13f))
        Mouth.FROWN -> curve(50f, 80f, 60f, 70f, 70f, 80f, 3.2f)
        Mouth.TALK -> { drawOval(Ink, Offset(53.5f, 71f), Size(13f, 10f)); drawOval(Color(0xFFFF7A8A), Offset(56.5f, 76f), Size(7f, 4f)) }
        Mouth.THINK -> curve(54f, 76f, 62f, 74f, 68f, 72f, 3f)
    }
    if (l.zz) {
        // two small "z" made of lines, so no font is needed
        for ((x, y, s) in listOf(Triple(90f, 16f, 7f), Triple(101f, 4f, 5f))) {
            val c = Color(0xFF7C8DB5)
            line(Offset(x, y), Offset(x + s, y), 2f, c); line(Offset(x + s, y), Offset(x, y + s), 2f, c); line(Offset(x, y + s), Offset(x + s, y + s), 2f, c)
        }
    }
    if (l.sweat) drawPath(Path().apply { moveTo(92f, 40f); quadraticTo(98f, 48f, 92f, 52f); quadraticTo(86f, 48f, 92f, 40f); close() }, Color(0xFF9AD7FF))
}
