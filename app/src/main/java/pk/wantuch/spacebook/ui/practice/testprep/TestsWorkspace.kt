package pk.wantuch.spacebook.ui.practice.testprep

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import pk.wantuch.spacebook.platform.PastPapers
import pk.wantuch.spacebook.ui.practice.testprep.PastPrepViewModel.Tab
import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/*
 * 2026-11-30 the all-in-one test dashboard (the website's sb-pastprep.js hubOpen / shellDraw / sideHtml / dashHtml): a sidebar (left on tablets, a
 * compact bar on phones) with the open test as a dropdown and the sections; the panes on the right. The tests themselves stay full width.
 */

/** one finished test (the website keeps the last 60 in sbPastPrep:sessions:v1) */
class TestSession(val test: String, val mode: String, val ts: Long, val secs: Int, val right: Int, val wrong: Int)

/** the workspace the student was in (test and section), kept so a reopened app returns to it; cleared by All tests */
object WsState {
    private fun p(c: Context) = c.getSharedPreferences("sb_past_prep", Context.MODE_PRIVATE)
    fun test(c: Context): String? = p(c).getString("sbpp:ws:test", null)
    fun section(c: Context): String? = p(c).getString("sbpp:ws:section", null)
    fun saveTest(c: Context, id: String) { p(c).edit().putString("sbpp:ws:test", id).apply() }
    fun saveSection(c: Context, s: String) { p(c).edit().putString("sbpp:ws:section", s).apply() }
    fun clear(c: Context) { p(c).edit().remove("sbpp:ws:test").remove("sbpp:ws:section").apply() }
}

object TestSessions {
    private const val KEY = "sbPastPrep:sessions:v1"
    private fun prefs(c: Context) = c.getSharedPreferences("sb_past_prep", Context.MODE_PRIVATE)
    fun all(c: Context): List<TestSession> = runCatching {
        val a = JSONArray(prefs(c).getString(KEY, "[]"))
        (0 until a.length()).map { a.getJSONObject(it).let { o -> TestSession(o.optString("test"), o.optString("mode"), o.optLong("ts"), o.optInt("secs"), o.optInt("right"), o.optInt("wrong")) } }
    }.getOrDefault(emptyList())
    fun add(c: Context, test: String, mode: String, secs: Int, right: Int, wrong: Int) {
        val out = JSONArray()
        out.put(JSONObject().put("test", test).put("mode", mode).put("ts", System.currentTimeMillis()).put("secs", secs).put("right", right).put("wrong", wrong))
        all(c).take(59).forEach { out.put(JSONObject().put("test", it.test).put("mode", it.mode).put("ts", it.ts).put("secs", it.secs).put("right", it.right).put("wrong", it.wrong)) }
        prefs(c).edit().putString(KEY, out.toString()).apply()
    }
}

private val TestKeys = setOf("REAL", "PRAC")
private val ClassKeys = setOf("CLASS", "SUBJECT", "RANGE")
private val StudyKeys = setOf("WORDS", "DOWNLOADS", "PLAN", "STATS", "RESTUDY")
private val Sections = listOf(
    Triple("DASH", "🏠", "Home"), Triple("REAL", "📄", "Real past paper test"), Triple("PRAC", "🧠", "Past paper practice"),
    Triple("CLASS", "🎓", "Class Wise test"), Triple("SUBJECT", "📚", "Subject Wise test"), Triple("RANGE", "🧩", "Subject, class to class"),
    Triple("WORDS", "🔤", "Word Bank"), Triple("DOWNLOADS", "⬇️", "Paper library"), Triple("PLAN", "📅", "Study plan"), Triple("STATS", "📊", "Progress & stats"), Triple("RESTUDY", "🔁", "Restudy & saved"),
)

/** the open test as a dropdown: switch to any test without going back (the section stays) */
@Composable
private fun TestSwitcher(tracks: List<TestTrack>, track: TestTrack, onSwitch: (String) -> Unit, onHome: () -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Pill).border(1.dp, tc(0x667DD3FC), RoundedCornerShape(14.dp)).clickable { open = true }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(colorOf(track.color)))
            Text(track.title + " " + track.fullName, color = tf(0xFF7DD3FC), fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            if (track.scale.isNotBlank()) Text(track.scale, color = tf(0xFFE0F2FE), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(tc(0x332563EB)).padding(horizontal = 7.dp, vertical = 2.dp))
            Text("  ▾", color = Ink, fontSize = 12.sp)
        }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            tracks.forEach { t ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(colorOf(t.color)))
                            Text("  " + t.title + " · " + t.fullName, color = tx(0xFF0F172A), fontWeight = if (t.id == track.id) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                        }
                    },
                    onClick = { open = false; if (t.id != track.id) onSwitch(t.id) else onHome() },   // the open test again = the dashboard
                )
            }
        }
    }
}

@Composable
private fun SideItem(icon: String, label: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier.clip(shape).background(if (on) tc(0x1F38BDF8) else Color.Transparent).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(3.dp).height(24.dp).clip(RoundedCornerShape(50)).background(if (on) tc(0xFF38BDF8) else Color.Transparent))
        Text(icon, fontSize = 15.sp, modifier = Modifier.padding(start = 9.dp))
        Text(label, color = if (on) tf(0xFFE0F2FE) else tx(0xFFCBD5E1), fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1,
            modifier = Modifier.padding(start = 9.dp, end = 10.dp, top = 9.dp, bottom = 9.dp))
    }
}

@Composable
private fun SideLabel(text: String) {
    Text(text, color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 2.dp))
}

/** the deep-linked section on its own (domain TestLink): a back arrow and the section's name over the pane, no workspace tabs, side menu or test dropdown */
@Composable
internal fun FocusShell(track: TestTrack, title: String, onBack: () -> Unit, pane: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(PageBg)) {
        Row(Modifier.fillMaxWidth().background(HeadBg).statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackPill(" Back", onBack)
            Text(track.title + " · " + title, color = tf(0xFFE0F2FE), fontWeight = FontWeight.Black, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) { pane() }
    }
}

/** the workspace: sidebar on the left from 700 dp, a compact header and section chips on a phone; [pane] is the section on the right */
@Composable
internal fun WorkspaceShell(
    tracks: List<TestTrack>, track: TestTrack, section: String, onSection: (String) -> Unit, onSwitch: (String) -> Unit, onBack: () -> Unit,
    pane: @Composable () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(PageBg)) {
        if (maxWidth >= 700.dp) Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(240.dp).fillMaxHeight().background(HeadBg).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { TestSwitcher(tracks, track, onSwitch, { onSection("DASH") }, Modifier.weight(1f)); ThemeBtn() }
                Spacer(Modifier.height(4.dp))
                SideItem("🏠", "Home", section == "DASH", Modifier.fillMaxWidth()) { onSection("DASH") }
                SideLabel("PAST PAPERS")
                Sections.filter { it.first in TestKeys }.forEach { (k, ic, lb) -> SideItem(ic, lb, k == section, Modifier.fillMaxWidth()) { onSection(k) } }
                SideLabel("CLASS & SUBJECT TESTS")
                Sections.filter { it.first in ClassKeys }.forEach { (k, ic, lb) -> SideItem(ic, lb, k == section, Modifier.fillMaxWidth()) { onSection(k) } }
                SideLabel("MY STUDY")
                Sections.filter { it.first in StudyKeys }.forEach { (k, ic, lb) -> SideItem(ic, lb, k == section, Modifier.fillMaxWidth()) { onSection(k) } }
                Spacer(Modifier.height(16.dp))
                SideItem("←", "All tests", false, Modifier.fillMaxWidth(), onBack)
            }
            Column(Modifier.weight(1f).fillMaxHeight().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) { pane() }
        } else Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().background(HeadBg).statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BackPill(" All tests", onBack)
                    TestSwitcher(tracks, track, onSwitch, { onSection("DASH") }, Modifier.weight(1f))
                    ThemeBtn()
                }
                val chipScroll = rememberScrollState()
                // the open section's chip is brought into view (a section opened earlier, or Downloads at the end of the line, was hidden off the screen)
                LaunchedEffect(section) { val i = Sections.indexOfFirst { it.first == section }.coerceAtLeast(0); chipScroll.animateScrollTo((i * 210 - 60).coerceAtLeast(0)) }
                Row(Modifier.horizontalScroll(chipScroll), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Sections.forEach { (k, ic, lb) -> SideItem(ic, lb, k == section) { onSection(k) } }
                }
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) { pane() }
        }
    }
}

// ---------------------------------------------------------------- panes

@Composable
private fun Tile(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Pill).border(1.dp, Edge, RoundedCornerShape(14.dp)).padding(vertical = 10.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Black, fontSize = 20.sp, color = color, maxLines = 1)
        Text(label, fontSize = 11.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** the Study plan section: the plan's circles and buttons */
@Composable
internal fun PlanSection(vm: PastPrepViewModel, t: TestTrack, pp: Color, onPlan: (PlanSpot?) -> Unit) {
    val context = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val v = StudyPlans.version
    val plan = StudyPlans.plan(context, t.id)
    var selTrack by remember { mutableStateOf<PlanTrack?>(null) }
    HubSection("📅", "Study plan", "Choose your days and daily hours; Start Study runs today's target.", tc(0xFF7C3AED), tc(0xFFC026D3)) {
        val hasPlan = plan != null && StudyPlans.ensureTracks(plan).let { plan.tracks.isNotEmpty() }
        if (hasPlan && plan != null) PlanCircles(plan, plan.tracks.firstOrNull()?.id, onTrackClick = { selTrack = it })
        PlanRow(t, pp, vm, onPlan)
    }
    selTrack?.let { trk -> if (plan != null) TrackStatsDialog(track = trk, plan = plan, onStudyNow = { selTrack = null; onPlan(plan.last) }, onClose = { selTrack = null }) }
}

@Composable
internal fun StatsSection(vm: PastPrepViewModel, t: TestTrack, pp: Color, onPlan: (PlanSpot?) -> Unit) {
    HubSection("📊", "Your progress", "Every answer is counted: right, wrong, accuracy and Restudy.", tc(0xFF2563EB), tc(0xFF0EA5E9)) { StatsRow(t, pp, vm, onPlan) }
}

/** restudy items of this test grouped by subject (the first part of the topic) with Restudy and Saved buttons */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RestudySection(vm: PastPrepViewModel, t: TestTrack, pp: Color, title: String = "Restudy & saved", sub: String = "The questions you got wrong, by subject, and the ones you bookmarked.", max: Int = 8) {
    val mine = vm.record.restudy.filter { it.test == t.id }
    val saved = vm.bookmarks.count { it.test == t.id }
    HubSection("🔁", title, sub, tc(0xFFDC2626), tc(0xFFF59E0B)) {
        val groups = mine.groupBy { it.t.substringBefore("·").trim().ifBlank { "Other" } }.entries.sortedByDescending { it.value.size }.take(max)
        if (groups.isEmpty()) Text("Nothing to restudy yet. Wrong answers collect here.", fontSize = 13.sp, color = Muted)
        val top = groups.firstOrNull()?.value?.size ?: 1
        groups.forEach { (name, list) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(name, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(.45f))
                Box(Modifier.weight(.45f).height(8.dp).clip(RoundedCornerShape(50)).background(Pill)) {
                    Box(Modifier.fillMaxWidth(list.size.toFloat() / top).fillMaxHeight().background(tc(0xFFDC2626)))
                }
                Text("${list.size}", color = Ink, fontWeight = FontWeight.Black, fontSize = 13.sp, modifier = Modifier.width(28.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallButton("🔁 Restudy (${mine.size})", tc(0xFFDC2626), enabled = mine.isNotEmpty()) { vm.openRestudy() }
            SmallButton("🔖 Saved ($saved)", tc(0xFFF59E0B), enabled = saved > 0) { vm.openSaved() }
        }
    }
}

private fun hm(secs: Int) = if (secs >= 3600) "%dh %02dm".format(secs / 3600, secs / 60 % 60) else "%d:%02d".format(secs / 60, secs % 60)

@Composable
private fun MiniCard(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(modifier.clip(shape).background(tc(0xA60F1E50)).border(1.dp, tc(0x4D38BDF8), shape).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = tf(0xFF93C5FD), maxLines = 1)
        content()
    }
}

@Composable
private fun BarLine(frac: Float, color: Color) {
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Pill)) {
        Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(50)).background(color))
    }
}

/** the Dashboard (2026-11-30, graphs instead of rings): four compact cards, the last 7 days and Recent tests, Weak areas. Real data only. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DashboardPane(vm: PastPrepViewModel, t: TestTrack, pp: Color, onOpen: (String) -> Unit, onPlan: (PlanSpot?) -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(t.id) { vm.loadDash() }
    @Suppress("UNUSED_VARIABLE") val v = StudyPlans.version
    val plan = StudyPlans.plan(context, t.id)
    var create by remember { mutableStateOf(false) }
    var stats by remember { mutableStateOf(false) }
    LaunchedEffect(StudyPlans.pendingCreate, t.id) { if (StudyPlans.pendingCreate == t.id) { StudyPlans.pendingCreate = null; create = true } }
    LaunchedEffect(StudyPlans.pendingStats, t.id, plan != null) { if (StudyPlans.pendingStats == t.id && plan != null) { StudyPlans.pendingStats = null; stats = true } }

    if (plan?.last != null) FilledButton("Continue where you left off", Green, tc(0xFF22C55E), Icons.AutoMirrored.Filled.ArrowForward) { onPlan(plan.last) }

    val sc = vm.record.tests[t.id]
    val right = sc?.right ?: 0; val wrong = sc?.wrong ?: 0; val n = right + wrong
    val paperN = vm.paper?.qs?.size ?: 0

    // ---- the path of this test (SpaceBook 2.0): four steps, the next one highlighted ----
    val allSessions = remember(t.id, vm.dash) { TestSessions.all(context).filter { it.test == t.id } }
    val stages = remember(allSessions) { pk.wantuch.spacebook.domain.model.TestPath.of(pathRuns(allSessions)) }
    MiniCard("🗺️ Your ${t.title} path · ${pk.wantuch.spacebook.domain.model.TestPath.doneCount(stages)}/${stages.size}", Modifier.fillMaxWidth()) {
        stages.forEach { s ->
            val cur = s.state == pk.wantuch.spacebook.domain.model.NodeState.CURRENT
            val done = s.state == pk.wantuch.spacebook.domain.model.NodeState.DONE
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (cur) tc(0xFF1D4ED8) else tc(0xFF14246B))
                    .border(1.dp, if (cur) tc(0xFF60A5FA) else tc(0x4D38BDF8), RoundedCornerShape(14.dp)).clickable { onOpen(s.section) }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(if (done) "✅" else s.icon, fontSize = 22.sp)
                Column(Modifier.weight(1f)) {
                    Text(s.title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(s.hint, color = if (cur) tf(0xFFE0F2FE) else Muted, fontSize = 11.5.sp)
                }
                Text(if (done) "Done" else if (cur) "Start ›" else "›", color = if (done) tx(0xFF4ADE80) else Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
        var examDay by remember(t.id) { mutableStateOf(pk.wantuch.spacebook.ui.home.ExamDates.get(context, t.id)) }
        pk.wantuch.spacebook.ui.home.ExamRow(t.title, examDay) { examDay = it; pk.wantuch.spacebook.ui.home.ExamDates.set(context, t.id, it) }
    }

    // ---- the four cards ----
    val plan1: @Composable (Modifier) -> Unit = { m ->
        MiniCard("📅 Today's plan", m) {
            if (plan == null) {
                Text("No plan yet", fontSize = 13.sp, color = Muted)
            } else {
                StudyPlans.ensureTracks(plan)
                val c = StudyPlans.calc(plan)
                Text("${StudyPlans.fmt(c.todayN)} / ${StudyPlans.fmt(c.todayTarget)}", fontWeight = FontWeight.Black, fontSize = 20.sp, color = Ink)
                BarLine(if (c.todayTarget > 0) c.todayN.toFloat() / c.todayTarget else 0f, tc(0xFF16A34A))
                Text(if (c.state == "behind") "${StudyPlans.fmt(c.pending)} pending" else if (c.state == "soon") "Plan starts soon" else if (c.state == "done") "Plan done 🎉" else "on track", fontSize = 11.sp, color = Muted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (plan != null) SmallButton("▶ Start Study", tc(0xFF16A34A)) { stats = true }
                SmallButton(if (plan == null) "Create plan" else "Edit plan", tc(0xFF7C3AED)) { create = true }
            }
        }
    }
    val snap = vm.dash
    val play by vm.playState.collectAsState(initial = pk.wantuch.spacebook.domain.model.PlayState())
    val todayN = pk.wantuch.spacebook.domain.model.todayNumber()
    val tot = snap?.tests?.totals
    val nums1: @Composable (Modifier) -> Unit = { m ->
        MiniCard("📊 Your numbers", m) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("${maxOf(tot?.streak ?: 0, play.streakAt(todayN))}" to "🔥 streak", "${maxOf(tot?.todayQuestions ?: 0, play.answeredAt(todayN))}" to "today", (if (n > 0) "${Math.round(right * 100f / n)}%" else "—") to "accuracy").forEach { (big, lb) ->
                    Column(Modifier.weight(1f)) {
                        Text(big, fontWeight = FontWeight.Black, fontSize = 20.sp, color = Ink)
                        Text(lb, fontSize = 11.sp, color = Muted, maxLines = 1)
                    }
                }
            }
            SmallButton("Progress & stats ›", tc(0xFF7C3AED)) { onOpen("STATS") }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 640.dp) Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            plan1(Modifier.weight(1.2f).fillMaxHeight()); nums1(Modifier.weight(1f).fillMaxHeight())
        } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { plan1(Modifier.fillMaxWidth()); nums1(Modifier.fillMaxWidth()) }
    }
    if (create) CreatePlanDialog(t, pp, plan, vm.poolN, onDone = { saved -> create = false; if (saved) stats = true })
    if (stats && plan != null) PlanStatsDialog(t, pp, plan, onEdit = { stats = false; create = true }, onContinue = { stats = false; onPlan(plan.last) }, onClose = { stats = false })

    // ---- start a test: grouped like the menu ----
    MiniCard("🚀 Start a test", Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val perRow = if (maxWidth >= 640.dp) 3 else 1
            @Composable fun group(title: String, items: List<Triple<String, String, Pair<String, String>>>) {
                Text(title.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Black, color = Muted, letterSpacing = 1.sp)
                items.chunked(perRow).forEach { rowItems ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { (key, ic, tt) ->
                            Row(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(tc(0xFF14246B)).border(1.dp, tc(0x4D38BDF8), RoundedCornerShape(14.dp)).clickable { onOpen(key) }.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(ic, fontSize = 22.sp)
                                Column(Modifier.weight(1f)) {
                                    Text(tt.first, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(tt.second, color = Muted, fontSize = 11.5.sp)
                                }
                                Text("›", color = Muted, fontSize = 20.sp)
                            }
                        }
                        repeat(perRow - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                group("Past papers", listOf(
                    Triple("REAL", "📄", "Real past paper test" to "The paper as it was, to check yourself"),
                    Triple("PRAC", "🧠", "Past paper practice" to "Similar MCQs for every question, to learn")))
                Spacer(Modifier.height(4.dp))
                group("Class & subject tests", listOf(
                    Triple("CLASS", "🎓", "Class Wise" to "All subjects of one class mixed"),
                    Triple("SUBJECT", "📚", "Subject Wise" to "One subject of a class"),
                    Triple("RANGE", "🧩", "Subject, class to class" to "One subject across classes")))
            }
        }
    }

    val sessions = remember(t.id) { TestSessions.all(context).filter { it.test == t.id }.take(4) }
    val recent: @Composable (Modifier) -> Unit = { m ->
        MiniCard("🏁 Recent tests", m) {
            if (sessions.isEmpty()) Text("No finished test yet. Press Finish at the end of a test.", fontSize = 12.sp, color = Muted)
            val fmt = remember { SimpleDateFormat("d MMM, HH:mm", Locale.US) }
            sessions.forEach { s ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.mode, color = Ink, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(fmt.format(Date(s.ts)) + " · " + hm(s.secs), color = Muted, fontSize = 10.sp)
                    }
                    Text("${s.right} ✔", color = tx(0xFF4ADE80), fontWeight = FontWeight.Black, fontSize = 12.sp)
                    Text("  ${s.wrong} ✖", color = tx(0xFFF87171), fontWeight = FontWeight.Black, fontSize = 12.sp)
                }
            }
        }
    }
    recent(Modifier.fillMaxWidth())

    RestudySection(vm, t, pp, "Weak areas", "Where you got questions wrong, by subject.", max = 4)
}

/** one subject, class to class: the subject key (the book id without "cls<N>-"), its name and the classes of the range that have a paper of it */
class RangeSel(val key: String, val name: String, val classes: List<Int>) {
    fun raw() = key + "|" + name + "|" + classes.joinToString(",")
    companion object {
        fun parse(raw: String): RangeSel? = runCatching { raw.split("|").let { RangeSel(it[0], it[1], it[2].split(",").map(String::toInt)) } }.getOrNull()
    }
}

// the same subject is sometimes filed under another short name in a higher class (Computer Science, Pakistan Studies, Islamic History): one entry in the lists
private val SUBJ_ALIAS = mapOf("cs" to "comp", "pak" to "pakstudy", "islhist" to "ishist")
private fun subjKey(s: String): String { val k = s.replace(Regex("^cls\\d+-"), ""); return SUBJ_ALIAS[k] ?: k }

/** a section that opens a test: the class / subject / range, the time, Continue (the website's setupOpen) */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SetupPane(vm: PastPrepViewModel, t: TestTrack, pp: Color, opt: String, startPaper: String = "", onGo: (mins: Int, paperIdx: Int, cls: Int, bookId: String?, title: String, rng: String) -> Unit) {
    var mins by remember(opt, t.id) { mutableStateOf(defMin(opt)) }
    var custom by remember(opt, t.id) { mutableStateOf("") }
    var paperIdx by remember(opt, t.id, startPaper, vm.papers.size) { mutableStateOf(pk.wantuch.spacebook.domain.model.TestLink.paperIndex(vm.papers.map { it.id }, startPaper)) }   // a deep link names the paper
    var cls by remember(opt, t.id) { mutableStateOf(vm.cls) }
    val ctx = LocalContext.current
    var idx by remember { mutableStateOf<pk.wantuch.spacebook.domain.model.CtIndex?>(null) }
    LaunchedEffect(opt) { if (opt == "SUBJECT" || opt == "RANGE") idx = runCatching { pk.wantuch.spacebook.platform.ClassTests.index(ctx) }.getOrNull() }
    fun booksOf(c: Int) = idx?.let { pk.wantuch.spacebook.platform.ClassTests.books(it, c) }.orEmpty()
    // Subject Wise: the books of the chosen class
    val books = if (opt == "SUBJECT") booksOf(cls) else emptyList()
    var bookIdx by remember(opt, t.id, cls) { mutableStateOf(0) }
    // the subject that opens first is the fullest one of the class (not the first in the alphabet, which may be a 25-MCQ book)
    LaunchedEffect(opt, t.id, cls, books.size) { if (books.isNotEmpty()) bookIdx = books.indexOfFirst { it.n == books.maxOf { b -> b.n } }.coerceAtLeast(0) }
    // Subject, class to class: every subject with the classes that have it
    val subjects = remember(idx) {
        val by = linkedMapOf<String, Pair<String, MutableList<Int>>>()
        if (idx != null) for (c in 1..12) booksOf(c).forEach { b ->
            val k = subjKey(b.s)
            by.getOrPut(k) { (if (k == "ped") "Pedagogy" else b.name.replace(Regex("\\s*[·\\uFFFD].*$"), "")) to mutableListOf() }.second.add(c)
        }
        by.entries.map { Triple(it.key, it.value.first, it.value.second.toList()) }
    }
    var subjIdx by remember(opt, t.id, subjects.size) { mutableStateOf(subjects.indexOfFirst { it.first == "eng" }.coerceAtLeast(0)) }
    var from by remember(opt, t.id) { mutableStateOf(6) }
    var to by remember(opt, t.id) { mutableStateOf(8) }
    val sel = subjects.getOrNull(subjIdx)
    val rangeCls = if (opt == "RANGE" && sel != null) (minOf(from, to)..maxOf(from, to)).filter { c -> booksOf(c).any { subjKey(it.s) == sel.first } } else emptyList()

    val m = custom.toIntOrNull()?.takeIf { it > 0 }?.let { minOf(300, it) } ?: if (custom.isEmpty()) mins else 0
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(tc(0xFF0B1A4A)).border(1.dp, tc(0x4D38BDF8), shape).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(optIcon(opt) + " " + optName(opt), fontWeight = FontWeight.Black, fontSize = 17.sp, color = Ink)
        Text(when (opt) {
            "CLASS" -> "Pick a class: the paper is made from all the subjects of that class together, with Change question for each question."
            "SUBJECT" -> "Pick a class and a subject: a 100-MCQ paper of that subject, and Change question gives more variants of each question."
            "RANGE" -> "Pick one subject and a range of classes (from, to): one 100-MCQ paper for every class in the range, each question with its variants."
            "PRAC" -> "Learn from a past paper: every question comes with similar new practice MCQs, Change question for more, and View in Book. Use the Real past paper test to check yourself."
            else -> "Set your test time. The clock starts only when you press Start on the next screen."
        }, fontSize = 12.sp, color = Muted)
        if ((opt == "REAL" || opt == "PRAC") && vm.papers.isNotEmpty()) {
            Text("Past paper", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
            val labels = vm.papers.map { "${it.board} · ${PastPapers.dateText(it.date, it.year)} · ${it.n} MCQs" }
            Picker("", labels, paperIdx, pp, Modifier.fillMaxWidth(), fill = true) { paperIdx = it }
        }
        if (opt == "CLASS" || opt == "SUBJECT") {
            Text(if (opt == "CLASS") "Questions from (all subjects of the class are mixed)" else "Class", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
            Picker("", (1..12).map { "Class $it" }, cls - 1, pp, Modifier.fillMaxWidth(), fill = true) { cls = it + 1 }
        }
        if (opt == "SUBJECT") {
            Text("Subject", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
            if (books.isEmpty()) Text("Class $cls subject papers are being added. Try another class.", fontSize = 12.5.sp, color = Muted)
            else Picker("", books.map { "${it.name} · ${it.n} MCQs" }, bookIdx, pp, Modifier.fillMaxWidth(), fill = true) { bookIdx = it }
        }
        if (opt == "RANGE") {
            Text("Subject", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
            Picker("", subjects.map { it.second }, subjIdx, pp, Modifier.fillMaxWidth(), fill = true) { subjIdx = it }   // only the subject's name: the classes are chosen below
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("From class", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
                    Picker("", (1..12).map { "Class $it" }, from - 1, pp, Modifier.fillMaxWidth(), fill = true) { from = it + 1 }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("To class", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
                    Picker("", (1..12).map { "Class $it" }, to - 1, pp, Modifier.fillMaxWidth(), fill = true) { to = it + 1 }
                }
            }
            Text(
                if (rangeCls.isNotEmpty()) "${rangeCls.size} paper${if (rangeCls.size == 1) "" else "s"} of up to 100 MCQs: Class ${rangeCls.joinToString(", ")}. Change question gives up to 10 more variants of each question."
                else "No paper of this subject in these classes. Pick other classes.", fontSize = 12.sp, color = tf(0xFFBAE6FD))
        }
        Text("How long is the test?", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 15, 30, 60, 90, 120).forEach { v ->
                val on = custom.isEmpty() && mins == v
                Text(if (v == 0) "No limit" else "$v min", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = if (on) Color.White else Ink,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) Blue else Pill).border(1.dp, if (on) tc(0xFF60A5FA) else Edge, RoundedCornerShape(50))
                        .clickable { mins = v; custom = "" }.padding(horizontal = 16.dp, vertical = 9.dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("or your own time", fontSize = 12.5.sp, color = Muted)
            androidx.compose.foundation.text.BasicTextField(
                value = custom, onValueChange = { custom = it.filter(Char::isDigit).take(3) }, singleLine = true,
                textStyle = TextStyle(color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Ink),
                modifier = Modifier.width(120.dp).clip(RoundedCornerShape(12.dp)).background(Pill).border(1.dp, Edge, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 9.dp),
                decorationBox = { inner -> if (custom.isEmpty()) Text("minutes", color = Muted, fontSize = 14.sp); inner() },
            )
        }
        Text(
            if (m > 0) "The test lasts $m minutes. The test ends when time is up."
            else "No time limit: the clock counts up from when you press Start.",
            fontSize = 12.5.sp, color = tf(0xFFBAE6FD),
        )
        val canGo = when (opt) { "SUBJECT" -> books.isNotEmpty(); "RANGE" -> rangeCls.isNotEmpty(); else -> true }
        FilledButton("Continue", Blue, Blue2, Icons.AutoMirrored.Filled.ArrowForward, enabled = canGo, modifier = Modifier.fillMaxWidth()) {
            when (opt) {
                "SUBJECT" -> books.getOrNull(bookIdx)?.let { b -> onGo(m, paperIdx, cls, b.s, "Subject Wise test · Class $cls · ${b.name}", "") }
                "RANGE" -> if (sel != null) {
                    val first = rangeCls.first()
                    val b = booksOf(first).first { subjKey(it.s) == sel.first }
                    val title = "Subject, class to class · ${sel.second} · Class $first" + if (rangeCls.size > 1) "–${rangeCls.last()}" else ""
                    onGo(m, paperIdx, first, b.s, title, RangeSel(sel.first, sel.second, rangeCls).raw())
                }
                else -> onGo(m, paperIdx, cls, null, "", "")
            }
        }
    }
}

/** the saved finished tests as the path's input (domain TestPath) */
internal fun pathRuns(sessions: List<TestSession>) = sessions.map { pk.wantuch.spacebook.domain.model.TestRun(pk.wantuch.spacebook.domain.model.runKindOf(it.mode), it.right, it.wrong) }
