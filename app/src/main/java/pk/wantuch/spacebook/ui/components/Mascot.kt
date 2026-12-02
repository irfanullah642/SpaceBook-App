package pk.wantuch.spacebook.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How the mascot looks: smiling, cheering (lesson done, goal reached) or sleepy (a streak at risk, nothing learned yet today). */
enum class MascotMood { HAPPY, CHEER, SLEEPY }

/**
 * "Space", SpaceBook's small blue planet with an orange ring. Drawn with a Canvas, so it needs no image, stays sharp at every size and costs
 * almost nothing to draw (the app runs on phones with 2 GB of memory).
 */
@Composable
fun Mascot(modifier: Modifier = Modifier, diameter: Dp = 56.dp, mood: MascotMood = MascotMood.HAPPY) {
    val body = Color(0xFF4C9AFF)
    val ring = Color(0xFFFF9F1A)
    val ink = Color(0xFF1B2347)
    Canvas(modifier.size(diameter).semantics { contentDescription = "SpaceBook mascot" }) {
        val w = this.size.minDimension
        val c = Offset(w / 2f, w / 2f)
        rotate(-18f, pivot = c) {
            drawOval(ring, topLeft = Offset(0f, w * 0.36f), size = Size(w, w * 0.28f), style = Stroke(width = w * 0.07f))
        }
        drawCircle(body, radius = w * 0.32f, center = c)
        val eyeY = w * 0.44f
        val eyeDx = w * 0.12f
        val eyeR = w * 0.075f
        if (mood == MascotMood.SLEEPY) {
            for (dx in listOf(-eyeDx, eyeDx)) {
                drawLine(Color.White, Offset(c.x + dx - eyeR, eyeY), Offset(c.x + dx + eyeR, eyeY), strokeWidth = w * 0.035f, cap = StrokeCap.Round)
            }
        } else {
            for (dx in listOf(-eyeDx, eyeDx)) {
                drawCircle(Color.White, eyeR, Offset(c.x + dx, eyeY))
                drawCircle(ink, eyeR * 0.5f, Offset(c.x + dx + eyeR * 0.15f, eyeY + eyeR * 0.1f))
            }
        }
        val mouthTop = w * 0.52f
        when (mood) {
            MascotMood.CHEER -> drawArc(
                ink, startAngle = 0f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(c.x - w * 0.12f, mouthTop), size = Size(w * 0.24f, w * 0.17f),
            )
            MascotMood.SLEEPY -> drawLine(ink, Offset(c.x - w * 0.07f, mouthTop + w * 0.06f), Offset(c.x + w * 0.07f, mouthTop + w * 0.06f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
            MascotMood.HAPPY -> drawArc(
                ink, startAngle = 20f, sweepAngle = 140f, useCenter = false,
                topLeft = Offset(c.x - w * 0.1f, mouthTop - w * 0.03f), size = Size(w * 0.2f, w * 0.14f),
                style = Stroke(width = w * 0.03f, cap = StrokeCap.Round),
            )
        }
    }
}
