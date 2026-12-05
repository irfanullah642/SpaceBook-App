package pk.wantuch.spacebook.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import pk.wantuch.spacebook.ui.mascot.mascotGaze
import pk.wantuch.spacebook.ui.mascot.mascotTarget
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.rememberDrawerState
import kotlinx.coroutines.launch
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.wantuch.spacebook.ui.home.ReferenceBrandHeader
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pk.wantuch.spacebook.ui.auth.AuthScreen
import pk.wantuch.spacebook.ui.components.SbIcons
import pk.wantuch.spacebook.ui.home.HomeActions
import pk.wantuch.spacebook.ui.home.HomeScreen
import pk.wantuch.spacebook.ui.library.LibraryScreen
import pk.wantuch.spacebook.ui.library.SearchScreen
import pk.wantuch.spacebook.ui.library.SubjectScreen
import pk.wantuch.spacebook.ui.me.MeScreen
import pk.wantuch.spacebook.ui.me.SavedScreen
import pk.wantuch.spacebook.ui.me.SettingsScreen
import pk.wantuch.spacebook.ui.offline.OfflineScreen
import pk.wantuch.spacebook.ui.play.QuizScreen
import pk.wantuch.spacebook.ui.play.ReelsScreen
import pk.wantuch.spacebook.ui.practice.PracticeScreen
import pk.wantuch.spacebook.ui.practice.testprep.TestPrepMainScreen
import pk.wantuch.spacebook.ui.reader.ReaderScreen
import pk.wantuch.spacebook.ui.web.FeatureScreen

object Routes {
    /** Home: the Study & Test Hub (ui/home/HubScreen.kt) */
    const val HOME = "home"
    /** the old Home (class Stories, News Feed / My Stats / Project Stats), now the "News Feed" tab */
    const val FEED = "feed"
    const val LIBRARY = "library"
    /** SpaceBook 2.0: the learning path of the learner's class and subject (ui/learn) */
    const val LEARN = "learn"
    /** the weekly league (ui/league) */
    const val LEAGUE = "league"
    /** the streak screen (ui/streak) */
    const val STREAK = "streak"
    const val ACHIEVEMENTS = "achievements"
    const val CHALLENGE = "challenge"
    const val LIVE = "live"
    const val LEAGUE_PLAN = "league-plan"
    /** the WhatsApp message a young learner sends a parent (ui/plans/AskParentScreen) */
    const val PARENT = "parent"
    const val PRACTICE = "practice"
    /** SpaceBook 2.0: the Prep tab, a Duolingo-style path for each test (ui/prep); the old Tests screens are in the drawer as "Papers and tests" */
    const val PREP = "prep"
    const val TEST_PREP = "test-prep"
    /** a deep link into the old Tests screen: ONE section of ONE test (and one paper), Back returns to the caller (domain/model/TestLink.kt) */
    const val TEST_FOCUS = pk.wantuch.spacebook.domain.model.TestLink.PATTERN
    /** the learner's private downloads: papers and chapter PDFs kept inside the app (ui/downloads) */
    const val DOWNLOADS = "downloads"
    const val DOWNLOAD_VIEW = "download-view/{id}"
    const val PLAN = "plan"
    const val ME = "me"
    const val AUTH = "auth"
    /** the sign-in screen opened on "Create account" (from the last onboarding screen) */
    const val AUTH_SIGNUP = "auth-signup"
    /** the first-run tour (ui/onboarding): shown once before the sign-in screen */
    const val ONBOARDING = "onboarding"
    const val SEARCH = "search"
    const val SAVED = "saved"
    const val SETTINGS = "settings"
    const val PRIVACY = "privacy"
    const val CONTACT = "contact"
    const val TERMS = "terms"
    const val ABOUT = "about"
    const val AFFILIATE = "affiliate"
    /** Home > Jobs (the website's Jobs feed on /jobs/app); the old News Feed screen (FEED) is kept for My Stats / Project Stats */
    const val JOBS = "jobs"
    const val QUIZ = "quiz"
    const val REELS = "reels"
    const val OFFLINE = "offline"
    const val SUBJECT = "subject/{id}"
    const val READER = "reader/{id}/{chapter}/{page}?tab={tab}"
    const val WEB = "web/{page}/{title}"
    /** the app's own Google Play plans screen (ui/plans); cls / subject: the class or subject already chosen */
    const val PLANS = "plans?cls={cls}&subject={subject}&plan={plan}"

    /** the test section as its own screen; an argument the scheme does not allow opens the full Tests screen instead */
    fun testFocus(test: String, section: String, paper: String = "") = pk.wantuch.spacebook.domain.model.TestLink.route(test, section, paper) ?: TEST_PREP
    fun downloadView(id: String) = "download-view/${Uri.encode(id)}"
    fun subject(id: String) = "subject/${Uri.encode(id)}"
    fun reader(id: String, chapter: Int, page: Int = 0, tab: String = "") = "reader/${Uri.encode(id)}/$chapter/$page?tab=${Uri.encode(tab)}"
    fun web(page: String, title: String) = "web/${Uri.encode(page)}/${Uri.encode(title)}"
    fun plans(cls: String = "", subject: String = "", plan: String = "") = "plans?cls=${Uri.encode(cls)}&subject=${Uri.encode(subject)}&plan=${Uri.encode(plan)}"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

/**
 * The main screens, which carry the top bar (menu, logo, search, profile) and fill the space under it. The bottom bar has Home, Books, Tests,
 * Study Plan and Ask AI; everything else is in the drawer (ui/AppDrawer.kt) or behind the profile picture (Me).
 */
private val tabs = listOf(
    Tab(Routes.HOME, "Home", SbIcons.Home),
    Tab(Routes.LIBRARY, "Library", SbIcons.Library),
    Tab(Routes.PREP, "Prep", SbIcons.TestsPreps),
    Tab(Routes.PRACTICE, "Tests", SbIcons.TestsPreps),   // was "Practice" (Irfan, 2026-11-22)
    Tab(Routes.PLAN, "Study Plan", SbIcons.StudyPlan),
    Tab(Routes.LEARN, "Learn", SbIcons.Learn),
    Tab(Routes.LEAGUE, "League", SbIcons.League),
    Tab(Routes.ME, "Me", SbIcons.User),
)

@Composable
fun AppNav(app: AppViewModel, nav: NavHostController = rememberNavController(), openRequest: String? = null, onOpenHandled: () -> Unit = {}) {
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val profile by app.state.collectAsStateWithLifecycle()
    val showBar = tabs.any { it.route == route } || route == Routes.FEED || route == Routes.JOBS    // The bottom bar (with Ask AI and Report) is on every screen except a book being read (its own bar has both), the sign-in screen,
    // the quiz games, the plans/payment and account pages, the legal pages and the assistant's own page.
    val webPage = backStack?.arguments?.getString("page").orEmpty()
    // which screen is open, for the admin dashboard's "What people use" (AppViewModel.trackScreen → api/billing.php?action=ping)
    val openSubject = backStack?.arguments?.getString("id").orEmpty()
    androidx.compose.runtime.LaunchedEffect(route, webPage, openSubject) { app.trackScreen(route, webPage, openSubject) }
    // the mascot (ui/mascot): wired once to the learner's play state and the network, and told which screen is open
    pk.wantuch.spacebook.ui.mascot.MascotBinder()
    androidx.compose.runtime.LaunchedEffect(route, webPage) { pk.wantuch.spacebook.ui.mascot.MascotHub.setScreen(pk.wantuch.spacebook.ui.mascot.mascotScreenFor(route, webPage)) }
    val barHere = showBar || (route != null && !pk.wantuch.spacebook.ui.practice.testprep.TestWorkspace.on && route !in setOf(Routes.READER, Routes.TEST_FOCUS, Routes.DOWNLOAD_VIEW, Routes.AUTH, Routes.AUTH_SIGNUP, Routes.ONBOARDING, Routes.QUIZ, Routes.REELS, Routes.PRIVACY, Routes.TERMS, Routes.CONTACT, Routes.ABOUT, Routes.PLANS, Routes.AFFILIATE) &&
        !(route == Routes.WEB && (webPage == "assistant" || webPage.startsWith("plans") || webPage == "my-plans" || webPage == "account")))

    fun go(r: String) = nav.navigate(r) { launchSingleTop = true }
    /** where League sends the learner: plans of their class, the parent message, the plan page, a subject's chapters, Tests Prep */
    fun leagueLinks() = pk.wantuch.spacebook.ui.live.LeagueLinks(
        onPlans = { go(Routes.plans(cls = app.state.value.classId)) }, onParent = { go(Routes.PARENT) }, onManifest = { go(Routes.LEAGUE_PLAN) },
        onSubject = { go("subject/$it") }, onPrep = { go(Routes.PREP) },
    )
    // SpaceBook 2.0: a locked chapter first shows what a plan opens (UnlockDialog); "Earn with SpaceBook" is for adults only (EarnGate)
    var unlock by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<pk.wantuch.spacebook.ui.plans.UnlockTarget?>(null) }
    var adultAsk by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val appContext = androidx.compose.ui.platform.LocalContext.current
    fun openEarn() { if (pk.wantuch.spacebook.ui.affiliate.EarnGate.confirmed(appContext)) go(Routes.AFFILIATE) else adultAsk = true }
    /** Chapter 1 of every subject is free; a later chapter without a plan opens the app's Plans screen (Google Play) instead of the reader. */
    var pendingOpen by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<List<Any>?>(null) }
    fun openReader(id: String, chapter: Int, page: Int = 0, tab: String = "") {
        if (app.canRead(id, chapter)) go(Routes.reader(id, chapter, page, tab))
        else {
            pendingOpen = listOf(id, chapter, page, tab)
            unlock = pk.wantuch.spacebook.ui.plans.UnlockTarget(id, chapter, app.catalog.value?.subject(id)?.chapters?.getOrNull(chapter)?.t.orEmpty())
        }
    }
    // the licence key was accepted in the plans window: close it and open the chapter the owner tapped
    val ownerOn by app.ownerPass.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(ownerOn) {
        val p = pendingOpen
        if (ownerOn && p != null) {
            pendingOpen = null
            if (nav.currentBackStackEntry?.destination?.route == Routes.PLANS) nav.popBackStack()
            go(Routes.reader(p[0] as String, p[1] as Int, p[2] as Int, p[3] as String))
        }
    }
    // leaving the plans window any other way forgets the tapped chapter
    androidx.compose.runtime.LaunchedEffect(route) { if (route != null && route != Routes.PLANS) pendingOpen = null }
    // a web page inside the app asked for the plans (js/sb_billing.js of the app → "openPlans"): the app's own Plans screen
    val plansAsk by pk.wantuch.spacebook.billing.PlansRequest.pending.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(plansAsk) {
        // asked from the Tests tab (the test pages): the Test Prep Plan comes first, as it holds all Tests Preps (2026-11-28; it was the Teacher plan)
        val fromTests = route == Routes.PREP || route == Routes.PRACTICE || route?.startsWith(Routes.TEST_PREP) == true || route == Routes.TEST_FOCUS
        plansAsk?.let { go(Routes.plans(it.cls, it.subject, it.plan.ifBlank { if (fromTests) "tests" else "" })); pk.wantuch.spacebook.billing.PlansRequest.handled() }
    }
    // Like the website's landing page: every app start with no account signed in opens the sign-in screen first
    // (Login / Create account / Demo user); "Continue as demo user" goes back to Home. Signed-in users go straight in.
    // the very first start: a plain cover hides Home until the start route is decided, so Home never flashes before the tour
    var coverStart by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(openRequest == null && pk.wantuch.spacebook.ui.onboarding.OnboardingGate.pending(appContext)) }
    androidx.compose.runtime.LaunchedEffect(Unit) { kotlinx.coroutines.delay(4_000); coverStart = false }   // never stay covered if the start-up state does not arrive
    androidx.compose.runtime.LaunchedEffect(route) { if (route == Routes.ONBOARDING || route == Routes.AUTH) coverStart = false }
    androidx.compose.runtime.LaunchedEffect(profile.installId, profile.user == null) {
        if (profile.installId.isNotEmpty() && !StartGate.decided) {
            StartGate.decided = true
            if (profile.user == null && openRequest == null) {
                // the very first start shows the short tour (ui/onboarding) and then the sign-in screen
                if (pk.wantuch.spacebook.ui.onboarding.OnboardingGate.pending(appContext)) go(Routes.ONBOARDING) else go(Routes.AUTH)
            } else coverStart = false
        }
    }
    // the Study Plan page asked for a test's Create plan (FeatureScreen "testPlan"): Tests Preps opens on that test
    androidx.compose.runtime.LaunchedEffect(pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.openForPlan) {
        val t = pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.openForPlan ?: return@LaunchedEffect
        pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.openForPlan = null
        pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.pendingOpen = t
        go(Routes.TEST_PREP)
    }
    // a study reminder was tapped
    androidx.compose.runtime.LaunchedEffect(openRequest) {
        if (openRequest == "plan") go(Routes.web("study-plan", "Study Plan"))
        if (openRequest?.startsWith("sbplan:") == true) {   // a Tests Preps study plan reminder (ui/practice/testprep/StudyPlan.kt)
            pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.pendingOpen = openRequest.removePrefix("sbplan:")
            go(Routes.TEST_PREP)
        }
        if (openRequest != null) onOpenHandled()
    }
    val actions = HomeActions(
        openTestPrep = { _, _ -> go(Routes.TEST_PREP) },
        openPlan = { plan -> go(Routes.web("study-plan:$plan", "Study Plan")) },
        deletePlan = { plan -> go(Routes.web("study-plan-delete:$plan", "Study Plan")) },
        resetWords = { go(Routes.web("words-reset", "My Vocabulary")) },
        startTestPrep = { go(Routes.TEST_PREP) },
        newPlan = { go(Routes.web("study-plan", "Study Plan")) },
        signIn = { go(Routes.AUTH) },
        openProfile = { switchTab(nav, Routes.ME) },
        openGrammar = { lang -> go(Routes.web("grammar-stats:$lang", "Grammar Stats")) },
        openSection = { key -> openSection(nav, key) },
        openClasses = { switchTab(nav, Routes.LIBRARY) },
        openClass = { id -> app.setClass(id); switchTab(nav, Routes.LIBRARY) },
        openPractice = { switchTab(nav, Routes.PREP) },
    )

    // The drawer (menu button of the top bar): what is not a bottom tab. It opens only from the button, not by an edge swipe, so it never
    // fights the swipes inside the screens; once open, a tap outside, the phone's back button or a swipe closes it.
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val drawerScope = androidx.compose.runtime.rememberCoroutineScope()
    val closeDrawer: () -> Unit = { drawerScope.launch { drawerState.close() } }
    val openDrawer: () -> Unit = { drawerScope.launch { drawerState.open() } }
    androidx.activity.compose.BackHandler(enabled = drawerState.isOpen) { closeDrawer() }
    // The rows and their order come from domain DrawerPlan (unit-tested: no row twice, none that is a bottom tab); here each row gets its icon and what it opens.
    fun drawerItem(k: pk.wantuch.spacebook.domain.model.DrawerKey): DrawerItem {
        val label = k.label
        return when (k) {
            pk.wantuch.spacebook.domain.model.DrawerKey.LIBRARY -> DrawerItem(label, SbIcons.Subjects) { go(Routes.LIBRARY) }
            pk.wantuch.spacebook.domain.model.DrawerKey.STUDY_PLAN -> DrawerItem(label, SbIcons.StudyPlan) { go(Routes.PLAN) }
            pk.wantuch.spacebook.domain.model.DrawerKey.JOBS -> DrawerItem(label, SbIcons.Jobs) { go(Routes.JOBS) }
            pk.wantuch.spacebook.domain.model.DrawerKey.TESTS -> DrawerItem(label, SbIcons.TestsPreps) { go(Routes.TEST_PREP) }
            pk.wantuch.spacebook.domain.model.DrawerKey.PAPER_STUDIO -> DrawerItem(label, SbIcons.Papers) { go(Routes.web("papers", "Papers")) }
            pk.wantuch.spacebook.domain.model.DrawerKey.GAMES -> DrawerItem(label, SbIcons.Games) { go(Routes.web("games", "Games")) }
            pk.wantuch.spacebook.domain.model.DrawerKey.SAVED -> DrawerItem(label, SbIcons.Saved) { go(Routes.SAVED) }
            pk.wantuch.spacebook.domain.model.DrawerKey.DOWNLOADS -> DrawerItem(label, SbIcons.Download) { go(Routes.DOWNLOADS) }
            pk.wantuch.spacebook.domain.model.DrawerKey.OFFLINE -> DrawerItem(label, SbIcons.Library) { go(Routes.OFFLINE) }
            pk.wantuch.spacebook.domain.model.DrawerKey.WORD_BANK -> DrawerItem(label, SbIcons.News) { go(Routes.web("word-bank", "Word Bank")) }
            pk.wantuch.spacebook.domain.model.DrawerKey.GRAMMAR -> DrawerItem(label, SbIcons.GrammarStats) { go(Routes.web("grammar-stats", "Grammar Stats")) }
            pk.wantuch.spacebook.domain.model.DrawerKey.MY_STATS -> DrawerItem(label, SbIcons.Stats) { pk.wantuch.spacebook.ui.home.HubLinks.openMyStats(); go(Routes.FEED) }
            pk.wantuch.spacebook.domain.model.DrawerKey.EARN -> DrawerItem(label, SbIcons.Project) { openEarn() }
            pk.wantuch.spacebook.domain.model.DrawerKey.ACCOUNT -> DrawerItem(label, SbIcons.User) { go(Routes.web("account", "My account")) }
            pk.wantuch.spacebook.domain.model.DrawerKey.PLANS -> DrawerItem(label, SbIcons.Terms) { go(Routes.plans()) }
            pk.wantuch.spacebook.domain.model.DrawerKey.SETTINGS -> DrawerItem(label, SbIcons.Settings) { go(Routes.SETTINGS) }
            pk.wantuch.spacebook.domain.model.DrawerKey.REPORT -> DrawerItem(label, SbIcons.Report) { pk.wantuch.spacebook.ui.report.ReportRequests.ask() }
            pk.wantuch.spacebook.domain.model.DrawerKey.CONTACT -> DrawerItem(label, SbIcons.Contact) { go(Routes.CONTACT) }
            pk.wantuch.spacebook.domain.model.DrawerKey.ABOUT -> DrawerItem(label, SbIcons.About) { go(Routes.ABOUT) }
            pk.wantuch.spacebook.domain.model.DrawerKey.PRIVACY -> DrawerItem(label, SbIcons.Privacy) { go(Routes.PRIVACY) }
            pk.wantuch.spacebook.domain.model.DrawerKey.TERMS -> DrawerItem(label, SbIcons.Terms) { go(Routes.TERMS) }
        }
    }
    val drawerSections = pk.wantuch.spacebook.domain.model.DrawerPlan.groups(Features.PAPERS, Features.GAMES).map { g -> DrawerSection(g.title, g.keys.map { drawerItem(it) }) }
    ModalNavigationDrawer(
        modifier = Modifier.mascotGaze(),   // Spaco's eyes follow the finger (it only watches, every touch still goes through)
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            AppDrawer(
                user = profile.user, paid = profile.user?.paid == true || ownerOn, sections = drawerSections,
                onProfile = { switchTab(nav, Routes.ME) }, onSignIn = { go(Routes.AUTH) }, onPlans = { go(Routes.plans()) },
                onSignOut = { app.logout() }, close = closeDrawer, isOpen = drawerState.isOpen, onSearch = { go(Routes.SEARCH) },
            )
        },
    ) {
    Scaffold(
        topBar = {
            // The main screens share one top bar: the menu button (the drawer) and Spaco the mascot, who opens the assistant when tapped.
            // Theme, search and the profile are in the drawer. Tests (PRACTICE) carries its own header.
            if (showBar && route != Routes.PRACTICE) pk.wantuch.spacebook.ui.home.AppTopBar(
                onMenu = openDrawer, onMascot = { pk.wantuch.spacebook.ui.assistant.Assistant.open = true },
            )
        },
        bottomBar = {
            // a dark navy bar with glowing cyan icons (Irfan's Paper Studio mockup, 2026-11-24), now on every screen in the dark look
            val navyBar = !pk.wantuch.spacebook.ui.home.HeaderLook.isLight // the header's look for the whole app (Irfan, 2026-11-24): navy in the dark look, white in the light one
            if (barHere) NavigationBar(
                containerColor = if (navyBar) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.surface, tonalElevation = androidx.compose.ui.unit.Dp(0f),
                modifier = if (navyBar) Modifier.background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(pk.wantuch.spacebook.ui.home.HdrNavyMid, pk.wantuch.spacebook.ui.home.HdrNavyDeep))) else Modifier,
            ) {
                val glow = pk.wantuch.spacebook.ui.home.HdrGlow
                val colors = if (navyBar) NavigationBarItemDefaults.colors(
                    selectedIconColor = androidx.compose.ui.graphics.Color.White, selectedTextColor = glow, indicatorColor = glow.copy(alpha = .28f),
                    unselectedIconColor = glow, unselectedTextColor = pk.wantuch.spacebook.ui.home.HdrSub,
                ) else NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val asking = pk.wantuch.spacebook.ui.assistant.Assistant.open
                // Five tabs: Home, Books, Tests, Study Plan, Ask AI. Report, Me, Jobs and the rest are in the drawer / behind the profile picture.
                // A tab is always a plain step from Home (no saved tab stack comes back), and back from a tab goes to Home.
                fun tab(r: String) = nav.navigate(r) { popUpTo(nav.graph.findStartDestination().id); launchSingleTop = true }
                val onTests = route == Routes.TEST_PREP || route == Routes.PRACTICE || (route == Routes.WEB && (webPage == "test-prep" || webPage.startsWith("tests-preps")))
                val onPlan = route == Routes.PLAN || (route == Routes.WEB && webPage.startsWith("study-plan"))
                NavigationBarItem(
                    selected = !asking && (route == Routes.HOME || route == Routes.FEED),
                    onClick = { tab(Routes.HOME) },
                    icon = { Icon(SbIcons.Home, null) },
                    label = { Text("Home", maxLines = 1) },
                    modifier = Modifier.mascotTarget("tab.home"),
                    colors = colors,
                )
                NavigationBarItem(
                    selected = !asking && (route == Routes.LEARN || route == Routes.LIBRARY),
                    onClick = { tab(Routes.LEARN) },
                    icon = { Icon(SbIcons.Learn, null) },
                    label = { Text("Learn", maxLines = 1) },
                    modifier = Modifier.mascotTarget("tab.learn"),
                    colors = colors,
                )
                NavigationBarItem(
                    selected = !asking && (route == Routes.PREP || onTests),
                    onClick = { tab(Routes.PREP) },
                    icon = { Icon(SbIcons.TestsPreps, null) },
                    label = { Text("Prep", maxLines = 1) },
                    modifier = Modifier.mascotTarget("tab.prep"),
                    colors = colors,
                )
                NavigationBarItem(
                    selected = !asking && route == Routes.LEAGUE,
                    onClick = { tab(Routes.LEAGUE) },
                    icon = { Icon(SbIcons.League, null) },
                    label = { Text("League", maxLines = 1) },
                    modifier = Modifier.mascotTarget("tab.league"),
                    colors = colors,
                )
                NavigationBarItem(
                    selected = asking,
                    onClick = { pk.wantuch.spacebook.ui.assistant.Assistant.open = true },
                    icon = { pk.wantuch.spacebook.ui.mascot.Spaco(pk.wantuch.spacebook.domain.mascot.MascotFace.HAPPY, size = 30.dp, description = null) },
                    label = { Text("Ask Spaco", maxLines = 1) },
                    modifier = Modifier.mascotTarget("tab.ask"),
                    colors = colors,
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        // the full padding applies only to the four main tabs; other pages handle their own top inset
        // Scaffold's padding already holds the status bar and the bottom bar for the four main tabs
        // other screens with the bar get only its height at the bottom (they draw their own top), and the system bar under it is used up
        val barPad = PaddingValues(bottom = pad.calculateBottomPadding())
        // (Swiping between the old top tabs is gone with them: the bottom bar and the drawer replace it, and the screens keep their own swipes.)
        Box(Modifier.fillMaxSize().then(if (showBar) Modifier.padding(pad) else if (barHere) Modifier.padding(barPad).consumeWindowInsets(barPad) else Modifier)) {
            unlock?.let { u ->
                pk.wantuch.spacebook.ui.plans.UnlockDialog(
                    u, onPlans = { unlock = null; go(Routes.plans(app.classOf(u.subjectId), u.subjectId)) }, onParent = { unlock = null; go(Routes.PARENT) }, onDismiss = { unlock = null; pendingOpen = null },
                )
            }
            if (adultAsk) pk.wantuch.spacebook.ui.affiliate.EarnGateDialog(
                onYes = { pk.wantuch.spacebook.ui.affiliate.EarnGate.confirm(appContext); adultAsk = false; go(Routes.AFFILIATE) }, onNo = { adultAsk = false },
            )
            NavHost(nav, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                    pk.wantuch.spacebook.ui.home.HubScreen(app, pk.wantuch.spacebook.ui.home.HubActions(
                        openStudents = { switchTab(nav, Routes.LIBRARY) },
                        openTestPrep = { go(Routes.TEST_PREP) },
                        openClassTests = { pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.pendingSection = "CLASS"; go(Routes.TEST_PREP) },
                        openPastPapers = { pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.pendingSection = "REAL"; go(Routes.TEST_PREP) },
                        openSection = { openSection(nav, it) },
                        openMyStats = { pk.wantuch.spacebook.ui.home.HubLinks.openMyStats(); go(Routes.FEED) },
                        openAffiliate = { openEarn() },
                        openSubject = { go(Routes.subject(it)) },
                        openLearn = { switchTab(nav, Routes.LEARN) },
                        openStreak = { go(Routes.STREAK) },
                        openAchievements = { go(Routes.ACHIEVEMENTS) },
                        openChallenge = { go(Routes.CHALLENGE) },
                        openLive = { go(Routes.LIVE) },
                        openPlans = { go(Routes.plans()) },
                        openLeague = { switchTab(nav, Routes.LEAGUE) },
                        openSignIn = { go(Routes.AUTH) },
                        openPrep = { switchTab(nav, Routes.PREP) },
                        openOffline = { go(Routes.OFFLINE) },
                        openQuiz = { mistakes -> pk.wantuch.spacebook.ui.play.QuizRequest.mistakes = mistakes; go(Routes.QUIZ) },
                        openSubjectQuiz = { id -> pk.wantuch.spacebook.ui.play.QuizRequest.subjectId = id; go(Routes.QUIZ) },
                        openReader = { id, ch, page -> openReader(id, ch, page) },
                    ))
                }
                composable(Routes.FEED) { HomeScreen(app, actions) }
                composable(Routes.JOBS) { pk.wantuch.spacebook.ui.jobs.JobsScreen(app, onBack = { nav.popBackStack() }, onPractise = { switchTab(nav, Routes.PREP) }) }
                composable(Routes.LIBRARY) { pk.wantuch.spacebook.ui.library.LibraryTab(app, onOpenSubject = { go(Routes.subject(it)) }, onSearch = { go(Routes.SEARCH) }, onPlans = { go(Routes.plans(cls = it)) }) }
                composable(Routes.LEARN) { pk.wantuch.spacebook.ui.learn.LearnScreen(app, onOpenChapter = { id, ch -> openReader(id, ch) }, onQuiz = { id -> pk.wantuch.spacebook.ui.play.QuizRequest.subjectId = id; go(Routes.QUIZ) }, onLibrary = { go(Routes.LIBRARY) }) }
                composable(Routes.STREAK) { pk.wantuch.spacebook.ui.streak.StreakScreen(onBack = { nav.popBackStack() }, onAchievements = { go(Routes.ACHIEVEMENTS) }) }
                composable(Routes.ACHIEVEMENTS) {
                    val cat by app.catalog.collectAsStateWithLifecycle()
                    pk.wantuch.spacebook.ui.streak.AchievementsScreen(onBack = { nav.popBackStack() }, nameOf = { id -> cat?.classes?.flatMap { it.subjects }?.firstOrNull { it.id == id }?.name ?: id })
                }
                composable(Routes.LIVE) {
                    val cat by app.catalog.collectAsStateWithLifecycle()
                    pk.wantuch.spacebook.ui.live.LiveScreen(onBack = { nav.popBackStack() }, links = leagueLinks(), nameOf = { id -> cat?.classes?.flatMap { it.subjects }?.firstOrNull { it.id == id }?.name ?: id })
                }
                composable(Routes.LEAGUE_PLAN) { pk.wantuch.spacebook.ui.live.LeaguePlanScreen(onBack = { nav.popBackStack() }, links = leagueLinks()) }
                composable(Routes.CHALLENGE) { pk.wantuch.spacebook.ui.streak.ChallengeScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.LEAGUE) { pk.wantuch.spacebook.ui.league.LeagueScreen(app, onSignIn = { go(Routes.AUTH) }, onLive = { go(Routes.LIVE) }) }
                composable(Routes.PREP) {
                    val prepEnt by app.entitlements.collectAsStateWithLifecycle()
                    pk.wantuch.spacebook.ui.prep.PrepScreen(
                        paid = prepEnt.access.prep,
                        onOpenChapter = { id, ch -> openReader(id, ch) },
                        onQuiz = { go(Routes.QUIZ) },
                        onWords = { go(Routes.web("word-bank", "Word Bank")) },
                        onPapers = { go(Routes.TEST_PREP) },
                        onPaper = { t, s, p -> go(Routes.testFocus(t, s, p)) },
                        onStreak = { go(Routes.STREAK) },
                        onUnlock = { go(Routes.plans(plan = "tests")) },
                    )
                }
                composable(Routes.PRACTICE) { PracticeScreen(onOpen = { page, title -> if (page == "test-prep" || page == "tests-preps" || page.startsWith("tests-preps")) go(Routes.TEST_PREP) else go(Routes.web(page, title)) }) }
                composable(Routes.TEST_PREP) { TestPrepMainScreen(onBack = { nav.popBackStack() }, onOpenBook = { s, c -> openReader(s, c) }, wordBank = { FeatureScreen(app, "word-bank", "Word Bank", onBack = null, onSignIn = { go(Routes.AUTH) }, onOpenOffline = { go(Routes.OFFLINE) }, embedded = true) }) }
                composable(
                    Routes.TEST_FOCUS,
                    listOf("test", "section", "paper").map { n -> navArgument(n) { type = NavType.StringType; defaultValue = "" } },
                ) { e ->
                    pk.wantuch.spacebook.ui.practice.testprep.TestFocusScreen(
                        test = e.arguments?.getString("test").orEmpty(), section = e.arguments?.getString("section").orEmpty(), paper = e.arguments?.getString("paper").orEmpty(),
                        onBack = { nav.popBackStack() }, onOpenBook = { s, c -> openReader(s, c) },
                    )
                }
                composable(Routes.DOWNLOADS) { pk.wantuch.spacebook.ui.downloads.DownloadsScreen(onBack = { nav.popBackStack() }, onOpen = { go(Routes.downloadView(it)) }, onOpenOffline = { go(Routes.OFFLINE) }) }
                composable(Routes.DOWNLOAD_VIEW, listOf(navArgument("id") { type = NavType.StringType })) { e ->
                    pk.wantuch.spacebook.ui.downloads.DownloadViewScreen(e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
                }
                composable(Routes.PLAN) { FeatureScreen(app, "study-plan", "Study Plan", onBack = null, onSignIn = { go(Routes.AUTH) }, onOpenOffline = { go(Routes.OFFLINE) }) }
                composable(Routes.ME) { MeScreen(app, onSignIn = { go(Routes.AUTH) }, onSaved = { go(Routes.SAVED) }, onSettings = { go(Routes.SETTINGS) }, onOffline = { go(Routes.OFFLINE) }, onAccount = { go(Routes.web("account", "My account")) }, onPlans = { go(Routes.plans()) }, onMyPlans = { go(Routes.plans()) }, onPrivacy = { go(Routes.PRIVACY) }, onTerms = { go(Routes.TERMS) }, onContact = { go(Routes.CONTACT) }, onAbout = { go(Routes.ABOUT) }, onAffiliate = { go(Routes.AFFILIATE) }) }
                composable(Routes.PARENT) { pk.wantuch.spacebook.ui.plans.AskParentScreen(app, onBack = { nav.popBackStack() }) }
                composable(Routes.AFFILIATE) { pk.wantuch.spacebook.ui.affiliate.AffiliateScreen(app, onBack = { nav.popBackStack() }) }
                composable(
                    Routes.PLANS,
                    listOf("cls", "subject", "plan").map { n -> navArgument(n) { type = NavType.StringType; defaultValue = "" } },
                ) { e ->
                    pk.wantuch.spacebook.ui.plans.PlansScreen(
                        app, startClass = e.arguments?.getString("cls").orEmpty(), startSubject = e.arguments?.getString("subject").orEmpty(),
                        startPlan = e.arguments?.getString("plan").orEmpty(), onBack = { nav.popBackStack() }, onSignIn = { go(Routes.AUTH) },
                    )
                }
                composable(Routes.AUTH) { AuthScreen(onDone = { nav.popBackStack() }, onBack = { nav.popBackStack() }) }
                composable(Routes.AUTH_SIGNUP) { AuthScreen(onDone = { nav.popBackStack() }, onBack = { nav.popBackStack() }, startTab = 1) }
                composable(Routes.ONBOARDING) {
                    // the tour ends on the sign-in screen (Skip and "I already have an account") or on Create account; it is never shown again
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    fun finish(to: String) { pk.wantuch.spacebook.ui.onboarding.OnboardingGate.done(ctx); nav.navigate(to) { popUpTo(Routes.ONBOARDING) { inclusive = true }; launchSingleTop = true } }
                    pk.wantuch.spacebook.ui.onboarding.OnboardingScreen(onLogin = { finish(Routes.AUTH) }, onSignup = { finish(Routes.AUTH_SIGNUP) })
                }
                composable(Routes.SEARCH) {
                    SearchScreen(app, onBack = { nav.popBackStack() }, onOpen = { subject, chapter -> openReader(subject, chapter) })
                }
                composable(Routes.SAVED) { SavedScreen(app, onBack = { nav.popBackStack() }, onOpen = { s, c, p, t -> openReader(s, c, p, t) }) }
                composable(Routes.SETTINGS) { SettingsScreen(app, onBack = { nav.popBackStack() }) }
                composable(Routes.PRIVACY) { pk.wantuch.spacebook.ui.legal.PrivacyScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.CONTACT) { pk.wantuch.spacebook.ui.legal.ContactScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.TERMS) { pk.wantuch.spacebook.ui.legal.TermsScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.ABOUT) { pk.wantuch.spacebook.ui.legal.AboutScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.QUIZ) { QuizScreen(onBack = { nav.popBackStack() }, onReels = { nav.popBackStack(); go(Routes.REELS) }, onHome = { switchTab(nav, Routes.HOME) }) }
                composable(Routes.REELS) { ReelsScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.OFFLINE) { OfflineScreen(onBack = { nav.popBackStack() }, canDownload = { sid -> app.canRead(sid, 9999) }, onBuy = { go(Routes.plans()) }) }
                composable(Routes.SUBJECT, listOf(navArgument("id") { type = NavType.StringType })) { e ->
                    val id = e.arguments?.getString("id").orEmpty()
                    SubjectScreen(app, id, onBack = { nav.popBackStack() }, onOpenChapter = { ch, tab -> openReader(id, ch, 0, tab) }, onPlans = { go(Routes.plans(cls = app.classOf(id))) })
                }
                composable(
                    Routes.READER,
                    listOf(
                        navArgument("id") { type = NavType.StringType },
                        navArgument("chapter") { type = NavType.IntType },
                        navArgument("page") { type = NavType.IntType },
                        navArgument("tab") { type = NavType.StringType; defaultValue = "" },
                    ),
                ) { e ->
                    ReaderScreen(
                        app, subjectId = e.arguments?.getString("id").orEmpty(),
                        startChapter = e.arguments?.getInt("chapter") ?: 0, startPage = e.arguments?.getInt("page") ?: 0, startTab = e.arguments?.getString("tab").orEmpty(),
                        onBack = { nav.popBackStack() }, onSignIn = { go(Routes.AUTH) }, onOpenOffline = { go(Routes.OFFLINE) },
                    )
                }
                composable(Routes.WEB, listOf(navArgument("page") { type = NavType.StringType }, navArgument("title") { type = NavType.StringType })) { e ->
                    val page = e.arguments?.getString("page").orEmpty()
                    val title = e.arguments?.getString("title").orEmpty()
                    if (page == "test-prep" || page == "tests-preps" || page.startsWith("tests-preps")) {
                        TestPrepMainScreen(onBack = { nav.popBackStack() }, onOpenBook = { s, c -> openReader(s, c) }, wordBank = { FeatureScreen(app, "word-bank", "Word Bank", onBack = null, onSignIn = { go(Routes.AUTH) }, onOpenOffline = { go(Routes.OFFLINE) }, embedded = true) })
                    } else if (page.startsWith("plans") || page == "my-plans") { // never the website's payment window in the app
                        val p = page.split(':')
                        pk.wantuch.spacebook.ui.plans.PlansScreen(app, startClass = p.getOrElse(1) { "" }, startSubject = p.getOrElse(2) { "" }, startPlan = "",
                            onBack = { nav.popBackStack() }, onSignIn = { go(Routes.AUTH) })
                    } else {
                        FeatureScreen(app, page, title, onBack = { nav.popBackStack() }, onSignIn = { go(Routes.AUTH) }, onOpenOffline = { go(Routes.OFFLINE) },
                            onHome = if (page == "papers") ({ switchTab(nav, Routes.HOME) }) else null)
                    }
                }
            }
        }
    }
    } // ModalNavigationDrawer
    if (coverStart && route != Routes.ONBOARDING) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    // over the screens that have no top bar (quiz, reader, downloads ...) Spaco shows a small bubble for a few seconds; it never takes a tap
    if (!(showBar && route != Routes.PRACTICE) && route != Routes.AUTH && route != Routes.AUTH_SIGNUP && route != Routes.ONBOARDING && !pk.wantuch.spacebook.ui.assistant.Assistant.open) {
        Box(Modifier.fillMaxSize()) {
            // on the quiz the title and the score sit at the top, so Spaco's bubble goes to the bottom there
            if (route == Routes.QUIZ) pk.wantuch.spacebook.ui.mascot.MascotToast(Modifier.align(androidx.compose.ui.Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp))
            else pk.wantuch.spacebook.ui.mascot.MascotToast(Modifier.align(androidx.compose.ui.Alignment.TopCenter))
        }
    }
    // the one living Spaco over the whole app (the top bar slot, the guide flights, the speech bubble); it draws nothing where there is no bar
    androidx.compose.runtime.LaunchedEffect(pk.wantuch.spacebook.ui.assistant.Assistant.open) { pk.wantuch.spacebook.ui.mascot.MascotStage.blocked = pk.wantuch.spacebook.ui.assistant.Assistant.open }
    pk.wantuch.spacebook.ui.mascot.MascotOverlay()
    Nudges.Host(app, profile.user, paid = profile.user?.paid == true || ownerOn, browsing = showBar, onPlans = { go(Routes.plans()) })
    if (pk.wantuch.spacebook.ui.assistant.Assistant.open) {
        pk.wantuch.spacebook.ui.assistant.AssistantSheet(
            app, onDismiss = { pk.wantuch.spacebook.ui.assistant.Assistant.open = false },
            onSignIn = { go(Routes.AUTH) }, onOpenOffline = { go(Routes.OFFLINE) },
        )
    }
}

private fun switchTab(nav: NavHostController, route: String) {
    nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** A part of the app by the website's page name (the header's tabs and Home's shortcuts); each opens the app's own screen for it. */
private fun openSection(nav: NavHostController, key: String) {
    fun go(r: String) = nav.navigate(r) { launchSingleTop = true }
    if (!Features.on(key)) { switchTab(nav, Routes.HOME); return } // Papers and Games are switched off for now (ui/Features.kt)
    when (key) {
        "hub" -> switchTab(nav, Routes.HOME)
        "home" -> nav.navigate(Routes.JOBS) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true }
        "subjects" -> switchTab(nav, Routes.LIBRARY)
        "tests-preps" -> go(Routes.TEST_PREP)
        "saved" -> go(Routes.SAVED)
        "papers" -> go(Routes.web("papers", "Papers"))
        "create-test" -> switchTab(nav, Routes.HOME) // Create Test was removed (Irfan, 2026-11-24): an old link opens Home
        "assistant" -> pk.wantuch.spacebook.ui.assistant.Assistant.open = true // the sheet over the current screen, as on the website
        "study-plan" -> go(Routes.web("study-plan", "Study Plan"))
        "games" -> go(Routes.web("games", "Games"))
        "grammar-stats" -> go(Routes.web("grammar-stats", "Grammar Stats"))
        "word-bank" -> go(Routes.web("word-bank", "Word Bank"))
    }
}

/** Once per app start (process): whether the start-up sign-in screen was already decided (see AppNav). */
private object StartGate { @Volatile var decided = false }
