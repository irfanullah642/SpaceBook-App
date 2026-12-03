package pk.wantuch.spacebook.domain.mascot

import kotlin.math.max
import kotlin.math.min

data class BRect(val x: Float, val y: Float, val w: Float, val h: Float) {
    val right: Float get() = x + w
    val bottom: Float get() = y + h
    val centerX: Float get() = x + w / 2f
    val centerY: Float get() = y + h / 2f
    /** the area two rectangles share (0 when they do not touch) */
    fun overlap(o: BRect): Float {
        val ow = min(right, o.right) - max(x, o.x)
        val oh = min(bottom, o.bottom) - max(y, o.y)
        return if (ow > 0f && oh > 0f) ow * oh else 0f
    }
}

enum class BubbleSide { RIGHT, LEFT, BELOW, ABOVE }

/**
 * Where the speech bubble goes. [tipX], [tipY] is the point of the tail (just beside the mouth); [baseAlong] is where the tail leaves the
 * bubble (the y for RIGHT and LEFT, the x for BELOW and ABOVE). All in dp of the host.
 */
data class BubblePlacement(val side: BubbleSide, val rect: BRect, val tipX: Float, val tipY: Float, val baseAlong: Float, val shifted: Float)

/**
 * The placement rule of the speech bubble (the same one the approved mock runs). The bubble comes out of the mouth: beside him first
 * (RIGHT, or LEFT for a right-to-left language), so it never covers his face; below him, then above, when there is no room at the sides.
 * It must stay inside [bounds] (the screen without the system bars), must not cover any rectangle of [keepClear] (buttons, answers, text
 * fields), and keeps the side it had ([previous]) while that side is still fine, so it never flickers as he moves.
 */
object BubbleLayout {
    const val GAP = 2f
    const val RADIUS = 12f
    const val MARGIN = 6f
    const val MOUTH_HALF = 5f
    private const val TAIL_INSET = RADIUS + 4f

    fun place(
        anchorX: Float, anchorY: Float, w: Float, h: Float, body: BRect, bodyRadius: Float,
        bounds: BRect, keepClear: List<BRect>, rtl: Boolean, previous: BubbleSide? = null,
    ): BubblePlacement {
        val order = if (rtl) listOf(BubbleSide.LEFT, BubbleSide.RIGHT, BubbleSide.BELOW, BubbleSide.ABOVE)
        else listOf(BubbleSide.RIGHT, BubbleSide.LEFT, BubbleSide.BELOW, BubbleSide.ABOVE)
        val inner = BRect(bounds.x + MARGIN, bounds.y + MARGIN, max(0f, bounds.w - 2 * MARGIN), max(0f, bounds.h - 2 * MARGIN))
        val cands = order.map { side ->
            var x: Float; var y: Float; var tipX: Float; var tipY: Float; var shifted = 0f
            when (side) {
                BubbleSide.RIGHT -> { x = anchorX + bodyRadius + GAP; y = anchorY - h / 2f; tipX = anchorX + MOUTH_HALF + 1f; tipY = anchorY }
                BubbleSide.LEFT -> { x = anchorX - bodyRadius - GAP - w; y = anchorY - h / 2f; tipX = anchorX - MOUTH_HALF - 1f; tipY = anchorY }
                BubbleSide.BELOW -> { x = anchorX - w / 2f; y = body.bottom + GAP; tipX = anchorX; tipY = anchorY + 3f }
                BubbleSide.ABOVE -> { x = anchorX - w / 2f; y = body.y - GAP - h; tipX = anchorX; tipY = anchorY - 3f }
            }
            val side2 = side == BubbleSide.RIGHT || side == BubbleSide.LEFT
            if (side2) {                                  // beside him: slide up or down to stay on screen, but never sideways
                val ny = y.coerceIn(inner.y, max(inner.y, inner.bottom - h))
                shifted = kotlin.math.abs(ny - y); y = ny
            } else {                                      // below or above: slide sideways
                val nx = x.coerceIn(inner.x, max(inner.x, inner.right - w))
                shifted = kotlin.math.abs(nx - x); x = nx
            }
            val rect = BRect(x, y, w, h)
            val fits = rect.x >= inner.x - 0.01f && rect.right <= inner.right + 0.01f && rect.y >= inner.y - 0.01f && rect.bottom <= inner.bottom + 0.01f
            var ov = rect.overlap(body)
            for (k in keepClear) ov += rect.overlap(k)
            val along = if (side2) anchorY.coerceIn(rect.y + TAIL_INSET, max(rect.y + TAIL_INSET, rect.bottom - TAIL_INSET))
            else anchorX.coerceIn(rect.x + TAIL_INSET, max(rect.x + TAIL_INSET, rect.right - TAIL_INSET))
            Cand(BubblePlacement(side, rect, tipX, tipY, along, shifted), fits, ov)
        }
        val ok = cands.filter { it.fits && it.ov <= 0f && it.p.shifted <= (if (it.p.side == BubbleSide.RIGHT || it.p.side == BubbleSide.LEFT) h * 0.6f else w * 0.55f) }
        if (previous != null) ok.firstOrNull { it.p.side == previous }?.let { return it.p }
        if (ok.isNotEmpty()) return ok[0].p
        val pool = cands.filter { it.fits }.ifEmpty { cands }
        return pool.minByOrNull { it.ov + it.p.shifted }!!.p
    }

    private class Cand(val p: BubblePlacement, val fits: Boolean, val ov: Float)

    /** where Spaco hovers next to a [target] he explains: beside or below/above it, away from [keepClear] and from the target itself */
    fun guideSpot(target: BRect, size: Float, bounds: BRect, keepClear: List<BRect>): BRect {
        val inner = BRect(bounds.x + 4f, bounds.y + 4f, max(0f, bounds.w - 8f), max(0f, bounds.h - 8f))
        val spots = listOf(
            BRect(target.right - size - 4f, target.bottom + 6f, size, size),
            BRect(target.right - size - 4f, target.y - size - 6f, size, size),
            BRect(target.x + 4f, target.bottom + 6f, size, size),
            BRect(target.x + 4f, target.y - size - 6f, size, size),
            BRect(target.right + 6f, target.centerY - size / 2f, size, size),
            BRect(target.x - size - 6f, target.centerY - size / 2f, size, size),
        )
        fun inside(r: BRect) = r.x >= inner.x && r.y >= inner.y && r.right <= inner.right && r.bottom <= inner.bottom
        fun cost(r: BRect): Float { var c = r.overlap(target); for (k in keepClear) c += r.overlap(k); return c }
        spots.firstOrNull { inside(it) && cost(it) <= 0f }?.let { return it }
        val best = spots.minByOrNull { cost(it) + (if (inside(it)) 0f else 1_000_000f) }!!
        return BRect(best.x.coerceIn(inner.x, max(inner.x, inner.right - size)), best.y.coerceIn(inner.y, max(inner.y, inner.bottom - size)), size, size)
    }
}
