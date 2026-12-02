package pk.wantuch.spacebook.ui.library

import pk.wantuch.spacebook.ui.theme.ti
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
import pk.wantuch.spacebook.domain.repository.OfflineRepository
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
/** [fill]: the chapter banner's look, the button as wide as [modifier] allows and the same height as "Download chapters in PDF" */
fun DownloadAllChapters(subjectId: String, name: String, modifier: Modifier = Modifier, fill: Boolean = false, allowed: Boolean = true, onBuy: () -> Unit = {}, vm: BookDownloadViewModel = hiltViewModel()) {
    var needPlan by remember(subjectId) { mutableStateOf(false) }
    if (needPlan) pk.wantuch.spacebook.ui.offline.NeedsPlanDialog(name, onBuy, { needPlan = false })
    val progress by vm.progress.collectAsStateWithLifecycle()
    val revision by vm.revision.collectAsStateWithLifecycle()
    var missing by remember(subjectId) { mutableStateOf<Long?>(null) }
    var pressed by remember(subjectId) { mutableStateOf(false) }
    val running = progress?.takeIf { it.label == name && !it.finished }
    val ended = progress?.takeIf { it.label == name && it.finished }
    LaunchedEffect(subjectId, revision, ended) { missing = vm.missingBytes(subjectId) }

    val left = missing ?: return                       // not known yet, or a book with nothing to download
    if (left <= 0L && running == null) return          // every chapter is on the phone: no button

    Column(if (fill) modifier else modifier.padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (running == null) {
            Text(
                "⬇ Download all chapters to app cache" + if (left > 0) " (${formatBytes(left)})" else "",
                color = ti(0xFF0B2056), fontSize = if (fill) 12.5.sp else 13.sp, fontWeight = FontWeight.Bold, maxLines = 2,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = (if (fill) Modifier.fillMaxWidth() else Modifier)
                    .clip(RoundedCornerShape(16.dp)).background(ti(0xFFFFFFFF))
                    .semantics { contentDescription = "Download all chapters of $name" }
                    .clickable { if (allowed) { pressed = true; vm.start(subjectId, name) } else needPlan = true }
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
                Box(Modifier.fillMaxHeight().fillMaxWidth(pct / 100f).clip(RoundedCornerShape(4.dp)).background(ti(0xFFFFFFFF)))
            }
            if (running.totalBytes > 0) Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text("${formatBytes(running.doneBytes)} of ${formatBytes(running.totalBytes)}", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
            }
        }
    }
}

