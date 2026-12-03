package pk.wantuch.spacebook.ui.prep

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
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
import kotlinx.coroutines.delay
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
import pk.wantuch.spacebook.ui.practice.testprep.TestSessions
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
        // the questions themselves (needed once a round starts) are read quietly while the learner looks at the path
        viewModelScope.launch(Dispatchers.Default) { delay(1500); runCatching { bank.byId() } }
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
                tellSpaco(chosen ?: test(lastTest))
            }
            working = false
        }
    }

    private var doneBefore = -1

    /** the learner's exam date and the finished nodes go to Spaco (his "exam soon" mood and "step done" cheer) */
    private fun tellSpaco(t: PolicyTest?) {
        if (t == null) return
        val day = ExamDates.get(context, t.key)
        val left = day?.let { pk.wantuch.spacebook.domain.model.ExamCountdown.daysLeft(it, todayNumber()) }?.takeIf { it >= 0 }
        pk.wantuch.spacebook.ui.mascot.MascotHub.update { it.copy(examDaysLeft = left, examName = if (left != null) t.name else "") }
        if (t.key == selected) {
            val done = map.sumOf { l -> l.nodes.count { it.state == NodeState.DONE } }
            if (doneBefore in 0 until done) pk.wantuch.spacebook.ui.mascot.MascotHub.event(pk.wantuch.spacebook.domain.mascot.MascotEvent.NODE_DONE)
            doneBefore = done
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
        if (key != null) working = true       // so the screen shows the loader, not "No questions", until the path is built
        viewModelScope.launch { recompute() }
    }

    suspend fun chapterFor(subjectId: String): Int = runCatching { library.position(subjectId)?.chapterIndex ?: 0 }.getOrDefault(0)
}

/**
 * The Prep tab (SpaceBook 2.0), drawn as a game map: choose a test (a "world" card), then walk its path of chunky round nodes: 12 levels (Level N
 * is the Class N books), each with a book island for every subject of the test (Read, then Practice rounds), then Words, the level's past paper
 * and a chest (the checkpoint); after Level 12, the Exam room. A banner on top says where you are. Where a plan opens a node it shows a golden
 * key. Every answer feeds the one progress engine (XP, streak, daily goal). Nothing is locked, except what a plan opens.
 */
@Composable
fun PrepScreen(
    paid: Boolean,
    onOpenChapter: (subjectId: String, chapter: Int) -> Unit,
    onQuiz: () -> Unit,
    onWords: () -> Unit,
    onPapers: () -> Unit,
    /** a Past paper / Exam room node: open exactly that test section (test id, "REAL" or "PRAC", paper id or "") on its own; Back returns here */
    onPaper: (test: String, section: String, paper: String) -> Unit,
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
    var askKey by remember { mutableStateOf(false) }
    if (askKey) KeyDialog("The next rounds open with a SpaceBook plan.", onGet = { askKey = false; onUnlock() }, onDismiss = { askKey = false })

    Column(Modifier.fillMaxSize()) {
        TopStrip(title = test?.name ?: "Prep", play = play, onBack = if (test != null) ({ vm.select(null) }) else null, onStreak = onStreak)
        when {
            vm.loading -> PathSkeleton("Getting your tests ready…")
            vm.policy == null -> Centered("The test plans could not be read. Update the app and try again.")
            test == null -> Chooser(vm, onPick = { vm.select(it) }, onPapers = onPapers)
            else -> PathMap(vm, test, paid, onNode = { n ->
                val policy = vm.policy ?: return@PathMap
                val free = n.level == 0 || PrepPlan.isFree(policy, n.level, maxOf(1, n.stepNo))
                when (n.kind) {
                    MapKind.PRACTICE -> if (!free && !paid) askKey = true else if (n.set.isNotEmpty()) {
                        QuizRequest.prep = PrepRun(test.key, n.level, n.code, PrepRunKind.STEP, "${test.name} · Level ${n.level} ${n.title.removePrefix("Practice: ")}", n.set)
                        onQuiz()
                    }
                    MapKind.READ -> if (!free && !paid) askKey = true else scope.launch {
                        PrepStore.openedNow(context, test.key, n.id)
                        onOpenChapter(n.book, vm.chapterFor(n.book))
                    }
                    MapKind.WORDS -> { PrepStore.openedNow(context, test.key, n.id); onWords() }
                    MapKind.CHECKPOINT -> {
                        val ids = PrepPlan.testOutIds(test, PrepPlan.levelSets(test, n.level, vm.booksForMap(), vm.idsForMap()))
                        if (!PrepPlan.isFree(policy, n.level, 1) && !paid) askKey = true
                        else if (ids.isNotEmpty()) {
                            QuizRequest.prep = PrepRun(test.key, n.level, "", PrepRunKind.TESTOUT, "${test.name} · Level ${n.level} checkpoint", ids, PrepPlan.TEST_OUT_PASS)
                            onQuiz()
                        }
                    }
                    MapKind.PAPER, MapKind.EXAM_REAL, MapKind.EXAM_MOCK, MapKind.EXAM_PRACTICE -> {
                        onPaper(appTestId(test.key), if (n.kind == MapKind.EXAM_PRACTICE) "PRAC" else "REAL", if (n.kind == MapKind.PAPER) PrepPlan.paperId(test, n.level).orEmpty() else "")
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
        if (onBack != null) TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) { Text("‹ Tests", fontSize = 14.sp) }
        Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f).padding(start = if (onBack == null) 4.dp else 0.dp), color = MaterialTheme.colorScheme.onBackground)
        Row(Modifier.clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button, onClickLabel = "Streak", onClick = onStreak).heightIn(min = 48.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("🔥 ${play.streakAt(today)}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Orange)
            Text("⭐ ${play.xp}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Gold)
            Text("🎯 ${play.answeredAt(today)}/${play.dailyGoal}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (play.answersDone(today)) Green else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** the test list as worlds: the one in progress as a big glowing Continue card, the others as colourful cards, the exam-date banner, and a way to the old Tests screens */
@Composable
private fun Chooser(vm: PrepViewModel, onPick: (String) -> Unit, onPapers: () -> Unit) {
    val context = LocalContext.current
    val tests = vm.policy?.tests.orEmpty()
    val last = vm.lastTest
    val levels = vm.policy?.levels ?: 12
    val hero = tests.firstOrNull { it.key == last }
    val rest = tests.filter { it.key != hero?.key }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (hero != null) item(key = "hero") {
            val pct = vm.percents[hero.key] ?: 0
            val level = vm.currentLevels[hero.key] ?: 1
            HeroCard(hero, pct, level, levels) { onPick(hero.key) }
        }
        item(key = "head") { Text(if (hero != null) "More worlds" else "Choose your world", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onBackground) }
        items(rest.chunked(2), key = { it.first().key }) { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (t in pair) {
                    val pct = vm.percents[t.key] ?: 0
                    WorldCard(t, pct, clearedLevels(pct, vm.currentLevels[t.key] ?: 1, levels), levels, Modifier.weight(1f)) { onPick(t.key) }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (last != null) item(key = "exam-banner") {
            val name = tests.firstOrNull { it.key == last }?.name ?: last
            var day by remember(last) { mutableStateOf(ExamDates.get(context, last)) }
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = Gold.copy(alpha = .18f)) {
                Box(Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) { ExamRow(name, day) { day = it; ExamDates.set(context, last, it) } }
            }
        }
        item(key = "old") {
            Text(
                "Old test lists and all papers: Menu, Papers and tests", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClickLabel = "Papers and tests", onClick = onPapers).padding(vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun PercentRing(pct: Int, modifier: Modifier = Modifier) {
    Box(modifier.size(42.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = 5.dp.toPx()
            val box = Size(size.width - sw, size.height - sw)
            drawArc(Color.White.copy(alpha = .3f), 0f, 360f, false, Offset(sw / 2, sw / 2), box, style = Stroke(sw))
            if (pct > 0) drawArc(Color.White, -90f, 360f * pct.coerceAtMost(100) / 100f, false, Offset(sw / 2, sw / 2), box, style = Stroke(sw, cap = StrokeCap.Round))
        }
        Text("$pct%", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
    }
}

private fun subtitleOf(t: PolicyTest) = t.fullName.substringAfter("– ", "").trim()

@Composable
private fun HeroCard(t: PolicyTest, pct: Int, level: Int, levels: Int, onClick: () -> Unit) {
    val look = worldLook(t.key)
    val top = Color(look.top); val bottom = Color(look.bottom)
    val reduce = rememberReduceMotion()
    val pulse by rememberPulse(reduce, 1300)
    val shape = RoundedCornerShape(22.dp)
    val done = pct >= 100
    val cleared = clearedLevels(pct, level, levels)
    Box(
        Modifier.fillMaxWidth().padding(bottom = 5.dp).edge(lerp(bottom, Color.Black, .35f), 22.dp, 5.dp).clip(shape)
            .background(Brush.linearGradient(listOf(top, bottom))).border(3.dp, Gold.copy(alpha = .2f + .7f * pulse), shape)
            .clickable(role = Role.Button, onClickLabel = "Continue the ${t.name} path", onClick = onClick).padding(14.dp),
    ) {
        Text(look.emoji, fontSize = 44.sp, modifier = Modifier.align(Alignment.TopEnd))
        Column {
            Text(if (done) "DONE · REVISIT" else "CONTINUE · LEVEL $level OF $levels", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White.copy(alpha = .92f))
            Text(t.name, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(listOf(subtitleOf(t), "Class $level books", "BPS-${t.bps}").filter { it.isNotBlank() && it != "BPS-0" }.joinToString(" · ") + " · $pct%", fontSize = 12.5.sp, color = Color.White.copy(alpha = .95f), maxLines = 2)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (i in 1..levels) Box(Modifier.size(13.dp).background(if (i <= cleared) Gold else Color.White.copy(alpha = .3f), CircleShape))
            }
            Box(Modifier.padding(top = 12.dp).fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                Text("▶  CONTINUE", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF1A3A7A))
            }
        }
    }
}

@Composable
private fun WorldCard(t: PolicyTest, pct: Int, cleared: Int, levels: Int, modifier: Modifier, onClick: () -> Unit) {
    val look = worldLook(t.key)
    val top = Color(look.top); val bottom = Color(look.bottom)
    val shape = RoundedCornerShape(18.dp)
    val tag = if (pct >= 100) "Done 👑" else if (pct > 0) "Continue" else "Start"
    Box(
        modifier.padding(bottom = 5.dp).edge(lerp(bottom, Color.Black, .35f), 18.dp, 5.dp).clip(shape)
            .background(Brush.linearGradient(listOf(top, bottom)))
            .clickable(role = Role.Button, onClickLabel = "Open the ${t.name} path", onClick = onClick).heightIn(min = 160.dp).padding(10.dp),
    ) {
        PercentRing(pct, Modifier.align(Alignment.TopEnd))
        Column(Modifier.align(Alignment.TopStart).padding(end = 40.dp)) {
            Text(look.emoji, fontSize = 30.sp)
            Text(t.name, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 2, modifier = Modifier.padding(top = 4.dp))
        }
        Column(Modifier.align(Alignment.BottomStart)) {
            Text(listOf(subtitleOf(t), if (t.bps > 0) "BPS-${t.bps}" else "").filter { it.isNotBlank() }.joinToString("\n"), fontSize = 11.sp, color = Color.White.copy(alpha = .93f), maxLines = 2, modifier = Modifier.padding(bottom = 4.dp, end = 44.dp))
            Text(tag, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.background(Color.Black.copy(alpha = .25f), RoundedCornerShape(10.dp)).padding(horizontal = 9.dp, vertical = 3.dp))
        }
        if (cleared > 0) Text(if (cleared >= levels) "👑" else "★ $cleared", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.BottomEnd))
    }
}

private sealed interface PathRow { val key: String }
private data class LevelRow(val level: MapLevel, val open: Boolean) : PathRow { override val key get() = "lv-${level.level}" }
private data class DoneRow(val to: Int) : PathRow { override val key get() = "done" }
private data class UnitRow(val level: Int, val unit: MapUnit) : PathRow { override val key get() = "u-$level-${unit.title}" }
private data class TailRow(val level: Int) : PathRow { override val key get() = "tail-$level" }
private data class NodeRow(val node: MapNode, val shift: Int) : PathRow { override val key get() = "n-${node.level}-${node.id}" }
private data class ExamBannerRow(val open: Boolean, val ready: Boolean) : PathRow { override val key get() = "exam" }
private data class NoteRow(val text: String) : PathRow { override val key get() = "note" }

private val ZIGZAG = listOf(0, 34, 60, 34)

/** the path as a flat list of rows: level lines, book islands and chunky nodes in a zigzag */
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
            for (n in u.nodes) out += NodeRow(n, ZIGZAG[i++ % 4])
        }
        out += TailRow(l.level)
        for (n in l.tail) out += NodeRow(n, ZIGZAG[i++ % 4])
    }
    val allDone = levels.all { it.status == LevelStatus.DONE }
    val examOpen = vm.expanded == 13 || (vm.expanded == 0 && allDone)
    out += ExamBannerRow(examOpen, allDone)
    if (examOpen) { var i = 0; for (n in vm.exam) out += NodeRow(n, ZIGZAG[i++ % 4]) }
    out += NoteRow("Wrong answers return as Restudy. Every finish keeps your streak.")
    return out
}

private data class Banner(val kicker: String, val title: String, val emoji: String, val top: Long, val bottom: Long)

private fun unitName(u: MapUnit) = u.title.substringBefore(" · ")

/** the banner for the row at [index]: the nearest unit, finish line or Exam room above it */
private fun bannerAt(rows: List<PathRow>, index: Int, test: PolicyTest): Banner {
    if (rows.isEmpty()) return Banner(test.name.uppercase(), test.fullName, worldLook(test.key).emoji, worldLook(test.key).top, worldLook(test.key).bottom)
    var i = index.coerceIn(0, rows.lastIndex)
    var level = 0
    while (i >= 0) {
        when (val r = rows[i]) {
            is UnitRow -> { val s = subjectLook(unitName(r.unit)); return Banner("LEVEL ${r.level} · CLASS ${r.level}", unitName(r.unit) + " · Class ${r.level} book", s.emoji, s.color, s.color) }
            is TailRow -> return Banner("LEVEL ${r.level} · CLASS ${r.level}", "Finish line", "🏁", 0xFF3F8CFF, 0xFF2A5FD1)
            is ExamBannerRow -> return Banner("EXAM ROOM", "Past papers, then the mock", "🏟️", 0xFF8E3FC0, 0xFFC0396B)
            is LevelRow -> { level = r.level.level; break }
            else -> {}
        }
        i--
    }
    val look = worldLook(test.key)
    return Banner(test.name.uppercase(), if (level > 0) "Level $level · Class $level" else test.fullName, look.emoji, look.top, look.bottom)
}

@Composable
private fun PathMap(vm: PrepViewModel, test: PolicyTest, paid: Boolean, onNode: (MapNode) -> Unit, onRestudy: () -> Unit) {
    if (vm.map.isEmpty()) { if (vm.working) PathSkeleton("Getting your path ready…") else Centered("No questions for this test yet."); return }
    val policy = vm.policy ?: return
    val rows = rowsOf(vm)
    val state = rememberLazyListState()
    val lead = if (vm.restudyCount > 0) 1 else 0
    val currentIndex = rows.indexOfFirst { it is NodeRow && it.node.state == NodeState.CURRENT }
    LaunchedEffect(test.key, vm.map.isNotEmpty(), vm.expanded) { if (currentIndex > 0) state.scrollToItem(maxOf(0, currentIndex + lead - 2)) }
    val banner by remember(rows, lead) { derivedStateOf { bannerAt(rows, state.firstVisibleItemIndex - lead, test) } }
    Column(Modifier.fillMaxSize()) {
        GameBanner(banner.kicker, banner.title, banner.emoji, Color(banner.top), Color(banner.bottom))
        LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (vm.restudyCount > 0) item(key = "restudy") {
                ChunkyButton("Practice mistakes · ${vm.restudyCount} to master", Orange, Color(0xFFB86E00), Color(0xFF3A2100), Modifier.padding(bottom = 6.dp), onClick = onRestudy)
            }
            items(rows, key = { it.key }) { row ->
                when (row) {
                    is LevelRow -> LevelLine(row.level, row.open) { vm.expanded = if (row.open) -1 else row.level.level }
                    is DoneRow -> EdgeCard(Green.copy(alpha = .16f), Green.copy(alpha = .4f), { vm.showDone = true }, "Levels 1 to ${row.to} done", Modifier.padding(top = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("✅", fontSize = 22.sp)
                            Column {
                                Text("Levels 1 to ${row.to} done", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                                Text("Class 1 to Class ${row.to} cleared · tap to see them", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    is UnitRow -> {
                        val u = row.unit
                        val total = u.nodes.size
                        val done = u.nodes.count { it.state == NodeState.DONE }
                        val weight = u.title.substringAfter(" · ", "")
                        val hasBook = u.nodes.any { it.kind == MapKind.READ }
                        IslandCard(
                            unitName(u), (if (hasBook) "Class ${row.level} book · " else "") + u.subtitle + if (weight.isNotEmpty()) " · $weight of the exam" else "",
                            if (total > 0) "$done/$total" else "", subjectLook(unitName(u)), dim = u.empty, modifier = Modifier.padding(top = 14.dp),
                        )
                    }
                    is TailRow -> GameDivider("FINISH LINE", MaterialTheme.colorScheme.onSurfaceVariant)
                    is NodeRow -> PathNode(row.node, row.shift, gated = row.node.level > 0 && !paid && !PrepPlan.isFree(policy, row.node.level, maxOf(1, row.node.stepNo)) && (row.node.kind == MapKind.READ || row.node.kind == MapKind.PRACTICE || row.node.kind == MapKind.CHECKPOINT && !PrepPlan.isFree(policy, row.node.level, 1)), onClick = { onNode(row.node) })
                    is ExamBannerRow -> ArenaBanner(row.open, row.ready) { vm.expanded = if (row.open) -1 else 13 }
                    is NoteRow -> Text(row.text, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 14.dp))
                }
            }
        }
    }
}

/** the open level is a line with its name; the other levels are cards you tap to open */
@Composable
private fun LevelLine(l: MapLevel, open: Boolean, onToggle: () -> Unit) {
    val name = "LEVEL ${l.level} · CLASS ${l.level}"
    if (open) { GameDivider(name + if (l.status != LevelStatus.DONE && l.percent > 0) " · ${l.percent}%" else "", if (l.status == LevelStatus.DONE) Green else MaterialTheme.colorScheme.onSurfaceVariant, onToggle); return }
    val cs = MaterialTheme.colorScheme
    val done = l.status == LevelStatus.DONE
    EdgeCard(if (done) Green.copy(alpha = .16f) else cs.surfaceVariant, if (done) Green.copy(alpha = .4f) else cs.outlineVariant, onToggle, l.title, Modifier.padding(top = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(l.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = cs.onSurface)
                Text(l.subtitle + if (!done && l.percent > 0) " · ${l.percent}%" else "", fontSize = 12.sp, color = cs.onSurfaceVariant)
            }
            Text(if (done) "✓" else "▾", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (done) Green else cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun ArenaBanner(open: Boolean, ready: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 5.dp).edge(Color(0xFF2B1560), 20.dp, 5.dp).clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF3A1F7A), Color(0xFF8E3FC0), Color(0xFFC0396B))))
            .clickable(role = Role.Button, onClickLabel = "Exam room", onClick = onClick).heightIn(min = 72.dp).padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🏟️", fontSize = 28.sp)
            Text("Exam room", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(if (ready) "All levels done: past papers, then the mock" else "Past papers, then the mock", fontSize = 12.sp, color = Color.White.copy(alpha = .92f))
            Text(if (open) "▴" else "▾", fontSize = 14.sp, color = Color.White)
        }
    }
}

private fun icon(k: MapKind) = when (k) {
    MapKind.READ -> "📖"; MapKind.PRACTICE -> "🧠"; MapKind.WORDS -> "🔤"; MapKind.PAPER -> "📄"; MapKind.CHECKPOINT -> "🧰"
    MapKind.EXAM_PRACTICE -> "🧠"; MapKind.EXAM_REAL -> "📄"; MapKind.EXAM_MOCK -> "🏆"
}

/** a node of the path: done (green, tick and star), the one to do now (big, gold ring, START), open, a golden key where a plan opens it, a chest at a level's end, or an Exam room node */
@Composable
private fun PathNode(n: MapNode, shift: Int, gated: Boolean, onClick: () -> Unit) {
    val cur = n.state == NodeState.CURRENT
    val done = n.state == NodeState.DONE
    val chest = n.kind == MapKind.CHECKPOINT
    val exam = n.level == 0
    val look = when {
        gated -> NodeLook.GATE
        done -> NodeLook.DONE
        chest -> NodeLook.CHEST
        cur -> NodeLook.CURRENT
        exam -> NodeLook.ARENA
        else -> NodeLook.OPEN
    }
    val glyph = when { gated -> "🗝️"; done -> if (chest) "🎁" else "✓"; else -> icon(n.kind) }
    val paper = n.kind == MapKind.PAPER || n.kind == MapKind.EXAM_REAL
    val hint: String? = when {
        gated -> "Key needed"
        cur && n.kind == MapKind.PRACTICE -> "Start · up to ${PrepMap.maxXp(minOf(PrepPlan.SESSION, n.set.size))} XP"
        cur -> if (paper) "Start" else "Start · ${n.hint}"
        done -> "Done"
        paper -> null
        else -> n.hint
    }
    val badge: String? = when {
        n.kind == MapKind.PRACTICE || n.kind == MapKind.EXAM_PRACTICE -> "Made by SpaceBook"
        paper -> "Past paper" + if (n.kind == MapKind.PAPER && n.hint.isNotBlank()) " · ${n.hint}" else ""
        else -> null
    }
    val said = n.title + ". " + (hint ?: "") + (if (badge != null) ". $badge" else "")
    Row(Modifier.fillMaxWidth().padding(start = shift.dp, top = if (cur) 14.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
        ChunkyNode(
            look, glyph, said, progress = if (cur && n.kind == MapKind.PRACTICE) n.progress else if (cur && !chest) 0f else -1f,
            star = done && !chest, wobble = chest && cur, start = cur, onClick = onClick,
        )
        Spacer(Modifier.width(8.dp))
        NodeText(n.title, hint, gated, badge, paper, Modifier.weight(1f))
        if (cur) MascotSlot(Modifier.padding(start = 6.dp))
    }
}
