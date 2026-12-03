package pk.wantuch.spacebook.ui.mascot

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.mascot.MascotFace
import pk.wantuch.spacebook.domain.mascot.MascotLine
import pk.wantuch.spacebook.domain.mascot.MascotPacing
import pk.wantuch.spacebook.domain.mascot.MascotScreen
import pk.wantuch.spacebook.domain.mascot.MascotSpeech
import pk.wantuch.spacebook.domain.model.todayNumber
import java.util.Calendar
import kotlin.random.Random

// ---------------------------------------------------------------------------------------------------------------------------------
// The pieces a screen can use. Full guide: docs/MASCOT.md.
//   MascotScreenHint(screen)   tells the mascot which screen is open (so its lines fit); AppNav does it for every route already.
//   MascotOverlay              (MascotOverlay.kt) the one living Spaco over the whole app; AppNav puts it once.
//   MascotWalker               the slot of the top bar where he lives (it draws nothing itself, it tells the overlay where the bar is).
//   MascotCorner               Spaco with a bubble in a fixed place, for screens without the top bar (sign in, onboarding).
//   MascotToast                a small bubble that appears at the top for a few seconds, used over quiz / reader / downloads.
//   MascotMessage              an inline card with a face and a sentence, for error and empty states.
//   Modifier.mascotTarget(id)  a control the guide can point at; Modifier.mascotKeepClear() a control his bubble must never cover.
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

/** A speech bubble with a small tail on the side of Spaco's mouth; it grows with the words that are said so far (the rest is invisible but keeps the size still). */
private class TailShape(private val tail: Dp, private val radius: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val t = with(density) { tail.toPx() }
        val r = with(density) { radius.toPx() }
        val rtl = layoutDirection == LayoutDirection.Rtl
        val left = if (rtl) 0f else t
        val right = if (rtl) size.width - t else size.width
        val cy = size.height * 0.5f
        val half = with(density) { 4.dp.toPx() }
        val path = Path().apply {
            addRoundRect(RoundRect(left, 0f, right, size.height, CornerRadius(r)))
            if (rtl) { moveTo(right - 1f, cy - half); lineTo(size.width, cy); lineTo(right - 1f, cy + half) }
            else { moveTo(left + 1f, cy - half); lineTo(0f, cy); lineTo(left + 1f, cy + half) }
            close()
        }
        return Outline.Generic(path)
    }
}

/** The mascot's small speech bubble: a few words in small type, with a tail to his mouth. [shown] = how many characters are said so far. */
@Composable
internal fun SpacoBubble(text: String, modifier: Modifier = Modifier, shown: Int = text.length) {
    val shape = remember { TailShape(6.dp, 12.dp) }
    val cs = MaterialTheme.colorScheme
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == LayoutDirection.Rtl
    val s = shown.coerceIn(0, text.length)
    val content = if (s >= text.length) androidx.compose.ui.text.AnnotatedString(text) else buildAnnotatedString {
        append(text.substring(0, s))
        withStyle(SpanStyle(color = Color.Transparent)) { append(text.substring(s)) }
    }
    Text(
        content,
        modifier = modifier.shadow(2.dp, shape).background(cs.surface, shape)
            .padding(start = if (rtl) 10.dp else 16.dp, end = if (rtl) 16.dp else 10.dp, top = 5.dp, bottom = 5.dp),
        color = cs.onSurface, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold,
    )
}

/**
 * Spaco with a bubble that comes out of his mouth, for the places where he stands still (sign in, onboarding, the toast over a quiz): the words
 * appear one by one while his mouth opens and closes with them. With "remove animations" the whole line is there at once and the mouth stays still.
 */
@Composable
internal fun SpacoSays(face: MascotFace, text: String, size: Dp, modifier: Modifier = Modifier, bubbleMax: Dp = 220.dp, onTap: (() -> Unit)? = null) {
    val context = LocalContext.current
    val reduced = remember { MascotHub.reducedMotion(context) }
    var shown by remember(text) { mutableIntStateOf(if (reduced) text.length else 0) }
    LaunchedEffect(text) {
        if (reduced) return@LaunchedEffect
        val t0 = SystemClock.uptimeMillis()
        while (shown < text.length) {
            shown = MascotSpeech.shown(text, SystemClock.uptimeMillis() - t0)
            delay(32)
        }
    }
    val target = if (shown < text.length) MascotSpeech.mouthOpen(text, shown) else 0f
    val mouth by animateFloatAsState(target, tween(70), label = "mouth")
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        val tap = if (onTap != null) Modifier.clickable(role = Role.Button, onClickLabel = "Ask Spaco") { onTap() } else Modifier
        Spaco(face, tap, size, description = null, mouth = if (shown < text.length) mouth else null)
        SpacoBubble(text, Modifier.padding(start = 2.dp).widthIn(max = bubbleMax), shown)
    }
}

/**
 * The slot of the top bar where Spaco lives. It draws nothing itself: it tells the overlay (MascotOverlay.kt) where the bar is, and Spaco, who is
 * drawn by the overlay so that he can also fly over the screen for the guide, walks and rests inside this slot. Only Spaco takes touches
 * (tap = a small reaction, double tap = [onTap], the assistant); the rest of the bar lets every tap through.
 */
@Composable
fun MascotWalker(modifier: Modifier = Modifier, @Suppress("UNUSED_PARAMETER") spacoSize: Dp = 44.dp, onTap: () -> Unit) {
    MascotHub.init(LocalContext.current)
    DisposableEffect(onTap) {
        MascotStage.onAsk = onTap
        onDispose { if (MascotStage.onAsk === onTap) MascotStage.onAsk = null }
    }
    DisposableEffect(Unit) { onDispose { MascotStage.setHome(null) } }
    Box(modifier.fillMaxWidth().height(56.dp).onGloballyPositioned { MascotStage.setHome(it.boundsInRoot()) })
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
    if (text != null && MascotHub.chatter) SpacoSays(face ?: shown, text, size, modifier, onTap = onTap)
    else Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        val tap = if (onTap != null) Modifier.clickable(role = Role.Button, onClickLabel = "Ask Spaco") { onTap() } else Modifier
        Spaco(face ?: shown, tap, size)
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
        if (shown != null) SpacoSays(shown.face, shown.text, 40.dp, Modifier.statusBarsPadding().padding(top = 6.dp), bubbleMax = 230.dp)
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
 * Wires the mascot to the app once, near the top of AppNav: the learner's play state (every answer makes events, every fifth right answer in a row
 * a combo), the three once-a-day moments (comeback, streak waiting, exam close), and the phone's network (offline / back online). It draws nothing.
 */
@Composable
fun MascotBinder(vm: MascotViewModel = hiltViewModel()) {
    val context = LocalContext.current
    MascotHub.init(context)
    val play by vm.play.collectAsStateWithLifecycle()
    LaunchedEffect(play) {
        play?.let {
            val today = todayNumber()
            MascotHub.onPlay(it, today)
            MascotHub.checkDaily(today, Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        }
    }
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
