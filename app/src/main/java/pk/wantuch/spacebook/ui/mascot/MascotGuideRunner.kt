package pk.wantuch.spacebook.ui.mascot

import android.os.SystemClock
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import pk.wantuch.spacebook.domain.mascot.BRect
import pk.wantuch.spacebook.domain.mascot.BubbleLayout
import pk.wantuch.spacebook.domain.mascot.MascotFace
import pk.wantuch.spacebook.domain.mascot.MascotGuide
import pk.wantuch.spacebook.domain.mascot.MascotLine
import pk.wantuch.spacebook.domain.mascot.MascotScreen
import pk.wantuch.spacebook.domain.mascot.SpacoClips

private const val SIZE_FEET = 122f / 128f
private const val WAIT_FOR_LEARNER_MS = 14_000L

/** true when this screen has a guide step the learner has not seen and its control is on screen right now */
internal fun MascotStage.guideReady(screen: MascotScreen): Boolean =
    MascotHub.chatter && !animator.reduced && !blocked && !imeVisible && homePx != null &&
        MascotGuide.next(screen, MascotHub.guideSeen()).any { target(it.target) != null }

private suspend fun waitFor(maxMs: Long, cond: () -> Boolean): Boolean {
    val end = SystemClock.uptimeMillis() + maxMs
    while (!cond()) {
        if (SystemClock.uptimeMillis() >= end) return false
        delay(40)
    }
    return true
}

/**
 * The floating guide of one screen: for each step he has not shown yet (at most three) he wakes up if he sleeps, flies to a spot beside the control,
 * outlines it, explains it in one short sentence from his mouth and waits for "Next" or "Skip" (or 14 seconds, then he goes on by himself).
 * Each step is remembered once its sentence has been shown, so the learner never sees it twice. He stops at once, and flies home, when the screen
 * changes, the keyboard comes up, a sheet covers the screen, "Spaco talks" is switched off or the system says "remove animations".
 * The caller runs it inside the coroutine of the screen, so leaving the screen cancels it; [lifecycle] tells whether he can still fly home (app in front).
 */
internal suspend fun MascotStage.runGuide(screen: MascotScreen, lifecycle: Lifecycle) {
    val a = animator
    fun ok() = MascotHub.facts.screen == screen && MascotHub.chatter && !a.reduced && !imeVisible && !blocked && homePx != null
    val steps = MascotGuide.next(screen, MascotHub.guideSeen())
    if (steps.isEmpty() || !ok()) return
    try {
        guideActive = true
        var idx = 0
        for (step in steps) {
            if (!ok()) break
            val t = target(step.target)
            if (t == null) { idx++; continue }
            if (a.asleep) { a.play(SpacoClips.wake()); waitFor(3_000) { !a.asleep && a.clipName == null } }
            waitFor(5_000) { MascotHub.bubble == null && a.clipName == null }
            if (!ok()) break
            // fly to a free spot beside the control (never on top of it or of anything marked keep-clear)
            // a control in the top bar: he hovers in the bar beside it (never down over the screen's content, which his bubble would then cover)
            val spot = if (t.bottom < SIZE * 1.8f + bounds.y) BRect((t.right + 6f).coerceAtMost(bounds.right - SIZE - 4f), t.centerY - SIZE / 2f, SIZE, SIZE)
            else BubbleLayout.guideSpot(t, SIZE, bounds, keepClear())
            roaming = true
            a.maxLift = SIZE * 0.5f
            a.play(SpacoClips.fly(a.x, a.floorY, spot.centerX, spot.y + SIZE * SIZE_FEET, SIZE, hover = true))
            waitFor(3_000) { a.clipName == null }
            if (!ok()) break
            // point, say it, wait
            guideTarget = target(step.target) ?: t
            guideNextLabel = if (idx == steps.lastIndex) "Got it" else "Next"
            guideLine = MascotLine(step.text, MascotFace.TALK)
            waitFor(5_000) { !ok() || typed }
            if (!ok()) break
            MascotHub.markGuideSeen(step.id)
            guideSignal.tryReceive()
            var answer: Boolean? = null
            val until = SystemClock.uptimeMillis() + WAIT_FOR_LEARNER_MS
            while (answer == null && ok() && SystemClock.uptimeMillis() < until) {
                answer = guideSignal.tryReceive().getOrNull()
                if (answer == null) delay(80)
            }
            if (!ok()) break
            guideLine = null; guideChips = null; guideTarget = null
            if (answer == false) { for (s in steps.drop(idx)) MascotHub.markGuideSeen(s.id); break }
            delay(280)
            idx++
        }
    } finally {
        withContext(NonCancellable) { guideFinish(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    }
}

/** the guide is over (or was stopped): fly home when he can, otherwise he is simply back in the bar */
private suspend fun MascotStage.guideFinish(canFly: Boolean) {
    val a = animator
    guideLine = null; guideTarget = null; guideChips = null
    if (roaming) {
        val h = homeDp()
        if (canFly && h != null && !a.reduced) {
            a.interrupt()
            a.play(SpacoClips.fly(a.x, a.floorY, homeStart(), homeFloor, SIZE, hover = false))
            waitFor(2_500) { a.clipName == null }
        }
        park()
    }
    guideActive = false
    guideSignal.tryReceive()
}
