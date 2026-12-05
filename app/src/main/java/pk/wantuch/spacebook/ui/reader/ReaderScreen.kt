package pk.wantuch.spacebook.ui.reader

import pk.wantuch.spacebook.ui.Features
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.Role
import pk.wantuch.spacebook.ui.web.WebPart
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.Bookmark
import pk.wantuch.spacebook.domain.model.cleanTab
import pk.wantuch.spacebook.domain.model.Note
import pk.wantuch.spacebook.domain.model.ReadingPosition
import pk.wantuch.spacebook.domain.model.splitTitle
import pk.wantuch.spacebook.ui.AppViewModel
import pk.wantuch.spacebook.ui.components.EmptyState
import pk.wantuch.spacebook.ui.components.LoadingPanel
import pk.wantuch.spacebook.ui.components.rememberLoadPercent
import pk.wantuch.spacebook.ui.offline.MissingBookPanel
import pk.wantuch.spacebook.ui.offline.ChapterFetchPanel
import pk.wantuch.spacebook.domain.model.ChapterFetch
import pk.wantuch.spacebook.domain.model.Net
import pk.wantuch.spacebook.domain.model.ReaderFetch
import pk.wantuch.spacebook.platform.AutoPrepare
import pk.wantuch.spacebook.platform.NetKind
import pk.wantuch.spacebook.ui.theme.Sb
import pk.wantuch.spacebook.ui.web.SbWebView

private enum class ReaderTab { Read, Games, Notes }

/**
 * A chapter, one page at a time. The page itself is the website's own renderer (same fonts, boxes, diagrams, maths, word and
 * sentence meanings, worked solutions and animations) inside a WebView; everything around it is native.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    app: AppViewModel,
    subjectId: String,
    startChapter: Int,
    startPage: Int,
    startTab: String,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onOpenOffline: () -> Unit,
    vm: ReaderViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val catalog by app.catalog.collectAsStateWithLifecycle()
    val state by app.state.collectAsStateWithLifecycle()
    val subject = catalog?.subject(subjectId)
    val classDto = catalog?.classOf(subjectId)

    val controller = remember(vm) { vm.newController() }
    DisposableEffect(controller) {
        onDispose {
            vm.recycleController(controller)
            pk.wantuch.spacebook.ui.assistant.Assistant.reading = null   // the book is closed: Ask AI elsewhere is not about it
        }
    }
    var chapter by remember { mutableIntStateOf(startChapter) }
    var pendingPage by remember { mutableIntStateOf(startPage) }
    var tab by remember { mutableStateOf(ReaderTab.Read) }
    var showJump by remember { mutableStateOf(false) }
    // the Lessons view over the pages (LessonsView.kt): the section's lessons as cards; a card opens its page (Irfan, 2026-11-24)
    var lessonsOpen by remember { mutableStateOf(false) }
    var lessonList by remember { mutableStateOf<List<WebLesson>?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val web = controller.state
    val chapterDto = subject?.chapters?.getOrNull(chapter)
    val title = splitTitle(chapterDto?.t.orEmpty())
    val isRtlSubject = remember(subjectId, subject?.name, subject?.ur, web.rtl) {
        val sid = subjectId.lowercase()
        val sname = (subject?.name ?: "").lowercase()
        // Explicit English medium subjects are NEVER RTL: Next is ALWAYS on the right (>), Prev on the left (<)
        if (sid.contains("math") || sid.contains("phy") || sid.contains("chem") || 
            sid.contains("bio") || sid.contains("comp") || sid.contains("eng") || 
            sid.contains("stat") || sname.contains("math") || sname.contains("phys") || 
            sname.contains("chem") || sname.contains("bio") || sname.contains("computer") || 
            sname.contains("english") || sname.contains("stat")) {
            return@remember false
        }
        if (web.rtl) return@remember true
        val sur = subject?.ur.orEmpty()
        sid.contains("urdu") || sid.contains("pashto") || sid.contains("arabic") || 
        sid.contains("isl") || sid.contains("mutala") || sid.contains("diniat") || sid.contains("quran") ||
        sid.contains("pak") || sid.contains("civics") || sid.contains("econ") || sid.contains("hpe") ||
        sname.contains("urdu") || sname.contains("pashto") || sname.contains("arabic") ||
        sname.contains("islamic") || sname.contains("islamiat") || sname.contains("quran") ||
        sname.contains("pakistan") || sname.contains("civics") || sname.contains("economics") ||
        sur.contains("اردو") || sur.contains("پښتو") || sur.contains("عربی") || sur.contains("اسلامیات") ||
        sur.contains("قرآن") || sur.contains("پاکستان") || sur.contains("معاشیات") || sur.contains("سوکس")
    }

    // the chapter's place in the book (the number in its call, "selectSubjectChapter('urdu', 4, 'cls9')"): offline_map chapters[] index
    val bookChapter = remember(chapterDto?.o, chapter) { ChapterFetch.bookChapterOf(chapterDto?.o.orEmpty(), chapter) }
    // chapter files already reported missing on this screen (chapterMissing below)
    val reportedMissing = remember(chapter) { mutableSetOf<String>() }
    controller.onAction = { name, detail ->
        when (name) {
            "auth" -> onSignIn()
            // an older page asking to buy: the app's own Google Play plans screen
            "purchase" -> pk.wantuch.spacebook.billing.PlansRequest.open(detail)
            "error" -> scope.launch { snackbar.showSnackbar(detail.ifBlank { "Something went wrong" }) }
            "end" -> if (subject != null && chapter < subject.chapters.lastIndex) scope.launch {
                val r = snackbar.showSnackbar("End of this chapter", "Next chapter", duration = SnackbarDuration.Short)
                if (r == SnackbarResult.ActionPerformed) { chapter += 1; pendingPage = 0 }
            }
            "gamesClosed" -> tab = ReaderTab.Read
            // a file of this chapter could not be read (not on the phone, the website answered 404): say so, with Try again, instead of
            // a page that is silently empty. Once per file per screen; files of other chapters are not this chapter's problem.
            "chapterMissing" -> if (reportedMissing.add(detail)) scope.launch {
                if (vm.isOpenedChapterFile(subjectId, bookChapter, detail)) {
                    val r = snackbar.showSnackbar("Part of this chapter could not be loaded. Check your internet connection.", "Try again", duration = SnackbarDuration.Long)
                    if (r == SnackbarResult.ActionPerformed) { reportedMissing.clear(); controller.reload() }
                }
            }
            "start" -> if (chapter > 0) scope.launch {
                val r = snackbar.showSnackbar("Start of this chapter", "Previous chapter", duration = SnackbarDuration.Short)
                if (r == SnackbarResult.ActionPerformed) { chapter -= 1; pendingPage = 0 }
            }
        }
    }

    // Before anything opens: is this book on the phone? If not, the "not on this phone" panel (Download / Books on this phone) shows at
    // once, instead of a loading bar while the page tries to fetch the book. null = still checking (a fraction of a second, no bar).
    // Books split into chapters (tools/build/split_chapters.cjs) are checked, and downloaded, one chapter at a time: the chapter's place in
    // the book is the number in its call ("selectSubjectChapter('urdu', 4, 'cls9')"), the same one the page opens.
    val finishedDownload by vm.offline.progress.collectAsStateWithLifecycle()
    var preMissing by remember(subjectId, chapter) { mutableStateOf<Long?>(null) }
    var splitBook by remember(subjectId) { mutableStateOf(false) }
    LaunchedEffect(subjectId, bookChapter, finishedDownload?.finished) {
        splitBook = runCatching { vm.hasChapterFiles(subjectId) }.getOrDefault(false)
        preMissing = runCatching { vm.chapterMissingBytes(subjectId, bookChapter) }.getOrNull() ?: 0L
    }
    val notOnPhone = (preMissing ?: 0L) > 0L

    // A chapter that is not stored yet is fetched by itself (domain.model.ChapterFetch decides): a friendly loading panel with progress,
    // never a "download it first" dead end. Mobile data + a big download asks first; offline and failures say so with Try again.
    var net by remember { mutableStateOf(NetKind.current(context)) }
    var tries by remember(subjectId, chapter) { mutableIntStateOf(0) }
    var mobileOk by remember(subjectId, chapter) { mutableStateOf(false) }
    val mine = finishedDownload?.takeIf { it.label == subject?.name }
    val fetchState = ChapterFetch.readerDecision(
        preMissing, net, running = mine != null && !mine.finished, failedNow = mine?.finished == true && mine.failed > 0,
        tries = tries, finishedOk = mine?.finished == true && mine.failed == 0, mobileAllowed = mobileOk,
    )
    fun fetchNow() { subject?.let { tries += 1; vm.downloadChapter(it.id, it.name, bookChapter) } }
    // a finished download of this book from an earlier chapter must not look like this chapter's result
    LaunchedEffect(subjectId, chapter) { if (finishedDownload?.finished == true && finishedDownload?.label == subject?.name) vm.offline.report(null) }
    LaunchedEffect(preMissing) { net = NetKind.current(context) }
    LaunchedEffect(preMissing, net, mobileOk) { if (fetchState == ReaderFetch.Fetch) fetchNow() }
    // offline: look again every few seconds; the chapter starts loading by itself the moment the connection is back
    LaunchedEffect(fetchState == ReaderFetch.Offline) {
        if (fetchState == ReaderFetch.Offline) while (true) {
            kotlinx.coroutines.delay(2500)
            val n = NetKind.current(context)
            if (n != Net.OFFLINE) { net = n; break }
        }
    }
    // while the learner reads, the next chapter is prepared quietly (Wi-Fi, or a small one on mobile data; never when they switched it off)
    LaunchedEffect(controller.ready, preMissing, chapter, subject?.id) {
        val s = subject
        if (controller.ready && preMissing == 0L && s != null && chapter < s.chapters.lastIndex) {
            kotlinx.coroutines.delay(4000)   // the page draws first
            val next = ChapterFetch.bookChapterOf(s.chapters[chapter + 1].o, chapter + 1)
            runCatching { vm.prefetchNext(s.id, next, NetKind.current(context), AutoPrepare.isOn(context)) }
        }
    }

    // open the chapter as soon as the page's bridge is ready (and the book is on the phone), and again whenever the chapter changes
    LaunchedEffect(controller.ready, chapter, subject?.id, preMissing) {
        if (controller.ready && preMissing == 0L && subject != null && chapterDto != null && classDto != null) {
            val saved = vm.position(subjectId)?.takeIf { it.chapterIndex == chapter }
            // a tab picked on the chapter list ("#0" Lessons, "#1" Exercises, "#2" SLOs & MCQs) or the Board centre ("bise") starts at its first page
            // "pdf": the book page's "Download chapters in PDF" opened the chapter on Lessons, and the PDF window comes up over it (below)
            val st = if (startTab == "pdf") "#0" else startTab
            val picked = st.startsWith("#") || st == "bise"
            val resume = if (pendingPage > 0) pendingPage else if (chapter == startChapter && startPage == 0 && !picked) (saved?.page ?: 0) else 0
            val tabToOpen = if (chapter == startChapter && st.isNotBlank()) st else if (chapter == startChapter && startPage == 0) saved?.tab.orEmpty() else ""
            controller.openChapter(classDto.id, subject.id, chapterDto.o, resume, tabToOpen)
            pendingPage = 0
        }
    }
    // opened from "Download chapters in PDF" on the book page: once the chapter is drawn, the website's chapter PDF window (Only Book,
    // Book with Answers, Board SLO based) opens over it; the chosen PDF is saved in the private store (ui/web/PdfSave.kt)
    var pdfAsked by remember(subjectId, startChapter) { mutableStateOf(false) }
    LaunchedEffect(web.ready, controller.loading, chapter) {
        if (startTab == "pdf" && !pdfAsked && chapter == startChapter && web.ready && !controller.loading) {
            kotlinx.coroutines.delay(800)
            pdfAsked = true
            controller.run("window.SBOpenChapterDownloadModal&&SBOpenChapterDownloadModal()")
        }
    }
    // hand the app's sign-in to the page (rewards, plans and tests then belong to the same account)
    LaunchedEffect(controller.ready, state.user?.id, state.device?.id, state.syncOn) {
        val u = state.user; val d = state.device
        if (controller.ready) { if (u != null && d != null) controller.signIn(u, d, state.syncOn) }
    }
    // the book finished downloading while the "not on this phone" panel was up: open it
    LaunchedEffect(finishedDownload?.finished, finishedDownload?.failed) {
        val d = finishedDownload
        // a chapter of a split book was added: the page drops what it built from the chapters it had (the book's page spread), so it reloads
        if (d != null && d.finished && d.failed == 0 && d.label == subject?.name && (controller.missing != null || splitBook)) controller.reload()
    }
    // remember where the student is
    val tabName = cleanTab(web.tab)           // "Lessons", "Exercises" ...: the same text the website stores
    LaunchedEffect(web.page, web.pages, web.tab, chapter, controller.loading) {
        if (subject != null && classDto != null && chapterDto != null && web.ready && !controller.loading) {
            vm.savePosition(ReadingPosition(subject.id, classDto.id, chapter, chapterDto.t, web.page, web.pages, System.currentTimeMillis(), tabName))
        }
    }
    val bookmarked by vm.isBookmarked(subjectId, chapter, tabName, web.page).collectAsStateWithLifecycle(false)
    val notes by vm.notesFor(subjectId, chapter, tabName, web.page).collectAsStateWithLifecycle(emptyList())

    val speaker = rememberSpeaker()
    // Games are the website's arcade (js/sb_arcade.js) opened over the page: the same fifteen games and coins as on the web, made from this page's text
    LaunchedEffect(tab, controller.ready) {
        if (!controller.ready) return@LaunchedEffect
        if (tab == ReaderTab.Games) controller.openGames() else controller.closeGames()
    }
    LaunchedEffect(lessonsOpen, chapter, web.tab, web.pages) {
        if (lessonsOpen) { lessonList = null; controller.lessons { lessonList = it } }
    }
    BackHandler(enabled = lessonsOpen && tab == ReaderTab.Read) { lessonsOpen = false }
    BackHandler(enabled = tab != ReaderTab.Read) { if (tab == ReaderTab.Games) controller.gamesBack() else tab = ReaderTab.Read }
    // the Board centre opened over the chapter: Back returns to the chapter and tab (as its own ← Back does)
    BackHandler(enabled = tab == ReaderTab.Read && web.board) { controller.boardBack() }
    val boardClass = classDto?.id?.let { Regex("^cls(9|10|11|12)$").matches(it) } == true

    var menuOpen by remember { mutableStateOf(false) }
    // Full screen (the Lessons row's button): the phone's status and navigation bars are hidden while the book is open; a swipe from the
    // edge shows them for a moment. They come back when the reader closes.
    var fullScreen by remember { mutableStateOf(false) }
    val hostView = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(fullScreen, hostView) {
        val activity = (context as? android.app.Activity) ?: generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }.filterIsInstance<android.app.Activity>().firstOrNull()
        val ctl = activity?.window?.let { androidx.core.view.WindowCompat.getInsetsController(it, hostView) }
        if (ctl != null) {
            if (fullScreen) {
                ctl.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                ctl.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            } else ctl.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
        onDispose { if (fullScreen) ctl?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars()) }
    }
    val pageLine = listOfNotNull(classDto?.name, subject?.name, title.primary.takeIf { it.isNotBlank() }).joinToString(" · ")

    // The page comes first: no title bar. Back, bookmark, read aloud and "go to page" live in the footer's menu, so the page starts
    // right under the status bar and uses the whole width.
    // The reader is a screen of its own (Irfan, 2026-11-30, as the website's reader bar): its own top bar with Back, the book and chapter and
    // the chapter's tabs. The page's own tab strip is hidden while it is open (the same tabs are pressed from here).
    val hideStripJs = "(function(){var s=document.getElementById('sbrdt-hide');if(!s){s=document.createElement('style');s.id='sbrdt-hide';document.head.appendChild(s);}" +
        "s.textContent='html.sbapp{--sbapp-nav:0px!important}html.sbapp .math-nav-tabs{display:none!important}';})()"
    LaunchedEffect(controller.ready, chapter, web.ready, web.tab, controller.loading) { if (controller.ready) controller.run(hideStripJs) }
    DisposableEffect(controller) { onDispose { controller.run("(function(){var s=document.getElementById('sbrdt-hide');if(s)s.remove();})()") } }
    Scaffold(
        topBar = {
            ReaderTopBar(
                book = subject?.name.orEmpty(),
                line = listOfNotNull(classDto?.name, title.primary.takeIf { it.isNotBlank() }).joinToString(" · "),
                parts = web.parts, showBoard = boardClass, boardOn = web.board,
                onBack = onBack,
                onTab = { p -> tab = ReaderTab.Read; lessonsOpen = false; controller.openPart(p.t, -1) },
                onBoard = { tab = ReaderTab.Read; lessonsOpen = false; if (!web.board) controller.openBoard() },
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
                Row(Modifier.fillMaxWidth().navigationBarsPadding().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    CornerArrow(left = true, isNext = isRtlSubject) { 
                        tab = ReaderTab.Read; lessonsOpen = false
                        if (isRtlSubject) controller.next() else controller.prev() 
                    }
                    Text(
                        "${web.page + 1}/${web.pages.coerceAtLeast(1)}", style = MaterialTheme.typography.labelLarge, maxLines = 1,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Go to a page") { showJump = true }.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        TabButton(tab == ReaderTab.Read && lessonsOpen, "Lessons", Icons.Rounded.GridView) { tab = ReaderTab.Read; lessonsOpen = true }
                        TabButton(tab == ReaderTab.Read && !lessonsOpen, "Pages", Icons.AutoMirrored.Rounded.MenuBook, showLabel = false) { tab = ReaderTab.Read; lessonsOpen = false }
                        if (Features.GAMES) TabButton(tab == ReaderTab.Games, "Games", Icons.Rounded.SportsEsports) { tab = ReaderTab.Games } // switched off for now (ui/Features.kt)
                        TabButton(tab == ReaderTab.Notes, if (notes.isNotEmpty()) "Notes ${notes.size}" else "Notes", Icons.Rounded.Edit) { tab = ReaderTab.Notes }
                        // Ask SpaceBook and Report live in the bars, as on every screen with a bottom bar (no floating buttons over the page)
                        TabButton(pk.wantuch.spacebook.ui.assistant.Assistant.open, "Ask AI", Icons.Rounded.AutoAwesome) {
                            // the chat gets the book and the page on screen, so "make 3 MCQs from this page" needs no class or subject
                            controller.readingContext { pk.wantuch.spacebook.ui.assistant.Assistant.reading = it; pk.wantuch.spacebook.ui.assistant.Assistant.open = true }
                        }
                        TabButton(false, "Report", Icons.Rounded.Flag) { pk.wantuch.spacebook.ui.report.ReportRequests.ask() }
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(44.dp)) { Icon(Icons.Rounded.MoreVert, "More") }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (pageLine.isNotBlank()) {
                                Text(pageLine, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).width(220.dp))
                            }
                            DropdownMenuItem(
                                text = { Text(if (bookmarked) "Remove bookmark" else "Bookmark this page") },
                                leadingIcon = { Icon(if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, null, tint = if (bookmarked) Sb.Pink else MaterialTheme.colorScheme.onSurface) },
                                onClick = {
                                    menuOpen = false
                                    if (subject != null && classDto != null) vm.setBookmark(!bookmarked, Bookmark(subject.id, classDto.id, chapter, tabName, web.page, title.primary, System.currentTimeMillis()))
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (speaker.speaking) "Stop reading" else "Read this page aloud") },
                                leadingIcon = { Icon(if (speaker.speaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp, null) },
                                onClick = { menuOpen = false; if (speaker.speaking) speaker.stop() else controller.pageText { speaker.speak(it) } },
                            )
                            DropdownMenuItem(
                                // the website's chapter Download window (js/sb_chapter_tools.js): Only Book, Book with Answers, Only SLO Based as page-view PDFs
                                text = { Text("Download chapter PDF") },
                                leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, null) },
                                onClick = { menuOpen = false; tab = ReaderTab.Read; controller.run("window.SBOpenChapterDownloadModal&&SBOpenChapterDownloadModal()") },
                            )
                            if (boardClass && !web.board) DropdownMenuItem(
                                // the website's "Board centre ▸" on the BISE strip over a chapter (js/sb_bise.js); the app hides that strip
                                text = { Text("BISE Board centre") },
                                leadingIcon = { Icon(Icons.Rounded.AccountBalance, null) },
                                onClick = { menuOpen = false; tab = ReaderTab.Read; controller.openBoard() },
                            )
                            DropdownMenuItem(
                                text = { Text("Go to page…") },
                                leadingIcon = { Icon(Icons.Rounded.FormatListNumbered, null) },
                                onClick = { menuOpen = false; showJump = true },
                            )
                            DropdownMenuItem(
                                // on a book page the floating Report button would cover the text, so it lives here (ui/report/ReportUi.kt)
                                text = { Text("Report a problem") },
                                leadingIcon = { Icon(Icons.Rounded.Flag, null) },
                                onClick = { menuOpen = false; pk.wantuch.spacebook.ui.report.ReportRequests.ask() },
                            )
                            DropdownMenuItem(
                                text = { Text("Back to the chapters") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) },
                                onClick = { menuOpen = false; onBack() },
                            )
                        }
                    }
                    CornerArrow(left = false, isNext = !isRtlSubject) { 
                        tab = ReaderTab.Read; lessonsOpen = false
                        if (isRtlSubject) controller.prev() else controller.next() 
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            // the page stays alive under the Games / Notes tabs so nothing reloads when the student comes back
            SbWebView(controller, textZoom = state.fontScale, modifier = Modifier.fillMaxSize(), destroyOnDispose = false)
            // the same chapter again (Back, then the same chapter): the recycled page still has it drawn, so it shows at once with no
            // "Opening your book" bar (WebController.shows); the open still runs behind it to set the tab and page
            val alreadyDrawn = controller.shows(classDto?.id, subject?.id, chapterDto?.o)
            val isBookReady = alreadyDrawn || (controller.ready && !controller.loading && web.pages > 0)
            // the chapter has not opened after 45 seconds (a very slow or lost connection while the page fetches the chapter): say so
            // plainly and offer Try again, instead of a loading bar that never moves
            var stalled by remember { mutableStateOf(false) }
            // (not while the page's own question is on screen: it holds the page until it is answered)
            // (and a fresh 45 s each time the page says the open is still at work: a big chapter on a slow phone, controller.busyBeat)
            LaunchedEffect(isBookReady, preMissing, controller.missing, controller.error, controller.jsDialogOpen, controller.busyBeat) {
                stalled = false
                if (!isBookReady && preMissing == 0L && controller.missing == null && controller.error == null && !controller.jsDialogOpen) { kotlinx.coroutines.delay(45_000); stalled = true }
            }
            if (!isBookReady) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .pointerInput(Unit) { detectTapGestures { } },
                    contentAlignment = Alignment.Center
                ) {
                    if (controller.error == null && controller.missing == null && preMissing == 0L) {
                        val pct by rememberLoadPercent(true, controller.pageProgress, controller.ready)
                        LoadingPanel("Opening your book…", pct)
                    }
                }
            }
            if (notOnPhone) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ChapterFetchPanel(
                        state = fetchState, bytes = preMissing ?: 0L, progress = mine,
                        onTryAgain = { tries = 0; fetchNow() },
                        onUseMobile = { mobileOk = true },
                        onOpenOffline = onOpenOffline,
                    )
                }
            } else if (controller.missing != null && controller.error == null) {
                val dl by vm.offline.progress.collectAsStateWithLifecycle()
                var need by remember { mutableStateOf<Long?>(null) }
                LaunchedEffect(subjectId, controller.missing, preMissing) { need = vm.missingBytes(subjectId) }
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MissingBookPanel(
                        bookName = subject?.name, bytesNeeded = need, progress = dl?.takeIf { it.label == subject?.name },
                        onDownload = { subject?.let { vm.downloadBook(it.id, it.name) } }, onOpenOffline = onOpenOffline,
                        // a book split into chapters: "Download this chapter" first (the label is the book's name, so the bar and the
                        // automatic opening when it is done work the same as for a whole book)
                        chapterBytes = preMissing,
                        onDownloadChapter = if (splitBook && notOnPhone) ({ subject?.let { vm.downloadChapter(it.id, it.name, bookChapter) } }) else null,
                    )
                }
            }
            if (stalled && !isBookReady && controller.error == null && controller.missing == null && !notOnPhone) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    EmptyState("📡", "This is taking too long", "We could not open this chapter. Check your internet connection and try again.") {
                        Button(onClick = { stalled = false; controller.reload() }) { Text("Try again") }
                    }
                }
            }
            // a chapter that is not on the phone keeps its Download panel: the page's 40 s "taking too long" (it never started, it waits
            // for the download) is not drawn over it (2026-11-22)
            controller.error?.takeIf { !notOnPhone }?.let { msg ->
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    EmptyState("📡", "No connection", msg) { Button(onClick = controller::reload) { Text("Try again") } }
                }
            }
            AnimatedVisibility(lessonsOpen && tab == ReaderTab.Read && isBookReady, enter = fadeIn(), exit = fadeOut()) {
                LessonsView(
                    lessonList, currentPage = web.page,
                    onPick = { controller.go(it.p); lessonsOpen = false }, onPages = { lessonsOpen = false },
                    // the website's chapter Download window (Only Book, Book with Answers, Only SLO Based PDFs), as the ⋮ menu's "Download chapter PDF"
                    onDownload = { controller.run("window.SBOpenChapterDownloadModal&&SBOpenChapterDownloadModal()") },
                    fullScreen = fullScreen, onFullScreen = { fullScreen = !fullScreen },
                )
            }
            AnimatedVisibility(tab == ReaderTab.Notes, enter = fadeIn(), exit = fadeOut()) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    NotesPanel(notes, onAdd = { text ->
                        if (subject != null && classDto != null) vm.saveNote(Note("", subject.id, classDto.id, chapter, tabName, web.page, title.primary, text, "", false, System.currentTimeMillis()))
                    }, onDelete = vm::deleteNote)
                }
            }
        }
    }

    controller.meaning?.let { m ->
        MeaningSheet(
            m, speaker, onDismiss = controller::dismissMeaning,
            // a sentence can be kept as a highlight: the same item the website's Highlight button saves
            onHighlight = if (m.isWord || subject == null || classDto == null) null else ({
                vm.saveNote(Note("", subject.id, classDto.id, chapter, tabName, web.page, title.primary, "", m.text.take(500), true, System.currentTimeMillis()))
                scope.launch { snackbar.showSnackbar("Highlight saved") }
                controller.dismissMeaning()
            }),
        )
    }
    if (showJump) JumpDialog(web.page, web.pages, web.parts, onDismiss = { showJump = false }, onGo = { controller.go(it); showJump = false },
        onPart = { controller.openPart(it.t, it.s); showJump = false })
}

/** The reader's top bar: Back, the book and chapter, and the chapter's tabs (Lesson, Exercise ... Board centre) as pills. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ReaderTopBar(
    book: String, line: String, parts: List<WebPart>, showBoard: Boolean, boardOn: Boolean,
    onBack: () -> Unit, onTab: (WebPart) -> Unit, onBoard: () -> Unit,
) {
    val tabs = parts.filter { it.s < 0 && !it.tool }
    // the open tab: its own entry is on, or (a tab with sub-parts such as Exercise) one of its sub-parts is
    val openT = parts.firstOrNull { it.on }?.t
    Column(
        Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xFF0A1F5C), Color(0xFF0F3A9A), Color(0xFF1554E0)))).statusBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to the chapters", tint = Color.White) }
            Column(Modifier.weight(1f).padding(start = 2.dp, end = 8.dp)) {
                Text(book.ifBlank { "Chapter" }, color = Color.White, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (line.isNotBlank()) Text(line, color = Color(0xFFBCD0F7), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (tabs.isNotEmpty() || showBoard) androidx.compose.foundation.lazy.LazyRow(
            Modifier.fillMaxWidth().height(46.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            items(tabs, key = { it.t }) { p -> TopTab(p.label, p.t == openT && !boardOn, gold = false) { onTab(p) } }
            if (showBoard) item(key = "board") { TopTab("Board centre", boardOn, gold = true, onClick = onBoard) }
        }
    }
}

@Composable
private fun TopTab(label: String, on: Boolean, gold: Boolean, onClick: () -> Unit) {
    val bg = when { on -> Color(0xFF16A34A); else -> Color.White.copy(alpha = 0.14f) }
    Text(
        label, color = if (gold && !on) Color(0xFFFDE68A) else Color.White, fontSize = 13.sp,
        fontWeight = if (on) androidx.compose.ui.text.font.FontWeight.ExtraBold else androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(bg)
            .border(1.dp, if (on) Color(0xFF86EFAC) else Color.White.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .clickable(role = Role.Tab, onClick = onClick).padding(horizontal = 13.dp, vertical = 8.dp),
    )
}

/** A page-turn button in a corner of the footer. */
@Composable
private fun CornerArrow(left: Boolean, isNext: Boolean = !left, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp).semantics { contentDescription = if (isNext) "Next page" else "Previous page" }) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Icon(
                if (left) Icons.AutoMirrored.Rounded.KeyboardArrowLeft else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                null, Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Read / Games / Notes: an icon in a pill; the chosen one shows its word beside the icon. */
@Composable
private fun TabButton(selected: Boolean, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, showLabel: Boolean = true, onClick: () -> Unit) {
    val tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = if (selected && showLabel) 12.dp else 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = tint)
        // "Pages" is the icon alone (the pill still shows it is chosen; the word stays for TalkBack in the content description)
        if (selected && showLabel) Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, color = tint, modifier = Modifier.padding(start = 5.dp))
    }
}

@Composable
private fun JumpDialog(page: Int, pages: Int, parts: List<pk.wantuch.spacebook.ui.web.WebPart>, onDismiss: () -> Unit, onGo: (Int) -> Unit,
                       onPart: (pk.wantuch.spacebook.ui.web.WebPart) -> Unit) {
    // The chapter's sections (Lessons, each exercise part, MCQs, Short / Long Questions ...) come first, then the pages of the one on screen
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        title = { Text(if (parts.isNotEmpty()) "Contents" else "Go to page") },
        text = {
            LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(parts.size) { i ->
                    val p = parts[i]
                    Text(
                        p.label, style = if (p.s >= 0) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall,
                        color = when { p.on -> MaterialTheme.colorScheme.primary; p.tool -> MaterialTheme.colorScheme.onSurfaceVariant; else -> MaterialTheme.colorScheme.onSurface },
                        modifier = Modifier.fillMaxWidth().clickable { onPart(p) }
                            .padding(vertical = 12.dp).padding(start = if (p.s >= 0) 24.dp else 8.dp, end = 8.dp),
                    )
                }
                if (parts.isNotEmpty() && pages > 1) item {
                    Text("Pages of this section", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, start = 8.dp))
                }
                if (parts.isEmpty() || pages > 1) items(pages.coerceAtLeast(1), key = { "page$it" }) { i ->
                    Text(
                        "Page ${i + 1}", style = MaterialTheme.typography.titleSmall,
                        color = if (i == page) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth().clickable { onGo(i) }.padding(vertical = 12.dp, horizontal = 8.dp),
                    )
                }
            }
        },
    )
}

@Composable
private fun NotesPanel(notes: List<Note>, onAdd: (String) -> Unit, onDelete: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("Notes for this page", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(text, { text = it }, Modifier.weight(1f), placeholder = { Text("Write what you want to remember") }, minLines = 1, maxLines = 4)
            Spacer(Modifier.width(8.dp))
            Button(onClick = { if (text.isNotBlank()) { onAdd(text.trim()); text = "" } }, enabled = text.isNotBlank()) { Text("Save") }
        }
        if (notes.isEmpty()) EmptyState("📝", "No notes yet", "Your notes and highlights follow your account to the website and your other phone.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(notes, key = { it.id }) { n ->
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            if (n.quote.isNotBlank()) Text("“${n.quote}”", style = MaterialTheme.typography.bodyMedium, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (n.text.isNotBlank()) Text(n.text, style = MaterialTheme.typography.bodyLarge)
                        }
                        IconButton(onClick = { onDelete(n.id) }) { Icon(Icons.Rounded.Delete, if (n.isHighlight && n.text.isBlank()) "Delete highlight" else "Delete note") }
                    }
                }
            }
        }
    }
}
