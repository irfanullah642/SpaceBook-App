package pk.wantuch.spacebook.ui.learn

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.alpha
import kotlinx.coroutines.flow.stateIn
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import pk.wantuch.spacebook.domain.model.LearnPath
import pk.wantuch.spacebook.domain.model.NodeState
import pk.wantuch.spacebook.domain.model.PathNode
import pk.wantuch.spacebook.domain.model.ReadingPosition
import pk.wantuch.spacebook.domain.repository.LibraryRepository
import pk.wantuch.spacebook.ui.AppViewModel
import pk.wantuch.spacebook.ui.prep.ChunkyButton
import pk.wantuch.spacebook.ui.prep.ChunkyNode
import pk.wantuch.spacebook.ui.prep.GameBanner
import pk.wantuch.spacebook.ui.prep.IslandCard
import pk.wantuch.spacebook.ui.prep.KeyDialog
import pk.wantuch.spacebook.ui.prep.MascotSlot
import pk.wantuch.spacebook.ui.prep.NodeLook
import pk.wantuch.spacebook.ui.prep.NodeText
import pk.wantuch.spacebook.ui.prep.edge
import pk.wantuch.spacebook.ui.prep.subjectLook
import javax.inject.Inject

@HiltViewModel
class LearnViewModel @Inject constructor(private val library: LibraryRepository, private val play: pk.wantuch.spacebook.domain.repository.PlayStore) : ViewModel() {
    val playState: kotlinx.coroutines.flow.StateFlow<pk.wantuch.spacebook.domain.model.PlayState> =
        play.state.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, pk.wantuch.spacebook.domain.model.PlayState())
    /** finished chapters pay reading XP once (domain.model.creditChapters); the badge "Bookworm" counts them */
    fun creditDone(keys: List<String>) { if (keys.isNotEmpty()) viewModelScope.launch { play.creditChapters(keys) } }
    /** where the learner stopped in a subject (null: not started) */
    suspend fun position(subjectId: String): ReadingPosition? = library.position(subjectId)
}

private val Green = Color(0xFF3FB950)
private val Blue = Color(0xFF4C9AFF)
private val Gold = Color(0xFFF5C542)

/**
 * The Learn tab (SpaceBook 2.0): the learner's class and subject, and the subject as a path of chapters (domain.model.LearnPath): done,
 * the one to do now, the ones after it, and the ones a plan unlocks. One big Continue button always says what to do next.
 */
@Composable
fun LearnScreen(
    app: AppViewModel,
    onOpenChapter: (subjectId: String, chapter: Int) -> Unit,
    onQuiz: (subjectId: String) -> Unit,
    onLibrary: () -> Unit,
    vm: LearnViewModel = hiltViewModel(),
) {
    val state by app.state.collectAsStateWithLifecycle()
    val catalog by app.catalog.collectAsStateWithLifecycle()
    val entitlements by app.entitlements.collectAsStateWithLifecycle()
    val cat = catalog
    if (cat == null || cat.classes.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Loading your books…", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        return
    }
    var classId by rememberSaveable(state.classId) { mutableStateOf(state.classId.ifBlank { cat.classes.first().id }) }
    val cls = cat.cls(classId) ?: cat.classes.first()
    var subjectId by rememberSaveable(cls.id) { mutableStateOf(cls.subjects.firstOrNull()?.id.orEmpty()) }
    val subject = cls.subjects.firstOrNull { it.id == subjectId } ?: cls.subjects.firstOrNull()
    val position by produceState<ReadingPosition?>(null, subject?.id) { value = subject?.id?.let { vm.position(it) } }
    val nodes = remember(subject, position, entitlements) {
        subject?.let { s -> LearnPath.of(s.chapters, position) { i -> app.canRead(s.id, i) } }.orEmpty()
    }
    val next = LearnPath.next(nodes)
    val locked = LearnPath.firstLocked(nodes)
    val (done, total) = LearnPath.progress(nodes)
    val playNow by vm.playState.collectAsStateWithLifecycle()
    val stat = playNow.subjectStats[subject?.id.orEmpty()] ?: pk.wantuch.spacebook.domain.model.SubjectStat()
    val crowns = pk.wantuch.spacebook.domain.model.crownsOf(stat)
    androidx.compose.runtime.LaunchedEffect(subject?.id, done) {
        val s = subject ?: return@LaunchedEffect
        vm.creditDone(nodes.filter { it.state == NodeState.DONE && !it.isQuiz }.map { "${s.id}:${it.index}" })
    }

    var askKey by remember { mutableStateOf<PathNode?>(null) }
    askKey?.let { k -> KeyDialog("The next chapters open with a SpaceBook plan.", onGet = { askKey = null; onOpenChapter(subject?.id.orEmpty(), k.index) }, onDismiss = { askKey = null }) }
    val look = subjectLook(subject?.name.orEmpty())

    Column(Modifier.fillMaxSize()) {
        GameBanner(
            "${cls.name.uppercase()}", if (subject == null) "Learn" else "${subject.name} · $done of $total chapters", look.emoji,
            Color(look.color), lerp(Color(look.color), Color.Black, .25f),
        )
        Box(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Learn", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.onBackground)
                        OutlinedButton(onClick = onLibrary, shape = RoundedCornerShape(12.dp), modifier = Modifier.heightIn(min = 48.dp)) { Text("All books", fontSize = 13.sp) }
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                        items(cat.classes, key = { it.id }) { c -> Chip(c.name, c.id == cls.id) { classId = c.id; app.setClass(c.id) } }
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(top = 2.dp, bottom = 6.dp)) {
                        items(cls.subjects, key = { it.id }) { s -> Chip("${s.emoji} ${s.name}", s.id == subject?.id) { subjectId = s.id } }
                    }
                }
                if (subject == null || nodes.isEmpty()) {
                    item { Text("No chapters here yet.", Modifier.padding(vertical = 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    return@LazyColumn
                }
                item {
                    IslandCard("${subject.name} · ${cls.name} book", "$done of $total chapters done", if (total > 0) "${done * 100 / total}%" else "", look, modifier = Modifier.padding(top = 8.dp))
                    CrownsRow(stat, crowns)
                }
                items(nodes, key = { it.index }) { n ->
                    val shift = listOf(0, 40, 80, 40)[n.index % 4]
                    val cur = n.state == NodeState.CURRENT
                    val nodeLook = when {
                        n.state == NodeState.LOCKED -> NodeLook.GATE
                        n.state == NodeState.DONE -> NodeLook.DONE
                        n.isQuiz -> NodeLook.CHEST
                        cur -> NodeLook.CURRENT
                        else -> NodeLook.OPEN
                    }
                    val glyph = when {
                        n.state == NodeState.LOCKED -> "🗝️"
                        n.state == NodeState.DONE -> if (n.isQuiz) "🎁" else "✓"
                        n.isQuiz -> "🧰"
                        cur -> "▶"
                        else -> "${n.index + 1}"
                    }
                    val said = n.title + ". " + stateLabel(n)
                    Row(Modifier.fillMaxWidth().padding(start = shift.dp, top = if (cur) 14.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
                        ChunkyNode(
                            nodeLook, glyph, said, progress = if (cur && !n.isQuiz) 0f else -1f, star = n.state == NodeState.DONE && !n.isQuiz,
                            wobble = n.isQuiz && cur, start = cur,
                        ) { if (n.state == NodeState.LOCKED) askKey = n else if (n.isQuiz) onQuiz(subject.id) else onOpenChapter(subject.id, n.index) }
                        Spacer(Modifier.width(8.dp))
                        NodeText(n.title, stateLabel(n), n.state == NodeState.LOCKED, null, false, Modifier.weight(1f))
                        if (cur) MascotSlot(Modifier.padding(start = 6.dp))
                    }
                }
            }
            if (subject != null && nodes.isNotEmpty()) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp)) {
                when {
                    next != null -> ChunkyButton(
                        if (done == 0) "START: ${next.title}" else "CONTINUE: ${next.title}", Green, Color(0xFF2A8A3A), Color(0xFF06240F),
                    ) { onOpenChapter(subject.id, next.index) }
                    locked != null -> ChunkyButton("GET THE KEY FOR THE NEXT CHAPTERS", Gold, Color(0xFFC99A12), Color(0xFF5A3A00)) { askKey = locked }
                    else -> ChunkyButton("TAKE THE SUBJECT QUIZ", Blue, Color(0xFF2B6FD1), Color.White) { onQuiz(subject.id) }
                }
            }
        }
    }
}

@Composable
private fun CrownsRow(stat: pk.wantuch.spacebook.domain.model.SubjectStat, crowns: Int) {
    val more = pk.wantuch.spacebook.domain.model.nextCrownIn(stat)
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(pk.wantuch.spacebook.domain.model.MAX_CROWNS) { i -> Text("👑", fontSize = 20.sp, modifier = Modifier.padding(end = 2.dp).alpha(if (i < crowns) 1f else .22f)) }
        Spacer(Modifier.width(8.dp))
        Text(
            if (crowns >= pk.wantuch.spacebook.domain.model.MAX_CROWNS) "Subject master!" else if (more > 0) "$more more right answers for the next crown" else "Get 60% right to earn the next crown",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun stateLabel(n: PathNode) = when (n.state) {
    NodeState.DONE -> "Done"
    NodeState.CURRENT -> if (n.isQuiz) "Ready · open the chest" else "Up next"
    NodeState.OPEN -> if (n.isQuiz) "After the chapters" else "Open"
    NodeState.LOCKED -> "Key needed"
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.padding(bottom = 3.dp).edge(if (selected) Color(0xFF2B6FD1) else cs.outlineVariant, 20.dp, 3.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(20.dp))
            .background(if (selected) Blue else cs.surfaceVariant)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = if (selected) Color.White else cs.onSurface, maxLines = 1) }
}
