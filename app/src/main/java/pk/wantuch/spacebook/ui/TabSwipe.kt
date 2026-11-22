package pk.wantuch.spacebook.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * A finger swipe left or right over a main screen moves to the next or previous top-bar tab (Irfan, 2026-11-22).
 * [onSwipe] gets +1 for a swipe to the left (next tab) and -1 for a swipe to the right (previous tab).
 *
 * The page's own horizontal gestures always win: this listens after the screen's children (PointerEventPass.Main runs
 * child first), so a swipe that a carousel, a page view, a horizontally scrolling table or a list already used
 * (consumed) is ignored. Two fingers (zoom) are ignored too. Only a quick, clearly sideways swipe counts.
 */
fun Modifier.tabSwipe(enabled: Boolean, onSwipe: (Int) -> Unit): Modifier = if (!enabled) this else pointerInput(onSwipe) {
    val minDistance = 72.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
        var used = false
        while (true) {
            val ev = awaitPointerEvent(PointerEventPass.Main)
            if (ev.changes.size > 1) used = true
            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
            if (!ch.pressed) {
                val dx = ch.position.x - down.position.x
                val dy = ch.position.y - down.position.y
                val quick = ch.uptimeMillis - down.uptimeMillis < 700
                if (!used && quick && abs(dx) > minDistance && abs(dx) > 2.2f * abs(dy)) onSwipe(if (dx < 0) 1 else -1)
                break
            }
            if (ch.previousPressed && ch.isConsumed) used = true   // a child scrolled or dragged with this finger
        }
    }
}
