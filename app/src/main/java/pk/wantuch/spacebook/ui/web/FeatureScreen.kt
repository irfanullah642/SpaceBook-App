package pk.wantuch.spacebook.ui.web

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import pk.wantuch.spacebook.ui.components.SbIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.wantuch.spacebook.ui.AppViewModel
import pk.wantuch.spacebook.ui.components.EmptyState
import pk.wantuch.spacebook.ui.components.LoadingPanel
import pk.wantuch.spacebook.ui.components.rememberLoadPercent
import pk.wantuch.spacebook.ui.reader.ReaderViewModel

/**
 * One of the website's own sections (Tests Preps, Papers, Study Plan) shown full screen inside the app, with the
 * website's header and sidebar removed. Rewards, plans and test history are saved to the same account as on the web.
 * @param page the sidebar section: tests-preps | papers | study-plan | subjects | home
 */
@Composable
fun FeatureScreen(app: AppViewModel, page: String, title: String, onBack: (() -> Unit)?, onSignIn: () -> Unit, onOpenOffline: () -> Unit, vm: ReaderViewModel = hiltViewModel(), embedded: Boolean = false, onHome: (() -> Unit)? = null) {
    val state by app.state.collectAsStateWithLifecycle()
    val controller = remember(vm, page) { vm.newController() }
    val context = androidx.compose.ui.platform.LocalContext.current
    // 2026-11-22: the page's own top bars slid away (Start Study scrolled down): the slim Back bar goes with them, and comes back with them
    var barsHidden by remember(page) { mutableStateOf(false) }
    val barH by androidx.compose.animation.core.animateDpAsState(if (barsHidden) 0.dp else 40.dp, androidx.compose.animation.core.tween(250), label = "bar")
    controller.onAction = { name, detail ->
        when (name) {
            "bars" -> barsHidden = detail == "hide"
            // Study Plan's "Make a plan for Test Preps" picked a test (js/sb_study_plan.js): the app's own test screen with its Create plan window
            // a test plan card under "My plans" (js/sb_study_plan.js): "open|study|edit|del:<test>", done by the app's own Tests Preps screens
            "testPlanAct" -> {
                val (act, test) = detail.substringBefore(':') to detail.substringAfter(':', "")
                val sp = pk.wantuch.spacebook.ui.practice.testprep.StudyPlans
                if (test.isNotBlank()) when (act) {
                    "open" -> sp.openForPlan = test
                    "study" -> { sp.pendingStats = test; sp.openForPlan = test }
                    "edit" -> { sp.pendingCreate = test; sp.openForPlan = test }
                    "del" -> sp.delete(context, test)
                }
            }
            "testPlan" -> if (detail.isNotBlank()) { pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.pendingCreate = detail; pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.openForPlan = detail }
            "auth" -> onSignIn()
            // an older page asking to buy: the app's own Google Play plans screen
            "purchase" -> pk.wantuch.spacebook.billing.PlansRequest.open(detail)
            // the plans window (or My plans) was closed: nothing is behind it in the app, so go back
            "plansClosed" -> if (page.startsWith("plans") || page == "my-plans") onBack?.invoke()
            // the account was deleted inside the page: the app forgets this phone's sign-in too
            "signedOut" -> if (page == "account") { app.logout(); android.widget.Toast.makeText(context, "You are signed out.", android.widget.Toast.LENGTH_SHORT).show(); onBack?.invoke() }
            // a job Home asked for (deleting a plan) is finished: say so and go back to Home
            "done" -> { android.widget.Toast.makeText(context, detail, android.widget.Toast.LENGTH_SHORT).show(); onBack?.invoke() }
            "error" -> if (page.startsWith("study-plan-delete") || page == "words-reset") { android.widget.Toast.makeText(context, detail, android.widget.Toast.LENGTH_LONG).show(); onBack?.invoke() }
        }
    }

    LaunchedEffect(controller.ready, page) {
        if (controller.ready) {
            controller.setMode(false)
            // Ask SpaceBook: the book open in the reader behind the sheet, or none (js/sb_tutor.js SBTutor.setReading)
            // and the learner's own class, which Spaco looks in until the child chooses another (SBTutor.setLearnerClass; 0 = none chosen yet)
            if (page == "assistant") controller.run("window.SBTutor&&SBTutor.setLearnerClass&&SBTutor.setLearnerClass(${pk.wantuch.spacebook.domain.model.classNumber(state.classId)})")
            if (page == "assistant") controller.run("window.SBTutor&&SBTutor.setReading&&SBTutor.setReading(${pk.wantuch.spacebook.ui.assistant.Assistant.reading ?: "null"})")
            controller.openFeature(page)
        }
    }
    // the dialog can rename the student: ask the server who is signed in again when leaving it
    if (page == "account") DisposableEffect(Unit) { onDispose { app.refreshUser() } }
    // a payment may have been submitted, or a plan approved meanwhile: ask the server what this person may use now when the plans window is left
    if (page.startsWith("plans") || page == "my-plans") DisposableEffect(Unit) { onDispose { app.refresh() } }
    // the plans may have changed: schedule the reminders again when the student leaves them
    if (page.startsWith("study-plan")) DisposableEffect(Unit) { onDispose { app.refreshReminders() } }
    // Study Plan's "My plans" also lists the Tests Preps plans the app keeps itself (ui/practice/testprep/StudyPlan.kt)
    if (page.startsWith("study-plan")) LaunchedEffect(controller.ready, state.user?.id, pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.version) {
        if (!controller.ready) return@LaunchedEffect
        val sp = pk.wantuch.spacebook.ui.practice.testprep.StudyPlans
        sp.user = state.user?.id?.let { "u$it" } ?: "demo"
        val data = sp.pageJson(context)
        controller.run("(function f(n){var S=window.SBStudyPlan;if(S&&S.setAppTestPlans)S.setAppTestPlans($data);else if(n<80)setTimeout(function(){f(n+1)},250);})(0)")
    }
    LaunchedEffect(controller.ready, state.user?.id, state.device?.id, state.syncOn) {
        val u = state.user; val d = state.device
        if (controller.ready && u != null && d != null) controller.signIn(u, d, state.syncOn)
    }

    // The page comes first: a main tab (Plan) has no bar at all, a pushed page (Papers, Tests Preps, Games) only a slim line with Back and its name.
    Scaffold(
        topBar = {
            // Paper Studio (Irfan's mockup, 2026-11-24): a dark navy bar with Back, "Papers" and a round glowing Home button
            if (onBack != null && page == "papers") PapersTopBar(title, barH, onBack, onHome)
            else if (onBack != null) Row(
                Modifier.fillMaxWidth().statusBarsPadding().height(barH).clipToBounds().background(MaterialTheme.colorScheme.surface),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) { Icon(SbIcons.Back, "Back") }
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            }
        },
        contentWindowInsets = WindowInsets(0),
        containerColor = if (page == "papers") pk.wantuch.spacebook.ui.home.HdrNavyDeep else MaterialTheme.colorScheme.background,
    ) { pad ->
        // embedded = inside the Ask SpaceBook sheet (ui/assistant/AssistantSheet.kt), which is below the status bar already
        Box(Modifier.fillMaxSize().padding(pad).then(if (onBack == null && !embedded) Modifier.statusBarsPadding() else Modifier)) {
            SbWebView(controller, textZoom = state.fontScale, modifier = Modifier.fillMaxSize().then(if (!embedded) Modifier.imePadding() else Modifier))
            if (controller.loading || !controller.ready) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
                    if (controller.error == null && controller.missing == null) {
                        val pct by rememberLoadPercent(true, controller.pageProgress, controller.ready)
                        LoadingPanel(if (page.startsWith("study-plan-delete")) "Deleting the plan…" else if (page == "words-reset") "Resetting your vocabulary…" else "Opening $title…", pct, emoji = if (page.startsWith("study-plan")) "📅" else if (page == "words-reset") "🧠" else "📝")
                    }
                }
            }
            if (controller.missing != null && controller.error == null) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    pk.wantuch.spacebook.ui.offline.MissingBookPanel(bookName = null, bytesNeeded = null, progress = null, onDownload = null, onOpenOffline = onOpenOffline)
                }
            }
            controller.error?.let { msg ->
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    EmptyState("📡", "No connection", msg) { Button(onClick = controller::reload) { Text("Try again") } }
                }
            }
        }
    }
}

/** Paper Studio's top bar: dark navy gradient, Back, the title and a round glowing Home button on the right (Irfan's mockup, 2026-11-24) */
@Composable
private fun PapersTopBar(title: String, height: androidx.compose.ui.unit.Dp, onBack: () -> Unit, onHome: (() -> Unit)?) {
    val glow = pk.wantuch.spacebook.ui.home.HdrGlow
    Row(
        Modifier.fillMaxWidth()
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(pk.wantuch.spacebook.ui.home.HdrNavyTop, pk.wantuch.spacebook.ui.home.HdrNavyMid, pk.wantuch.spacebook.ui.home.HdrNavyDeep)))
            .statusBarsPadding().height(height * 1.3f).clipToBounds().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) { Icon(SbIcons.Back, "Back", tint = androidx.compose.ui.graphics.Color.White) }
        Text(title, color = androidx.compose.ui.graphics.Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium, maxLines = 1, modifier = Modifier.weight(1f))
        if (onHome != null) Box(
            Modifier.padding(end = 8.dp).size(38.dp)
                .shadow(10.dp, androidx.compose.foundation.shape.CircleShape, ambientColor = glow, spotColor = glow)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0xFF22D3EE), androidx.compose.ui.graphics.Color(0xFF2563EB), androidx.compose.ui.graphics.Color(0xFF7C3AED))))
                .border(1.5.dp, glow.copy(alpha = .9f), androidx.compose.foundation.shape.CircleShape)
                .clickable(onClickLabel = "Home", onClick = onHome),
            contentAlignment = Alignment.Center,
        ) { Icon(SbIcons.Home, "Home", tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(20.dp)) }
    }
}
