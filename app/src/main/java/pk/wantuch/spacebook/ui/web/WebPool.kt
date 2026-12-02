package pk.wantuch.spacebook.ui.web

import android.app.ActivityManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.access.OwnerPass
import pk.wantuch.spacebook.platform.WebSiteServer
import pk.wantuch.spacebook.domain.repository.PlayStore
import pk.wantuch.spacebook.domain.repository.SiteAddress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps ONE reader page warm. Building the website's page (lazy.html, about 136 scripts, 5 MB of JavaScript) takes seconds on a phone, and it
 * used to be done again after every tap on a book. Now the page is built in the background while the student is browsing, a tap on a book
 * takes it (no page load left, only the chapter's own data), and a fresh one is built in the background when the reader closes.
 * Only one page is ever kept, and none on a phone that is short of memory.
 */
@Singleton
class WebPool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val endpoint: SiteAddress,
    private val json: Json,
    private val store: WebSiteServer,
    private val owner: OwnerPass,
    private val play: PlayStore,
) {
    private val main = Handler(Looper.getMainLooper())
    private val playScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var warm: WebController? = null
    private var pending = false

    private fun build() = WebController(context, endpoint, json, store, owner).also { c ->
        c.onDestroyed = { if (parked === c.webView) parked = null; prewarm(2500) }
        // every answer the website pages log pays XP and keeps the streak, the same as the app's own quizzes
        c.onAnswer = { right -> playScope.launch { play.answer(right) } }
        c.onChapterInfo = { raw ->
            runCatching { json.decodeFromString(ChapterInfo.serializer(), raw) }.getOrNull()?.let { i ->
                _infos.value = _infos.value + (i.key to i)
                perf("chapterInfo ${i.key} (${i.info.size} board items, ${i.tabs.size} tabs)")
                // the strips the chapter list waits for are in: the page goes back to sleep (unless the book is still being run)
                if (infoAsk?.let { (a, b, d) -> ChapterInfo.key(a, b, d) } == i.key) sleepAt(maxOf(prepUntil, now() + 1500), shorten = true)
            }
        }
    }

    // ---- the warm page must run while it works unseen ----
    // A WebView that is not in a window is a hidden page to Chromium (document.hidden): its timers are throttled and the page is soon
    // frozen, so the bridge's steps (every one waits on a setTimeout) stopped after the first await and the chapter list stayed on its
    // plain tab names, without the Board line. While the warm page has work for the chapter list (run the book, read a chapter's strips)
    // it is put in the window, BEHIND the app's own screen (the Compose Surface is opaque and covers it, it takes no touch, focus or
    // accessibility), so Chromium runs it as a page on screen; when the work is done (or after at most 30 s) it leaves the window again.
    private var activity: java.lang.ref.WeakReference<android.app.Activity>? = null
    private var parked: android.webkit.WebView? = null
    private var awakeUntil = 0L
    private var prepUntil = 0L
    private val sleepRun = Runnable { unpark() }
    private fun now() = android.os.SystemClock.elapsedRealtime()
    private fun perf(what: String) { if (pk.wantuch.spacebook.BuildConfig.DEBUG) android.util.Log.i("SBPERF", "pool: $what") }

    /** the activity on screen (SpaceBookApp's lifecycle callbacks): the warm page is put in its window while it works */
    fun onActivityResumed(a: android.app.Activity) { activity = java.lang.ref.WeakReference(a) }
    /** the activity on screen, for a page that works unseen behind it (ui/library/PdfJobs.kt, a chapter PDF made in the background) */
    fun hostActivity(): android.app.Activity? = activity?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }
    fun onActivityDestroyed(a: android.app.Activity) {
        if (parked?.rootView === a.window?.decorView) unpark()
        if (activity?.get() === a) activity = null
    }

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private fun wake(c: WebController, ms: Long) {
        if (c !== warm) return
        val wv = c.webView ?: return
        if (wv.parent == null) {
            val a = activity?.get()?.takeIf { !it.isFinishing && !it.isDestroyed } ?: return
            val host = a.findViewById<android.view.ViewGroup>(android.R.id.content) ?: return
            val dm = context.resources.displayMetrics
            val w = wv.measuredWidth.takeIf { it > 0 } ?: dm.widthPixels
            val h = wv.measuredHeight.takeIf { it > 0 } ?: (dm.heightPixels * 0.8).toInt()
            wv.isFocusable = false; wv.isFocusableInTouchMode = false
            wv.descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
            wv.importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            wv.setOnTouchListener { _, _ -> true }                         // a touch the app's screen lets through ends here
            runCatching { host.addView(wv, 0, android.widget.FrameLayout.LayoutParams(w, h)) }.onFailure { restore(wv); return }
            wv.onResume(); wv.resumeTimers()
            parked = wv
            if (pk.wantuch.spacebook.BuildConfig.DEBUG) wv.evaluateJavascript("document.visibilityState") { v -> perf("warm page in the window, visibility $v") }
        }
        sleepAt(now() + ms, shorten = false)
    }

    private fun sleepAt(at: Long, shorten: Boolean) {
        if (parked == null) return
        if (!shorten && at <= awakeUntil) return
        awakeUntil = at
        main.removeCallbacks(sleepRun)
        main.postDelayed(sleepRun, (at - now()).coerceAtLeast(0))
    }

    private fun restore(wv: android.webkit.WebView) {
        wv.setOnTouchListener(null)
        wv.isFocusable = true; wv.isFocusableInTouchMode = true
        wv.descendantFocusability = android.view.ViewGroup.FOCUS_BEFORE_DESCENDANTS
        wv.importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
    }

    /** the warm page leaves the window (work done, or a screen takes it) */
    private fun unpark() {
        main.removeCallbacks(sleepRun)
        awakeUntil = 0L; prepUntil = 0L
        val wv = parked ?: return
        parked = null
        (wv.parent as? android.view.ViewGroup)?.removeView(wv)
        restore(wv)
        perf("warm page out of the window")
    }

    /** the strips of chapters (Board line, tabs with counts) as the website draws them, by "class|subject|call": the chapter list's title card */
    private val _infos = kotlinx.coroutines.flow.MutableStateFlow<Map<String, ChapterInfo>>(emptyMap())
    val chapterInfos: kotlinx.coroutines.flow.StateFlow<Map<String, ChapterInfo>> = _infos
    private var infoAsk: Triple<String, String, String>? = null

    /** The chapter list wants the strips of one chapter: the warm page draws it unseen and reads them (also a page built or recycled later). */
    fun chapterInfo(classId: String, subjectId: String, call: String) {
        if (classId.isBlank() || subjectId.isBlank() || call.isBlank()) return
        infoAsk = Triple(classId, subjectId, call)
        if (_infos.value.containsKey(ChapterInfo.key(classId, subjectId, call))) return
        warm?.let { askInfo(it) }
    }
    private fun askInfo(c: WebController) {
        val (cls, subj, call) = infoAsk ?: return
        if (!_infos.value.containsKey(ChapterInfo.key(cls, subj, call))) { c.chapterInfo(cls, subj, call); wake(c, 30_000) }
    }
    private fun prepare(c: WebController, cls: String, subj: String) {
        c.prepareSubject(cls, subj)
        prepUntil = now() + 20_000
        wake(c, 20_000)
    }

    /** The pre-built page when there is one (it may still be loading, which is no worse than starting now), otherwise a new controller. */
    fun take(): WebController {
        val w = warm
        if (w != null && parked === w.webView) unpark()
        warm = null
        return w ?: build()
    }

    /** the book whose chapter list is on screen: its data is run on the warm page ahead of the chapter tap (also on a page built or recycled later) */
    private var book: Pair<String, String>? = null

    /** Called by the chapter list of a book (the website's "book opened" moment): the warm page reads and runs that book's files now. */
    fun prepareSubject(classId: String, subjectId: String) {
        if (classId.isBlank() || subjectId.isBlank()) return
        book = classId to subjectId
        // no spare page now (the reader still holds it while it closes): the page that is recycled or built next runs the book (no second WebView)
        warm?.let { prepare(it, classId, subjectId) }
    }

    /** Recycles a controller so repeat chapter opens reuse the already-evaluated JS bundle with zero load time. */
    fun recycle(c: WebController) {
        if (c.webView != null && c.ready) {
            if (parked === c.webView) unpark()
            c.reset()
            warm?.takeIf { it !== c }?.destroy()      // only ONE page is ever kept
            warm = c
            book?.let { (cls, subj) -> prepare(c, cls, subj) }
            askInfo(c)
        } else {
            c.destroy()
            prewarm(0)
        }
    }

    /** Builds the next page in the background after [delayMs]; safe to call often. */
    fun prewarm(delayMs: Long = 0) {
        if (pending || warm != null) return
        pending = true
        main.postDelayed({
            pending = false
            if (warm != null || lowMemory()) return@postDelayed
            // [warm] is set first: only the warm page is put in the window (wake)
            runCatching { val c = build(); warm = c; c.warmUp(context); book?.let { (cls, subj) -> prepare(c, cls, subj) }; askInfo(c) }
        }, delayMs)
    }

    private fun lowMemory(): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        return am.isLowRamDevice || mi.lowMemory
    }
}

/** What the website shows over a chapter, read off the page (SBApp.chapterInfo in reader_bridge.js): its tabs as labelled there
 *  ("1. Lessons (6)", "2. Exercises (7)" ...) and its Board line ("BISE", "Weightage 7%", "3 MCQ · 1 short · 0 long", "0/21 SLOs", "Board centre"). */
@kotlinx.serialization.Serializable
data class ChapterInfo(val key: String = "", val tabs: List<String> = emptyList(), val info: List<String> = emptyList()) {
    companion object { fun key(classId: String, subjectId: String, call: String) = "$classId|$subjectId|$call" }
}
