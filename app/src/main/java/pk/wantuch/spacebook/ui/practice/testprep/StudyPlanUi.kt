package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.platform.StudyNotifications
import pk.wantuch.spacebook.ui.theme.tc
import pk.wantuch.spacebook.ui.theme.tf
import pk.wantuch.spacebook.ui.theme.tx
import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.domain.repository.ReminderScheduler
import pk.wantuch.spacebook.ui.practice.testprep.PastPrepViewModel.Tab
import pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.fmt
import pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.one

/* The study plan on the practice page (StudyPlan.kt; the website's public/sb-studyplan.js): two chips in front of the counters and their windows. */

private val PInk: Color get() = tx(0xFF0F172A)
private val PMuted: Color get() = tx(0xFF64748B)
private val PLine: Color get() = tx(0xFFE2E8F0)

/** go to where the student left off: tab, class, paper or book, page */
fun applySpot(vm: PastPrepViewModel, s: PlanSpot?) {
    s ?: return
    val tab = runCatching { Tab.valueOf(s.tab) }.getOrDefault(Tab.PAST)
    vm.selectTab(tab)
    if (tab != Tab.PAST) vm.selectClass(s.cls)
    if (tab == Tab.PAST) vm.selectPaper(s.paper)
    if (tab == Tab.SUBJECT) s.book?.let { vm.selectBook(it) }
    vm.selectPage(s.page)
}

/** 📊 plan stats (once there is a plan) and 🗓️ Create plan / Edit plan, at the start of the counters row */
@Composable
fun StudyPlanChips(t: TestTrack, pp: Color, poolN: Int, onContinue: (PlanSpot?) -> Unit) {   // circular stats: Start Study, Today, Edit plan (RingStat, labels alternate below / above)
    val context = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val v = StudyPlans.version   // redraw on every change
    val plan = StudyPlans.plan(context, t.id)
    var create by remember { mutableStateOf(false) }
    // opened from the Study Plan page's Test Preps card: the Create plan window comes up by itself
    LaunchedEffect(StudyPlans.pendingCreate, t.id) { if (StudyPlans.pendingCreate == t.id) { StudyPlans.pendingCreate = null; create = true } }
    var stats by remember { mutableStateOf(false) }
    var selectedTrack by remember { mutableStateOf<PlanTrack?>(null) }
    LaunchedEffect(StudyPlans.pendingStats, t.id, plan != null) { if (StudyPlans.pendingStats == t.id && plan != null) { StudyPlans.pendingStats = null; stats = true } }
    if (plan != null) {
        StudyPlans.ensureTracks(plan)
        val c = StudyPlans.calc(plan)
        val label = when (c.state) {
            "soon" -> "Plan starts " + StudyPlans.niceShort(StudyPlans.parse(plan.start))
            "done" -> "Plan done 🎉"
            "over" -> "Plan ended · ${fmt(c.done)}/${fmt(c.total)}"
            else -> "Today ${fmt(c.todayN)}/${fmt(c.todayTarget)}" + when (c.state) { "fast" -> " ⚡"; "behind" -> " · ${fmt(c.pending)} pending"; else -> "" }
        }
        val pendingN = if (c.state == "behind") c.pending else 0
        val ringCol = if (c.state == "fast" || c.state == "done") tc(0xFF16A34A) else if (c.state == "behind") tc(0xFFF59E0B) else tc(0xFF2563EB)
        val todayPct = if (c.todayTarget > 0) minOf(100, (c.todayN * 100) / c.todayTarget) else 0
        RingStat("▶", "Start Study", 100, tc(0xFF16A34A), up = false, icon = true) { stats = true }
        RingStat(if (c.state == "soon" || c.state == "done" || c.state == "over") "📊" else "${fmt(c.todayN)}/${fmt(c.todayTarget)}",
            if (c.state == "soon" || c.state == "done" || c.state == "over") label.removePrefix("📊 ") else "Today" + if (pendingN > 0) " · ${fmt(pendingN)} pending" else "",
            todayPct, ringCol, up = true, icon = c.state == "soon" || c.state == "done" || c.state == "over") { stats = true }
    }
    RingStat("🗓️", if (plan == null) "Create plan" else "Edit plan", 100, tc(0xFF7C3AED), up = false, icon = true) { create = true }
    if (create) CreatePlanDialog(t, pp, plan, poolN, onDone = { saved -> create = false; if (saved) stats = true })
    if (stats && plan != null) PlanStatsDialog(t, pp, plan, onEdit = { stats = false; create = true }, onContinue = { stats = false; onContinue(plan.last) }, onClose = { stats = false })
    selectedTrack?.let { trk ->
        if (plan != null) TrackStatsDialog(trk, plan, onStudyNow = { onContinue(plan.last) }, onClose = { selectedTrack = null })
    }
}

/** the hub's cards draw bigger circles with every label under them */
val LocalRingBelow = androidx.compose.runtime.compositionLocalOf { false }

/** A round stat for the test page's top row: the value inside the ring, the label outside (below, or above when [up]) so neighbouring labels never collide. */
@Composable
fun RingStat(value: String, label: String, pct: Int, color: Color, up: Boolean, icon: Boolean = false, enabled: Boolean = true, onClick: (() -> Unit)? = null) {
    val big = LocalRingBelow.current
    val up = up && !big
    val sz = if (big) 58 else 46
    Column(
        Modifier.widthIn(min = if (big) 66.dp else 54.dp, max = if (big) 96.dp else 104.dp).alpha(if (enabled) 1f else .5f)
            .then(if (onClick != null && enabled) Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(15.dp), contentAlignment = Alignment.BottomCenter) {
            if (up) Text(label, fontSize = 10.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, color = tf(0xFF93C5FD), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.size(sz.dp).clip(CircleShape).background(tc(0xFF0B1A4A)), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(sz.dp)) {
                val w = 3.5.dp.toPx()
                drawCircle(tc(0x40E2E8F0), radius = (size.minDimension - w) / 2, style = Stroke(w))
                drawArc(color, -90f, pct.coerceIn(0, 100) * 3.6f, false, topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                    size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w), style = Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            }
            Text(value, fontSize = if (icon) (if (big) 21.sp else 17.sp) else (if (big) 13.sp else 11.sp), fontWeight = FontWeight.ExtraBold, color = tf(0xFFF1F5F9), maxLines = 1, softWrap = false, textAlign = TextAlign.Center)
        }
        Box(Modifier.height(15.dp), contentAlignment = Alignment.TopCenter) {
            if (!up) Text(label, fontSize = 10.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, color = tf(0xFF93C5FD), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun TodayRing(pct: Int, color: Color, size: Int = 42) {
    Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size.dp)) {
            val strokeWidth = 3.5.dp.toPx()
            val diameter = size.dp.toPx() - strokeWidth
            val radius = diameter / 2
            drawCircle(
                color = tc(0xFFE2E8F0),
                radius = radius,
                style = Stroke(strokeWidth)
            )
            val sweep = (pct.coerceIn(0, 100) / 100f) * 360f
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(strokeWidth)
            )
        }
        Text(
            "$pct%",
            fontSize = (size / 4).sp,
            fontWeight = FontWeight.ExtraBold,
            color = PInk,
            textAlign = TextAlign.Center
        )
    }
}

/** 2026-11-22 "simple and smart": up to five plain circles, the subject's short name and % INSIDE each ring, a tiny green dot under the open one */
@Composable
fun PlanCircles(plan: StudyPlan, activeTrackId: String?, onTrackClick: (PlanTrack) -> Unit, modifier: Modifier = Modifier) {
    StudyPlans.ensureTracks(plan)
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        plan.tracks.take(5).forEach { track ->
            val on = track.id == activeTrackId
            val pct = minOf(100, (track.doneToday * 100) / maxOf(1, track.targetToday))
            val ring = if (pct >= 100) tx(0xFF16A34A) else Color(track.color)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onTrackClick(track) }) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(if (on) tc(0xFF102A6B) else tc(0xFF0B1A4A)), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(46.dp)) {
                        val w = 3.5.dp.toPx()
                        val r = (size.minDimension - w) / 2
                        drawCircle(tc(0x40E2E8F0), radius = r, style = Stroke(w))
                        drawArc(ring, -90f, pct.coerceIn(0, 100) * 3.6f, false, topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                            size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w), style = Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(track.code, fontSize = 9.5.sp, lineHeight = 10.sp, fontWeight = FontWeight.Black, color = tf(0xFFF1F5F9), maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.widthIn(max = 36.dp))
                        Text("$pct%", fontSize = 9.sp, lineHeight = 10.sp, fontWeight = FontWeight.ExtraBold, color = tf(0xFF93C5FD))
                    }
                }
                Box(Modifier.padding(top = 1.dp).size(5.dp).clip(CircleShape).background(if (on) tc(0xFF16A34A) else Color.Transparent))
            }
        }
    }
}

@Composable
fun TodayBar(
    plan: StudyPlan,
    activeTrackId: String?,
    onTrackClick: (PlanTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    StudyPlans.ensureTracks(plan)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .border(1.dp, PLine, RoundedCornerShape(14.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        plan.tracks.forEach { track ->
            val isActive = track.id == activeTrackId
            val done = track.doneToday
            val target = maxOf(1, track.targetToday)
            val pct = minOf(100, (done * 100) / target)
            val trColor = Color(track.color)

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isActive) tc(0xFFEFF6FF) else Color.White)
                    .border(1.dp, if (isActive) tc(0xFF2563EB) else tc(0xFFE2E8F0), RoundedCornerShape(12.dp))
                    .clickable { onTrackClick(track) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TodayRing(pct, trColor, 38)
                Spacer(Modifier.height(3.dp))
                Text(track.code, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = PInk)
                Text("$done/$target", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PMuted)
                Spacer(Modifier.height(3.dp))
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isActive) tc(0xFF16A34A) else Color.Transparent)
                )
            }
        }
    }
}

@Composable
fun TrackStatsDialog(
    track: PlanTrack,
    plan: StudyPlan,
    onStudyNow: (PlanTrack) -> Unit,
    onClose: () -> Unit
) {
    val done = track.doneToday
    val target = maxOf(1, track.targetToday)
    val left = maxOf(0, target - done)
    val right = track.rightToday
    val wrong = track.wrongToday
    val acc = if (done > 0) (right * 100) / done else 0
    val trColor = Color(track.color)
    val pct = minOf(100, (done * 100) / target)

    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Column {
                Text(
                    when (track.type) {
                        "past" -> "📄 Past Paper Based"
                        "class" -> "🎓 Class Wise Test"
                        "subject" -> "📚 Subject Wise Test"
                        else -> "🔤 Word Bank"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = PMuted
                )
                Text(track.title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = PInk)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tc(0xFFF8FAFC))
                        .border(1.dp, PLine, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TodayRing(pct, trColor, 48)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("$done of $target done today", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PInk)
                        Text(
                            if (left > 0) "$left more left for today's target" else "🎉 Today's target complete!",
                            fontSize = 12.sp,
                            color = if (left > 0) PMuted else tx(0xFF16A34A),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tile(Modifier.weight(1f), "✔/✖", "$right / $wrong", "right / wrong")
                    Tile(Modifier.weight(1f), "🎯", "$acc%", "accuracy")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tile(Modifier.weight(1f), "⏱️", "${track.secToday / 60}m", "time studied")
                    Tile(Modifier.weight(1f), "📈", "${track.totalDone}/${track.totalPlan}", "overall progress")
                }

                if (track.type == "words") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Tile(Modifier.weight(1f), "✓", "${track.wordsKnown}", "already know")
                        Tile(Modifier.weight(1f), "⭐", "${track.wordsLearnt}", "learnt now")
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (wrong > 0) tc(0xFFFEF2F2) else tc(0xFFECFDF5))
                        .border(1.dp, if (wrong > 0) tc(0xFFFECACA) else tc(0xFFA7F3D0), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        if (wrong > 0) "⚠️ Weak topics: review wrong answers in this track" else "🎉 No weak topics today! 100% on target.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (wrong > 0) tx(0xFF991B1B) else tx(0xFF065F46)
                    )
                }
            }
        },
        confirmButton = {
            PlanChip("▶ Study this now", trColor, Color.White) {
                onStudyNow(track)
                onClose()
            }
        },
        dismissButton = {
            PlanChip("Close", Color.White, PMuted) { onClose() }
        }
    )
}

@Composable
private fun PlanChip(text: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).border(1.dp, lerp(bg, fg, .3f), RoundedCornerShape(50))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp))
}

@Composable
private fun Field(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tf(0xFF334155))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = PInk,
            modifier = Modifier.padding(top = 4.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(1.5.dp, tc(0xFFCBD5E1), RoundedCornerShape(10.dp))
                .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 11.dp))
    }
}

@Composable
internal fun CreatePlanDialog(t: TestTrack, pp: Color, old: StudyPlan?, poolN: Int, onDone: (Boolean) -> Unit) {
    val context = LocalContext.current
    val today = PlanNow.now().day
    var start by remember { mutableStateOf(old?.start ?: StudyPlans.day(today)) }
    var end by remember { mutableStateOf(old?.end ?: StudyPlans.day(today + 29)) }
    var from by remember { mutableStateOf(old?.from ?: "16:00") }
    var to by remember { mutableStateOf(old?.to ?: "18:00") }
    var total by remember { mutableStateOf((old?.total ?: if (poolN > 0) poolN else 1000).toString()) }
    var notify by remember { mutableStateOf(old?.notify ?: true) }
    var err by remember { mutableStateOf("") }
    var sure by remember { mutableStateOf(false) }
    // what is studied each day: four rows, each ticked or not, with MCQs a day (and a class / subject)
    val oldTr = old?.tracks.orEmpty()
    fun trOf(type: String) = oldTr.firstOrNull { it.type == type }
    val has = oldTr.isNotEmpty()
    var onPast by remember { mutableStateOf(!has || trOf("past") != null) }
    var onClass by remember { mutableStateOf(!has || trOf("class") != null) }
    var onSubj by remember { mutableStateOf(!has || trOf("subject") != null) }
    var onWords by remember { mutableStateOf(!has || trOf("words") != null) }
    var nPast by remember { mutableStateOf((trOf("past")?.targetToday ?: 15).toString()) }
    var nClass by remember { mutableStateOf((trOf("class")?.targetToday ?: 15).toString()) }
    var nSubj by remember { mutableStateOf((trOf("subject")?.targetToday ?: 15).toString()) }
    var nWords by remember { mutableStateOf((trOf("words")?.targetToday ?: 10).toString()) }
    var clsClass by remember { mutableStateOf(trOf("class")?.cls?.takeIf { it > 0 } ?: 9) }
    var clsSubj by remember { mutableStateOf(trOf("subject")?.cls?.takeIf { it > 0 } ?: 9) }
    var bookSubj by remember { mutableStateOf(trOf("subject")?.bookKey.orEmpty()) }
    var ctIdx by remember { mutableStateOf<pk.wantuch.spacebook.domain.model.CtIndex?>(null) }
    LaunchedEffect(Unit) { ctIdx = runCatching { pk.wantuch.spacebook.platform.ClassTests.index(context) }.getOrNull() }
    val subjBooks = ctIdx?.let { pk.wantuch.spacebook.platform.ClassTests.books(it, clsSubj) }.orEmpty()
    fun nice(n: String) = n.replace(Regex("\\s*[·\\uFFFD].*$"), "")
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun pickDate(cur: String, set: (String) -> Unit) {
        val (y, m, d) = StudyPlans.ymd(StudyPlans.parse(cur))
        DatePickerDialog(context, { _, yy, mm, dd -> set(StudyPlans.day(StudyPlans.epochDay(yy, mm + 1, dd))); err = "" }, y, m - 1, d).show()
    }
    fun pickTime(cur: String, set: (String) -> Unit) {
        val mm = StudyPlans.mins(cur)
        TimePickerDialog(context, { _, h, mi -> set(StudyPlans.hm(h, mi)); err = "" }, mm / 60, mm % 60, false).show()
    }
    val n = total.toIntOrNull() ?: 0
    fun check(): String = when {
        StudyPlans.parse(end) < StudyPlans.parse(start) -> "The end date must be on or after the start date."
        StudyPlans.parse(end) < today -> "The end date has already passed."
        StudyPlans.mins(to) - StudyPlans.mins(from) < 15 -> "The study hours must end at least 15 minutes after they start (on the same day)."
        n < 1 -> "Enter how many questions to cover."
        !(onPast || onClass || onSubj || onWords) -> "Tick at least one thing to study each day."
        else -> ""
    }
    AlertDialog(
        onDismissRequest = { onDone(false) },
        title = { Text("🗓️ ${if (old == null) "Create" else "Edit"} your ${t.title} study plan", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field("Start date", StudyPlans.nice(start), Modifier.weight(1f)) { pickDate(start) { start = it } }
                    Field("End date", StudyPlans.nice(end), Modifier.weight(1f)) { pickDate(end) { end = it } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field("Study daily from", StudyPlans.niceTime(from), Modifier.weight(1f)) { pickTime(from) { from = it } }
                    Field("to", StudyPlans.niceTime(to), Modifier.weight(1f)) { pickTime(to) { to = it } }
                }
                OutlinedTextField(total, { total = it.filter { ch -> ch.isDigit() }.take(6); err = "" }, label = { Text("Questions to cover") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Text(if (poolN > 0) "${t.title} has ${fmt(poolN)} course MCQs (🧠). Past paper questions count too." else "Every question you answer in this test counts.", fontSize = 12.sp, color = PMuted)
                Text("What to study each day", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 4.dp))
                @Composable fun trRow(on: Boolean, setOn: (Boolean) -> Unit, label: String, nv: String, setN: (String) -> Unit, extra: (@Composable () -> Unit)? = null) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { setOn(!on); err = "" }) {
                            Checkbox(on, { setOn(it); err = "" })
                            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (on) Row(Modifier.padding(start = 40.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            extra?.invoke()
                            OutlinedTextField(nv, { setN(it.filter { ch -> ch.isDigit() }.take(3)) }, singleLine = true, modifier = Modifier.width(78.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            Text("a day", fontSize = 12.sp, color = PMuted)
                        }
                    }
                }
                trRow(onPast, { onPast = it }, "📄 Past paper questions (${t.title})", nPast, { nPast = it })
                trRow(onClass, { onClass = it }, "🎓 Class Wise (all subjects mixed)", nClass, { nClass = it }) {
                    Picker("", (1..12).map { "Class $it" }, clsClass - 1, pp, Modifier.width(112.dp)) { clsClass = it + 1 }
                }
                trRow(onSubj, { onSubj = it }, "📚 One subject", nSubj, { nSubj = it }) {
                    Picker("", (1..12).map { "Class $it" }, clsSubj - 1, pp, Modifier.width(100.dp)) { clsSubj = it + 1; bookSubj = "" }
                    if (subjBooks.isNotEmpty()) {
                        val bi = subjBooks.indexOfFirst { it.s == bookSubj }.coerceAtLeast(0)
                        Picker("", subjBooks.map { nice(it.name) }, bi, pp, Modifier.width(120.dp)) { bookSubj = subjBooks[it].s }
                    }
                }
                trRow(onWords, { onWords = it }, "🔤 Word Bank words", nWords, { nWords = it })
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { notify = !notify }) {
                    Checkbox(notify, { notify = it })
                    Text("🔔 Remind me when study time comes", fontSize = 14.sp)
                }
                if (check().isEmpty()) {
                    val days = (StudyPlans.parse(end) - StudyPlans.parse(start) + 1).toInt()
                    val h = (StudyPlans.mins(to) - StudyPlans.mins(from)) / 60.0
                    val perH = n / (days * h)
                    Text("$days day${if (days == 1) "" else "s"} × ${one(h)} h a day = ${one(days * h)} study hours. Target: ${fmt(Math.ceil(n.toDouble() / days))} questions a day, about ${one(perH)} an hour" +
                        (if (perH > 120) " (that is a lot: more days or hours will help)" else "") + ".",
                        fontSize = 13.sp, color = tf(0xFF1E3A8A), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(tc(0xFFEFF6FF)).padding(10.dp))
                }
                if (err.isNotEmpty()) Text(err, color = tf(0xFFB91C1C), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                if (old != null) Text(if (sure) "Tap again to delete" else "Delete plan", color = tf(0xFFB91C1C), fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, tc(0xFFFCA5A5), RoundedCornerShape(10.dp)).clickable {
                        if (!sure) sure = true else { StudyPlans.delete(context, t.id); onDone(false) }
                    }.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        },
        confirmButton = {
            PlanChip(if (old == null) "Create plan" else "Save plan", pp, Color.White) {
                err = check()
                if (err.isNotEmpty()) return@PlanChip
                val p = old ?: StudyPlan(t.id, t.title, start, end, from, to, n)
                p.title = t.title; p.start = start; p.end = end; p.from = from; p.to = to; p.total = n; p.notify = notify
                val rows = listOf(onPast, onClass, onSubj, onWords).count { it }
                val share = maxOf(1, Math.round(n.toFloat() / rows))
                val tid = t.id; val tUp = tid.uppercase(java.util.Locale.US)
                fun keep(nw: PlanTrack): PlanTrack {
                    val o = oldTr.firstOrNull { it.id == nw.id && it.cls == nw.cls && it.bookKey == nw.bookKey } ?: return nw
                    return nw.also { it.doneToday = o.doneToday; it.rightToday = o.rightToday; it.wrongToday = o.wrongToday; it.totalDone = o.totalDone; it.secToday = o.secToday }
                }
                val tl = mutableListOf<PlanTrack>()
                if (onPast) tl.add(keep(PlanTrack("past:$tid", "past", tUp, "$tUp Past Paper", 0xFF2563EBL, nPast.toIntOrNull()?.coerceIn(1, 200) ?: 15, totalPlan = share)))
                if (onClass) tl.add(keep(PlanTrack("class:$tid", "class", "C$clsClass", "Class $clsClass (all subjects)", 0xFF059669L, nClass.toIntOrNull()?.coerceIn(1, 200) ?: 15, totalPlan = share, cls = clsClass)))
                if (onSubj) {
                    val bk = subjBooks.firstOrNull { it.s == bookSubj } ?: subjBooks.firstOrNull()
                    val nm = bk?.let { nice(it.name) } ?: "Subject"
                    val words = nm.split(Regex("\\s+")).filter { it.isNotBlank() }
                    val code = if (words.size > 1) words.map { it.first() }.joinToString("") else nm.take(4)
                    tl.add(keep(PlanTrack("subj:$tid", "subject", code, "$nm · Class $clsSubj", 0xFFD97706L, nSubj.toIntOrNull()?.coerceIn(1, 200) ?: 15, totalPlan = share, cls = clsSubj, bookKey = bk?.s.orEmpty())))
                }
                if (onWords) tl.add(keep(PlanTrack("words:$tid", "words", "Words", "Word Bank Vocabulary", 0xFF7C3AEDL, nWords.toIntOrNull()?.coerceIn(1, 200) ?: 10, totalPlan = share)))
                p.tracks.clear(); p.tracks.addAll(tl)
                StudyPlans.save(context, p)
                if (notify && Build.VERSION.SDK_INT >= 33 && !StudyNotifications.canNotify(context)) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                onDone(true)
            }
        },
        dismissButton = { PlanChip("Cancel", Color.White, pp) { onDone(false) } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlanStatsDialog(t: TestTrack, pp: Color, p: StudyPlan, onEdit: () -> Unit, onContinue: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val c = StudyPlans.calc(p)
    val msg = when (c.state) {
        "soon" -> "Your plan starts on ${StudyPlans.nice(p.start)} at ${StudyPlans.niceTime(p.from)}. You can start early: everything you answer counts."
        "done" -> "🎉 You covered all ${fmt(c.total)} questions. Well done!"
        "over" -> "The plan ended on ${StudyPlans.nice(p.end)} with ${fmt(c.remaining)} questions left. Edit the plan to give yourself more days."
        "fast" -> "⚡ You are fast! ${fmt(c.ahead)} questions ahead of plan, so the rest needs only ${fmt(c.perDay)} a day (was ${fmt(Math.ceil(c.perDay0))}). Keep going into the next hours' and days' work."
        "behind" -> "⏳ ${fmt(c.pending)} questions pending from missed time. They are spread over the ${c.daysLeft} day${if (c.daysLeft == 1) "" else "s"} left: now ${fmt(c.perDay)} a day, about ${one(c.perHour)} an hour."
        else -> "✅ On track. Keep to about ${one(c.perHour)} questions an hour."
    }
    val today = if (!c.inToday) "" else if (c.todayTarget > 0 && c.todayN >= c.todayTarget) "✔ Today's target is done. Anything more counts towards the next days."
        else "Today: ${fmt(maxOf(0, c.todayTarget - c.todayN))} more to reach ${fmt(c.todayTarget)}." + if (c.inHours) " This hour: ${fmt(c.hourN)}/${fmt(c.hourTarget)}." else " Study hours: ${StudyPlans.niceTime(p.from)}–${StudyPlans.niceTime(p.to)}."
    val (mbg, mfg) = when (c.state) { "fast", "done" -> tx(0xFFECFDF5) to tc(0xFF065F46); "behind", "over" -> tx(0xFFFFFBEB) to tc(0xFF92400E); else -> tx(0xFFEFF6FF) to tc(0xFF1E3A8A) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("📊 ${t.title} study plan", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${StudyPlans.nice(p.start)} → ${StudyPlans.nice(p.end)} · ${StudyPlans.niceTime(p.from)}–${StudyPlans.niceTime(p.to)} daily", fontSize = 12.sp, color = PMuted)
                LinearProgressIndicator(progress = { (c.pct / 100).toFloat() }, modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)), color = tc(0xFF16A34A), trackColor = PLine)
                Text("${fmt(c.done)} of ${fmt(c.total)} questions · ${c.pct.toInt()}%", fontSize = 13.sp, color = tf(0xFF475569))

                if (p.tracks.isNotEmpty()) {
                    var selectedTrackInStats by remember { mutableStateOf<PlanTrack?>(null) }
                    Text("Today's Targets by Track", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PInk, modifier = Modifier.padding(top = 4.dp))
                    TodayBar(
                        plan = p,
                        activeTrackId = p.tracks.firstOrNull()?.id,
                        onTrackClick = { trk -> selectedTrackInStats = trk }
                    )
                    selectedTrackInStats?.let { trk ->
                        TrackStatsDialog(
                            track = trk,
                            plan = p,
                            onStudyNow = { onContinue() },
                            onClose = { selectedTrackInStats = null }
                        )
                    }
                }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(mbg).padding(10.dp)) {
                    Text(msg, fontSize = 13.sp, color = mfg)
                    if (today.isNotEmpty()) Text(today, fontSize = 13.sp, color = mfg, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 2) {
                    val w = Modifier.weight(1f)
                    Tile(w, "📅", fmt(c.days), "total days · ${c.daysLeft} left")
                    Tile(w, "❓", fmt(c.total), "total questions · ${fmt(c.remaining)} left")
                    Tile(w, "🎯", fmt(Math.ceil(c.perDay)), "per day now" + if (fmt(Math.ceil(c.perDay)) != fmt(Math.ceil(c.perDay0))) " (plan ${fmt(Math.ceil(c.perDay0))})" else "")
                    Tile(w, "⏱️", one(c.perHour), "per hour now" + if (StudyPlans.differs(c.perHour, c.perHour0)) " (plan ${one(c.perHour0)})" else "")
                    Tile(w, "✔", if (c.done > 0) "${c.accuracy.toInt()}%" else "–", "accuracy (${fmt(c.right)} right)")
                    Tile(w, "⚡", if (c.speed > 0) one(c.speed) + "/h" else "–", if (c.secPerQ > 0) "speed · ${c.secPerQ.toInt()} s a question" else "speed")
                    Tile(w, "⏳", fmt(c.pending), "pending (missed time)", c.pending > 0)
                    Tile(w, "🔥", fmt(c.streak), "day streak")
                    Tile(w, "🏁", c.finish?.let { StudyPlans.niceShort(it) } ?: "–", if (c.finish == null) "finish date (after your first answers)" else if (c.late) "finish at this pace: after your end date" else "finish at this pace", c.late)
                }
                if (p.notify) Text(if (StudyNotifications.canNotify(context)) "🔔 Reminders at ${StudyPlans.niceTime(p.from)}, and an hour before ${StudyPlans.niceTime(p.to)} if today's work is not done."
                    else "🔕 Notifications are off for SpaceBook. Turn them on in the phone's settings to get study reminders.", fontSize = 12.sp, color = tf(0xFF475569))
            }
        },
        confirmButton = { PlanChip("▶ Continue studying", pp, Color.White, onContinue) },
        dismissButton = { PlanChip("🗓️ Edit plan", Color.White, pp, onEdit) },
    )
}

@Composable
private fun Tile(modifier: Modifier, icon: String, big: String, small: String, warn: Boolean = false) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(if (warn) tc(0xFFFFFBEB) else Color.White)
        .border(1.dp, if (warn) tc(0xFFFCD34D) else PLine, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text(icon, fontSize = 14.sp)
        Text(big, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = PInk)
        Text(small, fontSize = 11.sp, color = PMuted, lineHeight = 14.sp)
    }
}

