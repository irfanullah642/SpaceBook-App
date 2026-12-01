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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.wantuch.spacebook.ui.home.ReferenceBrandHeader
import pk.wantuch.spacebook.ui.home.FbTopBar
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
    const val PRACTICE = "practice"
    const val TEST_PREP = "test-prep"
    const val PLAN = "plan"
    const val ME = "me"
    const val AUTH = "auth"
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

    fun subject(id: String) = "subject/${Uri.encode(id)}"
    fun reader(id: String, chapter: Int, page: Int = 0, tab: String = "") = "reader/${Uri.encode(id)}/$chapter/$page?tab=${Uri.encode(tab)}"
    fun web(page: String, title: String) = "web/${Uri.encode(page)}/${Uri.encode(title)}"
    fun plans(cls: String = "", subject: String = "", plan: String = "") = "plans?cls=${Uri.encode(cls)}&subject=${Uri.encode(subject)}&plan=${Uri.encode(plan)}"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    // the line icons of the website's header and bottom bar (ui/components/SbIcons.kt = public/sb-icons.js)
    Tab(Routes.HOME, "Home", SbIcons.Home),
    Tab(Routes.LIBRARY, "Library", SbIcons.Library),
    Tab(Routes.PRACTICE, "Tests", SbIcons.TestsPreps),   // was "Practice" (Irfan, 2026-11-22)
    Tab(Routes.ME, "Me", SbIcons.User),
)

@Composable
fun AppNav(app: AppViewModel, nav: NavHostController = rememberNavController(), openRequest: String? = null, onOpenHandled: () -> Unit = {}) {
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val profile by app.state.collectAsStateWithLifecycle()
    val showBar = tabs.any { it.route == route } || route == Routes.FEED || route == Routes.JOBS
    // The bottom bar (with Ask AI and Report) is on every screen except a book being read (its own bar has both), the sign-in screen,
    // the quiz games, the plans/payment and account pages, the legal pages and the assistant's own page.
    val webPage = backStack?.arguments?.getString("page").orEmpty()
    // which screen is open, for the admin dashboard's "What people use" (AppViewModel.trackScreen → api/billing.php?action=ping)
    val openSubject = backStack?.arguments?.getString("id").orEmpty()
    androidx.compose.runtime.LaunchedEffect(route, webPage, openSubject) { app.trackScreen(route, webPage, openSubject) }
    val barHere = showBar || (route != null && !pk.wantuch.spacebook.ui.practice.testprep.TestWorkspace.on && route !in setOf(Routes.READER, Routes.AUTH, Routes.QUIZ, Routes.REELS, Routes.PRIVACY, Routes.TERMS, Routes.CONTACT, Routes.ABOUT, Routes.PLANS, Routes.AFFILIATE) &&
        !(route == Routes.WEB && (webPage == "assistant" || webPage.startsWith("plans") || webPage == "my-plans" || webPage == "account")))

    fun go(r: String) = nav.navigate(r) { launchSingleTop = true }
    /** Chapter 1 of every subject is free; a later chapter without a plan opens the app's Plans screen (Google Play) instead of the reader. */
    var pendingOpen by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<List<Any>?>(null) }
    fun openReader(id: String, chapter: Int, page: Int = 0, tab: String = "") {
        if (app.canRead(id, chapter)) go(Routes.reader(id, chapter, page, tab))
        else { pendingOpen = listOf(id, chapter, page, tab); go(Routes.plans(app.classOf(id), id)) }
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
        val fromTests = route == Routes.PRACTICE || route?.startsWith(Routes.TEST_PREP) == true
        plansAsk?.let { go(Routes.plans(it.cls, it.subject, it.plan.ifBlank { if (fromTests) "tests" else "" })); pk.wantuch.spacebook.billing.PlansRequest.handled() }
    }
    // Like the website's landing page: every app start with no account signed in opens the sign-in screen first
    // (Login / Create account / Demo user); "Continue as demo user" goes back to Home. Signed-in users go straight in.
    androidx.compose.runtime.LaunchedEffect(profile.installId, profile.user == null) {
        if (profile.installId.isNotEmpty() && !StartGate.decided) {
            StartGate.decided = true
            if (profile.user == null && openRequest == null) go(Routes.AUTH)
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
        openPractice = { switchTab(nav, Routes.PRACTICE) },
    )

    Scaffold(
        topBar = {
            // Library and Practice carry their own logo header (designs 04 and 14)
            // Home: the website's header as a social app's top bar, one icon per part of the app (sb-header-menu.js)
            // the top tab bar is also over Library (Subjects): Home, Library and Tests are no longer in the bottom bar (Irfan, 2026-11-22)
            if (route == Routes.HOME || route == Routes.FEED || route == Routes.JOBS || route == Routes.LIBRARY) FbTopBar(
                active = when (route) { Routes.JOBS -> "home"; Routes.LIBRARY -> "subjects"; else -> "hub" },   // My Stats (FEED) is reached from the Home hub
                onSearch = { go(Routes.SEARCH) }, onSection = { openSection(nav, it) },
            )
            else if (showBar && route != Routes.LIBRARY && route != Routes.PRACTICE) ReferenceBrandHeader(onSearch = { go(Routes.SEARCH) })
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
                // Only Ask AI, Report and Me (Irfan, 2026-11-22): Home, Library and Tests are tabs of the top bar, not shown twice
                NavigationBarItem(
                    selected = asking,
                    onClick = { pk.wantuch.spacebook.ui.assistant.Assistant.open = true },
                    icon = { Icon(SbIcons.Assistant, null) },
                    label = { Text("Ask AI", maxLines = 1) },
                    colors = colors,
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { pk.wantuch.spacebook.ui.report.ReportRequests.ask() },
                    icon = { Icon(SbIcons.Report, null) },
                    label = { Text("Report", maxLines = 1) },
                    colors = colors,
                )
                NavigationBarItem(
                    selected = !asking && route == Routes.ME,
                    onClick = { switchTab(nav, Routes.ME) },
                    icon = { Icon(SbIcons.User, null) },
                    label = { Text("Me", maxLines = 1) },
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
        // Swipe left / right on the app's own main screens = the next / previous top-bar tab (FbHeader.kt SECTION_TABS), in their order.
        // Not on a book being read, the web pages or any other screen; the page's own carousels and page views keep their swipes (TabSwipe.kt).
        val swipeKey = when {
            route == Routes.HOME -> "hub"
            route == Routes.JOBS -> "home"
            route == Routes.LIBRARY -> "subjects"
            route == Routes.TEST_PREP || (route == Routes.WEB && (webPage == "test-prep" || webPage.startsWith("tests-preps"))) -> "tests-preps"
            else -> null
        }
        val onSwipe = androidx.compose.runtime.remember(swipeKey) {
            { dir: Int ->
                val tabsTop = pk.wantuch.spacebook.ui.home.SECTION_TABS
                val i = tabsTop.indexOfFirst { it.key == swipeKey }
                tabsTop.getOrNull(i + dir)?.let { if (i >= 0) swipeTo(nav, it.key) }
                Unit
            }
        }
        Box(Modifier.fillMaxSize().then(if (showBar) Modifier.padding(pad) else if (barHere) Modifier.padding(barPad).consumeWindowInsets(barPad) else Modifier)
            .tabSwipe(swipeKey != null && !pk.wantuch.spacebook.ui.assistant.Assistant.open, onSwipe)) {
            NavHost(nav, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                    pk.wantuch.spacebook.ui.home.HubScreen(app, pk.wantuch.spacebook.ui.home.HubActions(
                        openStudents = { switchTab(nav, Routes.LIBRARY) },
                        openTestPrep = { go(Routes.TEST_PREP) },
                        openSection = { openSection(nav, it) },
                        openMyStats = { pk.wantuch.spacebook.ui.home.HubLinks.openMyStats(); go(Routes.FEED) },
                        openAffiliate = { go(Routes.AFFILIATE) },
                        openSubject = { go(Routes.subject(it)) },
                    ))
                }
                composable(Routes.FEED) { HomeScreen(app, actions) }
                composable(Routes.JOBS) { pk.wantuch.spacebook.ui.jobs.JobsScreen(app, onBack = { nav.popBackStack() }) }
                composable(Routes.LIBRARY) { pk.wantuch.spacebook.ui.library.LibraryTab(app, onOpenSubject = { go(Routes.subject(it)) }, onSearch = { go(Routes.SEARCH) }, onPlans = { go(Routes.plans(cls = it)) }) }
                composable(Routes.PRACTICE) { PracticeScreen(onOpen = { page, title -> if (page == "test-prep" || page == "tests-preps" || page.startsWith("tests-preps")) go(Routes.TEST_PREP) else go(Routes.web(page, title)) }) }
                composable(Routes.TEST_PREP) { TestPrepMainScreen(onBack = { nav.popBackStack() }, onOpenBook = { s, c -> openReader(s, c) }, wordBank = { FeatureScreen(app, "word-bank", "Word Bank", onBack = null, onSignIn = { go(Routes.AUTH) }, onOpenOffline = { go(Routes.OFFLINE) }, embedded = true) }) }
                composable(Routes.PLAN) { FeatureScreen(app, "study-plan", "Study Plan", onBack = null, onSignIn = { go(Routes.AUTH) }, onOpenOffline = { go(Routes.OFFLINE) }) }
                composable(Routes.ME) { MeScreen(app, onSignIn = { go(Routes.AUTH) }, onSaved = { go(Routes.SAVED) }, onSettings = { go(Routes.SETTINGS) }, onOffline = { go(Routes.OFFLINE) }, onAccount = { go(Routes.web("account", "My account")) }, onPlans = { go(Routes.plans()) }, onMyPlans = { go(Routes.plans()) }, onPrivacy = { go(Routes.PRIVACY) }, onTerms = { go(Routes.TERMS) }, onContact = { go(Routes.CONTACT) }, onAbout = { go(Routes.ABOUT) }, onAffiliate = { go(Routes.AFFILIATE) }) }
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
                composable(Routes.SEARCH) {
                    SearchScreen(app, onBack = { nav.popBackStack() }, onOpen = { subject, chapter -> openReader(subject, chapter) })
                }
                composable(Routes.SAVED) { SavedScreen(app, onBack = { nav.popBackStack() }, onOpen = { s, c, p, t -> openReader(s, c, p, t) }) }
                composable(Routes.SETTINGS) { SettingsScreen(app, onBack = { nav.popBackStack() }) }
                composable(Routes.PRIVACY) { pk.wantuch.spacebook.ui.legal.PrivacyScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.CONTACT) { pk.wantuch.spacebook.ui.legal.ContactScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.TERMS) { pk.wantuch.spacebook.ui.legal.TermsScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.ABOUT) { pk.wantuch.spacebook.ui.legal.AboutScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.QUIZ) { QuizScreen(onBack = { nav.popBackStack() }, onReels = { nav.popBackStack(); go(Routes.REELS) }) }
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

/**
 * A swipe between the top-bar tabs: always a plain step from Home (no saved tab stack is restored, so Tests Preps opened earlier on top of
 * Library cannot come back in its place). The web pages (Create Test, Study Plan) open as from the tab bar.
 */
private fun swipeTo(nav: NavHostController, key: String) {
    val r = when (key) { "hub" -> Routes.HOME; "home" -> Routes.JOBS; "subjects" -> Routes.LIBRARY; "tests-preps" -> Routes.TEST_PREP; else -> null }
    if (r == null) { openSection(nav, key); return }
    nav.navigate(r) { popUpTo(nav.graph.findStartDestination().id); launchSingleTop = true }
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
    }
}

/** Once per app start (process): whether the start-up sign-in screen was already decided (see AppNav). */
private object StartGate { @Volatile var decided = false }
