package pk.wantuch.spacebook.ui.practice.testprep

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
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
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
private val Ink = Color(0xFF0F172A)
private val Muted = Color(0xFF64748B)
private val Line = Color(0xFFE2E8F0)
private val Green = Color(0xFF16A34A)
private val Red = Color(0xFFDC2626)
private val Blue = Color(0xFF0B63CE)
private val Blue2 = Color(0xFF1D8BF0)
private val Org = Color(0xFFF26D0C)
private val Org2 = Color(0xFFFF9A3C)
private val Navy = Color(0xFF0B3B8C)
private val ChipBlue = Color(0xFFDBEAFE)

private fun colorOf(hex: String): Color = runCatching { Color(android.graphics.Color.parseColor(hex.trim())) }.getOrDefault(Color(0xFF2563EB))

@Composable
fun PastPrepScreen(vm: PastPrepViewModel, track: TestTrack, onBack: () -> Unit, onOpenBook: (subjectId: String, chapter: Int) -> Unit, wordBank: @Composable () -> Unit = {}) {
    val pp = colorOf(track.color)
    LaunchedEffect(track.id) { vm.open(track.id) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.resumed() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.paused() }
    DisposableEffect(Unit) { vm.resumed(); onDispose { vm.paused() } }
    BackHandler { if (vm.solving != null) vm.closeSolve() else if (vm.restudyOpen) vm.closeRestudy() else onBack() }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val paper = vm.paper
    val qs = paper?.qs.orEmpty()
    val pages = (qs.size + PER_PAGE - 1) / PER_PAGE
    val page = vm.page.coerceIn(0, maxOf(0, pages - 1))

    // One question (pair) at a time, as on the website (2026-11-20 restyle): idx = its place in the paper; vm.page = its block of ten.
    var idx by remember { mutableIntStateOf(0) }
    val deckKey = "${vm.tab}-${vm.cls}-${paper?.id}-${vm.ctBookId}-${vm.cw?.n}"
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

    // ⏱ time on this page; Pause hides the questions until Resume
    var secs by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    LaunchedEffect(paused) { while (!paused) { delay(1000); secs++ } }

    // Download / Print: null = nothing asked; false = the paper; true = the paper and all alternatives (paid plan)
    var printing by remember { mutableStateOf<Boolean?>(null) }
    var dlMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // opened from a study plan reminder: go to where the student left off once the test is loaded
    LaunchedEffect(track.id, vm.testId, vm.loading, StudyPlans.pendingResume) {
        if (StudyPlans.pendingResume == track.id && vm.testId == track.id && !vm.loading) {
            StudyPlans.pendingResume = null
            applySpot(vm, StudyPlans.plan(context, track.id)?.last)
            list.scrollToItem(1)
        }
    }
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
    if (vm.tab == Tab.WORDS && !vm.restudyOpen) {
        DisposableEffect(Unit) {
            var acc = 0
            pk.wantuch.spacebook.ui.web.WebScrollSignal.listener = { y, dy ->
                if (y < tenPx * 3) { acc = 0; headShown = true }
                else {
                    if ((dy > 0) != (acc > 0)) acc = 0
                    acc += dy
                    if (acc > tenPx) headShown = false else if (acc < -tenPx) headShown = true
                }
            }
            onDispose { pk.wantuch.spacebook.ui.web.WebScrollSignal.listener = null; headShown = true }
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFEEF5FF), Color(0xFFF6F9FF), Color(0xFFEEF4FD))))) {
            // the page fills what the head leaves; it grows under the head while the head is away
            Box(Modifier.fillMaxSize().padding(top = with(density) { (headPx + headOffset).coerceAtLeast(0).toDp() })) { wordBank() }
            Column(Modifier.fillMaxWidth().onSizeChanged { headPx = it.height }.offset { IntOffset(0, headOffset) }.background(Color(0xFFEEF5FF))) {
                Header(track, pp, vm, onBack) { spot -> applySpot(vm, spot) }
                Tabs(vm.tab) { vm.selectTab(it) }
                Spacer(Modifier.height(6.dp))
            }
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
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFEEF5FF), Color(0xFFF6F9FF), Color(0xFFEEF4FD))))) {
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
                // the Past Paper tab has the time and Pause in its paper line (PaperBar); the other tabs keep this row
                if (vm.tab != Tab.PAST || paused || vm.papers.isEmpty()) item(key = "timer") {
                    TimerRow(secs, paused) { paused = !paused }
                }
                if (paused) item(key = "paused") {
                    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Paused", fontWeight = FontWeight.ExtraBold, color = Navy, fontSize = 16.sp)
                        FilledButton("Resume", Blue, Blue2, Icons.Filled.PlayArrow, trailing = false) { paused = false }
                    }
                } else if (vm.tab == Tab.SUBJECT) {
                    classWise(vm, pp, scope, list, nav, onOpenBook) { all -> printing = all }
                } else if (vm.tab == Tab.CLASS) {
                    wholeClass(vm, track, pp, scope, list, nav, onOpenBook) { all -> printing = all }
                } else {
                    item(key = "bar") {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                            PaperBar(vm, pp, secs, wide) { paused = !paused }
                        }
                    }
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
                            item(key = "dl-past") { PaperDownloadRow(vm, track, paper, wide) }   // "Download Paper" over both sides (PaperDownload.kt)
                            item(key = "deck-past") {
                                Deck(nav, Modifier.padding(horizontal = 12.dp)) { i ->
                                    val q = qs.getOrNull(i) ?: return@Deck
                                    // the past card's 🔄: a question of this paper not answered yet (any other one when all are done)
                                    val other: () -> Unit = {
                                        val open = qs.indices.filter { it != i && !vm.done.containsKey("p:${paper.id}:${qs[it].n}") }
                                        val from = open.ifEmpty { qs.indices.filter { it != i } }
                                        if (from.isNotEmpty()) go(from.random())
                                    }
                                    if (wide) Row(
                                        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Box(Modifier.weight(1f).fillMaxHeight()) { CourseCard(vm, q, pp, nav, i, onOpenBook) }
                                        Box(Modifier.weight(1f).fillMaxHeight()) { PastCard(vm, q, nav, i, other, onOpenBook) }
                                    } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        PastCard(vm, q, nav, i, other, onOpenBook)
                                        CourseCard(vm, q, pp, nav, i, onOpenBook)
                                    }
                                }
                            }
                            item(key = "nav-past") { NavRow(nav) }
                            if (pages > 1) item(key = "pager") {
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
        Column(Modifier.fillMaxWidth().onSizeChanged { headPx = it.height }.offset { IntOffset(0, headOffset) }.background(Color(0xFFEEF5FF))) {
            Header(track, pp, vm, onBack) { spot -> applySpot(vm, spot); scope.launch { list.scrollToItem(1) } }
            Tabs(vm.tab) {
                vm.selectTab(it)
                scope.launch { list.scrollToItem(0) }
            }
            Spacer(Modifier.height(6.dp))
        }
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
        Deck(nav, Modifier.padding(horizontal = 12.dp).widthIn(max = 980.dp)) { i -> card(i) }
    }
    item(key = "$key-nav") { NavRow(nav) }
}

/** Previous / Next Question under the cards, outside them (Irfan, 2026-11-22) */
@Composable
private fun NavRow(nav: DeckNav) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).widthIn(max = 980.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) pp else Color.White)
                        .border(1.dp, if (on) pp else Line, RoundedCornerShape(50)).clickable { onPage(i) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** The Subject wise test (the website's ct* functions): Class and Book pickers, Download / Print, then the book's paper one MCQ at a time */
private fun LazyListScope.classWise(
    vm: PastPrepViewModel, pp: Color, scope: CoroutineScope, list: LazyListState, nav: DeckNav,
    onOpenBook: (String, Int) -> Unit, onDownload: (Boolean) -> Unit,
) {
    item(key = "ct-bar") {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { CtBar(vm, pp) { onDownload(false) } }
    }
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
                    Text("📚 Class ${b.cls} · ${b.name} · $total MCQs", fontSize = 12.5.sp, color = Navy, fontWeight = FontWeight.SemiBold)
                    if (total < ClassTests.FULL) Text(
                        "This book has $total exam-style MCQs so far; more are being added to make ${ClassTests.FULL}.",
                        fontSize = 13.sp, color = Color(0xFF92400E),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFFFEF3C7))
                            .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            deckItem("ct-deck-${b.s}", nav) { i -> CtCard(vm, i + 1, nav, onOpenBook) }
            if (pages > 1) item(key = "ct-pager") {
                Pager(pages, page, total, Blue) { i -> vm.selectPage(i); nav.go(i * PER_PAGE) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CtBar(vm: PastPrepViewModel, pp: Color, onDownload: () -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Picker("Class", (1..12).map { "Class $it" }, vm.cls - 1, pp) { vm.selectClass(it + 1) }
        val books = vm.ctBooks
        if (books.isNotEmpty()) {
            Picker("Book", books.map { "${it.name} · ${it.n} MCQs" }, books.indexOfFirst { it.s == vm.ctBookId }, pp) { vm.selectBook(books[it].s) }
            Box(Modifier.align(Alignment.CenterVertically)) { SmallButton("⬇️ Download / Print", pp, enabled = vm.ctBook != null, onClick = onDownload) }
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
        Meta("Class ${b.cls}", ChipBlue, Blue, it.t.orEmpty(), if (pk.total > 1) "${pk.pos + 1} / ${pk.total}" else "")
        val stem = PrepText.stem(it.q)
        QText(stem, 17, true)
        UrduPill(vm, stem, it.ur, Blue)
        Options(it.o, it.a, chosen, false) { k -> vm.ctAnswer(n, k) }
        if (chosen != null) Feedback(chosen == it.a, it.o.getOrNull(it.a).orEmpty(), "Not quite. The answer is ", it.e)
        PracticeActs(vm, vm.bmCt(n), pk.total > 1, { vm.ctChange(n) }, { onOpenBook(b.s, maxOf(0, it.u)) }, nav, n - 1,
            if (HowToSolve.isMath(it.q, it.o, b.s)) SolveItem(it.q, it.o, it.a, it.e.orEmpty()) else null)
    }
}

/** The Class wise Test (the website's cw* functions): one paper per class from all its books, only the MCQs that fit this test. Class N has
 *  N x 100 MCQs and each can be changed N-1 times; one at a time, with a short pager (Class 12 has up to 120 blocks of ten). */
private fun LazyListScope.wholeClass(
    vm: PastPrepViewModel, track: TestTrack, pp: Color, scope: CoroutineScope, list: LazyListState, nav: DeckNav,
    onOpenBook: (String, Int) -> Unit, onDownload: (Boolean) -> Unit,
) {
    item(key = "cw-bar") {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { CwBar(vm, track, pp) { onDownload(false) } }
    }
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
                        fontSize = 12.5.sp, color = Navy, fontWeight = FontWeight.SemiBold)
                    if (total < c.target) Text(
                        "Class ${vm.cls} has $total MCQs that fit ${track.title} so far, out of ${c.target}. More are being added; no unrelated questions are used to fill the gap.",
                        fontSize = 13.sp, color = Color(0xFF92400E),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFFFEF3C7))
                            .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            deckItem("cw-deck-${vm.cls}", nav) { i -> CwCard(vm, i + 1, nav, onOpenBook) }
            if (pages > 1) item(key = "cw-pager") { Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { ShortPager(pages, page, total, Blue, onPage) } }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CwBar(vm: PastPrepViewModel, track: TestTrack, pp: Color, onDownload: () -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Picker("Class", (1..12).map { "Class $it · ${ClassTests.cwTarget(it)} MCQs" }, vm.cls - 1, pp) { vm.selectClass(it + 1) }
        val c = vm.cw
        if (c != null && c.n > 0) Box(Modifier.align(Alignment.CenterVertically)) { SmallButton("⬇️ Download / Print", pp, onClick = onDownload) }
    }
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
        Meta("Class ${vm.cls}", ChipBlue, Blue, it.t.orEmpty(), if (pk.total > 1) "${pk.pos + 1} / ${pk.total}" else "")
        val stem = PrepText.stem(it.q)
        QText(stem, 17, true)
        UrduPill(vm, stem, it.ur, Blue)
        Options(it.o, it.a, chosen, false) { k -> vm.cwAnswer(n, k) }
        if (chosen != null) Feedback(chosen == it.a, it.o.getOrNull(it.a).orEmpty(), "Not quite. The answer is ", it.e)
        if (pk.total < 2 && vm.cls == 1) Text("Class 1 questions cannot be changed.", fontSize = 11.5.sp, color = Muted)
        PracticeActs(vm, vm.bmCw(n), pk.total > 1, { vm.cwChange(n) }, { onOpenBook(pk.ref.s, maxOf(0, it.u)) }, nav, n - 1,
            if (HowToSolve.isMath(it.q, it.o, pk.ref.s)) SolveItem(it.q, it.o, it.a, it.e.orEmpty()) else null)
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

@Composable
private fun Header(t: TestTrack, pp: Color, vm: PastPrepViewModel, onBack: () -> Unit, onPlanContinue: (PlanSpot?) -> Unit = {}) {
    val score = vm.record.tests[t.id]
    val right = score?.right ?: 0; val wrong = score?.wrong ?: 0; val n = right + wrong
    val mine = vm.record.restudy.count { it.test == t.id }
    val saved = vm.bookmarks.count { it.test == t.id }
    val context = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val planV = StudyPlans.version   // redraw when the plan changes
    val plan = StudyPlans.plan(context, t.id)
    var selectedTrackInHeader by remember { mutableStateOf<PlanTrack?>(null) }
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 10.dp, vertical = 6.dp)) {
        // 2026-11-22: no title block; the back arrow and the plan's subject circles (the test's name when there is no plan)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 52.dp)) {
            Box(Modifier.size(36.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(SbIcons.Back, "Back to all tests", tint = Navy, modifier = Modifier.size(18.dp))
            }
            Box(Modifier.weight(1f).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                if (plan != null && StudyPlans.ensureTracks(plan).let { plan.tracks.isNotEmpty() }) {
                    PlanCircles(plan, plan.tracks.firstOrNull()?.id, onTrackClick = { selectedTrackInHeader = it })
                } else {
                    Text(listOf(t.title, t.fullName).filter { it.isNotBlank() }.joinToString(" · "), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Blue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(36.dp))   // balances the back arrow so the circles sit in the middle
        }
        selectedTrackInHeader?.let { trk ->
            if (plan != null) TrackStatsDialog(track = trk, plan = plan, onStudyNow = { onPlanContinue(plan.last) }, onClose = { selectedTrackInHeader = null })
        }
        Row(Modifier.padding(top = 4.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val ct = vm.tab == Tab.SUBJECT
            val cw = vm.tab == Tab.CLASS
            StudyPlanChips(t, pp, vm.poolN, onPlanContinue)   // 🗓️ study plan (StudyPlanUi.kt)
            if (ct) vm.ctBook?.let { b -> StatChip("📝 ${vm.ctDone}/${b.qs.size}", Color.White, Navy) }
            if (cw) vm.cw?.let { c -> StatChip("📝 ${vm.cwDone}/${c.n}", Color.White, Navy) }
            if (!ct && !cw) vm.paper?.let { p -> StatChip("📄 ${vm.paperDone}/${p.qs.size}", Color.White, Navy) }
            if (!ct && !cw) StatChip("🧠 ${vm.courseDone}" + if (vm.poolN > 0) "/" + java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(vm.poolN) else "", Color.White, Navy)
            StatChip("✔ $right", Color(0xFFECFDF5), Color(0xFF047857))
            StatChip("✖ $wrong", Color(0xFFFEF2F2), Color(0xFFB91C1C))
            StatChip("${if (n > 0) Math.round(right * 100f / n) else 0}%", Color.White, Ink)
            StatChip("🔁 Restudy ($mine)", if (mine > 0) Color(0xFFFFF7ED) else Color.White, if (mine > 0) Color(0xFF9A3412) else Muted, enabled = mine > 0) { vm.openRestudy() }
            if (saved > 0) StatChip("🔖 Saved ($saved)", Color(0xFFFAF5FF), Color(0xFF6D28D9)) { vm.openSaved() }
            if (ct && vm.ctDone > 0) StatChip("↺ Retake", Color.White, Blue) { vm.ctRetake() }
            if (cw && vm.cwDone > 0) StatChip("↺ Retake", Color.White, Blue) { vm.cwRetake() }
            if (!ct && !cw && vm.paperDone > 0) StatChip("↺ Retake", Color.White, Blue) { vm.retake() }
        }
    }
}

@Composable
private fun StatChip(text: String, bg: Color, fg: Color, enabled: Boolean = true, onClick: (() -> Unit)? = null) {
    Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 12.sp,
        modifier = Modifier.padding(vertical = 2.dp).shadow(1.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(bg)
            .border(1.dp, Color(0xFFDBE6F5), RoundedCornerShape(50))
            .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 10.dp, vertical = 5.dp))
}

/** four big pills; the open one solid blue */
@Composable
private fun Tabs(tab: Tab, onTab: (Tab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = .8f))
            .border(1.dp, Color(0xFFDBE6F5), RoundedCornerShape(16.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(Triple(Tab.CLASS, "🎓", "Class Wise"), Triple(Tab.PAST, "📄", "Past Paper"), Triple(Tab.SUBJECT, "📚", "Subject Wise"), Triple(Tab.WORDS, "🔤", "Word Bank")).forEach { (t, @Suppress("UNUSED_VARIABLE") icon, label) ->
            val on = t == tab
            val shape = RoundedCornerShape(12.dp)
            Column(
                Modifier.weight(1f).heightIn(min = 38.dp).then(if (on) Modifier.shadow(4.dp, shape) else Modifier).clip(shape)
                    .background(if (on) Brush.verticalGradient(listOf(Blue2, Blue)) else Brush.verticalGradient(listOf(Color.White, Color(0xFFF3F7FD))))
                    .border(1.dp, if (on) Blue else Color(0xFFE3EBF6), shape).clickable { onTab(t) }.padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 1, softWrap = false, color = if (on) Color.White else Color(0xFF1E3A8A), textAlign = TextAlign.Center)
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
            Modifier.shadow(2.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(Color.White)
                .border(1.5.dp, Color(0xFFFECACA), RoundedCornerShape(50)).padding(horizontal = if (wide) 14.dp else 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (wide) "🎯 Time: " else "🎯 ", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Ink)
            Text(hms, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Ink, fontFamily = FontFamily.Monospace)
        }
        val labels = vm.papers.map { "${it.board} · ${PastPapers.dateText(it.date, it.year)} · ${it.n} MCQs" }
        Box(Modifier.weight(1f)) { Picker(if (wide) "📄 Past paper" else "", labels, vm.paperIdx, pp, Modifier.fillMaxWidth()) { vm.selectPaper(it) } }
        Box(
            Modifier.size(40.dp).shadow(4.dp, CircleShape).clip(CircleShape).background(Blue).clickable(onClick = onPause),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Pause, "Pause", tint = Color.White) }
    }
    if (wide) Hint("Left: similar MCQs from the course (Classes 1–12) · Right: the real past paper")
}

@Composable
private fun Hint(text: String) {
    Text("💡 $text", fontSize = 12.sp, color = Color(0xFF334155),
        modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = .85f))
            .border(1.dp, Color(0xFFE3EBF6), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp))
}

/** 🎯 Time: 00:12:34 and the round Pause / Resume button */
@Composable
private fun TimerRow(secs: Int, paused: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        val hms = "%02d:%02d:%02d".format(secs / 3600, secs / 60 % 60, secs % 60)
        Row(
            Modifier.shadow(2.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(Color.White)
                .border(1.5.dp, Color(0xFFFECACA), RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🎯 Time: ", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Ink)
            Text(hms, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Ink, fontFamily = FontFamily.Monospace)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(44.dp).shadow(4.dp, CircleShape).clip(CircleShape).background(if (paused) Color(0xFF16A34A) else Blue).clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) { Icon(if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause, if (paused) "Resume" else "Pause", tint = Color.White) }
    }
}

/** Track Your Progress · Improve Your Score · Practice Today… Excel Tomorrow! */
@Composable
private fun Banner(wide: Boolean) {
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).shadow(4.dp, shape).clip(shape).background(Color.White).border(1.dp, Color(0xFFDBE6F5), shape)) {
        val hero: @Composable (Modifier) -> Unit = { m ->
            Row(m.background(Brush.horizontalGradient(listOf(Color(0xFF2F8CF3), Color(0xFF0B4FAE)))).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("🎯", fontSize = 34.sp)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text("Practice Today…", fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic, fontSize = 19.sp, color = Color.White)
                    Text("Excel Tomorrow!", fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic, fontSize = 17.sp, color = Color(0xFFFFD84D))
                }
                Text("📚", fontSize = 34.sp)
            }
        }
        if (wide) Row(Modifier.height(IntrinsicSize.Min)) {
            BannerPart("📊", "Track Your Progress", "Know Your Strengths", Modifier.weight(1f))
            Box(Modifier.width(2.dp).fillMaxHeight().padding(vertical = 14.dp).background(Color(0xFFDBE6F5)))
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
            Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF0B4FAE))
            Text(sub, fontStyle = FontStyle.Italic, fontSize = 12.5.sp, color = Color(0xFF1D4ED8))
        }
    }
}

@Composable
private fun Picker(label: String, options: List<String>, selected: Int, pp: Color, modifier: Modifier = Modifier, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Column(Modifier.shadow(2.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(Color.White).border(1.dp, Color(0xFFD5E2F3), RoundedCornerShape(14.dp)).clickable { open = true }.padding(horizontal = if (label.isEmpty()) 10.dp else 14.dp, vertical = if (label.isEmpty()) 9.dp else 6.dp)) {
            if (label.isNotEmpty()) Text(label, fontSize = 11.sp, color = Color(0xFF1E3A8A), fontWeight = FontWeight.SemiBold)
            Text((options.getOrNull(selected) ?: "") + "  ▾", fontSize = if (label.isEmpty()) 13.sp else 14.sp, color = Ink, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            options.forEachIndexed { i, o ->
                DropdownMenuItem(text = { Text(o, color = if (i == selected) pp else Ink, fontWeight = if (i == selected) FontWeight.Bold else FontWeight.Normal) }, onClick = { open = false; onPick(i) })
            }
        }
    }
}

/** a plain card (Restudy, Saved) */
@Composable
private fun Card(border: Color, content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxWidth().fillMaxHeight(), shape = RoundedCornerShape(18.dp), color = Color.White, border = BorderStroke(1.dp, border), shadowElevation = 2.dp) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

/** a question card with its coloured head: blue "Practice Question" or orange "Past Paper Question", Q. n / total and ‹ › */
@Composable
private fun QCard(past: Boolean, nav: DeckNav, i: Int, content: @Composable () -> Unit) {
    val main = if (past) Org else Blue
    val shape = RoundedCornerShape(20.dp)
    Surface(
        Modifier.fillMaxWidth().fillMaxHeight(), shape = shape, color = Color.White,
        border = BorderStroke(1.5.dp, if (past) Color(0xFFFBC58F) else Color(0xFF9CC4F2)), shadowElevation = 4.dp,
    ) {
        Column(Modifier.background(if (past) Brush.verticalGradient(listOf(Color(0xFFFFF6EC), Color(0xFFFFFAF4))) else Brush.verticalGradient(listOf(Color(0xFFF4F9FF), Color.White)))) {
            Row(
                Modifier.fillMaxWidth().background(
                    Brush.horizontalGradient(
                        0f to main, .5f to (if (past) Org2 else Blue2), .51f to (if (past) Color(0xFFFFE0BF) else Color(0xFFCFE5FF)), 1f to (if (past) Color(0xFFFFF0DE) else Color(0xFFE8F2FF)),
                    )
                ).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = .22f)), contentAlignment = Alignment.Center) {
                    Icon(if (past) Icons.Filled.Shield else SbIcons.Subjects, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Text(if (past) "Past Paper Question" else "Practice Question", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, lineHeight = 17.sp,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 2)
                Text("Q. ${i + 1} / ${nav.total}", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Ink, modifier = Modifier.padding(end = 8.dp))
                Arrow(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous question", main, i > 0) { nav.prev() }
                Spacer(Modifier.width(6.dp))
                Arrow(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next question", main, i < nav.total - 1) { nav.next() }
            }
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
        }
    }
}

@Composable
private fun Arrow(icon: ImageVector, label: String, tint: Color, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).alpha(if (enabled) 1f else .4f).shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White)
            .border(1.5.dp, lerp(Color.White, tint, .35f), CircleShape).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = tint) }
}

@Composable
private fun Meta(chip: String, chipBg: Color, chipFg: Color, topic: String, count: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(chip, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = chipFg, maxLines = 1,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(chipBg).padding(horizontal = 12.dp, vertical = 4.dp))
        Text(topic, fontSize = 12.5.sp, color = Color(0xFF1E293B), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
        Text(count, fontSize = 12.sp, color = Muted, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Options(o: List<String>, a: Int, chosen: Int?, past: Boolean, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        o.forEachIndexed { k, t ->
            val answered = chosen != null
            val state = when { answered && k == a -> 1; answered && k == chosen -> 2; else -> 0 }
            val bg = when (state) { 1 -> Color(0xFFECFDF5); 2 -> Color(0xFFFEF2F2); else -> Color.White }
            val bd = when (state) { 1 -> Color(0xFF10B981); 2 -> Color(0xFFEF4444); else -> Line }
            val shape = RoundedCornerShape(16.dp)
            Row(
                Modifier.fillMaxWidth().shadow(1.dp, shape).clip(shape).background(bg).border(1.dp, bd, shape)
                    .then(if (!answered) Modifier.clickable { onPick(k) } else Modifier).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val lb = if (state == 0) (if (past) Color(0xFFFFE6E0) else Color(0xFFE0EDFF)) else bd
                Box(Modifier.size(30.dp).clip(CircleShape).background(lb), contentAlignment = Alignment.Center) {
                    Text(('A' + k).toString(), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (state != 0) Color.White else if (past) Color(0xFFB4231A) else Blue)
                }
                QText(t, 15, false, Modifier.padding(start = 12.dp))
            }
        }
    }
}

@Composable
private fun Feedback(ok: Boolean, answer: String, wrongPrefix: String, explanation: String?) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (ok) Color(0xFFF0FDF4) else Color(0xFFFEF2F2)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(PrepText.rich(if (ok) "✔ Right!" else "✖ $wrongPrefix$answer"), fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = if (ok) Color(0xFF166534) else Color(0xFF991B1B))
        if (!explanation.isNullOrBlank()) QText(explanation, 13, false, color = Color(0xFF334155))
    }
}

@Composable
private fun SmallButton(text: String, pp: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Text(text, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (enabled) pp else Muted.copy(alpha = .6f),
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (enabled) lerp(Color.White, pp, .1f) else Color(0xFFF1F5F9))
            .border(1.dp, if (enabled) lerp(Color.White, pp, .35f) else Line, RoundedCornerShape(10.dp))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 12.dp, vertical = 8.dp))
}

/** a white button with a coloured border (Bookmark, Change Question, View in Book) */
@Composable
private fun OutlineBtn(text: String, icon: ImageVector, fg: Color, border: Color, enabled: Boolean = true, on: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.heightIn(min = 44.dp).alpha(if (enabled) 1f else .45f).clip(shape).background(if (on) Color(0xFFEDE9FE) else Color.White)
            .border(1.5.dp, if (on) Color(0xFFA78BFA) else border, shape).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (on) Color(0xFF5B21B6) else fg, modifier = Modifier.size(18.dp))
        Text(text, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (on) Color(0xFF5B21B6) else fg, modifier = Modifier.padding(start = 6.dp), maxLines = 1)
    }
}

/** "How to solve" under a maths question: green, opens the working step by step (HowToSolveUi.kt) */
@Composable
internal fun SolveBtn(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.heightIn(min = 44.dp).clip(shape).background(Color(0xFFF0FDF4)).border(1.5.dp, Color(0xFF86EFAC), shape).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.Calculate, null, tint = Color(0xFF047857), modifier = Modifier.size(18.dp))
        Text("How to solve", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF047857), modifier = Modifier.padding(start = 6.dp), maxLines = 1)
    }
}

/** a solid gradient button (Next Question, View in Book on the past card, Resume) */
@Composable
private fun FilledButton(text: String, c1: Color, c2: Color, icon: ImageVector, trailing: Boolean = true, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.heightIn(min = 46.dp).alpha(if (enabled) 1f else .45f).shadow(if (enabled) 6.dp else 0.dp, shape).clip(shape)
            .background(Brush.verticalGradient(listOf(c2, c1))).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (!trailing) Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp).padding(end = 2.dp))
        Text(text, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color.White, maxLines = 1, modifier = Modifier.padding(horizontal = 4.dp))
        if (trailing) Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

/** Bookmark · Change Question · View in Book · Next Question under a practice question */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PracticeActs(vm: PastPrepViewModel, bm: RestudyItem?, canChange: Boolean, onChange: () -> Unit, onBook: (() -> Unit)?, nav: DeckNav, i: Int, solve: SolveItem? = null) {
    FlowRow(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // no Bookmark button, and Previous / Next Question are under the cards (NavRow), not in them (Irfan, 2026-11-22)
        OutlineBtn("Change Question", Icons.Filled.Refresh, Color(0xFF1E40AF), Color(0xFFBCD6F5), enabled = canChange, onClick = onChange)
        if (onBook != null) OutlineBtn("View in Book", SbIcons.Subjects, Color(0xFF1E40AF), Color(0xFFBCD6F5), onClick = onBook)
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
        Meta(if (it.c > 0) "Class ${it.c}" else "Practice", ChipBlue, Blue, it.t, "${pk.pos + 1} / ${pk.total}")
        if (vm.weak(q, it)) Text("No close match" + (if (vm.tab == Tab.CLASS) " in Class ${vm.cls}" else "") + ": this is the nearest course question",
            fontSize = 12.sp, color = Color(0xFF92400E), modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFFEF3C7)).padding(horizontal = 8.dp, vertical = 4.dp))
        // the course side speaks the paper's language: an Urdu paper question gets its course question in Urdu, the English on the toggle
        val stem = PrepText.stem(it.q)
        val urMain = if (PastPapers.paperLang(q) == "ur" && !PastPapers.isUrdu(stem)) vm.urduOf(stem, it.ur) else ""
        if (urMain.isNotBlank()) {
            QText(urMain, 17, true)
            EnglishPill(vm, stem, Blue)
        } else {
            QText(stem, 17, true)
            UrduPill(vm, it.q, it.ur, Blue)
        }
        Options(it.o, it.a, chosen, false) { k -> vm.answerCourse(q, k) }
        if (chosen != null) Feedback(chosen == it.a, it.o.getOrNull(it.a).orEmpty(), "Not quite. The answer is ", it.e)
        PracticeActs(vm, vm.bmCourse(q), pk.total > 1, { vm.change(q) }, if (it.s.isNotBlank()) ({ onOpenBook(it.s, maxOf(0, it.u)) }) else null, nav, i,
            if (HowToSolve.isMath(it.q, it.o, it.s)) SolveItem(it.q, it.o, it.a, it.e) else null)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PastCard(vm: PastPrepViewModel, q: PastQuestion, nav: DeckNav, i: Int, onOther: () -> Unit, onOpenBook: (String, Int) -> Unit) {
    val paper = vm.paper ?: return
    val chosen = vm.done["p:${paper.id}:${q.n}"]
    QCard(true, nav, i) {
        Meta("${paper.board} - ${paper.year ?: ""}", Color(0xFFFDE7B0), Color(0xFF7C2D12), "${paper.folder} • ${PastPapers.dateText(paper.date, paper.year)}", "")
        QText(q.q, 17, true)
        UrduPill(vm, q.q, q.ur?.takeIf { it != q.q }, Org)
        Options(q.o, q.a, chosen, true) { k -> vm.answerPast(q, k) }
        if (chosen != null && q.a >= 0) Feedback(chosen == q.a, q.o.getOrNull(q.a).orEmpty(), "The answer is ", q.ex)
        if (q.a < 0) Text("The answer to this one is not known yet.", fontSize = 12.sp, color = Muted)
        // no Change Question / View in Book on the past paper side (Irfan, 2026-11-22), as on the website
        if (q.a >= 0 && HowToSolve.isMath(q.q, q.o, null)) SolveBtn(Modifier.fillMaxWidth()) { vm.openSolve(SolveItem(q.q, q.o, q.a, q.ex.orEmpty())) }
    }
}

@Composable
private fun RestudyCard(vm: PastPrepViewModel, x: RestudyItem, chosen: Int?, pp: Color, onPick: (Int) -> Unit, onBook: () -> Unit) {
    Card(Color(0xFF9CC4F2)) {
        Meta(if (x.src == "past") "📜 Past paper" else "🧠 Class ${x.c ?: ""}", if (x.src == "past") Color(0xFFFDE7B0) else ChipBlue,
            if (x.src == "past") Color(0xFF7C2D12) else Blue, x.t, "")
        QText(PrepText.stem(x.q), 15, true)
        UrduPill(vm, x.q, x.ur, Blue)
        Options(x.o, x.a, chosen, x.src == "past") { onPick(it) }
        if (chosen == null) Text(if (x.chosen >= 0) "Your last answer: ${'A' + x.chosen}. Try again." else "Choose an answer.", fontSize = 12.5.sp, color = Muted)
        else Feedback(chosen == x.a, x.o.getOrNull(x.a).orEmpty(), "The answer is ",
            (if (vm.savedMode) (if (chosen == x.a) "" else "Added to Restudy. ") else if (chosen == x.a) "Removed from Restudy. " else "It stays in Restudy. ") + x.e)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!x.s.isNullOrBlank()) SmallButton("📖 View in book", Blue, onClick = onBook)
            if (HowToSolve.isMath(x.q, x.o, x.s)) SmallButton("🧮 How to solve", Color(0xFF047857)) { vm.openSolve(SolveItem(x.q, x.o, x.a, x.e)) }
            if (vm.savedMode) SmallButton(if (vm.isBm(x.key)) "🔖 Remove bookmark" else "🔖 Bookmark again", Color(0xFF6D28D9)) { vm.toggleBm(x) }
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
        "اردو " + if (vm.urOn) "ⓧ" else "＋", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (vm.urOn) Color.White else pp,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (vm.urOn) pp else lerp(Color.White, pp, .1f))
            .border(1.dp, lerp(Color.White, pp, .35f), RoundedCornerShape(50)).clickable { vm.toggleUrdu() }.padding(horizontal = 12.dp, vertical = 4.dp),
    )
    if (vm.urOn) {
        val u = vm.urduOf(text, given)
        val shown = u.ifBlank { if (vm.urMap == null) "اردو ترجمہ لوڈ ہو رہا ہے…" else "اس سوال کا اردو ترجمہ جلد شامل کیا جائے گا۔" }
        Text(
            PrepText.rich(shown), fontSize = if (u.isBlank()) 13.sp else 15.sp, color = if (u.isBlank()) Muted else Color(0xFF334155),
            style = TextStyle(textDirection = TextDirection.Rtl), lineHeight = 24.sp,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFFF8FAFC)).padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

/** "English ＋/ⓧ" under a course question shown in Urdu: the original English (the same on/off setting as the اردو pill) */
@Composable
private fun EnglishPill(vm: PastPrepViewModel, english: String, pp: Color) {
    Text(
        "English " + if (vm.urOn) "\u24E7" else "\uFF0B", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (vm.urOn) Color.White else pp,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (vm.urOn) pp else lerp(Color.White, pp, .1f))
            .border(1.dp, lerp(Color.White, pp, .35f), RoundedCornerShape(50)).clickable { vm.toggleUrdu() }.padding(horizontal = 12.dp, vertical = 4.dp),
    )
    if (vm.urOn) QText(english, 14, false, Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFFF8FAFC)).padding(horizontal = 10.dp, vertical = 6.dp), Color(0xFF334155))
}

@Composable
private fun Empty(text: String) {
    Text(text, fontSize = 14.sp, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(24.dp))
}
