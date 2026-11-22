package pk.wantuch.spacebook.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.wantuch.spacebook.R
import pk.wantuch.spacebook.data.prep.PastPaperRef
import pk.wantuch.spacebook.data.prep.PastPapers
import pk.wantuch.spacebook.ui.AppViewModel
import pk.wantuch.spacebook.ui.Features
import pk.wantuch.spacebook.ui.components.SbIcons

/*
 * Home: the "Study & Test Hub" (Irfan, 2026-11-22), the website's public/sb-hub.js drawn natively. The old Home (class Stories, News Feed /
 * My Stats / Project Stats) is the "News Feed" tab now (Routes.FEED).
 *   banner · STUDENTS card (→ Library) · TEST PREPARATION card (→ Tests Preps) · Your Progress · Quick Access · Latest Resources · footer.
 * Progress is the student's real numbers (MyNumbers from the same records as My Stats); Latest Resources are the newest real past papers
 * (assets/pastpapers/index.json).
 */

/** Where the hub's buttons go. [openSection] takes the website's page names ("subjects", "tests-preps", "assistant", "home" = News Feed ...). */
class HubActions(
    val openStudents: () -> Unit,
    val openTestPrep: () -> Unit,
    val openSection: (String) -> Unit,
    val openMyStats: () -> Unit,
)

private val HubNavy = Color(0xFF0B2056)
private val HubBlue = Color(0xFF1554E0)
private val HubInk = Color(0xFF1C2A44)
private val HubMute = Color(0xFF5B6B86)
private val HubLine = Color(0xFFE6EDF7)
private val HubGold = Color(0xFFFFC21A)
private val DotGold = Color(0xFFF5A300)

@Composable
fun HubScreen(app: AppViewModel, actions: HubActions, vm: HomeViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val prep by vm.prep.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }
    var papers by remember { mutableStateOf<List<Pair<String, PastPaperRef>>?>(null) }
    LaunchedEffect(Unit) { papers = PastPapers.all(context) }
    val numbers = remember(prep) { prep?.let { MyNumbers.of(it) } }
    HubContent(numbers, papers, actions)
}

/**
 * Everything the hub draws, with no view model (the screenshot test draws it too). Irfan's design (2026-11-22), its pictures cropped into
 * res/drawable/hub_*.webp (the same files as the website's images/hub/): on a tablet the banner, the two cards and the footer are the design's
 * own artwork; on a phone the same photos with live text, so the words stay readable.
 */
@Composable
internal fun HubContent(numbers: MyNumbers?, papers: List<Pair<String, PastPaperRef>>?, actions: HubActions) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFEEF4FD), Color(0xFFF6F9FF))))) {
        val wide = maxWidth >= 700.dp
        val twoCards = maxWidth >= 1000.dp
        // a wide screen has the design's navy side menu beside the page
        val side = maxWidth >= 1000.dp
        Row(Modifier.fillMaxSize()) {
        if (side) SideMenu(actions.openSection, actions.openMyStats)
        Column(
            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = if (wide) 16.dp else 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 1460.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Banner(wide)
                val stu: @Composable (Modifier) -> Unit = { m ->
                    BigCard(
                        m, wide, full = R.drawable.hub_card_students, fullRatio = 684f / 316f, photo = R.drawable.hub_photo_students,
                        title = "STUDENTS", icon = "🎓", sub = "Learn everything. Understand better.",
                        text = listOf("All Classes", "All Subjects", "Words & Meaning", "Sentence Translation", "Maths Step-by-Step", "Solved Exercises"),
                        button = "Explore Student Learning", bg = listOf(Color(0xFF0F3FB6), Color(0xFF1554E0), Color(0xFF2F8CFF)),
                        box = Color(0xFFEEF4FF), boxInk = HubNavy, btn = Color(0xFF0B2A7A), onClick = actions.openStudents,
                    )
                }
                val test: @Composable (Modifier) -> Unit = { m ->
                    BigCard(
                        m, wide, full = R.drawable.hub_card_test, fullRatio = 720f / 316f, photo = R.drawable.hub_photo_test,
                        title = "TEST PREPARATION", icon = "🏆", sub = "Prepare smart. Achieve more.",
                        text = listOf("PST", "CT", "SST", "Lecturer", "ETEA", "NTS", "Past Papers", "Thousands of MCQs", "Study Plan & Mock Tests"),
                        button = "Start Test Preparation", bg = listOf(Color(0xFF1C6410), Color(0xFF3F9A1D), Color(0xFF86C840)),
                        box = Color(0xFFEDF9E2), boxInk = Color(0xFF163D0C), btn = Color(0xFF145A0A), onClick = actions.openTestPrep,
                    )
                }
                // Test Preparation first, Students second (Irfan, 2026-11-22)
                if (twoCards) Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    test(Modifier.weight(720f)); stu(Modifier.weight(684f))
                } else { test(Modifier.fillMaxWidth()); stu(Modifier.fillMaxWidth()) }
                if (wide) Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight()) { Progress(numbers) }
                    Box(Modifier.weight(1.2f).fillMaxHeight()) { QuickAccess(wide) }
                }
                else { Progress(numbers); QuickAccess(wide) }
                Latest()
                Footer(wide)
            }
            Spacer(Modifier.height(60.dp))
        }
        }
    }
}

private class SideItem(val key: String, val label: String, val icon: ImageVector)

private val SIDE = listOf(
    SideItem("hub", "Dashboard", SbIcons.Home), SideItem("home", "News Feed", SbIcons.News), SideItem("subjects", "Classes & Subjects", SbIcons.Subjects),
    SideItem("tests-preps", "Tests Preps", SbIcons.TestsPreps), SideItem("create-test", "Create Test", SbIcons.CreateTest),
    SideItem("assistant", "Ask SpaceBook", SbIcons.Assistant), SideItem("study-plan", "Study Plan", SbIcons.StudyPlan),
    SideItem("grammar-stats", "Grammar Stats", SbIcons.GrammarStats), SideItem("saved", "Saved", SbIcons.Saved), SideItem("report", "Suggest / Report", SbIcons.Report),
).filter { Features.on(it.key) }

/** The design's side menu (the website's #sidebar on Home, sb-hub.css): navy, white line icons, the open page as a blue pill, the "Dream Big…" card. */
@Composable
private fun SideMenu(onSection: (String) -> Unit, onResults: () -> Unit) {
    Column(
        Modifier.width(240.dp).fillMaxHeight().background(Brush.verticalGradient(listOf(Color(0xFF0C2D74), Color(0xFF0A2160), Color(0xFF081A4A))))
            .verticalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SIDE.forEach { item ->
            val on = item.key == "hub"
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .then(if (on) Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF2A7BFF), HubBlue))).border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(12.dp)) else Modifier)
                    .clickable(role = Role.Button) {
                        when (item.key) {
                            "hub" -> {}
                            "report" -> pk.wantuch.spacebook.ui.report.ReportRequests.ask()
                            else -> onSection(item.key)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(item.icon, null, tint = Color.White, modifier = Modifier.size(21.dp))
                Spacer(Modifier.width(12.dp))
                Text(item.label, color = Color(0xFFE8EEFC), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
        Spacer(Modifier.height(10.dp))
        Image(painterResource(R.drawable.hub_side_quote), "Dream Big… Study Smart… Achieve More…", contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp)))
    }
}

@Composable
private fun Banner(wide: Boolean) {
    val shape = RoundedCornerShape(16.dp)
    if (wide) {
        Image(painterResource(R.drawable.hub_banner), "Study & Test Hub", contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth().clip(shape))
        return
    }
    Box(Modifier.fillMaxWidth().clip(shape).background(Brush.horizontalGradient(listOf(Color(0xFFF2F7FF), Color(0xFFDCEAFF))))) {
        Image(painterResource(R.drawable.hub_banner_art), null, contentScale = ContentScale.FillHeight,
            modifier = Modifier.align(Alignment.CenterEnd).height(96.dp))
        Row(
            Modifier.fillMaxWidth().height(96.dp)
                .background(Brush.horizontalGradient(0f to Color(0xFAF2F7FF), 0.72f to Color(0xF2F2F7FF), 1f to Color(0x4DF2F7FF)))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(painterResource(R.drawable.hub_banner_book), null, modifier = Modifier.width(52.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Study & Test Hub", color = HubNavy, fontSize = 23.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    buildAnnotatedString {
                        listOf("Study", "Learn", "Practice", "Prepare", "Excel").forEachIndexed { i, w ->
                            if (i > 0) withStyle(SpanStyle(color = DotGold, fontStyle = FontStyle.Normal)) { append(" • ") }
                            append(w)
                        }
                    },
                    color = HubNavy, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BigCard(
    modifier: Modifier, wide: Boolean, full: Int, fullRatio: Float, photo: Int, title: String, icon: String, sub: String, text: List<String>, button: String,
    bg: List<Color>, box: Color, boxInk: Color, btn: Color, onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    if (wide) {
        Image(painterResource(full), "$title: $button", contentScale = ContentScale.FillBounds,
            modifier = modifier.aspectRatio(fullRatio).clip(shape).clickable(role = Role.Button, onClick = onClick))
        return
    }
    Column(modifier.clip(shape).background(Brush.linearGradient(bg)).clickable(role = Role.Button, onClick = onClick)) {
        Box(Modifier.fillMaxWidth().height(200.dp)) {
            Image(painterResource(photo), null, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize())
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(60.dp).background(Brush.verticalGradient(listOf(Color.Transparent, bg[1]))))
        }
        Column(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(icon, fontSize = 26.sp)
                Spacer(Modifier.width(8.dp))
                Text(title, color = Color.White, fontSize = if (title.length > 10) 23.sp else 27.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text(sub, color = HubGold, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center)
            Text(
                buildAnnotatedString {
                    text.forEachIndexed { i, w ->
                        if (i > 0) append(" • ")
                        append(w)
                    }
                },
                color = boxInk, fontSize = 13.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().background(box.copy(alpha = 0.95f), RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 9.dp),
            )
            Surface(shape = RoundedCornerShape(40.dp), color = btn, border = BorderStroke(2.dp, Color.White.copy(alpha = 0.35f)), shadowElevation = 3.dp,
                modifier = Modifier.clip(RoundedCornerShape(40.dp)).clickable(onClick = onClick)) {
                Row(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(button, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.width(8.dp))
                    Icon(SbIcons.Forward, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun Section(icon: Int, title: String, more: String? = null, onMore: () -> Unit = {}, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, HubLine), shadowElevation = 1.dp, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 13.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(icon), null, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, color = HubNavy, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                if (more != null) Row(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFFE9F1FF)).clickable(onClick = onMore).padding(horizontal = 11.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(more, color = HubBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Icon(SbIcons.Forward, null, tint = HubBlue, modifier = Modifier.size(15.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun Progress(n: MyNumbers?) {
    Section(R.drawable.hub_h_progress, "Your Progress", modifier = Modifier.fillMaxHeight()) {
        if (n == null) { Text("Loading your progress…", color = HubMute, fontSize = 13.5.sp); return@Section }
        val goalPct = n.goalPct
        val acc = n.accuracy.coerceIn(0, 100)
        val streakPct = minOf(100, n.streak * 100 / 7)
        val studiedPct = minOf(100, n.studied)
        // the ring: the average of the four lines beside it (each the student's own number), like the website
        val overall = (goalPct + acc + streakPct + studiedPct) / 4
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(108.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().padding(5.dp)) {
                    val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(Color(0xFFDFF5EC), 0f, 360f, false, style = stroke)
                    if (overall > 0) drawArc(Color(0xFF14B88A), -90f, 360f * overall / 100f, false, style = stroke)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$overall%", color = HubNavy, fontSize = 23.sp, fontWeight = FontWeight.Black)
                    Text("Overall\nProgress", color = HubInk, fontSize = 11.sp, lineHeight = 12.sp, textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProgRow(Color(0xFF22C55E), "Today's Goal", "$goalPct%", goalPct)
                ProgRow(Color(0xFF22C55E), "Practice MCQs", "$acc%", acc)
                ProgRow(Color(0xFFEAB308), "Study Streak", "${fmt(n.streak)} ${if (n.streak == 1) "day" else "days"}", streakPct)
                ProgRow(Color(0xFF8B5CF6), "Questions Studied", fmt(n.studied), studiedPct)
            }
        }
    }
}

@Composable
private fun ProgRow(dot: Color, label: String, value: String, bar: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(17.dp).clip(CircleShape).background(dot), contentAlignment = Alignment.Center) {
            Text("✓", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(7.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = HubInk, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            Box(Modifier.padding(top = 3.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFEEF2F8))) {
                if (bar > 0) Box(Modifier.fillMaxWidth(bar.coerceIn(0, 100) / 100f).height(3.dp).background(dot))
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(value, color = HubInk, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

private class Quick(val key: String, val label: String, val icon: Int?, val bg: Color)

private val QUICK = listOf(
    Quick("subjects", "Study Material", R.drawable.hub_q_study, Color(0xFFE2F6F6)),
    Quick("tests-preps", "MCQs", R.drawable.hub_q_mcq, Color(0xFFF2EAFF)),
    Quick("assistant", "Ask SpaceBook", null, Color(0xFFE4F2FD)),
    Quick("study-plan", "Study Plan", R.drawable.hub_q_plan, Color(0xFFFEF0D5)),
    Quick("results", "Results", R.drawable.hub_q_results, Color(0xFFE9FAD9)),
).filter { Features.on(it.key) }

@Composable
private fun QuickAccess(wide: Boolean) {
    Section(R.drawable.hub_h_quick, "Quick Access", modifier = Modifier.fillMaxHeight()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            QUICK.forEach { q ->
                Column(
                    Modifier.weight(1f).height(if (wide) 118.dp else 92.dp).clip(RoundedCornerShape(14.dp)).background(q.bg).padding(horizontal = 1.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    val s = if (wide) 46.dp else 36.dp
                    if (q.icon != null) Image(painterResource(q.icon), null, modifier = Modifier.size(s))
                    else Box(Modifier.size(s * 0.85f).clip(CircleShape).background(Color(0xFF2F80FF)), contentAlignment = Alignment.Center) {
                        Icon(SbIcons.Assistant, null, tint = Color.White, modifier = Modifier.size(s * 0.5f))
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(q.label, color = HubNavy, fontSize = if (wide) 14.sp else 11.sp, lineHeight = if (wide) 16.sp else 12.sp, fontWeight = FontWeight.Medium,
                        maxLines = 2, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** What SpaceBook holds, as plain lines: no counts that could go wrong, nothing to click (the website's sb-hub.js RESOURCES). */
private val RESOURCES = listOf(
    "Solved Past Papers" to "PST · CT · SST · Lecturer", "Chapter-wise MCQs" to "with answers", "Exercise Solutions" to "every chapter",
    "SLO-based Notes" to "KPK curriculum", "Words & Meaning" to "English · Urdu · Pashto",
)

@Composable
private fun Latest() {
    Section(R.drawable.hub_h_latest, "Latest Resources") {
        RESOURCES.forEachIndexed { i, (name, note) ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(HubLine))
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.hub_pdf), null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Text(name, color = HubInk, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Spacer(Modifier.width(8.dp))
                Text(note, color = HubMute, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Footer(wide: Boolean) {
    val shape = RoundedCornerShape(16.dp)
    if (wide) {
        Image(painterResource(R.drawable.hub_footer), "Your Success is Our Mission. Study Smart… Achieve More…", contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth().clip(shape))
        return
    }
    Box(Modifier.fillMaxWidth().clip(shape).background(Brush.horizontalGradient(listOf(Color(0xFF0A1F5C), Color(0xFF123A9C), HubBlue)))) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.hub_footer_book), null, modifier = Modifier.width(84.dp))
            Image(painterResource(R.drawable.hub_footer_cup), null, modifier = Modifier.width(34.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                buildAnnotatedString { append("Your Success is "); withStyle(SpanStyle(color = HubGold)) { append("Our Mission") } },
                color = Color.White, fontSize = 19.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f),
            )
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(5.dp).background(HubGold))
    }
}

/** For AppNav: "View Details" / Results open the News Feed tab on My Stats (HomeSession is internal to this package). */
object HubLinks {
    fun openMyStats() { HomeSession.tab = TAB_STATS }
}
