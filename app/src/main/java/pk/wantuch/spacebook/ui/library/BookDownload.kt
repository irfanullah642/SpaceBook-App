package pk.wantuch.spacebook.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pk.wantuch.spacebook.data.offline.OfflineRepository
import pk.wantuch.spacebook.ui.offline.formatBytes

/** The book page's "Download all chapters": every chapter of the book onto the phone, so each one opens at once from the phone. */
@HiltViewModel
class BookDownloadViewModel @javax.inject.Inject constructor(private val offline: OfflineRepository) : ViewModel() {
    val progress = offline.progress
    val revision = offline.revision

    /** bytes the book still needs (0 = every chapter is on the phone; null = the book list does not know this book) */
    suspend fun missingBytes(subjectId: String): Long? = withContext(Dispatchers.IO) {
        val map = offline.map()
        if (map.subjects[subjectId]?.files.isNullOrEmpty()) null
        else offline.stat(map, listOf(subjectId)).let { it.totalBytes - it.doneBytes }
    }

    fun start(subjectId: String, name: String) = offline.start(listOf(subjectId), name)
}

/**
 * Under the book's title: a "Download all chapters" button; once pressed, a bar under it with the percentage. When the whole book is
 * on the phone the button is not shown at all.
 */
@Composable
fun DownloadAllChapters(subjectId: String, name: String, vm: BookDownloadViewModel = hiltViewModel()) {
    val progress by vm.progress.collectAsStateWithLifecycle()
    val revision by vm.revision.collectAsStateWithLifecycle()
    var missing by remember(subjectId) { mutableStateOf<Long?>(null) }
    var pressed by remember(subjectId) { mutableStateOf(false) }
    val running = progress?.takeIf { it.label == name && !it.finished }
    val ended = progress?.takeIf { it.label == name && it.finished }
    LaunchedEffect(subjectId, revision, ended) { missing = vm.missingBytes(subjectId) }

    val left = missing ?: return                       // not known yet, or a book with nothing to download
    if (left <= 0L && running == null) return          // every chapter is on the phone: no button

    Column(Modifier.padding(top = 8.dp)) {
        if (running == null) {
            Text(
                "⬇ Download all chapters" + if (left > 0) " (${formatBytes(left)})" else "",
                color = Color(0xFF0B2056), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White)
                    .semantics { contentDescription = "Download all chapters of $name" }
                    .clickable { pressed = true; vm.start(subjectId, name) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
            if (pressed && ended != null && ended.failed > 0) Text(
                "Some files could not be downloaded. Tap again to finish.",
                color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp),
            )
        } else {
            val pct = if (running.totalBytes > 0) (running.doneBytes * 100 / running.totalBytes).toInt().coerceIn(0, 100) else 0
            Text(
                if (running.totalBytes > 0) "Downloading all chapters… $pct%" else "Getting ready…",
                color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            )
            Box(
                Modifier.padding(top = 5.dp).fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.25f))
                    .semantics { contentDescription = "Downloaded $pct percent" },
            ) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(pct / 100f).clip(RoundedCornerShape(4.dp)).background(Color.White))
            }
            if (running.totalBytes > 0) Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text("${formatBytes(running.doneBytes)} of ${formatBytes(running.totalBytes)}", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
            }
        }
    }
}

/**
 * Under the book's title, next to "Download all chapters": "Download chapters in PDF". It opens a window that says a free plan can download
 * 2 chapters, with every chapter of the book; a chapter opens with the website's PDF window over it (Only Book, Book with Answers, Board SLO
 * based), and the PDF picked there is saved to Downloads and shown in the notifications (ui/web/PdfSave.kt). A locked chapter opens the plans.
 */
@Composable
fun DownloadChaptersPdf(
    subject: pk.wantuch.spacebook.data.remote.SubjectDto, classId: String, locked: (Int) -> Boolean, onPick: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // the saved PDF is announced in the notifications: Android 13+ asks once
    val askNotify = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    Text(
        "📄 Download chapters in PDF",
        color = Color(0xFF0B2056), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1,
        modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
            .semantics { contentDescription = "Download chapters of ${subject.name} in PDF" }
            .clickable {
                open = true
                if (android.os.Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    runCatching { askNotify.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
            }
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
    if (!open) return
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { open = false },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { open = false }) { Text("Close") } },
        title = { Text("Download chapters in PDF") },
        text = {
            Column {
                Text(
                    "On the free plan you can download 2 chapters (Chapter 1 and Chapter 2). Get a plan to download every chapter.",
                    fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Tap a chapter, then pick Only Book, Book with Answers or Board SLO based.", fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
                androidx.compose.foundation.lazy.LazyColumn(Modifier.height(340.dp)) {
                    items(subject.chapters.size) { i ->
                        val t = pk.wantuch.spacebook.data.splitTitle(subject.chapters[i].t)
                        val lock = locked(i)
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                                open = false
                                if (lock) pk.wantuch.spacebook.billing.PlansRequest.open("{\"cls\":\"$classId\",\"subject\":\"${subject.id}\"}") else onPick(i)
                            }.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(t.number.ifBlank { "${i + 1}" }, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(end = 10.dp))
                            Text(t.primary.ifBlank { subject.chapters[i].t }, fontSize = 14.sp, maxLines = 2, modifier = Modifier.weight(1f))
                            Text(if (lock) "🔒" else "📄", fontSize = 16.sp)
                        }
                    }
                }
            }
        },
    )
}
