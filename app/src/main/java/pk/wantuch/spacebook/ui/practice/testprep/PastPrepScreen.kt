package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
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
import pk.wantuch.spacebook.ui.components.SbIcons
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import kotlinx.coroutines.delay
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import pk.wantuch.spacebook.data.prep.ClassTests
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.data.prep.CourseMcq
import pk.wantuch.spacebook.data.prep.PastPapers
import pk.wantuch.spacebook.data.prep.PrepText
import pk.wantuch.spacebook.data.prep.PastQuestion
import pk.wantuch.spacebook.data.prep.RestudyItem
import pk.wantuch.spacebook.data.prep.HowToSolve
import pk.wantuch.spacebook.data.prep.SolveItem
import pk.wantuch.spacebook.ui.practice.testprep.PastPrepViewModel.Tab

/*
 * The Tests Preps practice page in the website's look (public/sb-pastprep.js, sb-pastprep.css): the test's header with the student's score
 * and Restudy, three tabs (Subject wise test, Class wise Test, Past Paper Based Test), the paper (and class) to use, then for each past question a similar
 * course MCQ beside it (side by side from 900 dp, stacked with the past question first on a phone).
 * 2026-11-20 restyle to Irfan's mockup (as on the website): title band, big tab pills, a timer with Pause, a blue Practice Question and an orange
 * Past Paper Question card with Q. n / total and ‹ ›, one pair at a time sliding left (Next) or right (Previous), Bookmarks, and a banner.
 */

private const val PER_PAGE = 10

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
private val Navy: Color get() = tx(0xFFBFDBFE)
private val ChipBlue: Color get() = tx(0xFF2563EB)

internal fun colorOf(hex: String): Color = runCatching { Color(android.graphics.Color.parseColor(hex.trim())) }.getOrDefault(tc(0xFF2563EB))

@Composable
fun PastPrepScreen(vm: PastPrepViewModel, track: TestTrack, tracks: List<TestTrack> = emptyList(), onSwitch: (String) -> Unit = {}, onBack: () -> Unit, onOpenBook: (subjectId: String, chapter: Int) -> Unit, wordBank: @Composable () -> Unit = {}) {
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
    var section by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(if (holdResume) "PLAN" else (wsSec ?: "DASH")) }   // the workspace section: DASH | REAL | PRAC | CLASS | SUBJECT | WORDS | PLAN | STATS | RESTUDY
    val appCtx = LocalContext.current
    LaunchedEffect(section, stage) { if (stage == 0) WsState.saveSection(appCtx, section) }
    var side by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("real") }       // the past tab: "real" = the real past paper test, "prac" = the practice test
    var ready by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }       // test open, Start not pressed yet
    var limitSecs by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }       // 0 = no time limit
    var secs by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }            // time used
    var paused by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var sumWhy by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }         // "" | "finish" | "time": the result window
    var baseRight by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(vm.record.tests[track.id]?.right ?: 0) }
    var baseWrong by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(vm.record.tests[track.id]?.wrong ?: 0) }
    var autoFocus by remember { mutableStateOf(false) }
    var modeTitle by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }   // "Class Wise test · Class 8 · English" when a Class Wise test is one book
    var rngRaw by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }   // one subject, class to class (RangeSel.raw)
    val rng = if (rngRaw.isEmpty()) null else RangeSel.parse(rngRaw)
    val curMode = if (modeTitle.isNotEmpty()) modeTitle else modeName(vm.tab,side)
    // phones and tablets practise in their own full screen (Irfan, 2026-11-24): fixed top bar and Previous / Next, only the cards scroll
    var focus by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val snapBase = { val t = vm.record.tests[track.id]; baseRight = t?.right ?: 0; baseWrong = t?.wrong ?: 0 }
    val goHub: () -> Unit = {
        vm.closeSolve(); vm.closeRestudy(); vm.selectTab(Tab.PAST)
        focus = false; ready = false; paused = false; secs = 0; sumWhy = ""; autoFocus = false; section = "DASH"; stage = 0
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
            TestSessions.add(appCtx, track.id, curMode, secs, maxOf(0, (sc?.right ?: 0) - baseRight), maxOf(0, (sc?.wrong ?: 0) - baseWrong))
        }
    }
    // the clock: counts up, or down to the limit (time up ends the test); not before Start, not while paused or after Finish
    LaunchedEffect(stage, ready, paused, sumWhy) {
        if (stage != 2) return@LaunchedEffect
        while (!ready && !paused && sumWhy.isEmpty()) {
            delay(1000); secs++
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
    DlBlockedDialog()
    if (stage == 2 && sumWhy.isNotEmpty()) ResultDialog(track, curMode, sumWhy, secs, (vm.record.tests[track.id]?.right ?: 0) - baseRight, (vm.record.tests[track.id]?.wrong ?: 0) - baseWrong,
        onKeep = { limitSecs = 0; sumWhy = ""; snapBase(); secs = 0 }, onHub = goHub)
    LaunchedEffect(printing) {
        val all = printing ?: return@LaunchedEffect
        printing = null
        if (vm.tab == Tab.CLASS) {
            val c = vm.cw ?: return@LaunchedEffect
            val paid = vm.paidPrep()
            if (paid && !all && !dlMenu) { dlMenu = true; return@LaunchedEffect }
            dlMenu = false
            printHtml(context, "SpaceBook Class ${vm.cls} ${track.title}", ClassTests.cwPrintableHtml(vm.cls, track.title, vm.cwDownloadItems(all, paid), paid))
            return@LaunchedEffect
        }
        val book = vm.ctBook ?: return@LaunchedEffect
        val paid = vm.paidPrep()
        if (paid && !all && !dlMenu) { dlMenu = true; return@LaunchedEffect }   // the paid plan chooses: the paper, or with all alternatives
        dlMenu = false
        val ids = ClassTests.downloadIds(book, all, paid)
        printHtml(context, "SpaceBook Class ${book.cls} ${book.name}", ClassTests.printableHtml(book, ids, paid))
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
    // Save paper / Save & Download (Class Wise, Subject Wise, class to class): the paper as set, kept in Downloads
    var saveAsk by remember { mutableStateOf<Pair<SavedPaper, Boolean>?>(null) }
    val doSave: (Boolean) -> Unit = { dl ->
        val sp = PaperStore.snap(vm, track, rng)
        if (sp == null) android.widget.Toast.makeText(appCtx, "Open a paper first.", android.widget.Toast.LENGTH_SHORT).show() else saveAsk = sp to dl
    }
    saveAsk?.let { (sp, dl) ->
        SaveDialog(sp, dl, onCancel = { saveAsk = null }) { saved -> saveAsk = null; if (dl) PaperDl.runSaved(appCtx, scope, vm, track, saved) }
    }
    val subtitle = curMode + if (limitSecs > 0) " · ${limitSecs / 60} min" else ""
    if (vm.tab == Tab.WORDS && !vm.restudyOpen) {
        Box(Modifier.fillMaxSize().background(PageBg)) {
            Box(Modifier.fillMaxSize().padding(top = with(density) { headPx.toDp() })) { wordBank() }
            Column(Modifier.fillMaxWidth().onSizeChanged { headPx = it.height }.background(HeadBg)) {
                TestBar(track, vm, pp, subtitle, rng, hms(shown), paused, stage == 2, !ready && sumWhy.isEmpty(), back, { paused = !paused }, { finish("finish") }, { printing = false }, { doSave(false) }, { doSave(true) })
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
                        Text("Paused", fontWeight = FontWeight.ExtraBold, color = Navy, fontSize = 16.sp)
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
                item(key = "banner") { Banner(wide) }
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
            FocusPractice(label, nav, hms(shown) + if (limitSecs > 0) " left" else "", onFinish = { finish("finish") }, onClose = { focus = false },
                onSave = if (vm.tab == Tab.CLASS || vm.tab == Tab.SUBJECT) ({ doSave(false) }) else null) { i ->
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
            TestBar(track, vm, pp, subtitle, rng, hms(shown), paused, stage == 2, !ready && sumWhy.isEmpty(), back, { paused = !paused }, { finish("finish") }, { printing = false }, { doSave(false) }, { doSave(true) })
        }
        LaunchedEffect(autoFocus, canFocus, wide) { if (autoFocus) { if (wide) autoFocus = false else if (canFocus) { focus = true; autoFocus = false } } }
        PaperDl.prog?.let { Box(Modifier.align(Alignment.BottomCenter)) { DlFloat() } }
        if (stage == 2 && ready) ReadyOverlay(Modifier.padding(top = headDp), curMode, limitSecs) { ready = false; snapBase(); autoFocus = true }
    }
}

/** where the deck is: the question shown, how many there are, and how to move */
private class DeckNav(val idx: Int, val total: Int, val go: (Int) -> Unit) {
    fun prev() = go(idx - 1)
    fun next() = go(idx + 1)
}

/** the question (pair) shown; Next / Previous slide the cards out to one side and the next ones in from the other. A swipe moves too. */
@Composable
private fun Deck(nav: DeckNav, modifier: Modifier = Modifier, content: @Composable (Int) -> Unit) {
    val latest by rememberUpdatedState(nav)
    var drag by remember { mutableStateOf(0f) }
    AnimatedContent(
        targetState = nav.idx,
        transitionSpec = {
            val d = if (targetState > initialState) 1 else -1
            (slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { w -> d * w } + fadeIn(tween(320))) togetherWith
                (slideOutHorizontally(tween(260, easing = FastOutLinearInEasing)) { w -> -d * w } + fadeOut(tween(220))) using
                SizeTransform(clip = true)
        },
        label = "deck",
        modifier = modifier.fillMaxWidth().pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { drag = 0f },
                onDragEnd = { if (drag < -160f) latest.next() else if (drag > 160f) latest.prev(); drag = 0f },
                onDragCancel = { drag = 0f },
            ) { _, dx -> drag += dx }
        },
    ) { i -> content(i) }
}

private fun LazyListScope.deckItem(key: String, nav: DeckNav, card: @Composable (Int) -> Unit) {
    item(key = key) {
        Deck(nav, Modifier.padding(horizontal = 12.dp)) { i -> card(i) }
    }
    item(key = "$key-nav") { NavRow(nav) }
}

/** Previous / Next Question under the cards, outside them (Irfan, 2026-11-22) */
@Composable
private fun NavRow(nav: DeckNav) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilledButton("Previous", Blue, Blue2, SbIcons.Back, trailing = false, enabled = nav.idx > 0, modifier = Modifier.weight(1f)) { nav.prev() }
        FilledButton("Next Question", Blue, Blue2, Icons.AutoMirrored.Filled.ArrowForward, enabled = nav.idx < nav.total - 1, modifier = Modifier.weight(1.5f)) { nav.next() }
    }
}

@Composable
private fun Pager(pages: Int, page: Int, total: Int, pp: Color, onPage: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0 until pages) {
                val on = i == page
                Text(
                    "${i * PER_PAGE + 1}–${minOf((i + 1) * PER_PAGE, total)}",
                    fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (on) Color.White else Ink,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) Blue else Pill)
                        .border(1.dp, if (on) tc(0xFF60A5FA) else Edge, RoundedCornerShape(50)).clickable { onPage(i) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** The Subject wise test (the website's ct* functions): Class and Book pickers, Download / Print, then the book's paper one MCQ at a time */
private fun LazyListScope.classWise(
    vm: PastPrepViewModel, pp: Color, scope: CoroutineScope, list: LazyListState, nav: DeckNav,
    onOpenBook: (String, Int) -> Unit, secs: Int, onPause: () -> Unit, inline: Boolean, onFocus: () -> Unit, rng: RangeSel?, onDownload: (Boolean) -> Unit,
) {
    val b = vm.ctBook
    when {
        vm.loading -> item(key = "ct-wait") {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = pp) }
        }
        vm.ctBooks.isEmpty() -> item(key = "ct-none") {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { Empty("Class ${vm.cls} papers are being added.\nTry another class above.") }
        }
        b == null || vm.failed -> item(key = "ct-fail") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Empty("This paper could not be opened. A paper downloads the first time you open it (then it works offline): check your internet and try again.")
                SmallButton("Try again", pp) { vm.retry() }
            }
        }
        b.qs.isEmpty() -> item(key = "ct-empty") {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { Empty("${b.name} has no exam-style MCQs yet. They are being added.") }
        }
        else -> {
            val total = b.qs.size
            val pages = ClassTests.pages(total)
            val page = vm.page.coerceIn(0, pages - 1)
            item(key = "ct-head") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📚 Class ${b.cls} · ${b.name} · $total MCQs", fontSize = 10.sp, color = Muted, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (total < ClassTests.FULL) Text(
                        "This book has $total exam-style MCQs so far; more are being added to make ${ClassTests.FULL}.",
                        fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = tf(0xFF92400E),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(tc(0xFFFEF3C7))
                            .border(1.dp, tc(0xFFFDE68A), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            if (inline) deckItem("ct-deck-${b.s}", nav) { i -> CtCard(vm, i + 1, nav, onOpenBook) }
            else item(key = "ct-go") { StartPractice("Subject Wise · ${b.name}", nav, onFocus) }
            if (inline && pages > 1) item(key = "ct-pager") {
                Pager(pages, page, total, Blue) { i -> vm.selectPage(i); nav.go(i * PER_PAGE) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CtBar(vm: PastPrepViewModel, pp: Color, secs: Int, onPause: () -> Unit, rng: RangeSel?, onDownload: () -> Unit) {
    // one tidy block (Irfan, 2026-11-24): time · Download / Print · pause, then the class and book pickers side by side
    val books = vm.ctBooks
    ControlsTop(secs, onPause) { if (books.isNotEmpty()) SmallButton("⬇️ Download / Print", pp, enabled = vm.ctBook != null, onClick = onDownload) }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (rng != null) {   // one subject, class to class: only the classes of the range, the subject is fixed
            Picker("", rng.classes.map { "Class $it" }, rng.classes.indexOf(vm.cls).coerceAtLeast(0), pp, Modifier.weight(.4f), fill = true) { i ->
                val c = rng.classes[i]; vm.selectClass(c); vm.selectBook("cls$c-${rng.key}")
            }
            Text("📚 " + rng.name, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(.6f).clip(RoundedCornerShape(14.dp)).background(Pill).border(1.dp, tc(0x667DD3FC), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp))
        } else {
        Picker("", (1..12).map { "Class $it" }, vm.cls - 1, pp, Modifier.weight(.36f), fill = true) { vm.selectClass(it + 1) }
        if (books.isNotEmpty()) Picker("", books.map { "${it.name} · ${it.n} MCQs" }, books.indexOfFirst { it.s == vm.ctBookId }, pp, Modifier.weight(.64f), fill = true) { vm.selectBook(books[it].s) }
        }
    }
    Hint("One paper per book · 🔄 Change question gives up to 10 more from the same chapter")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CtCard(vm: PastPrepViewModel, n: Int, nav: DeckNav, onOpenBook: (String, Int) -> Unit) {
    val b = vm.ctBook ?: return
    val pk = vm.ctPick(n) ?: return
    val it = pk.item
    val chosen = vm.ctChosen(pk)
    QCard(false, nav, n - 1) {
        Meta("Class ${b.cls}", ChipBlue, Color.White, it.t.orEmpty(), if (pk.total > 1) "${pk.pos + 1} / ${pk.total}" else "")
        val stem = PrepText.stem(it.q)
        QText(stem, 15, true)
        UrduPill(vm, stem, it.ur, Blue)
        Options(it.o, it.a, chosen, false) { k -> vm.ctAnswer(n, k) }
        if (chosen != null) Feedback(chosen == it.a, it.o.getOrNull(it.a).orEmpty(), "Not quite. The answer is ", it.e) { vm.ctReset(n) }
        PracticeActs(vm, vm.bmCt(n), pk.total > 1, { vm.ctChange(n) }, { onOpenBook(b.s, maxOf(0, it.u)) }, nav, n - 1,
            if (HowToSolve.isMath(it.q, it.o, b.s)) SolveItem(it.q, it.o, it.a, it.e.orEmpty()) else null, bookLocked = vm.bookLocked(b.s, it.u))
    }
}

/** The Class wise Test (the website's cw* functions): one paper per class from all its books, only the MCQs that fit this test. Class N has
 *  N x 100 MCQs and each can be changed N-1 times; one at a time, with a short pager (Class 12 has up to 120 blocks of ten). */
private fun LazyListScope.wholeClass(
    vm: PastPrepViewModel, track: TestTrack, pp: Color, scope: CoroutineScope, list: LazyListState, nav: DeckNav,
    onOpenBook: (String, Int) -> Unit, secs: Int, onPause: () -> Unit, inline: Boolean, onFocus: () -> Unit, onDownload: (Boolean) -> Unit,
) {
    val c = vm.cw
    when {
        vm.loading -> item(key = "cw-wait") {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = pp) }
        }
        vm.failed -> item(key = "cw-fail") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Empty("This test could not be opened. A test downloads the first time you open it (then it works offline): check your internet and try again.")
                SmallButton("Try again", pp) { vm.retry() }
            }
        }
        c == null || c.n == 0 -> item(key = "cw-none") {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { Empty("No Class ${vm.cls} MCQs fit ${track.title} yet.\nThey are being added. Try another class above.") }
        }
        else -> {
            val total = c.n
            val pages = ClassTests.pages(total)
            val page = vm.page.coerceIn(0, pages - 1)
            val onPage: (Int) -> Unit = { i -> val p = i.coerceIn(0, pages - 1); vm.selectPage(p); nav.go(p * PER_PAGE) }
            item(key = "cw-head") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🏫 Class ${vm.cls} · all books · $total MCQs for ${track.title} · " +
                        (if (c.ch > 0) "up to ${c.ch} change${if (c.ch == 1) "" else "s"} per question" else "no changes in Class 1"),
                        fontSize = 10.sp, color = Muted, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (total < c.target) Text(
                        "Class ${vm.cls} has $total MCQs that fit ${track.title} so far, out of ${c.target}. More are being added; no unrelated questions are used to fill the gap.",
                        fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = tf(0xFF92400E),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(tc(0xFFFEF3C7))
                            .border(1.dp, tc(0xFFFDE68A), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            if (inline) deckItem("cw-deck-${vm.cls}", nav) { i -> CwCard(vm, i + 1, nav, onOpenBook) }
            else item(key = "cw-go") { StartPractice("Class Wise · Class ${vm.cls} · ${track.title}", nav, onFocus) }
            if (inline && pages > 1) item(key = "cw-pager") { Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { ShortPager(pages, page, total, Blue, onPage) } }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CwBar(vm: PastPrepViewModel, track: TestTrack, pp: Color, secs: Int, onPause: () -> Unit, onDownload: () -> Unit) {
    // one tidy block (Irfan, 2026-11-24): time · Download / Print · pause, then the class picker
    val c = vm.cw
    ControlsTop(secs, onPause) { if (c != null && c.n > 0) SmallButton("⬇️ Download / Print", pp, onClick = onDownload) }
    Picker("", (1..12).map { "Class $it · ${ClassTests.cwTarget(it)} MCQs" }, vm.cls - 1, pp, Modifier.fillMaxWidth().padding(top = 8.dp), fill = true) { vm.selectClass(it + 1) }
    val ch = ClassTests.cwChanges(vm.cls)
    Hint("All the books of Class ${vm.cls}, only MCQs that fit ${track.title} · " +
        (if (ch > 0) "🔄 each question can be changed $ch time${if (ch == 1) "" else "s"}" else "Class 1 questions cannot be changed"))
}

/** ‹ Prev · the page's questions (a list of all pages) · Next › */
@Composable
private fun ShortPager(pages: Int, page: Int, total: Int, pp: Color, onPage: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { SmallButton("‹ Prev", pp, enabled = page > 0) { onPage(page - 1) } }
        Picker("Page ${page + 1} of $pages", (0 until pages).map { "${it * PER_PAGE + 1}–${minOf((it + 1) * PER_PAGE, total)}" }, page, pp) { onPage(it) }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { SmallButton("Next ›", pp, enabled = page < pages - 1) { onPage(page + 1) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CwCard(vm: PastPrepViewModel, n: Int, nav: DeckNav, onOpenBook: (String, Int) -> Unit) {
    val pk = vm.cwPick(n) ?: return
    val it = pk.ref.item
    val chosen = vm.cwChosen(pk)
    QCard(false, nav, n - 1) {
        Meta("Class ${vm.cls}", ChipBlue, Color.White, it.t.orEmpty(), if (pk.total > 1) "${pk.pos + 1} / ${pk.total}" else "")
        val stem = PrepText.stem(it.q)
        QText(stem, 15, true)
        UrduPill(vm, stem, it.ur, Blue)
        Options(it.o, it.a, chosen, false) { k -> vm.cwAnswer(n, k) }
        if (chosen != null) Feedback(chosen == it.a, it.o.getOrNull(it.a).orEmpty(), "Not quite. The answer is ", it.e) { vm.cwReset(n) }
        if (pk.total < 2 && vm.cls == 1) Text("Class 1 questions cannot be changed.", fontSize = 11.5.sp, color = Muted)
        PracticeActs(vm, vm.bmCw(n), pk.total > 1, { vm.cwChange(n) }, { onOpenBook(pk.ref.s, maxOf(0, it.u)) }, nav, n - 1,
            if (HowToSolve.isMath(it.q, it.o, pk.ref.s)) SolveItem(it.q, it.o, it.a, it.e.orEmpty()) else null, bookLocked = vm.bookLocked(pk.ref.s, it.u))
    }
}

/** Android's print dialog for a page of HTML (Save as PDF works there); the WebView is kept until the print job has its document */
private var printView: WebView? = null
private fun printHtml(context: android.content.Context, job: String, html: String) {
    val wv = WebView(context)
    printView = wv
    wv.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String?) {
            val pm = context.getSystemService(android.content.Context.PRINT_SERVICE) as? PrintManager ?: return
            pm.print(job, view.createPrintDocumentAdapter(job), PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
        }
    }
    wv.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
}

private fun hms(s: Int) = "%02d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
private fun optTab(o: String) = when (o) { "CLASS" -> Tab.CLASS; "SUBJECT", "RANGE" -> Tab.SUBJECT; "WORDS" -> Tab.WORDS; else -> Tab.PAST }
private fun modeName(t: Tab, side: String) = if (t == Tab.PAST) (if (side == "prac") "Past paper practice" else "Real past paper test") else tabName(t)
internal fun optName(o: String) = when (o) { "REAL" -> "Real past paper test"; "PRAC" -> "Past paper practice"; "RANGE" -> "Subject, class to class"; else -> tabName(optTab(o)) }
private fun tabName(t: Tab) = when (t) { Tab.PAST -> "Past Paper test"; Tab.CLASS -> "Class Wise test"; Tab.SUBJECT -> "Subject Wise test"; Tab.WORDS -> "Word Bank" }
internal fun optIcon(o: String) = when (o) { "REAL" -> "📄"; "PRAC" -> "🧠"; "RANGE" -> "🧩"; else -> tabIcon(optTab(o)) }
private fun tabIcon(t: Tab) = when (t) { Tab.PAST -> "📄"; Tab.CLASS -> "🎓"; Tab.SUBJECT -> "📚"; Tab.WORDS -> "🔤" }
internal fun defMin(o: String) = when (o) { "REAL" -> 90; "PRAC" -> 30; "CLASS" -> 30; "SUBJECT" -> 30; "RANGE" -> 30; else -> 0 }

/** the dark "← All tests" / "← Back" pill */
@Composable
internal fun BackPill(label: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(Pill).border(1.dp, tc(0x667DD3FC), RoundedCornerShape(50)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(SbIcons.Back, label.trim(), tint = tf(0xFFE0F2FE), modifier = Modifier.size(16.dp))
        Text(label, color = tf(0xFFE0F2FE), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
    }
}

/** 2026-11-30 the test screen's header: only Back, the test's name with what is being taken, and Finish (no circles, no plan buttons, no tab row) */
/** the light / dark switch of the slim workspace header (the website's ◐) */
@Composable
internal fun ThemeBtn() {
    Box(Modifier.size(40.dp).clip(CircleShape).background(Pill).border(1.dp, tc(0x667DD3FC), CircleShape).clickable { pk.wantuch.spacebook.ui.home.HeaderLook.toggle() }, contentAlignment = Alignment.Center) {
        Text("◐", fontSize = 18.sp, color = tf(0xFFE0F2FE))
    }
}

@Composable
private fun TestHeader(t: TestTrack, onBack: () -> Unit, subtitle: String, onFinish: (() -> Unit)?, finishEnabled: Boolean) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 10.dp, vertical = 6.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        BackPill(" Back", onBack)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(t.title + " " + t.fullName, color = tf(0xFF7DD3FC), fontWeight = FontWeight.Black, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Muted, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onFinish != null) { FilledButton("Finish", Green, tc(0xFF22C55E), Icons.Filled.Check, trailing = false, enabled = finishEnabled, onClick = onFinish); Spacer(Modifier.width(6.dp)) }
        ThemeBtn()
    }
}

/** the counters row: study plan (Create / Edit plan, Start Study, Today), Paper, Right, Wrong, Accuracy, Restudy, Saved, Retake */
@Composable
internal fun StatsRow(t: TestTrack, pp: Color, vm: PastPrepViewModel, onPlanContinue: (PlanSpot?) -> Unit) {
    val score = vm.record.tests[t.id]
    val right = score?.right ?: 0; val wrong = score?.wrong ?: 0; val n = right + wrong
    val mine = vm.record.restudy.count { it.test == t.id }
    val saved = vm.bookmarks.count { it.test == t.id }
    val context = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val planV = StudyPlans.version   // redraw when the plan changes
    androidx.compose.runtime.CompositionLocalProvider(LocalRingBelow provides true) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val ct = vm.tab == Tab.SUBJECT
        val cw = vm.tab == Tab.CLASS
        @Composable fun R(value: String, label: String, pct: Int, color: Color, icon: Boolean = false, enabled: Boolean = true, onClick: (() -> Unit)? = null) {
            RingStat(value, label, pct, color, up = false, icon = icon, enabled = enabled, onClick = onClick)
        }
        fun pctOf(a: Int, b: Int) = if (b > 0) minOf(100, a * 100 / b) else 0
        val blue = tc(0xFF2563EB)
        if (ct) vm.ctBook?.let { b -> R("${vm.ctDone}/${b.qs.size}", "Answered", pctOf(vm.ctDone, b.qs.size), blue) }
        if (cw) vm.cw?.let { c -> R("${vm.cwDone}/${c.n}", "Answered", pctOf(vm.cwDone, c.n), blue) }
        if (!ct && !cw) vm.paper?.let { p -> R("${vm.paperDone}/${p.qs.size}", "Paper", pctOf(vm.paperDone, p.qs.size), blue) }
        if (!ct && !cw) R("${vm.courseDone}" + if (vm.poolN > 0) "/" + java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(vm.poolN) else "", "Course MCQs", pctOf(vm.courseDone, vm.poolN), blue)
        R("$right", "Right", 100, tc(0xFF16A34A))
        R("$wrong", "Wrong", 100, tc(0xFFDC2626))
        R("${if (n > 0) Math.round(right * 100f / n) else 0}%", "Accuracy", if (n > 0) Math.round(right * 100f / n) else 0, blue)
        R("$mine", "Restudy", 100, tc(0xFFDC2626), enabled = mine > 0) { vm.openRestudy() }
        if (saved > 0) R("$saved", "Saved", 100, tc(0xFFF59E0B)) { vm.openSaved() }
        if (ct && vm.ctDone > 0) R("↺", "Retake", 100, tc(0xFF7C3AED), icon = true) { vm.ctRetake() }
        if (cw && vm.cwDone > 0) R("↺", "Retake", 100, tc(0xFF7C3AED), icon = true) { vm.cwRetake() }
        if (!ct && !cw && vm.paperDone > 0) R("↺", "Retake", 100, tc(0xFF7C3AED), icon = true) { vm.retake() }
    }
    }
}

/** the Study plan card's row: Start Study, Today x/y, Create / Edit plan */
@Composable
internal fun PlanRow(t: TestTrack, pp: Color, vm: PastPrepViewModel, onPlanContinue: (PlanSpot?) -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalRingBelow provides true) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { StudyPlanChips(t, pp, vm.poolN, onPlanContinue) }
    }
}

/** a hub card: gradient icon tile, title, one short line, then the content */
@Composable
internal fun HubSection(icon: String, title: String, text: String, c1: Color, c2: Color, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(tc(0xA60F1E50)).border(1.dp, tc(0x4D38BDF8), shape).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(c1, c2))), contentAlignment = Alignment.Center) { Text(icon, fontSize = 22.sp) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Ink)
                Text(text, fontSize = 12.sp, color = Muted)
            }
        }
        content()
    }
}

/** the test is open but the clock waits: the questions stay hidden until Start */
@Composable
private fun ReadyOverlay(modifier: Modifier, name: String, limitSecs: Int, onStart: () -> Unit) {
    Box(
        modifier.fillMaxSize().background(PageBg)
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(24.dp)) {
            Text("Ready?", fontWeight = FontWeight.Black, fontSize = 30.sp, color = Ink)
            Text(name + if (limitSecs > 0) " · ${limitSecs / 60} minutes" else " · no time limit", fontSize = 14.sp, color = Navy, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            FilledButton("Start", Green, tc(0xFF22C55E), Icons.Filled.PlayArrow, trailing = false, modifier = Modifier.widthIn(min = 180.dp), onClick = onStart)
            Text("The timer starts when you press Start.", fontSize = 12.sp, color = Muted)
        }
    }
}

/** 2026-11-30 the result window at Finish or when time is up */
@Composable
private fun ResultDialog(t: TestTrack, mode: String, why: String, used: Int, right0: Int, wrong0: Int, onKeep: () -> Unit, onHub: () -> Unit) {
    val right = maxOf(0, right0); val wrong = maxOf(0, wrong0); val n = right + wrong
    AlertDialog(
        onDismissRequest = {},
        containerColor = tc(0xFF0B1A4A),
        title = { Text(if (why == "time") "⏰ Time is up" else "✅ Test finished", color = Ink, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${t.title} · $mode · time used ${hms(used)}", fontSize = 12.5.sp, color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    @Composable fun Cell(v: String, l: String, c: Color, m: Modifier) {
                        Column(m.clip(RoundedCornerShape(12.dp)).background(Pill).border(1.dp, Edge, RoundedCornerShape(12.dp)).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(v, fontWeight = FontWeight.Black, fontSize = 18.sp, color = c)
                            Text(l, fontSize = 10.5.sp, color = Muted, maxLines = 1)
                        }
                    }
                    Cell("$n", "Answered", Ink, Modifier.weight(1f))
                    Cell("$right", "Right", tx(0xFF4ADE80), Modifier.weight(1f))
                    Cell("$wrong", "Wrong", tx(0xFFF87171), Modifier.weight(1f))
                    Cell("${if (n > 0) Math.round(right * 100f / n) else 0}%", "Accuracy", tx(0xFF7DD3FC), Modifier.weight(1.2f))
                }
                Text("Your answers are saved in My Stats" + if (wrong > 0) "; the wrong ones are in Restudy." else ".", fontSize = 12.5.sp, color = Muted)
            }
        },
        confirmButton = { SmallButton("Back to ${t.title} options", Blue, onClick = onHub) },
        dismissButton = { SmallButton("Keep practising", Blue, onClick = onKeep) },
    )
}

@Composable
private fun StatChip(text: String, bg: Color, fg: Color, enabled: Boolean = true, onClick: (() -> Unit)? = null) {
    Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 12.sp,
        modifier = Modifier.padding(vertical = 2.dp).shadow(1.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(bg)
            .border(1.dp, Edge, RoundedCornerShape(50))
            .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 10.dp, vertical = 5.dp))
}

/** four big pills; the open one solid blue */
@Composable
private fun Tabs(tab: Tab, onTab: (Tab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp).clip(RoundedCornerShape(16.dp)).background(tc(0xB3081234))
            .border(1.dp, tc(0x3838BDF8), RoundedCornerShape(16.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(Triple(Tab.CLASS, "🎓", "Class Wise"), Triple(Tab.PAST, "📄", "Past Paper"), Triple(Tab.SUBJECT, "📚", "Subject Wise"), Triple(Tab.WORDS, "🔤", "Word Bank")).forEach { (t, @Suppress("UNUSED_VARIABLE") icon, label) ->
            val on = t == tab
            val shape = RoundedCornerShape(12.dp)
            Column(
                Modifier.weight(1f).heightIn(min = 38.dp).then(if (on) Modifier.shadow(8.dp, shape, ambientColor = Blue2, spotColor = Blue2) else Modifier).clip(shape)
                    .background(if (on) Brush.horizontalGradient(listOf(Blue, Blue2)) else Brush.verticalGradient(listOf(Pill, Pill)))
                    .border(1.dp, if (on) tc(0xFF38BDF8) else tc(0x477DD3FC), shape).clickable { onTab(t) }.padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 1, softWrap = false, color = if (on) Color.White else tx(0xFFCBD5E1), textAlign = TextAlign.Center)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaperBar(vm: PastPrepViewModel, pp: Color, secs: Int, wide: Boolean, onPause: () -> Unit) {
    if (vm.papers.isEmpty()) return
    // one line (Irfan, 2026-11-22): 🎯 time · the past paper · Pause
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        val hms = "%02d:%02d:%02d".format(secs / 3600, secs / 60 % 60, secs % 60)
        Row(
            Modifier.shadow(6.dp, RoundedCornerShape(50), ambientColor = tx(0xFFEF4444), spotColor = tx(0xFFEF4444)).clip(RoundedCornerShape(50)).background(Pill)
                .border(1.5.dp, tc(0xFFEF4444), RoundedCornerShape(50)).padding(horizontal = if (wide) 14.dp else 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Timer, null, tint = tf(0xFFF87171), modifier = Modifier.size(16.dp))
            Text(if (wide) " Time: " else " ", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Ink)
            Text(hms, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Ink, fontFamily = FontFamily.Monospace)
        }
        val labels = vm.papers.map { "${it.board} · ${PastPapers.dateText(it.date, it.year)} · ${it.n} MCQs" }
        Box(Modifier.weight(1f)) { Picker(if (wide) "📄 Past paper" else "", labels, vm.paperIdx, pp, Modifier.fillMaxWidth()) { vm.selectPaper(it) } }
        Box(
            Modifier.size(40.dp).shadow(8.dp, CircleShape, ambientColor = Blue, spotColor = Blue).clip(CircleShape).background(Brush.verticalGradient(listOf(tc(0xFF3B82F6), tc(0xFF1D4ED8)))).border(1.5.dp, tc(0xFF60A5FA), CircleShape).clickable(onClick = onPause),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Pause, "Pause", tint = tf(Color.White)) }
    }
    if (wide) Hint("Left: similar MCQs from the course (Classes 1–12) · Right: the real past paper")
}

/** time · (Download) · pause on one line, above the pickers */
@Composable
private fun ControlsTop(secs: Int, onPause: () -> Unit, middle: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        val hms = "%02d:%02d:%02d".format(secs / 3600, secs / 60 % 60, secs % 60)
        Row(
            Modifier.shadow(6.dp, RoundedCornerShape(50), ambientColor = tx(0xFFEF4444), spotColor = tx(0xFFEF4444)).clip(RoundedCornerShape(50)).background(Pill)
                .border(1.5.dp, tc(0xFFEF4444), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Timer, null, tint = tf(0xFFF87171), modifier = Modifier.size(16.dp))
            Text(" $hms", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Ink, fontFamily = FontFamily.Monospace)
        }
        Box(Modifier.weight(1f)) { middle() }
        Box(
            Modifier.size(40.dp).shadow(8.dp, CircleShape, ambientColor = Blue, spotColor = Blue).clip(CircleShape).background(Brush.verticalGradient(listOf(tc(0xFF3B82F6), tc(0xFF1D4ED8))))
                .border(1.5.dp, tc(0xFF60A5FA), CircleShape).clickable(onClick = onPause),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Pause, "Pause", tint = tf(Color.White)) }
    }
}

/** phones: the questions open in their own screen (FocusPractice) from this button */
@Composable
private fun StartPractice(label: String, nav: DeckNav, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.padding(horizontal = 12.dp).fillMaxWidth().shadow(12.dp, shape, ambientColor = Blue2, spotColor = Blue2).clip(shape)
            .background(Brush.horizontalGradient(listOf(tc(0xFF1D4ED8), tc(0xFF2563EB), tc(0xFF0EA5E9)))).border(1.5.dp, tc(0xFF38BDF8), shape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(tc(Color.White.copy(alpha = .2f))).border(1.dp, tc(Color.White.copy(alpha = .45f)), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.PlayArrow, null, tint = tf(Color.White))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text("Start practice", color = tf(Color.White), fontWeight = FontWeight.Black, fontSize = 16.sp)
            Text(label, color = tf(Color.White.copy(alpha = .9f)), fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("Q ${nav.idx + 1} / ${nav.total}", color = tf(Color.White), fontWeight = FontWeight.Black, fontSize = 13.sp,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(tc(0x4D020617)).padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

/** the practice screen: a fixed top bar (back, what is practised, Q x / y), the card(s) scrolling, Previous / Next fixed at the bottom */
@Composable
private fun FocusPractice(label: String, nav: DeckNav, clock: String, onFinish: () -> Unit, onClose: () -> Unit, onSave: (() -> Unit)? = null, card: @Composable (Int) -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        val scroll = rememberScrollState()
        LaunchedEffect(nav.idx) { scroll.scrollTo(0) }
        Column(Modifier.fillMaxSize().background(PageBg)) {
            Row(
                Modifier.fillMaxWidth().background(HeadBg).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Pill).border(1.dp, tc(0x737DD3FC), CircleShape).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                    Icon(SbIcons.Back, "Close practice", tint = Ink, modifier = Modifier.size(18.dp))
                }
                Text(label, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
                Text(clock, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, fontFamily = FontFamily.Monospace, maxLines = 1, modifier = Modifier.padding(end = 4.dp))
                if (onSave != null) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(Pill).border(1.dp, tc(0x737DD3FC), CircleShape).clickable(onClick = onSave), contentAlignment = Alignment.Center) {
                        Text("💾", fontSize = 16.sp)
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Text("Q ${nav.idx + 1} / ${nav.total}", color = tf(0xFF7DD3FC), fontWeight = FontWeight.Black, fontSize = 12.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Pill).border(1.dp, tc(0x737DD3FC), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 5.dp))
                Spacer(Modifier.width(4.dp))
                SmallButton("Finish", Green, onClick = onFinish)
            }
            Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(horizontal = 10.dp, vertical = 10.dp)) {
                Deck(nav) { i -> card(i) }
            }
            Box(Modifier.fillMaxWidth().background(HeadBg).padding(vertical = 10.dp).navigationBarsPadding()) { NavRow(nav) }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text("💡 $text", fontSize = 11.sp, color = tf(0xFFCBD5E1), maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(50)).background(Pill)
            .border(1.dp, tc(0x4DFACC15), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp))
}

/** 🎯 Time: 00:12:34 and the round Pause / Resume button */
@Composable
private fun TimerRow(secs: Int, paused: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        val hms = "%02d:%02d:%02d".format(secs / 3600, secs / 60 % 60, secs % 60)
        Row(
            Modifier.shadow(6.dp, RoundedCornerShape(50), ambientColor = tx(0xFFEF4444), spotColor = tx(0xFFEF4444)).clip(RoundedCornerShape(50)).background(Pill)
                .border(1.5.dp, tc(0xFFEF4444), RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Timer, null, tint = tf(0xFFF87171), modifier = Modifier.size(17.dp))
            Text(" Time: ", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Ink)
            Text(hms, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Ink, fontFamily = FontFamily.Monospace)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(44.dp).shadow(8.dp, CircleShape, ambientColor = Blue, spotColor = Blue).clip(CircleShape).background(if (paused) tc(0xFF16A34A) else Blue).border(1.5.dp, if (paused) tc(0xFF4ADE80) else tc(0xFF60A5FA), CircleShape).clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) { Icon(if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause, if (paused) "Resume" else "Pause", tint = tf(Color.White)) }
    }
}

/** Track Your Progress · Improve Your Score · Practice Today… Excel Tomorrow! */
@Composable
private fun Banner(wide: Boolean) {
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(shape).background(tc(0xA60F1E50)).border(1.dp, tc(0x4D38BDF8), shape)) {
        val hero: @Composable (Modifier) -> Unit = { m ->
            Row(m.background(Brush.horizontalGradient(listOf(tc(0xFF1D4ED8), tc(0xFF0B2A8A)))).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("🎯", fontSize = 34.sp)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text("Practice Today…", fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic, fontSize = 19.sp, color = tf(Color.White))
                    Text("Excel Tomorrow!", fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic, fontSize = 17.sp, color = tf(0xFFFFD84D))
                }
                Text("📚", fontSize = 34.sp)
            }
        }
        if (wide) Row(Modifier.height(IntrinsicSize.Min)) {
            BannerPart("📊", "Track Your Progress", "Know Your Strengths", Modifier.weight(1f))
            Box(Modifier.width(2.dp).fillMaxHeight().padding(vertical = 14.dp).background(tc(0x407DD3FC)))
            BannerPart("🏆", "Improve Your Score", "With Smart Practice", Modifier.weight(1f))
            hero(Modifier.weight(1.5f).fillMaxHeight())
        } else {
            Row(Modifier.height(IntrinsicSize.Min)) {
                BannerPart("📊", "Track Your Progress", "Know Your Strengths", Modifier.weight(1f))
                BannerPart("🏆", "Improve Your Score", "With Smart Practice", Modifier.weight(1f))
            }
            hero(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun BannerPart(icon: String, title: String, sub: String, modifier: Modifier) {
    Row(modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 30.sp)
        Column(Modifier.padding(start = 10.dp)) {
            Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = tf(0xFF93C5FD))
            Text(sub, fontStyle = FontStyle.Italic, fontSize = 12.5.sp, color = tf(0xFFBAE6FD))
        }
    }
}

@Composable
internal fun Picker(label: String, options: List<String>, selected: Int, pp: Color, modifier: Modifier = Modifier, fill: Boolean = false, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Column((if (fill) Modifier.fillMaxWidth() else Modifier).clip(RoundedCornerShape(14.dp)).background(Pill).border(1.dp, tc(0x667DD3FC), RoundedCornerShape(14.dp)).clickable { open = true }.padding(horizontal = if (label.isEmpty()) 10.dp else 14.dp, vertical = if (label.isEmpty()) 9.dp else 6.dp)) {
            if (label.isNotEmpty()) Text(label, fontSize = 11.sp, color = tf(0xFFBFDBFE), fontWeight = FontWeight.SemiBold)
            Text((options.getOrNull(selected) ?: "") + "  ▾", fontSize = if (label.isEmpty()) 13.sp else 14.sp, color = Ink, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        DropdownMenu(open, onDismissRequest = { open = false }, modifier = Modifier.widthIn(min = 240.dp).background(MenuBg)) {
            options.forEachIndexed { i, o ->
                DropdownMenuItem(text = { Text(o, color = if (i == selected) tf(0xFF7DD3FC) else Ink, fontWeight = if (i == selected) FontWeight.Bold else FontWeight.Normal) }, onClick = { open = false; onPick(i) })
            }
        }
    }
}

/** a plain card (Restudy, Saved) */
@Composable
private fun Card(border: Color, content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxWidth().fillMaxHeight(), shape = RoundedCornerShape(18.dp), color = tc(0xFF0B1A4A), border = BorderStroke(1.5.dp, border), shadowElevation = 2.dp) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

/** a question card with its coloured head: blue "Practice Question" or orange "Past Paper Question", Q. n / total and ‹ › */
@Composable
private fun QCard(past: Boolean, nav: DeckNav, i: Int, content: @Composable () -> Unit) {
    val main = if (past) Org else Blue
    val shape = RoundedCornerShape(20.dp)
    Surface(
        Modifier.fillMaxWidth().fillMaxHeight().shadow(12.dp, shape, ambientColor = main, spotColor = main), shape = shape, color = tc(0xFF0B1A4A),
        border = BorderStroke(1.5.dp, if (past) tc(0xBFD946EF) else tc(0xBF38BDF8)),
    ) {
        Column(Modifier.background(if (past) Brush.verticalGradient(listOf(tc(0xEB24104E), tc(0xEB0E0C34))) else Brush.verticalGradient(listOf(tc(0xEB0D1C4E), tc(0xEB081234))))) {
            Row(
                Modifier.fillMaxWidth().background(
                    Brush.horizontalGradient(
                        0f to main.copy(alpha = .6f), .55f to (if (past) Org2 else Blue2).copy(alpha = .2f), 1f to Color.Transparent,
                    )
                ).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(26.dp).shadow(4.dp, RoundedCornerShape(8.dp), ambientColor = main, spotColor = main).clip(RoundedCornerShape(9.dp)).background(Brush.verticalGradient(if (past) listOf(tc(0xFFA855F7), tc(0xFF7E22CE)) else listOf(tc(0xFF3B82F6), tc(0xFF1D4ED8)))).border(1.dp, tc(0x59FFFFFF), RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                    Icon(if (past) Icons.Filled.Shield else SbIcons.Subjects, null, tint = tf(Color.White), modifier = Modifier.size(16.dp))
                }
                Text(if (past) "Past Paper Question" else "Practice Question", color = tf(Color.White), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, lineHeight = 15.sp,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 1)
                Text("Q. ${i + 1} / ${nav.total}", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Ink, modifier = Modifier.padding(end = 6.dp))
                Arrow(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous question", main, i > 0, bright = false) { nav.prev() }
                Spacer(Modifier.width(6.dp))
                Arrow(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next question", main, i < nav.total - 1, bright = true) { nav.next() }
            }
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { content() }
        }
    }
}

@Composable
private fun Arrow(icon: ImageVector, label: String, tint: Color, enabled: Boolean, bright: Boolean = false, onClick: () -> Unit) {
    // round dark buttons; Next is bright (blue on the Practice side, purple on the Past Paper side)
    Box(
        Modifier.size(32.dp).alpha(if (enabled) 1f else .4f).then(if (bright) Modifier.shadow(8.dp, CircleShape, ambientColor = tint, spotColor = tint) else Modifier).clip(CircleShape)
            .background(if (bright) tint else tc(0xE6081234))
            .border(1.5.dp, if (bright) lerp(tint, Color.White, .3f) else tint.copy(alpha = .5f), CircleShape).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = tf(Color.White), modifier = Modifier.size(20.dp)) }
}

@Composable
private fun Meta(chip: String, chipBg: Color, chipFg: Color, topic: String, count: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(chip, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = chipFg, maxLines = 1,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(chipBg).padding(horizontal = 10.dp, vertical = 3.dp))
        Text(topic, fontSize = 11.5.sp, color = tf(0xFFCBD5E1), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
        Text(count, fontSize = 12.sp, color = Muted, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Options(o: List<String>, a: Int, chosen: Int?, past: Boolean, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        o.forEachIndexed { k, t ->
            val answered = chosen != null
            val state = when { answered && k == a -> 1; answered && k == chosen -> 2; else -> 0 }
            val bg = when (state) { 1 -> tx(0x4016A34A); 2 -> tx(0x38DC2626); else -> Pill }
            val bd = when (state) { 1 -> tx(0xFF22C55E); 2 -> tx(0xFFEF4444); else -> Line }
            val shape = RoundedCornerShape(50)
            Row(
                Modifier.fillMaxWidth().clip(shape).background(bg).border(1.dp, bd, shape)
                    .then(if (!answered) Modifier.clickable { onPick(k) } else Modifier).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // letter circles: blue on the Practice side; on the Past Paper side A and C red/pink, B and D purple
                val lb = when { state == 1 -> tx(0xFF16A34A); state == 2 -> tx(0xFFDC2626); !past -> Blue; k % 2 == 0 -> tx(0xFFE11D48); else -> tx(0xFF9333EA) }
                Box(Modifier.size(25.dp).shadow(if (state == 0) 4.dp else 0.dp, CircleShape, ambientColor = lb, spotColor = lb).clip(CircleShape).background(lb), contentAlignment = Alignment.Center) {
                    Text(('A' + k).toString(), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = tf(Color.White))
                }
                QText(t, 14, false, Modifier.padding(start = 10.dp))
            }
        }
    }
}

@Composable
private fun Feedback(ok: Boolean, answer: String, wrongPrefix: String, explanation: String?, onReset: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (ok) tc(0x3316A34A) else tc(0x33DC2626)).border(1.dp, if (ok) tc(0x7322C55E) else tc(0x73EF4444), RoundedCornerShape(10.dp)).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(PrepText.rich(if (ok) "✔ Right!" else "✖ $wrongPrefix$answer"), fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = if (ok) tx(0xFFBBF7D0) else tx(0xFFFECACA), modifier = Modifier.weight(1f))
            // ↺ answer again (not "Change Question", which loads another question)
            if (onReset != null) Box(
                Modifier.padding(start = 8.dp).size(34.dp).clip(CircleShape).background(Pill).border(1.dp, tc(0x737DD3FC), CircleShape).clickable(onClick = onReset),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Refresh, "Clear my answer and answer again", tint = tf(0xFF7DD3FC), modifier = Modifier.size(18.dp)) }
        }
        if (!explanation.isNullOrBlank()) QText(explanation, 12, false, color = tc(0xFFE2E8F0))
    }
}

@Composable
internal fun SmallButton(text: String, pp: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Text(text, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (enabled) lerp(pp, Color.White, .55f) else Muted.copy(alpha = .6f),
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (enabled) pp.copy(alpha = .2f) else Pill)
            .border(1.dp, if (enabled) pp.copy(alpha = .55f) else Line, RoundedCornerShape(10.dp))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 12.dp, vertical = 8.dp))
}

/** a white button with a coloured border (Bookmark, Change Question, View in Book) */
@Composable
private fun OutlineBtn(text: String, icon: ImageVector, fg: Color, border: Color, enabled: Boolean = true, on: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.heightIn(min = 36.dp).alpha(if (enabled) 1f else .45f).clip(shape).background(if (on) tc(0x735B21B6) else Pill)
            .border(1.5.dp, if (on) tc(0xFFA78BFA) else border, shape).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (on) tx(0xFFD8B4FE) else fg, modifier = Modifier.size(15.dp))
        Text(text, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (on) tx(0xFFD8B4FE) else fg, modifier = Modifier.padding(start = 6.dp), maxLines = 1)
    }
}

/** "How to solve" under a maths question: green, opens the working step by step (HowToSolveUi.kt) */
@Composable
internal fun SolveBtn(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.heightIn(min = 36.dp).clip(shape).background(tc(0x6606402E)).border(1.5.dp, tc(0x8C4ADE80), shape).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.Calculate, null, tint = tf(0xFF86EFAC), modifier = Modifier.size(18.dp))
        Text("How to solve", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = tf(0xFF86EFAC), modifier = Modifier.padding(start = 6.dp), maxLines = 1)
    }
}

/** a solid gradient button (Next Question, View in Book on the past card, Resume) */
@Composable
internal fun FilledButton(text: String, c1: Color, c2: Color, icon: ImageVector, trailing: Boolean = true, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.heightIn(min = 40.dp).alpha(if (enabled) 1f else .45f).shadow(if (enabled) 4.dp else 0.dp, shape).clip(shape)
            .background(Brush.verticalGradient(listOf(c2, c1))).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (!trailing) Icon(icon, null, tint = tf(Color.White), modifier = Modifier.size(18.dp).padding(end = 2.dp))
        Text(text, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = tf(Color.White), maxLines = 1, modifier = Modifier.padding(horizontal = 4.dp))
        if (trailing) Icon(icon, null, tint = tf(Color.White), modifier = Modifier.size(18.dp))
    }
}

/** Bookmark · Change Question · View in Book · Next Question under a practice question */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PracticeActs(vm: PastPrepViewModel, bm: RestudyItem?, canChange: Boolean, onChange: () -> Unit, onBook: (() -> Unit)?, nav: DeckNav, i: Int, solve: SolveItem? = null, bookLocked: Boolean = false) {
    FlowRow(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // no Bookmark button, and Previous / Next Question are under the cards (NavRow), not in them (Irfan, 2026-11-22)
        OutlineBtn("Change Question", Icons.Filled.Refresh, tc(0xFFBFDBFE), Edge, enabled = canChange, onClick = onChange)
        if (onBook != null) OutlineBtn(if (bookLocked) "🔒 View in Book" else "View in Book", SbIcons.Subjects, tc(0xFFBFDBFE), Edge, onClick = onBook)
        if (solve != null) SolveBtn { vm.openSolve(solve) }   // maths questions only
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CourseCard(vm: PastPrepViewModel, q: PastQuestion, pp: Color, nav: DeckNav, i: Int, onOpenBook: (String, Int) -> Unit) {
    val pk = vm.pick(q)
    QCard(false, nav, i) {
        if (pk == null) {
            Text("🧠 No question on this topic in " + (if (vm.tab == Tab.CLASS) "the Class ${vm.cls} course" else "the course") + " yet. Same-topic practice MCQs for it are being added." +
                if (vm.tab == Tab.CLASS) " Try another class above." else "", fontSize = 13.sp, color = Muted)
            return@QCard
        }
        val it: CourseMcq = pk.item
        val chosen = vm.done["c:" + it.i]
        Meta(if (it.c > 0) "Class ${it.c}" else "Practice", ChipBlue, Color.White, it.t, "${pk.pos + 1} / ${pk.total}")
        if (vm.weak(q, it)) Text("No close match" + (if (vm.tab == Tab.CLASS) " in Class ${vm.cls}" else "") + ": this is the nearest course question",
            fontSize = 12.sp, color = tf(0xFF92400E), modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(tc(0xFFFEF3C7)).padding(horizontal = 8.dp, vertical = 4.dp))
        // the course side speaks the paper's language: an Urdu paper question gets its course question in Urdu, the English on the toggle
        val stem = PrepText.stem(it.q)
        val urMain = if (PastPapers.paperLang(q) == "ur" && !PastPapers.isUrdu(stem)) vm.urduOf(stem, it.ur) else ""
        if (urMain.isNotBlank()) {
            QText(urMain, 15, true)
            EnglishPill(vm, stem, Blue)
        } else {
            QText(stem, 15, true)
            UrduPill(vm, it.q, it.ur, Blue)
        }
        Options(it.o, it.a, chosen, false) { k -> vm.answerCourse(q, k) }
        if (chosen != null) Feedback(chosen == it.a, it.o.getOrNull(it.a).orEmpty(), "Not quite. The answer is ", it.e) { vm.resetCourse(q) }
        PracticeActs(vm, vm.bmCourse(q), pk.total > 1, { vm.change(q) }, if (it.s.isNotBlank()) ({ onOpenBook(it.s, maxOf(0, it.u)) }) else null, nav, i,
            if (HowToSolve.isMath(it.q, it.o, it.s)) SolveItem(it.q, it.o, it.a, it.e) else null, bookLocked = it.s.isNotBlank() && vm.bookLocked(it.s, it.u))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PastCard(vm: PastPrepViewModel, q: PastQuestion, nav: DeckNav, i: Int, onOther: () -> Unit, onOpenBook: (String, Int) -> Unit) {
    val paper = vm.paper ?: return
    val chosen = vm.done["p:${paper.id}:${q.n}"]
    QCard(true, nav, i) {
        Meta("${paper.board} - ${paper.year ?: ""}", tc(0xFFE11D48), Color.White, "${paper.folder} • ${PastPapers.dateText(paper.date, paper.year)}", "")
        QText(q.q, 15, true)
        UrduPill(vm, q.q, q.ur?.takeIf { it != q.q }, Org)
        Options(q.o, q.a, chosen, true) { k -> vm.answerPast(q, k) }
        if (chosen != null && q.a >= 0) Feedback(chosen == q.a, q.o.getOrNull(q.a).orEmpty(), "The answer is ", q.ex) { vm.resetPast(q) }
        if (q.a < 0) Text("The answer to this one is not known yet.", fontSize = 12.sp, color = Muted)
        // no Change Question / View in Book on the past paper side (Irfan, 2026-11-22), as on the website
        if (q.a >= 0 && HowToSolve.isMath(q.q, q.o, null)) SolveBtn(Modifier.fillMaxWidth()) { vm.openSolve(SolveItem(q.q, q.o, q.a, q.ex.orEmpty())) }
    }
}

@Composable
private fun RestudyCard(vm: PastPrepViewModel, x: RestudyItem, chosen: Int?, pp: Color, onPick: (Int) -> Unit, onBook: () -> Unit) {
    Card(tc(0xBF38BDF8)) {
        Meta(if (x.src == "past") "📜 Past paper" else "🧠 Class ${x.c ?: ""}", if (x.src == "past") tx(0xFFE11D48) else ChipBlue,
            Color.White, x.t, "")
        QText(PrepText.stem(x.q), 15, true)
        UrduPill(vm, x.q, x.ur, Blue)
        Options(x.o, x.a, chosen, x.src == "past") { onPick(it) }
        if (chosen == null) Text(if (x.chosen >= 0) "Your last answer: ${'A' + x.chosen}. Try again." else "Choose an answer.", fontSize = 12.5.sp, color = Muted)
        else Feedback(chosen == x.a, x.o.getOrNull(x.a).orEmpty(), "The answer is ",
            (if (vm.savedMode) (if (chosen == x.a) "" else "Added to Restudy. ") else if (chosen == x.a) "Removed from Restudy. " else "It stays in Restudy. ") + x.e)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!x.s.isNullOrBlank()) SmallButton(if (vm.bookLocked(x.s, x.u ?: 0)) "🔒 View in book" else "📖 View in book", Blue, onClick = onBook)
            if (HowToSolve.isMath(x.q, x.o, x.s)) SmallButton("🧮 How to solve", tc(0xFF047857)) { vm.openSolve(SolveItem(x.q, x.o, x.a, x.e)) }
            if (vm.savedMode) SmallButton(if (vm.isBm(x.key)) "🔖 Remove bookmark" else "🔖 Bookmark again", tc(0xFF6D28D9)) { vm.toggleBm(x) }
        }
    }
}

/** a question, option or explanation as the website draws it (bold, maths), right to left when it is Urdu */
@Composable
private fun QText(text: String, size: Int, bold: Boolean, modifier: Modifier = Modifier, color: Color = Ink) {
    val rtl = PastPapers.isUrdu(text)
    Text(
        PrepText.rich(text), fontSize = size.sp, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal, color = color,
        style = TextStyle(textDirection = if (rtl) TextDirection.Rtl else TextDirection.Content),
        modifier = if (rtl) modifier.fillMaxWidth() else modifier,
    )
}

/** the Urdu pill under a question, and the Urdu meaning while it is on */
@Composable
private fun UrduPill(vm: PastPrepViewModel, text: String, given: String?, pp: Color) {
    if (PastPapers.isUrdu(text)) return
    Text(
        "اردو " + if (vm.urOn) "ⓧ" else "＋", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (vm.urOn) Color.White else tx(0xFFC7D2FE),
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (vm.urOn) tc(0xFF4F46E5) else Pill)
            .border(1.dp, tc(0x73A5B4FC), RoundedCornerShape(50)).clickable { vm.toggleUrdu() }.padding(horizontal = 12.dp, vertical = 4.dp),
    )
    if (vm.urOn) {
        val u = vm.urduOf(text, given)
        val shown = u.ifBlank { if (vm.urMap == null) "اردو ترجمہ لوڈ ہو رہا ہے…" else "اس سوال کا اردو ترجمہ جلد شامل کیا جائے گا۔" }
        Text(
            PrepText.rich(shown), fontSize = if (u.isBlank()) 13.sp else 15.sp, color = if (u.isBlank()) Muted else Color.White, textAlign = TextAlign.Right,
            style = TextStyle(textDirection = TextDirection.Rtl), lineHeight = 24.sp,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(tc(0x0FFFFFFF)).padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

/** "English ＋/ⓧ" under a course question shown in Urdu: the original English (the same on/off setting as the اردو pill) */
@Composable
private fun EnglishPill(vm: PastPrepViewModel, english: String, pp: Color) {
    Text(
        "English " + if (vm.urOn) "\u24E7" else "\uFF0B", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (vm.urOn) Color.White else tx(0xFFC7D2FE),
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (vm.urOn) tc(0xFF4F46E5) else Pill)
            .border(1.dp, tc(0x73A5B4FC), RoundedCornerShape(50)).clickable { vm.toggleUrdu() }.padding(horizontal = 12.dp, vertical = 4.dp),
    )
    if (vm.urOn) QText(english, 14, false, Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(tc(0x0FFFFFFF)).padding(horizontal = 10.dp, vertical = 6.dp), tc(0xFFE2E8F0))
}

@Composable
private fun Empty(text: String) {
    Text(text, fontSize = 14.sp, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(24.dp))
}


/** Save paper / Save & Download / Print, in one small menu */
@Composable
private fun SaveMenu(pp: Color, enabled: Boolean, onSavePaper: () -> Unit, onSaveDl: () -> Unit, onPrint: (() -> Unit)?) {
    var open by remember { mutableStateOf(false) }
    Box {
        SmallButton("💾 Save ▾", pp, enabled = enabled) { open = true }
        DropdownMenu(open, onDismissRequest = { open = false }, modifier = Modifier.widthIn(min = 220.dp).background(MenuBg)) {
            DropdownMenuItem(text = { Text("💾 Save paper", color = Ink, fontWeight = FontWeight.SemiBold) }, onClick = { open = false; onSavePaper() })
            DropdownMenuItem(text = { Text("💾⬇ Save & Download", color = Ink, fontWeight = FontWeight.SemiBold) }, onClick = { open = false; onSaveDl() })
            // the plain Download / Print is for a paid plan (a free account downloads through Save & Download and its free papers)
            if (onPrint != null) DropdownMenuItem(text = { Text("🖨 Download / Print", color = Ink, fontWeight = FontWeight.SemiBold) }, onClick = { open = false; onPrint() })
        }
    }
}

/** 2026-11-30 one compact top bar for every test: Back, title + subtitle, the selectors, Save, time left, Pause, Finish and the theme switch.
 *  Wide: all in one row; phone: row 1 Back, title, theme; row 2 selectors and the clock buttons. */
@Composable
private fun TestBar(
    t: TestTrack, vm: PastPrepViewModel, pp: Color, subtitle: String, rng: RangeSel?, clock: String, paused: Boolean, clockOn: Boolean, finishOn: Boolean,
    onBack: () -> Unit, onPause: () -> Unit, onFinish: () -> Unit, onSave: () -> Unit, onSavePaper: () -> Unit, onSaveDl: () -> Unit,
) {
    var paidPlan by remember { mutableStateOf(false) }
    LaunchedEffect(vm.tab, vm.cls) { paidPlan = runCatching { vm.paidPrep() }.getOrDefault(false) }
    val selectors: @Composable (Modifier) -> Unit = { m ->
        Row(m, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            when (vm.tab) {
                Tab.PAST -> if (vm.papers.isNotEmpty()) {
                    val labels = vm.papers.map { "${it.board} · ${PastPapers.dateText(it.date, it.year)} · ${it.n} MCQs" }
                    Picker("", labels, vm.paperIdx, pp, Modifier.weight(1f), fill = true) { vm.selectPaper(it) }
                }
                Tab.SUBJECT -> {
                    val books = vm.ctBooks
                    if (rng != null) {
                        Picker("", rng.classes.map { "Class $it" }, rng.classes.indexOf(vm.cls).coerceAtLeast(0), pp, Modifier.weight(.45f), fill = true) { i ->
                            val c = rng.classes[i]; vm.selectClass(c); vm.selectBook("cls$c-${rng.key}")
                        }
                        Text("📚 " + rng.name, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(.55f).clip(RoundedCornerShape(14.dp)).background(Pill).border(1.dp, tc(0x667DD3FC), RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 8.dp))
                    } else {
                        Picker("", (1..12).map { "Class $it" }, vm.cls - 1, pp, Modifier.weight(.36f), fill = true) { vm.selectClass(it + 1) }
                        if (books.isNotEmpty()) Picker("", books.map { "${it.name} · ${it.n} MCQs" }, books.indexOfFirst { it.s == vm.ctBookId }, pp, Modifier.weight(.64f), fill = true) { vm.selectBook(books[it].s) }
                    }
                }
                Tab.CLASS -> {
                    Picker("", (1..12).map { "Class $it" }, vm.cls - 1, pp, Modifier.weight(1f), fill = true) { vm.selectClass(it + 1) }
                }
                Tab.WORDS -> Spacer(Modifier.weight(1f))
            }
        }
    }
    val saveBtn: @Composable () -> Unit = {
        when (vm.tab) {
            Tab.SUBJECT -> if (vm.ctBooks.isNotEmpty()) SaveMenu(pp, vm.ctBook != null, onSavePaper, onSaveDl, if (paidPlan) onSave else null)
            Tab.CLASS -> if ((vm.cw?.n ?: 0) > 0) SaveMenu(pp, true, onSavePaper, onSaveDl, if (paidPlan) onSave else null)
            else -> {}
        }
    }
    val clockBtns: @Composable () -> Unit = {
        if (clockOn) {
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(Pill).border(1.5.dp, tc(0xFFEF4444), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Timer, null, tint = tf(0xFFF87171), modifier = Modifier.size(14.dp))
                Text(" $clock", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Ink, fontFamily = FontFamily.Monospace, maxLines = 1)
            }
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(if (paused) tc(0xFF16A34A) else Blue).border(1.dp, tc(0xFF60A5FA), CircleShape).clickable(enabled = finishOn, onClick = onPause),
                contentAlignment = Alignment.Center,
            ) { Icon(if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause, if (paused) "Resume" else "Pause", tint = tf(Color.White), modifier = Modifier.size(18.dp)) }
            SmallButton("✔ Finish", Green, enabled = finishOn, onClick = onFinish)
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp)) {
        val title: @Composable (Modifier) -> Unit = { m ->
            Column(m) {
                Text(t.title + " " + t.fullName, color = tf(0xFF7DD3FC), fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Muted, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (maxWidth >= 760.dp) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackPill(" Back", onBack)
            title(Modifier.weight(.8f))
            selectors(Modifier.weight(1.4f))
            saveBtn()
            clockBtns()
            ThemeBtn()
        } else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackPill(" Back", onBack)
                title(Modifier.weight(1f))
                ThemeBtn()
            }
            if (vm.tab != Tab.WORDS) selectors(Modifier.fillMaxWidth())
            if (vm.tab != Tab.WORDS || clockOn) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                saveBtn()
                Spacer(Modifier.weight(1f))
                clockBtns()
            }
        }
    }
}


/** The free Tests Preps questions, shown first (the website's #sbppAcc): how many are left and the way to the Test Module. Nothing for a person who has it. */
@Composable
internal fun AccessStrip(vm: PastPrepViewModel) {
    val a = vm.acc
    if (a.unlimited) return
    val out = a.left <= 0
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(shape).background(if (out) tc(0xFF3B1218) else tc(0xFF3A2410)).border(1.dp, if (out) tc(0x80F87171) else tc(0x80FB923C), shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text((if (out) "🔒 " else "🎁 ") + if (out) "Your ${a.limit} free questions are used. " else "${a.left} of ${a.limit} free questions left. ",
            fontWeight = FontWeight.Black, fontSize = 13.5.sp, color = tx(0xFFFED7AA))
        Text(if (a.demo) "Create a free account for more, or get the Test Module for every test and past paper without a limit." else "The Test Module opens every test and past paper without a limit.",
            fontSize = 12.sp, color = tx(0xFFFED7AA))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallButton("Get Test Module", tc(0xFFEA580C)) { pk.wantuch.spacebook.billing.PlansRequest.open("{\"plan\":\"tests\"}") }
        }
    }
}
