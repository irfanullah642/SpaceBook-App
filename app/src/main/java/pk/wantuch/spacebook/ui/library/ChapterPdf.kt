package pk.wantuch.spacebook.ui.library

import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.ti
import pk.wantuch.spacebook.ui.theme.tx
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import pk.wantuch.spacebook.domain.model.SubjectDto
import pk.wantuch.spacebook.domain.model.splitTitle

/** One of the website's four chapter PDFs (js/sb_chapter_tools.js EDITIONS). */
private data class Edition(val mode: String, val name: String, val tag: String, val desc: String, val color: Color)

private val EDITIONS = listOf(
    Edition("book_only", "Only Book", "Practice Edition", "The lesson pages and the exercises without answers, for self practice.", tc(0xFF0284C7)),
    Edition("with_answers", "Book with Answers", "Solved Edition", "Every lesson page plus the exercises with their step-by-step solutions.", tc(0xFF16A34A)),
    Edition("with_slos", "Board SLO Based", "Conceptual Q&A", "Board SLO questions of this chapter: MCQs, short and long questions, with answers.", tc(0xFF7C3AED)),
    Edition("ex_answers", "Only Exercise with Answers", "Exercise Edition", "Only the exercise of this chapter, every question with its answer and step-by-step solution.", tc(0xFFEA580C)),
)

data class PdfLine(val text: String, val busy: Boolean, val ok: Boolean, val err: Boolean)

/**
 * The chapter PDFs of the book page. Each Download PDF is a job of PdfJobs (made in the background, on a page of its own, by the
 * website's own code; the file is saved in the private store, ui/web/PdfSave.kt): the window can be closed at once, and the status of
 * each PDF of the chapter shows under its button while the window is open.
 */
@HiltViewModel
class ChapterPdfViewModel @javax.inject.Inject constructor(val pdf: PdfJobs) : ViewModel() {
    fun download(classId: String, subjectId: String, call: String, mode: String, label: String) = pdf.start(classId, subjectId, call, mode, label)
}

/**
 * Under the book's title, next to "Download all chapters": "Download chapters in PDF". It opens a window nearly the size of the screen:
 * a free plan can download 2 chapters, and every chapter of the book is a button; a chapter shows its four PDFs at once (Only Book,
 * Book with Answers, Board SLO based, Only Exercise with Answers), each with one Download PDF button. A locked chapter opens the plans.
 */
@Composable
fun DownloadChaptersPdf(
    subject: SubjectDto, classId: String, locked: (Int) -> Boolean, modifier: Modifier = Modifier, fill: Boolean = false, vm: ChapterPdfViewModel = hiltViewModel(),
) {
    var open by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<Int?>(null) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // the saved PDF is announced in the notifications: Android 13+ asks once
    val askNotify = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    Text(
        "📄 Download chapters in PDF",
        color = ti(0xFF0B2056), fontSize = if (fill) 12.5.sp else 13.sp, fontWeight = FontWeight.Bold, maxLines = if (fill) 2 else 1,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = (if (fill) modifier.fillMaxWidth() else modifier.padding(top = 6.dp))
            .clip(RoundedCornerShape(16.dp)).background(ti(0xFFFFFFFF))
            .semantics { contentDescription = "Download chapters of ${subject.name} in PDF" }
            .clickable {
                open = true; picked = null
                if (android.os.Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    runCatching { askNotify.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
            }
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
    if (!open) return
    val close = { open = false; picked = null }
    val all by vm.pdf.jobs.collectAsState()
    Dialog(onDismissRequest = { close() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth(0.96f).fillMaxHeight(0.86f)) {
            Surface(Modifier.matchParentSize(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(tc(0xFF0B2056), tc(0xFF1D4ED8)))).padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val ch = picked?.let { subject.chapters.getOrNull(it) }
                        Column(Modifier.weight(1f)) {
                            Text(if (ch == null) "Download chapters in PDF" else splitTitle(ch.t).primary.ifBlank { ch.t }, color = tf(Color.White), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(if (ch == null) subject.name else "${subject.name} · Unit ${splitTitle(ch.t).number.ifBlank { "${picked!! + 1}" }}", color = tf(0xFFBFDBFE), fontSize = 12.sp)
                        }
                        if (picked != null) Text(
                            "‹ Chapters", color = tf(Color.White), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 8.dp).clip(RoundedCornerShape(14.dp)).background(tc(Color.White.copy(alpha = 0.18f)))
                                .clickable { picked = null }.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                        Text(
                            "✕", color = tf(Color.White), fontSize = 16.sp,
                            modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(tc(Color.White.copy(alpha = 0.18f)))
                                .semantics { contentDescription = "Close" }
                                .clickable { close() }.padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                    val p = picked
                    if (p == null) ChapterGrid(subject, locked) { i ->
                        if (locked(i)) { close(); pk.wantuch.spacebook.billing.PlansRequest.open("{\"cls\":\"$classId\",\"subject\":\"${subject.id}\"}") }
                        else picked = i
                    } else {
                        val ch = subject.chapters[p]
                        val key = vm.pdf.key(classId, subject.id, ch.o)
                        // the newest job of each PDF of this chapter
                        val lines = all.filter { it.key == key }.groupBy { it.mode }.mapValues { (_, js) -> js.first().let { PdfLine(it.text, it.busy, it.ok, it.err) } }
                        val unit = "Unit ${splitTitle(ch.t).number.ifBlank { "${p + 1}" }}"
                        EditionList(lines) { mode ->
                            val ed = EDITIONS.first { it.mode == mode }.name
                            vm.download(classId, subject.id, ch.o, mode, "${subject.name} · $unit · $ed")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterGrid(subject: SubjectDto, locked: (Int) -> Boolean, onPick: (Int) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text(
            "On the free plan you can download 2 chapters (Chapter 1 and Chapter 2). Get a plan to download every chapter.",
            fontSize = 13.sp, color = tf(0xFF78350F),
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp))
                .background(tc(0xFFFFFBEB)).border(1.dp, tc(0xFFFDE68A), RoundedCornerShape(10.dp)).padding(10.dp),
        )
        Text("Tap a chapter, then pick Only Book, Book with Answers, Board SLO based or Only Exercise with Answers.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
        LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(subject.chapters.size) { i ->
                val t = splitTitle(subject.chapters[i].t)
                val lock = locked(i)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (lock) tc(0xFFF8FAFC) else tc(0xFFEEF2FF))
                        .border(1.5.dp, if (lock) tc(0xFFE2E8F0) else tc(0xFFC7D2FE), RoundedCornerShape(14.dp))
                        .clickable { onPick(i) }.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(if (lock) tc(0xFF94A3B8) else tc(0xFF1D4ED8)), contentAlignment = Alignment.Center) {
                        Text(t.number.ifBlank { "${i + 1}" }, color = tf(Color.White), fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(t.primary.ifBlank { subject.chapters[i].t }, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                        color = if (lock) tx(0xFF64748B) else tx(0xFF0F172A))
                    Text(if (lock) "🔒" else "📄", fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun EditionList(lines: Map<String, PdfLine>, onDownload: (String) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Download this chapter as a PDF", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Text("The PDF is made in the background: you can close this window and keep reading. Its progress shows in your notifications, and the file is saved inside SpaceBook (Menu > Downloads), private to the app.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        for (e in EDITIONS) {
            val l = lines[e.mode]
            val busy = l?.busy == true
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.5.dp, if (l != null) e.color else tc(0xFFE2E8F0), RoundedCornerShape(14.dp)).padding(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.name, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, modifier = Modifier.weight(1f, fill = false))
                    Text(e.tag.uppercase(), color = e.color, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp).clip(RoundedCornerShape(10.dp)).background(e.color.copy(alpha = 0.12f)).padding(horizontal = 6.dp, vertical = 2.dp))
                }
                Text(e.desc, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
                Text(
                    "⬇  Download PDF", color = tf(Color.White), fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (busy) e.color.copy(alpha = 0.5f) else e.color)
                        .clickable(enabled = !busy) { onDownload(e.mode) }.padding(horizontal = 16.dp, vertical = 10.dp),
                )
                if (l != null) Row(
                    Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(if (l.err) tc(0xFFFEF2F2) else if (l.ok) tc(0xFFDCFCE7) else e.color.copy(alpha = 0.1f)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (l.busy) { CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = e.color); Spacer(Modifier.width(8.dp)) }
                    Text(l.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (l.err) tx(0xFF991B1B) else if (l.ok) tx(0xFF14532D) else e.color)
                }
            }
        }
    }
}
