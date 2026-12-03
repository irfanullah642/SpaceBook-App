package pk.wantuch.spacebook.ui.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.wantuch.spacebook.domain.model.DownloadRules
import pk.wantuch.spacebook.domain.repository.PrivateFile
import pk.wantuch.spacebook.domain.repository.PrivateKind
import pk.wantuch.spacebook.ui.components.SbIcons
import pk.wantuch.spacebook.ui.home.rememberHdr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class Filter(val label: String) { ALL("All"), PAPERS("Papers"), BOOKS("Books") }

/**
 * Menu > Downloads: the papers and chapter PDFs saved for offline use, and the books kept on this phone (the offline books, managed on their own
 * screen). Everything here lives inside the app: it is not in the Files app, Downloads or Gallery and cannot be shared. A paper or chapter PDF opens in
 * the app's own viewer (DownloadViewScreen); a book opens in the reader as always.
 */
@Composable
fun DownloadsScreen(onBack: () -> Unit, onOpen: (id: String) -> Unit, onOpenOffline: () -> Unit, vm: DownloadsViewModel = hiltViewModel()) {
    val p = rememberHdr()
    val files by vm.files.collectAsStateWithLifecycle()
    val books by vm.books.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    var askDelete by remember { mutableStateOf<PrivateFile?>(null) }
    var askBooks by remember { mutableStateOf<DownloadsViewModel.BookRow?>(null) }
    var askAll by remember { mutableStateOf(false) }
    val all = files.orEmpty()
    val papers = DownloadRules.papers(all)
    val chapters = DownloadRules.chapters(all)
    val showPapers = filter != Filter.BOOKS
    val showBooks = filter != Filter.PAPERS
    val total = DownloadRules.totalBytes(all)

    Column(Modifier.fillMaxSize().background(p.mid).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClickLabel = "Back", onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(SbIcons.Back, "Back", tint = p.title)
            }
            Text("Downloads", color = p.title, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "note") {
                Text(
                    "Saved only inside SpaceBook. These files are not in Files, Downloads or Gallery, cannot be shared, and are removed when you delete the app.",
                    color = Color(0xFFBBF7D0), fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x1A4ADE80)).border(1.dp, Color(0x444ADE80), RoundedCornerShape(12.dp)).padding(10.dp),
                )
            }
            item(key = "chips") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    Filter.values().forEach { f ->
                        val on = f == filter
                        Text(
                            f.label, color = if (on) Color.White else p.text, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) Color(0xFF2563EB) else p.glass)
                                .border(1.dp, if (on) Color(0xFF60A5FA) else p.glassLine, RoundedCornerShape(50)).clickable(role = Role.Tab) { filter = f }.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }
            if (showPapers && papers.isNotEmpty()) {
                item(key = "h-papers") { Header("Papers", p.sub) }
                items(papers, key = { it.id }) { f -> FileRow(f, "📝", p.text, p.sub, p.glass, p.glassLine, { onOpen(f.id) }, { askDelete = f }) }
            }
            if (showBooks) {
                if (chapters.isNotEmpty() || books.isNotEmpty()) item(key = "h-books") { Header("Books and chapters", p.sub) }
                items(chapters, key = { it.id }) { f -> FileRow(f, "📘", p.text, p.sub, p.glass, p.glassLine, { onOpen(f.id) }, { askDelete = f }) }
                items(books, key = { "book-" + it.classId }) { b ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.glass).border(1.dp, p.glassLine, RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onOpenOffline).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("📗", fontSize = 20.sp)
                        Column(Modifier.weight(1f)) {
                            Text(b.name + " (offline books)", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Whole books · " + DownloadRules.sizeText(b.bytes), color = p.sub, fontSize = 11.sp)
                        }
                        DeleteIcon { askBooks = b }
                    }
                }
            }
            if (files != null && (!showPapers || papers.isEmpty()) && (!showBooks || (chapters.isEmpty() && books.isEmpty()))) item(key = "none") {
                Text(
                    when (filter) {
                        Filter.PAPERS -> "No papers saved yet. Use Download on a past paper, a class or subject test, or Paper Studio."
                        Filter.BOOKS -> "No books or chapters saved yet. Download a chapter PDF in a book, or keep books offline in Offline books."
                        Filter.ALL -> "Nothing saved yet. Papers and chapter PDFs you download appear here and work offline."
                    },
                    color = p.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 24.dp, horizontal = 8.dp),
                )
            }
            item(key = "foot") {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp)) {
                    Text("Used: ${DownloadRules.sizeText(total)} in ${all.size} file${if (all.size == 1) "" else "s"}", color = p.sub, fontSize = 12.sp)
                    if (all.isNotEmpty()) Text("Delete all papers and chapters", color = Color(0xFFF87171), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(role = Role.Button) { askAll = true }.padding(vertical = 10.dp))
                }
            }
        }
    }
    askDelete?.let { f ->
        AlertDialog(
            onDismissRequest = { askDelete = null },
            title = { Text("Delete this download?") },
            text = { Text("${f.title} will be removed from this phone. You can download it again later.") },
            confirmButton = { TextButton(onClick = { vm.delete(f.id); askDelete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { askDelete = null }) { Text("Cancel") } },
        )
    }
    askBooks?.let { b ->
        AlertDialog(
            onDismissRequest = { askBooks = null },
            title = { Text("Remove ${b.name} books?") },
            text = { Text("The offline copy (${DownloadRules.sizeText(b.bytes)}) is removed from this phone. You can download the books again in Offline books.") },
            confirmButton = { TextButton(onClick = { vm.removeBooks(b); askBooks = null }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { askBooks = null }) { Text("Cancel") } },
        )
    }
    if (askAll) AlertDialog(
        onDismissRequest = { askAll = false },
        title = { Text("Delete all downloads?") },
        text = { Text("All ${all.size} saved papers and chapter PDFs are removed from this phone. Offline books are not touched.") },
        confirmButton = { TextButton(onClick = { vm.deleteAll(); askAll = false }) { Text("Delete all") } },
        dismissButton = { TextButton(onClick = { askAll = false }) { Text("Cancel") } },
    )
}

@Composable
private fun Header(text: String, color: Color) {
    Text(text.uppercase(), color = color, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
}

@Composable
private fun DeleteIcon(onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).clickable(role = Role.Button, onClickLabel = "Delete", onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(SbIcons.Delete, "Delete", tint = Color(0xFFF87171), modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun FileRow(f: PrivateFile, icon: String, text: Color, sub: Color, glass: Color, line: Color, onOpen: () -> Unit, onDelete: () -> Unit) {
    val date = remember(f.savedAt) { SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(f.savedAt)) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(glass).border(1.dp, line, RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onOpen).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(icon, fontSize = 20.sp)
        Column(Modifier.weight(1f)) {
            Text(f.title, color = text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text((if (f.kind == PrivateKind.CHAPTER) "Chapter PDF" else "Paper PDF") + " · " + DownloadRules.sizeText(f.bytes) + " · " + date, color = sub, fontSize = 11.sp)
        }
        DeleteIcon(onDelete)
    }
}
