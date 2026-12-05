package pk.wantuch.spacebook.ui.practice.testprep

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tx
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.Brush
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.platform.LocalContext
import pk.wantuch.spacebook.platform.ClassTests
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.ui.practice.testprep.PastPrepViewModel.Tab

/*
 * The Tests Preps practice page in the website's look (public/sb-pastprep.js, sb-pastprep.css): the test's header with the student's score
 * and Restudy, three tabs (Subject wise test, Class wise Test, Past Paper Based Test), the paper (and class) to use, then for each past question a similar
 * course MCQ beside it (side by side from 900 dp, stacked with the past question first on a phone).
 * 2026-11-20 restyle to Irfan's mockup (as on the website): title band, big tab pills, a timer with Pause, a blue Practice Question and an orange
 * Past Paper Question card with Q. n / total and ‹ ›, one pair at a time sliding left (Next) or right (Previous), Bookmarks, and a banner.
 */

internal const val PER_PAGE = 10

/** true while the hub / setup / test of one test is open: AppNav then hides the app's bottom bar (a separate workspace, 2026-11-30) */
object TestWorkspace { var on by androidx.compose.runtime.mutableStateOf(false) }
// 2026-11-24 dark navy test player (Irfan's reference, the website's sb-pastprep.css dark block): light text on navy glass,
// blue Practice side, purple/magenta Past Paper side; right / wrong stay green / red
internal val Ink: Color get() = tx(0xFFF1F5F9)
internal val MenuBg: Color get() = tc(0xFF0F1B4D)   // pop-up lists and menus: navy like the cards, never the default cream
internal val Muted: Color get() = tx(0xFF94A3B8)
internal val Line: Color get() = tx(0x4D94A3B8)
internal val Pill: Color get() = tx(0xCC0F1E50)
internal val Edge: Color get() = tx(0x7338BDF8)
internal val PageBg get() = Brush.verticalGradient(listOf(tc(0xFF071640), tc(0xFF050D26)))
internal val HeadBg: Color get() = tx(0xF2071640)
internal val Green: Color get() = tx(0xFF16A34A)
internal val Red: Color get() = tx(0xFFDC2626)
internal val Blue: Color get() = tx(0xFF2563EB)
internal val Blue2: Color get() = tx(0xFF0EA5E9)
internal val Org: Color get() = tx(0xFF9333EA)
internal val Org2: Color get() = tx(0xFFC026D3)
internal val PrepNavy: Color get() = tx(0xFFBFDBFE)
internal val ChipBlue: Color get() = tx(0xFF2563EB)

internal fun colorOf(hex: String): Color = runCatching { Color(android.graphics.Color.parseColor(hex.trim())) }.getOrDefault(tc(0xFF2563EB))

/** a deep link (domain TestLink): only one section (REAL or PRAC) of this test is shown, with [paper] chosen when it names one; Back leaves the screen */
class TestFocus(val section: String, val paper: String = "")

@Composable
fun PastPrepScreen(vm: PastPrepViewModel, track: TestTrack, tracks: List<TestTrack> = emptyList(), onSwitch: (String) -> Unit = {}, onBack: () -> Unit, onOpenBook: (subjectId: String, chapter: Int) -> Unit, wordBank: @Composable () -> Unit = {}, deepLink: TestFocus? = null) {
    val pp = colorOf(track.color)
    LaunchedEffect(track.id) { vm.open(track.id); vm.loadFreeLimit() }
    DisposableEffect(Unit) { TestWorkspace.on = true; onDispose { TestWorkspace.on = false } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.resumed() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.paused() }
    DisposableEffect(Unit) { vm.resumed(); onDispose { vm.paused() } }
    // 2026-11-30 three screens, as on the website: HUB (the ways to practise, study plan, progress) -> SETUP (test time) -> TEST.
    // A study plan reminder / Resume goes straight to the test (the clock running); the timer of a set-up test waits for Start.
    var holdResume by remember { mutableStateOf(StudyPlans.pendingCreate == track.id || StudyPlans.pendingStats == track.id) }
    var stage by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf(if (StudyPlans.pendingResume == track.id && !holdResume) 2 else 0)   // 0 hub, 1 setup, 2 test
    }
    val wsSec = WsState.section(LocalContext.current)
    var section by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(if (deepLink != null) deepLink.section else StudyPlans.pendingSection?.also { StudyPlans.pendingSection = null } ?: if (holdResume) "PLAN" else (wsSec ?: "DASH")) }   // the workspace section: DASH | REAL | PRAC | CLASS | SUBJECT | WORDS | PLAN | STATS | RESTUDY
    val appCtx = LocalContext.current
    LaunchedEffect(section, stage) { if (stage == 0 && deepLink == null) WsState.saveSection(appCtx, section) }   // a deep-linked section is not the workspace the learner left
    var side by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("real") }       // the past tab: "real" = the real past paper test, "prac" = the practice test
    var ready by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }       // test open, Start not pressed yet
    var limitSecs by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }       // 0 = no time limit
    var secs by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }            // time used
    var paused by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var sumWhy by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }         // "" | "finish" | "time": the result window
    var baseRight by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(vm.record.tests[track.id]?.right ?: 0) }
    var baseWrong by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(vm.record.tests[track.id]?.wrong ?: 0) }
    var autoFocus by remember { mutableStateOf(false) }
    var newSteps by remember { mutableStateOf("") }     // the path steps the last Finish completed
    var streakNow by remember { mutableIntStateOf(0) }
    var modeTitle by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }   // "Class Wise test · Class 8 · English" when a Class Wise test is one book
    var rngRaw by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }   // one subject, class to class (RangeSel.raw)
    val rng = if (rngRaw.isEmpty()) null else RangeSel.parse(rngRaw)
    val curMode = if (modeTitle.isNotEmpty()) modeTitle else modeName(vm.tab,side)
    // phones and tablets practise in their own full screen (Irfan, 2026-11-24): fixed top bar and Previous / Next, only the cards scroll
    var focus by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val snapBase = { val t = vm.record.tests[track.id]; baseRight = t?.right ?: 0; baseWrong = t?.wrong ?: 0 }
    val goHub: () -> Unit = {
        vm.closeSolve(); vm.closeRestudy(); vm.selectTab(Tab.PAST)
        focus = false; ready = false; paused = false; secs = 0; sumWhy = ""; autoFocus = false; section = deepLink?.section ?: "DASH"; stage = 0
    }
    val startDirect: (PlanSpot?) -> Unit = { spot ->   // the study plan flows: the test opens at once, clock counting up
        applySpot(vm, spot)
        side = "real"; modeTitle = ""; rngRaw = ""; ready = false; limitSecs = 0; secs = 0; paused = false; sumWhy = ""; snapBase(); stage = 2
    }
    val back: () -> Unit = {
        when {
            vm.solving != null -> vm.closeSolve()
            vm.restudyOpen -> vm.closeRestudy()
            stage == 2 -> goHub()
            stage == 1 -> stage = 0
            else -> onBack()
        }
    }
    BackHandler { back() }
    val finish: (String) -> Unit = { why ->
        if (stage == 2 && !ready && sumWhy.isEmpty()) {
            focus = false; sumWhy = why
            val sc = vm.record.tests[track.id]   // the finished test goes to Recent tests on the dashboard
            val before = pathRuns(TestSessions.all(appCtx).filter { it.test == track.id })
            TestSessions.add(appCtx, track.id, curMode, secs, maxOf(0, (sc?.right ?: 0) - baseRight), maxOf(0, (sc?.wrong ?: 0) - baseWrong))
            val after = pathRuns(TestSessions.all(appCtx).filter { it.test == track.id })
            newSteps = pk.wantuch.spacebook.domain.model.TestPath.newlyDone(before, after).joinToString(", ") { it.title }
        }
    }
    // the clock: counts up, or down to the limit (time up ends the test); not before Start, not while paused or after Finish
    LaunchedEffect(stage, ready, paused, sumWhy) {
        if (stage != 2) return@LaunchedEffect
        while (!ready && !paused && sumWhy.isEmpty()) {
            delay(1000)
            if (vm.loading || vm.failed) continue   // the clock waits while the test is loading or could not be opened
            secs++
            if (limitSecs > 0 && secs >= limitSecs) { finish("time"); break }
        }
    }
    val shown = if (limitSecs > 0) maxOf(0, limitSecs - secs) else secs
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val paper = vm.paper
    val qs = paper?.qs.orEmpty()
    val pages = (qs.size + PER_PAGE - 1) / PER_PAGE
    val page = vm.page.coerceIn(0, maxOf(0, pages - 1))

    // One question (pair) at a time, as on the website (2026-11-20 restyle): idx = its place in the paper; vm.page = its block of ten.
    var idx by remember { mutableIntStateOf(0) }
    val deckKey = "${vm.tab}-$side-${vm.cls}-${paper?.id}-${vm.ctBookId}-${vm.cw?.n}"
    LaunchedEffect(deckKey) { idx = vm.page * PER_PAGE }
    LaunchedEffect(vm.page) { if (idx / PER_PAGE != vm.page) idx = vm.page * PER_PAGE }
    val total = when (vm.tab) { Tab.PAST -> qs.size; Tab.SUBJECT -> vm.ctBook?.qs?.size ?: 0; Tab.CLASS -> vm.cw?.n ?: 0; Tab.WORDS -> 0 }
    val go: (Int) -> Unit = { to ->
        val t = to.coerceIn(0, maxOf(0, total - 1))
        if (t != idx) {
            idx = t
            if (t / PER_PAGE != vm.page) vm.selectPage(t / PER_PAGE)
            if (list.firstVisibleItemIndex > 1) scope.launch { list.animateScrollToItem(1) }
        }
    }
    val nav = DeckNav(idx.coerceIn(0, maxOf(0, total - 1)), total, go)

    // Download / Print: null = nothing asked; false = the paper; true = the paper and all alternatives (paid plan)
    var printing by remember { mutableStateOf<Boolean?>(null) }
    var dlMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // opened from a study plan reminder: go straight to the test, where the student left off, once it is loaded
    LaunchedEffect(track.id, vm.testId, vm.loading, StudyPlans.pendingResume) {
        if (StudyPlans.pendingResume == track.id && vm.testId == track.id && !vm.loading) {
            StudyPlans.pendingResume = null
            if (holdResume) holdResume = false   // came for the Create plan / stats window: stay on the hub
            else { startDirect(StudyPlans.plan(context, track.id)?.last); runCatching { list.scrollToItem(1) } }
        }
    }
    LaunchedEffect(sumWhy) { if (sumWhy.isNotEmpty()) streakNow = runCatching { vm.streakNow() }.getOrDefault(0) }
    DlBlockedDialog()
    if (stage == 2 && sumWhy.isNotEmpty()) ResultDialog(track, curMode, sumWhy, secs, (vm.record.tests[track.id]?.right ?: 0) - baseRight, (vm.record.tests[track.id]?.wrong ?: 0) - baseWrong, newSteps, streakNow,
        onKeep = { limitSecs = 0; sumWhy = ""; snapBase(); secs = 0 }, onHub = goHub)
    LaunchedEffect(printing) {
        val all = printing ?: return@LaunchedEffect
        printing = null
        if (vm.tab == Tab.CLASS) {
            val c = vm.cw ?: return@LaunchedEffect
            val paid = vm.paidPrep()
            if (paid && !all && !dlMenu) { dlMenu = true; return@LaunchedEffect }
            dlMenu = false
            saveHtmlPaper(context, "SpaceBook Class ${vm.cls} ${track.title}", ClassTests.cwPrintableHtml(vm.cls, track.title, vm.cwDownloadItems(all, paid), paid))
            return@LaunchedEffect
        }
        val book = vm.ctBook ?: return@LaunchedEffect
        val paid = vm.paidPrep()
        if (paid && !all && !dlMenu) { dlMenu = true; return@LaunchedEffect }   // the paid plan chooses: the paper, or with all alternatives
        dlMenu = false
        val ids = ClassTests.downloadIds(book, all, paid)
        saveHtmlPaper(context, "SpaceBook Class ${book.cls} ${book.name}", ClassTests.printableHtml(book, ids, paid))
    }
    if (dlMenu && vm.tab == Tab.CLASS) vm.cw?.let { c ->
        AlertDialog(
            onDismissRequest = { dlMenu = false },
            title = { Text("Download Class ${vm.cls} · ${track.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallButton("The paper · ${c.n} MCQs", pp) { printing = false }
                    val all = ClassTests.cwAllCount(c)
                    if (all > c.n) SmallButton("Paper + all changes · $all MCQs", pp) { printing = true }
                }
            },
            confirmButton = { SmallButton("Cancel", pp) { dlMenu = false } },
        )
    }
    if (dlMenu && vm.tab == Tab.SUBJECT) vm.ctBook?.let { b ->
        AlertDialog(
            onDismissRequest = { dlMenu = false },
            title = { Text("Download ${b.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallButton("The paper · ${b.qs.size} MCQs", pp) { printing = false }
                    SmallButton("Paper + all alternatives · ${ClassTests.allIds(b).size} MCQs", pp) { printing = true }
                }
            },
            confirmButton = { SmallButton("Cancel", pp) { dlMenu = false } },
        )
    }

    vm.solving?.let { HowToSolveDialog(vm, it) }   // "How to solve" (HowToSolveUi.kt)
    // Word Bank (2026-11-22): the header and tabs stay; under them the website's Word Bank page fills the screen (the same posts, marks and
    // "Check my words" as on the web; the marks follow a signed-in student to every device through the page's own sync)
    // 2026-11-22 "simple and smart": the head (back, subject circles, one line of actions, tabs) slides up after ~10px of scrolling down
    // and comes back after ~10px up; it floats over the top of the page, which keeps its height as top padding
    val density = LocalDensity.current
    var headPx by remember { mutableIntStateOf(0) }
    var headShown by remember { mutableStateOf(true) }
    val headOffset by animateIntAsState(if (headShown) 0 else -headPx, tween(250), label = "head")
    val headDp = with(density) { headPx.toDp() }
    val tenPx = with(density) { 10.dp.toPx() }
    if (stage == 0 && !vm.restudyOpen && deepLink != null) {
        FocusShell(track, modeName(Tab.PAST, if (deepLink.section == "PRAC") "prac" else "real"), back) {
            DlFloat()
            AccessStrip(vm)
            SetupPane(vm, track, pp, section, startPaper = deepLink.paper) { mins, paperIdx, _, _, title, rngR ->
                if (vm.prepBlocked()) return@SetupPane
                modeTitle = title; rngRaw = rngR
                side = if (section == "PRAC") "prac" else "real"
                vm.selectTab(Tab.PAST)
                vm.selectPaper(paperIdx)
                limitSecs = mins * 60; secs = 0; paused = false; sumWhy = ""; ready = true; snapBase(); stage = 2
            }
        }
        return
    }
    if (stage == 0 && !vm.restudyOpen) {
        WorkspaceShell(tracks, track, section, { section = it }, onSwitch, back) {
            if (section != "DOWNLOADS") DlFloat()
            if (section != "DOWNLOADS") AccessStrip(vm)
            when (section) {
                "DASH" -> DashboardPane(vm, track, pp, onOpen = { section = it }, onPlan = startDirect)
                "PLAN" -> PlanSection(vm, track, pp, startDirect)
                "STATS" -> StatsSection(vm, track, pp, startDirect)
                "RESTUDY" -> RestudySection(vm, track, pp)
                "DOWNLOADS" -> DownloadsSection(vm, track, pp)
                else -> SetupPane(vm, track, pp, section) { mins, paperIdx, cl, bookId, title, rngR ->
                    if (vm.prepBlocked()) return@SetupPane   // no free question left and no Test Module: say so now, not at the first answer
                    modeTitle = title; rngRaw = rngR
                    val tb = if (bookId != null) Tab.SUBJECT else optTab(section)
                    if (tb == Tab.PAST) side = if (section == "PRAC") "prac" else "real"
                    vm.selectTab(tb)
                    if ((tb == Tab.CLASS || tb == Tab.SUBJECT) && cl > 0) vm.selectClass(cl)
                    if (bookId != null) vm.selectBook(bookId)
                    if (tb == Tab.PAST) vm.selectPaper(paperIdx)
                    limitSecs = mins * 60; secs = 0; paused = false; sumWhy = ""; ready = true; snapBase(); stage = 2
                }
            }
        }
        return
    }
    val subtitle = curMode + if (limitSecs > 0) " · ${limitSecs / 60} min" else ""
    if (vm.tab == Tab.WORDS && !vm.restudyOpen) {
        Box(Modifier.fillMaxSize().background(PageBg)) {
            Box(Modifier.fillMaxSize().padding(top = with(density) { headPx.toDp() })) { wordBank() }
            Column(Modifier.fillMaxWidth().onSizeChanged { headPx = it.height }.background(HeadBg)) {
                TestBar(track, vm, pp, subtitle, rng, hms(shown), paused, stage == 2, !ready && sumWhy.isEmpty(), back, { paused = !paused }, { finish("finish") }, { printing = false })
            }
            if (ready) ReadyOverlay(Modifier.padding(top = with(density) { headPx.toDp() }), curMode, limitSecs) { ready = false; snapBase() }
        }
        return
    }
    val hideOnScroll = remember(tenPx) {
        object : NestedScrollConnection {
            var acc = 0f
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = -available.y   // > 0: the page moves up (finger slides up)
                if ((dy > 0) != (acc > 0)) acc = 0f
                acc += dy
                if (acc > tenPx) headShown = false else if (acc < -tenPx) headShown = true
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(list) {
        snapshotFlow { list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset < tenPx * 3 }.collect { if (it) headShown = true }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(PageBg)) {
        val wide = maxWidth >= 900.dp
        LazyColumn(
            Modifier.fillMaxSize().nestedScroll(hideOnScroll),
            state = list,
            contentPadding = PaddingValues(top = headDp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "top") { Spacer(Modifier.height(0.dp)) }   // the head is the floating Column below; item 0 stays so "scroll to 1" still means the content
            if (vm.restudyOpen) {
                item(key = "re-head") {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val k = vm.restudyList.size
                        Text(
                            if (vm.savedMode) "🔖 Saved: $k bookmarked question${if (k == 1) "" else "s"}" else "🔁 Restudy: $k question${if (k == 1) "" else "s"} you got wrong",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            color = Ink,
                            modifier = Modifier.weight(1f)
                        )
                        SmallButton("← Back to the paper", pp) { vm.closeRestudy() }
                    }
                }
                if (vm.restudyList.isEmpty()) item(key = "re-none") {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                        Empty(if (vm.savedMode) "No bookmarks yet. Press Bookmark under a practice question to keep it here." else "Nothing to restudy. Well done!")
                    }
                }
                itemsIndexed(vm.restudyList, key = { i, x -> "re-$i-" + x.key }) { i, x ->
                    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                        RestudyCard(vm, x, vm.restudyDone[i], pp, { vm.reanswer(i, it) }, { x.s?.let { s -> onOpenBook(s, maxOf(0, x.u ?: 0)) } })
                    }
                }
            } else {
                // every tab has the time and Pause in its controls row (PaperBar, CtBar, CwBar); this row only while paused
                if (paused) item(key = "paused") {
                    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Paused", fontWeight = FontWeight.ExtraBold, color = PrepNavy, fontSize = 16.sp)
                        FilledButton("Resume", Blue, Blue2, Icons.Filled.PlayArrow, trailing = false) { paused = false }
                    }
                } else if (vm.tab == Tab.SUBJECT) {
                    classWise(vm, pp, scope, list, nav, onOpenBook, shown, { paused = !paused }, wide, { focus = true }, rng) { all -> printing = all }
                } else if (vm.tab == Tab.CLASS) {
                    wholeClass(vm, track, pp, scope, list, nav, onOpenBook, shown, { paused = !paused }, wide, { focus = true }) { all -> printing = all }
                } else {
                    when {
                        vm.loading -> item(key = "wait") {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = pp)
                            }
                        }
                        vm.papers.isEmpty() -> item(key = "none") {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                                Empty("Past papers for ${track.title} are being added.\nPapers from 2013 onward appear here as soon as they are ready. Meanwhile, try PST, CT, DM, PET, TT, AT or SST.")
                            }
                        }
                        vm.failed || paper == null -> item(key = "fail") {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                            ) {
                                Empty("This paper could not be opened. A paper downloads the first time you open it (then it works offline): check your internet and try again.")
                                SmallButton("Try again", pp) { vm.retry() }
                            }
                        }
                        else -> {
                            item(key = "dl-past-$side") { PaperDownloadRow(vm, track, paper, wide, side) }   // "Download Paper" over both sides (PaperDownload.kt)
                            if (!wide) item(key = "go-past") { StartPractice(modeName(Tab.PAST, side) + " · ${track.title}", nav) { focus = true } }
                            if (wide) item(key = "deck-past") {
                                Deck(nav, Modifier.padding(horizontal = 12.dp)) { i ->
                                    val q = qs.getOrNull(i) ?: return@Deck
                                    // the past card's 🔄: a question of this paper not answered yet (any other one when all are done)
                                    val other: () -> Unit = {
                                        val open = qs.indices.filter { it != i && !vm.done.containsKey("p:${paper.id}:${qs[it].n}") }
                                        val from = open.ifEmpty { qs.indices.filter { it != i } }
                                        if (from.isNotEmpty()) go(from.random())
                                    }
                                    // two separate tests (2026-11-30): the real past paper alone, or its practice MCQs alone
                                    if (side == "prac") CourseCard(vm, q, pp, nav, i, onOpenBook) else PastCard(vm, q, nav, i, other, onOpenBook)
                                }
                            }
                            if (wide) item(key = "nav-past") { NavRow(nav) }
                            if (wide && pages > 1) item(key = "pager") {
                                Pager(pages, page, qs.size, Blue) { i -> vm.selectPage(i); idx = i * PER_PAGE }
                            }
                            paper.source?.takeIf { it.isNotBlank() }?.let { src ->
                                item(key = "src") {
                                    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                                        val uri = LocalUriHandler.current
                                        Text(
                                            "Past paper source: " + src.removePrefix("https://").removePrefix("http://").substringBefore('/'),
                                            fontSize = 12.sp,
                                            color = Muted,
                                            modifier = Modifier.clickable { runCatching { uri.openUri(src) } }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "banner") { PrepBanner(wide) }
            }
        }
        val canFocus = !wide && !paused && !vm.restudyOpen && !vm.loading && total > 0 &&
            (vm.tab == Tab.CLASS || vm.tab == Tab.SUBJECT || (vm.tab == Tab.PAST && paper != null))
        if (focus && canFocus) {
            val label = when (vm.tab) {
                Tab.PAST -> modeName(Tab.PAST, side) + " · ${track.title}"
                Tab.CLASS -> "Class Wise · Class ${vm.cls} · ${track.title}"
                else -> "Subject Wise · " + (vm.ctBook?.name ?: track.title)
            }
            FocusPractice(label, nav, hms(shown) + if (limitSecs > 0) " left" else "", onFinish = { finish("finish") }, onClose = { focus = false }) { i ->
                when (vm.tab) {
                    Tab.SUBJECT -> CtCard(vm, i + 1, nav, onOpenBook)
                    Tab.CLASS -> CwCard(vm, i + 1, nav, onOpenBook)
                    else -> {
                        val q = qs.getOrNull(i)
                        if (q != null && paper != null) {
                            val other: () -> Unit = {
                                val open = qs.indices.filter { it != i && !vm.done.containsKey("p:${paper.id}:${qs[it].n}") }
                                val from = open.ifEmpty { qs.indices.filter { it != i } }
                                if (from.isNotEmpty()) go(from.random())
                            }
                            if (side == "prac") CourseCard(vm, q, pp, nav, i, onOpenBook) else PastCard(vm, q, nav, i, other, onOpenBook)
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().onSizeChanged { headPx = it.height }.offset { IntOffset(0, headOffset) }.background(HeadBg)) {
            TestBar(track, vm, pp, subtitle, rng, hms(shown), paused, stage == 2, !ready && sumWhy.isEmpty(), back, { paused = !paused }, { finish("finish") }, { printing = false })
        }
        LaunchedEffect(autoFocus, canFocus, wide) { if (autoFocus) { if (wide) autoFocus = false else if (canFocus) { focus = true; autoFocus = false } } }
        PaperDl.prog?.let { Box(Modifier.align(Alignment.BottomCenter)) { DlFloat() } }
        if (stage == 2 && ready) ReadyOverlay(Modifier.padding(top = headDp), curMode, limitSecs) { ready = false; snapBase(); autoFocus = true }
    }
}
