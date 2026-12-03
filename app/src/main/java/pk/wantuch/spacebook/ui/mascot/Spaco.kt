package pk.wantuch.spacebook.ui.mascot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pk.wantuch.spacebook.domain.mascot.EyeKind
import pk.wantuch.spacebook.domain.mascot.MascotFace
import pk.wantuch.spacebook.domain.mascot.MouthKind
import pk.wantuch.spacebook.domain.mascot.SpacoFaceSpec
import pk.wantuch.spacebook.domain.mascot.SpacoFaces
import pk.wantuch.spacebook.domain.mascot.SpacoPose
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * "Spaco", the SpaceBook mascot: a little blue planet-kid with an orange orbit ring, a gold star on its antenna and rosy cheeks.
 * Drawn only with a Canvas (no image, no vector file): sharp at any size, almost free to draw, and every part can move.
 * The drawing follows the approved design (docs/design/spaco-life-mock.html), on a 128 x 128 grid.
 *
 * This composable draws one still face (a screen that has Spaco in a fixed place). The living Spaco of the whole app is drawn from a
 * [SpacoPose] by [drawSpacoPose] in the overlay (MascotOverlay.kt). [walk] 0..1 swings the feet; [flip] mirrors it; [mouth] (0..1)
 * opens the mouth to speak. To add a face: a name in MascotFace and a row in domain/mascot/SpacoFaces.kt.
 */
@Composable
fun Spaco(face: MascotFace, modifier: Modifier = Modifier, size: Dp = 48.dp, walk: Float = 0f, flip: Boolean = false, description: String? = "SpaceBook mascot Spaco", mouth: Float? = null) {
    val pose = remember { SpacoPose() }
    val spec = SpacoFaces.of(face)
    Canvas(modifier.size(size).let { if (description != null) it.semantics { contentDescription = description } else it }) {
        // the pose is written here, inside the draw lambda, so a changed mouth or step redraws (the lambda captures the values)
        pose.face = face; pose.flip = if (flip) -1f else 1f; pose.walking = walk != 0f; pose.walkPhase = walk * 2f
        pose.talking = mouth != null; pose.mouth = mouth ?: 0f
        pose.lookX = spec.px; pose.lookY = spec.py; pose.armL = spec.armL; pose.armR = spec.armR
        val k = this.size.minDimension / 128f
        scale(k, k, pivot = Offset.Zero) { drawSpacoPose(pose, spec, showZz = true) }
    }
}

private val Body1 = Color(0xFF7DB8FF)
private val Body2 = Color(0xFF4C9AFF)
private val Body3 = Color(0xFF3A82E6)
private val Limb = Color(0xFF3F8EF0)
private val Foot = Color(0xFF1F5FB8)
private val Ring = Color(0xFFFF9F1A)
private val Gold = Color(0xFFFFC53D)
private val Ink = Color(0xFF1B2347)
private val Cheek = Color(0xFFFF8FA3)
private val Tongue = Color(0xFFFF7A8A)

private val bodyBrush = Brush.radialGradient(0f to Body1, 0.55f to Body2, 1f to Body3, center = Offset(46.8f, 42.6f), radius = 70f)

/** a 5-point star centred on 0,0 (reused, so drawing allocates nothing) */
internal val starPath: Path = Path().apply {
    for (i in 0 until 10) {
        val a = Math.toRadians((-90 + i * 36).toDouble())
        val r = if (i % 2 == 0) 1f else 0.42f
        val x = (r * cos(a)).toFloat(); val y = (r * sin(a)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
private val tmp = Path()
private val ringRect = Rect(8f, 90f, 112f, 90f)

private fun DrawScope.line(a: Offset, b: Offset, w: Float, c: Color = Ink) = drawLine(c, a, b, strokeWidth = w, cap = StrokeCap.Round)
private fun DrawScope.curve(x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float, w: Float, c: Color = Ink) {
    tmp.reset(); tmp.moveTo(x0, y0); tmp.quadraticTo(cx, cy, x1, y1)
    drawPath(tmp, c, style = Stroke(w, cap = StrokeCap.Round))
}

private fun DrawScope.ringArc(upper: Boolean, ry: Float) {
    tmp.reset()
    tmp.arcTo(Rect(8f, 90f - ry, 112f, 90f + ry), 180f, if (upper) 180f else -180f, true)
    drawPath(tmp, Ring, style = Stroke(5f, cap = StrokeCap.Round))
}

/**
 * Draws Spaco from [p] on a 128 x 128 grid (the caller scales and places it). Body squash and stretch, lean, mirror, antenna and ring swing,
 * the ring turning over, arm angles, eyes with blink and gaze, brows and the mouth (open while talking or yawning). Nothing is allocated.
 * [showZz]: the two small z of the still sleepy face (the living Spaco has floating letters instead).
 */
internal fun DrawScope.drawSpacoPose(p: SpacoPose, spec: SpacoFaceSpec, showZz: Boolean) = translate(0f, 8f) {
    val sq = p.squash
    val sx = 1f / sqrt(max(0.4f, sq))
    val feet = Offset(60f, 114f)
    withTransform({
        rotate(p.lean, feet)
        scale(p.flip, 1f, feet)
        scale(sx, sq, feet)
    }) {
        // antenna and its star (they swing and stretch with the body)
        withTransform({ rotate(p.antenna, Offset(60f, 18f)); scale(1f, 1f + (1f - sq) * 1.2f, Offset(60f, 18f)) }) {
            line(Offset(60f, 18f), Offset(60f, 9f), 3f, Limb)
            withTransform({ translate(60f, 6f); scale(7.5f, 7.5f, Offset.Zero) }) { drawPath(starPath, Gold) }
        }
        // feet swap places while walking
        val sw = if (p.walking) (sin(p.walkPhase * PI) * 4.0).toFloat() else 0f
        drawOval(Foot, Offset(35f + sw, 102f), Size(22f, 12f))
        drawOval(Foot, Offset(63f - sw, 102f), Size(22f, 12f))
        // arms: hang from the shoulder, the angle is how far they swing out and up
        withTransform({ translate(28f, 64f); rotate(p.armL, Offset.Zero) }) { drawOval(Limb, Offset(-7f, 1f), Size(14f, 22f)) }
        withTransform({ translate(92f, 64f); rotate(-p.armR, Offset.Zero) }) { drawOval(Limb, Offset(-7f, 1f), Size(14f, 22f)) }
        // the orbit ring turns over like a coin: the far half is behind the body, the near half in front
        val ct = cos(Math.toRadians(p.ringSpin.toDouble())).toFloat()
        val ry = max(0.8f, abs(9f * ct))
        rotate(-8f + p.ringWobble, Offset(60f, 90f)) { ringArc(upper = ct >= 0f, ry = ry) }
        drawCircle(bodyBrush, 44f, Offset(60f, 62f))
        curve(26f, 40f, 34f, 24f, 52f, 20f, 5f, Color.White.copy(alpha = .45f))
        rotate(-8f + p.ringWobble, Offset(60f, 90f)) { ringArc(upper = ct < 0f, ry = ry) }
        // the face slides a little toward where he looks
        translate(p.faceShiftX, p.faceShiftY) {
            val cr = if (spec.bigCheeks) 8f else 6f
            val ca = if (spec.bigCheeks) .9f else .6f
            drawCircle(Cheek.copy(alpha = ca), cr, Offset(30f, 68f)); drawCircle(Cheek.copy(alpha = ca), cr, Offset(90f, 68f))
            drawEyes(p, spec)
            when (spec.brow) {
                1 -> { line(Offset(33f, 38f), Offset(50f, 41f), 2.6f); line(Offset(87f, 38f), Offset(70f, 41f), 2.6f) }
                2 -> { curve(33f, 41f, 41f, 33f, 50f, 38f, 2.6f); curve(87f, 41f, 79f, 33f, 70f, 38f, 2.6f) }
                3 -> { line(Offset(33f, 36f), Offset(50f, 40f), 2.6f); line(Offset(87f, 41f), Offset(70f, 36f), 2.6f) }
                4 -> { line(Offset(32f, 36f), Offset(50f, 42f), 3f); line(Offset(88f, 36f), Offset(70f, 42f), 3f) }
                5 -> { line(Offset(33f, 38f), Offset(50f, 38f), 2.6f); curve(70f, 40f, 79f, 32f, 88f, 38f, 2.6f) }
            }
            drawMouth(p, spec)
        }
        if (showZz && spec.zz) {
            val c = Color(0xFF7C8DB5)
            for ((x, y, s) in listOf(Triple(90f, 16f, 7f), Triple(101f, 4f, 5f))) {
                line(Offset(x, y), Offset(x + s, y), 2f, c); line(Offset(x + s, y), Offset(x, y + s), 2f, c); line(Offset(x, y + s), Offset(x + s, y + s), 2f, c)
            }
        }
        if (spec.sweat) {
            tmp.reset(); tmp.moveTo(92f, 40f); tmp.quadraticTo(98f, 48f, 92f, 52f); tmp.quadraticTo(86f, 48f, 92f, 40f); tmp.close()
            drawPath(tmp, Color(0xFF9AD7FF))
        }
        if (spec.question) {
            tmp.reset(); tmp.moveTo(89f, 26f); tmp.cubicTo(89f, 12f, 106f, 12f, 106f, 25f); tmp.cubicTo(106f, 33f, 97f, 33f, 97f, 41f)
            drawPath(tmp, Color.White, style = Stroke(7f, cap = StrokeCap.Round))
            drawPath(tmp, Gold, style = Stroke(4f, cap = StrokeCap.Round))
            drawCircle(Color.White, 4.6f, Offset(97f, 48f)); drawCircle(Gold, 3f, Offset(97f, 48f))
        }
    }
}

private fun DrawScope.drawEyes(p: SpacoPose, spec: SpacoFaceSpec) {
    for ((i, cx) in listOf(42f, 78f).withIndex()) {
        val kind = if (spec.eye == EyeKind.WINK) (if (i == 0) EyeKind.OPEN else EyeKind.HAPPY) else spec.eye
        when (kind) {
            EyeKind.CLOSED -> curve(cx - 7f, 53f, cx, 59f, cx + 7f, 53f, 3f)
            EyeKind.HAPPY -> curve(cx - 7f, 56f, cx, 46f, cx + 7f, 56f, 3.2f)
            EyeKind.SLEEP -> line(Offset(cx - 7f, 53f), Offset(cx + 7f, 53f), 3f)
            else -> {
                val wide = kind == EyeKind.WIDE
                val r = if (wide) 10.5f else 8.5f
                val pr = if (wide) 3.5f else 5f
                val lid = if (kind == EyeKind.HALF) 0.45f else p.lid.coerceIn(0.08f, 1f)
                val px = cx + p.lookX * 3.5f; val py = 52f + p.lookY * 3f
                withTransform({ scale(1f, lid, Offset(cx, 52f)) }) {
                    drawCircle(Color.White, r, Offset(cx, 52f))
                    drawCircle(Ink, pr, Offset(px, py))
                    drawCircle(Color.White, 1.5f, Offset(px + 1.6f, py - 1.8f))
                }
            }
        }
    }
}

private fun DrawScope.drawMouth(p: SpacoPose, spec: SpacoFaceSpec) {
    val open = p.mouth.coerceIn(0f, 1.2f)
    if (p.talking) {
        val ry = 1.3f + open * 6.2f; val rx = 4.5f + open * 3f; val cy = 74f + ry * 0.55f
        drawOval(Ink, Offset(60f - rx, cy - ry), Size(rx * 2f, ry * 2f))
        if (open > 0.3f) drawOval(Tongue, Offset(60f - rx * .55f, cy + ry * .15f), Size(rx * 1.1f, ry * .76f))
        return
    }
    when (spec.mouth) {
        MouthKind.SMILE -> curve(50f, 72f, 60f, 82f, 70f, 72f, 3.2f)
        MouthKind.BIG -> {
            tmp.reset(); tmp.moveTo(46f, 70f); tmp.quadraticTo(60f, 92f, 74f, 70f); tmp.close(); drawPath(tmp, Ink)
            tmp.reset(); tmp.moveTo(52f, 80f); tmp.quadraticTo(60f, 76f, 68f, 80f); tmp.quadraticTo(60f, 86f, 52f, 80f); tmp.close(); drawPath(tmp, Tongue)
        }
        MouthKind.FLAT -> line(Offset(52f, 76f), Offset(68f, 76f), 3f)
        MouthKind.O -> drawOval(Ink, Offset(55f, 70.5f), Size(10f, 13f))
        MouthKind.FROWN -> curve(50f, 80f, 60f, 70f, 70f, 80f, 3.2f)
        MouthKind.THINK -> curve(54f, 76f, 62f, 74f, 68f, 72f, 3f)
        MouthKind.SMIRK -> curve(51f, 76f, 60f, 79f, 70f, 72f, 3.2f)
        MouthKind.WAVY -> {
            tmp.reset(); tmp.moveTo(50f, 77f); tmp.quadraticTo(55f, 72f, 60f, 77f); tmp.quadraticTo(65f, 82f, 70f, 77f)
            drawPath(tmp, Ink, style = Stroke(3f, cap = StrokeCap.Round))
        }
        MouthKind.YAWN -> {
            drawOval(Ink, Offset(60f - (6f + open * 3f), 78f - (5f + open * 8f)), Size((6f + open * 3f) * 2f, (5f + open * 8f) * 2f))
            drawOval(Tongue, Offset(60f - (3.5f + open * 2f), 82f + open * 4f - (2f + open * 2f)), Size((3.5f + open * 2f) * 2f, (2f + open * 2f) * 2f))
        }
        MouthKind.TALK -> { drawOval(Ink, Offset(53.5f, 71f), Size(13f, 10f)); drawOval(Tongue, Offset(56.5f, 76f), Size(7f, 4f)) }
    }
}
