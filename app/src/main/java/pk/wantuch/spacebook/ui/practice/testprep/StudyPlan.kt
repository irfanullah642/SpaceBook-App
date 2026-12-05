package pk.wantuch.spacebook.ui.practice.testprep

import pk.wantuch.spacebook.platform.StudyNotifications
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import org.json.JSONObject
import pk.wantuch.spacebook.MainActivity
import pk.wantuch.spacebook.R
import pk.wantuch.spacebook.domain.repository.ReminderScheduler
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A study plan for one Tests Preps test (Irfan, 2026-11-20). The same plan as the website's public/sb-studyplan.js:
 * study days (start, end), daily study hours (from, to) and the questions to cover. Every answer on the practice page (PastPrepViewModel.log)
 * goes into today's log and the current hour. Pacing adapts: ahead of plan = fast, the rest needs less; behind = the missed work is pending and is
 * spread over the days and hours left. Reminders (WorkManager, so they come when the app is closed): at the start of the study hours, and one hour
 * before the end when today's target is not met. A tap opens the test at the page the student left off on.
 * Plans are kept per person (signed-in user id, or "demo") in SharedPreferences "sb_study_plan". Dates are plain day numbers (no java.time: API 24).
 */
data class DayLog(var n: Int = 0, var r: Int = 0, var t: Int? = null, val h: MutableMap<String, Int> = mutableMapOf())

/** where the student last answered: the tab, class, paper, book and page (10 questions a page) */
data class PlanSpot(val tab: String, val cls: Int, val paper: Int, val book: String?, val page: Int)

data class PlanTrack(
    val id: String,
    val type: String,
    val code: String,
    val title: String,
    val color: Long = 0xFF2563EBL,
    var targetToday: Int = 15,
    var doneToday: Int = 0,
    var rightToday: Int = 0,
    var wrongToday: Int = 0,
    var totalPlan: Int = 100,
    var totalDone: Int = 0,
    var secToday: Int = 0,
    val weakTopics: MutableList<String> = mutableListOf(),
    var wordsSeen: Int = 0,
    var wordsKnown: Int = 0,
    var wordsLearnt: Int = 0,
    var wordsMastered: Int = 0,
    var cls: Int = 0,            // Class Wise / Subject track: the class chosen in the plan
    var day: String = "",        // the day doneToday / rightToday / wrongToday belong to
    var bookKey: String = ""    // Subject track: the book (e.g. cls9-bio)
)

data class StudyPlan(
    val test: String, var title: String,
    var start: String, var end: String, var from: String, var to: String,
    var total: Int, var notify: Boolean = true,
    val log: MutableMap<String, DayLog> = mutableMapOf(),
    var sec: Double = 0.0, var lastTs: Long = 0L,
    var last: PlanSpot? = null,
    val created: Long = System.currentTimeMillis(),
    val tracks: MutableList<PlanTrack> = mutableListOf(),
)

data class PlanStats(
    val days: Int, val hours: Double, val total: Int, val perDay0: Double, val perHour0: Double,
    val done: Int, val right: Int, val remaining: Int, val accuracy: Double, val speed: Double, val secPerQ: Double,
    val ahead: Double, val pending: Int, val perDay: Double, val perHour: Double, val daysLeft: Int,
    val todayN: Int, val todayTarget: Int, val hourN: Int, val hourTarget: Int, val inHours: Boolean, val inToday: Boolean,
    val streak: Int, val finish: Long?, val late: Boolean, val state: String, val pct: Double,
)

/** now, as the plan sees it: today's day number, the hour and minute */
data class PlanNow(val day: Long, val hour: Int, val minute: Int) {
    companion object {
        fun now(): PlanNow { val c = Calendar.getInstance(); return PlanNow(StudyPlans.epochDay(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)), c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)) }
    }
}

object StudyPlans {
    private val MON = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /** the person the plans belong to: "u<id>" when signed in, else "demo" (set by PastPrepViewModel) */
    var user: String = "demo"
        set(v) { if (field != v) { field = v; version++ } }
    /** bumped on every change, so the screen redraws */
    var version by mutableIntStateOf(0); private set
    /** a reminder was tapped: the test to open (TestPrepMainScreen opens it) and to go to the spot in (PastPrepScreen) */
    var pendingOpen by mutableStateOf<String?>(null)
    var pendingResume by mutableStateOf<String?>(null)
    /** Home asked for Tests Preps on one section (REAL past papers, CLASS wise ...): the first test opens on it and nothing starts */
    var pendingSection by mutableStateOf<String?>(null)
    /** the Study Plan page's "Make a plan for Test Preps" picked a test: AppNav opens Tests Preps on it, and its Create plan window opens (StudyPlanChips) */
    var openForPlan by mutableStateOf<String?>(null)
    var pendingCreate by mutableStateOf<String?>(null)
    /** "Start Study" on a test plan card of the Study Plan page: the plan window of that test opens (StudyPlanChips) */
    var pendingStats by mutableStateOf<String?>(null)

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("sb_study_plan", Context.MODE_PRIVATE)

    // ---------- days: "yyyy-MM-dd" <-> day numbers since 1970-01-01 ----------
    fun epochDay(y: Int, m: Int, d: Int): Long {
        val yy = if (m <= 2) y - 1 else y
        val era = (if (yy >= 0) yy else yy - 399) / 400
        val yoe = yy - era * 400
        val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097L + doe - 719468
    }
    fun ymd(n: Long): Triple<Int, Int, Int> {
        val z = n + 719468; val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097; val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100); val mp = (5 * doy + 2) / 153
        val d = (doy - (153 * mp + 2) / 5 + 1).toInt(); val m = (if (mp < 10) mp + 3 else mp - 9).toInt()
        return Triple((yoe + era * 400 + if (m <= 2) 1 else 0).toInt(), m, d)
    }
    fun day(n: Long): String = ymd(n).let { (y, m, d) -> "%04d-%02d-%02d".format(y, m, d) }
    fun parse(s: String): Long = s.split("-").let { epochDay(it[0].toInt(), it[1].toInt(), it[2].toInt()) }
    fun nice(n: Long): String = ymd(n).let { (y, m, d) -> "$d ${MON[m - 1]} $y" }
    fun niceShort(n: Long): String = ymd(n).let { (_, m, d) -> "$d ${MON[m - 1]}" }
    fun nice(s: String): String = nice(parse(s))
    fun mins(hm: String): Int = hm.split(":").let { (it.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (it.getOrNull(1)?.toIntOrNull() ?: 0) }
    fun niceTime(hm: String): String { val m = mins(hm); val h = m / 60; return "${(h + 11) % 12 + 1}:${"%02d".format(m % 60)} ${if (h < 12) "AM" else "PM"}" }
    fun hm(h: Int, m: Int) = "%02d:%02d".format(h, m)
    /** the moment of [minute] (from midnight) on day [n], in milliseconds */
    fun millisAt(n: Long, minute: Int): Long = ymd(n).let { (y, m, d) ->
        Calendar.getInstance().apply { clear(); set(y, m - 1, d, minute / 60, minute % 60, 0) }.timeInMillis
    }

    // ---------- storage ----------
    private fun readAll(c: Context, who: String = user): MutableMap<String, StudyPlan> {
        val out = mutableMapOf<String, StudyPlan>()
        val raw = prefs(c).getString("plans:$who", null) ?: return out
        runCatching { val o = JSONObject(raw); o.keys().forEach { k -> runCatching { out[k] = fromJson(o.getJSONObject(k)) } } }
        return out
    }
    private fun writeAll(c: Context, m: Map<String, StudyPlan>, who: String = user) {
        val o = JSONObject(); m.forEach { (k, p) -> o.put(k, toJson(p)) }
        prefs(c).edit().putString("plans:$who", o.toString()).apply()
        version++
    }
    fun plan(c: Context, test: String?): StudyPlan? = test?.let { readAll(c)[it] }
    fun save(c: Context, p: StudyPlan) { val m = readAll(c); m[p.test] = p; writeAll(c, m); schedule(c, p) }
    /** every test plan of [who], for the Study Plan page's "My plans" (FeatureScreen sends this to js/sb_study_plan.js setAppTestPlans) */
    fun pageJson(c: Context, who: String = user): String {
        val a = org.json.JSONArray()
        readAll(c, who).values.sortedBy { it.start }.forEach { p ->
            ensureTracks(p)
            val st = calc(p)
            a.put(JSONObject().apply {
                put("test", p.test); put("title", p.title); put("start", p.start); put("end", p.end); put("from", p.from); put("to", p.to)
                put("pct", st.pct.roundToInt()); put("todayN", st.todayN); put("todayTarget", st.todayTarget); put("done", st.done); put("total", st.total)
                put("streak", st.streak); put("activeDays", p.log.values.count { it.n > 0 }); put("state", st.state); put("pending", st.pending)
            })
        }
        return a.toString()
    }
    fun delete(c: Context, test: String) { val m = readAll(c); m.remove(test); writeAll(c, m); cancel(c, test) }

    fun defaultTracksFor(test: String, total: Int): MutableList<PlanTrack> {
        val tUp = test.uppercase(Locale.US)
        return mutableListOf(
            PlanTrack("past:$test", "past", tUp, "$tUp Past Paper", 0xFF2563EBL, 15, 0, 0, 0, (total * 0.35).roundToInt(), 0),
            PlanTrack("class:$test", "class", "C9", "Class 9 (all subjects)", 0xFF059669L, 15, 0, 0, 0, (total * 0.30).roundToInt(), 0, cls = 9),
            PlanTrack("subj:$test", "subject", "Ph", "Physics MCQs", 0xFFD97706L, 15, 0, 0, 0, (total * 0.25).roundToInt(), 0, cls = 9, bookKey = "cls9-phy"),
            PlanTrack("words:$test", "words", "Words", "Word Bank Vocabulary", 0xFF7C3AEDL, 10, 0, 0, 0, (total * 0.10).roundToInt(), 0)
        )
    }

    fun ensureTracks(p: StudyPlan) {
        if (p.tracks.isEmpty()) {
            p.tracks.addAll(defaultTracksFor(p.test, p.total))
        }
        // a new day starts every ring at 0 (the totals stay); shown from here, saved with the next answer
        val today = day(PlanNow.now().day)
        p.tracks.forEach { tr -> if (tr.day.isNotEmpty() && tr.day != today) { tr.doneToday = 0; tr.rightToday = 0; tr.wrongToday = 0; tr.secToday = 0; tr.day = today } }
    }

    private fun toJson(p: StudyPlan) = JSONObject().apply {
        put("test", p.test); put("title", p.title); put("start", p.start); put("end", p.end); put("from", p.from); put("to", p.to); put("total", p.total)
        put("notify", p.notify); put("sec", p.sec); put("lastTs", p.lastTs); put("created", p.created)
        put("log", JSONObject().apply {
            p.log.forEach { (d, x) -> put(d, JSONObject().apply { put("n", x.n); put("r", x.r); x.t?.let { put("t", it) }; put("h", JSONObject().apply { x.h.forEach { (k, v) -> put(k, v) } }) }) }
        })
        p.last?.let { s -> put("last", JSONObject().apply { put("tab", s.tab); put("cls", s.cls); put("paper", s.paper); s.book?.let { put("book", it) }; put("page", s.page) }) }
        val trArr = org.json.JSONArray()
        p.tracks.forEach { tr ->
            trArr.put(JSONObject().apply {
                put("id", tr.id)
                put("type", tr.type)
                put("code", tr.code)
                put("title", tr.title)
                put("color", tr.color)
                put("targetToday", tr.targetToday)
                put("doneToday", tr.doneToday)
                put("rightToday", tr.rightToday)
                put("wrongToday", tr.wrongToday)
                put("totalPlan", tr.totalPlan)
                put("totalDone", tr.totalDone)
                put("secToday", tr.secToday)
                put("weakTopics", org.json.JSONArray(tr.weakTopics))
                put("wordsSeen", tr.wordsSeen)
                put("wordsKnown", tr.wordsKnown)
                put("wordsLearnt", tr.wordsLearnt)
                put("wordsMastered", tr.wordsMastered)
                put("cls", tr.cls); put("bookKey", tr.bookKey); put("day", tr.day)
            })
        }
        put("tracks", trArr)
    }
    private fun fromJson(o: JSONObject): StudyPlan {
        val log = mutableMapOf<String, DayLog>()
        o.optJSONObject("log")?.let { l ->
            l.keys().forEach { d ->
                val x = l.getJSONObject(d); val h = mutableMapOf<String, Int>()
                x.optJSONObject("h")?.let { hh -> hh.keys().forEach { k -> h[k] = hh.optInt(k) } }
                log[d] = DayLog(x.optInt("n"), x.optInt("r"), if (x.has("t")) x.optInt("t") else null, h)
            }
        }
        val last = o.optJSONObject("last")?.let { s -> PlanSpot(s.optString("tab", "PAST"), s.optInt("cls", 9), s.optInt("paper"), s.optString("book").ifBlank { null }, s.optInt("page")) }
        val test = o.getString("test")
        val trList = mutableListOf<PlanTrack>()
        o.optJSONArray("tracks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val to = arr.getJSONObject(i)
                val wList = mutableListOf<String>()
                to.optJSONArray("weakTopics")?.let { wArr ->
                    for (j in 0 until wArr.length()) wList.add(wArr.getString(j))
                }
                trList.add(PlanTrack(
                    to.getString("id"),
                    to.optString("type", "past"),
                    to.optString("code", "PST"),
                    to.optString("title", "Past Paper"),
                    to.optLong("color", 0xFF2563EBL),
                    to.optInt("targetToday", 15),
                    to.optInt("doneToday", 0),
                    to.optInt("rightToday", 0),
                    to.optInt("wrongToday", 0),
                    to.optInt("totalPlan", 100),
                    to.optInt("totalDone", 0),
                    to.optInt("secToday", 0),
                    wList,
                    to.optInt("wordsSeen", 0),
                    to.optInt("wordsKnown", 0),
                    to.optInt("wordsLearnt", 0),
                    to.optInt("wordsMastered", 0),
                    to.optInt("cls", 0), to.optString("day", ""), to.optString("bookKey", "")
                ))
            }
        }
        val plan = StudyPlan(test, o.optString("title", test.uppercase(Locale.US)), o.getString("start"), o.getString("end"), o.getString("from"), o.getString("to"),
            o.optInt("total", 1000), o.optBoolean("notify", true), log, o.optDouble("sec", 0.0), o.optLong("lastTs"), last, o.optLong("created", System.currentTimeMillis()), trList)
        ensureTracks(plan)
        return plan
    }

    // ---------- counting ----------
    /** one answer on the practice page: today's log, this hour, study time (gaps under 5 minutes) and where the student is */
    /** [type]: past | class | subject | words, the track the answer belongs to */
    fun onAnswer(c: Context, test: String, ok: Boolean, spot: PlanSpot, type: String = "") {
        val m = readAll(c); val p = m[test] ?: return
        val now = PlanNow.now(); val today = day(now.day)
        val d = p.log.getOrPut(today) { DayLog() }
        if (d.t == null) d.t = calc(p, now).todayTarget
        d.n++; if (ok) d.r++
        val hk = "%02d".format(now.hour); d.h[hk] = (d.h[hk] ?: 0) + 1
        val t = System.currentTimeMillis()
        p.sec += if (p.lastTs > 0 && t - p.lastTs < 300_000) (t - p.lastTs) / 1000.0 else 30.0
        p.lastTs = t
        p.last = spot
        ensureTracks(p)
        p.tracks.firstOrNull { it.type == type }?.let { tr ->
            if (tr.day != today) { tr.doneToday = 0; tr.rightToday = 0; tr.wrongToday = 0; tr.secToday = 0; tr.day = today }
            tr.doneToday++; tr.totalDone++; tr.secToday += 30
            if (ok) tr.rightToday++ else tr.wrongToday++
        }
        writeAll(c, m)
    }

    // ---------- the numbers (the same as calc() in sb-studyplan.js) ----------
    fun calc(p: StudyPlan, now: PlanNow = PlanNow.now()): PlanStats {
        val tN = now.day; val sN = parse(p.start); val eN = parse(p.end)
        val days = (eN - sN + 1).toInt().coerceAtLeast(1)
        val h = max(0.25, (mins(p.to) - mins(p.from)) / 60.0); val total = max(1, p.total)
        var done = 0; var right = 0; var beforeToday = 0
        p.log.forEach { (k, x) -> done += x.n; right += x.r; if (parse(k) < tN) beforeToday += x.n }
        val nowMin = now.hour * 60 + now.minute
        val inToday = tN in sN..eN
        val todayElapsedH = if (inToday) max(0.0, min(h, (nowMin - mins(p.from)) / 60.0)) else 0.0
        val pastDays = max(0L, min(days.toLong(), tN - sN)).toInt()
        val studied = pastDays * h + todayElapsedH
        val perHour0 = total / (days * h); val perDay0 = total.toDouble() / days
        val expected = min(total.toDouble(), perHour0 * studied)
        val ahead = done - expected
        val remaining = max(0, total - done)
        val daysLeft = max(0L, eN - max(tN, sN) + 1).toInt()
        val hoursLeft = when { tN > eN -> 0.0; tN < sN -> days * h; else -> (eN - tN) * h + (h - todayElapsedH) }
        val perHour = if (hoursLeft > 0) remaining / hoursLeft else remaining.toDouble()
        val todayN = p.log[day(tN)]?.n ?: 0
        val todayTarget = if (inToday && daysLeft > 0) ceil(max(0, total - beforeToday).toDouble() / daysLeft).toInt() else 0
        val perDay = if (inToday) todayTarget.toDouble() else if (tN < sN) perDay0 else 0.0
        var hourTarget = 0; var hourN = 0
        val inHours = inToday && nowMin >= mins(p.from) && nowMin < mins(p.to)
        if (inHours) {
            hourN = p.log[day(tN)]?.h?.get("%02d".format(now.hour)) ?: 0
            val hoursLeftToday = max(1, ceil((mins(p.to) - now.hour * 60) / 60.0).toInt())
            hourTarget = ceil(max(0, todayTarget - (todayN - hourN)).toDouble() / hoursLeftToday).toInt()
        }
        var streak = 0; var k = tN
        val tl = p.log[day(k)]
        if (!(tl != null && tl.n >= max(1, tl.t ?: todayTarget))) k--
        while (k >= sN) { val x = p.log[day(k)] ?: break; if (x.n <= 0 || x.n < (x.t ?: 1)) break; streak++; k-- }
        val paceDays = max(1L, min(days.toLong(), tN - sN + 1)); val pace = done.toDouble() / paceDays
        val finish = when { remaining == 0 -> tN; pace > 0 && tN >= sN -> tN + ceil(remaining / pace).toLong(); else -> null }
        val half = max(1.0, perHour0 * 0.5)
        val state = when { tN < sN -> "soon"; remaining == 0 -> "done"; tN > eN -> "over"; ahead >= half -> "fast"; ahead <= -half -> "behind"; else -> "ok" }
        return PlanStats(days, h, total, perDay0, perHour0, done, right, remaining, if (done > 0) right * 100.0 / done else 0.0,
            if (p.sec > 60) done / (p.sec / 3600) else 0.0, if (done > 0) p.sec / done else 0.0, ahead, max(0, (-ahead).roundToInt()), perDay, perHour, daysLeft,
            todayN, todayTarget, hourN, hourTarget, inHours, inToday, streak, finish, finish != null && finish > eN, state, min(100.0, done * 100.0 / total))
    }

    fun fmt(n: Number): String = java.text.NumberFormat.getIntegerInstance(Locale.US).format(n.toDouble().roundToInt())
    fun one(n: Double): String = if (n >= 10) fmt(n) else ((n * 10).roundToInt() / 10.0).let { if (it == floor(it)) it.toInt().toString() else it.toString() }
    fun differs(a: Double, b: Double) = abs(a - b) > 0.05

    // ---------- reminders ----------
    private fun tag(who: String, test: String) = "sbplan:$who:$test"

    /** the coming week's reminders of this plan: study time starts, and one hour before the end (checked when it fires) */
    fun schedule(c: Context, p: StudyPlan, who: String = user) {
        cancel(c, p.test, who)
        if (!p.notify) return
        val wm = WorkManager.getInstance(c.applicationContext)
        val now = System.currentTimeMillis(); val today = PlanNow.now().day
        var d = max(today, parse(p.start)); val last = min(parse(p.end), today + 7)
        val a = mins(p.from); val z = mins(p.to)
        while (d <= last) {
            val fire = mutableListOf("start" to millisAt(d, a))
            if (z - a >= 90) fire += "late" to millisAt(d, z - 60)
            for ((kind, at) in fire) {
                val wait = at - now
                if (wait <= 0) continue
                val req = OneTimeWorkRequestBuilder<StudyPlanWorker>().setInitialDelay(wait, TimeUnit.MILLISECONDS).addTag(tag(who, p.test))
                    .setInputData(workDataOf("user" to who, "test" to p.test, "kind" to kind)).build()
                wm.enqueueUniqueWork("${tag(who, p.test)}:${day(d)}:$kind", ExistingWorkPolicy.REPLACE, req)
            }
            d++
        }
    }
    fun cancel(c: Context, test: String, who: String = user) { WorkManager.getInstance(c.applicationContext).cancelAllWorkByTag(tag(who, test)) }
    /** every plan of this person, again (the page opens; the week ahead stays covered) */
    fun scheduleAll(c: Context) { readAll(c).values.forEach { schedule(c, it) } }

    /** a reminder's time has come: post it, unless the plan is gone, finished, or (one hour left) today's work is done */
    fun fire(c: Context, who: String, test: String, kind: String) {
        val p = readAll(c, who)[test] ?: return
        if (!p.notify) return
        val s = calc(p)
        if (kind == "start") schedule(c, p, who)   // keeps the next week covered even when the app is not opened
        if (s.remaining == 0 || !s.inToday) return
        val left = max(0, s.todayTarget - s.todayN)
        val (title, body) = if (kind == "late") {
            if (left == 0) return
            "⏳ One hour left: ${p.title}" to "${fmt(left)} questions left for today. Tap to study now."
        } else {
            "📚 Study time: ${p.title}" to "Today's target: ${fmt(left)} questions (about ${one(s.perHour)} an hour)" +
                (if (s.pending > 0) " · ${fmt(s.pending)} pending" else "") + ". Tap to continue where you left off."
        }
        notify(c, "sbplan:$who:$test:$kind", title, body, test)
    }

    private fun notify(c: Context, key: String, title: String, body: String, test: String) {
        if (!StudyNotifications.canNotify(c)) return
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(StudyNotifications.CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(StudyNotifications.CHANNEL, "Study reminders", NotificationManager.IMPORTANCE_HIGH).apply { description = "It is time for a session of your study plan" })
        }
        val open = PendingIntent.getActivity(
            c, key.hashCode(), Intent(c, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN, "sbplan:$test").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        nm.notify(key.hashCode(), NotificationCompat.Builder(c, StudyNotifications.CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_spaco).setContentTitle(title).setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setContentIntent(open).setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER).setPriority(NotificationCompat.PRIORITY_HIGH).build())
    }
}

/** posts one study plan reminder (StudyPlans.schedule) */
class StudyPlanWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val test = inputData.getString("test") ?: return Result.success()
        StudyPlans.fire(applicationContext, inputData.getString("user") ?: "demo", test, inputData.getString("kind") ?: "start")
        return Result.success()
    }
}
