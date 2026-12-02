package pk.wantuch.spacebook.ui.home

import pk.wantuch.spacebook.platform.load
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import pk.wantuch.spacebook.ui.feed.HomeFeedSlot
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.wantuch.spacebook.domain.model.GrammarSummary
import pk.wantuch.spacebook.domain.model.PlanDto
import pk.wantuch.spacebook.domain.model.PrepSnapshot
import pk.wantuch.spacebook.domain.model.ProjectWords
import pk.wantuch.spacebook.domain.model.Catalog
import pk.wantuch.spacebook.domain.model.UserDto
import pk.wantuch.spacebook.expiry.ExpiryGate
import pk.wantuch.spacebook.expiry.LockState
import pk.wantuch.spacebook.ui.AppViewModel
import pk.wantuch.spacebook.ui.feed.FeedTab
import pk.wantuch.spacebook.ui.feed.FeedViewModel
import pk.wantuch.spacebook.ui.components.LoadingPanel
import pk.wantuch.spacebook.ui.components.rememberTimedPercent

/** Where Home can send the student. */
data class HomeActions(
    /** open a test (PST, CT ...) on its tab: "practice" | "mock" | "mistakes" | "history" | "stats" */
    val openTestPrep: (testId: String, tab: String) -> Unit = { _, _ -> },
    val openPlan: (planId: String) -> Unit = {},
    /** delete a plan (Home has already asked the student to confirm) */
    val deletePlan: (planId: String) -> Unit = {},
    /** set the student's word marks (My Vocabulary) back to zero (Home has already asked the student to confirm) */
    val resetWords: () -> Unit = {},
    /** the list of tests to start preparing for another one */
    val startTestPrep: () -> Unit = {},
    val newPlan: () -> Unit = {},
    val signIn: () -> Unit = {},
    /** the Me tab: class, saved pages, settings */
    val openProfile: () -> Unit = {},
    /** the website's Grammar Stats page on one language: "en" | "ur" | "ps" | "ar" */
    val openGrammar: (lang: String) -> Unit = {},
    /** a part of the app by the website's page name: "subjects", "tests-preps", "papers", "create-test", "assistant", "study-plan", "games", "grammar-stats", "saved" */
    val openSection: (key: String) -> Unit = {},
    /** the list of classes and their subjects */
    val openClasses: () -> Unit = {},
    /** one class's subjects */
    val openClass: (classId: String) -> Unit = {},
    /** daily practice */
    val openPractice: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(app: AppViewModel, actions: HomeActions, vm: HomeViewModel = hiltViewModel()) {
    val catalog by app.catalog.collectAsStateWithLifecycle()
    val state by app.state.collectAsStateWithLifecycle()
    val entitlements by app.entitlements.collectAsStateWithLifecycle()
    val prep by vm.prep.collectAsStateWithLifecycle()
    pk.wantuch.spacebook.ui.components.AskNotificationsOnce()
    val statsRefreshing by vm.refreshing.collectAsStateWithLifecycle()
    val feedVm: FeedViewModel = hiltViewModel()
    val feed by feedVm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val projectWords = remember { ProjectWords.load(context) }
    val grammar = remember { GrammarSummary.load(context) }
    // the News Feed is the tab Home opens on
    // the tab the student last opened while the app is running (the website keeps it for the visit)
    var tab by remember { mutableIntStateOf(HomeSession.tab) }
    var gate by remember { mutableStateOf(ExpiryGate.forApp(context).check()) }
    // what was practised on the website while Home was away shows the moment the student comes back
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh(); gate = ExpiryGate.forApp(context).check() }
    // pulling down refreshes what the open tab shows: the feed's posts, or the statistics
    val onFeed = tab == TAB_FEED
    PullToRefreshBox(
        isRefreshing = if (onFeed) feed.refreshing else statsRefreshing,
        onRefresh = if (onFeed) feedVm::refresh else vm::refresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        HomeContent(
            tab, { tab = it; HomeSession.tab = it }, prep, projectWords, catalog, accountInfo(state.user, state.coins, entitlements.plan, gate), actions,
            nowMillis = System.currentTimeMillis(), grammar = grammar,
            feedContent = { slot -> FeedTab(feedVm, state.user, prep, state.coins, catalog, state.classId, actions.signIn, home = slot) },
        )
    }
}

/** Who the student is, what plan the server says they are on, and when this preview build stops. */
internal fun accountInfo(user: UserDto?, coins: Int, plan: String, gate: LockState): AccountInfo {
    val counting = gate as? LockState.Counting
    return AccountInfo(
        name = user?.name?.takeIf { it.isNotBlank() } ?: if (user != null) "Student" else null,
        subtitle = if (user != null) listOf(user.userType.replaceFirstChar { it.uppercase() }, user.whatsapp).filter { it.isNotBlank() }.joinToString(" · ")
        else "Reading without an account: progress stays on this phone",
        signedIn = user != null, planId = plan, coins = coins,
        previewEnds = counting?.expiresAt ?: 0, previewDaysLeft = counting?.daysLeft ?: 0,
    )
}

/** Everything Home draws, with no view model: the screenshot tests draw it too. */
@Composable
internal fun HomeContent(
    tab: Int, onTab: (Int) -> Unit,
    prep: PrepSnapshot?, projectWords: ProjectWords?, catalog: Catalog?, account: AccountInfo, actions: HomeActions, nowMillis: Long,
    grammar: GrammarSummary? = null,
    mineOpenDefault: Boolean = false,
    /** the News Feed tab (it has a view model, so the screenshot tests pass a stand-in); [HomeFeedSlot] carries Home's parts into its list */
    feedContent: @Composable (HomeFeedSlot) -> Unit = {},
) {
    val context = LocalContext.current
    var toDelete by remember { mutableStateOf<PlanDto?>(null) }
    var toResetWords by remember { mutableStateOf(false) }
    val likes = remember(context) { PostLikes(context) }
    var liked by remember { mutableStateOf(likes.all()) }
    var feedStats by remember { mutableStateOf(HomeSession.feedStats) }
    var projectOpen by rememberSaveable { mutableStateOf(false) }
    var mineOpen by remember(mineOpenDefault) { mutableStateOf(mineOpenDefault) }
    val project = remember(projectWords) { projectPosts(projectWords) }
    val numbers = remember(prep) { prep?.let { MyNumbers.of(it) } }
    val mine = remember(numbers, account.name) { numbers?.let { myPosts(it, account.name ?: "You") }.orEmpty() }
    val onLike: (String) -> Unit = { liked = likes.toggle(it) }
    val onShare: (StatPost) -> Unit = { shareStatPost(context, it) }
    val setFeedStats: (Boolean) -> Unit = { on -> feedStats = on; HomeSession.feedStats = on }
    // as on the website: "Comment" on a SpaceBook post opens the students' posts, where the comments are
    val commentInFeed = { setFeedStats(false) }
    val commentFromTab = { setFeedStats(false); onTab(TAB_FEED) }
    val header: LazyListScope.() -> Unit = {
        item(key = "stories") { StoriesRow(catalog, actions.openClasses, actions.openClass) }
        item(key = "home-tabs") { HomeTabRow(tab, onTab) }
    }
    // room under the last post for the floating Report button
    val list = PaddingValues(bottom = 72.dp)

    val center: @Composable (Modifier) -> Unit = { modifier ->
        Box(modifier) {
            when (tab) {
                TAB_FEED -> feedContent(HomeFeedSlot(header, feedStats, setFeedStats) { statPostItems(project, liked, onLike, commentInFeed, onShare) })
                TAB_PROJECT -> LazyColumn(Modifier.fillMaxSize(), contentPadding = list) {
                    header()
                    item(key = "gap") { Spacer(Modifier.height(8.dp)) }
                    statPostItems(project, liked, onLike, commentFromTab, onShare)
                    item(key = "more") { MoreStatsButton(projectOpen, "📊 Show the detailed statistics (class tables, top words, grammar)") { projectOpen = !projectOpen } }
                    if (projectOpen) item(key = "full") { Column(Modifier.fillMaxWidth().padding(top = 8.dp)) { ProjectStatsTab(projectWords, catalog, grammar, actions.openGrammar) } }
                }
                TAB_ACCOUNT -> LazyColumn(Modifier.fillMaxSize(), contentPadding = list) {
                    header()
                    item(key = "account") { Column(Modifier.fillMaxWidth().padding(top = 6.dp)) { AccountTab(account, prep, actions) } }
                }
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = list) {
                    header()
                    item(key = "gap") { Spacer(Modifier.height(8.dp)) }
                    if (prep == null) item(key = "loading") {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            val pct by rememberTimedPercent(true)
                            LoadingPanel("Loading your progress…", pct, emoji = "📊")
                        }
                    } else {
                        statPostItems(mine, liked, onLike, commentFromTab, onShare)
                        item(key = "more") { MoreStatsButton(mineOpen, "📊 Show the detailed statistics (charts, goal, words learnt)") { mineOpen = !mineOpen } }
                        if (mineOpen) myStatsDetails(prep, projectWords, catalog, actions, nowMillis, onDelete = { toDelete = it }, onResetWords = { toResetWords = true })
                    }
                }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(FbPage)) {
        if (maxWidth >= 840.dp) {
            // the website's desktop layout: shortcuts on the left, the feed in the middle, "Your progress" on the right
            val roomy = maxWidth >= 1100.dp
            Row(Modifier.fillMaxSize()) {
                ShortcutsColumn(account.name ?: "Guest student", actions.openProfile, actions.openSection, Modifier.width(if (roomy) 280.dp else 230.dp).fillMaxHeight())
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) { center(Modifier.widthIn(max = 680.dp).fillMaxSize()) }
                if (numbers != null) ProgressCard(numbers, actions.openPractice, { onTab(TAB_STATS) }, Modifier.padding(12.dp).width(if (roomy) 300.dp else 250.dp))
            }
        } else center(Modifier.fillMaxSize())
    }
    if (toResetWords) {
        val marked = prep?.words?.total ?: 0
        AlertDialog(
            onDismissRequest = { toResetWords = false },
            title = { Text("Reset your vocabulary?") },
            text = { Text("The $marked words you marked Learnt or Knew it will be cleared, and the counts for today, the last 7 days and each language go back to zero. The books and their word lists stay. This cannot be undone.") },
            confirmButton = { TextButton(onClick = { toResetWords = false; actions.resetWords() }) { Text("Reset", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { toResetWords = false }) { Text("Keep them") } },
        )
    }
    toDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete this plan?") },
            text = { Text("“${p.name}” and its progress will be removed. This cannot be undone.") },
            confirmButton = { TextButton(onClick = { toDelete = null; actions.deletePlan(p.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Keep it") } },
        )
    }
}

/** The old My Stats page, now behind "Show the detailed statistics": every test preparation and study plan, with practice and statistics. */
private fun LazyListScope.myStatsDetails(
    prep: PrepSnapshot, projectWords: ProjectWords?, catalog: Catalog?, actions: HomeActions, nowMillis: Long, onDelete: (PlanDto) -> Unit,
    onResetWords: () -> Unit = {},
) {
    item(key = "study-bank") { ReferenceStudyBank(prep) }
    if (prep.isEmpty) item(key = "empty") { EmptyPrep(actions) }
    else {
        item(key = "tests-title") { SectionHeader("Test Preps", "＋ Another test", actions.startTestPrep) }
        if (prep.tests.tests.isEmpty()) item(key = "tests-none") { NothingYet("📝", "No test started yet", "Pick PST, CT, SST or another test and practise MCQs from your books.", "Start a test prep", actions.startTestPrep) }
        items(prep.tests.tests, key = { "t-" + it.id }) { t ->
            TestPrepCard(t, nowMillis, onPractice = { actions.openTestPrep(t.id, "practice") }, onStats = { actions.openTestPrep(t.id, "stats") })
        }

        item(key = "plans-title") { SectionHeader("Study Plans", "＋ New plan", actions.newPlan) }
        if (prep.plans.isEmpty()) item(key = "plans-none") { NothingYet("📅", "No study plan yet", "Make a plan for a class, some subjects or a few chapters, and SpaceBook tells you what to study each day.", "Make a plan", actions.newPlan) }
        items(prep.plans, key = { "p-" + it.id }) { p ->
            PlanCard(p, planLabel(p, catalog), onOpen = { actions.openPlan(p.id) }, onDelete = { onDelete(p) })
        }

        if (prep.tests.recent.isNotEmpty()) {
            item(key = "recent-title") { SectionHeader("Recent practice", null, {}) }
            item(key = "recent") { RecentPractice(prep.tests.recent, nowMillis, onOpen = { actions.openTestPrep(it, "history") }) }
        }
    }
    item(key = "words") { WordsCard(prep.words, projectWords?.project?.all ?: 0, onReset = onResetWords) }
}

/** "Class 6 · all subjects" / "Class 6 · Mathematics · 3 chapters" / "Class 9 · 2 subjects", like the website's own label. */
internal fun planLabel(p: pk.wantuch.spacebook.domain.model.PlanDto, catalog: Catalog?): String {
    val cls = catalog?.cls(p.classId)
    val className = cls?.name ?: pk.wantuch.spacebook.domain.model.prettyClass(p.classId)
    if (p.subjects.isEmpty()) return className
    val allSubjects = cls != null && p.subjects.size == cls.subjects.size &&
        p.subjects.all { sc -> cls.subjects.firstOrNull { it.id == sc.id }?.let { it.chapters.size == sc.chapters } == true }
    return when {
        allSubjects -> "$className · all subjects"
        p.subjects.size == 1 -> {
            val s = cls?.subjects?.firstOrNull { it.id == p.subjects[0].id }
            val ch = p.subjects[0].chapters
            "$className · ${s?.name ?: p.subjects[0].id}" + if (s != null && ch == s.chapters.size) "" else " · $ch chapter${if (ch == 1) "" else "s"}"
        }
        else -> "$className · ${p.subjects.size} subjects"
    }
}
