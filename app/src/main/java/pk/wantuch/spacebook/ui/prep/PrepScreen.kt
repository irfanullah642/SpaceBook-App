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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.domain.model.LevelStatus
import pk.wantuch.spacebook.domain.model.MapKind
import pk.wantuch.spacebook.domain.model.MapLevel
import pk.wantuch.spacebook.domain.model.MapNode
import pk.wantuch.spacebook.domain.model.MapUnit
import pk.wantuch.spacebook.domain.model.NodeState
import pk.wantuch.spacebook.domain.model.PaperLite
import pk.wantuch.spacebook.domain.model.PlayState
import pk.wantuch.spacebook.domain.model.PolicyTest
import pk.wantuch.spacebook.domain.model.PrepBook
import pk.wantuch.spacebook.domain.model.PrepMap
import pk.wantuch.spacebook.domain.model.PrepPlan
import pk.wantuch.spacebook.domain.model.PrepPolicy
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
import pk.wantuch.spacebook.ui.practice.testprep.TestSessions
import pk.wantuch.spacebook.ui.practice.testprep.WsState
import pk.wantuch.spacebook.ui.practice.testprep.pathRuns
import javax.inject.Inject

private val Green = Color(0xFF3FB950)
private val Blue = Color(0xFF4C9AFF)
private val Gold = Color(0xFFF5C542)
private val Orange = Color(0xFFFF9F1C)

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
    var lastTest by mutableStateOf<String?>(null); private set
    /** the level shown open (0: the learner's current level) and whether the finished levels are listed one by one */
    var expanded by mutableStateOf(0)
    var showDone by mutableStateOf(false)
    var loading by mutableStateOf(true); private set
    var working by mutableStateOf(false); private set

    /** for the chosen test: its levels as nodes, the Exam room, how many wrong answers wait in Restudy */
    var map by mutableStateOf<List<MapLevel>>(emptyList()); private set
    var exam by mutableStateOf<List<MapNode>>(emptyList()); private set
    var restudyCount by mutableStateOf(0); private set
    /** for the test list: each test's percent and the level the learner is on */
    var percents by mutableStateOf<Map<String, Int>>(emptyMap()); private set
    var currentLevels by mutableStateOf<Map<String, Int>>(emptyMap()); private set

    private var books: List<PrepBook> = emptyList()
    private var ids: Map<String, List<Int>> = emptyMap()
    private var bankReady = false
    private val bankLock = Mutex()
    private val computeLock = Mutex()
    /** a test's step sets never change, so they are worked out once */
    private val setsCache = HashMap<String, Map<Int, Map<String, List<Int>>>>()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    init { viewModelScope.launch { load() } }

    private suspend fun load() {
        policy = withContext(Dispatchers.IO) {
            runCatching { json.decodeFromString<PrepPolicy>(context.assets.open("prep/policy.json").bufferedReader().use { it.readText() }) }.getOrNull()
        }
        val pol = policy
        lastTest = PrepStore.lastTest(context)?.takeIf { k -> pol?.tests?.any { it.key == k } == true }
        selected = lastTest
        loading = false
        recompute()
    }

    fun test(key: String?): PolicyTest? = policy?.tests?.firstOrNull { it.key == key }

    /** the books and MCQ ids of the bank, for a level's checkpoint */
    fun booksForMap(): List<PrepBook> = books
    fun idsForMap(): Map<String, List<Int>> = ids

    private suspend fun ensureBank() {
        if (bankReady) return
        bankLock.withLock {
            if (bankReady) return
            val idx = ClassTests.index(context)
            val b = idx.classes.flatMap { (c, list) -> list.map { x -> PrepBook(c.toIntOrNull() ?: 0, x.s, x.s.removePrefix("cls$c-"), x.name, x.bank) } }
            val i = bank.idsBySubject()
            books = b; ids = i; bankReady = true       // set together, only once the MCQs are loaded: nothing is built from half a bank
        }
    }

    private fun levelSets(t: PolicyTest) = setsCache.getOrPut(t.key) { (1..(policy?.levels ?: 12)).associateWith { PrepPlan.levelSets(t, it, books, ids) } }

    private fun answeredMap(t: PolicyTest) = buildMap {
        for (l in 1..(policy?.levels ?: 12)) for (s in t.steps) put("$l:${s.code}", PrepStore.answered(context, t.key, l, s.code))
    }

    private suspend fun recompute() {
        val pol = policy ?: return
        computeLock.withLock {
            working = true
            withContext(Dispatchers.Default) {
                ensureBank()
                val chosen = test(selected)
                // the chosen test first, so the screen is right as soon as possible
                if (chosen != null) {
                    val m = buildMap(chosen)
                    map = m
                    exam = PrepMap.examRoom(pathRuns(TestSessions.all(context).filter { it.test == appTestId(chosen.key) }), open = m.all { it.status == LevelStatus.DONE })
                    restudyCount = PrepStore.restudy(context, chosen.key).size
                }
                val pcts = HashMap<String, Int>(); val cur = HashMap<String, Int>()
                for (t in pol.tests) {
                    if (!PrepStore.hasAny(context, t.key)) { pcts[t.key] = 0; cur[t.key] = 1; continue }
                    val m = buildMap(t)
                    pcts[t.key] = PrepPlan.testPercent(m.map { it.percent })
                    cur[t.key] = m.firstOrNull { it.status != LevelStatus.DONE }?.level ?: pol.levels
                }
                percents = pcts; currentLevels = cur
            }
            working = false
        }
    }

    private suspend fun buildMap(t: PolicyTest): List<MapLevel> {
        val pol = policy ?: return emptyList()
        return PrepMap.build(
            pol, t, books, levelSets(t), answeredMap(t), PrepStore.doneKeys(context, t.key), paperInfos(t, pol), PrepStore.testedOut(context, t.key),
        )
    }

    private suspend fun paperInfos(t: PolicyTest, pol: PrepPolicy): Map<Int, PaperLite> {
        val app = appTestId(t.key)
        val refs = runCatching { PastPapers.papersFor(context, app) }.getOrDefault(emptyList())
        val answers = runCatching {
            json.decodeFromString<Map<String, Int>>(context.getSharedPreferences("sb_past_prep", Context.MODE_PRIVATE).getString("sbPastPrep:ans:$app", null) ?: "{}")
        }.getOrDefault(emptyMap())
        val out = LinkedHashMap<Int, PaperLite>()
        for (l in 1..pol.levels) {
            val id = PrepPlan.paperId(t, l) ?: continue
            val ref = refs.firstOrNull { it.id == id }
            val label = when { ref == null -> id; !ref.date.isNullOrBlank() -> "${ref.board} · ${ref.date}"; !ref.title.isNullOrBlank() -> ref.title; else -> ref.board }
            out[l] = PaperLite(label, answers.keys.count { it.startsWith("p:$id:") }, ref?.n ?: 0)
        }
        return out
    }

    /** back on the screen: a Read or Words visit long enough counts, and everything is counted again */
    fun refresh() { viewModelScope.launch { PrepStore.settleOpened(context); recompute() } }

    fun select(key: String?) {
        selected = key
        if (key != null) { lastTest = key; PrepStore.setLastTest(context, key) }
        map = emptyList(); exam = emptyList(); expanded = 0; showDone = false
        viewModelScope.launch { recompute() }
    }

    suspend fun chapterFor(subjectId: String): Int = runCatching { library.position(subjectId)?.chapterIndex ?: 0 }.getOrDefault(0)
}

/**
 * The Prep tab (SpaceBook 2.0): choose a test, then walk its path of round nodes: 12 levels (Level N is the Class N books), each with a unit
 * for every subject of the test (Read, then Practice rounds), then Words, the level's past paper and a checkpoint; after Level 12, the Exam room.
 * Every answer feeds the one progress engine (XP, streak, daily goal). Nothing is locked, except what a plan opens.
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
            else -> PathMap(vm, test, paid, play, onNode = { n ->
                val policy = vm.policy ?: return@PathMap
                val free = n.level == 0 || PrepPlan.isFree(policy, n.level, maxOf(1, n.stepNo))
                when (n.kind) {
                    MapKind.PRACTICE -> if (!free && !paid) onUnlock() else if (n.set.isNotEmpty()) {
                        QuizRequest.prep = PrepRun(test.key, n.level, n.code, PrepRunKind.STEP, "${test.name} · Level ${n.level} ${n.title.removePrefix("Practice: ")}", n.set)
                        onQuiz()
                    }
                    MapKind.READ -> if (!free && !paid) onUnlock() else scope.launch {
                        PrepStore.openedNow(context, test.key, n.id)
                        onOpenChapter(n.book, vm.chapterFor(n.book))
                    }
                    MapKind.WORDS -> { PrepStore.openedNow(context, test.key, n.id); onWords() }
                    MapKind.CHECKPOINT -> {
                        val ids = PrepPlan.testOutIds(test, PrepPlan.levelSets(test, n.level, vm.booksForMap(), vm.idsForMap()))
                        if (!PrepPlan.isFree(policy, n.level, 1) && !paid) onUnlock()
                        else if (ids.isNotEmpty()) {
                            QuizRequest.prep = PrepRun(test.key, n.level, "", PrepRunKind.TESTOUT, "${test.name} · Level ${n.level} checkpoint", ids, PrepPlan.TEST_OUT_PASS)
                            onQuiz()
                        }
                    }
                    MapKind.PAPER, MapKind.EXAM_REAL, MapKind.EXAM_MOCK, MapKind.EXAM_PRACTICE -> {
                        StudyPlans.pendingOpen = appTestId(test.key)
                        WsState.saveSection(context, if (n.kind == MapKind.EXAM_PRACTICE) "PRAC" else "REAL")
                        onPapers()
                    }
                }
            }, onRestudy = {
                QuizRequest.prep = PrepRun(test.key, 0, "", PrepRunKind.RESTUDY, "${test.name} · Restudy", emptyList())
                onQuiz()
            })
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

/** the test list: each test with where the learner is, the exam-date banner, and a way to the old Tests screens */
@Composable
private fun Chooser(vm: PrepViewModel, onPick: (String) -> Unit, onPapers: () -> Unit) {
    val context = LocalContext.current
    val tests = vm.policy?.tests.orEmpty()
    val last = vm.lastTest
    val levels = vm.policy?.levels ?: 12
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Choose your test", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onBackground) }
        items(tests, key = { it.key }) { t ->
            val pct = vm.percents[t.key] ?: 0
            val level = vm.currentLevels[t.key] ?: 1
            val mine = t.key == last
            Surface(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Open the ${t.name} path") { onPick(t.key) },
                shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface,
                border = if (mine) BorderStroke(2.dp, Blue) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        Text(if (pct >= 100) "Done" else if (pct > 0 || mine) "Continue" else "Start", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (mine) Blue else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Level $level of $levels · Class $level" + if (t.bps > 0) " · BPS-${t.bps}" else "", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth().heightIn(min = 5.dp), color = Green, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }
        if (last != null) item(key = "exam-banner") {
            val name = tests.firstOrNull { it.key == last }?.name ?: last
            var day by remember(last) { mutableStateOf(ExamDates.get(context, last)) }
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), color = Gold.copy(alpha = .18f)) {
                Box(Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) { ExamRow(name, day) { day = it; ExamDates.set(context, last, it) } }
            }
        }
        item(key = "old") {
            Text(
                "Old test lists and all papers: Menu, Papers and tests", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Papers and tests", onClick = onPapers).padding(vertical = 8.dp),
            )
        }
    }
}

private sealed interface PathRow { val key: String }
private data class LevelRow(val level: MapLevel, val open: Boolean) : PathRow { override val key get() = "lv-${level.level}" }
private data class DoneRow(val to: Int) : PathRow { override val key get() = "done" }
private data class UnitRow(val level: Int, val unit: MapUnit) : PathRow { override val key get() = "u-$level-${unit.title}" }
private data class NodeRow(val node: MapNode, val shift: Int) : PathRow { override val key get() = "n-${node.level}-${node.id}" }
private data class ExamBannerRow(val open: Boolean, val ready: Boolean) : PathRow { override val key get() = "exam" }
private data class NoteRow(val text: String) : PathRow { override val key get() = "note" }

/** the path as a flat list of rows: level banners, unit banners and round nodes in a zigzag */
private fun rowsOf(vm: PrepViewModel): List<PathRow> {
    val levels = vm.map
    if (levels.isEmpty()) return emptyList()
    val current = levels.firstOrNull { it.status != LevelStatus.DONE }?.level ?: levels.last().level
    val shown = if (vm.expanded == 0) current else vm.expanded
    val out = ArrayList<PathRow>()
    val doneRun = levels.takeWhile { it.status == LevelStatus.DONE }.size
    if (doneRun >= 2 && !vm.showDone) out += DoneRow(doneRun)
    for (l in levels) {
        if (l.level <= doneRun && doneRun >= 2 && !vm.showDone) continue
        val open = l.level == shown
        out += LevelRow(l, open)
        if (!open) continue
        var i = 0
        for (u in l.units) {
            out += UnitRow(l.level, u)
            for (n in u.nodes) out += NodeRow(n, listOf(0, 34, 60, 34)[i++ % 4])
        }
        for (n in l.tail) out += NodeRow(n, listOf(0, 34, 60, 34)[i++ % 4])
    }
    val allDone = levels.all { it.status == LevelStatus.DONE }
    val examOpen = vm.expanded == 13 || (vm.expanded == 0 && allDone)
    out += ExamBannerRow(examOpen, allDone)
    if (examOpen) { var i = 0; for (n in vm.exam) out += NodeRow(n, listOf(0, 34, 60, 34)[i++ % 4]) }
    out += NoteRow("Wrong answers return as Restudy. Every finish keeps your streak.")
    return out
}

@Composable
private fun PathMap(vm: PrepViewModel, test: PolicyTest, paid: Boolean, play: PlayState, onNode: (MapNode) -> Unit, onRestudy: () -> Unit) {
    if (vm.map.isEmpty()) { Centered(if (vm.working) "Building your path…" else "No questions for this test yet."); return }
    val policy = vm.policy ?: return
    val rows = rowsOf(vm)
    val state = rememberLazyListState()
    val currentIndex = rows.indexOfFirst { it is NodeRow && it.node.state == NodeState.CURRENT }
    LaunchedEffect(test.key, vm.map.isNotEmpty(), vm.expanded) { if (currentIndex > 0) state.scrollToItem(maxOf(0, currentIndex - 2)) }
    LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (vm.restudyCount > 0) item(key = "restudy") {
            OutlinedButton(onClick = onRestudy, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp), shape = RoundedCornerShape(12.dp)) { Text("Practice mistakes · ${vm.restudyCount} to master") }
        }
        items(rows, key = { it.key }) { row ->
            when (row) {
                is LevelRow -> LevelBanner(row.level, row.open) { vm.expanded = if (row.open) -1 else row.level.level }
                is DoneRow -> Banner("Levels 1 to ${row.to} done", "Class 1 to Class ${row.to} cleared", Green.copy(alpha = .18f), MaterialTheme.colorScheme.onSurface) { vm.showDone = true }
                is UnitRow -> UnitBanner(row.unit)
                is NodeRow -> Node(row.node, row.shift, locked = row.node.level > 0 && !paid && !PrepPlan.isFree(policy, row.node.level, maxOf(1, row.node.stepNo)) && (row.node.kind == MapKind.READ || row.node.kind == MapKind.PRACTICE), onClick = { onNode(row.node) })
                is ExamBannerRow -> Banner("Exam room", "Past papers, then the mock", if (row.ready) Blue.copy(alpha = .18f) else MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface) { vm.expanded = if (row.open) -1 else 13 }
                is NoteRow -> Text(row.text, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 14.dp))
            }
        }
    }
}

@Composable
private fun Banner(title: String, subtitle: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(top = 10.dp).clickable(role = Role.Button, onClickLabel = title, onClick = onClick), shape = RoundedCornerShape(12.dp), color = bg) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = fg)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LevelBanner(l: MapLevel, open: Boolean, onToggle: () -> Unit) {
    val bg = when (l.status) { LevelStatus.DONE -> Green.copy(alpha = .18f); LevelStatus.CURRENT -> Blue.copy(alpha = .20f); LevelStatus.FUTURE -> MaterialTheme.colorScheme.surfaceVariant }
    Surface(Modifier.fillMaxWidth().padding(top = 10.dp).clickable(role = Role.Button, onClickLabel = l.title, onClick = onToggle), shape = RoundedCornerShape(12.dp), color = bg) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(l.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(l.subtitle + if (l.status != LevelStatus.DONE && l.percent > 0) " · ${l.percent}%" else "", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(if (l.status == LevelStatus.DONE) "✓" else if (open) "▴" else "▾", fontSize = 16.sp, color = if (l.status == LevelStatus.DONE) Green else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun UnitBanner(u: MapUnit) {
    Surface(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp), shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(u.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(u.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun icon(k: MapKind) = when (k) {
    MapKind.READ -> "📖"; MapKind.PRACTICE -> "🧠"; MapKind.WORDS -> "🔤"; MapKind.PAPER -> "📄"; MapKind.CHECKPOINT -> "🚩"
    MapKind.EXAM_PRACTICE -> "🧠"; MapKind.EXAM_REAL -> "📄"; MapKind.EXAM_MOCK -> "🏆"
}

/** a round node: done (green tick), the one to do now (big, blue, with "Start"), open, or locked by a plan */
@Composable
private fun Node(n: MapNode, shift: Int, locked: Boolean, onClick: () -> Unit) {
    val cur = n.state == NodeState.CURRENT
    val done = n.state == NodeState.DONE
    val bg = when { done -> Green; cur -> Blue; else -> MaterialTheme.colorScheme.surfaceVariant }
    val fg = when { done -> Color(0xFF06240F); cur -> Color.White; else -> MaterialTheme.colorScheme.onSurface }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClickLabel = n.title, onClick = onClick).padding(start = shift.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(if (cur) 60.dp else 50.dp).clip(CircleShape).background(bg),
            contentAlignment = Alignment.Center,
        ) { Text(if (done) "✓" else if (locked) "🔒" else icon(n.kind), color = fg, fontWeight = FontWeight.Bold, fontSize = if (cur) 24.sp else 20.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(n.title, fontWeight = if (cur) FontWeight.Bold else FontWeight.Medium, fontSize = 14.sp, maxLines = 2, color = MaterialTheme.colorScheme.onBackground)
            val hint = when {
                locked -> "A plan opens this"
                cur && n.kind == MapKind.PRACTICE -> "Start · up to ${PrepMap.maxXp(minOf(PrepPlan.SESSION, n.set.size))} XP"
                cur -> "Start · ${n.hint}"
                done -> "Done"
                else -> n.hint
            }
            Text(hint, fontSize = 12.sp, color = if (cur && !locked) Blue else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
