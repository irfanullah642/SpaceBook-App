package pk.wantuch.spacebook.ui.prep

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.PolicyStep
import pk.wantuch.spacebook.domain.model.PolicyTest
import pk.wantuch.spacebook.domain.model.PrepBook
import pk.wantuch.spacebook.domain.model.PrepPlan
import pk.wantuch.spacebook.domain.model.PrepPolicy
import pk.wantuch.spacebook.domain.model.StepProgress
import pk.wantuch.spacebook.domain.model.todayNumber
import pk.wantuch.spacebook.domain.repository.LibraryRepository
import pk.wantuch.spacebook.domain.repository.PlayStore
import pk.wantuch.spacebook.domain.repository.PrepBankSource
import pk.wantuch.spacebook.platform.ClassTests
import pk.wantuch.spacebook.platform.PastPapers
import pk.wantuch.spacebook.ui.home.ExamDates
import pk.wantuch.spacebook.ui.home.ExamRow
import pk.wantuch.spacebook.ui.play.PrepRun
import pk.wantuch.spacebook.ui.play.PrepRunKind
import pk.wantuch.spacebook.ui.play.QuizRequest
import pk.wantuch.spacebook.ui.practice.testprep.StudyPlans
import pk.wantuch.spacebook.ui.practice.testprep.WsState
import javax.inject.Inject

private val Green = Color(0xFF3FB950)
private val Blue = Color(0xFF4C9AFF)
private val Gold = Color(0xFFF5C542)
private val Orange = Color(0xFFFF9F1C)

/** a level's past-paper step: which paper, and how much of it the learner answered */
data class PaperInfo(val id: String, val title: String, val answered: Int, val total: Int) {
    val done get() = PrepPlan.paperDone(answered, total)
}

/** the old Tests screens know some tests under another id (the Qari paper is in AT, the CT IT and SST IT papers in CT and SST General) */
internal fun appTestId(key: String) = when (key) { "qari" -> "at"; "ct-it" -> "ct"; "sst-it" -> "sst-gen"; else -> key }

@HiltViewModel
class PrepViewModel @Inject constructor(
    private val play: PlayStore,
    private val library: LibraryRepository,
    private val bank: PrepBankSource,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    val playState = play.state

    var policy by mutableStateOf<PrepPolicy?>(null); private set
    var selected by mutableStateOf<String?>(null); private set
    var expanded by mutableStateOf(1)
    var loading by mutableStateOf(true); private set
    var working by mutableStateOf(false); private set

    /** for the chosen test: each level's step sets, how far every step is, each level's percent, the tested-out and vocabulary levels, the papers */
    var sets by mutableStateOf<Map<Int, Map<String, List<Int>>>>(emptyMap()); private set
    var progress by mutableStateOf<Map<String, StepProgress>>(emptyMap()); private set
    var levelPercents by mutableStateOf<List<Int>>(emptyList()); private set
    var testedOut by mutableStateOf<Set<Int>>(emptySet()); private set
    var vocabDone by mutableStateOf<Set<Int>>(emptySet()); private set
    var restudyCount by mutableStateOf(0); private set
    var papers by mutableStateOf<Map<Int, PaperInfo>>(emptyMap()); private set
    var percents by mutableStateOf<Map<String, Int>>(emptyMap()); private set

    private var books: List<PrepBook> = emptyList()
    private var ids: Map<String, List<Int>> = emptyMap()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    init { viewModelScope.launch { load() } }

    private suspend fun load() {
        policy = withContext(Dispatchers.IO) {
            runCatching { json.decodeFromString<PrepPolicy>(context.assets.open("prep/policy.json").bufferedReader().use { it.readText() }) }.getOrNull()
        }
        val pol = policy
        selected = PrepStore.lastTest(context)?.takeIf { k -> pol?.tests?.any { it.key == k } == true }
        loading = false
        recompute()
    }

    fun test(key: String?): PolicyTest? = policy?.tests?.firstOrNull { it.key == key }

    private suspend fun ensureBank() {
        if (books.isNotEmpty()) return
        val idx = ClassTests.index(context)
        books = idx.classes.flatMap { (c, list) -> list.map { b -> PrepBook(c.toIntOrNull() ?: 0, b.s, b.s.removePrefix("cls$c-"), b.name, b.bank) } }
        ids = bank.idsBySubject()
    }

    private fun answeredOf(t: PolicyTest, level: Int) = t.steps.associate { it.code to PrepStore.answered(context, t.key, level, it.code) }

    private fun percentsOf(t: PolicyTest, out: Set<Int>): Pair<List<Int>, Map<Int, Map<String, List<Int>>>> {
        val all = (1..(policy?.levels ?: 12)).associateWith { PrepPlan.levelSets(t, it, books, ids) }
        return all.keys.map { l -> PrepPlan.levelPercent(t, all.getValue(l), answeredOf(t, l), l in out) } to all
    }

    private suspend fun recompute() {
        val pol = policy ?: return
        working = true
        withContext(Dispatchers.Default) {
            ensureBank()
            percents = pol.tests.associate { t ->
                t.key to if (PrepStore.hasAny(context, t.key)) PrepPlan.testPercent(percentsOf(t, PrepStore.testedOut(context, t.key)).first) else 0
            }
            val t = test(selected)
            if (t != null) {
                val out = PrepStore.testedOut(context, t.key)
                val (pcts, all) = percentsOf(t, out)
                levelPercents = pcts; sets = all; testedOut = out; vocabDone = PrepStore.vocabDone(context, t.key); restudyCount = PrepStore.restudy(context, t.key).size
                progress = all.flatMap { (l, m) -> m.map { (code, set) -> "$l:$code" to PrepPlan.stepProgress(set, PrepStore.answered(context, t.key, l, code)) } }.toMap()
                papers = paperInfos(t)
            }
        }
        working = false
    }

    private suspend fun paperInfos(t: PolicyTest): Map<Int, PaperInfo> {
        val app = appTestId(t.key)
        val refs = runCatching { PastPapers.papersFor(context, app) }.getOrDefault(emptyList())
        val answers = runCatching {
            json.decodeFromString<Map<String, Int>>(context.getSharedPreferences("sb_past_prep", Context.MODE_PRIVATE).getString("sbPastPrep:ans:$app", null) ?: "{}")
        }.getOrDefault(emptyMap())
        val out = LinkedHashMap<Int, PaperInfo>()
        for (l in 1..(policy?.levels ?: 12)) {
            val id = PrepPlan.paperId(t, l) ?: continue
            val ref = refs.firstOrNull { it.id == id }
            val n = ref?.n ?: 0
            out[l] = PaperInfo(id, if (ref != null) "${ref.board} · ${ref.date}" else id, answers.keys.count { it.startsWith("p:$id:") }, n)
        }
        return out
    }

    /** back on the screen: a Word Bank visit long enough counts, and everything is counted again */
    fun refresh() { viewModelScope.launch { PrepStore.settleVocab(context); recompute() } }

    fun select(key: String?) {
        selected = key; PrepStore.setLastTest(context, key)
        levelPercents = emptyList(); sets = emptyMap(); progress = emptyMap(); papers = emptyMap()
        viewModelScope.launch { recompute(); expanded = PrepPlan.currentLevel(levelPercents) }
    }

    /** the book to read for a step at a level, null when the step has none */
    fun bookFor(step: PolicyStep, level: Int): String? = PrepPlan.stepBooks(step, level, books).firstOrNull()

    suspend fun chapterFor(subjectId: String): Int = runCatching { library.position(subjectId)?.chapterIndex ?: 0 }.getOrDefault(0)
}

/**
 * The Prep tab (SpaceBook 2.0): choose a test, then walk its 12 levels (Level N is the Class N books). Each level has a step for every subject of
 * the test, then Vocabulary and the level's past paper; a step is worked in short sessions of 10 MCQs. Every answer feeds the one progress engine
 * (XP, streak, daily goal), so Home, the streak page and the league show the same progress. Nothing is locked, except what a plan opens.
 */
@Composable
fun PrepScreen(
    paid: Boolean,
    onOpenChapter: (subjectId: String, chapter: Int) -> Unit,
    onQuiz: () -> Unit,
    onWords: () -> Unit,
    onPapers: () -> Unit,
    onStreak: () -> Unit,
    onUnlock: () -> Unit,
    vm: PrepViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val play by vm.playState.collectAsState(initial = PlayState())
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }
    val test = vm.test(vm.selected)
    BackHandler(enabled = test != null) { vm.select(null) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        TopStrip(title = test?.name ?: "Prep", play = play, onBack = if (test != null) ({ vm.select(null) }) else null, onStreak = onStreak)
        when {
            vm.loading -> Centered("Getting your tests ready…")
            vm.policy == null -> Centered("The test plans could not be read. Update the app and try again.")
            test == null -> Chooser(vm, onPick = { vm.select(it) }, onPapers = onPapers)
            else -> PathList(
                vm, test, paid, play,
                onPractice = { level, step, free ->
                    val set = vm.sets[level]?.get(step.code).orEmpty()
                    if (!free && !paid) onUnlock()
                    else if (set.isNotEmpty()) {
                        QuizRequest.prep = PrepRun(test.key, level, step.code, PrepRunKind.STEP, "${test.name} · Level $level ${step.name}", set)
                        onQuiz()
                    }
                },
                onRead = { level, step ->
                    val sid = vm.bookFor(step, level)
                    if (sid != null) scope.launch { onOpenChapter(sid, vm.chapterFor(sid)) }
                },
                onTestOut = { level, free ->
                    val ids = PrepPlan.testOutIds(test, vm.sets[level].orEmpty())
                    if (!free && !paid) onUnlock()
                    else if (ids.isNotEmpty()) {
                        QuizRequest.prep = PrepRun(test.key, level, "", PrepRunKind.TESTOUT, "${test.name} · Level $level test out", ids, PrepPlan.TEST_OUT_PASS)
                        onQuiz()
                    }
                },
                onRestudy = {
                    QuizRequest.prep = PrepRun(test.key, 0, "", PrepRunKind.RESTUDY, "${test.name} · Restudy", emptyList())
                    onQuiz()
                },
                onVocab = { level -> PrepStore.vocabOpenedNow(context, test.key, level); onWords() },
                onPaper = {
                    StudyPlans.pendingOpen = appTestId(test.key)
                    WsState.saveSection(context, "REAL")
                    onPapers()
                },
            )
        }
    }
}

@Composable
private fun Centered(text: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

@Composable
private fun TopStrip(title: String, play: PlayState, onBack: (() -> Unit)?, onStreak: () -> Unit) {
    val today = todayNumber()
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) TextButton(onClick = onBack) { Text("‹ Tests", fontSize = 14.sp) }
        Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f).padding(start = if (onBack == null) 4.dp else 0.dp), color = MaterialTheme.colorScheme.onBackground)
        Row(Modifier.clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button, onClickLabel = "Streak", onClick = onStreak).padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("🔥 ${play.streakAt(today)}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Orange)
            Text("⭐ ${play.xp}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Gold)
            Text("🎯 ${play.answeredAt(today)}/${play.dailyGoal}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (play.answersDone(today)) Green else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Chooser(vm: PrepViewModel, onPick: (String) -> Unit, onPapers: () -> Unit) {
    val tests = vm.policy?.tests.orEmpty()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Choose your test. You start at Level 1 (Class 1) and climb to Level 12, with the test's own past papers on the way.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(tests, key = { it.key }) { t ->
            val pct = vm.percents[t.key] ?: 0
            Surface(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Open the ${t.name} path") { onPick(t.key) },
                shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text(t.fullName.ifBlank { t.name } + if (t.bps > 0) " · BPS-${t.bps}" else "", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(if (pct == 0) "Start" else if (pct >= 100) "Done" else "Continue", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Blue)
                    }
                    LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth().heightIn(min = 6.dp), color = Green, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                    Text("$pct% of the 12 levels", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            OutlinedButton(onClick = onPapers, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp)) { Text("Papers and tests") }
            Text("Every past paper and the other tests (jobs, entry tests) are in Papers and tests.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun PathList(
    vm: PrepViewModel, test: PolicyTest, paid: Boolean, play: PlayState,
    onPractice: (level: Int, step: PolicyStep, free: Boolean) -> Unit,
    onRead: (level: Int, step: PolicyStep) -> Unit,
    onTestOut: (level: Int, free: Boolean) -> Unit,
    onRestudy: () -> Unit,
    onVocab: (level: Int) -> Unit,
    onPaper: () -> Unit,
) {
    val context = LocalContext.current
    val policy = vm.policy ?: return
    if (vm.levelPercents.isEmpty()) { Centered(if (vm.working) "Building your path…" else "No questions for this test yet."); return }
    val pct = PrepPlan.testPercent(vm.levelPercents)
    val current = PrepPlan.currentLevel(vm.levelPercents)
    var examDay by remember(test.key) { mutableStateOf(ExamDates.get(context, test.key)) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(test.fullName.ifBlank { test.name } + if (test.bps > 0) " · BPS-${test.bps}" else "", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth().heightIn(min = 8.dp), color = Green, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                Text("$pct% of your ${test.name} path · you are on Level $current", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ExamRow(test.name, examDay) { examDay = it; ExamDates.set(context, test.key, it) }
                if (vm.restudyCount > 0) Button(onClick = onRestudy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp)) { Text("Restudy · ${vm.restudyCount} to master") }
            }
        }
        for (level in 1..policy.levels) {
            val lp = vm.levelPercents.getOrElse(level - 1) { 0 }
            val open = vm.expanded == level
            item(key = "lv-$level") { LevelHeader(level, lp, level == current, level in vm.testedOut, open) { vm.expanded = if (open) 0 else level } }
            if (open) {
                val sets = vm.sets[level].orEmpty()
                test.steps.forEachIndexed { i, step ->
                    item(key = "st-$level-${step.code}") {
                        val free = PrepPlan.isFree(policy, level, i + 1)
                        StepCard(
                            no = i + 1, step = step, progress = vm.progress["$level:${step.code}"] ?: StepProgress(sets[step.code].orEmpty().size, 0),
                            locked = !free && !paid, canRead = vm.bookFor(step, level) != null,
                            onPractice = { onPractice(level, step, free) }, onRead = { onRead(level, step) },
                        )
                    }
                }
                item(key = "vo-$level") { VocabCard(test.steps.size + 1, level, PrepPlan.vocabWords(policy, level), level in vm.vocabDone) { onVocab(level) } }
                vm.papers[level]?.let { p -> item(key = "pp-$level") { PaperCard(test.steps.size + 2, level, p, onPaper) } }
                item(key = "to-$level") {
                    val free = PrepPlan.isFree(policy, level, 1)
                    if (level !in vm.testedOut && lp < 100) OutlinedButton(onClick = { onTestOut(level, free) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp)) {
                        Text("I know this level · test out (${PrepPlan.TEST_OUT_QUESTIONS} MCQs, ${PrepPlan.TEST_OUT_PASS}% to pass)")
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelHeader(level: Int, percent: Int, current: Boolean, testedOut: Boolean, open: Boolean, onToggle: () -> Unit) {
    val done = percent >= 100
    Surface(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = PrepPlan.levelTitle(level), onClick = onToggle), shape = RoundedCornerShape(16.dp),
        color = if (current) Blue.copy(alpha = .18f) else MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(if (done) Green else if (current) Blue else MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                Text(if (done) "✓" else "$level", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (done) Color(0xFF06240F) else if (current) Color.White else MaterialTheme.colorScheme.onSurface)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(PrepPlan.levelTitle(level), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(if (testedOut) "Tested out" else if (done) "Complete" else if (current) "You are here · $percent%" else "$percent%", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(if (open) "▴" else "▾", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StepCard(no: Int, step: PolicyStep, progress: StepProgress, locked: Boolean, canRead: Boolean, onPractice: () -> Unit, onRead: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(start = 10.dp), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Step $no", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 8.dp))
                Text(step.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                Text("${step.weight}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Blue)
            }
            if (progress.total == 0) {
                Text("No MCQs for this step at this level in the app yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LinearProgressIndicator(progress = { progress.percent / 100f }, modifier = Modifier.fillMaxWidth().heightIn(min = 6.dp), color = if (progress.complete) Green else Blue, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${progress.done} of ${progress.total} MCQs", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    if (canRead) TextButton(onClick = onRead) { Text("Read", fontSize = 13.sp) }
                    Button(
                        onClick = onPractice, shape = RoundedCornerShape(12.dp), modifier = Modifier.heightIn(min = 40.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (locked) Gold else Green, contentColor = Color(0xFF06240F)),
                    ) { Text(if (locked) "🔒 Unlock" else if (progress.complete) "Revise 10" else if (progress.done == 0) "Start" else "Next 10", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                }
            }
        }
    }
}

@Composable
private fun VocabCard(no: Int, level: Int, words: Int, done: Boolean, onOpen: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(start = 10.dp), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Step $no · Vocabulary", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("${"%,d".format(words)} new words at Level $level" + if (done) " · visited" else "", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = onOpen, shape = RoundedCornerShape(12.dp), modifier = Modifier.heightIn(min = 40.dp)) { Text("Word Bank", fontSize = 13.sp) }
        }
    }
}

@Composable
private fun PaperCard(no: Int, level: Int, paper: PaperInfo, onOpen: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(start = 10.dp), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Step $no · Past paper", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(paper.title + if (paper.total > 0) " · ${paper.answered} of ${paper.total} answered" else "", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (paper.done) "Done" else "Past paper, with its board and date", fontSize = 11.sp, color = if (paper.done) Green else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = onOpen, shape = RoundedCornerShape(12.dp), modifier = Modifier.heightIn(min = 40.dp)) { Text("Open", fontSize = 13.sp) }
        }
    }
}
