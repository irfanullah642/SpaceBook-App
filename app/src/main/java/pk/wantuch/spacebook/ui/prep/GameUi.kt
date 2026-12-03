package pk.wantuch.spacebook.ui.prep

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import pk.wantuch.spacebook.ui.components.Mascot
import kotlin.math.roundToInt

/*
 * The game look of the Prep map and the Learn map (the design Irfan approved on 2026-12-03, docs/design/prep-learn-game-mock.html): chunky round
 * nodes with a bottom edge that press down, a gold ring around the node to do now, a golden key where a plan opens a node (never a lock, never
 * a price), a chest at the end of a level, a coloured banner that tells where you are, book islands, world cards. Everything is drawn with
 * shapes, gradients and emoji (no pictures); the few animations stop when the phone's animations are off.
 */

internal object GameColors {
    val Green = Color(0xFF3FB950); val GreenEdge = Color(0xFF2A8A3A)
    val Blue = Color(0xFF4C9AFF); val BlueEdge = Color(0xFF2B6FD1)
    val Gold = Color(0xFFF5C542); val GoldEdge = Color(0xFFC99A12)
    val KeyTop = Color(0xFFFFE58A); val KeyBottom = Color(0xFFFFC93C); val OnGold = Color(0xFF5A3A00)
    val Purple = Color(0xFF8E6CF0); val PurpleEdge = Color(0xFF5E3FBF)
    val Brown = Color(0xFFB46A2B); val BrownEdge = Color(0xFF7A4416)
}

// ---------- pure looks (tested in GameLookTest) ----------

/** a test's world card: its emblem and the two colours of its gradient (ARGB) */
internal data class WorldLook(val emoji: String, val top: Long, val bottom: Long)

internal fun worldLook(key: String): WorldLook = when (key) {
    "pst" -> WorldLook("🎒", 0xFF3F8CFF, 0xFF2A5FD1)
    "ct" -> WorldLook("🍎", 0xFFEF5B5B, 0xFFB83737)
    "dm" -> WorldLook("🎨", 0xFFE8821A, 0xFFB35A08)
    "pet" -> WorldLook("⚽", 0xFF2FB36A, 0xFF1A8247)
    "tt" -> WorldLook("🕌", 0xFF1FA6A0, 0xFF0F7C77)
    "at" -> WorldLook("📜", 0xFF9A6CF0, 0xFF6E43C4)
    "qari" -> WorldLook("📖", 0xFFC2569B, 0xFF8E3170)
    "sst-bio" -> WorldLook("🧬", 0xFF47B04B, 0xFF2C802F)
    "sst-math" -> WorldLook("📐", 0xFF4C7BE0, 0xFF2F55B0)
    "sst-gen" -> WorldLook("🌍", 0xFFD99412, 0xFFA66E00)
    "sst-it" -> WorldLook("💻", 0xFF4A5FD0, 0xFF3041A0)
    "ct-it" -> WorldLook("🖥️", 0xFFD9638A, 0xFFA63A60)
    else -> WorldLook("🚀", 0xFF4C9AFF, 0xFF2B6FD1)
}

/** a subject's book cover: its emoji and colour (ARGB), found from the subject's name */
internal data class SubjectLook(val emoji: String, val color: Long)

internal fun subjectLook(name: String): SubjectLook {
    val n = name.lowercase()
    return when {
        "pedagog" in n -> SubjectLook("🎓", 0xFFE8821A)
        "physical education" in n || "sport" in n -> SubjectLook("⚽", 0xFF2FB36A)
        "english" in n -> SubjectLook("📘", 0xFF3F8CFF)
        n.startsWith("gk") || "general knowledge" in n -> SubjectLook("🧭", 0xFF6E7FA3)
        "math" in n && "science" !in n -> SubjectLook("📕", 0xFFEF5B5B)
        "science" in n || "bio" in n || "chem" in n || "phys" in n -> SubjectLook("📗", 0xFF2FB36A)
        "social" in n || "pakistan" in n || "history" in n || "geograph" in n -> SubjectLook("🌍", 0xFFD99412)
        "islam" in n || "theolog" in n || "tajweed" in n || "quran" in n -> SubjectLook("🕌", 0xFF1FA6A0)
        "urdu" in n -> SubjectLook("📙", 0xFFC2569B)
        "arabic" in n -> SubjectLook("📜", 0xFF9A6CF0)
        "computer" in n || n.startsWith("it ") || n == "it" -> SubjectLook("💻", 0xFF4A5FD0)
        "draw" in n || "art" in n -> SubjectLook("🎨", 0xFFD9638A)
        else -> SubjectLook("📚", 0xFF5E7CB8)
    }
}

/** how many levels are cleared: all when the test is at 100%, else the levels before the one the learner is on */
internal fun clearedLevels(percent: Int, currentLevel: Int, levels: Int): Int =
    if (percent >= 100) levels else (currentLevel - 1).coerceIn(0, levels)

// ---------- small helpers ----------

@Composable
internal fun rememberReduceMotion(): Boolean {
    val ctx = LocalContext.current
    return remember { runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false) }
}

/** 0..1..0 over [ms]; stays 0 when animations are off */
@Composable
internal fun rememberPulse(reduce: Boolean, ms: Int = 1500): State<Float> {
    if (reduce) return remember { mutableStateOf(0f) }
    val t = rememberInfiniteTransition(label = "pulse")
    return t.animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
}

@Composable
internal fun isDarkLook(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** draws a rounded bottom edge [depth] lower than the content; the caller leaves [depth] of room under it with padding(bottom) before this */
internal fun Modifier.edge(color: Color, radius: Dp, depth: Dp = 4.dp): Modifier = drawBehind {
    drawRoundRect(color, topLeft = Offset(0f, depth.toPx()), size = size, cornerRadius = CornerRadius(radius.toPx()))
}

private fun darker(c: Color, by: Float = .32f) = lerp(c, Color.Black, by)

// ---------- nodes ----------

internal enum class NodeLook { DONE, CURRENT, OPEN, GATE, CHEST, ARENA }

/**
 * A chunky round node with a bottom edge (it presses down on touch). CURRENT is bigger with a gold ring ([progress] 0..1 of the round) and a
 * "START" bubble; GATE is the golden key; CHEST is the level's treasure ([wobble] while it is the one to open); [star] marks a finished node.
 */
@Composable
internal fun ChunkyNode(
    look: NodeLook, glyph: String, description: String, modifier: Modifier = Modifier,
    progress: Float = -1f, star: Boolean = false, wobble: Boolean = false, start: Boolean = false, onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val big = look == NodeLook.CURRENT
    val d = if (big) 72.dp else 62.dp
    val ringPad = 8.dp
    val reduce = rememberReduceMotion()
    val pulse = if (start || wobble) rememberPulse(reduce) else null
    val (face, edgeC) = when (look) {
        NodeLook.DONE -> GameColors.Green to GameColors.GreenEdge
        NodeLook.CURRENT -> GameColors.Blue to GameColors.BlueEdge
        NodeLook.OPEN -> cs.surfaceVariant to cs.outlineVariant
        NodeLook.GATE -> GameColors.KeyBottom to GameColors.GoldEdge
        NodeLook.CHEST -> GameColors.Brown to GameColors.BrownEdge
        NodeLook.ARENA -> GameColors.Purple to GameColors.PurpleEdge
    }
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val track = cs.outlineVariant
    val bubbleBg = cs.surface
    val bubbleLine = cs.outlineVariant
    Box(
        modifier.size(d + ringPad * 2, d + ringPad * 2 + 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClickLabel = description, onClick = onClick),
    ) {
        if (progress >= 0f) Canvas(Modifier.size(d + ringPad * 2).align(Alignment.TopCenter)) {
            val sw = 5.dp.toPx()
            val box = Size(size.width - sw, size.height - sw)
            drawArc(track, 0f, 360f, false, Offset(sw / 2, sw / 2), box, style = Stroke(sw))
            if (progress > 0f) drawArc(GameColors.Gold, -90f, 360f * progress.coerceAtMost(1f), false, Offset(sw / 2, sw / 2), box, style = Stroke(sw, cap = StrokeCap.Round))
        }
        Box(Modifier.align(Alignment.TopCenter).padding(top = ringPad).size(d, d + 6.dp)) {
            Box(Modifier.align(Alignment.TopStart).offset(y = 6.dp).size(d).background(edgeC, CircleShape))
            val faceMod = Modifier.align(Alignment.TopStart).offset(y = if (pressed) 4.dp else 0.dp).size(d)
                .graphicsLayer { if (wobble && pulse != null) rotationZ = (pulse.value - .5f) * 14f }
            Box(
                if (look == NodeLook.GATE) faceMod.background(Brush.radialGradient(listOf(GameColors.KeyTop, GameColors.KeyBottom)), CircleShape)
                else faceMod.background(face, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    glyph, fontWeight = FontWeight.Bold, fontSize = if (big) 30.sp else 25.sp,
                    color = when (look) { NodeLook.OPEN -> cs.onSurface; NodeLook.GATE -> GameColors.OnGold; else -> Color.White },
                )
            }
        }
        if (look == NodeLook.GATE) Text("✦", color = Color(0xFFFFB400), fontSize = 15.sp, modifier = Modifier.align(Alignment.TopEnd).padding(end = 6.dp, top = 6.dp))
        if (star) Text("⭐", fontSize = 15.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 4.dp))
        if (start) Text(
            "START", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = GameColors.BlueEdge,
            modifier = Modifier.align(Alignment.TopCenter)
                .offset { IntOffset(0, -(12.dp.roundToPx() + (4.dp.toPx() * (pulse?.value ?: 0f)).roundToInt())) }
                .background(bubbleBg, RoundedCornerShape(10.dp)).border(2.dp, bubbleLine, RoundedCornerShape(10.dp))
                .padding(horizontal = 9.dp, vertical = 2.dp),
        )
    }
}

/** the text beside a node: title, a hint line, an optional badge */
@Composable
internal fun NodeText(title: String, hint: String?, gold: Boolean, badge: String?, realBadge: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, color = MaterialTheme.colorScheme.onBackground)
        if (hint != null) Text(
            hint, fontSize = 12.sp, maxLines = 2,
            fontWeight = if (gold) FontWeight.Bold else FontWeight.Normal,
            color = if (gold) (if (isDarkLook()) Color(0xFFFFD35A) else Color(0xFF9A6B00)) else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (badge != null) GameBadge(badge, realBadge)
    }
}

@Composable
internal fun GameBadge(text: String, real: Boolean) {
    val dark = isDarkLook()
    val bg = if (real) (if (dark) Color(0xFF1D3566) else Color(0xFFE3EDFF)) else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (real) (if (dark) Color(0xFF9CC2FF) else Color(0xFF1554E0)) else MaterialTheme.colorScheme.onSurfaceVariant
    Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, modifier = Modifier.padding(top = 2.dp).background(bg, RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 1.dp))
}

/** the small slot where the guide character stands next to the node to do now (the current Mascot until the new cartoon one lands) */
@Composable
internal fun MascotSlot(modifier: Modifier = Modifier) {
    Mascot(modifier, diameter = 40.dp)
}

// ---------- banners and sections ----------

/** the banner at the top of a map that tells where you are; [top]/[bottom] are the gradient colours */
@Composable
internal fun GameBanner(kicker: String, title: String, emoji: String, top: Color, bottom: Color, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 4.dp).edge(darker(bottom), 16.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.horizontalGradient(listOf(top, bottom))).padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(kicker, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White.copy(alpha = .9f), maxLines = 1)
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            }
            Box(Modifier.size(40.dp).background(Color.White.copy(alpha = .22f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Text(emoji, fontSize = 20.sp) }
        }
    }
}

/** a subject's section: the book cover, its name, a line under it and a small count at the end */
@Composable
internal fun IslandCard(title: String, line: String, trailing: String, look: SubjectLook, dim: Boolean = false, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier.fillMaxWidth().padding(bottom = 4.dp).edge(cs.outlineVariant, 18.dp).clip(shape).background(cs.surface).border(2.dp, cs.outlineVariant, shape).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val cover = RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp, topEnd = 8.dp, bottomEnd = 8.dp)
        Box(
            Modifier.size(38.dp, 50.dp).clip(cover).background(Color(look.color).copy(alpha = if (dim) .5f else 1f))
                .drawBehind { drawRect(Color.Black.copy(alpha = .22f), size = Size(5.dp.toPx(), size.height)) },
            contentAlignment = Alignment.Center,
        ) { Text(look.emoji, fontSize = 18.sp) }
        Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, color = cs.onSurface)
            Text(line, fontSize = 11.5.sp, maxLines = 2, color = cs.onSurfaceVariant)
        }
        if (trailing.isNotEmpty()) Text(trailing, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = cs.onSurfaceVariant)
    }
}

/** a line with a label in the middle: "LEVEL 3 · CLASS 3", "FINISH LINE"; tappable when [onClick] is given */
@Composable
internal fun GameDivider(text: String, tint: Color, onClick: (() -> Unit)? = null) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Row(
        Modifier.fillMaxWidth().heightIn(min = if (onClick != null) 48.dp else 32.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClickLabel = text, onClick = onClick) else Modifier)
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).height(2.dp).background(line, RoundedCornerShape(2.dp)))
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = tint, modifier = Modifier.padding(horizontal = 10.dp), maxLines = 1)
        Box(Modifier.weight(1f).height(2.dp).background(line, RoundedCornerShape(2.dp)))
    }
}

/** a big tappable card with a chunky bottom edge (a level that is shut, the finished-levels bar) */
@Composable
internal fun EdgeCard(fill: Color, edgeColor: Color, onClick: () -> Unit, label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.fillMaxWidth().padding(bottom = 4.dp).edge(edgeColor, 16.dp).clip(shape).background(fill)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) { content() }
}

/** a wide button with a bottom edge that presses down */
@Composable
internal fun ChunkyButton(text: String, face: Color, edgeColor: Color, textColor: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val shape = RoundedCornerShape(16.dp)
    Box(modifier.fillMaxWidth().padding(bottom = 5.dp).edge(edgeColor, 16.dp, 5.dp).clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().offset(y = if (pressed) 3.dp else 0.dp).heightIn(min = 52.dp).clip(shape).background(face).padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) { Text(text, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = textColor, textAlign = TextAlign.Center, maxLines = 2) }
    }
}

// ---------- the golden key (what a plan opens) ----------

/** a friendly note when a node needs a plan: "Get the key" goes on to the plans, "Not now" stays. No price here, ever. */
@Composable
internal fun KeyDialog(what: String, onGet: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(78.dp).background(Brush.radialGradient(listOf(GameColors.KeyTop, GameColors.KeyBottom)), CircleShape), contentAlignment = Alignment.Center) { Text("🗝️", fontSize = 36.sp) }
                Spacer(Modifier.height(12.dp))
                Text("This treasure opens with a key", fontWeight = FontWeight.Bold, fontSize = 19.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
                Text(what, fontSize = 13.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 16.dp))
                ChunkyButton("GET THE KEY", GameColors.Gold, GameColors.GoldEdge, GameColors.OnGold, onClick = onGet)
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Not now", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

// ---------- loading ----------

/** shown while the path is being built: the guide, a line, and round nodes that breathe (still when animations are off) */
@Composable
internal fun PathSkeleton(text: String) {
    val reduce = rememberReduceMotion()
    val pulse by rememberPulse(reduce, 900)
    val tone = MaterialTheme.colorScheme.surfaceVariant
    val alpha = 1f - .5f * pulse
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Mascot(diameter = 48.dp)
            Text(text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onBackground)
        }
        Spacer(Modifier.height(10.dp))
        for (shift in listOf(0, 34, 60, 34, 0)) Row(Modifier.padding(start = (shift + 8).dp).graphicsLayer { this.alpha = alpha }, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(62.dp).background(tone, CircleShape))
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(width = 130.dp, height = 14.dp).background(tone, RoundedCornerShape(7.dp)))
                Box(Modifier.size(width = 80.dp, height = 11.dp).background(tone, RoundedCornerShape(6.dp)))
            }
        }
    }
}
