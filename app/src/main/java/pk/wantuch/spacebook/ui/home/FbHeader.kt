package pk.wantuch.spacebook.ui.home

import pk.wantuch.spacebook.ui.theme.ti
import pk.wantuch.spacebook.ui.Features
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathData
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.R
import pk.wantuch.spacebook.ui.components.SbIcons

/** The brand blue the website's header and Home use (sb-header-menu.css / sb-home-fb.css). */
internal val FbBlue = Color(0xFF0284C7)
internal val FbInk: Color get() = ti(0xFF050505)
internal val FbMuted = Color(0xFF65676B)
internal val FbLine: Color get() = ti(0xFFE4E6EB)
internal val FbPage: Color get() = ti(0xFFF0F2F5)

/** The dark navy header (Irfan, 2026-11-24): the same navy and glowing blue as the website's header (sb-header-menu.css). */
internal val HdrNavyTop = Color(0xFF0B1D56)
internal val HdrNavyMid = Color(0xFF08154A)
internal val HdrNavyDeep = Color(0xFF061038)
internal val HdrGlow = Color(0xFF38BDF8)
internal val HdrBlueLight = Color(0xFF60A5FA)
internal val HdrPill = Color(0xFF2563EB)
internal val HdrPillDeep = Color(0xFF1D4ED8)
internal val HdrText = Color(0xFFE6EEFF)
internal val HdrSub = Color(0xFFC7D7FE)
internal val HdrHint = Color(0xFFB6C6EA)
internal val HdrMenu = Color(0xFF0A1A4F)
private val HdrShape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)

/** The colours of one look of the header: dark navy (the default) or light (the sun/moon button, HeaderLook). */
internal class HdrPalette(
    val light: Boolean, val top: Color, val mid: Color, val deep: Color, val text: Color, val title: Color, val sub: Color, val hint: Color,
    val glass: Color, val glassLine: Color, val searchIcon: Color, val menu: Color, val menuText: Color, val menuIcon: Color,
    val round: Color, val roundLine: Color, val roundIcon: Color, val edge: Color, val line: Color,
)
private val DarkHdr = HdrPalette(
    false, HdrNavyTop, HdrNavyMid, HdrNavyDeep, HdrText, Color.White, HdrSub, HdrHint,
    Color(0x471E3A8A), Color(0x8060A5FA), Color(0xFFDBE6FF), HdrMenu, Color.White, Color(0xFFBCD0FF),
    Color(0xBF0F2364), Color(0x9960A5FA), Color.White, HdrGlow, HdrBlueLight,
)
private val LightHdr = HdrPalette(
    true, Color.White, Color(0xFFF3F7FF), Color(0xFFEAF2FF), Color(0xFF1E293B), Color(0xFF0B1D56), Color(0xFF1D4ED8), Color(0xFF64748B),
    Color(0xFFF4F8FF), Color(0xFFBFD3F3), Color(0xFF1D4ED8), Color.White, Color(0xFF0F172A), Color(0xFF1D4ED8),
    Color.White, Color(0xFFBFD3F3), Color(0xFF1D4ED8), Color(0xFF7DD3FC), Color(0xFF60A5FA),
)
internal fun hdrPalette(light: Boolean) = if (light) LightHdr else DarkHdr

/** The look the header is in now (and reads the saved choice the first time). */
@Composable
internal fun rememberHdr(): HdrPalette {
    HeaderLook.init(LocalContext.current)
    val light by HeaderLook.light.collectAsState()
    return hdrPalette(light)
}

/**
 * The header's background framed by a thin glowing blue outline on all four sides (Irfan's image 2, 2026-11-24): an outer blue glow,
 * a soft inner glow along every edge (stronger along the bottom) and a 1dp light-blue line; the lower corners are rounded.
 */
internal fun Modifier.navyHeaderBg(p: HdrPalette = DarkHdr): Modifier = this
    .shadow(8.dp, HdrShape, ambientColor = p.edge, spotColor = HdrPill)
    .clip(HdrShape)
    .background(Brush.verticalGradient(0f to p.top, .55f to p.mid, 1f to p.deep))
    .drawBehind {
        val g = 9.dp.toPx()
        val edge = p.edge.copy(alpha = if (p.light) .10f else .16f)
        drawRect(Brush.verticalGradient(listOf(edge, Color.Transparent), startY = 0f, endY = g), size = Size(size.width, g))
        drawRect(Brush.horizontalGradient(listOf(edge, Color.Transparent), startX = 0f, endX = g), size = Size(g, size.height))
        drawRect(
            Brush.horizontalGradient(listOf(Color.Transparent, edge), startX = size.width - g, endX = size.width),
            topLeft = Offset(size.width - g, 0f), size = Size(g, size.height),
        )
        val bg = 12.dp.toPx()
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, p.edge.copy(alpha = if (p.light) .14f else .26f)), startY = size.height - bg, endY = size.height),
            topLeft = Offset(0f, size.height - bg), size = Size(size.width, bg),
        )
    }
    .border(1.dp, Brush.verticalGradient(listOf(p.line.copy(alpha = .55f), p.edge.copy(alpha = .75f))), HdrShape)

/** The logo in a glowing blue rounded square with "SpaceBook / KPK PORTAL" beside it, as on the website. */
@Composable
internal fun NavyBrand(modifier: Modifier = Modifier, p: HdrPalette = rememberHdr()) {
    Row(modifier.semantics(mergeDescendants = true) { contentDescription = "SpaceBook KPK Portal" }, verticalAlignment = Alignment.CenterVertically) {
        val sq = RoundedCornerShape(11.dp)
        Box(
            Modifier.size(38.dp).shadow(10.dp, sq, ambientColor = HdrPill, spotColor = HdrPill).clip(sq)
                .background(Brush.linearGradient(listOf(Color(0xFF3B82F6), HdrPillDeep, Color(0xFF4338CA))))
                .border(1.dp, Color(0x59BFDBFE), sq).padding(3.dp),
            contentAlignment = Alignment.Center,
        ) { Image(painterResource(R.drawable.sb_logo_mark), null, Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Fit) }
        Column(Modifier.padding(start = 8.dp)) {
            Text("SpaceBook", color = p.title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 17.sp, maxLines = 1)
            Text("KPK PORTAL", color = p.sub, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, lineHeight = 10.sp, maxLines = 1)
        }
    }
}

/** Search: a glass pill on wide screens, a round glass button on a phone. */
@Composable
internal fun NavySearch(onSearch: () -> Unit, pill: Boolean, modifier: Modifier = Modifier, p: HdrPalette = rememberHdr()) {
    if (pill) {
        Row(
            modifier.height(40.dp).clip(RoundedCornerShape(50)).background(p.glass).border(1.dp, p.glassLine, RoundedCornerShape(50))
                .clickable(onClick = onSearch).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(SbIcons.Search, "Search books", tint = p.searchIcon, modifier = Modifier.size(19.dp))
            Text("Search subjects, MCQs...", color = p.hint, fontSize = 13.sp, modifier = Modifier.padding(start = 7.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        Box(
            modifier.size(40.dp).clip(CircleShape).background(p.glass).border(1.dp, p.glassLine, CircleShape)
                .clickable(onClick = onSearch).semantics { contentDescription = "Search books" },
            contentAlignment = Alignment.Center,
        ) { Icon(SbIcons.Search, null, tint = p.searchIcon, modifier = Modifier.size(20.dp)) }
    }
}

/** A round glowing button of the header (Back, the theme switch), like the website's feedback and download buttons. */
@Composable
internal fun HdrRoundButton(icon: ImageVector, label: String, p: HdrPalette, modifier: Modifier = Modifier, tint: Color = p.roundIcon, onClick: () -> Unit) {
    Box(
        modifier.size(40.dp).shadow(6.dp, CircleShape, ambientColor = HdrPill, spotColor = HdrPill).clip(CircleShape).background(p.round)
            .border(1.dp, p.roundLine, CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp)) }
}

/** The sun/moon button: the icon shows the look a tap switches to (as on the website, sb-header-menu.js). */
@Composable
internal fun ThemeButton(p: HdrPalette, modifier: Modifier = Modifier) {
    HdrRoundButton(
        if (p.light) MoonIcon else SunIcon, if (p.light) "Switch to the dark theme" else "Switch to the light theme", p, modifier,
        tint = if (p.light) Color(0xFF1D4ED8) else Color(0xFFFDE68A),
    ) { HeaderLook.toggle() }
}

private fun lineIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = PathData(block), stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
    ).build()
internal val SunIcon: ImageVector by lazy {
    lineIcon("sun") {
        moveTo(16f, 12f); arcTo(4f, 4f, 0f, true, true, 8f, 12f); arcTo(4f, 4f, 0f, true, true, 16f, 12f); close()
        moveTo(12f, 2f); lineTo(12f, 4f); moveTo(12f, 20f); lineTo(12f, 22f); moveTo(4.9f, 4.9f); lineTo(6.3f, 6.3f); moveTo(17.7f, 17.7f); lineTo(19.1f, 19.1f)
        moveTo(2f, 12f); lineTo(4f, 12f); moveTo(20f, 12f); lineTo(22f, 12f); moveTo(4.9f, 19.1f); lineTo(6.3f, 17.7f); moveTo(17.7f, 6.3f); lineTo(19.1f, 4.9f)
    }
}
internal val MoonIcon: ImageVector by lazy {
    lineIcon("moon") { moveTo(20.5f, 14.5f); arcTo(8.5f, 8.5f, 0f, false, true, 9.5f, 3.5f); arcTo(8.5f, 8.5f, 0f, true, false, 20.5f, 14.5f); close() }
}
internal val BackIcon: ImageVector by lazy { lineIcon("back") { moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 18f); lineTo(5f, 12f); lineTo(11f, 6f) } }


/** One icon tab of the top bar; [key] is the website's data-page name, which AppNav turns into the app's own screen. */
internal class SectionTab(val key: String, val label: String, val icon: ImageVector)

internal val SECTION_TABS = listOf(
    // Home = the Study & Test Hub (HubScreen.kt), the old Home = News Feed (Irfan, 2026-11-22; the website's sb-hub.js)
    SectionTab("hub", "Home", SbIcons.Home),
    SectionTab("home", "Jobs", SbIcons.Jobs),   // was the News Feed (Irfan, 2026-11-28)
    SectionTab("subjects", "Books", SbIcons.Subjects),
    SectionTab("tests-preps", "Tests", SbIcons.TestsPreps),
    SectionTab("papers", "Papers", SbIcons.Papers),
    // Create Test removed (Irfan, 2026-11-24)
    SectionTab("study-plan", "Study Plan", SbIcons.StudyPlan),
    SectionTab("games", "Games", SbIcons.Games),
).filter { Features.on(it.key) } // Papers and Games are switched off for now (ui/Features.kt)
// Ask AI, Report and Me are only in the bottom bar (AppNav), not here as well (Irfan, 2026-11-22)

private val TAB_MIN = 68.dp
private val TAB_H = 54.dp

/**
 * The website's header as the app's top bar (Irfan, 2026-11-24): the logo in a glowing blue square with "SpaceBook / KPK PORTAL",
 * a glass search, then the tabs, each a line icon with its name under it, spread evenly over the width, the open one a glowing blue
 * pill. Dark navy by default, light with the sun/moon button (HeaderLook). Back (round, left of the tabs, and the phone's back button)
 * returns to the tab opened before (TabHistory). Tabs that do not fit go into "More". On a phone the tabs get a row of their own under
 * the logo; on a tablet everything is one row.
 */
@Composable
fun FbTopBar(active: String, onSearch: () -> Unit, onSection: (String) -> Unit) {
    val p = rememberHdr()
    val depth by TabHistory.depth.collectAsState()
    val open: (String) -> Unit = { key -> if (key != active) TabHistory.push(active); onSection(key) }
    val back: () -> Unit = { TabHistory.pop(active)?.let { onSection(it) } }
    BackHandler(enabled = depth > 0, onBack = back)
    Box(Modifier.fillMaxWidth().navyHeaderBg(p)) {
        BoxWithConstraints(Modifier.fillMaxWidth().statusBarsPadding()) {
            val wide = maxWidth >= 760.dp
            if (wide) {
                Row(Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    NavyBrand(p = p)
                    NavySearch(onSearch, pill = true, modifier = Modifier.padding(start = 14.dp).width(220.dp), p = p)
                    if (depth > 0) HdrRoundButton(BackIcon, "Back", p, Modifier.padding(start = 12.dp), onClick = back)
                    TabStrip(active, open, p, Modifier.weight(1f).padding(horizontal = 10.dp))
                    ThemeButton(p)
                }
            } else {
                Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (depth > 0) HdrRoundButton(BackIcon, "Back", p, Modifier.padding(end = 10.dp), onClick = back)
                        NavyBrand(p = p)
                        Spacer(Modifier.weight(1f))
                        ThemeButton(p, Modifier.padding(end = 8.dp))
                        NavySearch(onSearch, pill = false, p = p)
                    }
                    TabStrip(active, open, p, Modifier.fillMaxWidth().padding(horizontal = 4.dp))
                }
            }
        }
    }
}

/** As many tabs as fit, the open one always among them; the rest in the More menu. Each tab has an equal share of the width. */
@Composable
private fun TabStrip(active: String, onSection: (String) -> Unit, p: HdrPalette, modifier: Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val fit = (maxWidth / TAB_MIN).toInt().coerceAtLeast(2)
        val all = SECTION_TABS
        val shown: List<SectionTab>
        val more: List<SectionTab>
        if (fit >= all.size) { shown = all; more = emptyList() } else {
            val room = fit - 1                                     // one place for More
            val keep = all.take(room).toMutableList()
            val act = all.firstOrNull { it.key == active }
            if (act != null && act !in keep) { keep[keep.lastIndex] = act }
            shown = all.filter { it in keep }
            more = all.filter { it !in keep }
        }
        val wide = maxWidth >= 560.dp
        Row(Modifier.fillMaxWidth().height(TAB_H + 6.dp), verticalAlignment = Alignment.CenterVertically) {
            shown.forEach { t -> IconTab(t.icon, t.label, t.key == active, p, wide) { onSection(t.key) } }
            if (more.isNotEmpty()) MoreTab(more, active, onSection, p, wide)
        }
    }
}

@Composable
private fun RowScope.IconTab(icon: ImageVector, label: String, on: Boolean, p: HdrPalette, wide: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    // each tab gets an equal slot (spread evenly from the search to the right buttons); the pill inside stays a tab's size
    val base = Modifier.widthIn(max = 104.dp).fillMaxWidth().height(TAB_H)
    val look = if (on) {
        base.shadow(10.dp, shape, ambientColor = HdrPill, spotColor = HdrGlow).clip(shape)
            .background(Brush.verticalGradient(listOf(HdrPill, HdrPillDeep)))
            .border(1.dp, HdrBlueLight, shape)
    } else base.clip(shape)
    Box(Modifier.weight(1f).height(TAB_H).padding(horizontal = 2.dp), contentAlignment = Alignment.Center) {
        Column(
            look.clickable(role = Role.Tab, onClick = onClick).semantics(mergeDescendants = true) { contentDescription = label; selected = on },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, null, tint = if (on) Color.White else p.text, modifier = Modifier.size(25.dp))
            Text(
                label, color = if (on) Color.White else p.text, fontSize = if (wide) 13.5.sp else 12.sp, fontWeight = FontWeight.ExtraBold,
                maxLines = 1, softWrap = false, lineHeight = 14.sp, modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

@Composable
private fun RowScope.MoreTab(items: List<SectionTab>, active: String, onSection: (String) -> Unit, p: HdrPalette, wide: Boolean) {
    var open by remember { mutableStateOf(false) }
    val activeInside = items.any { it.key == active }
    Box(Modifier.weight(1f)) {
        Row(Modifier.fillMaxWidth()) { IconTab(SbIcons.More, "More", activeInside, p, wide) { open = true } }
        DropdownMenu(
            expanded = open, onDismissRequest = { open = false }, containerColor = p.menu,
            border = BorderStroke(1.dp, p.line.copy(alpha = .45f)), shape = RoundedCornerShape(12.dp),
        ) {
            items.forEachIndexed { i, t ->
                if (i > 0) HorizontalDivider(color = p.line.copy(alpha = .18f))
                val on = t.key == active
                DropdownMenuItem(
                    text = { Text(t.label, fontWeight = FontWeight.SemiBold, color = if (on) Color.White else p.menuText) },
                    leadingIcon = { Icon(t.icon, null, tint = if (on) Color.White else p.menuIcon) },
                    onClick = { open = false; onSection(t.key) },
                    modifier = if (on) Modifier.background(Brush.verticalGradient(listOf(HdrPill, HdrPillDeep))) else Modifier,
                )
            }
        }
    }
}
