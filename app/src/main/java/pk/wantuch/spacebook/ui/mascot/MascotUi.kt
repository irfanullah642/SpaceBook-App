package pk.wantuch.spacebook.ui.mascot

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.mascot.MascotFace
import pk.wantuch.spacebook.domain.mascot.MascotLine
import pk.wantuch.spacebook.domain.mascot.MascotMotion
import pk.wantuch.spacebook.domain.mascot.MascotPacing
import pk.wantuch.spacebook.domain.mascot.MascotScreen
import pk.wantuch.spacebook.domain.model.todayNumber
import kotlin.math.roundToInt
import kotlin.random.Random

// ---------------------------------------------------------------------------------------------------------------------------------
// The pieces a screen can use. Full guide: docs/MASCOT.md.
//   MascotScreenHint(screen)   tells the mascot which screen is open (so its lines fit); AppNav does it for every route already.
//   MascotWalker               the walking mascot of the top bar.
//   MascotCorner               Spaco with a bubble in a fixed place, for screens without the top bar (sign in, onboarding).
//   MascotToast                a small bubble that appears at the top for a few seconds, used over quiz / reader / downloads.
//   MascotMessage              an inline card with a face and a sentence, for error and empty states.
// ---------------------------------------------------------------------------------------------------------------------------------

/** Says "this screen is open" to the mascot while it is in the composition. */
@Composable
fun MascotScreenHint(screen: MascotScreen, scorePercent: Int? = null) {
    LaunchedEffect(screen, scorePercent) { MascotHub.setScreen(screen, scorePercent) }
}

/** Keeps the bubble on screen for a few seconds, then removes it. Cheap: one coroutine that sleeps. */
@Composable
internal fun MascotBubbleClock() {
    val line = MascotHub.bubble
    LaunchedEffect(line) {
        if (line != null) { delay(MascotPacing.bubbleMillis(line.text)); MascotHub.clearBubble(line) }
    }
}

/** The mascot's small speech bubble: 11sp text, a few words, little space. */
@Composable
internal fun SpacoBubble(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Text(
        text, modifier = modifier.background(MaterialTheme.colorScheme.surface, shape).border(1.dp, MaterialTheme.colorScheme.outline, shape).padding(horizontal = 9.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
    )
}

/**
 * The mascot of the top bar. It walks to a spot, rests there, then goes elsewhere, blinking and looking at you or around while it rests.
 * Only Spaco itself takes taps (they open the assistant); the rest of the bar lets every tap through. The animation stops when the app is
 * in the background, a walk is a short animation and the rest is a plain sleep (no frames drawn), and with the phone's "remove animations"
 * setting it never walks. The rules (where, how long, which idle looks) are in domain/mascot/MascotMotion.
 */
@Composable
fun MascotWalker(modifier: Modifier = Modifier, spacoSize: Dp = 44.dp, onTap: () -> Unit) {
    val context = LocalContext.current
    MascotHub.init(context)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val density = LocalDensity.current
    MascotBubbleClock()
    BoxWithConstraints(modifier.fillMaxWidth().height(56.dp)) {
        val totalPx = with(density) { maxWidth.toPx() }
        val spacoPx = with(density) { spacoSize.toPx() }
        val trackPx = (totalPx - spacoPx).coerceAtLeast(1f)
        val pos = remember { Animatable(0f) }
        var idleFace by remember { mutableStateOf(MascotFace.HAPPY) }
        var flash by remember { mutableStateOf<MascotFace?>(null) }
        var walking by remember { mutableStateOf(false) }
        var flip by remember { mutableStateOf(false) }

        LaunchedEffect(flash) { if (flash != null) { delay(1_800); flash = null } }   // a reaction face lasts a moment
        LaunchedEffect(lifecycle) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {   // everything below stops in the background and starts again on return
                val rnd = Random(System.nanoTime())
                // 1. the walk and rest loop
                launch {
                    delay(900)
                    while (true) {
                        MascotHub.bubble?.let { snapshotFlow { MascotHub.bubble }.first { b -> b == null } }   // stand still while talking
                        val f = MascotHub.facts
                        val sleepy = f.streak > 0 && f.answeredToday == 0
                        val step = MascotMotion.next(pos.value, rnd, MascotHub.reducedMotion(context), sleepy)
                        if (step.walkMs > 0) {
                            flip = step.x < pos.value
                            walking = true
                            pos.animateTo(step.x, tween(step.walkMs.toInt(), easing = FastOutSlowInEasing))
                            walking = false
                        }
                        idleFace = step.face ?: MascotFace.HAPPY
                        val slot = step.restMs / (step.idle.size + 1)
                        for (i in step.idle) {
                            delay(slot)
                            val keep = idleFace
                            idleFace = MascotMotion.faceFor(i)
                            delay(if (i == MascotMotion.Idle.BLINK) 160 else 1_300)
                            idleFace = keep
                        }
                        delay(slot)
                        MascotHub.tryChatter()
                    }
                }
                // 2. a new screen: the first line after a short wait
                launch {
                    snapshotFlow { MascotHub.facts.screen }.collect { delay(MascotPacing.FIRST_DELAY_MS); MascotHub.tryChatter() }
                }
                // 3. reactions to what just happened
                launch {
                    snapshotFlow { MascotHub.reaction }.collect { r ->
                        if (r != null) flash = r.face
                    }
                }
                // 4. the mouth moves while a line is shown
                launch {
                    snapshotFlow { MascotHub.bubble }.collect { b ->
                        if (b != null) {
                            flash = null
                            val end = System.currentTimeMillis() + MascotPacing.bubbleMillis(b.text)
                            var open = true
                            while (System.currentTimeMillis() < end && MascotHub.bubble === b) {
                                idleFace = if (b.face == MascotFace.TALK) (if (open) MascotFace.TALK else MascotFace.HAPPY) else b.face
                                open = !open
                                delay(380)
                            }
                            idleFace = MascotFace.HAPPY
                        }
                    }
                }
            }
        }

        val x = (pos.value * trackPx).roundToInt()
        val shownFace = flash ?: idleFace
        val spacoDescription = "Spaco, the SpaceBook mascot. Tap to ask a question."
        // the bubble goes to the side with more room
        val bubble = MascotHub.bubble
        if (bubble != null) {
            val roomRight = totalPx - (x + spacoPx)
            val toRight = roomRight >= x
            val room = with(density) { (if (toRight) roomRight else x.toFloat()).toDp() } - 6.dp
            if (room > 60.dp) {
                Box(
                    Modifier.offset { IntOffset(if (toRight) (x + spacoPx).roundToInt() else 0, 0) }.height(56.dp)
                        .then(if (toRight) Modifier else Modifier.size(with(density) { x.toDp() }, 56.dp)).padding(horizontal = 3.dp),
                    contentAlignment = if (toRight) Alignment.CenterStart else Alignment.CenterEnd,
                ) { SpacoBubble(bubble.text, Modifier.widthIn(max = minOf(room, 210.dp))) }
            }
        }
        Box(
            Modifier.offset { IntOffset(x, 0) }.size(spacoSize, 56.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClickLabel = "Ask Spaco") {
                    flash = MascotFace.SURPRISED; onTap()
                }
                .semantics { contentDescription = spacoDescription },
            contentAlignment = Alignment.Center,
        ) {
            Spaco(shownFace, size = spacoSize - 4.dp, walk = if (walking) pos.value * trackPx / (with(density) { 36.dp.toPx() }) else 0f, flip = flip, description = null)
        }
    }
}

/** Spaco with a bubble in a fixed place, for screens that have no top bar. It talks about the screen once, a moment after opening. */
@Composable
fun MascotCorner(screen: MascotScreen, modifier: Modifier = Modifier, size: Dp = 64.dp, face: MascotFace? = null, line: String? = null, onTap: (() -> Unit)? = null) {
    val context = LocalContext.current
    MascotHub.init(context)
    MascotScreenHint(screen)
    MascotBubbleClock()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var shown by remember { mutableStateOf(MascotFace.HAPPY) }
    LaunchedEffect(screen, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch { delay(MascotPacing.FIRST_DELAY_MS); if (line == null) MascotHub.tryChatter() }
            launch {
                val rnd = Random(System.nanoTime())
                while (!MascotHub.reducedMotion(context)) {   // a blink or a glance now and then; none with reduced motion
                    delay(rnd.nextLong(3_500, 7_500))
                    shown = listOf(MascotFace.BLINK, MascotFace.LOOK_LEFT, MascotFace.LOOK_RIGHT, MascotFace.WINK)[rnd.nextInt(4)]
                    delay(if (shown == MascotFace.BLINK) 160 else 900)
                    shown = MascotHub.bubble?.face ?: MascotFace.HAPPY
                }
            }
            launch { snapshotFlow { MascotHub.reaction }.collect { r -> if (r != null) { shown = r.face; delay(1_800); shown = MascotFace.HAPPY } } }
        }
    }
    val text = line ?: MascotHub.bubble?.text
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        val tap = if (onTap != null) Modifier.clickable(role = Role.Button, onClickLabel = "Ask Spaco") { onTap() } else Modifier
        Spaco(face ?: shown, tap, size)
        if (text != null && MascotHub.chatter) SpacoBubble(text, Modifier.padding(start = 6.dp).widthIn(max = 220.dp))
    }
}

/** A bubble that shows at the top of the screen for a few seconds and lets every tap through. For screens with no top bar (quiz, reader, downloads). */
@Composable
fun MascotToast(modifier: Modifier = Modifier) {
    val bubble = MascotHub.bubble
    MascotBubbleClock()
    AnimatedVisibility(bubble != null && MascotHub.chatter, modifier, enter = fadeIn(), exit = fadeOut()) {
        // keep the last text while fading out
        var last by remember { mutableStateOf<MascotLine?>(null) }
        if (bubble != null) last = bubble
        val shown = last
        if (shown != null) Row(Modifier.statusBarsPadding().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Spaco(shown.face, size = 40.dp, description = null)
            SpacoBubble(shown.text, Modifier.padding(start = 4.dp).widthIn(max = 230.dp))
        }
    }
}

/** An inline card for error and empty states: a face and one kind sentence (and an optional button label handled by the caller). */
@Composable
fun MascotMessage(text: String, modifier: Modifier = Modifier, face: MascotFace = MascotFace.HAPPY) {
    Row(modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Spaco(face, size = 72.dp, description = null)
        Text(text, Modifier.padding(start = 12.dp), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Wires the mascot to the app once, near the top of AppNav: the learner's play state (every answer makes events), and the phone's network
 * (offline / back online). It draws nothing.
 */
@Composable
fun MascotBinder(vm: MascotViewModel = hiltViewModel()) {
    val context = LocalContext.current
    MascotHub.init(context)
    val play by vm.play.collectAsStateWithLifecycle()
    LaunchedEffect(play) { play?.let { MascotHub.onPlay(it, todayNumber()) } }
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val main = Handler(Looper.getMainLooper())
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { main.post { MascotHub.setOffline(false) } }
            override fun onLost(network: Network) { main.post { MascotHub.setOffline(true) } }
        }
        try {
            cm?.registerNetworkCallback(NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(), cb)
        } catch (_: Exception) { /* no permission or no service: the mascot just never says "offline" */ }
        onDispose { try { cm?.unregisterNetworkCallback(cb) } catch (_: Exception) {} }
    }
}
