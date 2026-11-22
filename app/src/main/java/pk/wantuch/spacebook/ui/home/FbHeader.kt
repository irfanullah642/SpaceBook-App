package pk.wantuch.spacebook.ui.home

import pk.wantuch.spacebook.ui.Features
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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

/** One icon tab of the top bar; [key] is the website's data-page name, which AppNav turns into the app's own screen. */
internal class SectionTab(val key: String, val label: String, val icon: ImageVector)

internal val SECTION_TABS = listOf(
    // Home = the Study & Test Hub (HubScreen.kt), the old Home = News Feed (Irfan, 2026-11-22; the website's sb-hub.js)
    SectionTab("hub", "Home", SbIcons.Home),
    SectionTab("home", "News Feed", SbIcons.News),
    SectionTab("subjects", "Subjects", SbIcons.Subjects),
    SectionTab("tests-preps", "Tests Preps", SbIcons.TestsPreps),
    SectionTab("papers", "Papers", SbIcons.Papers),
    SectionTab("create-test", "Create Test", SbIcons.CreateTest),
    SectionTab("study-plan", "Study Plan", SbIcons.StudyPlan),
    SectionTab("games", "Games", SbIcons.Games),
).filter { Features.on(it.key) } // Papers and Games are switched off for now (ui/Features.kt)
// Ask AI, Report and Me are only in the bottom bar (AppNav), not here as well (Irfan, 2026-11-22)

private val TAB_MIN = 52.dp

/**
 * The website's header as a social app's top bar: the SpaceBook logo and search on the left, then one line icon per part of the app with
 * the open one underlined in the brand blue. Tabs that do not fit the width go into "More" (nothing is hidden). On a phone the icons get a
 * row of their own under the logo, like the Facebook app; on a tablet everything is one row.
 */
@Composable
fun FbTopBar(active: String, onSearch: () -> Unit, onSection: (String) -> Unit) {
    Surface(color = Color.White, shadowElevation = 2.dp) {
        BoxWithConstraints(Modifier.fillMaxWidth().statusBarsPadding()) {
            val wide = maxWidth >= 760.dp
            if (wide) {
                Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.sb_logo), "SpaceBook", Modifier.width(118.dp), contentScale = ContentScale.FillWidth)
                    SearchPill(onSearch, Modifier.padding(start = 10.dp).width(200.dp))
                    TabStrip(active, onSection, Modifier.weight(1f).padding(start = 12.dp))
                }
            } else {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 10.dp, top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.sb_logo), "SpaceBook", Modifier.width(112.dp), contentScale = ContentScale.FillWidth)
                        Spacer(Modifier.weight(1f))
                        Box(
                            Modifier.size(38.dp).clip(CircleShape).background(FbPage).clickable(onClick = onSearch).semantics { contentDescription = "Search books" },
                            contentAlignment = Alignment.Center,
                        ) { Icon(SbIcons.Search, null, tint = FbInk, modifier = Modifier.size(22.dp)) }
                    }
                    TabStrip(active, onSection, Modifier.fillMaxWidth().padding(horizontal = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun SearchPill(onSearch: () -> Unit, modifier: Modifier) {
    Surface(modifier.height(40.dp).clip(RoundedCornerShape(50)).clickable(onClick = onSearch), shape = RoundedCornerShape(50), color = FbPage) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(SbIcons.Search, "Search books", tint = FbMuted, modifier = Modifier.size(20.dp))
            Text("Search SpaceBook", color = FbMuted, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp), maxLines = 1)
        }
    }
}

/** As many tabs as fit, the open one always among them; the rest in the More menu. */
@Composable
private fun TabStrip(active: String, onSection: (String) -> Unit, modifier: Modifier) {
    BoxWithConstraints(modifier) {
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
        Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            shown.forEach { t -> IconTab(t.icon, t.label, t.key == active) { onSection(t.key) } }
            if (more.isNotEmpty()) MoreTab(more, active, onSection)
        }
    }
}

@Composable
private fun RowScope.IconTab(icon: ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = label; selected = on },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (on) FbBlue else FbMuted, modifier = Modifier.size(26.dp))
        if (on) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 6.dp).height(3.dp).clip(RoundedCornerShape(3.dp)).background(FbBlue))
    }
}

@Composable
private fun RowScope.MoreTab(items: List<SectionTab>, active: String, onSection: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val activeInside = items.any { it.key == active }
    Box(Modifier.weight(1f)) {
        Row(Modifier.fillMaxWidth()) { IconTab(SbIcons.More, "More", activeInside) { open = true } }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            items.forEachIndexed { i, t ->
                if (i > 0) HorizontalDivider(color = FbLine)
                DropdownMenuItem(
                    text = { Text(t.label, fontWeight = FontWeight.SemiBold, color = if (t.key == active) FbBlue else FbInk) },
                    leadingIcon = { Icon(t.icon, null, tint = if (t.key == active) FbBlue else FbMuted) },
                    onClick = { open = false; onSection(t.key) },
                )
            }
        }
    }
}
