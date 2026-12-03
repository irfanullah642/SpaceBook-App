package pk.wantuch.spacebook.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.CtaKind
import pk.wantuch.spacebook.domain.model.DayState
import pk.wantuch.spacebook.domain.model.HomeQuest
import pk.wantuch.spacebook.domain.model.LEVEL_XP
import pk.wantuch.spacebook.domain.model.LeagueCard
import pk.wantuch.spacebook.domain.model.PastPaperRef
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.QuestKind
import pk.wantuch.spacebook.domain.model.examCardOf
import pk.wantuch.spacebook.domain.model.homeCta
import pk.wantuch.spacebook.domain.model.homeQuests
import pk.wantuch.spacebook.domain.model.homeWeek
import pk.wantuch.spacebook.domain.model.leagueCardOf
import pk.wantuch.spacebook.domain.model.mistakesTileText
import pk.wantuch.spacebook.domain.model.questsDone
import pk.wantuch.spacebook.domain.model.todayNumber
import pk.wantuch.spacebook.domain.model.weekCaption
import pk.wantuch.spacebook.domain.model.wordsLine
import pk.wantuch.spacebook.platform.PastPapers
import pk.wantuch.spacebook.ui.AppViewModel
import pk.wantuch.spacebook.ui.components.Mascot
import pk.wantuch.spacebook.ui.league.daysLeft

/*
 * Home v3 (approved design: docs/design/home-v3-mock.html). A short LazyColumn of cards that draws at once from what is on the phone:
 *   stats strip · guide + the one big button · daily quests · this week · exam countdown · league · mistakes + quick quiz · words ·
 *   Prep + class books · continue reading · papers & study material.
 * The rules (which card, which words, which tap) are in domain/model/HomePlan.kt and tested; this file only draws them. No images, no network
 * needed: the league and the words fill in when they are read. Colours come from MaterialTheme, so light and dark both work (docs/THEMING.md).
 */

private val Green = Color(0xFF3FB950)
private val GreenEdge = Color(0xFF2E9440)
private val Flame = Color(0xFFFF9F1A)
private val Gold = Color(0xFFF5C542)
private val Blue = Color(0xFF4C9AFF)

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
    var papers by remember { mutableStateOf<List<Pair<String, PastPaperRef>>?>(null) }
    LaunchedEffect(Unit) { papers = PastPapers.all(context) }

    var goalOpen by remember { mutableStateOf(false) }
    var chestXp by remember { mutableStateOf<Int?>(null) }
    if (goalOpen) GoalDialog(play.dailyGoal, onPick = { vm.setGoal(it); goalOpen = false }, onDismiss = { goalOpen = false })
    chestXp?.let { xp -> ChestDialog(xp) { chestXp = null } }
    val openChest: () -> Unit = { scope.launch { chestXp = vm.openChest() } }

    val today = todayNumber()
    val signedIn = state.user != null
    val className = remember(state.classId, catalog) { catalog?.cls(state.classId)?.name.orEmpty() }
    val quests = remember(play, today, prep) { homeQuests(play, today, prep?.words?.today ?: 0) }
    val cta = remember(play, today, className) { homeCta(play, today, className) }
    val week = remember(play, today) { homeWeek(play, today) }
    val ready = readiness
    val examDay = remember(ready?.testId, resumes) { ready?.let { ExamDates.get(context, it.testId) } }
    val exam = remember(ready, examDay, today) {
        ready?.let { examCardOf(it.title, examDay, today, if (it.readiness.enough) it.readiness.percent else null) }
    }
    val league = remember(signedIn, leagueOn, standing, play.totalAnswered) {
        leagueCardOf(signedIn, leagueOn, standing, standing?.let { daysLeft(it.endsAt) }, play.totalAnswered)
    }
    val newestPaper = remember(papers) { papers?.maxByOrNull { it.second.year ?: 0 }?.second }

    LazyColumn(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "stats") { StatsStrip(play, today, state.coins, actions.openStreak) { goalOpen = true } }
        item(key = "guide") {
            GuideCard(
                greeting = playGreeting(play, today, state.user?.name.orEmpty()), mood = playMood(play, today),
                title = cta.title, sub = cta.sub, onGo = if (cta.kind == CtaKind.CHEST) openChest else actions.openLearn,
            )
        }
        item(key = "quests") {
            QuestsCard(quests) { q ->
                when (q.kind) {
                    QuestKind.ANSWERS -> actions.openQuiz(false)
                    QuestKind.LESSON -> actions.openLearn()
                    QuestKind.WORDS -> actions.openSection("word-bank")
                    QuestKind.CHEST -> openChest()
                }
            }
        }
        item(key = "week") { WeekCard(week, weekCaption(play, today), actions.openStreak) }
        if (exam != null) item(key = "exam") { ExamCardView(exam, actions.openPrep) }
        else if (ready != null) item(key = "examset") {
            HomeCard { Box(Modifier.padding(horizontal = 4.dp)) { ExamRow(ready.title, null) { ExamDates.set(context, ready.testId, it); resumes++ } } }
        }
        league?.let { l -> item(key = "league") { LeagueCardView(l, actions.openLeague, actions.openSignIn) } }
        item(key = "practice") {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tile("🧠", "Practise mistakes", mistakesTileText(mistakes.first, mistakes.second), Modifier.weight(1f), highlight = mistakes.second > 0) { actions.openQuiz(true) }
                Tile("⚡", "Quick quiz", "5 questions · 2 minutes", Modifier.weight(1f)) { actions.openQuiz(false) }
            }
        }
        item(key = "words") {
            val w = prep?.words
            HomeCard(onClick = { actions.openSection("word-bank") }, label = "Open the Word Bank") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Words of the day", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Word Bank ›", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("📝 " + wordsLine(w?.today ?: 0, w?.week ?: 0, w?.total ?: 0), Modifier.padding(top = 6.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item(key = "shortcuts") {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tile("🏆", "Test preparation", "PST, CT, SST … levels", Modifier.weight(1f)) { actions.openPrep() }
                Tile("📚", "My class books", className.ifBlank { "Pick your class" }, Modifier.weight(1f)) { actions.openLearn() }
            }
        }
        lastRead?.let { r ->
            item(key = "reading") {
                val name = catalog?.subject(r.subjectId)?.name ?: "Your book"
                HomeCard(onClick = { actions.openReader(r.subjectId, r.chapterIndex, r.page) }, label = "Continue reading $name") {
                    Text("Continue reading", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(width = 34.dp, height = 44.dp).clip(RoundedCornerShape(5.dp)).background(Brush.linearGradient(listOf(Color(0xFF1554E0), Color(0xFF2F8CFF)))))
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text("$name · ${r.chapterTitle.ifBlank { "Chapter ${r.chapterIndex + 1}" }}", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (r.pageCount > 0) Text("Page ${r.page + 1} of ${r.pageCount}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item(key = "papers") {
            HomeCard {
                Text("Papers & study material", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                // the two kinds are always labelled apart: a real board's paper, and a practice paper SpaceBook made itself
                PaperRow("Past paper", Chip.PAST, newestPaper?.let { it.title.ifBlank { "${it.board.uppercase()} ${it.year ?: ""}".trim() } } ?: "Papers of earlier years", actions.openTestPrep)
                PaperRow("Made by SpaceBook", Chip.MADE, "Practice papers for your test", actions.openPrep)
                PaperRow(null, null, "📥 Saved for offline", actions.openOffline)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------------------------------

@Composable
private fun HomeCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, label: String? = null, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val click = if (onClick != null) Modifier.clip(shape).clickable(role = Role.Button, onClickLabel = label, onClick = onClick) else Modifier
    Surface(modifier.fillMaxWidth(), shape = shape, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.then(click).heightIn(min = 48.dp).padding(12.dp)) { content() }
    }
}

@Composable
private fun StatsStrip(play: PlayState, today: Int, coins: Int, onStreak: () -> Unit, onGoal: () -> Unit) {
    val answered = minOf(play.answeredAt(today), play.dailyGoal)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        StatPill(Modifier.weight(1f), "Streak: ${play.streakAt(today)} days. Open your streak", onStreak) {
            Text("🔥", fontSize = 18.sp); Text("${play.streakAt(today)}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Flame)
        }
        StatPill(Modifier.weight(1.5f), "Level ${play.level}, ${play.xp} XP. Open your streak", onStreak) {
            Text("⭐", fontSize = 16.sp)
            Column(Modifier.padding(start = 2.dp)) {
                Text("${play.xp} XP", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, maxLines = 1)
                Text("Level ${play.level} · ${LEVEL_XP - play.xp % LEVEL_XP} to go", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        StatPill(Modifier.weight(1f), "Today's goal: $answered of ${play.dailyGoal}. Change it", onGoal) {
            Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { answered / play.dailyGoal.toFloat() }, modifier = Modifier.size(32.dp), color = Green, trackColor = MaterialTheme.colorScheme.surfaceVariant, strokeWidth = 4.dp)
                Text(if (play.answersDone(today)) "✓" else "$answered", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        if (coins > 0) Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("🪙", fontSize = 16.sp); Text("$coins", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Gold, modifier = Modifier.padding(start = 2.dp))
        }
    }
}

@Composable
private fun StatPill(modifier: Modifier, label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Surface(modifier, shape = shape, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(
            Modifier.clip(shape).clickable(role = Role.Button, onClickLabel = label, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
        ) { content() }
    }
}

/** The one place Home shows the character, so the new mascot (docs/MASCOT.md) is swapped here only. */
@Composable
private fun HomeMascot(mood: pk.wantuch.spacebook.ui.components.MascotMood, size: Dp = 64.dp) = Mascot(diameter = size, mood = mood)

@Composable
private fun GuideCard(greeting: String, mood: pk.wantuch.spacebook.ui.components.MascotMood, title: String, sub: String, onGo: () -> Unit) {
    HomeCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeMascot(mood)
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(greeting, Modifier.padding(horizontal = 11.dp, vertical = 9.dp), fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        // a green button with a darker edge below it, like a key that can be pressed
        Box(Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(GreenEdge).padding(bottom = 4.dp)) {
            Button(
                onClick = onGo, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color(0xFF06240F)),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(title, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    if (sub.isNotBlank()) Text(sub, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun QuestsCard(quests: List<HomeQuest>, onTap: (HomeQuest) -> Unit) {
    val (done, total) = questsDone(quests)
    HomeCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Today's quests", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("$done/$total done", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        quests.forEach { q ->
            val rowMod = Modifier.fillMaxWidth().heightIn(min = 52.dp).let { if (q.tappable) it.clickable(role = Role.Button, onClickLabel = q.title) { onTap(q) } else it }
            Row(rowMod, verticalAlignment = Alignment.CenterVertically) {
                Text(q.icon, Modifier.width(30.dp), fontSize = 20.sp)
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(q.title, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    if (q.note.isNotBlank()) Text(q.note, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    q.progress?.let {
                        LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(7.dp).clip(RoundedCornerShape(4.dp)), color = Green, trackColor = MaterialTheme.colorScheme.surfaceVariant, gapSize = 0.dp, drawStopIndicator = {})
                    }
                }
                Text(
                    if (q.done) "✓" else q.status, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp,
                    color = if (q.done) Green else if (q.tappable) Blue else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WeekCard(week: List<pk.wantuch.spacebook.domain.model.WeekDay>, caption: String, onClick: () -> Unit) {
    HomeCard(onClick = onClick, label = "Open your streak") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("This week", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(caption, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            week.forEach { d ->
                Column(Modifier.width(38.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(d.letter, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val learned = d.state == DayState.LEARNED
                    Box(
                        Modifier.padding(top = 3.dp).size(30.dp).clip(CircleShape)
                            .background(if (learned) Flame else if (d.today) Blue.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) { if (learned) Text("🔥", fontSize = 15.sp) }
                }
            }
        }
    }
}

@Composable
private fun ExamCardView(c: pk.wantuch.spacebook.domain.model.ExamCard, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Brush.linearGradient(listOf(Color(0xFF1C6410), Color(0xFF3F9A1D))))
            .clickable(role = Role.Button, onClickLabel = "Open test preparation", onClick = onClick).heightIn(min = 48.dp).padding(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("🎯 ${c.title} test", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
            Text("Prep ›", fontSize = 12.sp, color = Color(0xFFE8F6DF))
        }
        Text(if (c.days >= 2) "${c.days} days" else if (c.days == 1) "Tomorrow" else "Today", fontWeight = FontWeight.Black, fontSize = 30.sp, color = Color.White, modifier = Modifier.padding(top = 4.dp))
        Text(
            if (c.days >= 2) "to your ${c.title}." + (c.readyPercent?.let { " Ready: $it%" } ?: " A little each day is enough.") else c.line,
            fontSize = 12.5.sp, color = Color(0xFFE8F6DF),
        )
        c.readyPercent?.let { p ->
            LinearProgressIndicator(progress = { p / 100f }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp).clip(RoundedCornerShape(4.dp)), color = Color(0xFFFFC21A), trackColor = Color.White.copy(alpha = 0.3f), gapSize = 0.dp, drawStopIndicator = {})
        }
    }
}

@Composable
private fun LeagueCardView(card: LeagueCard, onLeague: () -> Unit, onSignIn: () -> Unit) {
    val (big, title, sub, action, click) = when (card) {
        is LeagueCard.Rank -> LeagueParts("#${card.rank}", card.title, card.line, "Open ›", onLeague)
        is LeagueCard.Waiting -> LeagueParts("🏅", "Weekly league", card.text, "", onLeague)
        LeagueCard.SignIn -> LeagueParts("🏅", "Weekly league", "Sign in to compete with other learners", "Sign in ›", onSignIn)
    }
    HomeCard(onClick = click, label = title) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(big, Modifier.width(44.dp), fontSize = 26.sp, fontWeight = FontWeight.Black, color = Gold)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (action.isNotEmpty()) Text(action, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Blue)
        }
    }
}

private data class LeagueParts(val big: String, val title: String, val sub: String, val action: String, val click: () -> Unit)

@Composable
private fun Tile(icon: String, title: String, sub: String, modifier: Modifier, highlight: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier, shape = shape, color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (highlight) 2.dp else 1.dp, if (highlight) Flame else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.fillMaxHeight().clip(shape).clickable(role = Role.Button, onClickLabel = title, onClick = onClick).heightIn(min = 76.dp).padding(10.dp)) {
            Text(icon, fontSize = 22.sp)
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
            Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private enum class Chip { PAST, MADE }

@Composable
private fun PaperRow(chip: String?, kind: Chip?, text: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClickLabel = chip ?: text, onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        if (chip != null) {
            val (bg, fg) = if (kind == Chip.PAST) Blue.copy(alpha = 0.18f) to Blue else Gold.copy(alpha = 0.22f) to Color(0xFFB07A00)
            Surface(shape = RoundedCornerShape(9.dp), color = bg) { Text(chip, Modifier.padding(horizontal = 7.dp, vertical = 2.dp), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = fg) }
            Spacer(Modifier.width(8.dp))
        }
        Text(text, Modifier.weight(1f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("›", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
