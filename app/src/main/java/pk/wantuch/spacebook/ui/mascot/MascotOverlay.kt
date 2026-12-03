package pk.wantuch.spacebook.ui.mascot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.mascot.BRect
import pk.wantuch.spacebook.domain.mascot.BubbleSide
import pk.wantuch.spacebook.domain.mascot.MascotPacing
import pk.wantuch.spacebook.domain.mascot.Particle
import pk.wantuch.spacebook.domain.mascot.SpacoFaces
import pk.wantuch.spacebook.domain.mascot.SpacoMoodRules
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val PAD_H = 10f
private const val PAD_V = 6f
private const val MAX_BUBBLE_W = 200f
private const val HIT = 48f

/**
 * Draws the one living Spaco of the app over everything (put it once in AppNav, above the Scaffold). One Canvas draws him, his speech bubble,
 * the sparkles and confetti and the outline of the control the guide points at. Only Spaco himself (a 48 dp box) and the guide's two buttons take
 * touches; everything else passes through. When the screen has no top bar and no guide is running, nothing is drawn and no frame is requested.
 * Frames run only while the app is in front and he is visible: every frame while he moves, a slow tick while he rests, none in the background.
 * The animation itself is domain/mascot/SpacoAnimator (pure, tested); the rules of this file are only: draw it, feed it, and keep it on screen.
 */
@Composable
fun MascotOverlay() {
    val context = LocalContext.current
    MascotHub.init(context)
    MascotBubbleClock()
    val stage = MascotStage
    val density = LocalDensity.current
    val d = density.density
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val measurer = rememberTextMeasurer()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val cs = MaterialTheme.colorScheme
    val textStyle = remember(cs.onSurface) { TextStyle(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface) }
    var sizePx by remember { mutableStateOf(IntSize.Zero) }
    val bars = WindowInsets.systemBars
    val ime = WindowInsets.ime.getBottom(density)
    val top = bars.getTop(density); val bottom = bars.getBottom(density)

    SideEffect {
        stage.density = d; stage.rtl = rtl; stage.imeVisible = ime > 0
        val l = bars.getLeft(density, if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr)
        val r = bars.getRight(density, if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr)
        stage.bounds = BRect(l / d, top / d, max(0f, (sizePx.width - l - r) / d), max(0f, (sizePx.height - top - bottom) / d))
        stage.measureBubble = { text ->
            val maxW = min(MAX_BUBBLE_W, stage.bounds.w - 12f).coerceAtLeast(80f)
            val r2 = measurer.measure(text, textStyle, constraints = Constraints(maxWidth = ((maxW - 2 * PAD_H) * d).toInt().coerceAtLeast(1)))
            Pair(r2.size.width / d + 2 * PAD_H, r2.size.height / d + 2 * PAD_V)
        }
    }

    // ---- the engine: frames only while visible and in front
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            stage.animator.reduced = MascotHub.reducedMotion(context)
            launch {   // the frame loop: every frame while moving, a slow tick while resting, nothing while hidden
                snapshotFlow { stage.homePx != null || stage.roaming }.collectLatest { visible ->
                    if (!visible) return@collectLatest
                    stage.resume()
                    stage.applyHome()
                    while (true) {
                        val gap = stage.frame()
                        if (gap > 0L) delay(gap)
                        androidx.compose.runtime.withFrameNanos { }
                    }
                }
            }
            launch {   // what happened in the app (a right answer, a streak, a level) becomes a jump or a dance
                snapshotFlow { MascotHub.reaction }.collect { r -> if (r != null && stage.visible && !stage.blocked) stage.react(r) }
            }
            launch {   // a new screen: the guide when there is a step he has not shown, otherwise the first line of the screen
                snapshotFlow { MascotHub.facts.screen }.collectLatest { screen ->
                    stage.screenOpened()
                    delay(MascotPacing.FIRST_DELAY_MS)
                    if (!stage.visible || stage.blocked) return@collectLatest
                    if (stage.guideReady(screen)) stage.runGuide(screen, lifecycle) else MascotHub.tryChatter()
                }
            }
            launch {   // now and then a line of his own (the hub's 45-second gap and hourly cap decide)
                val rnd = Random(System.nanoTime())
                while (true) {
                    delay(rnd.nextLong(15_000L, 28_000L))
                    if (stage.visible && !stage.blocked && !stage.guideActive && !stage.roaming) MascotHub.tryChatter()
                }
            }
        }
    }
    val facts = MascotHub.facts
    LaunchedEffect(facts) { stage.setMood(SpacoMoodRules.of(facts, Calendar.getInstance().get(Calendar.HOUR_OF_DAY))) }
    LaunchedEffect(stage.homePx) { stage.applyHome() }

    Box(Modifier.fillMaxSize().onGloballyPositioned { stage.originPx = it.positionInRoot(); sizePx = it.size }) {
        val visible = stage.homePx != null || stage.roaming
        if (visible) {
            val surface = cs.surface; val outline = cs.outline; val primary = cs.primary
            // while a guide step is shown the screen below is dimmed and takes no touch (a tap on the dim does nothing; the buttons below always answer)
            if (stage.guideLine != null) Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val c = stage.guideChips
                        if (c != null) {
                            val x = pos.x / d; val y = pos.y / d
                            if (y >= c.y && y <= c.bottom && x >= c.x && x <= c.right) stage.guideSignal.trySend(x > c.x + MascotStage.CHIPS_W * 0.45f)
                        }
                    }
                },
            )
            Canvas(Modifier.fillMaxSize()) {
                if (stage.tick < 0L) return@Canvas   // the draw phase reads the frame counter: every frame redraws only this canvas
                drawGuideOutline(stage, primary)
                scale(d, d, Offset.Zero) {
                    drawBubbleShape(stage, surface, outline)
                    drawSpaco(stage)
                    drawParticles(stage)
                }
                drawBubbleText(stage, measurer, textStyle, d)
                drawGlyphs(stage, measurer, d)
            }
            // the only touch target: Spaco himself. A tap = a small reaction (never the same twice), double tap = ask, long press = a hug.
            Box(
                Modifier
                    .offset {
                        val p = stage.animator.pose
                        stage.tick.hashCode()   // read the frame counter: the box follows Spaco, only its placement is redone
                        IntOffset(((p.x - HIT / 2f) * d).roundToInt(), ((p.floorY - p.lift - MascotStage.SIZE * 0.5f - HIT / 2f) * d).roundToInt())
                    }
                    .size(HIT.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = { stage.onPress() },
                            onTap = { stage.onTap() },
                            onDoubleTap = { stage.onDoubleTap() },
                            onLongPress = { stage.onLongPress() },
                        )
                    }
                    .semantics {
                        role = Role.Button
                        contentDescription = "Spaco, the SpaceBook mascot. Double tap to ask a question."
                        onClick(label = "Ask Spaco") { stage.onAsk?.invoke(); true }
                    },
            )
            // what he says is also read out by a screen reader
            val spoken = stage.guideLine ?: MascotHub.bubble
            if (spoken != null && !stage.blocked) Box(Modifier.size(1.dp).semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "Spaco says: " + spoken.text })
            // the guide's buttons
            val chips = stage.guideChips
            if (chips != null) {
                Row(
                    Modifier.offset { IntOffset((chips.x * d).roundToInt(), (chips.y * d).roundToInt()) }.height(chips.h.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    GuideButton("Skip", filled = false) { stage.guideSignal.trySend(false) }
                    GuideButton(stage.guideNextLabel, filled = true) { stage.guideSignal.trySend(true) }
                }
            }
        }
    }
}

@Composable
private fun GuideButton(label: String, filled: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier.height(40.dp).widthIn(min = 64.dp)
            .background(if (filled) cs.primary else cs.surface, shape)
            .then(if (filled) Modifier else Modifier.border(1.dp, cs.outline, shape))
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = if (filled) cs.onPrimary else cs.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}

// ----------------------------------------------------------------------------------------------------------------------- drawing (dp space)

private val tmpPath = Path()

private fun DrawScope.drawSpaco(stage: MascotStage) {
    val p = stage.animator.pose
    val k = MascotStage.SIZE / 128f
    withTransform({
        translate(p.x - 60f * k, p.floorY - p.lift - p.bob - 122f * k)
        scale(k, k, Offset.Zero)
    }) { drawSpacoPose(p, SpacoFaces.of(p.face), showZz = false) }
}

private fun DrawScope.drawParticles(stage: MascotStage) {
    val sc = MascotStage.SIZE / 72f
    for (pt in stage.animator.particles) {
        if (!pt.active) continue
        val f = (pt.life / pt.maxLife).coerceIn(0f, 1f)
        val alpha = if (f > 0.7f) (1f - f) / 0.3f else 1f
        val c = Color(pt.color).copy(alpha = alpha)
        when (pt.kind) {
            Particle.CONFETTI -> {
                val w = 5f * sc * pt.scale; val h = 3f * sc * pt.scale
                rotate(pt.rot * 57.29578f, Offset(pt.x, pt.y)) { drawRect(c, Offset(pt.x - w / 2f, pt.y - h / 2f), Size(w, h)) }
            }
            Particle.SPARK -> drawStar(pt.x, pt.y, 4.5f * sc * pt.scale * (1f - f * 0.4f), pt.rot * 57.29578f, c)
            else -> if (pt.text == "*") drawStar(pt.x, pt.y, 5f * sc * pt.scale, pt.rot * 57.29578f, c)
        }
    }
}

private fun DrawScope.drawStar(x: Float, y: Float, r: Float, deg: Float, c: Color) {
    withTransform({ translate(x, y); rotate(deg, Offset.Zero); scale(r, r, Offset.Zero) }) { drawPath(starPath, c) }
}

/** the soft pulse around the control the guide explains */
private fun DrawScope.drawGuideOutline(stage: MascotStage, color: Color) {
    val t = stage.guideTarget ?: return
    val d = stage.density
    // dim everything except the control he explains
    tmpPath.reset()
    tmpPath.fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
    tmpPath.addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
    tmpPath.addRoundRect(androidx.compose.ui.geometry.RoundRect(t.x * d - 4f * d, t.y * d - 4f * d, t.right * d + 4f * d, t.bottom * d + 4f * d, CornerRadius(14f * d)))
    drawPath(tmpPath, Color.Black.copy(alpha = 0.42f))
    val phase = (sin(stage.animator.nowMs / 1000f * 4.2f) + 1f) / 2f
    val grow = (3f + phase * 3f) * d
    val a = 0.55f + 0.35f * (1f - phase)
    drawRoundRect(
        color.copy(alpha = a), Offset(t.x * d - grow, t.y * d - grow), Size(t.w * d + grow * 2f, t.h * d + grow * 2f),
        CornerRadius(14f * d + grow), style = Stroke(2.5f * d),
    )
}

/** the bubble: a rounded box with a small tail to his mouth; it pops in with a spring and fades out */
private fun DrawScope.drawBubbleShape(stage: MascotStage, fill: Color, line: Color) {
    val pl = stage.placement ?: return
    if (stage.line == null) return
    val s = stage.popValue
    val alpha = s.coerceIn(0f, 1f)
    if (alpha <= 0.01f) return
    val r = pl.rect
    val f = fill.copy(alpha = alpha); val ln = line.copy(alpha = alpha)
    val horizontal = pl.side == BubbleSide.RIGHT || pl.side == BubbleSide.LEFT
    withTransform({ scale(max(0.2f, s), max(0.2f, s), Offset(pl.tipX, pl.tipY)) }) {
        val cr = CornerRadius(12f)
        drawRoundRect(f, Offset(r.x, r.y), Size(r.w, r.h), cr)
        // the tail: a small triangle from the bubble's edge to the mouth
        val b = 5f
        tmpPath.reset()
        val ex: Float; val ey: Float
        when (pl.side) {
            BubbleSide.RIGHT -> { ex = r.x; ey = pl.baseAlong; tmpPath.moveTo(ex, ey - b); tmpPath.lineTo(pl.tipX, pl.tipY); tmpPath.lineTo(ex, ey + b) }
            BubbleSide.LEFT -> { ex = r.right; ey = pl.baseAlong; tmpPath.moveTo(ex, ey - b); tmpPath.lineTo(pl.tipX, pl.tipY); tmpPath.lineTo(ex, ey + b) }
            BubbleSide.BELOW -> { ex = pl.baseAlong; ey = r.y; tmpPath.moveTo(ex - b, ey); tmpPath.lineTo(pl.tipX, pl.tipY); tmpPath.lineTo(ex + b, ey) }
            BubbleSide.ABOVE -> { ex = pl.baseAlong; ey = r.bottom; tmpPath.moveTo(ex - b, ey); tmpPath.lineTo(pl.tipX, pl.tipY); tmpPath.lineTo(ex + b, ey) }
        }
        drawPath(tmpPath, f)
        drawRoundRect(ln, Offset(r.x, r.y), Size(r.w, r.h), cr, style = Stroke(1f))
        drawPath(tmpPath, ln, style = Stroke(1f, cap = StrokeCap.Round))
        // hide the bubble's outline where the tail joins it
        if (horizontal) drawLine(f, Offset(ex, ey - b + 0.6f), Offset(ex, ey + b - 0.6f), 2f) else drawLine(f, Offset(ex - b + 0.6f, ey), Offset(ex + b - 0.6f, ey), 2f)
    }
}

// ----------------------------------------------------------------------------------------------------------------------- drawing (px: text)

private fun DrawScope.drawBubbleText(stage: MascotStage, measurer: TextMeasurer, style: TextStyle, d: Float) {
    val l = stage.line ?: return
    val pl = stage.placement ?: return
    val s = stage.popValue
    if (s < 0.6f) return
    val alpha = ((s - 0.6f) / 0.4f).coerceIn(0f, 1f)
    val shown = stage.chars.coerceIn(0, l.text.length)
    val text: AnnotatedString = if (shown >= l.text.length) AnnotatedString(l.text) else buildAnnotatedString {
        append(l.text.substring(0, shown))
        withStyle(SpanStyle(color = Color.Transparent)) { append(l.text.substring(shown)) }   // not yet said: invisible, but it keeps the layout still
    }
    val maxW = kotlin.math.ceil((stage.bubbleW - 2 * PAD_H) * d).toInt().coerceAtLeast(1)
    drawText(
        measurer, text, Offset((pl.rect.x + PAD_H) * d, (pl.rect.y + PAD_V) * d),
        style = style.copy(color = style.color.copy(alpha = alpha)), size = Size(maxW.toFloat(), (stage.bubbleH - 2 * PAD_V) * d + 2f),
    )
}

/** the small letters that float up (Z, a heart, a music note, "!"), drawn as text; the stars are drawn as shapes with the other particles */
private fun DrawScope.drawGlyphs(stage: MascotStage, measurer: TextMeasurer, d: Float) {
    val sc = MascotStage.SIZE / 72f
    for (pt in stage.animator.particles) {
        if (!pt.active || pt.kind != Particle.GLYPH || pt.text == "*" || pt.text.isEmpty()) continue
        val f = (pt.life / pt.maxLife).coerceIn(0f, 1f)
        val alpha = if (f > 0.65f) (1f - f) / 0.35f else min(1f, f * 6f)
        val style = TextStyle(fontSize = (13f * sc * pt.scale).sp, fontWeight = FontWeight.Bold, color = Color(pt.color))
        val r = measurer.measure(pt.text, style)
        drawText(r, topLeft = Offset(pt.x * d - r.size.width / 2f, pt.y * d - r.size.height / 2f), alpha = alpha)
    }
}
