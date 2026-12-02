package pk.wantuch.spacebook.ui.offline

import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.domain.model.DownloadProgress
import pk.wantuch.spacebook.domain.repository.OfflineRepository
import pk.wantuch.spacebook.domain.model.OfflineStat
import pk.wantuch.spacebook.domain.repository.CatalogRepository
import javax.inject.Inject

data class OfflineClassRow(val classId: String, val name: String, val subjectIds: List<String>, val stat: OfflineStat)

data class OfflineUi(
    val rows: List<OfflineClassRow> = emptyList(),
    val total: OfflineStat = OfflineStat(0, 0, 0, 0),
    val usedBytes: Long = 0,
    val progress: DownloadProgress? = null,
    val loaded: Boolean = false,
)

@HiltViewModel
class OfflineViewModel @Inject constructor(
    private val offline: OfflineRepository,
    catalogRepo: CatalogRepository,
) : ViewModel() {

    // Counting what is on the phone checks every file of every book (about 3,000): it ran twice per open (each class, then all
    // classes again) and once more for every progress tick of a download. Now: each file is checked once per count, the count runs
    // when files were added or removed (and every tenth of a running download), and a failure shows an empty list instead of
    // taking the app down (phone test 2026-11-22: Me > Books on this phone left the app).
    private val counts = combine(
        offline.revision,
        catalogRepo.catalog,
        offline.progress.map { p -> if (p == null || p.totalBytes <= 0) -1L else if (p.finished) 100L else p.doneBytes * 10 / p.totalBytes }.distinctUntilChanged(),
    ) { _, catalog, _ ->
        val map = offline.map()
        val classes = catalog?.classes.orEmpty()
        val known = HashMap<String, Boolean>()
        val rows = classes.mapNotNull { c ->
            val ids = offline.subjectIdsOfClass(map, c.id)
            if (ids.isEmpty()) null else OfflineClassRow(c.id, c.name, ids, offline.stat(map, ids, known))
        }
        val all = rows.flatMap { it.subjectIds }
        OfflineUi(rows, offline.stat(map, all, known), offline.usedBytes(), null, loaded = true)
    }.catch { e ->
        android.util.Log.w("SpaceBook", "Books on this phone: counting failed", e)
        emit(OfflineUi(loaded = true))
    }.flowOn(Dispatchers.IO)

    val ui: StateFlow<OfflineUi> = combine(counts, offline.progress) { u, progress -> u.copy(progress = progress) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OfflineUi())

    fun download(ids: List<String>, label: String) = offline.start(ids, label)
    fun cancel() = offline.cancel()
    fun remove(ids: List<String>) = viewModelScope.launch { offline.remove(offline.map(), ids) }
    fun refreshList() = viewModelScope.launch { offline.map(refresh = true); offline.touch() }
}

fun formatBytes(b: Long): String = when {
    b >= 1_000_000_000 -> "%.1f GB".format(b / 1e9)
    b >= 1_000_000 -> "%.0f MB".format(b / 1e6)
    b >= 1_000 -> "%.0f KB".format(b / 1e3)
    else -> "$b B"
}

// ---- Neon navy look (2026-11-24), the same as the web "Offline Books" window (public/css/offline.css)
private val OffBgTop: Color get() = tx(0xFF0A1440)
private val OffBgBottom: Color get() = tx(0xFF071033)
private val OffBorder: Color get() = tx(0x99508CFF)
private val OffRow: Color get() = tx(0xB30F1E50)
private val OffRowBorder: Color get() = tx(0x405A82FF)
private val OffRowOpen: Color get() = tx(0x9960A5FA)
private val OffBlue: Color get() = tx(0xFF2563EB)
private val OffBlueLight: Color get() = tx(0xFF3B82F6)
private val OffSoft: Color get() = tx(0xFFBFD3FF)
private val OffMuted: Color get() = tx(0xFFA9B8D8)
private val OffGreen: Color get() = tx(0xFF22C55E)
private val OffGold: Color get() = tx(0xFFFACC15)
private val OffRed: Color get() = tx(0xFFFCA5A5)
private val ClassRing = listOf(0xFF06B6D4, 0xFFA855F7, 0xFF22C55E, 0xFFF97316, 0xFF3B82F6, 0xFF8B5CF6).map { Color(it) }

/** "Offline Books" (Me > Books on this phone): download a class (or everything) once, then read with no internet. */
@Composable
fun OfflineScreen(onBack: () -> Unit, canDownload: (String) -> Boolean = { true }, onBuy: () -> Unit = {}, vm: OfflineViewModel = hiltViewModel()) {
    var needPlan by remember { mutableStateOf(false) }
    if (needPlan) NeedsPlanDialog("Books on this phone", onBuy, { needPlan = false })
    val ui by vm.ui.collectAsStateWithLifecycle()
    val running = ui.progress?.takeIf { !it.finished }
    var confirmAll by remember { mutableStateOf(false) }
    var about by rememberSaveable { mutableStateOf(false) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }       // the class whose row is open = the "selected book"
    val selected = ui.rows.firstOrNull { it.classId == openId }
    // a plain background download: its progress shows on this screen (no notification)
    // offline books are for plan holders (2026-11-30): only the books the account may read in full are saved; none -> the buy-a-plan window
    fun start(ids: List<String>, label: String) {
        val ok = ids.filter(canDownload)
        if (ok.isEmpty()) needPlan = true else vm.download(ok, label)
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(OffBgTop, tc(0xFF081236), OffBgBottom)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // glowing light line at the top centre
            GlowLine()
            // header: icon tile, title, round close button
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).shadow(10.dp, RoundedCornerShape(12.dp), ambientColor = OffBlueLight, spotColor = OffBlueLight)
                        .clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(OffBlueLight, tc(0xFF1D4ED8)))),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = tf(Color.White), modifier = Modifier.size(24.dp)) }
                Spacer(Modifier.width(12.dp))
                Text("Offline Books", color = tf(Color.White), fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(44.dp).shadow(10.dp, CircleShape, ambientColor = OffBlue, spotColor = OffBlue).clip(CircleShape).background(OffBlue).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Close, "Close", tint = tf(Color.White), modifier = Modifier.size(22.dp)) }
            }
            Divider()

            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { InfoBanner() }
                item {
                    Column(Modifier.padding(horizontal = 2.dp, vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(20.dp).clip(CircleShape).background(OffBlue), contentAlignment = Alignment.Center) {
                                Text("i", color = tf(Color.White), fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 12.sp)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                buildAnnotatedString {
                                    append("On this phone: ")
                                    withStyle(SpanStyle(color = OffGreen, fontWeight = FontWeight.Bold)) { append(formatBytes(ui.usedBytes)) }
                                    append("  ·  all books: ")
                                    withStyle(SpanStyle(color = OffGreen, fontWeight = FontWeight.Bold)) { append(formatBytes(ui.total.totalBytes)) }
                                    append("  ·  ")
                                    withStyle(SpanStyle(color = OffGreen, fontWeight = FontWeight.Bold)) { append("${(ui.total.fraction * 100).toInt()}%") }
                                },
                                color = tf(0xFFCBD5E1), fontSize = 13.sp,
                            )
                        }
                        NeonBar(ui.total.fraction, Modifier.padding(top = 8.dp))
                    }
                }
                item {
                    // the whole library at once (kept from the old screen), or what is running now
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(tc(0x8C02081E)).border(1.dp, tc(0x335A82FF), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        when {
                            running != null -> RunningDownload(running, onCancel = vm::cancel)
                            ui.total.complete -> Text("✅ Every book is on this phone.", color = tf(Color.White), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            else -> Row(
                                Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(enabled = ui.loaded && ui.total.files > 0) { confirmAll = true },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Download, null, tint = tf(0xFF93C5FD), modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Download all books (${formatBytes(ui.total.totalBytes - ui.total.doneBytes)})", color = tf(0xFFDBE6FF), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                        }
                        ui.progress?.takeIf { it.finished && it.failed > 0 }?.let {
                            Text("${it.failed} files could not be downloaded. Check the connection and try again.", color = OffRed, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
                if (about) item { AboutCard() }
                if (ui.loaded && ui.rows.isEmpty()) item { Text("The list of books is not on this phone yet. Connect once and open this screen again.", color = OffSoft, fontSize = 15.sp) }
                items(ui.rows, key = { it.classId }) { row ->
                    ClassRow(
                        row, open = row.classId == openId, busy = running != null,
                        onToggle = { openId = if (openId == row.classId) null else row.classId },
                        onRemove = { vm.remove(row.subjectIds) },
                    )
                }
                item {
                    TextButton(onClick = { vm.refreshList() }) {
                        Icon(Icons.Rounded.Refresh, null, tint = tf(0xFF93C5FD), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Check for new books", color = tf(0xFF93C5FD))
                    }
                }
            }

            // sticky footer: About + Store Selected Book (the class that is open)
            Divider()
            Column(Modifier.fillMaxWidth().background(tc(0x99050C28)).padding(horizontal = 12.dp, vertical = 10.dp)) {
                val hint = when {
                    selected == null -> "Open a class to choose it, then store it."
                    selected.stat.complete -> "${selected.name} is already on this phone."
                    running != null -> "Wait for the download that is running."
                    else -> null
                }
                if (hint != null) Text(hint, color = OffMuted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(tc(0xCC0A1440))
                            .border(1.dp, if (about) tc(0xFF60A5FA) else tc(0x7378A0FF), RoundedCornerShape(12.dp)).clickable { about = !about }.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Outlined.Info, null, tint = tf(0xFFDBE6FF), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("About Offline Books", color = tf(0xFFDBE6FF), fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center)
                    }
                    val canStore = selected != null && !selected.stat.complete && running == null && ui.loaded
                    Row(
                        Modifier.weight(1.25f).heightIn(min = 48.dp).alpha(if (canStore) 1f else 0.45f)
                            .shadow(if (canStore) 12.dp else 0.dp, RoundedCornerShape(12.dp), ambientColor = OffBlueLight, spotColor = OffBlueLight)
                            .clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(OffBlueLight, OffBlue, tc(0xFF1D4ED8))))
                            .border(1.dp, tc(0x9993C5FD), RoundedCornerShape(12.dp))
                            .clickable(enabled = canStore) { selected?.let { start(it.subjectIds, it.name) } }.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.Download, null, tint = tf(Color.White), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (selected != null && canStore) "Store Selected Book (${formatBytes(selected.stat.totalBytes - selected.stat.doneBytes)})" else "Store Selected Book",
                            color = tf(Color.White), fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            GlowLine()
        }
    }

    if (confirmAll) androidx.compose.material3.AlertDialog(
        onDismissRequest = { confirmAll = false },
        title = { Text("Download all books?") },
        text = { Text("This needs about ${formatBytes(ui.total.totalBytes - ui.total.doneBytes)}. Use Wi-Fi if you can. You can keep using the app while it downloads.") },
        confirmButton = { TextButton(onClick = { confirmAll = false; start(ui.rows.flatMap { it.subjectIds }, "All books") }) { Text("Download") } },
        dismissButton = { TextButton(onClick = { confirmAll = false }) { Text("Not now") } },
    )
}

@Composable
private fun GlowLine() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxWidth(0.46f).height(2.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, tc(0xFF7CB4FF), tc(0xFFE0EDFF), tc(0xFF7CB4FF), Color.Transparent))),
        )
    }
}

@Composable
private fun Divider() = Box(Modifier.fillMaxWidth().height(1.dp).background(tc(0x385A82FF)))

@Composable
private fun NeonBar(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(tc(0x991E3A8A))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(8.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(tc(0xFF22D3EE), OffBlueLight))))
    }
}

@Composable
private fun InfoBanner() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(tc(0xFF1E3A8A), tc(0xFF172554))))
            .border(1.dp, tc(0x8C60A5FA), RoundedCornerShape(16.dp)).padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(Brush.radialGradient(listOf(tc(0xFF60A5FA), OffBlue))),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Wifi, null, tint = tf(Color.White), modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Download a class while you are online", color = tf(Color.White), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "Its books, pictures and exercises then open with no internet, kept in this app on this phone.",
                    color = OffSoft, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        // the copies live inside the app (its own storage), not as files in the phone's Downloads
        Row(
            Modifier.padding(start = 54.dp, top = 10.dp).clip(CircleShape).background(tc(0xB3071033)).border(1.dp, tc(0x73FACC15), CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Lock, null, tint = OffGold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text("Stored for Offline Use", color = tf(Color.White), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("inside this app", color = tf(0xFFCBD5E1), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun AboutCard() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(OffRow).border(1.dp, tc(0x595A82FF), RoundedCornerShape(14.dp)).padding(14.dp),
    ) {
        Text("About Offline Books", color = tf(Color.White), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(
            "Open a class and press Store Selected Book while you are online. Its books, pictures and exercises are kept inside this app on this phone " +
                "(not as separate files) and then open with no internet. Remove a class any time to free its space.",
            color = tf(0xFFCBD5E1), fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun RunningDownload(p: DownloadProgress, onCancel: () -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Downloading ${p.label}…", color = tf(Color.White), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(
                    if (p.totalBytes > 0) "${(p.doneBytes * 100 / p.totalBytes).coerceIn(0, 100)}%  ·  ${formatBytes(p.doneBytes)} of ${formatBytes(p.totalBytes)}" else "Preparing…",
                    color = OffMuted, fontSize = 12.sp,
                )
            }
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onCancel), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, "Stop downloading", tint = OffRed)
            }
        }
        if (p.totalBytes > 0) NeonBar(p.doneBytes.toFloat() / p.totalBytes, Modifier.padding(top = 6.dp))
        else LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), color = OffBlueLight, trackColor = tc(0x991E3A8A))
    }
}

/** The coloured mark on the left of a class row: Play Group play, Nursery heart, KG blocks, Meanings book, Class N its number. */
@Composable
private fun ClassIcon(classId: String, name: String) {
    val num = Regex("^cls(\\d+)$").find(classId)?.groupValues?.get(1)
    val (brush: Brush, icon: ImageVector?) = when {
        classId == "cls-pg" -> Brush.linearGradient(listOf(tc(0xFF22D3EE), OffBlue)) to Icons.Rounded.PlayArrow
        classId == "cls-nur" -> Brush.linearGradient(listOf(tc(0xFFF472B6), tc(0xFFDB2777))) to Icons.Rounded.Favorite
        classId == "cls-kg" -> Brush.linearGradient(listOf(tc(0xFF4ADE80), tc(0xFF16A34A))) to Icons.Rounded.Widgets
        classId == "meanings" -> Brush.linearGradient(listOf(tc(0xFFFB923C), tc(0xFFEA580C))) to Icons.AutoMirrored.Rounded.MenuBook
        num != null -> Brush.linearGradient(List(2) { ClassRing[((num.toInt() - 1).coerceAtLeast(0)) % ClassRing.size] }) to null
        else -> Brush.linearGradient(List(2) { OffBlueLight }) to null
    }
    Box(Modifier.size(32.dp).clip(if (classId == "meanings") RoundedCornerShape(9.dp) else CircleShape).background(brush), contentAlignment = Alignment.Center) {
        if (icon != null) Icon(icon, null, tint = tf(Color.White), modifier = Modifier.size(18.dp))
        else Text(num ?: name.take(1).uppercase(), color = tf(Color.White), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
    }
}

@Composable
private fun ClassRow(row: OfflineClassRow, open: Boolean, busy: Boolean, onToggle: () -> Unit, onRemove: () -> Unit) {
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(OffRow).border(BorderStroke(1.dp, if (open) OffRowOpen else OffRowBorder), shape)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(onClick = onToggle).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ClassIcon(row.classId, row.name)
            Spacer(Modifier.width(12.dp))
            Text(row.name, color = tf(Color.White), fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (row.stat.complete) Text("✓ on phone", color = OffGreen, fontSize = 12.sp, modifier = Modifier.padding(end = 6.dp))
            Icon(Icons.Rounded.ExpandMore, if (open) "Close" else "Open", tint = tf(0xFF93C5FD), modifier = Modifier.rotate(turn))
        }
        AnimatedVisibility(open) {
            Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(tc(0x295A82FF)))
                Text(
                    "${row.subjectIds.size} books · ${formatBytes(row.stat.totalBytes)}",
                    color = tf(0xFFE2E8F0), fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp),
                )
                when {
                    row.stat.complete -> Text("✅ On this phone", color = OffGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                    row.stat.doneBytes > 0 -> {
                        Text("${(row.stat.fraction * 100).toInt()}% on this phone", color = OffMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                        NeonBar(row.stat.fraction, Modifier.padding(top = 6.dp))
                    }
                    else -> Text("Not downloaded · press Store Selected Book below", color = OffMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                }
                if (row.stat.doneBytes > 0) {
                    Row(
                        Modifier.padding(top = 10.dp).heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, tc(0x8CF87171), RoundedCornerShape(12.dp))
                            .clickable(enabled = !busy, onClick = onRemove).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Delete, null, tint = OffRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Remove ${row.name} from this phone", color = OffRed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
