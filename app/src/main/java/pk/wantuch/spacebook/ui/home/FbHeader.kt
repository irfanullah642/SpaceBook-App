package pk.wantuch.spacebook.ui.home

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
internal val FbInk = Color(0xFF050505)
internal val FbMuted = Color(0xFF65676B)
internal val FbLine = Color(0xFFE4E6EB)
internal val FbPage = Color(0xFFF0F2F5)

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
private val HdrGlass = Color(0x471E3A8A)        // rgba(30, 58, 138, .28)
private val HdrGlassLine = Color(0x8060A5FA)    // rgba(96, 165, 250, .5)

private val HdrShape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)

/**
 * Navy gradient framed by a thin glowing blue outline on all four sides (Irfan's image 2, 2026-11-24): an outer blue glow,
 * a soft inner glow along every edge (stronger along the bottom) and a 1dp light-blue line; the lower corners are rounded.
 */
internal fun Modifier.navyHeaderBg(): Modifier = this
    .shadow(8.dp, HdrShape, ambientColor = HdrGlow, spotColor = HdrPill)
    .clip(HdrShape)
    .background(Brush.verticalGradient(0f to HdrNavyTop, .55f to HdrNavyMid, 1f to HdrNavyDeep))
    .drawBehind {
        val g = 9.dp.toPx()
        val edge = HdrGlow.copy(alpha = .16f)
        drawRect(Brush.verticalGradient(listOf(edge, Color.Transparent), startY = 0f, endY = g), size = Size(size.width, g))
        drawRect(Brush.horizontalGradient(listOf(edge, Color.Transparent), startX = 0f, endX = g), size = Size(g, size.height))
        drawRect(
            Brush.horizontalGradient(listOf(Color.Transparent, edge), startX = size.width - g, endX = size.width),
            topLeft = Offset(size.width - g, 0f), size = Size(g, size.height),
        )
        val bg = 12.dp.toPx()
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, HdrGlow.copy(alpha = .26f)), startY = size.height - bg, endY = size.height),
            topLeft = Offset(0f, size.height - bg), size = Size(size.width, bg),
        )
    }
    .border(1.dp, Brush.verticalGradient(listOf(HdrBlueLight.copy(alpha = .55f), HdrGlow.copy(alpha = .75f))), HdrShape)

/** The logo in a glowing blue rounded square with "SpaceBook / KPK PORTAL" beside it, as on the website. */
@Composable
internal fun NavyBrand(modifier: Modifier = Modifier) {
    Row(modifier.semantics(mergeDescendants = true) { contentDescription = "SpaceBook KPK Portal" }, verticalAlignment = Alignment.CenterVertically) {
        val sq = RoundedCornerShape(11.dp)
        Box(
            Modifier.size(38.dp).shadow(10.dp, sq, ambientColor = HdrPill, spotColor = HdrPill).clip(sq)
                .background(Brush.linearGradient(listOf(Color(0xFF3B82F6), HdrPillDeep, Color(0xFF4338CA))))
                .border(1.dp, Color(0x59BFDBFE), sq).padding(3.dp),
            contentAlignment = Alignment.Center,
        ) { Image(painterResource(R.drawable.sb_logo_mark), null, Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Fit) }
        Column(Modifier.padding(start = 8.dp)) {
            Text("SpaceBook", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 17.sp, maxLines = 1)
            Text("KPK PORTAL", color = HdrSub, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, lineHeight = 10.sp, maxLines = 1)
        }
    }
}

/** Search: a glass pill on wide screens, a round glass button on a phone. */
@Composable
internal fun NavySearch(onSearch: () -> Unit, pill: Boolean, modifier: Modifier = Modifier) {
    if (pill) {
        Row(
            modifier.height(40.dp).clip(RoundedCornerShape(50)).background(HdrGlass).border(1.dp, HdrGlassLine, RoundedCornerShape(50))
                .clickable(onClick = onSearch).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(SbIcons.Search, "Search books", tint = Color(0xFFDBE6FF), modifier = Modifier.size(19.dp))
            Text("Search subjects, MCQs...", color = HdrHint, fontSize = 13.sp, modifier = Modifier.padding(start = 7.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        Box(
            modifier.size(40.dp).clip(CircleShape).background(HdrGlass).border(1.dp, HdrGlassLine, CircleShape)
                .clickable(onClick = onSearch).semantics { contentDescription = "Search books" },
            contentAlignment = Alignment.Center,
        ) { Icon(SbIcons.Search, null, tint = Color(0xFFDBE6FF), modifier = Modifier.size(20.dp)) }
    }
}


/** One icon tab of the top bar; [key] is the website's data-page name, which AppNav turns into the app's own screen. */
internal class SectionTab(val key: String, val label: String, val icon: ImageVector)

internal val SECTION_TABS = listOf(
    // Home = the Study & Test Hub (HubScreen.kt), the old Home = News Feed (Irfan, 2026-11-22; the website's sb-hub.js)
    SectionTab("hub", "Home", SbIcons.Home),
    SectionTab("home", "News Feed", SbIcons.News),
    SectionTab("subjects", "Books", SbIcons.Subjects),
    SectionTab("tests-preps", "Tests", SbIcons.TestsPreps),
    SectionTab("papers", "Papers", SbIcons.Papers),
    // Create Test removed (Irfan, 2026-11-24)
    SectionTab("study-plan", "Study Plan", SbIcons.StudyPlan),
    SectionTab("games", "Games", SbIcons.Games),
).filter { Features.on(it.key) } // Papers and Games are switched off for now (ui/Features.kt)
// Ask AI, Report and Me are only in the bottom bar (AppNav), not here as well (Irfan, 2026-11-22)

private val TAB_MIN = 62.dp
private val TAB_H = 50.dp

/**
 * The website's header as the app's top bar, in the dark navy look (Irfan, 2026-11-24): the logo in a glowing blue square with
 * "SpaceBook / KPK PORTAL", a glass search, then the tabs, each a line icon with its name under it, the open one a glowing blue pill.
 * Tabs that do not fit the width go into "More" (nothing is hidden). On a phone the tabs get a row of their own under the logo;
 * on a tablet everything is one row.
 */
@Composable
fun FbTopBar(active: String, onSearch: () -> Unit, onSection: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().navyHeaderBg()) {
        BoxWithConstraints(Modifier.fillMaxWidth().statusBarsPadding()) {
            val wide = maxWidth >= 760.dp
            if (wide) {
                Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    NavyBrand()
                    NavySearch(onSearch, pill = true, modifier = Modifier.padding(start = 14.dp).width(220.dp))
                    TabStrip(active, onSection, Modifier.weight(1f).padding(start = 12.dp))
                }
            } else {
                Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        NavyBrand()
                        Spacer(Modifier.weight(1f))
                        NavySearch(onSearch, pill = false)
                    }
                    TabStrip(active, onSection, Modifier.fillMaxWidth().padding(horizontal = 6.dp))
                }
            }
        }
    }
}

/** As many tabs as fit, the open one always among them; the rest in the More menu. */
@Composable
private fun TabStrip(active: String, onSection: (String) -> Unit, modifier: Modifier) {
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
        val count = shown.size + if (more.isEmpty()) 0 else 1
        Row(
            Modifier.widthIn(max = 96.dp * count).fillMaxWidth().height(TAB_H + 6.dp),   // grouped in the middle on a tablet, as on the website verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        ) {
            shown.forEach { t -> IconTab(t.icon, t.label, t.key == active) { onSection(t.key) } }
            if (more.isNotEmpty()) MoreTab(more, active, onSection)
        }
    }
}

@Composable
private fun RowScope.IconTab(icon: ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    // weight shares the width out; the inner cap keeps tablet tabs web-sized instead of stretched
    val base = Modifier.widthIn(max = 92.dp).fillMaxWidth().height(TAB_H)
    val look = if (on) {
        base.shadow(10.dp, shape, ambientColor = HdrPill, spotColor = HdrGlow).clip(shape)
            .background(Brush.verticalGradient(listOf(HdrPill, HdrPillDeep)))
            .border(1.dp, HdrBlueLight, shape)
    } else base.clip(shape)
    Box(Modifier.weight(1f).height(TAB_H), contentAlignment = Alignment.Center) {
        Column(
            look.clickable(role = Role.Tab, onClick = onClick).semantics(mergeDescendants = true) { contentDescription = label; selected = on },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, null, tint = if (on) Color.White else HdrText, modifier = Modifier.size(22.dp))
            Text(
                label, color = if (on) Color.White else HdrText, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                lineHeight = 11.sp, modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

@Composable
private fun RowScope.MoreTab(items: List<SectionTab>, active: String, onSection: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val activeInside = items.any { it.key == active }
    Box(Modifier.weight(1f)) {
        Row(Modifier.fillMaxWidth()) { IconTab(SbIcons.More, "More", activeInside) { open = true } }
        DropdownMenu(
            expanded = open, onDismissRequest = { open = false }, containerColor = HdrMenu,
            border = BorderStroke(1.dp, HdrBlueLight.copy(alpha = .45f)), shape = RoundedCornerShape(12.dp),
        ) {
            items.forEachIndexed { i, t ->
                if (i > 0) HorizontalDivider(color = HdrBlueLight.copy(alpha = .18f))
                val on = t.key == active
                DropdownMenuItem(
                    text = { Text(t.label, fontWeight = FontWeight.SemiBold, color = Color.White) },
                    leadingIcon = { Icon(t.icon, null, tint = if (on) Color.White else Color(0xFFBCD0FF)) },
                    onClick = { open = false; onSection(t.key) },
                    modifier = if (on) Modifier.background(Brush.verticalGradient(listOf(HdrPill, HdrPillDeep))) else Modifier,
                )
            }
        }
    }
}
