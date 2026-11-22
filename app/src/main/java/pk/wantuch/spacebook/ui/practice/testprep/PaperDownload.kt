package pk.wantuch.spacebook.ui.practice.testprep

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pk.wantuch.spacebook.data.prep.PastPaper
import pk.wantuch.spacebook.data.prep.PastPapers
import pk.wantuch.spacebook.data.prep.PrepText
import pk.wantuch.spacebook.ui.web.PdfSave

/*
 * "Download Paper" above both sides of the Past Paper Based Test (Irfan, 2026-11-22), as on the website (public/sb-pastprep.js ppdl/paperDoc):
 * left = the Practice Paper (the similar course MCQ now shown for every past question, no repeats), right = the real Past Paper.
 * The same colourful A4 paper (header band, candidate strip, two columns of MCQs, answer key page) is made on an unseen WebView and saved
 * straight to Downloads/SpaceBook as a PDF (ui/web/PdfSave.kt, with its notification).
 * Free plan: one paper on each side, at most 100 MCQs; the Teacher plan (prep) or the owner's pass downloads every paper in full.
 */
object PaperDownload {
    const val FREE_MCQS = 100
    private const val PREFS = "sb_past_prep"

    class Item(val q: String, val o: List<String>, val a: Int, val t: String)

    /** the paper this device already downloaded free on that side ("past" / "practice"): id to name, or null */
    fun freeUsed(context: Context, kind: String): Pair<String, String>? {
        val v = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("dl:$kind", null) ?: return null
        return v.substringBefore('|') to v.substringAfter('|')
    }
    fun markFree(context: Context, kind: String, id: String, name: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("dl:$kind", "$id|$name").apply()
    }

    fun items(vm: PastPrepViewModel, paper: PastPaper, kind: String): List<Item> {
        if (kind == "past") return paper.qs.map { Item(it.q, it.o, it.a, "") }
        val seen = HashSet<String>()
        val out = ArrayList<Item>()
        for (q in paper.qs) {
            var it = vm.pick(q)?.item
            if (it != null && PrepText.stem(it.q) in seen) {
                it = PastPapers.choices(q, paper, false, vm.cls) { false }.asSequence()
                    .mapNotNull { id -> if (id.startsWith("x:")) PastPapers.poolItem(paper, id) else paper.bank[id] }
                    .firstOrNull { x -> PrepText.stem(x.q) !in seen }
            }
            if (it == null) continue
            val stem = PrepText.stem(it.q)
            seen.add(stem)
            out.add(Item(stem, it.o, it.a, listOf(if (it.c > 0) "Class ${it.c}" else "", it.t).filter { s -> s.isNotBlank() }.joinToString(" · ")))
        }
        return out
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    private fun txt(s: String) = esc(PrepText.flat(s)).replace("\n", "<br>")

    /** the paper (the website's paperDoc) */
    fun html(kind: String, items: List<Item>, test: String, full: String, title: String, sub: String, free: Boolean): String {
        val past = kind == "past"
        val n = items.size
        val c1 = if (past) "#f97316" else "#2563eb"; val c2 = if (past) "#dc2626" else "#7c3aed"
        val tint = if (past) "#fff7ed" else "#eff6ff"; val edge = if (past) "#fdba74" else "#93c5fd"
        val qh = items.mapIndexed { i, x ->
            val rtl = PastPapers.isUrdu(x.q)
            "<li class=\"qq\"" + (if (rtl) " dir=\"rtl\" lang=\"ur\"" else "") + "><div class=\"qh\"><span class=\"qn\">${i + 1}</span><div class=\"qt\">" + txt(x.q) +
                (if (x.t.isNotBlank()) "<div class=\"tp\">" + esc(x.t) + "</div>" else "") + "</div></div><ol class=\"op\">" +
                x.o.mapIndexed { k, t -> "<li" + (if (PastPapers.isUrdu(t)) " dir=\"rtl\"" else "") + "><span class=\"ol l${k % 4}\">${'A' + k}</span><span>" + txt(t) + "</span></li>" }.joinToString("") +
                "</ol></li>"
        }.joinToString("")
        val key = items.mapIndexed { i, x ->
            val k = if (x.a >= 0 && x.a < x.o.size) x.a else -1
            "<span class=\"kk\"><b>${i + 1}</b><i class=\"l" + (if (k < 0) "x" else (k % 4).toString()) + "\">" + (if (k < 0) "–" else ('A' + k).toString()) + "</i></span>"
        }.joinToString("")
        val st = "@page{size:A4;margin:11mm 10mm 13mm}*{box-sizing:border-box;-webkit-print-color-adjust:exact;print-color-adjust:exact}" +
            "body{margin:0;font:13.5px/1.45 Roboto,\"Noto Sans\",\"Noto Nastaliq Urdu\",sans-serif;color:#0f172a;background:#fff}" +
            ".hd{position:relative;overflow:hidden;border-radius:16px;padding:16px 20px;color:#fff;background:linear-gradient(120deg,$c1,$c2)}" +
            ".hd:after{content:\"\";position:absolute;right:-40px;top:-50px;width:190px;height:190px;border-radius:50%;background:rgba(255,255,255,.14)}" +
            ".hd:before{content:\"\";position:absolute;right:70px;bottom:-60px;width:120px;height:120px;border-radius:50%;background:rgba(255,255,255,.10)}" +
            ".br{display:flex;align-items:center;gap:8px;font-weight:900;font-size:15px;letter-spacing:.3px;position:relative;z-index:1}.br i{font-style:normal;font-size:20px}" +
            ".pl{margin-left:auto;background:#fff;color:$c2;border-radius:999px;padding:3px 12px;font-size:12px;font-weight:900}" +
            ".hd h1{margin:8px 0 2px;font-size:24px;line-height:1.2;position:relative;z-index:1}.hd .sb{opacity:.95;font-weight:600;position:relative;z-index:1}" +
            ".ch{display:flex;flex-wrap:wrap;gap:6px;margin-top:10px;position:relative;z-index:1}.ch span{background:rgba(255,255,255,.2);border:1px solid rgba(255,255,255,.45);border-radius:999px;padding:3px 11px;font-size:12px;font-weight:800}" +
            ".cd{display:grid;grid-template-columns:2fr 1fr 1fr 1fr;gap:8px;margin:12px 0 10px}.cd div{border:1.5px dashed $edge;background:$tint;border-radius:10px;padding:6px 10px 14px;font-size:11px;font-weight:800;color:#475569;text-transform:uppercase;letter-spacing:.4px}" +
            ".in{display:flex;gap:8px;align-items:flex-start;background:#f8fafc;border-left:4px solid $c1;border-radius:8px;padding:7px 12px;font-size:12px;color:#334155;margin-bottom:14px}" +
            "ol.qs{list-style:none;margin:0;padding:0;columns:2;column-gap:22px;column-rule:1px solid #e2e8f0}" +
            ".qq{break-inside:avoid;margin:0 0 12px;padding:8px 10px 9px;border-radius:12px;background:linear-gradient(180deg,$tint,#fff 70%);border:1px solid #edf2f7}" +
            ".qh{display:flex;gap:8px;align-items:flex-start}.qn{flex:none;min-width:24px;height:24px;padding:0 5px;border-radius:999px;display:flex;align-items:center;justify-content:center;font-size:12px;font-weight:900;color:#fff;background:linear-gradient(135deg,$c1,$c2)}" +
            ".qt{font-weight:700;min-width:0;overflow-wrap:anywhere}.tp{font-weight:600;font-size:10.5px;color:#64748b;margin-top:2px}" +
            "ol.op{list-style:none;margin:6px 0 0;padding:0;display:grid;grid-template-columns:1fr 1fr;gap:4px 10px}ol.op li{display:flex;gap:6px;align-items:flex-start;min-width:0;overflow-wrap:anywhere}" +
            ".ol{flex:none;width:19px;height:19px;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:10.5px;font-weight:900;border:1.5px solid}" +
            ".l0{color:#1d4ed8;border-color:#93c5fd;background:#eff6ff}.l1{color:#047857;border-color:#6ee7b7;background:#ecfdf5}.l2{color:#c2410c;border-color:#fdba74;background:#fff7ed}.l3{color:#7e22ce;border-color:#d8b4fe;background:#faf5ff}.lx{color:#64748b;border-color:#cbd5e1;background:#f8fafc}" +
            "[dir=rtl] .qt{font-size:15px;line-height:1.9}" +
            ".ak{break-before:page;margin-top:22px}.ak h2{margin:0 0 10px;padding:10px 16px;border-radius:12px;color:#fff;font-size:18px;background:linear-gradient(120deg,$c1,$c2)}" +
            ".key{display:grid;grid-template-columns:repeat(auto-fill,minmax(64px,1fr));gap:6px}.kk{display:flex;align-items:center;justify-content:space-between;gap:4px;border:1px solid #e2e8f0;border-radius:8px;padding:3px 6px 3px 8px;font-size:12px}" +
            ".kk i{font-style:normal;font-weight:900;width:22px;height:22px;border-radius:50%;display:flex;align-items:center;justify-content:center;border:1.5px solid}" +
            ".ft{margin-top:16px;text-align:center;font-size:11px;color:#64748b}.ft b{color:$c2}" +
            ".fr{margin-top:8px;text-align:center;font-size:11.5px;font-weight:700;color:#92400e;background:#fef3c7;border-radius:8px;padding:6px}"
        return "<!doctype html><html lang=\"en\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><title>" + esc(title) + "</title>" +
            "<style>" + st + "</style></head><body>" +
            "<header class=\"hd\"><div class=\"br\"><i>📘</i>SpaceBook · Tests Preps<span class=\"pl\">" + (if (past) "📜 PAST PAPER" else "🧠 PRACTICE PAPER") + "</span></div>" +
            "<h1>" + esc(test) + " · " + esc(title) + "</h1><div class=\"sb\">" + esc(sub) + "</div>" +
            "<div class=\"ch\"><span>📝 $n MCQs</span><span>✅ $n marks</span>" + (if (full.isNotBlank()) "<span>🎯 " + esc(full) + "</span>" else "") + "</div></header>" +
            "<div class=\"cd\"><div>Name</div><div>Roll No.</div><div>Date</div><div>Score&nbsp;&nbsp;/ $n</div></div>" +
            "<div class=\"in\">💡 <span>Choose the one best answer for each question. Each question carries one mark. The answer key is on the last page.</span></div>" +
            "<ol class=\"qs\">" + qh + "</ol>" +
            "<section class=\"ak\"><h2>🔑 Answer key · " + esc(test) + " " + esc(title) + "</h2><div class=\"key\">" + key + "</div>" +
            (if (free) "<div class=\"fr\">Free plan: one Past Paper and one Practice Paper, up to $FREE_MCQS MCQs each. The Teacher plan downloads every paper in full.</div>" else "") +
            "<div class=\"ft\">Made with <b>SpaceBook</b> · spacebook.pk · Prepare Smart • Practice More • Score Higher</div></section></body></html>"
    }

    /** the WebView the PDF is made on, kept until the file is saved */
    @SuppressLint("StaticFieldLeak")
    private var maker: WebView? = null

    fun save(context: Context, fileName: String, html: String, onDone: (Boolean) -> Unit) {
        // the WebView must be in the window to draw (a detached one never finishes the PDF): it goes UNDER the screen, behind the app's own view
        val act = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }.filterIsInstance<android.app.Activity>().firstOrNull()
        val root = act?.findViewById<android.view.ViewGroup>(android.R.id.content)
        val wv = WebView(act ?: context)
        maker = wv
        wv.settings.javaScriptEnabled = false
        root?.addView(wv, 0, android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT))
        var finished = false
        val finish: (Boolean) -> Unit = { ok ->
            if (!finished) {
                finished = true
                if (maker === wv) maker = null
                runCatching { root?.removeView(wv); wv.destroy() }
                onDone(ok)
            }
        }
        wv.webViewClient = object : WebViewClient() {
            var started = false
            override fun onPageFinished(view: WebView, url: String?) {
                if (started) return
                started = true
                view.postDelayed({ PdfSave.save(view, fileName) { ok -> finish(ok) } }, 400)
            }
        }
        wv.postDelayed({ if (!finished) { android.widget.Toast.makeText(context, "The PDF could not be saved. Please try again.", android.widget.Toast.LENGTH_LONG).show(); finish(false) } }, 90_000)
        wv.loadDataWithBaseURL("https://spacebook.pk/", html, "text/html", "utf-8", null)
    }
}

/** the two "Download Paper" buttons over the Practice (left) and Past Paper (right) sides; on a phone the past side is on top, so its button comes first */
@Composable
fun PaperDownloadRow(vm: PastPrepViewModel, track: TestTrack, paper: PastPaper, wide: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf<String?>(null) }
    var blocked by remember { mutableStateOf<Pair<String, String>?>(null) }   // kind to the paper already downloaded free
    var notice by remember { mutableStateOf<String?>(null) }                   // the free plan's notice before its one paper (the kind)
    val date = PastPapers.dateText(paper.date, paper.year)
    // go = pressed in the free plan's notice (Irfan, 2026-11-22: the notice always comes first, with the Download button right there)
    val start: (String, Boolean) -> Unit = start@{ kind, go ->
        if (busy != null) return@start
        scope.launch {
            val paid = vm.paidPrep()
            val id = track.id + ":" + paper.id
            val name = "${track.title} · ${paper.board} $date"
            if (!paid) {
                val had = PaperDownload.freeUsed(context, kind)
                if (had != null && had.first != id) { blocked = kind to had.second; return@launch }
                if (!go) { notice = kind; return@launch }
                PaperDownload.markFree(context, kind, id, name)
            }
            var items = PaperDownload.items(vm, paper, kind)
            if (!paid) items = items.take(PaperDownload.FREE_MCQS)
            if (items.isEmpty()) { android.widget.Toast.makeText(context, "There are no questions to download yet.", android.widget.Toast.LENGTH_LONG).show(); return@launch }
            val past = kind == "past"
            val html = PaperDownload.html(
                kind, items, track.title, track.fullName,
                if (past) "${paper.board} Past Paper" else "Practice Paper",
                if (past) (paper.folder.ifBlank { track.title }) + " · " + date + (if (paper.board == "Model") " · model paper from real past questions" else "")
                else "Similar MCQs from the course (Classes 1–12) for the ${paper.board} $date paper",
                !paid,
            )
            busy = kind
            PaperDownload.save(context, "SpaceBook ${track.title} " + (if (past) "${paper.board} Past Paper " else "Practice Paper ") + date, html) { busy = null }
        }
    }
    blocked?.let { (kind, had) ->
        AlertDialog(
            onDismissRequest = { blocked = null },
            title = { Text("🎁 Your free " + (if (kind == "past") "Past Paper" else "Practice Paper") + " is used") },
            text = {
                Text("The free plan downloads one Past Paper and one Practice Paper (up to ${PaperDownload.FREE_MCQS} MCQs each). You downloaded $had.\n\n" +
                    "Get the Teacher plan (Menu › Plans) to download every paper of every test, in full.")
            },
            confirmButton = { TextButton(onClick = { blocked = null; pk.wantuch.spacebook.billing.PlansRequest.open("{\"plan\":\"teacher\"}") }) { Text("⭐ See Student & Teacher plans") } },
            dismissButton = { TextButton(onClick = { blocked = null }) { Text("Close") } },
        )
    }
    notice?.let { kind ->
        val side = if (kind == "past") "Past Paper" else "Practice Paper"
        AlertDialog(
            onDismissRequest = { notice = null },
            title = { Text("🎁 Free plan: 1 $side") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("On the free plan you can download 1 Past Paper and 1 Practice Paper (up to ${PaperDownload.FREE_MCQS} MCQs each). Download this one now and see how it looks.\n\n" +
                        "With a paid plan you get much more: the Teacher plan downloads every paper of every test in full, with all Tests Preps; the Student plan opens all chapters of one class.")
                    DlButton(side, if (kind == "past") listOf(Color(0xFFF97316), Color(0xFFDC2626)) else listOf(Color(0xFF2563EB), Color(0xFF7C3AED)), false, true,
                        Modifier.fillMaxWidth(), "Download my free paper") { notice = null; start(kind, true) }
                    TextButton(onClick = { notice = null; pk.wantuch.spacebook.billing.PlansRequest.open("{\"plan\":\"teacher\"}") }, modifier = Modifier.fillMaxWidth()) {
                        Text("⭐ See Student & Teacher plans", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {},
        )
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(if (wide) 16.dp else 8.dp)) {
        val practice: @Composable () -> Unit = {
            DlButton("Practice Questions", listOf(Color(0xFF2563EB), Color(0xFF7C3AED)), busy == "practice", wide, Modifier.weight(1f)) { start("practice", false) }
        }
        val pastBtn: @Composable () -> Unit = {
            DlButton("${paper.board} Past Paper", listOf(Color(0xFFF97316), Color(0xFFDC2626)), busy == "past", wide, Modifier.weight(1f)) { start("past", false) }
        }
        if (wide) { practice(); pastBtn() } else { pastBtn(); practice() }
    }
}

@Composable
private fun DlButton(sub: String, colors: List<Color>, busy: Boolean, wide: Boolean, modifier: Modifier, label: String = "Download Paper", onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = if (wide) 52.dp else 48.dp).shadow(6.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(colors)).clickable(enabled = !busy, onClick = onClick).padding(horizontal = if (wide) 16.dp else 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(if (wide) 34.dp else 28.dp).clip(CircleShape).background(Color.White.copy(alpha = .22f)), contentAlignment = Alignment.Center) {
            if (busy) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
            else Icon(Icons.Filled.Download, null, tint = Color.White, modifier = Modifier.size(if (wide) 19.dp else 16.dp))
        }
        Column(Modifier.padding(start = if (wide) 10.dp else 6.dp)) {
            Text(if (busy) "Saving PDF…" else label, color = Color.White, fontWeight = FontWeight.Black, fontSize = if (wide) 16.sp else 14.sp, maxLines = 1)
            Text(sub, color = Color.White.copy(alpha = .92f), fontWeight = FontWeight.Bold, fontSize = if (wide) 12.sp else 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
