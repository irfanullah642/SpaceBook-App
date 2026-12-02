package pk.wantuch.spacebook.ui.home

import pk.wantuch.spacebook.ui.theme.ti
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
import androidx.compose.foundation.layout.offset
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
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
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.todayNumber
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
import pk.wantuch.spacebook.domain.model.PastPaperRef
import pk.wantuch.spacebook.platform.PastPapers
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
    /** the "Earn with SpaceBook" card (a signed-in person only): the affiliate program */
    val openAffiliate: (() -> Unit)? = null,
    /** a book saved for offline reading (the "My Offline Books" grid): opens that book by its subject id */
    val openSubject: (String) -> Unit = {},
    /** the Learn tab: the learning path of the learner's class (SpaceBook 2.0) */
    val openLearn: () -> Unit = {},
    /** the streak screen (SpaceBook 2.0) */
    val openStreak: () -> Unit = {},
    /** the plans screen (Google Play) */
    val openPlans: () -> Unit = {},
)

private val HubNavy: Color get() = ti(0xFF0B2056)
private val HubBlue = Color(0xFF1554E0)
private val HubInk: Color get() = ti(0xFF1C2A44)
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
    // a student who has bought classes sees them first ("Continue studying"), not only Test Preparation
    val state by app.state.collectAsStateWithLifecycle()
    val entitlements by app.entitlements.collectAsStateWithLifecycle()
    val catalog by app.catalog.collectAsStateWithLifecycle()
    val mine = remember(state.user, entitlements, catalog) {
        if (state.user == null) emptyList() else {
            val names = catalog?.classes.orEmpty().associate { it.id to it.name }
            entitlements.subscriptions.filter { it.status == "active" }.flatMap { it.ent?.classes.orEmpty() }.distinct().mapNotNull { names[it] }
        }
    }
    // SpaceBook 2.0: the learner's level, streak, goal and quests, and the one next step (PlayHome.kt)
    val play by vm.playState.collectAsStateWithLifecycle()
    var goalOpen by remember { mutableStateOf(false) }
    var chestXp by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    if (goalOpen) GoalDialog(play.dailyGoal, onPick = { vm.setGoal(it); goalOpen = false }, onDismiss = { goalOpen = false })
    chestXp?.let { xp -> ChestDialog(xp) { chestXp = null } }
    val className = remember(state.classId, catalog) { catalog?.cls(state.classId)?.name.orEmpty() }
    val playSection: @Composable () -> Unit = {
        PlayHomeSection(
            play, todayNumber(), state.user?.name.orEmpty(), state.coins, continueSub = if (className.isNotEmpty()) "Your next lesson · $className" else "Choose your class and start",
            onContinue = actions.openLearn, onChest = { scope.launch { chestXp = vm.openChest() } }, onGoal = { goalOpen = true }, onStreak = actions.openStreak,
            wordsToday = prep?.words?.today ?: 0, onWords = { actions.openSection("word-bank") },
        )
    }
    val readiness by vm.readiness.collectAsStateWithLifecycle()
    val readinessNow = readiness
    val readinessSection: (@Composable () -> Unit)? = if (readinessNow == null) null else {
        val section: @Composable () -> Unit = { ReadinessCard(readinessNow, paid = entitlements.access.prep, onPractise = actions.openTestPrep, onUnlock = actions.openPlans) }
        section
    }
    var showOffline by remember { mutableStateOf(false) }
    if (showOffline) pk.wantuch.spacebook.ui.offline.OfflineBooksDialog(onOpen = { actions.openSubject(it.id) }, onClose = { showOffline = false })
    HubContent(numbers, papers, actions, mine, showEarn = state.user != null, offlineSection = {
        pk.wantuch.spacebook.ui.offline.HomeOfflineBooks(onOpen = { actions.openSubject(it.id) }, onSeeAll = { showOffline = true })
    }, playSection = playSection, readinessSection = readinessSection)
}

/**
 * Everything the hub draws, with no view model (the screenshot test draws it too). Irfan's design (2026-11-22), its pictures cropped into
 * res/drawable/hub_*.webp (the same files as the website's images/hub/): on a tablet the banner, the two cards and the footer are the design's
 * own artwork; on a phone the same photos with live text, so the words stay readable.
 */
@Composable
internal fun HubContent(numbers: MyNumbers?, papers: List<Pair<String, PastPaperRef>>?, actions: HubActions, myClasses: List<String> = emptyList(), showEarn: Boolean = false, offlineSection: @Composable () -> Unit = {}, playSection: (@Composable () -> Unit)? = null, readinessSection: (@Composable () -> Unit)? = null) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(ti(0xFFEEF4FD), ti(0xFFF6F9FF))))) {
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
                playSection?.invoke()
                readinessSection?.invoke()
                if (myClasses.isNotEmpty()) ContinueCard(myClasses, actions.openStudents)
                if (wide) Banner(wide)   // on a phone the banner only used up room (the owner, 2026-11-29)
                val stu: @Composable (Modifier) -> Unit = { m ->
                    BigCard(
                        m, wide, full = R.drawable.hub_card_students, fullRatio = 684f / 316f, photo = R.drawable.hub_photo_students,
                        title = "STUDENTS", icon = "🎓", sub = "Learn everything. Understand better.",
                        text = listOf("All Classes", "All Subjects", "Words & Meaning", "Sentence Translation", "Maths Step-by-Step", "Solved Exercises"),
                        button = "Explore Student Learning", bg = listOf(Color(0xFF0F3FB6), Color(0xFF1554E0), Color(0xFF2F8CFF)),
                        box = ti(0xFFEEF4FF), boxInk = HubNavy, btn = Color(0xFF0B2A7A), onClick = actions.openStudents,
                    )
                }
                val test: @Composable (Modifier) -> Unit = { m ->
                    BigCard(
                        m, wide, full = R.drawable.hub_card_test, fullRatio = 720f / 316f, photo = R.drawable.hub_photo_test,
                        title = "TEST PREPARATION", icon = "🏆", sub = "Prepare smart. Achieve more.",
                        text = listOf("PST", "CT", "SST", "Lecturer", "ETEA", "NTS", "Past Papers", "Thousands of MCQs", "Study Plan & Mock Tests"),
                        button = "Start Test Preparation", bg = listOf(Color(0xFF1C6410), Color(0xFF3F9A1D), Color(0xFF86C840)),
                        box = ti(0xFFEDF9E2), boxInk = ti(0xFF163D0C), btn = Color(0xFF145A0A), onClick = actions.openTestPrep,
                    )
                }
                // Test Preparation first, Students second (Irfan, 2026-11-22)
                if (twoCards) Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    test(Modifier.weight(720f)); stu(Modifier.weight(684f))
                } else { test(Modifier.fillMaxWidth()); stu(Modifier.fillMaxWidth()) }
                if (showEarn) actions.openAffiliate?.let { EarnCard(it) }
                if (playSection == null) Progress(numbers, wide)   // the new section above shows the learner's progress, from the one progress engine
                offlineSection()
                Stories(wide)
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
    SideItem("tests-preps", "Tests Preps", SbIcons.TestsPreps),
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
    Box(Modifier.fillMaxWidth().clip(shape).background(Brush.horizontalGradient(listOf(ti(0xFFF2F7FF), ti(0xFFDCEAFF))))) {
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
    // a phone (2026-11-29, the owner): the photo beside the text, so Test Preparation, Students and Earn fit one screen without scrolling
    Row(modifier.clip(shape).background(Brush.linearGradient(bg)).clickable(role = Role.Button, onClick = onClick).height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
        Box(Modifier.weight(0.37f).fillMaxHeight().heightIn(min = 144.dp)) {
            Image(painterResource(photo), null, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize())
            Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(46.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, bg[1]))))
        }
        Column(
            Modifier.weight(0.63f).padding(start = 2.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(icon, fontSize = 19.sp)
                Spacer(Modifier.width(6.dp))
                Text(title, color = Color.White, fontSize = if (title.length > 10) 18.sp else 19.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
            Text(sub, color = HubGold, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text.joinToString(" • "),
                color = boxInk, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().background(box.copy(alpha = 0.95f), RoundedCornerShape(10.dp)).padding(horizontal = 9.dp, vertical = 6.dp),
            )
            Surface(shape = RoundedCornerShape(40.dp), color = btn, border = BorderStroke(2.dp, Color.White.copy(alpha = 0.35f)), shadowElevation = 3.dp,
                modifier = Modifier.clip(RoundedCornerShape(40.dp)).clickable(onClick = onClick)) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(button, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                    Spacer(Modifier.width(6.dp))
                    Icon(SbIcons.Forward, null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun Section(icon: Int, title: String, more: String? = null, onMore: () -> Unit = {}, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = ti(0xFFFFFFFF), border = BorderStroke(1.dp, HubLine), shadowElevation = 1.dp, modifier = modifier.fillMaxWidth()) {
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
private fun Progress(n: MyNumbers?, wide: Boolean) {
    Section(R.drawable.hub_h_progress, "Your Progress") {
        if (n == null) { Text("Loading your progress…", color = HubMute, fontSize = 13.5.sp); return@Section }
        val goalPct = n.goalPct
        val acc = n.accuracy.coerceIn(0, 100)
        val streakPct = minOf(100, n.streak * 100 / 7)
        val studiedPct = minOf(100, n.studied)
        // the ring: the average of the four measures (each the student's own number), like the website
        val overall = (goalPct + acc + streakPct + studiedPct) / 4
        val note = when {
            goalPct >= 100 -> "Today's goal is done. Well done, keep it going."
            n.todayQuestions > 0 -> "${fmt(maxOf(0, n.goal - n.todayQuestions))} more questions to reach today's goal."
            else -> "Answer ${fmt(n.goal)} questions today to reach your daily goal."
        }
        val tiles: @Composable () -> Unit = {
            val a = listOf(
                Metric(Color(0xFF10B981), "🎯", "TODAY'S GOAL", "$goalPct%", "${fmt(n.todayQuestions)} of ${fmt(n.goal)} questions", goalPct),
                Metric(Color(0xFF3B82F6), "✔", "PRACTICE MCQS", "$acc%", "answered right", acc),
                Metric(Color(0xFFF59E0B), "🔥", "STUDY STREAK", "${fmt(n.streak)} ${if (n.streak == 1) "day" else "days"}", "goal: 7 days", streakPct),
                Metric(Color(0xFF8B5CF6), "📚", "STUDIED", "${fmt(n.studied)} questions", "goal: 100", studiedPct),
            )
            if (wide) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { a.forEach { MetricTile(it, Modifier.weight(1f)) } }
            else Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                a.chunked(2).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { r.forEach { MetricTile(it, Modifier.weight(1f)) } } }
            }
        }
        val ring: @Composable () -> Unit = {
            Box(Modifier.size(if (wide) 124.dp else 108.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().padding(5.dp)) {
                    val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(Color(0xFFE3EBF8), 0f, 360f, false, style = stroke)
                    if (overall > 0) drawArc(Color(0xFF14B88A), -90f, 360f * overall / 100f, false, style = stroke)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$overall%", color = HubNavy, fontSize = if (wide) 28.sp else 25.sp, fontWeight = FontWeight.Black)
                    Text("OVERALL", color = HubMute, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                }
            }
        }
        if (wide) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            ring()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(note, color = HubInk, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                tiles()
            }
        } else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ring()
            Text(note, color = HubInk, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            tiles()
        }
    }
}

private class Metric(val color: Color, val icon: String, val label: String, val value: String, val caption: String, val pct: Int)

/** One measure of Your Progress: icon, label, number, what it means, a bar (the website's .sbhub-m tile). */
@Composable
private fun MetricTile(m: Metric, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.clip(shape).background(m.color.copy(alpha = 0.08f)).border(1.dp, m.color.copy(alpha = 0.24f), shape).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(m.color), contentAlignment = Alignment.Center) {
                Text(m.icon, fontSize = 16.sp, color = Color.White)
            }
            Column(Modifier.weight(1f)) {
                Text(m.label, color = HubMute, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(m.value, color = HubNavy, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Text(m.caption, color = HubMute, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(m.color.copy(alpha = 0.16f))) {
            if (m.pct > 0) Box(Modifier.fillMaxWidth(m.pct.coerceIn(0, 100) / 100f).height(6.dp).background(m.color))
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

/** "Continue studying": the classes the student's plan opens, one tap to the library where they are listed first. */
@Composable
private fun ContinueCard(classes: List<String>, onOpen: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(HubNavy, HubBlue)))
            .clickable(role = Role.Button, onClickLabel = "Continue studying", onClick = onOpen).padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text("📚 Continue studying", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Text(classes.joinToString("  ·  "), color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
        Row(Modifier.padding(top = 10.dp).heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF22C55E)).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Open my classes  →", color = Color(0xFF04210F), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/** "Earn with SpaceBook" (the affiliate program): the same card as the website's Home (public/sb-nudges.js earnCard). */
@Composable
private fun EarnCard(onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF062E5F), Color(0xFF0B5A63), Color(0xFF0F8F5F))))
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            .clickable(role = Role.Button, onClickLabel = "Earn with SpaceBook, the affiliate program", onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFFDE68A), Color(0xFFF59E0B)))), contentAlignment = Alignment.Center) {
            Text("💰", fontSize = 23.sp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Earn with SpaceBook", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text("Get paid for every sale you bring", color = Color.White.copy(alpha = 0.92f), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Easypaisa · JazzCash", "Free to join").forEach { chip ->
                    Text(chip, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                        modifier = Modifier.background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp)).border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
        }
        Surface(shape = RoundedCornerShape(40.dp), color = Color(0xFFFBBF24), shadowElevation = 3.dp) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Join", color = Color(0xFF4A3200), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                Spacer(Modifier.width(2.dp))
                Icon(SbIcons.Forward, null, tint = Color(0xFF4A3200), modifier = Modifier.size(16.dp))
            }
        }
    }
}

// ── Success stories (the owner, 2026-11-29) ─────────────────────────────────
// SAMPLE STORIES: SpaceBook has no real ones yet, so these are written examples and each slide says "Sample story" while demo = true. To use real ones, replace the entries
// (name, place, words the person agreed to) and set demo = false. The same list is on the website (public/sb-hub.js STORIES): change both. Nothing here is a real person.
private class Story(val kind: Int, val demo: Boolean, val name: String, val role: String, val place: String, val badge: String, val quote: String)

private val STORIES = listOf(
    Story(0, true, "Hira Gul", "Class 10 student", "Peshawar", "Maths made clear", "The \"How to solve\" steps made maths feel easy. I revise a few MCQs every night on my phone before sleeping."),
    Story(0, true, "Muhammad Usman", "Class 9 ka student", "Mardan", "Exercise solutions", "Main exercise aur uska jawab saath saath khol leta hoon. Term exams se aik hafta pehle meri revision mukammal ho gayi."),
    Story(0, true, "عریبہ خان", "فرسٹ ایئر کی طالبہ", "ایبٹ آباد", "اسٹڈی پلان", "اسٹڈی پلان روز بتاتا ہے کہ آج کیا پڑھنا ہے، اس لیے ٹیسٹ سے پہلے کی گھبراہٹ ختم ہو گئی۔ مجھے معلوم رہتا ہے کہ میں کہاں تک پہنچی ہوں۔"),
    Story(0, true, "ګل زمان", "د لسم ټولګي زده کوونکی", "بنو", "د حل ګامونه", "د «څنګه حل کړو» ګامونو ریاضي راته اسانه کړه. هره شپه د ویده کېدو مخکې په موبایل څو MCQ تکرار کوم."),
    Story(0, true, "Shah Zeb", "da dolasmo tolgi zda kawonkay", "Charsadda", "Study Plan", "Study Plan raata wayi chi sabaa tsa lwastal ghwaari, kho za da test na mkhke pareshana nashwam. Za pohegam chi za pa kum ja yam."),
    Story(1, true, "Sana Bibi", "PST test aspirant", "Swat", "Past papers", "Solving past papers and the mock tests showed me my weak topics. I knew exactly what to practise next."),
    Story(1, true, "Ihsanullah", "CT test ki tayyari", "Kohat", "Daily MCQs", "School ke baad roz pachaas MCQs jawab ke saath karta hoon. Progress ring mujhe har roz himmat deti hai."),
    Story(1, true, "روبینہ نور", "ایس ایس ٹی ٹیسٹ کی تیاری", "ڈیرہ اسماعیل خان", "ورڈ بینک", "ورڈ بینک میں انگریزی الفاظ کے اردو معنی اور جملہ مل جاتا ہے۔ ٹیسٹ اور میری اپنی کلاس، دونوں کے لیے بہت فائدہ مند ہے۔"),
    Story(1, true, "فضل رحیم", "د پي ایس ټي ازموینې تیاری", "لکي مروت", "پخوانی پېپرونه", "د پخوانیو پېپرونو او مشقي ازموینو زما کمزورۍ راته وښودلې. اوس پوهېږم چې بل ځل کوم مضمون ډېر تمرین کړم."),
    Story(2, true, "Zeeshan Ahmad", "SpaceBook affiliate", "Peshawar", "Easypaisa payout", "I shared my link in my class WhatsApp group. When people bought a plan I could see it in my dashboard, and I received my first payout."),
    Story(2, true, "Madiha Shah", "SpaceBook affiliate", "Mansehra", "Plan pictures", "Ready-made plan pictures se sharing bohat aasan ho gayi. Dashboard mein har click aur sign-up imaandari se nazar aata hai."),
    Story(2, true, "نور محمد", "د سپیس بوک ملګری", "پېښور", "لومړی تادیه", "ما خپل لینک د ټولګي په واټساپ ګروپ کې ولېږه. کله چې خلکو پلان واخیست، په ډشبورډ کې مې ولیده او لومړی تادیه مې ترلاسه کړه."),
    Story(2, true, "Bakht Zada", "SpaceBook affiliate", "Mardan", "Dashboard", "Ma khpal link da class pa WhatsApp group ke warkar. Che khalko plan akhista, ma pa dashboard ke wolidal ao awal adaigi mi wakhista."),
)

/** kind -> label, icon, gradient (student blue, test preparation green, affiliate amber): the same colours as the website. */
private val STORY_KIND = listOf(
    Triple("Student", "🎓", listOf(Color(0xFF1D4ED8), Color(0xFF38BDF8))),
    Triple("Test preparation", "🏆", listOf(Color(0xFF166534), Color(0xFF4D9A1D))),
    Triple("Affiliate", "🤝", listOf(Color(0xFF92400E), Color(0xFFD97706))),
)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun Stories(wide: Boolean) {
    if (STORIES.none { !it.demo }) return   // written examples are not shown in the app (Google Play: no made-up testimonials); real ones appear when they exist
    val pager = androidx.compose.foundation.pager.rememberPagerState { STORIES.size }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // moves on by itself every few seconds, and waits while a finger is on it
    LaunchedEffect(pager) {
        while (true) {
            kotlinx.coroutines.delay(5500)
            if (!pager.isScrollInProgress) pager.animateScrollToPage((pager.currentPage + 1) % STORIES.size)
        }
    }
    Surface(shape = RoundedCornerShape(16.dp), color = ti(0xFFFFFFFF), border = BorderStroke(1.dp, HubLine), shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = if (wide) 18.dp else 12.dp, vertical = 13.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(Brush.linearGradient(listOf(Color(0xFFFDE68A), Color(0xFFF59E0B)))), contentAlignment = Alignment.Center) { Text("🌟", fontSize = 15.sp) }
                Spacer(Modifier.width(8.dp))
                Text("Success Stories", color = HubNavy, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            androidx.compose.foundation.pager.HorizontalPager(pager, Modifier.fillMaxWidth(), pageSpacing = 10.dp) { i -> StoryCard(STORIES[i], i, STORIES.size, wide) }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                repeat(STORIES.size) { k ->
                    val on = pager.currentPage == k
                    Box(
                        Modifier.padding(horizontal = 3.5.dp).height(9.dp).width(if (on) 26.dp else 9.dp).clip(RoundedCornerShape(9.dp))
                            .background(if (on) HubBlue else Color(0xFFCDD8EA))
                            .clickable(onClickLabel = "Story ${k + 1}") { scope.launch { pager.animateScrollToPage(k) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun StoryCard(t: Story, index: Int, total: Int, wide: Boolean) {
    val (label, icon, colors) = STORY_KIND[t.kind]
    val shape = RoundedCornerShape(18.dp)
    val initials = t.name.split(" ").filter { it.isNotBlank() }.let { p -> (p.first().take(1) + if (p.size > 1) p.last().take(1) else "").uppercase() }
    Box(
        Modifier.fillMaxWidth().heightIn(min = if (wide) 230.dp else 250.dp).clip(shape).background(Brush.linearGradient(colors))
            .semantics { contentDescription = "Story ${index + 1} of $total: ${t.name}, ${t.role}. ${t.quote}" },
    ) {
        Box(Modifier.align(Alignment.BottomEnd).offset(x = 40.dp, y = 60.dp).size(190.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)))
        Text("“", color = Color.White.copy(alpha = 0.17f), fontSize = 110.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Serif, modifier = Modifier.padding(start = 12.dp, top = 22.dp))
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("$icon $label", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(20.dp)).border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 5.dp))
                Spacer(Modifier.weight(1f))
                if (t.demo) Text("Sample story", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.22f), RoundedCornerShape(20.dp)).padding(horizontal = 9.dp, vertical = 3.dp))
            }
            Text(t.quote, color = Color.White, fontSize = if (wide) 17.sp else 15.sp, lineHeight = if (wide) 26.sp else 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().heightIn(min = if (wide) 96.dp else 110.dp))
            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White).border(3.dp, Color.White.copy(alpha = 0.4f), CircleShape), contentAlignment = Alignment.Center) {
                    Text(initials, color = colors[0], fontSize = 15.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(t.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${t.role} · ${t.place}", color = Color.White.copy(alpha = 0.92f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(6.dp))
                Text(t.badge, color = colors[0], fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                    modifier = Modifier.background(Color.White, RoundedCornerShape(20.dp)).padding(horizontal = 11.dp, vertical = 5.dp))
            }
        }
    }
}
