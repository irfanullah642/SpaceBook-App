package pk.wantuch.spacebook.ui.web

import android.app.ActivityManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.json.Json
import pk.wantuch.spacebook.access.OwnerPass
import pk.wantuch.spacebook.data.offline.SiteStore
import pk.wantuch.spacebook.data.remote.Endpoint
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
    private val endpoint: Endpoint,
    private val json: Json,
    private val store: SiteStore,
    private val owner: OwnerPass,
) {
    private val main = Handler(Looper.getMainLooper())
    private var warm: WebController? = null
    private var pending = false

    private fun build() = WebController(context, endpoint, json, store, owner).also { c ->
        c.onDestroyed = { prewarm(2500) }
        c.onChapterInfo = { raw -> runCatching { json.decodeFromString(ChapterInfo.serializer(), raw) }.getOrNull()?.let { i -> _infos.value = _infos.value + (i.key to i) } }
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
        warm?.chapterInfo(classId, subjectId, call)
    }
    private fun askInfo(c: WebController) {
        val (cls, subj, call) = infoAsk ?: return
        if (!_infos.value.containsKey(ChapterInfo.key(cls, subj, call))) c.chapterInfo(cls, subj, call)
    }

    /** The pre-built page when there is one (it may still be loading, which is no worse than starting now), otherwise a new controller. */
    fun take(): WebController {
        val w = warm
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
        warm?.prepareSubject(classId, subjectId)
    }

    /** Recycles a controller so repeat chapter opens reuse the already-evaluated JS bundle with zero load time. */
    fun recycle(c: WebController) {
        if (c.webView != null && c.ready) {
            c.reset()
            warm?.takeIf { it !== c }?.destroy()      // only ONE page is ever kept
            warm = c
            book?.let { (cls, subj) -> c.prepareSubject(cls, subj) }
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
            runCatching { warm = build().also { it.warmUp(context); book?.let { (cls, subj) -> it.prepareSubject(cls, subj) }; askInfo(it) } }
        }, delayMs)
    }

    private fun lowMemory(): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        return am.isLowRamDevice || mi.lowMemory
    }
}

/** What the website shows over a chapter, read off the page (SBApp.chapterInfo in reader_bridge.js): its tabs as labelled there
 *  ("1. Lessons (6)", "2. Exercises (7)" ...) and its Board line ("BISE Swat", "Weightage 7%", "3 MCQ · 1 short · 0 long", "0/21 SLOs", "Board centre"). */
@kotlinx.serialization.Serializable
data class ChapterInfo(val key: String = "", val tabs: List<String> = emptyList(), val info: List<String> = emptyList()) {
    companion object { fun key(classId: String, subjectId: String, call: String) = "$classId|$subjectId|$call" }
}
