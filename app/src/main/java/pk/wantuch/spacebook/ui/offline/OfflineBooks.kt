package pk.wantuch.spacebook.ui.offline

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pk.wantuch.spacebook.domain.repository.OfflineRepository
import pk.wantuch.spacebook.ui.components.SbIcons

/*
 * Offline books (Irfan, 2026-11-30), the same as the website's (public/sb-offbooks.js): a download icon beside the arrow on every book card.
 * It never starts a download by itself: a window asks first. A free account is told to buy a plan; a paid one confirms; while it downloads
 * the icon is a progress ring with the percentage; once the whole book is on the phone it carries a green tick. "Offline books" (the chip
 * on the book page, the grid on Home) lists what is stored.
 */

/** a book that is completely on the phone */
data class StoredBook(val id: String, val classId: String, val name: String, val bytes: Long)

internal fun classLabel(classId: String): String {
    val n = Regex("^cls(\\d+)").find(classId)?.groupValues?.get(1)
    return if (n != null) "Class $n" else when (classId) { "cls-pg" -> "Play Group"; "cls-nur" -> "Nursery"; "cls-kg" -> "Kindergarten"; else -> classId.removePrefix("cls-").replaceFirstChar { it.uppercase() } }
}

@HiltViewModel
class OfflineBooksViewModel @javax.inject.Inject constructor(private val offline: OfflineRepository) : ViewModel() {
    val progress = offline.progress

    /** the books whose every file is on the phone, recounted whenever files were added or removed */
    @OptIn(ExperimentalCoroutinesApi::class)
    val stored: StateFlow<List<StoredBook>> = offline.revision.mapLatest {
        withContext(Dispatchers.IO) {
            val map = offline.map()
            val known = HashMap<String, Boolean>()
            map.subjects.filter { it.value.files.isNotEmpty() }.mapNotNull { (id, s) ->
                if (offline.stat(map, listOf(id), known).complete) StoredBook(id, s.classId, s.name, s.bytes) else null
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** bytes still to download for a book (0 = stored) */
    suspend fun missingBytes(id: String): Long = withContext(Dispatchers.IO) {
        val map = offline.map()
        offline.stat(map, listOf(id)).let { it.totalBytes - it.doneBytes }
    }

    fun start(id: String, label: String) = offline.start(listOf(id), label)
    fun remove(id: String) { viewModelScope.launch { offline.remove(offline.map(), listOf(id)) } }
}

private val Navy1 = Color(0xFF0F2A6B)
private val Navy2 = Color(0xFF081538)
private val Cyan = Color(0xFF22D3EE)

/** the percentage of this book's own download, or null when it is not downloading */
@Composable
private fun rememberPercent(vm: OfflineBooksViewModel, id: String): Int? {
    val p by vm.progress.collectAsStateWithLifecycle()
    val q = p ?: return null
    if (q.finished || !q.subjects.split(',').contains(id)) return null
    return if (q.totalBytes > 0) (q.doneBytes * 100 / q.totalBytes).toInt().coerceIn(0, 99) else 0
}

/**
 * The round download icon beside a book's arrow. [allowed]: the account may save this book (a plan covers it); [onBuy] opens the plans.
 * A stored book shows a tick; pressing it offers to remove the book.
 */
@Composable
fun OfflineDlButton(subjectId: String, name: String, allowed: Boolean, onBuy: () -> Unit, modifier: Modifier = Modifier, size: Dp = 30.dp, vm: OfflineBooksViewModel = hiltViewModel()) {
    val stored by vm.stored.collectAsStateWithLifecycle()
    val pct = rememberPercent(vm, subjectId)
    val done = pct == null && stored.any { it.id == subjectId }
    var ask by remember(subjectId) { mutableStateOf(false) }
    val label = when { pct != null -> "Downloading $pct percent"; done -> "Saved for offline reading. Press to remove."; else -> "Download $name for offline reading" }
    Box(
        modifier.size(size).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(size).clip(CircleShape).background(if (done) Color(0xFF0F5132) else Color(0xFF0B1F5C)).border(2.dp, Color.White, CircleShape)
                .clickable(role = Role.Button) { ask = true },
            contentAlignment = Alignment.Center,
        ) {
            if (pct != null) Text("$pct%", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
            else Icon(SbIcons.Download, null, tint = Color.White, modifier = Modifier.size(size * 0.55f))
        }
        if (pct != null) Canvas(Modifier.requiredSize(size + 10.dp)) {
            val w = 3.dp.toPx(); val inset = w / 2
            val sz = Size(this.size.width - w, this.size.height - w)
            drawArc(Color.White.copy(alpha = 0.28f), 0f, 360f, false, topLeft = Offset(inset, inset), size = sz, style = Stroke(w))
            drawArc(Cyan, -90f, 360f * pct / 100f, false, topLeft = Offset(inset, inset), size = sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        if (done) Box(
            Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp).size(16.dp).clip(CircleShape).background(Color(0xFF16A34A)).border(2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text("✓", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold) }
    }
    if (ask) OfflineAskDialog(subjectId, name, allowed, pct != null, done, vm, onBuy) { ask = false }
}

@Composable
private fun OfflineAskDialog(id: String, name: String, allowed: Boolean, busy: Boolean, done: Boolean, vm: OfflineBooksViewModel, onBuy: () -> Unit, onClose: () -> Unit) {
    var size by remember(id) { mutableStateOf<Long?>(null) }
    androidx.compose.runtime.LaunchedEffect(id) { if (allowed && !done && !busy) size = vm.missingBytes(id) }
    DialogCard(name, when {
        busy -> "Downloading"
        done -> "Saved for offline reading"
        !allowed -> "Offline books need a plan"
        else -> "Download for offline reading?"
    }, onClose) {
        when {
            busy -> {
                Body("This book is downloading. You can keep using SpaceBook; it carries on in the background.")
                Buttons { Btn("OK", primary = true) { onClose() } }
            }
            done -> {
                Body("This book is on this phone and opens without internet. Remove it to free the space?")
                Buttons { Btn("Keep it") { onClose() }; Btn("Remove", danger = true) { vm.remove(id); onClose() } }
            }
            !allowed -> {
                Body("Saving a book for offline reading is for plan holders. Buy a plan for this class to download every chapter and read without internet.")
                Text("آف لائن کتاب ڈاؤن لوڈ کرنے کے لیے پلان خریدنا ضروری ہے۔", color = Color(0xFFDBE6FF), fontSize = 15.sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    style = TextStyle(textDirection = androidx.compose.ui.text.style.TextDirection.Rtl))
                Buttons { Btn("Not now") { onClose() }; Btn("Buy a plan", primary = true) { onClose(); onBuy() } }
            }
            else -> {
                Body("Every chapter of this book is saved on this phone" + (size?.takeIf { it > 0 }?.let { " (${formatBytes(it)})" } ?: "") + ", so it opens with no internet. Use Wi-Fi if you can. You can keep using the app while it downloads.")
                Buttons { Btn("Cancel") { onClose() }; Btn("Download", primary = true) { vm.start(id, name); onClose() } }
            }
        }
    }
}

/** "Offline books need a plan": shown where a free account presses a whole-book download */
@Composable
fun NeedsPlanDialog(name: String, onBuy: () -> Unit, onClose: () -> Unit) {
    DialogCard(name, "Offline books need a plan", onClose) {
        Body("Saving a book for offline reading is for plan holders. Buy a plan for this class to download every chapter and read without internet.")
        Text("آف لائن کتاب ڈاؤن لوڈ کرنے کے لیے پلان خریدنا ضروری ہے۔", color = Color(0xFFDBE6FF), fontSize = 15.sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            style = TextStyle(textDirection = androidx.compose.ui.text.style.TextDirection.Rtl))
        Buttons { Btn("Not now") { onClose() }; Btn("Buy a plan", primary = true) { onClose(); onBuy() } }
    }
}

@Composable
private fun DialogCard(book: String, title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(Navy1, Navy2)))
                .border(1.dp, Color(0x6693C5FD), RoundedCornerShape(18.dp)).padding(18.dp),
        ) {
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(book, color = Color(0xFFA9C1EE), fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
            content()
        }
    }
}

@Composable private fun Body(t: String) = Text(t, color = Color(0xFFDBE6FF), fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 12.dp))

@Composable
private fun Buttons(content: @Composable () -> Unit) = Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) { content() }

@Composable
private fun Btn(text: String, primary: Boolean = false, danger: Boolean = false, onClick: () -> Unit) {
    val bg = when { primary -> Brush.verticalGradient(listOf(Color(0xFF67E8F9), Cyan)); danger -> Brush.verticalGradient(listOf(Color(0xFFDC2626), Color(0xFFDC2626))); else -> Brush.verticalGradient(listOf(Color(0x1FFFFFFF), Color(0x1FFFFFFF))) }
    Box(Modifier.heightIn(min = 42.dp).clip(RoundedCornerShape(12.dp)).background(bg).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
        Text(text, color = if (primary) Color(0xFF04121F) else Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** the grid of stored books: used in the "Offline books" window and on Home */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfflineBooksGrid(books: List<StoredBook>, onOpen: (StoredBook) -> Unit, dark: Boolean, modifier: Modifier = Modifier, gap: Dp = 10.dp) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cols = (maxWidth / 124.dp).toInt().coerceIn(2, 6)
        val w = (maxWidth - gap * (cols - 1)) / cols
        FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap), maxItemsInEachRow = cols) {
            books.forEach { b ->
                Column(Modifier.width(w).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClickLabel = "Open ${b.name}") { onOpen(b) }) {
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(0.87f).clip(RoundedCornerShape(12.dp)).background(pk.wantuch.spacebook.ui.theme.Sb.brushFor(b.id))
                            .border(2.dp, Color(0x8C93C5FD), RoundedCornerShape(12.dp)),
                    ) {
                        coil3.compose.AsyncImage(model = "file:///android_asset/covers/${b.id}.webp", contentDescription = "${b.name} cover", contentScale = ContentScale.FillBounds, modifier = Modifier.matchParentSize())
                        Box(
                            Modifier.align(Alignment.BottomEnd).padding(6.dp).size(24.dp).clip(CircleShape).background(Color(0xFF0F5132)).border(2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold) }
                    }
                    Text(b.name, color = if (dark) Color.White else Color(0xFF0B2056), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 16.sp, modifier = Modifier.padding(top = 5.dp))
                    Text(classLabel(b.classId) + if (b.bytes > 0) " · " + formatBytes(b.bytes) else "", color = if (dark) Color(0xFF8AA0C8) else Color(0xFF5B6B86), fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

/** "Offline books" window (the chip on the book page): everything stored on this phone */
@Composable
fun OfflineBooksDialog(onOpen: (StoredBook) -> Unit, onClose: () -> Unit, vm: OfflineBooksViewModel = hiltViewModel()) {
    val stored by vm.stored.collectAsStateWithLifecycle()
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 560.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(Navy1, Navy2)))
                .border(1.dp, Color(0x6693C5FD), RoundedCornerShape(18.dp)).padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Offline books", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Saved on this phone", color = Color(0xFFA9C1EE), fontSize = 13.sp)
                }
                Icon(SbIcons.Close, "Close", tint = Color.White, modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(0x1FFFFFFF)).clickable(onClick = onClose).padding(8.dp))
            }
            Column(Modifier.padding(top = 12.dp).verticalScroll(rememberScrollState())) {
                if (stored.isEmpty()) Text(
                    "No book is saved for offline reading yet. Press the download icon beside the arrow on a book to save it (plan holders).",
                    color = Color(0xFFDBE6FF), fontSize = 14.sp, lineHeight = 21.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                ) else {
                    Text("${stored.size} book${if (stored.size == 1) "" else "s"} on this phone · ${formatBytes(stored.sumOf { it.bytes })}. Press a book to open it.", color = Color(0xFFDBE6FF), fontSize = 13.sp, modifier = Modifier.padding(bottom = 10.dp))
                    OfflineBooksGrid(stored, onOpen = { onClose(); onOpen(it) }, dark = true)
                }
            }
        }
    }
}

/** the "My Offline Books" section on Home */
@Composable
fun HomeOfflineBooks(onOpen: (StoredBook) -> Unit, onSeeAll: () -> Unit, modifier: Modifier = Modifier, vm: OfflineBooksViewModel = hiltViewModel()) {
    val stored by vm.stored.collectAsStateWithLifecycle()
    if (stored.isEmpty()) return
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).border(1.dp, Color(0xFFE6EDF7), RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(Brush.linearGradient(listOf(Color(0xFF1554E0), Cyan))), contentAlignment = Alignment.Center) {
                Icon(SbIcons.Download, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Text("My Offline Books", color = Color(0xFF0B2056), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f).padding(start = 8.dp))
            Text("See all", color = Color(0xFF1554E0), fontWeight = FontWeight.Bold, fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFFE9F1FF)).clickable(onClick = onSeeAll).padding(horizontal = 11.dp, vertical = 5.dp))
        }
        Text("Saved on this phone. They open without internet.", color = Color(0xFF5B6B86), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
        OfflineBooksGrid(stored.take(8), onOpen = onOpen, dark = false)
    }
}
