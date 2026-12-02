package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Tests Preps in the website's dark navy look (public/sb-tests-preps.js, sb-tests-preps.css, 2026-11-24; same family as ClassGallery.kt and
 * BookSelection.kt): a glowing banner with mountain-and-gate art, glassy cards with a glowing border in turn blue /
 * purple / green / light, and a footer with a bilingual hint, "Secure & Trusted" and WhatsApp help. The cards come from the app's tracks.
 */

private const val WHATSAPP = "923430155606"   // public/contact.html, ClassGallery.kt, BookSelection.kt
private val Navy: Color get() = tx(0xFF071640)
private val NavyDeep: Color get() = tx(0xFF050D26)
private val Sky: Color get() = tx(0xFF38BDF8)
private val ACCENTS = listOf(Color(0xFF38BDF8), Color(0xFFA78BFA), Color(0xFF34D399), Color(0xFFE2E8F0))

/** One column on a phone, then 2, 3 and 4 as the screen gets wider (the website's breakpoints, in dp). */
private fun columnsFor(widthDp: Float): Int = when {
    widthDp < 560 -> 1
    widthDp < 820 -> 2
    widthDp < 1100 -> 3
    else -> 4
}

/** The syllabus line under a test's name: its subjects, from the official syllabus the app already carries. */
private fun syllabusLine(id: String): String =
    GOVT_SYLLABUS_MAP[id]?.subjects?.joinToString(" · ") ?: "Verified syllabus & model MCQs"

@Composable
internal fun TestsPrepsLook(
    tracks: List<TestTrack>,
    onSelect: (TestTrack) -> Unit,
) {
    val grid = rememberLazyGridState()
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Navy, NavyDeep)))) {
        val cols = columnsFor(maxWidth.value)
        val compact = maxWidth < 560.dp
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols), state = grid, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(if (cols == 1) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (cols == 1) 10.dp else 14.dp),
        ) {
            item(key = "banner", span = { GridItemSpan(maxLineSpan) }) { Banner(compact = maxWidth < 820.dp) }
            itemsIndexed(tracks, key = { _, t -> t.id }) { i, t -> TrackCard(t, ACCENTS[(i + i / 4) % ACCENTS.size], compact) { onSelect(t) } }
            item(key = "foot", span = { GridItemSpan(maxLineSpan) }) { Footer(wide = !compact) }
        }
    }
}

@Composable
private fun Banner(compact: Boolean) {
    val shape = RoundedCornerShape(if (compact) 16.dp else 20.dp)
    Box(
        Modifier.fillMaxWidth()
            .shadow(14.dp, shape, ambientColor = Sky, spotColor = Sky)
            .clip(shape)
            .background(Brush.linearGradient(0f to tc(0xFF0A2A8A), .4f to tc(0xFF0B2577), .7f to tc(0xFF0A1F63), 1f to tc(0xFF123A9C), start = Offset.Zero, end = Offset(1400f, 300f)))
            .border(1.5.dp, Sky.copy(alpha = .75f), shape),
    ) {
        MountainArt(Modifier.matchParentSize(), faint = compact)
        Row(
            Modifier.fillMaxWidth().heightIn(min = if (compact) 0.dp else 112.dp).padding(horizontal = if (compact) 14.dp else 24.dp, vertical = if (compact) 14.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("📣", fontSize = if (compact) 34.sp else 46.sp)
            Box(Modifier.padding(horizontal = if (compact) 12.dp else 18.dp).width(2.dp).height(if (compact) 48.dp else 58.dp).background(tc(0x667DD3FC)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("KPK & National Recruitment & Entry Tests Preparation Bank", color = tf(Color.White), fontWeight = FontWeight.Black, fontSize = if (compact) 17.sp else 23.sp, lineHeight = if (compact) 21.sp else 28.sp)
                Text("ETEA · NTS · KPPSC · PMDC · FPSC · Verified Syllabus & Model MCQs", color = tf(0xFFBAE6FD), fontWeight = FontWeight.SemiBold, fontSize = if (compact) 12.sp else 14.sp)
            }
        }
    }
}

/** The website's banner art on navy: glowing mountains, a cyan hill and a gate, at the right of the banner. */
@Composable
private fun MountainArt(modifier: Modifier, faint: Boolean) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val boxW = if (faint) w else w * .44f
        val left = if (faint) 0f else w - boxW
        val sx = boxW / 520f; val sy = h / 110f
        fun p(x: Float, y: Float) = Offset(left + x * sx, y * sy)
        val alpha = if (faint) .3f else .9f
        drawCircle(Brush.radialGradient(listOf(Sky.copy(alpha = .4f), Color.Transparent), center = p(390f, 110f), radius = 260f * sx), radius = 260f * sx, center = p(390f, 110f), alpha = alpha)
        val mt = Path().apply { listOf(60f to 110f, 170f to 30f, 200f to 48f, 240f to 14f, 300f to 62f, 340f to 40f, 430f to 110f).forEachIndexed { i, (x, y) -> if (i == 0) moveTo(p(x, y).x, p(x, y).y) else lineTo(p(x, y).x, p(x, y).y) }; close() }
        drawPath(mt, Brush.verticalGradient(listOf(tc(0xFFE0F2FE), tc(0xFF7DD3FC), tc(0xFF1E3A8A)), startY = 14f * sy, endY = h), alpha = alpha)
        val snow = Path().apply { listOf(222f to 30f, 240f to 14f, 262f to 32f, 250f to 30f, 242f to 36f, 232f to 28f).forEachIndexed { i, (x, y) -> if (i == 0) moveTo(p(x, y).x, p(x, y).y) else lineTo(p(x, y).x, p(x, y).y) }; close() }
        drawPath(snow, Color.White, alpha = alpha)
        val hill = Path().apply {
            moveTo(p(0f, 110f).x, h); cubicTo(p(80f, 80f).x, p(80f, 80f).y, p(160f, 92f).x, p(160f, 92f).y, p(260f, 96f).x, p(260f, 96f).y)
            cubicTo(p(360f, 100f).x, p(360f, 100f).y, p(440f, 78f).x, p(440f, 78f).y, p(520f, 90f).x, p(520f, 90f).y); lineTo(p(520f, 110f).x, h); close()
        }
        drawPath(hill, Brush.verticalGradient(listOf(tc(0x8C22D3EE), tc(0xFF0B2577)), startY = 78f * sy, endY = h), alpha = alpha)
        // the gate: two towers, a wall and a glowing arch
        val stone = tx(0xFF1E3A8A); val line = tx(0xFF7DD3FC)
        fun rect(x: Float, y: Float, rw: Float, rh: Float) {
            val o = p(372f + x, 44f + y)
            drawRect(stone, o, androidx.compose.ui.geometry.Size(rw * sx, rh * sy), alpha = alpha)
            drawRect(line, o, androidx.compose.ui.geometry.Size(rw * sx, rh * sy), alpha = alpha, style = Stroke(1.4f))
        }
        rect(0f, 14f, 22f, 52f); rect(74f, 14f, 22f, 52f); rect(18f, 26f, 60f, 40f); rect(20f, 20f, 56f, 6f)
        val gate = Path().apply {
            moveTo(p(406f, 110f).x, p(0f, 110f).y); lineTo(p(406f, 90f).x, p(406f, 90f).y)
            quadraticTo(p(420f, 72f).x, p(420f, 72f).y, p(434f, 90f).x, p(434f, 90f).y); lineTo(p(434f, 110f).x, p(434f, 110f).y); close()
        }
        drawPath(gate, Sky.copy(alpha = .55f), alpha = alpha)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackCard(t: TestTrack, ac: Color, compact: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    // Irfan's reference: cards filled in their colour (vivid blue, purple, green) or light with dark text
    val light = ac == ACCENTS[3] && pk.wantuch.spacebook.ui.home.HeaderLook.isLight   // the pale card is the light look only; in the dark look it is slate
    val fill = when (ac) {
        ACCENTS[0] -> listOf(Color(0xFF2563EB), Color(0xFF1D4ED8), Color(0xFF0B2A8A))
        ACCENTS[1] -> listOf(Color(0xFF7C3AED), Color(0xFF5B21B6), Color(0xFF2E1065))
        ACCENTS[2] -> listOf(Color(0xFF16A34A), Color(0xFF15803D), Color(0xFF064E3B))
        else -> if (light) listOf(Color.White, Color(0xFFEEF4FF), Color(0xFFDBE7FF)) else listOf(Color(0xFF334155), Color(0xFF1E293B), Color(0xFF0F172A))
    }
    val ink = if (light) Color(0xFF0F172A) else Color.White
    val ring = if (light) Color(0xFF93C5FD) else Color.White.copy(alpha = .7f)
    Box(
        Modifier.fillMaxWidth()
            .shadow(10.dp, shape, ambientColor = ac, spotColor = ac.copy(alpha = .7f))
            .clip(shape)
            .background(Brush.linearGradient(0f to fill[0], .5f to fill[1], 1f to fill[2], start = Offset.Zero, end = Offset(900f, 400f)))
            .border(1.5.dp, if (light) Color(0xFFBFDBFE) else ac.copy(alpha = .8f), shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = if (compact) 84.dp else 100.dp).padding(start = 12.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tile = if (compact) 52.dp else 60.dp
            Box(
                Modifier.size(tile).shadow(8.dp, CircleShape, ambientColor = ac, spotColor = ac).clip(CircleShape)
                    .background(if (light) Brush.radialGradient(listOf(Color.White, Color(0xFFDBEAFE))) else Brush.radialGradient(listOf(Color.White.copy(alpha = .35f), Color.White.copy(alpha = .08f))))
                    .border(2.dp, ring, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text(t.emoji, fontSize = if (compact) 24.sp else 28.sp) }
            Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                // the name wraps only between words; the BPS pill drops under it when both do not fit on one line
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    Text(t.title, fontWeight = FontWeight.Black, fontSize = 17.sp, color = ink, lineHeight = 20.sp, style = TextStyle(hyphens = Hyphens.None, lineBreak = LineBreak.Heading))
                    if (t.scale.isNotBlank()) Text(
                        t.scale.substringBefore('·').trim(), color = if (light) Color(0xFF1D4ED8) else Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, maxLines = 1, softWrap = false,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (light) Color(0xFFDBEAFE) else Color.White.copy(alpha = .16f))
                            .border(1.dp, ring, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Text(t.fullName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (light) Color(0xFF1E293B) else Color(0xFFF1F5F9), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(syllabusLine(t.id), fontSize = 11.5.sp, color = if (light) Color(0xFF475569) else Color(0xFFDBEAFE), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                Modifier.padding(start = 6.dp).size(34.dp).shadow(6.dp, CircleShape, ambientColor = ac, spotColor = ac).clip(CircleShape)
                    .background(if (light) Color(0xFF1D4ED8) else Color.White.copy(alpha = .18f)).border(1.5.dp, if (light) Color(0xFF1D4ED8) else ring, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Color.White, modifier = Modifier.size(17.dp)) }
        }
    }
}

@Composable
private fun Footer(wide: Boolean) {
    val ctx = LocalContext.current
    val openWa = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$WHATSAPP")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val infoShape = RoundedCornerShape(16.dp)
        Column(
            Modifier.fillMaxWidth().clip(infoShape).background(tc(0xA60F1E50)).border(1.dp, Sky.copy(alpha = .35f), infoShape).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Info, null, tint = Sky, modifier = Modifier.size(22.dp))
                Text("Select your test preparation option to start your preparation journey.", color = tf(0xFFE2E8F0), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
            }
            Text(
                "اپنی تیاری شروع کرنے کے لیے مناسب آپشن منتخب کریں۔", color = tf(0xFFBAE6FD), fontSize = 16.sp, lineHeight = 28.sp,
                textAlign = TextAlign.Right, style = TextStyle(textDirection = TextDirection.Rtl), modifier = Modifier.fillMaxWidth(),
            )
        }
        val safe: @Composable (Modifier) -> Unit = { m -> FootCard(m, Icons.Rounded.VerifiedUser, "Secure & Trusted", "Your data is safe with us.", Brush.horizontalGradient(listOf(tc(0xD9064E3B), tc(0xD9042F2E))), tc(0x9934D399), tc(0xFF34D399), tc(0xFFD1FAE5), null) }
        val help: @Composable (Modifier) -> Unit = { m -> FootCard(m, Icons.AutoMirrored.Rounded.Chat, "Need Help?", "Contact on WhatsApp · 0343 0155606", Brush.horizontalGradient(listOf(tc(0xFF15803D), tc(0xFF22C55E))), tc(0xFF86EFAC), Color.White, tc(0xFFF0FDF4)) { openWa() } }
        if (wide) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { safe(Modifier.weight(1f)); help(Modifier.weight(1f)) }
        else { safe(Modifier.fillMaxWidth()); help(Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun FootCard(
    modifier: Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, bg: Brush, border: Color, iconTint: Color, subColor: Color, onClick: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(16.dp)
    val m = modifier.shadow(8.dp, shape, ambientColor = border, spotColor = border).clip(shape).background(bg).border(1.5.dp, border, shape)
    Row((if (onClick != null) m.clickable(onClick = onClick) else m).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(iconTint.copy(alpha = .16f)).border(1.5.dp, iconTint.copy(alpha = .6f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, color = tf(Color.White), fontWeight = FontWeight.Black, fontSize = 15.sp)
            Text(sub, color = subColor, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
        }
        if (onClick != null) Box(Modifier.size(32.dp).clip(CircleShape).background(tc(0x33FFFFFF)), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = tf(Color.White), modifier = Modifier.size(16.dp))
        }
    }
}
