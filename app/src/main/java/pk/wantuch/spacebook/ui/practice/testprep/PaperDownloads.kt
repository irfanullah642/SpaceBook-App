package pk.wantuch.spacebook.ui.practice.testprep

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import pk.wantuch.spacebook.platform.ClassTests
import pk.wantuch.spacebook.domain.model.CtItem
import pk.wantuch.spacebook.platform.PastPapers
import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx

/*
 * 2026-11-30 Papers library (the website's sb-pastprep.js block of the same name, rules in PaperLib.kt): the custom "Save paper" feature is gone; Downloads lists
 * ready numbered papers made from the real MCQ banks. A free account downloads a limited number of papers in TOTAL (the administrator's number from
 * api/v2/paper-downloads.php, default 2); a paper downloaded before can be downloaded again; a paid plan has no limit.
 */

object PaperStore {
    private const val USE = "sbPastPrep:dluse:v1"
    private const val FREEK = "sbPastPrep:dlfree"
    var free by mutableIntStateOf(2); private set
    /** bumped on every change, so the Downloads section redraws */
    var version by mutableIntStateOf(0); private set
    private fun p(c: Context) = c.getSharedPreferences("sb_past_prep", Context.MODE_PRIVATE)

    fun initFree(c: Context) { free = p(c).getInt(FREEK, 2) }
    fun setFree(c: Context, n: Int) { free = n.coerceAtLeast(0); p(c).edit().putInt(FREEK, free).apply(); version++ }

    fun used(c: Context): Set<String> = runCatching { JSONObject(p(c).getString(USE, "{}")).keys().asSequence().toSet() }.getOrDefault(emptySet())
    fun markUsed(c: Context, id: String, label: String) {
        val o = runCatching { JSONObject(p(c).getString(USE, "{}")) }.getOrDefault(JSONObject())
        if (!o.has(id)) o.put(id, JSONObject().put("t", System.currentTimeMillis()).put("n", label))
        p(c).edit().putString(USE, o.toString()).apply(); version++
    }
}

/** one download at a time, with progress; the free limit is checked before it starts */
object PaperDl {
    class Prog(val label: String, val tag: String, val pct: Int, val msg: String)
    var prog by mutableStateOf<Prog?>(null); private set
    var blocked by mutableStateOf(false)

    private fun toast(c: Context, m: String) = Toast.makeText(c, m, Toast.LENGTH_LONG).show()

    fun run(
        ctx: Context, scope: CoroutineScope, vm: PastPrepViewModel, test: TestTrack, id: String, label: String, tag: String, kind: String, title: String, sub: String, file: String,
        load: suspend () -> List<PaperDownload.Item>,
    ) {
        prog?.let { toast(ctx, "Please wait: ${it.label} is still downloading."); return }
        scope.launch {
            val paid = vm.paidPrep()
            if (!paid && id !in PaperStore.used(ctx) && PaperStore.used(ctx).size >= PaperStore.free) { blocked = true; return@launch }
            prog = Prog(label, tag, 4, "Loading the questions")
            try {
                val items = load()
                if (items.isEmpty()) { toast(ctx, "There are no questions in this paper yet."); prog = null; return@launch }
                prog = Prog(label, tag, 30, "Building the paper")
                val html = withContext(kotlinx.coroutines.Dispatchers.Default) { PaperDownload.html(kind, items, test.title, test.fullName, title, sub, !paid) }
                prog = Prog(label, tag, 70, "Opening the paper")
                PaperDownload.save(ctx, file, html) { ok ->
                    if (ok) {
                        PaperStore.markUsed(ctx, id, label)
                        prog = Prog(label, tag, 100, "Done: saved as a PDF")
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ prog = null }, 1800)   // not the screen's scope: leaving the screen must not leave this stuck
                    } else prog = null
                }
            } catch (e: kotlinx.coroutines.CancellationException) { prog = null; throw e
            } catch (e: Exception) { toast(ctx, "The paper could not be made. Check the connection and try again."); prog = null }
        }
    }
}

/** the free plan's notice, with the Plans button */
@Composable
fun DlBlockedDialog() {
    if (!PaperDl.blocked) return
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = { PaperDl.blocked = false },
        containerColor = MenuBg, titleContentColor = Ink, textContentColor = Muted,
        title = { Text("🎁 Your free papers are used") },
        text = {
            Text("The free plan downloads ${PaperStore.free} papers in total (any class or test). You have downloaded ${PaperStore.used(ctx).size}.\n\n" +
                "Papers you already downloaded can be downloaded again. Get a plan to download every paper, in full.")
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { PaperDl.blocked = false; pk.wantuch.spacebook.billing.PlansRequest.open("{\"plan\":\"tests\"}") }) { Text("⭐ See the plans") } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { PaperDl.blocked = false }) { Text("Close") } },
    )
}

@Composable
private fun ProgBar(p: PaperDl.Prog, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(tc(0xF20B1A4A)).border(1.dp, tc(0x7338BDF8), RoundedCornerShape(14.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Text(p.label, color = Ink, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("${p.msg} · ${p.pct}%", color = Muted, fontSize = 11.sp, maxLines = 1)
        }
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Pill)) {
            Box(Modifier.fillMaxWidth(p.pct / 100f).fillMaxHeight().background(Blue2))
        }
    }
}

/** the small progress bar shown while a download runs and the Downloads section is not open */
@Composable
fun DlFloat(modifier: Modifier = Modifier) { PaperDl.prog?.let { ProgBar(it, modifier.padding(10.dp)) } }

@Composable
private fun DlRow(title: String, sub: String, busy: Boolean, onDownload: () -> Unit, onDelete: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Pill).padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onDelete != null) SmallButton("🗑", tc(0xFFDC2626), onClick = onDelete)
        SmallButton("⬇ Download", tc(0xFF2563EB), enabled = !busy, onClick = onDownload)
    }
}

@Composable
private fun Fold(title: String, note: String, open0: Boolean = false, content: @Composable () -> Unit) {
    var open by remember { mutableStateOf(open0) }
    LaunchedEffect(open0) { if (open0) open = true }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { open = !open }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text((if (open) "▾ " else "▸ ") + title, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            Text("  $note", color = Muted, fontSize = 11.sp)
        }
        if (open) content()
    }
}

private fun toItem(x: CtItem) = PaperDownload.Item(x.q, x.o, x.a, (x.t ?: "").take(90))

private class Card(val id: String, val num: Int, val n: Int, val note: String, val label: String)

@Composable
private fun PaperCard(c: Card, got: Boolean, busy: Boolean, modifier: Modifier, onTap: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.clip(shape).background(if (got) tc(0x2E10B981) else tc(0x292563EB)).border(1.dp, if (got) tc(0x8C34D399) else tc(0x6660A5FA), shape)
            .clickable(enabled = !busy, onClick = onTap).padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Paper ${c.num}", color = Ink, fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
            if (got) Text("✔", color = tf(0xFF6EE7B7), fontWeight = FontWeight.Black, fontSize = 13.sp)
        }
        Text("${c.n} MCQs" + if (c.note.isNotEmpty()) " · ${c.note}" else "", color = tf(0xFF93C5FD), fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** the cards of one list, three to a row */
@Composable
private fun CardGrid(cards: List<Card>, used: Set<String>, busy: Boolean, onTap: (Card) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        cards.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { c -> PaperCard(c, c.id in used, busy, Modifier.weight(1f)) { onTap(c) } }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun TabChip(text: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(50)).background(if (on) Blue else Pill).border(1.dp, if (on) Blue2 else Edge, RoundedCornerShape(50)).clickable(onClick = onClick).padding(vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (on) Color.White else Ink, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1) }
}

/** the Downloads library: test -> type (Class wise / Subject wise / Mixed / Real past papers) -> class -> subject -> numbered papers (the website's library; rules in PaperLib) */
@Composable
internal fun DownloadsSection(vm: PastPrepViewModel, t: TestTrack, pp: Color) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    @Suppress("UNUSED_VARIABLE") val ver = PaperStore.version
    var paid by remember { mutableStateOf(false) }
    LaunchedEffect(t.id) { vm.loadFreeLimit(); paid = vm.paidPrep() }
    val busy = PaperDl.prog != null
    val used = PaperStore.used(ctx)
    val usedN = used.size

    var tab by remember { mutableStateOf("class") }
    var q by remember { mutableStateOf("") }
    var filt by remember { mutableIntStateOf(0) }
    var pool by remember(t.id) { mutableStateOf<PaperLib.Pool?>(null) }
    var idx by remember { mutableStateOf<pk.wantuch.spacebook.domain.model.CtIndex?>(null) }
    var failed by remember(t.id) { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(t.id, retry) {
        failed = false
        pool = runCatching { PaperLib.pool(ClassTests.classWise(ctx, t.id)) }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; failed = true }.getOrNull()
        if (idx == null) idx = runCatching { ClassTests.index(ctx) }.getOrNull()
    }

    HubSection("⬇️", "Downloads", "Ready papers for ${t.title}, each a fixed set of MCQs with its answer key: tap one to get the PDF. One download at a time.", tc(0xFF0EA5E9), tc(0xFF2563EB)) {
        Text(
            if (paid) "✅ Your plan has no limit on paper downloads."
            else "🎁 Free plan: ${minOf(usedN, PaperStore.free)} of ${PaperStore.free} papers downloaded. A paper you have downloaded can be downloaded again." + if (usedN >= PaperStore.free) " Get a plan to download more." else "",
            fontSize = 12.sp, color = tf(0xFFBAE6FD))
        PaperDl.prog?.let { ProgBar(it) }
    }

    val tabs = listOf("class" to "🏫 Class wise", "subject" to "📚 Subject wise", "mixed" to "🧩 Mixed", "real" to "📄 Real past papers")
    HubSection("📚", "Papers", "Search by class, subject or paper number.", tc(0xFF16A34A), tc(0xFF22C55E)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tabs.take(2).forEach { (k, name) -> TabChip(name, tab == k, Modifier.weight(1f)) { tab = k } }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tabs.drop(2).forEach { (k, name) -> TabChip(name, tab == k, Modifier.weight(1f)) { tab = k } }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1.4f).clip(RoundedCornerShape(12.dp)).background(Pill).border(1.dp, Edge, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
                if (q.isEmpty()) Text("Search: class 5, paper 7", color = Muted, fontSize = 13.sp, maxLines = 1)
                androidx.compose.foundation.text.BasicTextField(
                    value = q, onValueChange = { q = it.take(40) }, singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Ink), modifier = Modifier.fillMaxWidth())
            }
            Picker("", listOf("All papers", "Not downloaded", "Downloaded"), filt, pp, Modifier.weight(1f), fill = true) { filt = it }
        }
        val words = q.lowercase().trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val active = words.isNotEmpty() || filt != 0
        fun keep(c: Card) = words.all { it in c.label } && (filt == 0 || (filt == 1 && c.id !in used) || (filt == 2 && c.id in used))
        val tap: (Card) -> Unit = { c -> startPaper(ctx, scope, vm, t, c.id, idx, pool) }

        when {
            tab != "real" && failed -> {
                Text("The papers could not be loaded. Check the connection and try again.", fontSize = 12.sp, color = Muted)
                SmallButton("Try again", pp) { retry++ }
            }
            tab == "real" -> {
                val rows = vm.papers.filter { r ->
                    val lab = "${r.board} ${PastPapers.dateText(r.date, r.year)} past paper".lowercase()
                    val id = "rp:${t.id}:${r.id}"
                    words.all { it in lab } && (filt == 0 || (filt == 1 && id !in used) || (filt == 2 && id in used))
                }
                if (rows.isEmpty()) Text(if (active) "No paper matches." else "No real past papers for this test yet.", fontSize = 12.sp, color = Muted)
                rows.forEach { r ->
                    val date = PastPapers.dateText(r.date, r.year)
                    val got = "rp:${t.id}:${r.id}" in used
                    DlRow("${r.board} · $date" + if (got) "  ✔" else "", "${r.n} MCQs" + if (r.board == "Model") " · model paper" else " · real past paper", busy, {
                        PaperDl.run(ctx, scope, vm, t, "rp:${t.id}:${r.id}", "${t.title} · ${r.board} $date", "real", "past", "${r.board} Past Paper", "${r.title.ifBlank { t.title }} · $date",
                            "SpaceBook ${t.title} ${r.board} Past Paper $date") { PastPapers.paper(ctx, r).qs.map { qq -> PaperDownload.Item(qq.q, qq.o, qq.a, "") } }
                    })
                }
            }
            pool == null -> Text("Loading the papers…", fontSize = 12.sp, color = Muted)
            tab == "subject" && idx == null -> Text("Loading the papers…", fontSize = 12.sp, color = Muted)
            else -> {
                val groups = libGroups(tab, t, pool!!, idx, vm)
                var any = false
                groups.forEach { g ->
                    val lists = g.subs.map { s -> s to matches(s, words, filt, used) }.filter { it.second.isNotEmpty() }
                    if (lists.isEmpty()) return@forEach
                    any = true
                    val total = g.subs.sumOf { it.count }
                    val gotN = g.subs.sumOf { s -> (1..s.count).count { k -> s.card(k).id in used } }
                    val body: @Composable () -> Unit = {
                        if (g.intro.isNotEmpty()) Text(g.intro, fontSize = 11.sp, color = tf(0xFF93C5FD))
                        lists.forEach { (s, hits) ->
                            if (s.title.isNotEmpty()) Text(s.title + " · " + plural(if (active) hits.size else s.count) + if (active) " match" else "", color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                            if (active) {
                                CardGrid(hits.take(LIB_SHOW).map { s.card(it) }, used, busy, tap)
                                if (hits.size > LIB_SHOW) Text("Showing the first $LIB_SHOW of ${hits.size}. Type a paper number or more words to narrow it.", fontSize = 11.sp, color = Muted)
                            } else if (s.count <= LIB_RANGE) CardGrid((1..s.count).map { s.card(it) }, used, busy, tap)
                            else for (from in 1..s.count step LIB_RANGE) {
                                val to = minOf(s.count, from + LIB_RANGE - 1)
                                val n = (from..to).count { k -> s.card(k).id in used }
                                Fold("Papers $from–$to", if (n > 0) "$n downloaded" else "") { CardGrid((from..to).map { s.card(it) }, used, busy, tap) }
                            }
                        }
                    }
                    if (g.label.isEmpty()) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { body() }
                    else Fold(g.label, plural(total) + if (gotN > 0) " · $gotN downloaded" else "", active) { body() }
                }
                if (!any) Text(if (active) "No paper matches. Try another word, such as \"class 5\" or \"paper 7\"." else "No papers for this test yet.", fontSize = 12.sp, color = Muted)
            }
        }
    }
}

private const val LIB_RANGE = 50
private const val LIB_SHOW = 60
private fun plural(n: Int) = "$n paper" + if (n == 1) "" else "s"

/** one list of numbered papers: only a count and a card maker, so a thousand papers cost nothing until a range is opened */
private class PaperList(val title: String, val count: Int, val card: (Int) -> Card)
private class PaperGroup(val label: String, val intro: String, val subs: List<PaperList>)

private fun matches(s: PaperList, words: List<String>, filt: Int, used: Set<String>): List<Int> {
    if (words.isEmpty() && filt == 0) return if (s.count > 0) listOf(1) else emptyList()
    return (1..s.count).filter { k ->
        val c = s.card(k)
        words.all { it in c.label } && (filt == 0 || (filt == 1 && c.id !in used) || (filt == 2 && c.id in used))
    }
}

private fun libGroups(tab: String, t: TestTrack, pool: PaperLib.Pool, idx: pk.wantuch.spacebook.domain.model.CtIndex?, vm: PastPrepViewModel): List<PaperGroup> {
    val out = ArrayList<PaperGroup>()
    val size = PaperLib.SIZE
    when (tab) {
        "class" -> {
            val names = idx?.classes?.values?.flatten()?.associate { it.s to it.name }.orEmpty()
            for (c in 1..12) {
                val g = pool.cls[c.toString()] ?: continue
                val cnt = g.mapValues { it.value.size }
                val p = PaperLib.strataCount(cnt, PaperLib.CAP_CLASS)
                if (p == 0) continue
                val tot = cnt.values.sum()
                val qt = PaperLib.quotas(cnt)
                val mix = qt.keys.sortedByDescending { qt[it] }.joinToString(" · ") { (names[it] ?: it.replace(Regex("^cls\\d+-"), "")) + ": " + qt[it] }
                val intro = "$tot MCQs fit ${t.title} in Class $c. " + (if (tot < size) "This is a small pool: one paper with all of them. " else "Different papers share some MCQs (the same MCQ is in about ${maxOf(1, Math.round(p.toDouble() * size / tot).toInt())} of them). ") + (PaperLib.strataCount(cnt, Int.MAX_VALUE).let { all -> if (all > p) "Showing the first $p of $all possible papers. " else if (tot >= size) "All $p possible papers are listed. " else "" }) + "Each paper: $mix"
                out.add(PaperGroup("🏫 Class $c · all subjects", intro, listOf(PaperList("", p) { k -> Card("cw:${t.id}:$c:$k", k, minOf(tot, size), "", "class $c all subjects paper $k") })))
            }
        }
        "subject" -> for (c in 1..12) {
            val subs = idx?.let { ClassTests.books(it, c) }.orEmpty().mapNotNull { b ->
                val bank = if (b.bank > 0) b.bank else b.n
                val p = PaperLib.subjectCount(bank)
                if (p == 0) null else PaperList("${b.name} · $bank MCQs" + if (bank < size) " (small pool: one paper)" else "", p) { k -> Card("sw:${b.s}:$k", k, minOf(size, bank), "", "class $c ${b.name} paper $k".lowercase()) }
            }
            if (subs.isNotEmpty()) out.add(PaperGroup("🏫 Class $c", "", subs))
        }
        "mixed" -> {
            val mc = pool.mix.mapValues { it.value.size }
            val mt = mc.values.sum()
            val mp = PaperLib.strataCount(mc, PaperLib.CAP_MIXED)
            if (mp > 0) {
                val mq = PaperLib.quotas(mc)
                out.add(PaperGroup("", "$mt MCQs of Classes 1–12 fit ${t.title}. Different papers share some MCQs. " + PaperLib.strataCount(mc, Int.MAX_VALUE).let { all -> if (all > mp) "Showing the first $mp of $all possible papers. " else "" } + "Each paper has every class in proportion: " + mq.keys.sortedBy { it.toInt() }.joinToString(" · ") { "Class $it: ${mq[it]}" },
                    listOf(PaperList("", mp) { k -> Card("mx:${t.id}:$k", k, minOf(mt, size), "", "mixed all classes paper $k") })))
            }
        }
    }
    return out
}

/** one library paper: its PDF is made from the seed and the bank (nothing is stored) */
private fun startPaper(
    ctx: Context, scope: CoroutineScope, vm: PastPrepViewModel, t: TestTrack, id: String, idx: pk.wantuch.spacebook.domain.model.CtIndex?, pool: PaperLib.Pool?,
) {
    val p = id.split(':')
    when (p[0]) {
        "sw" -> {
            val bid = p[1]; val k = p[2].toInt()
            var cls = 0
            val b = idx?.classes?.entries?.firstNotNullOfOrNull { (c, l) -> l.firstOrNull { it.s == bid }?.also { cls = c.toInt() } } ?: return
            val bank = if (b.bank > 0) b.bank else b.n
            val cnt = PaperLib.subjectCount(bank)
            val ttl = "Class $cls · ${b.name} · Paper $k"
            PaperDl.run(ctx, scope, vm, t, id, ttl, "lib", "practice", ttl,
                "Subject Wise · paper $k of $cnt · a different set and order of MCQs for every paper number", "SpaceBook Class $cls ${b.name} Paper $k") {
                val bk = ClassTests.book(ctx, b)
                if (bk == null) emptyList() else PaperLib.subjectPaper(bk.items.keys.toList(), "sw:${b.s}", k).mapNotNull { bk.items[it] }.map { toItem(it) }
            }
        }
        "cw" -> {
            val cls = p[2]; val k = p[3].toInt()
            val g = pool?.cls?.get(cls) ?: return
            PaperDl.run(ctx, scope, vm, t, id, "${t.title} · Class $cls · Paper $k", "lib", "practice", "Class $cls · all subjects · Paper $k",
                "Class Wise paper $k · the class subject mix · ${t.title}", "SpaceBook ${t.title} Class $cls Class Wise Paper $k") {
                val books = ClassTests.classFile(ctx, "cls$cls.json").books
                PaperLib.strataPaper(g, "cw:${t.id}:$cls", k, PaperLib.CAP_CLASS).mapNotNull { (bk, ref) -> books[bk]?.items?.get(ref.substringAfter(':')) }.map { toItem(it) }
            }
        }
        "mx" -> {
            val k = p[2].toInt()
            val mix = pool?.mix ?: return
            PaperDl.run(ctx, scope, vm, t, id, "${t.title} · Mixed · Paper $k", "lib", "practice", "Mixed · all classes · Paper $k",
                "Mixed paper $k · Classes 1–12 in proportion · ${t.title}", "SpaceBook ${t.title} Mixed Paper $k") {
                val picks = PaperLib.strataPaper(mix, "mx:${t.id}", k, PaperLib.CAP_MIXED)
                val files = HashMap<String, Map<String, pk.wantuch.spacebook.domain.model.CtBook>>()
                picks.map { it.first }.distinct().forEach { c -> files[c] = ClassTests.classFile(ctx, "cls$c.json").books }
                picks.mapNotNull { (c, ref) -> files[c]?.get(ref.substringBefore('/'))?.items?.get(ref.substringAfter('/')) }.map { toItem(it) }
            }
        }
    }
}
