package pk.wantuch.spacebook.ui.mascot

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.channels.Channel
import pk.wantuch.spacebook.domain.mascot.BRect
import pk.wantuch.spacebook.domain.mascot.BubbleLayout
import pk.wantuch.spacebook.domain.mascot.BubblePlacement
import pk.wantuch.spacebook.domain.mascot.MascotFace
import pk.wantuch.spacebook.domain.mascot.MascotLine
import pk.wantuch.spacebook.domain.mascot.MascotSpeech
import pk.wantuch.spacebook.domain.mascot.Spring
import pk.wantuch.spacebook.domain.mascot.SpacoAnimator
import pk.wantuch.spacebook.domain.mascot.SpacoClips
import pk.wantuch.spacebook.domain.mascot.SpacoIdleDirector
import pk.wantuch.spacebook.domain.mascot.SpacoMood
import pk.wantuch.spacebook.domain.mascot.SpacoTapRules
import kotlin.random.Random

/**
 * The one living Spaco of the app. He lives in the top bar (the slot that [MascotWalker] reports), and for the guide he flies over the whole
 * screen, which is why he is drawn by ONE overlay (MascotOverlay.kt) above everything and not inside the bar.
 *
 * This object holds the state of that overlay: the pure animator (domain/mascot), the slot he lives in, the rectangles of the controls the guide can
 * point at, the speech bubble and the guide. Everything is in dp of the overlay (the whole window). It runs on the main thread only.
 * The frame loop calls [frame] only while he is visible and the app is in front; [frame] says how long it may sleep before the next one.
 */
object MascotStage {
    const val SIZE = 44f
    /** from the top of his 128 grid to his feet, and from his feet up to his mouth, as a fraction of [SIZE] */
    private const val FEET = 122f / 128f
    private const val MOUTH_UP = 38f / 128f

    val animator = SpacoAnimator(SIZE, System.nanoTime())
    private val tapRules = SpacoTapRules(Random(System.nanoTime() xor 0x2545F491L))
    internal val director = SpacoIdleDirector(Random(System.nanoTime() xor 0x1B873593L))
    private val pop = Spring(0f, 380f, 24f)

    /** counts the drawn frames; the Canvas reads it in its draw phase, so a frame redraws without a recomposition */
    var tick by mutableLongStateOf(0L)
        private set
    /** the slot of the top bar (px in the window), or null when this screen has no bar: then the overlay draws nothing and costs nothing */
    var homePx by mutableStateOf<Rect?>(null)
        private set
    /** the assistant sheet or something else is covering the screen: no guide, no walking, no speech from Spaco in the overlay */
    var blocked by mutableStateOf(false)
    var onAsk: (() -> Unit)? = null

    internal var density = 1f
    internal var originPx = Offset.Zero
    internal var bounds = BRect(0f, 0f, 0f, 0f)
    internal var imeVisible = false
    internal var rtl = false
    /** set by the overlay: the size (w, h in dp) of a bubble for this text */
    internal var measureBubble: (String) -> Pair<Float, Float> = { Pair(120f, 28f) }

    // ------------------------------------------------------------------------------------------ places

    private val rawTargets = HashMap<String, Rect>()
    private val rawClear = HashMap<Any, Rect>()
    private var layoutVersion = 0

    fun setHome(r: Rect?) { if (homePx != r) homePx = r }
    fun setTarget(id: String, r: Rect) { if (rawTargets.put(id, r) != r) layoutVersion++ }
    fun removeTarget(id: String) { if (rawTargets.remove(id) != null) layoutVersion++ }
    fun setClear(key: Any, r: Rect) { if (rawClear.put(key, r) != r) layoutVersion++ }
    fun removeClear(key: Any) { if (rawClear.remove(key) != null) layoutVersion++ }

    internal fun dp(r: Rect) = BRect((r.left - originPx.x) / density, (r.top - originPx.y) / density, r.width / density, r.height / density)
    internal fun target(id: String): BRect? = rawTargets[id]?.let { dp(it) }
    internal fun keepClear(): List<BRect> = rawClear.values.map { dp(it) }
    internal fun homeDp(): BRect? = homePx?.let { dp(it) }

    /** true while he flies over the screen for the guide (the whole window is his stage then) */
    internal var roaming by mutableStateOf(false)
    private var placedOnce = false
    private var minX = 0f
    private var maxX = 0f
    internal var homeFloor = 0f

    /** (re)reads the slot: where his floor is, how far he may walk and how high he may jump (the bar has little head room) */
    internal fun applyHome() {
        val h = homeDp() ?: return
        homeFloor = h.centerY + SIZE * (FEET - 0.5f)
        minX = h.x + SIZE / 2f
        maxX = maxOf(minX, h.right - SIZE / 2f)
        val a = animator
        if (roaming) return
        a.maxLift = ((h.h - SIZE) / 2f).coerceAtLeast(2f)
        if (!placedOnce) { a.placeAt(minX + 4f, homeFloor); placedOnce = true }
        else if (a.clipName == null || a.clipName == "walk") a.placeAt(a.x.coerceIn(minX, maxX), homeFloor)
    }

    internal fun homeStart() = minX + 4f

    // ------------------------------------------------------------------------------------------ speech

    /** a line of the guide (it does not go through the hub's frequency cap: the guide has its own, each step once) */
    var guideLine by mutableStateOf<MascotLine?>(null)
    /** the control the guide points at (dp), outlined with a soft pulse */
    var guideTarget by mutableStateOf<BRect?>(null)
    /** the Next / Got it button while the guide waits; null otherwise */
    var guideChips by mutableStateOf<BRect?>(null)
    var guideNextLabel by mutableStateOf("Next")
    internal val guideSignal = Channel<Boolean>(Channel.CONFLATED)   // true = next, false = skip
    internal var guideActive = false
    internal const val CHIPS_W = 160f
    internal const val CHIPS_H = 40f

    internal var line: MascotLine? = null
        private set
    private var lineStart = 0L
    private var exiting = false
    internal var chars = 0
        private set
    internal var placement: BubblePlacement? = null
        private set
    internal var bubbleW = 0f
    internal var bubbleH = 0f
    internal val popValue: Float get() = pop.x
    internal val typed: Boolean get() = line?.let { chars >= it.text.length } ?: false
    private var lastAx = Float.NaN
    private var lastAy = Float.NaN
    private var lastVersion = -1

    private fun speechStep(now: Long, dt: Long) {
        val a = animator
        val want: MascotLine? = if (blocked) null else (guideLine ?: if (MascotHub.chatter) MascotHub.bubble else null)
        val cur = line
        if (want != null && want !== cur) {
            line = want; lineStart = now; exiting = false; chars = 0
            val (w, h) = measureBubble(want.text); bubbleW = w; bubbleH = h; lastAx = Float.NaN
            pop.target = 1f
            if (a.reduced) { pop.x = 1f; pop.v = 0f } else if (pop.x > 0.4f) pop.x = 0.4f
            if (a.asleep) a.play(SpacoClips.wake())
            else if (a.clipName == null && want.face != MascotFace.TALK) a.face = want.face
        } else if (want == null && cur != null && !exiting) {
            exiting = true; pop.target = 0f
            a.talking = false; a.setMouth(0f)
            if (a.clipName == null && !a.asleep) a.face = a.baseFace
            if (a.reduced) { pop.x = 0f; pop.v = 0f }
        }
        val l = line
        if (l != null && !exiting) {
            chars = if (a.reduced) l.text.length else MascotSpeech.shown(l.text, now - lineStart)
            if (chars >= l.text.length) { a.talking = false; a.setMouth(0f) }
            else { a.talking = true; a.setMouth(MascotSpeech.mouthOpen(l.text, chars)) }
        }
        val h = dt / 2000f
        pop.step(h); pop.step(h)
        if (exiting && (pop.x < 0.03f || a.reduced)) { line = null; exiting = false; placement = null; chars = 0 }
    }

    private fun placeBubble() {
        val l = line ?: return
        val a = animator
        val p = a.pose
        val ax = p.x
        val ay = p.floorY - p.lift - SIZE * MOUTH_UP
        if (layoutVersion == lastVersion && !lastAx.isNaN() && kotlin.math.abs(ax - lastAx) < 0.4f && kotlin.math.abs(ay - lastAy) < 0.4f) return
        lastAx = ax; lastAy = ay; lastVersion = layoutVersion
        val body = BRect(ax - SIZE / 2f, p.floorY - p.lift - SIZE * FEET, SIZE, SIZE)
        val clear = ArrayList(keepClear())
        guideTarget?.let { clear += it }
        val pl = BubbleLayout.place(ax, ay, bubbleW, bubbleH, body, SIZE / 2f, bounds, clear, rtl, placement?.side)
        placement = pl
        if (guideLine != null && chars >= l.text.length) guideChips = chipsFor(pl.rect, body, clear) else if (guideChips != null) guideChips = null
    }

    private fun chipsFor(bubble: BRect, body: BRect, clear: List<BRect>): BRect {
        val w = CHIPS_W; val h = CHIPS_H
        val x = bubble.x.coerceIn(bounds.x + 6f, maxOf(bounds.x + 6f, bounds.right - 6f - w))
        val cx = (bounds.x + (bounds.w - w) / 2f).coerceAtLeast(bounds.x + 6f)
        // first choice: a fixed spot low on the screen, above the bottom bar, away from the control he explains and from what is under the bubble;
        // then under or over the bubble
        val cands = listOf(BRect(cx, bounds.bottom - 150f, w, h), BRect(cx, bounds.bottom - 200f, w, h), BRect(x, bubble.bottom + 4f, w, h), BRect(x, bubble.y - 4f - h, w, h))
        fun inside(r: BRect) = r.y >= bounds.y + 4f && r.bottom <= bounds.bottom - 4f
        val tgt = guideTarget
        fun cost(r: BRect): Float { var c = r.overlap(body) + r.overlap(bubble); if (tgt != null) c += r.overlap(tgt); for (k in clear) c += r.overlap(k); return c }
        val best = cands.firstOrNull { inside(it) && cost(it) <= 0f } ?: cands.filter { inside(it) }.minByOrNull { cost(it) } ?: cands[0]
        val old = guideChips
        return if (old != null && kotlin.math.abs(old.x - best.x) < 0.5f && kotlin.math.abs(old.y - best.y) < 0.5f) old else best
    }

    // ------------------------------------------------------------------------------------------ the learner

    private var pointer = Offset.Zero
    private var pointerStamp = 0
    private var handledStamp = 0

    /** a finger moved anywhere in the app: he looks at it (the eyes only), and wakes up if he sleeps */
    internal fun onPointer(xPx: Float, yPx: Float) {
        pointer = Offset(xPx, yPx); pointerStamp++
        touched()
    }

    private fun touched() {
        director.touch(SystemClock.uptimeMillis())
        if (animator.asleep && animator.clipName != "wake") animator.play(SpacoClips.wake())
    }

    internal fun onPress() { animator.squashNow(0.88f) }

    internal fun onTap() {
        touched()
        val a = animator
        if (a.asleep) return
        val k = tapRules.tap(SystemClock.uptimeMillis())
        a.play(SpacoClips.tap(k))
    }

    internal fun onDoubleTap() {
        touched()
        animator.play(SpacoClips.hop(0.16f, SpacoClips.P_TAP, "ask"))
        onAsk?.invoke()
    }

    internal fun onLongPress() {
        touched()
        if (!animator.asleep) animator.play(SpacoClips.hug())
    }

    internal fun setMood(m: SpacoMood) {
        val a = animator
        a.energy = m.energy; a.baseFace = m.face
        if (a.clipName == null && !a.asleep && line == null) a.face = m.face
    }

    private var handledToken = -1L

    internal fun react(r: MascotReaction) {
        if (r.token <= handledToken) return
        handledToken = r.token
        val e = r.event ?: return
        val a = animator
        val c = SpacoClips.forEvent(e)
        if (a.asleep) { a.play(SpacoClips.wake()); a.queue(c); return }
        if (a.clipName == "fly") a.queue(c) else a.play(c)
        director.touch(SystemClock.uptimeMillis())
    }

    internal fun screenOpened() { director.screenOpened(SystemClock.uptimeMillis()) }

    // ------------------------------------------------------------------------------------------ the frame

    private var lastFrame = 0L

    internal fun resume() { lastFrame = 0L }

    internal val visible: Boolean get() = homePx != null || roaming

    /** one frame: look, speak, decide what to do when nobody asks, advance the animator. Returns the most he may sleep before the next frame. */
    internal fun frame(): Long {
        val now = SystemClock.uptimeMillis()
        val dt = if (lastFrame == 0L) 16L else (now - lastFrame).coerceIn(1L, 50L)
        lastFrame = now
        val a = animator
        if (pointerStamp != handledStamp) {
            handledStamp = pointerStamp
            val hx = a.x; val hy = a.floorY - a.lift - SIZE * 0.55f
            a.lookAt(((pointer.x - originPx.x) / density - hx) / 120f, ((pointer.y - originPx.y) / density - hy) / 120f, fromPointer = true)
        }
        speechStep(now, dt)
        if (!roaming && !guideActive && !blocked && homePx != null) idleStep(now)
        a.step(dt)
        if (line != null) placeBubble()
        tick++
        val l = line
        val speechBusy = l != null && (exiting || chars < l.text.length || !pop.settled())
        return if (speechBusy) 0L else a.frameGapMs()
    }

    private fun idleStep(now: Long) {
        val a = animator
        val h = homeDp() ?: return
        val act = director.tick(now, a.energy, canWalk = h.w > SIZE * 3f, busy = a.clipName != null && !a.asleep, talking = line != null, asleep = a.asleep, reduced = a.reduced)
        when (act) {
            SpacoIdleDirector.Action.NONE -> Unit
            SpacoIdleDirector.Action.WALK -> {
                var tx = minX + a.rnd(0f, maxX - minX)
                if (kotlin.math.abs(tx - a.x) < SIZE) tx = if (a.x - minX > maxX - a.x) minX + 4f else maxX - 4f
                a.play(SpacoClips.walk(a.x, tx, SIZE))
            }
            else -> SpacoClips.forIdle(act)?.let { a.play(it) }
        }
    }

    /** the learner can see Spaco on screen right now (used to hold a chatter line until he is there) */
    internal fun canSpeakHere(): Boolean = visible && !blocked

    /** called when this overlay stops (leaving the screen or the app): nothing keeps running */
    internal fun park() {
        val a = animator
        if (roaming) { roaming = false; a.floating = false; guideLine = null; guideTarget = null; guideChips = null; guideActive = false }
        applyHome()
        a.lookAway()
    }
}

/** Marks this control as something the guide can point at: `Modifier.mascotTarget("tab.prep")`. The id is used by a step in domain/mascot/MascotGuide. */
@Composable
fun Modifier.mascotTarget(id: String): Modifier {
    DisposableEffect(id) { onDispose { MascotStage.removeTarget(id) } }
    return this.onGloballyPositioned { MascotStage.setTarget(id, it.boundsInRoot()) }
}

/** Marks a control Spaco's bubble and the guide must never cover (an answer, a button the learner needs, a text field). */
@Composable
fun Modifier.mascotKeepClear(): Modifier {
    val key = remember { Any() }
    DisposableEffect(key) { onDispose { MascotStage.removeClear(key) } }
    return this.onGloballyPositioned { MascotStage.setClear(key, it.boundsInRoot()) }
}

/**
 * Spaco's eyes follow the learner's finger anywhere in the app: put this on the root of the app once. It only watches (the Initial pass,
 * never consumes), so every touch still reaches the screen.
 */
fun Modifier.mascotGaze(): Modifier = this.pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val e = awaitPointerEvent(PointerEventPass.Initial)
            val c = e.changes.firstOrNull() ?: continue
            MascotStage.onPointer(c.position.x, c.position.y)
        }
    }
}
