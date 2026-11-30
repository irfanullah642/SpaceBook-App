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
import pk.wantuch.spacebook.data.prep.ClassTests
import pk.wantuch.spacebook.data.prep.CtItem
import pk.wantuch.spacebook.data.prep.PastPapers
import pk.wantuch.spacebook.ui.practice.testprep.PastPrepViewModel.Tab
import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * 2026-11-30 Papers: saved papers, the Downloads section, the free limit, one download at a time (the website's sb-pastprep.js block of the same name).
 * A paper made in Class Wise / Subject Wise / Subject, class to class can be saved exactly as set (the current variant of every question) and is
 * listed in Downloads with the built-in papers. A free account downloads a limited number of papers in TOTAL (the administrator's number from
 * api/v2/paper-downloads.php, default 2); a paper downloaded before can be downloaded again; a paid plan has no limit.
 */

class SavedPaper(
    val id: String, val test: String, val testTitle: String, val kind: String, val cls: Int, val subj: String, val title: String, val sub: String,
    val n: Int, val items: List<PaperDownload.Item>, val at: Long, val name: String = title,
) {
    /** the same paper under another name (a saved paper has a name; the title says its class / subject) */
    fun named(nm: String) = SavedPaper(id, test, testTitle, kind, cls, subj, title, sub, n, items, at, nm)
}

object PaperStore {
    private const val SAVED = "sbPastPrep:saved:v1"
    private const val USE = "sbPastPrep:dluse:v1"
    private const val FREEK = "sbPastPrep:dlfree"
    private const val MAX = 40
    var free by mutableIntStateOf(2); private set
    /** bumped on every change, so the Downloads section redraws */
    var version by mutableIntStateOf(0); private set
    private fun p(c: Context) = c.getSharedPreferences("sb_past_prep", Context.MODE_PRIVATE)

    fun initFree(c: Context) { free = p(c).getInt(FREEK, 2) }
    fun setFree(c: Context, n: Int) { free = n.coerceAtLeast(0); p(c).edit().putInt(FREEK, free).apply(); version++ }

    fun saved(c: Context): List<SavedPaper> = runCatching {
        val a = JSONArray(p(c).getString(SAVED, "[]"))
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val it = o.getJSONArray("items")
            SavedPaper(o.getString("id"), o.optString("test"), o.optString("testTitle"), o.optString("kind"), o.optInt("cls"), o.optString("subj"), o.optString("title"), o.optString("sub"),
                o.optInt("n"), (0 until it.length()).map { k ->
                    val x = it.getJSONObject(k); val os = x.getJSONArray("o")
                    PaperDownload.Item(x.optString("q"), (0 until os.length()).map { j -> os.getString(j) }, x.optInt("a"), x.optString("t"))
                }, o.optLong("at"), o.optString("name").ifBlank { o.optString("title") })
        }
    }.getOrDefault(emptyList())

    private fun enc(sp: SavedPaper) = JSONObject().put("id", sp.id).put("test", sp.test).put("testTitle", sp.testTitle).put("kind", sp.kind).put("cls", sp.cls).put("subj", sp.subj)
        .put("title", sp.title).put("name", sp.name).put("sub", sp.sub).put("n", sp.n).put("at", sp.at)
        .put("items", JSONArray().also { arr -> sp.items.forEach { x -> arr.put(JSONObject().put("q", x.q).put("o", JSONArray(x.o)).put("a", x.a).put("t", x.t)) } })

    private fun put(c: Context, list: List<SavedPaper>): Boolean {
        val arr = JSONArray(); list.forEach { arr.put(enc(it)) }
        val ok = p(c).edit().putString(SAVED, arr.toString()).commit()
        if (ok) version++
        return ok
    }
    fun save(c: Context, sp: SavedPaper): Boolean = put(c, (listOf(sp) + saved(c).filter { it.id != sp.id }).take(MAX))
    fun delete(c: Context, id: String) { put(c, saved(c).filter { it.id != id }) }

    fun used(c: Context): Set<String> = runCatching { JSONObject(p(c).getString(USE, "{}")).keys().asSequence().toSet() }.getOrDefault(emptySet())
    fun markUsed(c: Context, id: String, label: String) {
        val o = runCatching { JSONObject(p(c).getString(USE, "{}")) }.getOrDefault(JSONObject())
        if (!o.has(id)) o.put(id, JSONObject().put("t", System.currentTimeMillis()).put("n", label))
        p(c).edit().putString(USE, o.toString()).apply(); version++
    }

    private fun hashStr(t: String): String { var h = 5381; for (ch in t) h = (h shl 5) + h + ch.code; return (h.toLong() and 0xFFFFFFFFL).toString(36) }
    private fun item(x: CtItem) = PaperDownload.Item(x.q, x.o, x.a, (x.t ?: "").take(90))

    /** the paper on screen, exactly as set: the current variant of every question (Class Wise, Subject Wise, class to class) */
    fun snap(vm: PastPrepViewModel, t: TestTrack, rng: RangeSel?): SavedPaper? {
        val items = ArrayList<PaperDownload.Item>(); val keys = ArrayList<String>()
        val kind: String; val cls = vm.cls; var subj = ""; val title: String; val sub: String
        when (vm.tab) {
            Tab.CLASS -> {
                val c = vm.cw ?: return null
                kind = "class"
                for (n in 1..c.n) vm.cwPick(n)?.let { keys.add(it.ref.s + "/" + it.ref.id); items.add(item(it.ref.item)) }
                title = "Class $cls · all subjects"; sub = "Class Wise test · ${t.title}"
            }
            Tab.SUBJECT -> {
                val b = vm.ctBook ?: return null
                kind = if (rng != null) "range" else "subject"; subj = b.name
                for (n in 1..b.qs.size) vm.ctPick(n)?.let { keys.add(it.id); items.add(item(it.item)) }
                title = "Class $cls · ${b.name}"; sub = (if (rng != null) "Subject, class to class · " else "Subject Wise test · ") + t.title
            }
            else -> return null
        }
        if (items.isEmpty()) return null
        return SavedPaper("${t.id}:$kind:$cls:${hashStr(keys.joinToString("|"))}", t.id, t.title, kind, cls, subj, title, sub, items.size, items, System.currentTimeMillis())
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

    fun runSaved(ctx: Context, scope: CoroutineScope, vm: PastPrepViewModel, test: TestTrack, p: SavedPaper) =
        run(ctx, scope, vm, test, p.id, p.name, "saved", "practice", p.title, p.sub + " · saved paper", "SpaceBook ${p.testTitle} ${p.name}") { p.items }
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
                "Papers you saved stay in Downloads. Get a plan to download every paper, in full.")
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { open = !open }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text((if (open) "▾ " else "▸ ") + title, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            Text("  $note", color = Muted, fontSize = 11.sp)
        }
        if (open) content()
    }
}

private fun toItem(x: CtItem) = PaperDownload.Item(x.q, x.o, x.a, (x.t ?: "").take(90))

/** the Downloads section: My papers (saved) and the built-in papers of this test */
@Composable
internal fun DownloadsSection(vm: PastPrepViewModel, t: TestTrack, pp: Color) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    @Suppress("UNUSED_VARIABLE") val ver = PaperStore.version
    var paid by remember { mutableStateOf(false) }
    LaunchedEffect(t.id) { vm.loadFreeLimit(); paid = vm.paidPrep() }
    val busy = PaperDl.prog != null
    val mine = PaperStore.saved(ctx).filter { it.test == t.id }
    val used = PaperStore.used(ctx).size

    HubSection("⬇️", "Downloads", "Your saved papers and the built-in papers of ${t.title}. One download at a time.", tc(0xFF0EA5E9), tc(0xFF2563EB)) {
        Text(
            if (paid) "✅ Your plan has no limit on paper downloads."
            else "🎁 Free plan: ${minOf(used, PaperStore.free)} of ${PaperStore.free} papers downloaded. A paper you have downloaded can be downloaded again." + if (used >= PaperStore.free) " Get a plan to download more." else "",
            fontSize = 12.sp, color = tf(0xFFBAE6FD))
        PaperDl.prog?.let { ProgBar(it) }
    }

    val kinds = listOf("class" to "🎓 Class Wise papers", "subject" to "📚 Subject Wise papers", "range" to "🧩 Subject, class to class papers")
    HubSection("📁", "My papers · ${mine.size}", "Papers you saved, with your questions as you set them.", tc(0xFF7C3AED), tc(0xFFC026D3)) {
        if (mine.isEmpty()) Text("Nothing saved yet. In Class Wise, Subject Wise or Subject, class to class, set your questions and press Save or Save & Download: the paper appears here.", fontSize = 12.sp, color = Muted)
        val fmt = remember { SimpleDateFormat("d MMM", Locale.US) }
        kinds.forEach { (k, name) ->
            val list = mine.filter { it.kind == k }
            if (list.isNotEmpty()) {
                Text("$name · ${list.size}", color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                list.forEach { p -> DlRow(p.name, "${p.title} · ${p.n} MCQs · saved ${fmt.format(Date(p.at))}", busy, { PaperDl.runSaved(ctx, scope, vm, t, p) }, { PaperStore.delete(ctx, p.id) }) }
            }
        }
    }

    HubSection("📚", "Built-in papers", "Real past papers, Class Wise papers and Subject Wise papers.", tc(0xFF16A34A), tc(0xFF22C55E)) {
        Fold("📄 Real past papers", "${vm.papers.size} papers", true) {
            if (vm.papers.isEmpty()) Text("No past papers for this test yet.", fontSize = 12.sp, color = Muted)
            vm.papers.forEach { r ->
                val date = PastPapers.dateText(r.date, r.year)
                DlRow("${r.board} · $date", "${r.n} MCQs" + if (r.board == "Model") " · model paper" else "", busy, {
                    PaperDl.run(ctx, scope, vm, t, "rp:${t.id}:${r.id}", "${t.title} · ${r.board} $date", "real", "past", "${r.board} Past Paper", "${r.title.ifBlank { t.title }} · $date",
                        "SpaceBook ${t.title} ${r.board} Past Paper $date") {
                        PastPapers.paper(ctx, r).qs.map { q -> PaperDownload.Item(q.q, q.o, q.a, "") }
                    }
                })
            }
        }
        Fold("🎓 Class Wise papers", "Class 1–12") {
            for (cls in 1..12) DlRow("Class $cls · all subjects", "100 MCQs from all its subjects", busy, {
                PaperDl.run(ctx, scope, vm, t, "cw:${t.id}:$cls", "${t.title} · Class $cls · all subjects", "cw", "practice", "Class $cls · all subjects", "Class Wise test · ${t.title}",
                    "SpaceBook ${t.title} Class $cls Class Wise paper") {
                    val c = ClassTests.classWise(ctx, t.id).classes[cls.toString()]
                    if (c == null || c.n == 0) emptyList() else {
                        val books = ClassTests.classFile(ctx, "cls$cls.json").books
                        val step = maxOf(1.0, c.n / 100.0)   // 100 MCQs spread over all the subjects
                        (0 until minOf(100, c.n)).mapNotNull { i -> ClassTests.cwSlot(c, Math.floor(i * step).toInt() + 1).firstOrNull()?.let { ClassTests.cwResolve(c, books, it)?.item } }.map(::toItem)
                    }
                }
            })
        }
        Fold("📚 Subject Wise papers", "by class") {
            var idx by remember { mutableStateOf<pk.wantuch.spacebook.data.prep.CtIndex?>(null) }
            var cls by remember { mutableStateOf(vm.cls) }
            LaunchedEffect(Unit) { idx = runCatching { ClassTests.index(ctx) }.getOrNull() }
            Picker("", (1..12).map { "Class $it" }, cls - 1, pp, Modifier.fillMaxWidth(), fill = true) { cls = it + 1 }
            val books = idx?.let { ClassTests.books(it, cls) }.orEmpty()
            if (idx != null && books.isEmpty()) Text("Class $cls subject papers are being added.", fontSize = 12.sp, color = Muted)
            books.forEach { b ->
                DlRow(b.name, "${b.n} MCQs", busy, {
                    PaperDl.run(ctx, scope, vm, t, "sw:${t.id}:${b.s}", "${t.title} · Class $cls · ${b.name}", "sw", "practice", "Class $cls · ${b.name}", "Subject Wise test · ${t.title}",
                        "SpaceBook ${t.title} Class $cls ${b.name}") {
                        ClassTests.book(ctx, b)?.let { bk -> bk.qs.mapNotNull { id -> bk.items[id] }.map(::toItem) }.orEmpty()
                    }
                })
            }
        }
    }
}

/** the save window: a new paper with a name, or replace a paper saved before (it keeps its name and gets the current questions) */
@Composable
fun SaveDialog(sp: SavedPaper, dl: Boolean, onCancel: () -> Unit, onDone: (SavedPaper) -> Unit) {
    val ctx = LocalContext.current
    val all = remember { PaperStore.saved(ctx).filter { it.test == sp.test } }
    val same = all.filter { it.kind == sp.kind }
    val unique = remember {
        val names = all.map { it.name }.toSet(); var nm = sp.title; var i = 2
        while (nm in names) { nm = sp.title + " ($i)"; i++ }
        nm
    }
    var replace by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(unique) }
    var pick by remember { mutableStateOf<String?>(null) }
    val canSave = if (replace) pick != null else name.isNotBlank()
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = tc(0xFF0B1A4A),
        title = { Text(if (dl) "Save & Download" else "Save paper", color = Ink, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${sp.title} · ${sp.n} MCQs", fontSize = 12.sp, color = Muted)
                Row(Modifier.fillMaxWidth().clickable { replace = false }, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (!replace) "◉ " else "○ ", color = tf(0xFF7DD3FC), fontSize = 16.sp)
                    Text("Save as a new paper", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                if (!replace) androidx.compose.foundation.text.BasicTextField(
                    value = name, onValueChange = { name = it.take(60) }, singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Ink),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Pill).border(1.dp, Edge, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
                )
                Row(Modifier.fillMaxWidth().then(if (same.isNotEmpty()) Modifier.clickable { replace = true } else Modifier), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (replace) "◉ " else "○ ", color = if (same.isNotEmpty()) tf(0xFF7DD3FC) else Muted, fontSize = 16.sp)
                    Text("Replace a paper I saved before", color = if (same.isNotEmpty()) Ink else Muted, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                if (replace) same.forEach { o ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (pick == o.id) tc(0x332563EB) else Pill).clickable { pick = o.id }.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(if (pick == o.id) "◉ " else "○ ", color = tf(0xFF7DD3FC))
                        Column {
                            Text(o.name, color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(o.title + " · " + o.n + " MCQs", color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (same.isEmpty()) Text("No saved paper of this kind yet.", fontSize = 11.5.sp, color = Muted)
            }
        },
        confirmButton = {
            SmallButton(if (dl) "Save & Download" else "Save", Blue, enabled = canSave) {
                val old = if (replace) same.firstOrNull { it.id == pick } else null
                val out = sp.named(old?.name ?: name.trim())
                if (old != null) PaperStore.delete(ctx, old.id)
                if (!PaperStore.save(ctx, out)) Toast.makeText(ctx, "This device has no room left. Delete a saved paper in Downloads and try again.", Toast.LENGTH_LONG).show()
                else { Toast.makeText(ctx, "Saved in Downloads: ${out.name} · ${out.n} MCQs", Toast.LENGTH_SHORT).show(); onDone(out) }
            }
        },
        dismissButton = { SmallButton("Cancel", Blue, onClick = onCancel) },
    )
}
