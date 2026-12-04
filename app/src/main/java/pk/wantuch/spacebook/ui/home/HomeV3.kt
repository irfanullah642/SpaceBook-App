package pk.wantuch.spacebook.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.CtaKind
import pk.wantuch.spacebook.domain.model.ExamCard
import pk.wantuch.spacebook.domain.model.HomeQuest
import pk.wantuch.spacebook.domain.model.LeagueCard
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.QuestKind
import pk.wantuch.spacebook.domain.model.daysText
import pk.wantuch.spacebook.domain.model.examCardOf
import pk.wantuch.spacebook.domain.model.homeCta
import pk.wantuch.spacebook.domain.model.homeQuests
import pk.wantuch.spacebook.domain.model.homeSay
import pk.wantuch.spacebook.domain.model.leagueCardOf
import pk.wantuch.spacebook.domain.model.moreHint
import pk.wantuch.spacebook.domain.model.todayNumber
import pk.wantuch.spacebook.ui.AppViewModel
import pk.wantuch.spacebook.ui.league.daysLeft

/*
 * Home v4 (approved design: docs/design/home-v4-simple-mock.html): a first screen a child understands in two seconds.
 *   three numbers (streak, XP, today's goal) · one line + ONE big button (chosen automatically: the chest, Prep when a test is near, else
 *   the book where the learner stopped) · three quests · a closed "More" row that holds everything else (test countdown, league, mistakes,
 *   quick quiz, words, this week, papers, saved offline).
 * There is no mascot here: Spaco lives in the top bar and guides from there. The rules (which button, which words) are in
 * domain/model/HomePlan.kt and tested; this file only draws them. No images, no network needed. Colours come from MaterialTheme (light and
 * dark, docs/THEMING.md).
 */

private val Green = Color(0xFF3FB950)
private val GreenEdge = Color(0xFF2E9440)
private val Flame = Color(0xFFFF9F1A)
private val Blue = Color(0xFF4C9AFF)
private val Amber = Color(0xFFB07A00)

@Composable
fun HomeV3(app: AppViewModel, actions: HubActions, vm: HomeViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by app.state.collectAsStateWithLifecycle()
    val catalog by app.catalog.collectAsStateWithLifecycle()
    val play by vm.playState.collectAsStateWithLifecycle()
    val prep by vm.prep.collectAsStateWithLifecycle()
    val readiness by vm.readiness.collectAsStateWithLifecycle()
    val standing by vm.standing.collectAsStateWithLifecycle()
    val leagueOn by vm.leagueOn.collectAsStateWithLifecycle()
    val mistakes by vm.mistakeCounts.collectAsStateWithLifecycle()
    val lastRead by vm.lastRead.collectAsStateWithLifecycle()

    var resumes by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh(); resumes++ }
    var moreOpen by rememberSaveable { mutableStateOf(false) }

    var goalOpen by remember { mutableStateOf(false) }
    var chestXp by remember { mutableStateOf<Int?>(null) }
    if (goalOpen) GoalDialog(play.dailyGoal, onPick = { vm.setGoal(it); goalOpen = false }, onDismiss = { goalOpen = false })
    chestXp?.let { xp -> ChestDialog(xp) { chestXp = null } }
    val openChest: () -> Unit = { scope.launch { chestXp = vm.openChest() } }

    val today = todayNumber()
    val signedIn = state.user != null
    val className = remember(state.classId, catalog) { catalog?.cls(state.classId)?.name.orEmpty() }
    val ready = readiness
    val examDay = remember(ready?.testId, resumes) { ready?.let { ExamDates.get(context, it.testId) } }
    val exam = remember(ready, examDay, today) {
        ready?.let { examCardOf(it.title, examDay, today, if (it.readiness.enough) it.readiness.percent else null) }
    }
    val league = remember(signedIn, leagueOn, standing, play.totalAnswered) {
        leagueCardOf(signedIn, leagueOn, standing, standing?.let { daysLeft(it.endsAt) }, play.totalAnswered)
    }
    // "English · Unit 4": the book where the learner stopped, for the big button
    val reading = remember(lastRead, catalog) {
        lastRead?.let { r -> "${catalog?.subject(r.subjectId)?.name ?: "Your book"} · ${r.chapterTitle.ifBlank { "Chapter ${r.chapterIndex + 1}" }}" }.orEmpty()
    }
    val cta = remember(play, today, className, reading, exam) { homeCta(play, today, className, reading, exam) }
    val quests = remember(play, today) { homeQuests(play, today) }
    val onGo: () -> Unit = {
        val r = lastRead
        when {
            cta.kind == CtaKind.CHEST -> openChest()
            cta.kind == CtaKind.PREP -> actions.openPrep()
            r != null && reading.isNotBlank() -> actions.openReader(r.subjectId, r.chapterIndex, r.page)
            else -> actions.openLearn()
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "numbers") { Numbers(play, today, actions.openStreak) { goalOpen = true } }
        item(key = "hero") { Hero(homeSay(play, today, exam), cta.title, cta.sub, onGo) }
        item(key = "quests") {
            Quests(quests) { q ->
                when (q.kind) {
                    QuestKind.ANSWERS -> actions.openQuiz(false)
                    QuestKind.LESSON -> actions.openLearn()
                    QuestKind.CHEST -> openChest()
                }
            }
        }
        item(key = "more") { MoreHeader(moreHint(exam, league, mistakes.second), moreOpen) { moreOpen = !moreOpen } }
        if (moreOpen) item(key = "more-list") {
            MoreList {
                if (exam != null) MoreRow("🎯", "${exam.title} test", examBadge(exam), BadgeKind.GOOD, actions.openPrep)
                else if (ready != null) Box(Modifier.heightIn(min = 56.dp), contentAlignment = Alignment.CenterStart) {
                    ExamRow(ready.title, null) { ExamDates.set(context, ready.testId, it); resumes++ }
                }
                when (val l = league) {
                    is LeagueCard.Rank -> MoreRow("🏅", "League", "#${l.rank}", BadgeKind.PLAIN, actions.openLeague)
                    is LeagueCard.Waiting -> MoreRow("🏅", "League", "", BadgeKind.PLAIN, actions.openLeague)
                    LeagueCard.SignIn -> MoreRow("🏅", "League", "Sign in", BadgeKind.PLAIN, actions.openSignIn)
                    null -> {}
                }
                MoreRow("🧠", "Mistakes", if (mistakes.second > 0) "${mistakes.second}" else "", BadgeKind.WARM) { actions.openQuiz(true) }
                MoreRow("⚡", "Quick quiz", "", BadgeKind.PLAIN) { actions.openQuiz(false) }
                MoreRow("📝", "Words", prep?.words?.today?.takeIf { it > 0 }?.let { "$it today" } ?: "", BadgeKind.PLAIN) { actions.openSection("word-bank") }
                MoreRow("⚔️", "Live duel and rooms", "New", BadgeKind.WARM, actions.openLive)
                MoreRow("🧩", "Daily challenge", if (play.challengeDone(today)) "Done ✓" else "+15 XP", BadgeKind.WARM, actions.openChallenge)
                MoreRow("🏆", "Achievements", "${play.badges.size}" + if (play.newBadges.isNotEmpty()) " · new!" else "", BadgeKind.PLAIN, actions.openAchievements)
                MoreRow("📅", "This week", play.streakAt(today).takeIf { it > 0 }?.let { daysText(it) } ?: "", BadgeKind.PLAIN, actions.openStreak)
                // the two kinds of paper are always labelled apart: a real board's paper, and a practice paper SpaceBook made itself
                MoreRow("📄", "Past papers", "Past paper", BadgeKind.PLAIN, actions.openTestPrep)
                MoreRow("🧪", "Practice papers", "Made by SpaceBook", BadgeKind.WARM, actions.openPrep)
                MoreRow("📥", "Saved offline", "", BadgeKind.PLAIN, actions.openOffline)
            }
        }
    }
}

private fun examBadge(c: ExamCard): String = if (c.days >= 2) "${c.days} days" else if (c.days == 1) "Tomorrow" else "Today"

// ---------------------------------------------------------------------------------------------------------------------------------------------

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        content()
    }
}

/** the three numbers: streak, XP, today's goal (a ring); each 72dp tall and tappable */
@Composable
private fun Numbers(play: PlayState, today: Int, onStreak: () -> Unit, onGoal: () -> Unit) {
    val answered = minOf(play.answeredAt(today), play.dailyGoal)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberBox(Modifier.weight(1f), "Streak: ${play.streakAt(today)} days. Open your streak", onStreak) {
            Text("🔥 ${play.streakAt(today)}", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = Flame)
            Text("days", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        NumberBox(Modifier.weight(1f), "${play.xp} XP, level ${play.level}. Open your streak", onStreak) {
            Text("⭐ ${play.xp}", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, maxLines = 1)
            Text("XP", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        NumberBox(Modifier.weight(1f), "Today's goal: $answered of ${play.dailyGoal}. Change it", onGoal) {
            Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { answered / play.dailyGoal.toFloat() }, modifier = Modifier.size(38.dp), color = Green, trackColor = MaterialTheme.colorScheme.surfaceVariant, strokeWidth = 5.dp)
                Text(if (play.answersDone(today)) "✓" else "$answered", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text("today", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NumberBox(modifier: Modifier, label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Surface(modifier, shape = shape, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(
            Modifier.clip(shape).clickable(role = Role.Button, onClickLabel = label, onClick = onClick).heightIn(min = 72.dp).padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) { content() }
    }
}

/** one short line and the one big button (a green key with a darker edge below it) */
@Composable
private fun Hero(say: String, title: String, sub: String, onGo: () -> Unit) {
    Card {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(say, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
            Box(Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(GreenEdge).padding(bottom = 5.dp)) {
                Button(
                    onClick = onGo, modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp), shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color(0xFF06240F)),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(title, fontWeight = FontWeight.Black, fontSize = 22.sp, maxLines = 1)
                        if (sub.isNotBlank()) Text(sub, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun Quests(quests: List<HomeQuest>, onTap: (HomeQuest) -> Unit) {
    Card {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
            quests.forEach { q ->
                val rowMod = Modifier.fillMaxWidth().heightIn(min = 60.dp).let { if (q.tappable) it.clickable(role = Role.Button, onClickLabel = q.title) { onTap(q) } else it }
                Row(rowMod, verticalAlignment = Alignment.CenterVertically) {
                    Text(q.icon, Modifier.width(38.dp), fontSize = 26.sp)
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(q.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        q.progress?.let {
                            LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth().padding(top = 5.dp).height(8.dp).clip(RoundedCornerShape(4.dp)), color = Green, trackColor = MaterialTheme.colorScheme.surfaceVariant, gapSize = 0.dp, drawStopIndicator = {})
                        }
                    }
                    Text(
                        if (q.done) "✓" else q.status, fontWeight = FontWeight.ExtraBold, fontSize = if (q.done) 22.sp else 14.sp,
                        color = if (q.done) Green else if (q.tappable) Blue else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreHeader(hint: String, open: Boolean, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Surface(Modifier.fillMaxWidth(), shape = shape, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(
            Modifier.clip(shape).clickable(role = Role.Button, onClickLabel = if (open) "Close More" else "Open More", onClick = onToggle).heightIn(min = 56.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("More", Modifier.padding(end = 10.dp), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Text(if (open) "" else hint, Modifier.weight(1f), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
            Spacer(Modifier.width(8.dp))
            Text(if (open) "▴" else "▾", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MoreList(content: @Composable () -> Unit) {
    Card { Column(Modifier.padding(horizontal = 14.dp, vertical = 2.dp)) { content() } }
}

private enum class BadgeKind { PLAIN, GOOD, WARM }

/** one 56dp row of "More": an icon, one or two words, a small badge (the number or state) */
@Composable
private fun MoreRow(icon: String, title: String, badge: String, kind: BadgeKind, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClickLabel = title, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(icon, Modifier.width(34.dp), fontSize = 22.sp)
        Text(title, Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (badge.isNotEmpty()) {
            val (bg, fg) = when (kind) {
                BadgeKind.PLAIN -> Blue.copy(alpha = 0.16f) to Blue
                BadgeKind.GOOD -> Green.copy(alpha = 0.2f) to GreenEdge
                BadgeKind.WARM -> Flame.copy(alpha = 0.2f) to Amber
            }
            Surface(shape = RoundedCornerShape(12.dp), color = bg) { Text(badge, Modifier.padding(horizontal = 10.dp, vertical = 3.dp), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = fg) }
        } else Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
