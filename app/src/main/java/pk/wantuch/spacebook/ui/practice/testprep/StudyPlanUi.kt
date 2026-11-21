package pk.wantuch.spacebook.ui.practice.testprep

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.data.reminders.ReminderScheduler
import pk.wantuch.spacebook.ui.practice.testprep.PastPrepViewModel.Tab
import pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.fmt
import pk.wantuch.spacebook.ui.practice.testprep.StudyPlans.one

/* The study plan on the practice page (StudyPlan.kt; the website's public/sb-studyplan.js): two chips in front of the counters and their windows. */

private val PInk = Color(0xFF0F172A)
private val PMuted = Color(0xFF64748B)
private val PLine = Color(0xFFE2E8F0)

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
fun StudyPlanChips(t: TestTrack, pp: Color, poolN: Int, onContinue: (PlanSpot?) -> Unit) {
    val context = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val v = StudyPlans.version   // redraw on every change
    val plan = StudyPlans.plan(context, t.id)
    var create by remember { mutableStateOf(false) }
    var stats by remember { mutableStateOf(false) }
    if (plan != null) {
        val c = StudyPlans.calc(plan)
        val label = when (c.state) {
            "soon" -> "Plan starts " + StudyPlans.niceShort(StudyPlans.parse(plan.start))
            "done" -> "Plan done 🎉"
            "over" -> "Plan ended · ${fmt(c.done)}/${fmt(c.total)}"
            else -> "Today ${fmt(c.todayN)}/${fmt(c.todayTarget)}" + when (c.state) { "fast" -> " ⚡"; "behind" -> " · ${fmt(c.pending)} pending"; else -> "" }
        }
        val (bg, fg) = when (c.state) {
            "fast", "done" -> Color(0xFFECFDF5) to Color(0xFF047857)
            "behind" -> Color(0xFFFFFBEB) to Color(0xFFB45309)
            else -> lerp(Color.White, pp, .1f) to pp
        }
        PlanChip("📊 $label", bg, fg) { stats = true }
    }
    PlanChip(if (plan == null) "🗓️ Create plan" else "🗓️ Edit plan", lerp(Color.White, pp, .1f), pp) { create = true }
    if (create) CreatePlanDialog(t, pp, plan, poolN, onDone = { saved -> create = false; if (saved) stats = true })
    if (stats && plan != null) PlanStatsDialog(t, pp, plan, onEdit = { stats = false; create = true }, onContinue = { stats = false; onContinue(plan.last) }, onClose = { stats = false })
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
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = PInk,
            modifier = Modifier.padding(top = 4.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(1.5.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 11.dp))
    }
}

@Composable
private fun CreatePlanDialog(t: TestTrack, pp: Color, old: StudyPlan?, poolN: Int, onDone: (Boolean) -> Unit) {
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
                        fontSize = 13.sp, color = Color(0xFF1E3A8A), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFFEFF6FF)).padding(10.dp))
                }
                if (err.isNotEmpty()) Text(err, color = Color(0xFFB91C1C), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                if (old != null) Text(if (sure) "Tap again to delete" else "Delete plan", color = Color(0xFFB91C1C), fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(10.dp)).clickable {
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
                StudyPlans.save(context, p)
                if (notify && Build.VERSION.SDK_INT >= 33 && !ReminderScheduler.canNotify(context)) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                onDone(true)
            }
        },
        dismissButton = { PlanChip("Cancel", Color.White, pp) { onDone(false) } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanStatsDialog(t: TestTrack, pp: Color, p: StudyPlan, onEdit: () -> Unit, onContinue: () -> Unit, onClose: () -> Unit) {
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
    val (mbg, mfg) = when (c.state) { "fast", "done" -> Color(0xFFECFDF5) to Color(0xFF065F46); "behind", "over" -> Color(0xFFFFFBEB) to Color(0xFF92400E); else -> Color(0xFFEFF6FF) to Color(0xFF1E3A8A) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("📊 ${t.title} study plan", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${StudyPlans.nice(p.start)} → ${StudyPlans.nice(p.end)} · ${StudyPlans.niceTime(p.from)}–${StudyPlans.niceTime(p.to)} daily", fontSize = 12.sp, color = PMuted)
                LinearProgressIndicator(progress = { (c.pct / 100).toFloat() }, modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)), color = Color(0xFF16A34A), trackColor = PLine)
                Text("${fmt(c.done)} of ${fmt(c.total)} questions · ${c.pct.toInt()}%", fontSize = 13.sp, color = Color(0xFF475569))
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
                if (p.notify) Text(if (ReminderScheduler.canNotify(context)) "🔔 Reminders at ${StudyPlans.niceTime(p.from)}, and an hour before ${StudyPlans.niceTime(p.to)} if today's work is not done."
                    else "🔕 Notifications are off for SpaceBook. Turn them on in the phone's settings to get study reminders.", fontSize = 12.sp, color = Color(0xFF475569))
            }
        },
        confirmButton = { PlanChip("▶ Continue studying", pp, Color.White, onContinue) },
        dismissButton = { PlanChip("🗓️ Edit plan", Color.White, pp, onEdit) },
    )
}

@Composable
private fun Tile(modifier: Modifier, icon: String, big: String, small: String, warn: Boolean = false) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(if (warn) Color(0xFFFFFBEB) else Color.White)
        .border(1.dp, if (warn) Color(0xFFFCD34D) else PLine, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text(icon, fontSize = 14.sp)
        Text(big, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = PInk)
        Text(small, fontSize = 11.sp, color = PMuted, lineHeight = 14.sp)
    }
}

