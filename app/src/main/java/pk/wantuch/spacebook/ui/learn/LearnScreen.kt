package pk.wantuch.spacebook.ui.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import javax.inject.Inject

@HiltViewModel
class LearnViewModel @Inject constructor(private val library: LibraryRepository) : ViewModel() {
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

    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Learn", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.onBackground)
                OutlinedButton(onClick = onLibrary, shape = RoundedCornerShape(12.dp)) { Text("All books", fontSize = 13.sp) }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cat.classes, key = { it.id }) { c -> Chip(c.name, c.id == cls.id) { classId = c.id; app.setClass(c.id) } }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                items(cls.subjects, key = { it.id }) { s -> Chip("${s.emoji} ${s.name}", s.id == subject?.id) { subjectId = s.id } }
            }
        }
        if (subject == null || nodes.isEmpty()) {
            item { Text("No chapters here yet.", Modifier.padding(vertical = 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            return@LazyColumn
        }
        item {
            Column(Modifier.padding(top = 10.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("$done of $total chapters done", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                when {
                    next != null -> Button(
                        onClick = { onOpenChapter(subject.id, next.index) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color(0xFF06240F)),
                    ) { Text(if (done == 0) "Start: ${next.title}" else "Continue: ${next.title}", fontWeight = FontWeight.Bold, maxLines = 1) }
                    locked != null -> Button(
                        onClick = { onOpenChapter(subject.id, locked.index) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color(0xFF3A2A00)),
                    ) { Text("Unlock the next chapters", fontWeight = FontWeight.Bold) }
                    else -> Button(onClick = { onQuiz(subject.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp)) { Text("Take the subject quiz", fontWeight = FontWeight.Bold) }
                }
            }
        }
        items(nodes, key = { it.index }) { n ->
            val shift = listOf(0, 40, 80, 40)[n.index % 4]
            Row(Modifier.fillMaxWidth().padding(start = shift.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Node(n) { if (n.isQuiz) onQuiz(subject.id) else onOpenChapter(subject.id, n.index) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(n.title, fontWeight = if (n.state == NodeState.CURRENT) FontWeight.Bold else FontWeight.Medium, fontSize = 14.sp, maxLines = 2, color = MaterialTheme.colorScheme.onBackground)
                    Text(stateLabel(n), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun stateLabel(n: PathNode) = when (n.state) {
    NodeState.DONE -> "Done"
    NodeState.CURRENT -> if (n.isQuiz) "Ready" else "Up next"
    NodeState.OPEN -> if (n.isQuiz) "After the chapters" else "Open"
    NodeState.LOCKED -> "Needs a plan"
}

@Composable
private fun Node(n: PathNode, onClick: () -> Unit) {
    val (bg, fg, label) = when (n.state) {
        NodeState.DONE -> Triple(Green, Color(0xFF06240F), "✓")
        NodeState.CURRENT -> Triple(Blue, Color.White, if (n.isQuiz) "🏆" else "▶")
        NodeState.OPEN -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface, if (n.isQuiz) "🏆" else "${n.index + 1}")
        NodeState.LOCKED -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, "🔒")
    }
    val size = if (n.state == NodeState.CURRENT) 64.dp else 52.dp
    Box(
        Modifier.size(size).clip(CircleShape).background(bg).clickable(role = Role.Button, onClickLabel = n.title, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = fg, fontWeight = FontWeight.Bold, fontSize = if (n.state == NodeState.CURRENT) 22.sp else 18.sp) }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(20.dp))
            .background(if (selected) Blue else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface, maxLines = 1) }
}
