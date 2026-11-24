package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Tests Preps in the website's new look (public/sb-tests-preps.js, sb-tests-preps.css): a blue banner with mountain-and-fort artwork, soft cards tinted in each test's colour, and a "Prepare Smart • Achieve More" footer on a wave.
 */

private fun parseColor(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex.trim())) }.getOrDefault(tc(0xFF0284C7))

/** One column on a phone, then 2, 3, 4 and 5 as the screen gets wider (the website's breakpoints, in dp). */
private fun columnsFor(widthDp: Float): Int = when {
    widthDp < 560 -> 1
    widthDp < 820 -> 2
    widthDp < 1100 -> 3
    widthDp < 1350 -> 4
    else -> 5
}

/** The syllabus line under a test's name: its subjects, from the official syllabus the app already carries. */
private fun syllabusLine(id: String): String =
    GOVT_SYLLABUS_MAP[id]?.subjects?.joinToString(" · ")?.let { "Syllabus: $it" } ?: "Verified syllabus & model MCQs"

@Composable
internal fun TestsPrepsLook(tracks: List<TestTrack>, onSelect: (TestTrack) -> Unit) {
    val grid = rememberLazyGridState()
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(tc(0xFFF8FBFF), tc(0xFFEEF5FF))))) {
        val cols = columnsFor(maxWidth.value)
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols), state = grid, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(if (cols == 1) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (cols == 1) 10.dp else 14.dp),
        ) {
            item(key = "banner", span = { GridItemSpan(maxLineSpan) }) {
                Banner(compact = maxWidth < 820.dp)
            }
            items(tracks, key = { it.id }) { t -> TrackCard(t, compact = cols == 1) { onSelect(t) } }
            item(key = "foot", span = { GridItemSpan(maxLineSpan) }) { Footer() }
        }
    }
}

@Composable
private fun Banner(compact: Boolean) {
    val shape = RoundedCornerShape(if (compact) 14.dp else 18.dp)
    Box(
        Modifier.padding(horizontal = 14.dp).fillMaxWidth()
            .shadow(10.dp, shape, ambientColor = tx(0xFF1D4ED8), spotColor = tx(0xFF1D4ED8))
            .clip(shape)
            .background(Brush.linearGradient(0f to tc(0xFF0B2A6F), .45f to tc(0xFF1D4ED8), .7f to tc(0xFF2563EB), 1f to tc(0xFF1E40AF), start = Offset.Zero, end = Offset(1400f, 300f))),
    ) {
        MountainArt(Modifier.matchParentSize(), faint = compact)
        val content: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("📣", fontSize = if (compact) 34.sp else 46.sp)
                Box(Modifier.padding(horizontal = if (compact) 12.dp else 18.dp).width(2.dp).height(if (compact) 44.dp else 56.dp).background(tc(Color.White.copy(alpha = .35f))))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("KPK & National Recruitment & Entry Tests Preparation Bank", color = tf(Color.White), fontWeight = FontWeight.ExtraBold, fontSize = if (compact) 17.sp else 22.sp, lineHeight = if (compact) 21.sp else 27.sp)
                    Text("ETEA · NTS · KPPSC · PMDC · FPSC · Verified Syllabus & Model MCQs", color = tf(0xFFDBEAFE), fontWeight = FontWeight.Medium, fontSize = if (compact) 12.sp else 14.sp)
                }
            }
        }
        if (compact) {
            Box(Modifier.padding(14.dp)) { content() }
        } else {
            Row(Modifier.fillMaxWidth().heightIn(min = 104.dp).padding(horizontal = 22.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { content() }
            }
        }
    }
}


/** The website's banner art: snowy mountains, green hills and a fort, drawn to the right of the banner. */
@Composable
private fun MountainArt(modifier: Modifier, faint: Boolean) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        // the art box: on a wide banner the middle-right part, on a phone the whole width
        val boxW = if (faint) w else w * .46f
        val left = if (faint) 0f else w - boxW
        val sx = boxW / 520f; val sy = h / 110f
        fun p(x: Float, y: Float) = Offset(left + x * sx, y * sy)
        val alpha = if (faint) .35f else .95f
        val mt = Path().apply { val pts = listOf(60f to 110f, 170f to 30f, 200f to 48f, 240f to 14f, 300f to 62f, 340f to 40f, 430f to 110f); moveTo(p(pts[0].first, pts[0].second).x, p(0f, pts[0].second).y); pts.drop(1).forEach { (x, y) -> lineTo(p(x, y).x, p(x, y).y) }; close() }
        drawPath(mt, Brush.verticalGradient(listOf(tc(0xFFE0F2FE), tc(0xFF93C5FD), tc(0xFF1E3A8A)), startY = 14f * sy, endY = h), alpha = alpha)
        val snow = Path().apply { listOf(222f to 30f, 240f to 14f, 262f to 32f, 250f to 30f, 242f to 36f, 232f to 28f).forEachIndexed { i, (x, y) -> if (i == 0) moveTo(p(x, y).x, p(x, y).y) else lineTo(p(x, y).x, p(x, y).y) }; close() }
        drawPath(snow, Color.White, alpha = alpha)
        val hill = Path().apply {
            moveTo(p(0f, 110f).x, h); cubicTo(p(80f, 80f).x, p(80f, 80f).y, p(160f, 92f).x, p(160f, 92f).y, p(260f, 96f).x, p(260f, 96f).y)
            cubicTo(p(360f, 100f).x, p(360f, 100f).y, p(440f, 78f).x, p(440f, 78f).y, p(520f, 90f).x, p(520f, 90f).y); lineTo(p(520f, 110f).x, h); close()
        }
        drawPath(hill, Brush.verticalGradient(listOf(tc(0xFF4ADE80), tc(0xFF166534)), startY = 78f * sy, endY = h), alpha = alpha)
        // the fort: two towers, a wall and a blue gate
        val stone = tx(0xFFCBD5E1); val line = tx(0xFF64748B)
        fun rect(x: Float, y: Float, rw: Float, rh: Float) {
            val o = p(372f + x, 44f + y)
            drawRect(stone, o, androidx.compose.ui.geometry.Size(rw * sx, rh * sy), alpha = alpha)
            drawRect(line, o, androidx.compose.ui.geometry.Size(rw * sx, rh * sy), alpha = alpha, style = Stroke(1.2f))
        }
        rect(0f, 14f, 22f, 52f); rect(74f, 14f, 22f, 52f); rect(18f, 26f, 60f, 40f); rect(20f, 20f, 56f, 6f)
        val gate = Path().apply {
            moveTo(p(372f + 34f, 110f).x, p(0f, 110f).y); lineTo(p(406f, 90f).x, p(406f, 90f).y)
            quadraticTo(p(420f, 72f).x, p(420f, 72f).y, p(434f, 90f).x, p(434f, 90f).y); lineTo(p(434f, 110f).x, p(434f, 110f).y); close()
        }
        drawPath(gate, tc(0xFF1E3A8A), alpha = alpha)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackCard(t: TestTrack, compact: Boolean, onClick: () -> Unit) {
    val tc = parseColor(t.color)
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.padding(horizontal = 14.dp).fillMaxWidth()
            .shadow(6.dp, shape, ambientColor = tc, spotColor = tc.copy(alpha = .6f))
            .clip(shape)
            .background(Brush.linearGradient(0f to Color.White, .45f to Color.White, 1f to lerp(Color.White, tc, .09f), start = Offset.Zero, end = Offset(900f, 400f)))
            .border(1.dp, lerp(Color.White, tc, .22f), shape)
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.matchParentSize()) { Box(Modifier.width(5.dp).fillMaxHeight().background(tc)) }
        Row(
            Modifier.fillMaxWidth().heightIn(min = if (compact) 80.dp else 92.dp).padding(start = if (compact) 14.dp else 18.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tile = if (compact) 50.dp else 58.dp
            Box(
                Modifier.size(tile).shadow(4.dp, RoundedCornerShape(if (compact) 14.dp else 16.dp), spotColor = tc).clip(RoundedCornerShape(if (compact) 14.dp else 16.dp))
                    .background(Brush.linearGradient(listOf(lerp(Color.White, tc, .14f), lerp(Color.White, tc, .30f)))),
                contentAlignment = Alignment.Center,
            ) { Text(t.emoji, fontSize = if (compact) 26.sp else 30.sp) }
            Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                // the name wraps only between words; the BPS pill drops under it when both do not fit on one line
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    Text(t.title, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = Color(0xFF0F172A), lineHeight = 20.sp, style = TextStyle(hyphens = Hyphens.None, lineBreak = LineBreak.Heading))
                    if (t.scale.isNotBlank()) Text(
                        t.scale, color = tc, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, maxLines = 1, softWrap = false,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(lerp(Color.White, tc, .12f))
                            .border(1.dp, lerp(Color.White, tc, .28f), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Text(t.fullName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(syllabusLine(t.id), fontSize = 11.5.sp, color = Color(0xFF475569), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = tc, modifier = Modifier.padding(start = 6.dp).size(18.dp))
        }
    }
}


@Composable
private fun Footer() {
    Box(Modifier.fillMaxWidth().height(110.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            fun x(v: Float) = v / 1440f * w
            fun y(v: Float) = v / 120f * h
            val back = Path().apply {
                moveTo(0f, y(70f)); cubicTo(x(240f), y(120f), x(480f), y(20f), x(760f), y(50f)); cubicTo(x(1040f), y(80f), x(1240f), y(10f), w, y(40f)); lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(back, tc(0xFFBFDBFE), alpha = .55f)
            val front = Path().apply {
                moveTo(0f, y(95f)); cubicTo(x(300f), y(60f), x(560f), y(120f), x(860f), y(90f)); cubicTo(x(1120f), y(64f), x(1300f), y(90f), w, y(70f)); lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(front, tc(0xFF2563EB), alpha = .85f)
        }
        Row(Modifier.padding(start = 16.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("🚀", fontSize = 28.sp)
            Text(
                " Prepare Smart ", fontFamily = FontFamily.Cursive, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = tf(0xFF1E3A8A),
            )
            Text("•", fontSize = 22.sp, color = tf(0xFF2563EB), fontWeight = FontWeight.Bold)
            Text(" Achieve More", fontFamily = FontFamily.Cursive, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = tf(0xFF1E3A8A))
        }
    }
}
